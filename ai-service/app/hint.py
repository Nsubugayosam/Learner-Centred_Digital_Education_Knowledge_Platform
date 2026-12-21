"""Hint mode (docs/platform/11-ai-rag-architecture.md §45-46): staged hints that help the learner
continue without handing over the final answer.

Progression is tracked server-side per interactionId (one learner, one question), never per
concept: several questions about one concept must not share hint progression. The server alone
decides the next level -- the client sends no level, so it cannot skip ahead or advance another
learner's interaction (AGENTS.md §85/§88). A hint that fails to generate never spends a level.
Only the counter is persisted, not hint wording or conversation history."""
import hashlib
import logging
import uuid
from dataclasses import dataclass

from app import db
from app.config import HINT_MAX_LEVEL, HINT_TTL_SECONDS
from app.grounding import (BASE_SYSTEM_PROMPT, PLAIN_TEXT_RULE, build_source_block, clean_answer,
                            sources_payload, with_final_rules)
from app.providers.base import ModelProvider
from app.retrieval import retrieve

logger = logging.getLogger(__name__)

_DEGRADED_MESSAGE = "AI assistance is temporarily unavailable. You can continue reading or practising."
_NO_SOURCE_MESSAGE = "I couldn't find enough approved material for a grounded hint on this question."
_EXHAUSTED_MESSAGE = (
    "No more hints are available for this question: its maximum hint level has been reached."
)


_CONFLICT_MESSAGE = "This hint request overlapped another one for the same question. Please try again."


# A hint is at most two sentences; the cap stops a small model writing out the whole solution.
_HINT_MAX_TOKENS = 100
_HINT_RULE = ("Give ONE hint only, in at most two short sentences. Do NOT solve the problem. "
              "Do NOT show working, steps or the final answer.")


class HintInteractionNotFound(Exception):
    """Unknown id, or one belonging to another learner -- deliberately indistinguishable."""


class HintInteractionMismatch(Exception):
    """The interaction belongs to a different question or learning context."""


@dataclass(frozen=True)
class HintResult:
    interaction_id: str
    hint_level: int
    max_hint_level: int
    status: str
    response: str
    grounding_status: str
    sources: list[dict]


def _hint_instruction(level: int, max_level: int) -> str:
    return (
        f"The learner has asked for a hint, not the answer. This is hint {level} of at most "
        f"{max_level}. Give a nudge that moves the learner one step forward, more specific than "
        "an earlier hint would have been, but never state the final answer, even at the last "
        "hint, and do not complete the learner's work for them."
    )


async def _load_or_create(learner_id, question, concept_id, resource_id, attempt_id, question_id,
                           interaction_id) -> tuple[str, int, int, str]:
    pool = await db.pool()
    async with pool.connection() as conn:
        if interaction_id is None:
            interaction_id = str(uuid.uuid4())
            question_hash = hashlib.sha256(question.encode()).hexdigest()
            stable_question_id = question_id or question_hash
            await conn.execute(
                """
                INSERT INTO hint_interactions (interaction_id, learner_id, question_id, question_hash,
                    concept_id, resource_id, attempt_id, current_hint_level, max_hint_level, status,
                    expires_at)
                VALUES (%s, %s, %s, %s, %s, %s, %s, 0, %s, 'ACTIVE',
                    now() + (%s * interval '1 second'))
                """,
                (interaction_id, learner_id, stable_question_id, question_hash, concept_id,
                 resource_id, attempt_id, HINT_MAX_LEVEL, HINT_TTL_SECONDS),
            )
            return interaction_id, 0, HINT_MAX_LEVEL, "ACTIVE"
        cursor = await conn.execute(
            """
            SELECT current_hint_level, max_hint_level, status, question_id, question_hash,
                   concept_id, resource_id, attempt_id, expires_at <= now()
            FROM hint_interactions
            WHERE interaction_id = %s AND learner_id = %s
            """,
            (interaction_id, learner_id),
        )
        row = await cursor.fetchone()
        if row is None:
            raise HintInteractionNotFound(interaction_id)
        if row[2] == "EXPIRED":
            return interaction_id, row[0], row[1], "EXPIRED"
        if row[2] == "ACTIVE" and row[8]:
            await conn.execute(
                """UPDATE hint_interactions SET status = 'EXPIRED', updated_at = now()
                   WHERE interaction_id = %s AND learner_id = %s AND status = 'ACTIVE'
                     AND expires_at <= now()""",
                (interaction_id, learner_id),
            )
            return interaction_id, row[0], row[1], "EXPIRED"
        expected_question_hash = hashlib.sha256(question.encode()).hexdigest()
        if (row[4] != expected_question_hash or
                (question_id is not None and question_id != row[3]) or
                (concept_id, resource_id, attempt_id) != (row[5], row[6], row[7])):
            raise HintInteractionMismatch(interaction_id)
    return interaction_id, row[0], row[1], row[2]


