import uuid

import pytest
from pgvector import Vector

from app import db, indexing
from app.retrieval import retrieve
from tests.fakes import FakeProvider


class OtherModelProvider(FakeProvider):
    embedding_model = "other-model"


async def _insert(content: str, *, model: str | None, vector: list[float] | None) -> None:
    concept = str(uuid.uuid4())
    pool = await db.pool()
    async with pool.connection() as conn:
        await conn.execute(
            """
            INSERT INTO chunks (source_type, source_id, source_version, chunk_index, concept_id,
                title, access_classification, content, content_hash, embedding_model,
                embedding_version, embedding, embedding_status)
            VALUES ('CONCEPT', %s, 1, 0, %s, 'T', 'PUBLIC', %s, %s, %s, 1, %s, %s)
            """,
            (concept, concept, content, f"hash-{concept}", model,
             Vector(vector) if vector else None, "EMBEDDED" if vector else "PENDING"))


async def _models() -> list[tuple]:
    pool = await db.pool()
    async with pool.connection() as conn:
        cursor = await conn.execute(
            "SELECT embedding_model, embedding_status, vector_dims(embedding) FROM chunks "
            "ORDER BY id")
        return await cursor.fetchall()


@pytest.mark.asyncio
async def test_retrieval_never_compares_vectors_from_a_different_model(ai_database):
    provider = FakeProvider()
    [vector] = await provider.embed(["osmosis"])
    await _insert("osmosis", model="test-model", vector=vector)
    assert len(await retrieve(provider, "osmosis")) == 1
    assert await retrieve(OtherModelProvider(), "osmosis") == []


@pytest.mark.asyncio
async def test_the_column_accepts_any_dimension(ai_database):
    await _insert("small model", model="tiny-model", vector=[0.1, 0.2, 0.3])
    await _insert("big model", model="test-model", vector=[0.1] * 1536)
    assert [row[2] for row in await _models()] == [3, 1536]


@pytest.mark.asyncio
async def test_embed_pending_moves_pending_and_old_model_rows_onto_the_active_model(
        ai_database, monkeypatch):
    await _insert("never embedded", model=None, vector=None)
    await _insert("old model", model="old-model", vector=[0.4, 0.5])
    await _insert("already current", model="test-model", vector=[0.1] * 1536)
    monkeypatch.setattr(indexing, "default_provider", lambda: FakeProvider())

    assert await indexing.embed_pending(batch_size=1) == 2
    assert await indexing.embed_pending() == 0
    assert await _models() == [("test-model", "EMBEDDED", 1536)] * 3


@pytest.mark.asyncio
async def test_embed_pending_without_a_provider_does_nothing(ai_database, monkeypatch):
    await _insert("never embedded", model=None, vector=None)
    monkeypatch.setattr(indexing, "default_provider", lambda: None)
    assert await indexing.embed_pending() == 0
    assert (await _models())[0][1] == "PENDING"
