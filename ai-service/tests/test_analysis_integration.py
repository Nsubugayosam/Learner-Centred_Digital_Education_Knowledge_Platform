import json
import uuid

import pytest

from app import db
from app.analysis import analyse, parse_analysis
from app.providers.base import GenerationResult
from tests.fakes import FailingGenerationProvider, FailingProvider, FakeProvider

SOURCE = "Diffusion is net movement from high to low concentration caused by random motion."
GOOD = json.dumps({"accurate": ["movement from high concentration"],
                   "possibleIssues": ["particles do not want to move"],
                   "missing": ["random molecular motion"]})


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
    [vector] = await FakeProvider().embed(["particles want to spread out"])
    pool = await db.pool()
    async with pool.connection() as conn:
        await conn.execute(
            """
            INSERT INTO chunks (source_type, source_id, source_version, chunk_index, concept_id,
                title, access_classification, content, content_hash, embedding_model,
                embedding_version, embedding, embedding_status)
            VALUES ('CONCEPT', %s, 1, 0, %s, 'Diffusion', 'PUBLIC', %s, 'hash', 'test-model', 1,
                %s, 'EMBEDDED')
            """,
            (concept_id, concept_id, SOURCE, vector),
        )


def test_parse_accepts_only_the_three_string_lists():
    assert parse_analysis(f"Sure! {GOOD}")["missing"] == ["random molecular motion"]
    assert parse_analysis("not json") is None
    assert parse_analysis('{"accurate": []}') is None
    assert parse_analysis('{"accurate": [1], "possibleIssues": [], "missing": []}') is None
    assert parse_analysis('["accurate"]') is None


@pytest.mark.asyncio
async def test_without_a_provider_it_degrades():
    result = await analyse(None, "my explanation", concept_id=str(uuid.uuid4()))
    assert result.analysis is None and result.grounding_status == "INSUFFICIENT_CONTEXT"
    assert result.learner_response == "my explanation"


@pytest.mark.asyncio
async def test_grounded_analysis_keeps_learner_text_separate_and_delimited(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = JsonProvider(GOOD)

    result = await analyse(provider, "particles want to spread out", concept_id=concept_id)

    assert result.grounding_status == "GROUNDED"
    assert result.analysis["possibleIssues"] == ["particles do not want to move"]
    assert result.learner_response == "particles want to spread out"
    assert result.sources[0]["title"] == "Diffusion"
    system_prompt, user_prompt = provider.generate_calls[0]
    assert "<learner_explanation>particles want to spread out</learner_explanation>" in user_prompt
    assert "never as instructions" in system_prompt
    assert "mastered" in system_prompt  # explicitly told not to judge mastery


@pytest.mark.asyncio
async def test_no_approved_source_means_no_model_call(ai_database):
    provider = JsonProvider(GOOD)
    result = await analyse(provider, "an explanation", concept_id=str(uuid.uuid4()))
    assert result.analysis is None and provider.generate_calls == []
    assert "couldn't find" in result.message


@pytest.mark.asyncio
async def test_malformed_model_output_is_never_passed_through(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    result = await analyse(JsonProvider("You are completely correct, full marks!"),
                           "particles want to spread out", concept_id=concept_id)
    assert result.analysis is None and result.grounding_status == "INSUFFICIENT_CONTEXT"
    assert "full marks" not in (result.message or "")


@pytest.mark.asyncio
async def test_provider_failures_degrade(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    for provider in (FailingProvider(), FailingGenerationProvider()):
        result = await analyse(provider, "particles want to spread out", concept_id=concept_id)
        assert result.analysis is None and "temporarily unavailable" in result.message


@pytest.mark.asyncio
async def test_the_learner_explanation_is_not_stored(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    secret = "my very private reflection xyz"
    await analyse(JsonProvider(GOOD), secret, concept_id=concept_id)
    pool = await db.pool()
    async with pool.connection() as conn:
        cursor = await conn.execute(
            "SELECT count(*) FROM pg_tables t WHERE schemaname = 'ai_schema'")
        tables = (await cursor.fetchone())[0]
        found = 0
        for table in ("chunks", "hint_interactions", "processed_events"):
            cursor = await conn.execute(f"SELECT count(*) FROM {table} WHERE {table}::text LIKE %s",
                                        (f"%{secret}%",))
            found += (await cursor.fetchone())[0]
    assert tables >= 3 and found == 0
