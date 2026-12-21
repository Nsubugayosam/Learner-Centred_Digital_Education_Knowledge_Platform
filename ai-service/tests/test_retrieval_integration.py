import uuid

import pytest

from app import db, retrieval
from tests.fakes import FakeProvider


async def _insert_chunk(*, source_type: str, source_id: str, concept_id=None, resource_id=None,
                         content: str, access_classification: str, embedding_status: str,
                         chunk_index: int = 0, source_version: int = 1) -> None:
    vector = None
    if embedding_status == "EMBEDDED":
        provider = FakeProvider()
        [vector] = await provider.embed([content])
    pool = await db.pool()
    async with pool.connection() as conn:
        await conn.execute(
            """
            INSERT INTO chunks (source_type, source_id, source_version, chunk_index, resource_id,
                concept_id, title, access_classification, content, content_hash,
                embedding_model, embedding_version, embedding, embedding_status)
            VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,'hash','test-model',1,%s,%s)
            """,
            (source_type, source_id, source_version, chunk_index, resource_id, concept_id,
             "Title", access_classification, content, vector, embedding_status),
        )


@pytest.mark.asyncio
async def test_retrieval_only_returns_embedded_chunks(ai_database):
    concept_id = str(uuid.uuid4())
    await _insert_chunk(source_type="CONCEPT", source_id=concept_id, concept_id=concept_id,
                         content="Embedded and approved content.",
                         access_classification="PUBLIC", embedding_status="EMBEDDED")
    await _insert_chunk(source_type="CONCEPT", source_id=concept_id, concept_id=concept_id,
                         content="Still pending, never embedded.",
                         access_classification="PUBLIC", embedding_status="PENDING",
                         chunk_index=1)

    provider = FakeProvider()
    results = await retrieval.retrieve(provider, "What is this about?")

    assert len(results) == 1
    assert results[0].content == "Embedded and approved content."


@pytest.mark.asyncio
async def test_retrieval_filters_by_requested_concept_id(ai_database):
    concept_a, concept_b = str(uuid.uuid4()), str(uuid.uuid4())
    await _insert_chunk(source_type="CONCEPT", source_id=concept_a, concept_id=concept_a,
                         content="Content about concept A.", access_classification="PUBLIC",
                         embedding_status="EMBEDDED")
    await _insert_chunk(source_type="CONCEPT", source_id=concept_b, concept_id=concept_b,
                         content="Content about concept B.", access_classification="PUBLIC",
                         embedding_status="EMBEDDED")

    provider = FakeProvider()
    results = await retrieval.retrieve(provider, "question", concept_id=concept_a)

    assert len(results) == 1
    assert results[0].concept_id == concept_a


@pytest.mark.asyncio
async def test_retrieval_filters_by_requested_resource_id(ai_database):
    resource_a, resource_b = str(uuid.uuid4()), str(uuid.uuid4())
    await _insert_chunk(source_type="RESOURCE", source_id=resource_a, resource_id=resource_a,
                         content="Resource A content.", access_classification="PUBLIC",
                         embedding_status="EMBEDDED")
    await _insert_chunk(source_type="RESOURCE", source_id=resource_b, resource_id=resource_b,
                         content="Resource B content.", access_classification="PUBLIC",
                         embedding_status="EMBEDDED")

    provider = FakeProvider()
    results = await retrieval.retrieve(provider, "question", resource_id=resource_b)

    assert len(results) == 1
    assert results[0].resource_id == resource_b


@pytest.mark.asyncio
async def test_retrieval_orders_by_semantic_similarity_to_the_question(ai_database):
    concept_id = str(uuid.uuid4())
    # The fake embedding is a deterministic function of text content; querying with the exact
    # same text as a stored chunk must retrieve that chunk first (distance 0).
    await _insert_chunk(source_type="CONCEPT", source_id=concept_id, concept_id=concept_id,
                         content="Completely unrelated filler text.",
                         access_classification="PUBLIC", embedding_status="EMBEDDED")
    await _insert_chunk(source_type="CONCEPT", source_id=concept_id, concept_id=concept_id,
                         content="The exact question text repeated as content.",
                         access_classification="PUBLIC", embedding_status="EMBEDDED",
                         chunk_index=1)

    provider = FakeProvider()
    results = await retrieval.retrieve(provider, "The exact question text repeated as content.",
                                        concept_id=concept_id, limit=1)

    assert len(results) == 1
    assert results[0].content == "The exact question text repeated as content."
