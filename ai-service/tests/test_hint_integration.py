import asyncio
import uuid

import pytest

from app import db
from app.hint import HintInteractionMismatch, HintInteractionNotFound, hint
from tests.fakes import FailingGenerationProvider, FailingProvider, FakeProvider

CONTENT = "Osmosis moves water across a membrane."


async def _insert_chunk(concept_id: str) -> None:
    [vector] = await FakeProvider().embed([CONTENT])
    pool = await db.pool()
    async with pool.connection() as conn:
        await conn.execute(
            """
            INSERT INTO chunks (source_type, source_id, source_version, chunk_index, concept_id,
                title, access_classification, content, content_hash, embedding_model,
                embedding_version, embedding, embedding_status)
            VALUES ('CONCEPT', %s, 1, 0, %s, 'Osmosis', 'PUBLIC', %s, 'hash', 'test-model', 1, %s,
                'EMBEDDED')
            """,
            (concept_id, concept_id, CONTENT, vector),
        )


async def _row(interaction_id: str):
    pool = await db.pool()
    async with pool.connection() as conn:
        cursor = await conn.execute(
            "SELECT current_hint_level, status, learner_id, question_id FROM hint_interactions "
            "WHERE interaction_id = %s", (interaction_id,))
        return await cursor.fetchone()


@pytest.mark.asyncio
async def test_first_request_creates_an_interaction_at_level_one(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)

    result = await hint(FakeProvider(), "learner-a", CONTENT, concept_id=concept_id)

    assert result.hint_level == 1 and result.status == "ACTIVE" and result.max_hint_level == 3
    assert result.grounding_status == "GROUNDED"
    assert (await _row(result.interaction_id))[:3] == (1, "ACTIVE", "learner-a")


