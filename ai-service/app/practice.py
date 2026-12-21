"""Practice Generation Assistance (docs/platform/11-ai-rag-architecture.md §53-55).

Scope is the temporary, session-scoped case of §54: AI-generated draft questions for self-study.
They are never stored, never published, and never promoted into the Assessment question bank
(that needs the human/governance review path in §54-55, owned by Assessment -- AGENTS.md §15).
Items deliberately carry NO answer key and nothing is marked: AI must not become an authority
on correctness or grades (AGENTS.md §15/§17), and the learner's work is never evaluated here."""
import json
import logging
import uuid
from dataclasses import dataclass

from app.grounding import BASE_SYSTEM_PROMPT, build_source_block, clean_answer, sources_payload
from app.providers.base import ModelProvider
from app.retrieval import retrieve

logger = logging.getLogger(__name__)

TYPES = ("MULTIPLE_CHOICE", "SHORT_ANSWER", "NUMERIC", "WORKED_PROBLEM", "CONCEPT_QUESTION")
MAX_ITEMS = 5
_DEGRADED_MESSAGE = "AI assistance is temporarily unavailable. You can continue reading or practising."
_NO_SOURCE_MESSAGE = "I couldn't find enough approved material to create practice questions."
_INSTRUCTION = (
    "Create practice questions for the learner about the concept, using only the approved sources. "
    f"Reply with ONLY a JSON object: {{\"items\": [{{\"type\": one of {list(TYPES)}, "
    '"prompt": "the question", "options": ["..."] only for MULTIPLE_CHOICE}]}. '
    "Do NOT include answers, solutions, hints, or marking guidance. Questions must be answerable "
    "from the sources."
)


@dataclass(frozen=True)
class PracticeResult:
    generation_id: str
    items: list[dict] | None
    message: str | None
    grounding_status: str
    sources: list[dict]


def parse_items(text: str, requested_type: str | None, limit: int) -> list[dict] | None:
    """Strict: any malformed item rejects the whole response; never partially trusted."""
    try:
        data = json.loads(text[text.index("{"):text.rindex("}") + 1])
        raw = data["items"]
    except (ValueError, KeyError, TypeError, json.JSONDecodeError):
        return None
    if not isinstance(raw, list) or not raw:
        return None
    items = []
    for entry in raw[:limit]:
        if not isinstance(entry, dict) or entry.get("type") not in TYPES:
            return None
        if requested_type and entry["type"] != requested_type:
            return None
        prompt = entry.get("prompt")
        if not isinstance(prompt, str) or not clean_answer(prompt):
            return None
        item = {"type": entry["type"], "prompt": clean_answer(prompt)}
        if entry["type"] == "MULTIPLE_CHOICE":
            options = entry.get("options")
            if (not isinstance(options, list) or not 2 <= len(options) <= 6
                    or not all(isinstance(o, str) and clean_answer(o) for o in options)):
                return None
            item["options"] = [clean_answer(o) for o in options]
        items.append(item)
    return items


async def generate(provider: ModelProvider | None, *, concept_id: str, count: int = 3,
                   item_type: str | None = None) -> PracticeResult:
    generation_id = str(uuid.uuid4())
    count = max(1, min(count, MAX_ITEMS))
    if item_type is not None and item_type not in TYPES:
        item_type = None

    def degraded(message: str) -> PracticeResult:
        return PracticeResult(generation_id, None, message, "INSUFFICIENT_CONTEXT", [])

    if provider is None:
        return degraded(_DEGRADED_MESSAGE)
    try:
        chunks = await retrieve(provider, "practice questions", concept_id=concept_id)
    except Exception:  # noqa: BLE001 -- an embedding-provider outage degrades, never crashes.
        logger.exception("Practice retrieval failed for generation %s.", generation_id)
        return degraded(_DEGRADED_MESSAGE)
    if not chunks:
        return degraded(_NO_SOURCE_MESSAGE)

    wanted = (f"Create {count} question(s)" + (f", all of type {item_type}." if item_type else ".")
              + " Use plain text inside the JSON strings: no LaTeX, no Markdown.")
    try:
        result = await provider.generate(f"{BASE_SYSTEM_PROMPT}\n\n{_INSTRUCTION}",
                                          f"{build_source_block(chunks)}\n\n{wanted}",
                                          json_output=True)
    except Exception:  # noqa: BLE001 -- a provider outage degrades this response, never crashes it.
        logger.exception("Practice generation failed for generation %s.", generation_id)
        return degraded(_DEGRADED_MESSAGE)

    items = parse_items(result.text, item_type, count)
    if items is None:
        logger.warning("Practice output was not the expected shape for %s.", generation_id)
        return degraded(_DEGRADED_MESSAGE)
    return PracticeResult(generation_id, items, None, "GROUNDED", sources_payload(chunks))
