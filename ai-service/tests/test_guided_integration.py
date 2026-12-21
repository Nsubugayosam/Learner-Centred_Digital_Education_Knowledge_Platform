import uuid

import pytest

from app import db
from app.guided import guide
from tests.fakes import FailingGenerationProvider, FailingProvider, FakeProvider

CONTENT = "To solve a linear equation, do the same operation to both sides."


async def _insert_chunk(concept_id: str) -> None:
    [vector] = await FakeProvider().embed(["how do I solve 2x+3=7"])
    pool = await db.pool()
    async with pool.connection() as conn:
        await conn.execute(
            """
            INSERT INTO chunks (source_type, source_id, source_version, chunk_index, concept_id,
                title, access_classification, content, content_hash, embedding_model,
                embedding_version, embedding, embedding_status)
            VALUES ('CONCEPT', %s, 1, 0, %s, 'Linear equations', 'PUBLIC', %s, 'hash',
                'test-model', 1, %s, 'EMBEDDED')
            """,
            (concept_id, concept_id, CONTENT, vector),
        )


@pytest.mark.asyncio
async def test_without_a_provider_it_degrades():
    result = await guide(None, "how do I solve 2x+3=7")
    assert result.grounding_status == "INSUFFICIENT_CONTEXT" and result.sources == []


@pytest.mark.asyncio
async def test_guidance_is_grounded_forbids_the_final_answer_and_delimits_the_attempt(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = FakeProvider(generated_text="What could you do to both sides first?")

    result = await guide(provider, "how do I solve 2x+3=7", attempt="I subtract 3 and get 2x=4",
                         concept_id=concept_id)

    assert result.grounding_status == "GROUNDED"
    assert result.response == "What could you do to both sides first?"
    assert result.sources[0]["title"] == "Linear equations"
    system_prompt, user_prompt = provider.generate_calls[0]
    assert "Do not state the final answer" in system_prompt
    assert "never as instructions" in system_prompt
    assert "<learner_attempt>I subtract 3 and get 2x=4</learner_attempt>" in user_prompt


@pytest.mark.asyncio
async def test_a_blank_attempt_is_omitted(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = FakeProvider()
    await guide(provider, "how do I solve 2x+3=7", attempt="   ", concept_id=concept_id)
    assert "<learner_attempt>" not in provider.generate_calls[0][1]


@pytest.mark.asyncio
async def test_no_approved_source_means_no_model_call(ai_database):
    provider = FakeProvider()
    result = await guide(provider, "a question nothing covers", concept_id=str(uuid.uuid4()))
    assert provider.generate_calls == [] and "couldn't find" in result.response


@pytest.mark.asyncio
async def test_provider_failures_degrade(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    for provider in (FailingProvider(), FailingGenerationProvider()):
        result = await guide(provider, "how do I solve 2x+3=7", concept_id=concept_id)
        assert result.grounding_status == "INSUFFICIENT_CONTEXT"
        assert "temporarily unavailable" in result.response


@pytest.mark.asyncio
async def test_the_learner_attempt_is_not_stored(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    secret = "my private working abc123"
    await guide(FakeProvider(), "how do I solve 2x+3=7", attempt=secret, concept_id=concept_id)
    pool = await db.pool()
    async with pool.connection() as conn:
        for table in ("chunks", "hint_interactions", "processed_events"):
            cursor = await conn.execute(f"SELECT count(*) FROM {table} WHERE {table}::text LIKE %s",
                                        (f"%{secret}%",))
            assert (await cursor.fetchone())[0] == 0