@pytest.mark.asyncio
async def test_progression_advances_one_level_at_a_time_then_completes(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = FakeProvider()

    first = await hint(provider, "learner-a", CONTENT, concept_id=concept_id)
    second = await hint(provider, "learner-a", CONTENT, concept_id=concept_id,
                         interaction_id=first.interaction_id)
    third = await hint(provider, "learner-a", CONTENT, concept_id=concept_id,
                        interaction_id=first.interaction_id)

    assert [first.hint_level, second.hint_level, third.hint_level] == [1, 2, 3]
    assert [first.status, second.status, third.status] == ["ACTIVE", "ACTIVE", "COMPLETED"]
    assert "hint 2 of at most 3" in provider.generate_calls[1][0]
    assert "never state the final answer" in provider.generate_calls[2][0]


@pytest.mark.asyncio
async def test_exhausted_interaction_returns_completed_state_without_calling_the_model(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = FakeProvider()
    result = await hint(provider, "learner-a", CONTENT, concept_id=concept_id)
    for _ in range(2):
        result = await hint(provider, "learner-a", CONTENT, concept_id=concept_id,
                             interaction_id=result.interaction_id)
    calls_before = len(provider.generate_calls)

    again = await hint(provider, "learner-a", CONTENT, concept_id=concept_id,
                        interaction_id=result.interaction_id)

    assert again.hint_level == 3 and again.status == "COMPLETED"
    assert again.grounding_status == "INSUFFICIENT_CONTEXT"
    assert len(provider.generate_calls) == calls_before


@pytest.mark.asyncio
async def test_another_learner_cannot_advance_or_even_see_an_interaction(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    mine = await hint(FakeProvider(), "learner-a", CONTENT, concept_id=concept_id)

    with pytest.raises(HintInteractionNotFound):
        await hint(FakeProvider(), "learner-b", CONTENT, concept_id=concept_id,
                    interaction_id=mine.interaction_id)

    assert (await _row(mine.interaction_id))[0] == 1  # unchanged


@pytest.mark.asyncio
async def test_unknown_interaction_id_is_not_found(ai_database):
    with pytest.raises(HintInteractionNotFound):
        await hint(FakeProvider(), "learner-a", CONTENT, interaction_id=str(uuid.uuid4()))


@pytest.mark.asyncio
async def test_different_questions_on_one_concept_keep_separate_progression(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = FakeProvider()

    q1 = await hint(provider, "learner-a", CONTENT, concept_id=concept_id, question_id="q1")
    q1 = await hint(provider, "learner-a", CONTENT, concept_id=concept_id,
                     interaction_id=q1.interaction_id)
    q2 = await hint(provider, "learner-a", CONTENT, concept_id=concept_id, question_id="q2")

    assert q1.interaction_id != q2.interaction_id
    assert (q1.hint_level, q2.hint_level) == (2, 1)
    assert (await _row(q2.interaction_id))[3] == "q2"


@pytest.mark.asyncio
async def test_resumed_hint_rejects_changed_question_without_spending_a_level(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    provider = FakeProvider()
    first = await hint(provider, "learner-a", CONTENT, concept_id=concept_id)
    calls_before = len(provider.generate_calls)

    with pytest.raises(HintInteractionMismatch):
        await hint(provider, "learner-a", "A different question", concept_id=concept_id,
                   interaction_id=first.interaction_id)

    assert (await _row(first.interaction_id))[0] == 1
    assert len(provider.generate_calls) == calls_before


@pytest.mark.asyncio
@pytest.mark.parametrize("changed", [
    {"concept_id": "another-concept"},
    {"resource_id": "another-resource"},
    {"attempt_id": "another-attempt"},
    {"question_id": "another-question-id"},
])
async def test_resumed_hint_rejects_changed_context(ai_database, changed):
    provider = FakeProvider()
    first = await hint(None, "learner-a", CONTENT, concept_id="concept-a",
                       resource_id="resource-a", attempt_id="attempt-a", question_id="q-a")
    context = {"concept_id": "concept-a", "resource_id": "resource-a",
               "attempt_id": "attempt-a", "question_id": "q-a"}
    context.update(changed)

    with pytest.raises(HintInteractionMismatch):
        await hint(provider, "learner-a", CONTENT, interaction_id=first.interaction_id,
                   **context)

    assert (await _row(first.interaction_id))[0] == 0
    assert provider.generate_calls == []


@pytest.mark.asyncio
async def test_expired_hint_returns_terminal_status_without_spending_a_level(ai_database):
    first = await hint(None, "learner-a", CONTENT)
    pool = await db.pool()
    async with pool.connection() as conn:
        await conn.execute("UPDATE hint_interactions SET expires_at = now() - interval '1 second' "
                           "WHERE interaction_id = %s", (first.interaction_id,))

    expired = await hint(FakeProvider(), "learner-a", CONTENT,
                         interaction_id=first.interaction_id)

    assert expired.status == "EXPIRED" and expired.hint_level == 0
    assert (await _row(first.interaction_id))[:2] == (0, "EXPIRED")


@pytest.mark.asyncio
async def test_concurrent_requests_only_spend_one_hint_level(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    first = await hint(None, "learner-a", CONTENT, concept_id=concept_id)

    class BarrierProvider(FakeProvider):
        def __init__(self):
            super().__init__()
            self.arrivals = 0
            self.both_ready = asyncio.Event()

        async def generate(self, system_prompt, user_prompt, *, json_output=False,
                           max_output_tokens=None):
            self.arrivals += 1
            if self.arrivals == 2:
                self.both_ready.set()
            await asyncio.wait_for(self.both_ready.wait(), timeout=10)
            return await super().generate(system_prompt, user_prompt, json_output=json_output,
                                          max_output_tokens=max_output_tokens)

    provider = BarrierProvider()
    results = await asyncio.gather(
        hint(provider, "learner-a", CONTENT, concept_id=concept_id,
             interaction_id=first.interaction_id),
        hint(provider, "learner-a", CONTENT, concept_id=concept_id,
             interaction_id=first.interaction_id),
    )

    assert sorted(result.hint_level for result in results) == [0, 1]
    assert (await _row(first.interaction_id))[0] == 1


@pytest.mark.asyncio
async def test_question_id_defaults_to_a_hash_not_the_raw_question(ai_database):
    result = await hint(None, "learner-a", "a private question")
    stored = (await _row(result.interaction_id))[3]
    assert stored != "a private question" and len(stored) == 64


@pytest.mark.asyncio
async def test_no_provider_degrades_without_spending_a_level(ai_database):
    result = await hint(None, "learner-a", CONTENT)

    assert result.hint_level == 0 and result.status == "ACTIVE"
    assert result.grounding_status == "INSUFFICIENT_CONTEXT"
    assert "temporarily unavailable" in result.response


@pytest.mark.asyncio
async def test_no_approved_source_does_not_spend_a_level_or_call_the_model(ai_database):
    provider = FakeProvider()
    result = await hint(provider, "learner-a", "nothing indexed covers this")

    assert result.hint_level == 0 and provider.generate_calls == []
    assert "couldn't find" in result.response


@pytest.mark.asyncio
async def test_failed_generation_does_not_spend_a_level_and_can_be_retried(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(concept_id)
    failed = await hint(FailingGenerationProvider(), "learner-a", CONTENT, concept_id=concept_id)
    assert failed.hint_level == 0 and "temporarily unavailable" in failed.response

    retried = await hint(FakeProvider(), "learner-a", CONTENT, concept_id=concept_id,
                          interaction_id=failed.interaction_id)

    assert retried.hint_level == 1 and retried.grounding_status == "GROUNDED"


@pytest.mark.asyncio
async def test_failed_retrieval_does_not_spend_a_level(ai_database):
    result = await hint(FailingProvider(), "learner-a", CONTENT)
    assert result.hint_level == 0 and "temporarily unavailable" in result.response
