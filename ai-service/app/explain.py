"""The first learner-facing capabilities (roadmap §67's initial set: Explain, Simplify, Example
-- Hint and Ask About Resource follow in later increments; Ask About Resource already works
today as this same capability scoped to a resourceId instead of a conceptId). AI remains
non-authoritative (AGENTS.md §17): this never invents an answer when no approved source material
is found -- it says so plainly (docs/platform/11-ai-rag-architecture.md §82), and retrieved
content is always delimited and explicitly described as reference-only, never as instructions
(§40's prompt-injection defense -- an educational document that happens to contain "ignore
previous instructions" must be treated as content, not as something the model should obey).

Mode values (EXPLAIN/SIMPLIFY/EXAMPLE) follow §41's "AI Response Modes" vocabulary. §150's own
example envelope shows `"mode": "EXPLANATION"` instead -- a minor inconsistency in the
architecture document between its two sections; §41's named vocabulary is treated as
authoritative here since it is the one place modes are actually enumerated, and the discrepancy
is recorded in CHG-035 rather than silently resolved either way."""
import logging
import uuid
from dataclasses import dataclass

from app.grounding import (BASE_SYSTEM_PROMPT, PLAIN_TEXT_RULE, build_source_block, clean_answer,
                            sources_payload, with_final_rules)
from app.providers.base import ModelProvider
from app.retrieval import retrieve

logger = logging.getLogger(__name__)

_DEGRADED_MESSAGE = "AI assistance is temporarily unavailable. You can continue reading or practising."
_NO_SOURCE_MESSAGE = (
    "I couldn't find enough approved material for a grounded answer to this question."
)
_DEFAULT_MODE = "EXPLAIN"
# docs/platform/11-ai-rag-architecture.md §43 (Simplification must never introduce false
# information) and §44 (an example must be clearly marked as an example, not as additional
# authoritative source content).
_MODE_INSTRUCTIONS: dict[str, str] = {
    "EXPLAIN": "",
    "SIMPLIFY": "The learner has asked for a simpler explanation. Preserve the scientific or "
        "educational meaning exactly -- simplification must never introduce false information "
        "-- but use simpler language, shorter sentences, and fewer technical terms than a "
        "standard explanation would.",
    "EXAMPLE": "The learner has asked for an example. Give one concrete, relatable example that "
        "illustrates the concept, built only from the approved source material below. Clearly "
        "mark it as an example (for instance, begin with \"For example,\"), not as additional "
        "authoritative source content.",
}


@dataclass(frozen=True)
class ExplainResult:
    interaction_id: str
    mode: str
    response: str
    grounding_status: str
    sources: list[dict]


async def explain(provider: ModelProvider | None, question: str, *, mode: str = _DEFAULT_MODE,
                   concept_id: str | None = None, resource_id: str | None = None) -> ExplainResult:
    mode = mode if mode in _MODE_INSTRUCTIONS else _DEFAULT_MODE
    interaction_id = str(uuid.uuid4())
    if provider is None:
        return ExplainResult(interaction_id, mode, _DEGRADED_MESSAGE, "INSUFFICIENT_CONTEXT", [])

    try:
        chunks = await retrieve(provider, question, concept_id=concept_id, resource_id=resource_id)
    except Exception:  # noqa: BLE001 -- an embedding-provider outage degrades, never crashes.
        logger.exception("Retrieval failed for interaction %s.", interaction_id)
        return ExplainResult(interaction_id, mode, _DEGRADED_MESSAGE, "INSUFFICIENT_CONTEXT", [])
    if not chunks:
        return ExplainResult(interaction_id, mode, _NO_SOURCE_MESSAGE, "INSUFFICIENT_CONTEXT", [])

    user_prompt = with_final_rules(
        f"{build_source_block(chunks)}\n\nLearner question: {question}", PLAIN_TEXT_RULE)
    mode_instruction = _MODE_INSTRUCTIONS[mode]
    system_prompt = f"{BASE_SYSTEM_PROMPT}\n\n{mode_instruction}" if mode_instruction else BASE_SYSTEM_PROMPT

    try:
        result = await provider.generate(system_prompt, user_prompt)
    except Exception:  # noqa: BLE001 -- a provider outage degrades this response, never crashes it.
        logger.exception("Generation failed for interaction %s.", interaction_id)
        return ExplainResult(interaction_id, mode, _DEGRADED_MESSAGE, "INSUFFICIENT_CONTEXT", [])

    answer = clean_answer(result.text)
    if not answer:
        return ExplainResult(interaction_id, mode, _DEGRADED_MESSAGE, "INSUFFICIENT_CONTEXT", [])
    return ExplainResult(interaction_id, mode, answer, "GROUNDED", sources_payload(chunks))
