import uuid

import pytest

from app import db, indexing
from tests.fakes import FakeProvider


@pytest.fixture(autouse=True)
def fake_provider(monkeypatch):
    provider = FakeProvider()
    monkeypatch.setattr(indexing, "default_provider", lambda: provider)
    return provider


async def _chunk_rows(source_type: str, source_id: str) -> list[tuple]:
    pool = await db.pool()
    async with pool.connection() as conn, conn.cursor() as cur:
        await cur.execute(
            """
            SELECT chunk_index, content, embedding_status, access_classification
            FROM chunks WHERE source_type = %s AND source_id = %s ORDER BY chunk_index
            """,
            (source_type, source_id),
        )
        return await cur.fetchall()


@pytest.mark.asyncio
async def test_index_concept_stores_an_embedded_public_chunk(ai_database, monkeypatch):
    concept_id = str(uuid.uuid4())

    # fetch_concept is awaited in indexing.py, so the stub must be a coroutine function.
    async def fake_fetch_concept(cid):
        assert cid == concept_id
        return {"id": concept_id, "name": "Osmosis",
                "description": "Water moves across a membrane."}
    monkeypatch.setattr("app.indexing.knowledge_client.fetch_concept", fake_fetch_concept)

    count = await indexing.index_concept({"conceptId": concept_id, "version": 1})

    assert count == 1
    rows = await _chunk_rows("CONCEPT", concept_id)
    assert len(rows) == 1
    assert "Osmosis" in rows[0][1]
    assert rows[0][2] == "EMBEDDED"
    assert rows[0][3] == "PUBLIC"


@pytest.mark.asyncio
async def test_index_concept_skips_cleanly_when_concept_is_unavailable(ai_database, monkeypatch):
    concept_id = str(uuid.uuid4())
    async def fake_fetch_concept(cid):
        return None
    monkeypatch.setattr("app.indexing.knowledge_client.fetch_concept", fake_fetch_concept)

    count = await indexing.index_concept({"conceptId": concept_id, "version": 1})

    assert count == 0
    assert await _chunk_rows("CONCEPT", concept_id) == []


@pytest.mark.asyncio
async def test_index_resource_stores_chunks_with_its_access_classification(ai_database, monkeypatch):
    resource_id = str(uuid.uuid4())
    async def fake_metadata(rid):
        return {"id": resource_id, "title": "Linear Equations", "accessClassification": "AUTHENTICATED"}
    async def fake_content(rid):
        return "Paragraph one about equations.\n\nParagraph two with more detail."
    monkeypatch.setattr("app.indexing.knowledge_client.fetch_resource_metadata", fake_metadata)
    monkeypatch.setattr("app.indexing.knowledge_client.fetch_resource_content", fake_content)

    count = await indexing.index_resource({"resourceId": resource_id, "version": 1})

    assert count == 1  # both paragraphs fit in one chunk at the default budget
    rows = await _chunk_rows("RESOURCE", resource_id)
    assert rows[0][2] == "EMBEDDED"
    assert rows[0][3] == "AUTHENTICATED"


@pytest.mark.asyncio
async def test_reindexing_the_same_source_never_creates_duplicate_logical_chunks(ai_database, monkeypatch):
    concept_id = str(uuid.uuid4())
    async def fake_fetch_concept(cid):
        return {"id": concept_id, "name": "Fractions", "description": "Parts of a whole."}
    monkeypatch.setattr("app.indexing.knowledge_client.fetch_concept", fake_fetch_concept)

    await indexing.index_concept({"conceptId": concept_id, "version": 1})
    await indexing.index_concept({"conceptId": concept_id, "version": 1})
    await indexing.index_concept({"conceptId": concept_id, "version": 1})

    rows = await _chunk_rows("CONCEPT", concept_id)
    assert len(rows) == 1  # re-indexing upserts the same logical chunk, never duplicates it


@pytest.mark.asyncio
async def test_reindexing_with_fewer_chunks_drops_the_stale_higher_index_rows(ai_database, monkeypatch):
    resource_id = str(uuid.uuid4())
    long_content = "\n\n".join(f"Paragraph {i} " + "x" * 1100 for i in range(3))
    short_content = "Just one short paragraph now."

    calls = {"content": long_content}
    async def fake_metadata(rid):
        return {"id": resource_id, "title": "Shrinking Resource", "accessClassification": "PUBLIC"}
    async def fake_content(rid):
        return calls["content"]
    monkeypatch.setattr("app.indexing.knowledge_client.fetch_resource_metadata", fake_metadata)
    monkeypatch.setattr("app.indexing.knowledge_client.fetch_resource_content", fake_content)

    first_count = await indexing.index_resource({"resourceId": resource_id, "version": 1})
    assert first_count == 3
    assert len(await _chunk_rows("RESOURCE", resource_id)) == 3

    calls["content"] = short_content
    second_count = await indexing.index_resource({"resourceId": resource_id, "version": 1})
    assert second_count == 1

    rows = await _chunk_rows("RESOURCE", resource_id)
    assert len(rows) == 1
    assert rows[0][0] == 0
    assert "Just one short paragraph now." in rows[0][1]


@pytest.mark.asyncio
async def test_indexing_without_a_provider_stores_pending_chunks_not_crashing(ai_database, monkeypatch):
    monkeypatch.setattr(indexing, "default_provider", lambda: None)
    concept_id = str(uuid.uuid4())
    async def fake_fetch_concept(cid):
        return {"id": concept_id, "name": "Degraded", "description": "No provider configured."}
    monkeypatch.setattr("app.indexing.knowledge_client.fetch_concept", fake_fetch_concept)

    count = await indexing.index_concept({"conceptId": concept_id, "version": 1})

    assert count == 1
    rows = await _chunk_rows("CONCEPT", concept_id)
    assert rows[0][2] == "PENDING"
