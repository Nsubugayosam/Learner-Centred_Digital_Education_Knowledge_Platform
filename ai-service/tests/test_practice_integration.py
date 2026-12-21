import json
import uuid

import pytest

from app import db
from app.practice import generate, parse_items
from app.providers.base import GenerationResult
from tests.fakes import FailingGenerationProvider, FailingProvider, FakeProvider

SOURCE = "Photosynthesis converts light energy into chemical energy in plants."
GOOD = json.dumps({"items": [
    {"type": "MULTIPLE_CHOICE", "prompt": "What does photosynthesis convert?",
     "options": ["light to chemical energy", "heat to light"]},
    {"type": "SHORT_ANSWER", "prompt": "Where does photosynthesis occur?"},
]})


class JsonProvider(FakeProvider):
    def __init__(self, text: str) -> None:
        super().__init__()
        self.text = text

    async def generate(self, system_prompt, user_prompt, *, json_output=False,
                       max_output_tokens=None):
        assert json_output, "structured tasks must request JSON output"
        self.generate_calls.append((system_prompt, user_prompt))
        return GenerationResult(text=self.text, model="fake-model")


async def _insert_chunk(concept_id: str) -> None:
    [vector] = await FakeProvider().embed(["practice questions"])
    pool = await db.pool()
    async with pool.connection() as conn:
        await conn.execute(
            """
            INSERT INTO chunks (source_type, source_id, source_version, chunk_index, concept_id,
                title, access_classification, content, content_hash, embedding_model,
                embedding_version, embedding, embedding_status)
            VALUES ('CONCEPT', %s, 1, 0, %s, 'Photosynthesis', 'PUBLIC', %s, 'hash',
                'test-model', 1, %s, 'EMBEDDED')
            """,
            (concept_id, concept_id, SOURCE, vector),
        )


def test_parse_accepts_well_formed_items_and_drops_nothing_silently():
    items = parse_items(f"Here: {GOOD}", None, 5)
    assert [i["type"] for i in items] == ["MULTIPLE_CHOICE", "SHORT_ANSWER"]
    assert items[0]["options"] == ["light to chemical energy", "heat to light"]
    assert "options" not in items[1]


@pytest.mark.parametrize("text", [
    "not json", '{"items": []}', '{"items": "x"}', '{"nope": 1}',
    '{"items": [{"type": "ESSAY", "prompt": "p"}]}',
    '{"items": [{"type": "SHORT_ANSWER", "prompt": " "}]}',
    '{"items": [{"type": "MULTIPLE_CHOICE", "prompt": "p", "options": ["only one"]}]}',
    '{"items": [{"type": "MULTIPLE_CHOICE", "prompt": "p"}]}',
    '{"items": ["a string"]}',
])
def test_parse_rejects_malformed_output(text):
    assert parse_items(text, None, 5) is None


def test_parse_enforces_the_requested_type_and_the_count():
    assert parse_items(GOOD, "SHORT_ANSWER", 5) is None
    assert len(parse_items(GOOD, None, 1)) == 1


def test_parse_never_passes_through_answer_fields():
    text = json.dumps({"items": [{"type": "SHORT_ANSWER", "prompt": "p", "answer": "SECRET"}]})
    assert "SECRET" not in json.dumps(parse_items(text, None, 5))


@pytest.mark.asyncio
async def test_without_a_provider_it_degrades():
    result = await generate(None, concept_id=str(uuid.uuid4()))
    assert result.items is None and result.grounding_status == "INSUFFICIENT_CONTEXT"


@pytest.mark.asyncio
async def test_grounded_generation_forbids_answers_in_the_prompt(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = JsonProvider(GOOD)

    result = await generate(provider, concept_id=concept_id, count=2)

    assert result.grounding_status == "GROUNDED" and len(result.items) == 2
    assert result.sources[0]["title"] == "Photosynthesis"
    system_prompt, user_prompt = provider.generate_calls[0]
    assert "Do NOT include answers" in system_prompt
    assert "<source" in user_prompt and "Create 2 question(s)" in user_prompt


@pytest.mark.asyncio
async def test_count_is_capped_and_unknown_type_ignored(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = JsonProvider(GOOD)
    await generate(provider, concept_id=concept_id, count=99, item_type="BOGUS")
    assert "Create 5 question(s)." in provider.generate_calls[0][1]


@pytest.mark.asyncio
async def test_no_approved_source_means_no_model_call(ai_database):
    provider = JsonProvider(GOOD)
    result = await generate(provider, concept_id=str(uuid.uuid4()))
    assert result.items is None and provider.generate_calls == []


@pytest.mark.asyncio
async def test_malformed_model_output_degrades(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    result = await generate(JsonProvider("Sure, here are some great questions!"),
                            concept_id=concept_id)
    assert result.items is None and result.grounding_status == "INSUFFICIENT_CONTEXT"


@pytest.mark.asyncio
async def test_provider_failures_degrade(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    for provider in (FailingProvider(), FailingGenerationProvider()):
        result = await generate(provider, concept_id=concept_id)
        assert result.items is None and "temporarily unavailable" in result.message


@pytest.mark.asyncio
async def test_generated_practice_is_not_stored(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    await generate(JsonProvider(GOOD), concept_id=concept_id)
    pool = await db.pool()
    async with pool.connection() as conn:
        for table in ("chunks", "hint_interactions", "processed_events"):
            cursor = await conn.execute(
                f"SELECT count(*) FROM {table} WHERE {table}::text LIKE %s",
                ("%What does photosynthesis convert%",))
            assert (await cursor.fetchone())[0] == 0