async def hint(provider: ModelProvider | None, learner_id: str, question: str, *,
               concept_id: str | None = None, resource_id: str | None = None,
               attempt_id: str | None = None, question_id: str | None = None,
               interaction_id: str | None = None) -> HintResult:
    interaction_id, level, max_level, status = await _load_or_create(
        learner_id, question, concept_id, resource_id, attempt_id, question_id, interaction_id)

    def unchanged(message: str) -> HintResult:
        return HintResult(interaction_id, level, max_level, status, message,
                          "INSUFFICIENT_CONTEXT", [])

    if status == "EXPIRED":
        return unchanged("This hint interaction has expired. Start a new question to receive hints.")
    if status != "ACTIVE":
        return unchanged(_EXHAUSTED_MESSAGE)
    if provider is None:
        return unchanged(_DEGRADED_MESSAGE)

    next_level = min(level + 1, max_level)
    try:
        chunks = await retrieve(provider, question, concept_id=concept_id, resource_id=resource_id)
    except Exception:  # noqa: BLE001 -- an embedding-provider outage degrades, never crashes.
        logger.exception("Hint retrieval failed for interaction %s.", interaction_id)
        return unchanged(_DEGRADED_MESSAGE)
    if not chunks:
        return unchanged(_NO_SOURCE_MESSAGE)

    system_prompt = f"{BASE_SYSTEM_PROMPT}\n\n{_hint_instruction(next_level, max_level)}"
    user_prompt = with_final_rules(
        f"{build_source_block(chunks)}\n\nLearner question: {question}", _HINT_RULE, PLAIN_TEXT_RULE)
    try:
        result = await provider.generate(system_prompt, user_prompt,
                                         max_output_tokens=_HINT_MAX_TOKENS)
    except Exception:  # noqa: BLE001 -- a provider outage degrades this hint, never crashes it.
        logger.exception("Hint generation failed for interaction %s.", interaction_id)
        return unchanged(_DEGRADED_MESSAGE)

    answer = clean_answer(result.text)
    if not answer:  # nothing usable: do not spend a hint level on it
        return unchanged(_DEGRADED_MESSAGE)
    new_status = "COMPLETED" if next_level >= max_level else "ACTIVE"
    pool = await db.pool()
    async with pool.connection() as conn:
        cursor = await conn.execute(
            """
            UPDATE hint_interactions SET current_hint_level = %s, status = %s, updated_at = now()
            WHERE interaction_id = %s AND learner_id = %s AND status = 'ACTIVE'
              AND current_hint_level = %s AND expires_at > now()
            """,
            (next_level, new_status, interaction_id, learner_id, level),
        )
    if cursor.rowcount == 0:  # a concurrent request already advanced this interaction
        return unchanged(_CONFLICT_MESSAGE)
    return HintResult(interaction_id, next_level, max_level, new_status, answer, "GROUNDED",
                      sources_payload(chunks))
