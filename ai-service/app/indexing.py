"""Chunk + embed + persist already-published Knowledge content. Knowledge Service remains
authoritative for the content itself (AGENTS.md §7/§79); this module only ever builds a derived,
rebuildable retrieval index (docs/platform/11-ai-rag-architecture.md §27)."""
import hashlib
import logging

from pgvector import Vector

from app import db, knowledge_client
from app.chunking import chunk_text
from app.providers import default_provider

logger = logging.getLogger(__name__)


async def index_concept(payload: dict) -> int:
    concept_id = payload["conceptId"]
    version = int(payload.get("version", 1))
    concept = await knowledge_client.fetch_concept(concept_id)
    if concept is None:
        logger.info("Concept %s unavailable at fetch time; skipping indexing.", concept_id)
        return 0
    text = "\n\n".join(part for part in [concept.get("name"), concept.get("description")] if part)
    pieces = chunk_text(text) or ([text] if text else [])
    return await _upsert_chunks(
        source_type="CONCEPT", source_id=concept_id, source_version=version, pieces=pieces,
        resource_id=None, concept_id=concept_id, title=concept.get("name"),
        # Curriculum browsing is a public read surface (permitAll GET) -- PUBLIC is the accurate
        # classification; Concepts carry no explicit access_classification field of their own.
        access_classification="PUBLIC",
    )


async def index_resource(payload: dict) -> int:
    resource_id = payload["resourceId"]
    version = int(payload.get("version", 1))
    metadata = await knowledge_client.fetch_resource_metadata(resource_id)
    if metadata is None:
        logger.info("Resource %s unavailable at fetch time; skipping indexing.", resource_id)
        return 0
    content = await knowledge_client.fetch_resource_content(resource_id)
    if not content:
        logger.info("Resource %s has no indexable content yet; skipping.", resource_id)
        return 0
    pieces = chunk_text(content)
    return await _upsert_chunks(
        source_type="RESOURCE", source_id=resource_id, source_version=version, pieces=pieces,
        resource_id=resource_id, concept_id=None, title=metadata.get("title"),
        access_classification=metadata.get("accessClassification", "AUTHENTICATED"),
    )


async def _upsert_chunks(*, source_type: str, source_id: str, source_version: int,
                          pieces: list[str], resource_id: str | None, concept_id: str | None,
                          title: str | None, access_classification: str) -> int:
    if not pieces:
        return 0
    provider = default_provider()
    embeddings: list[list[float] | None]
    if provider is not None:
        try:
            embeddings = await provider.embed(pieces)
        except Exception:  # noqa: BLE001 -- a provider outage degrades indexing, never crashes it.
            logger.exception("Embedding failed for %s %s; storing as PENDING.",
                              source_type, source_id)
            embeddings = [None] * len(pieces)
    else:
        embeddings = [None] * len(pieces)

    pool = await db.pool()
    async with pool.connection() as conn:
        async with conn.transaction():
            for index, (text, vector) in enumerate(zip(pieces, embeddings)):
                content_hash = hashlib.sha256(text.encode("utf-8")).hexdigest()
                status = "EMBEDDED" if vector is not None else "PENDING"
                await conn.execute(
                    """
                    INSERT INTO chunks
                        (source_type, source_id, source_version, chunk_index, resource_id,
                         concept_id, title, access_classification, content, content_hash,
                         embedding_model, embedding_version, embedding, embedding_status,
                         updated_at)
                    VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, now())
                    ON CONFLICT (source_type, source_id, source_version, chunk_index)
                    DO UPDATE SET
                        resource_id = EXCLUDED.resource_id,
                        concept_id = EXCLUDED.concept_id,
                        title = EXCLUDED.title,
                        access_classification = EXCLUDED.access_classification,
                        content = EXCLUDED.content,
                        content_hash = EXCLUDED.content_hash,
                        embedding_model = EXCLUDED.embedding_model,
                        embedding_version = EXCLUDED.embedding_version,
                        embedding = EXCLUDED.embedding,
                        embedding_status = EXCLUDED.embedding_status,
                        updated_at = now()
                    """,
                    (source_type, source_id, source_version, index, resource_id, concept_id,
                     title, access_classification, text, content_hash,
                     provider.embedding_model if vector is not None else None,
                     1 if vector is not None else None,
                     # psycopg's pgvector dumper only recognises Vector/ndarray, never a bare
                     # Python list -- None stays None either way (a PENDING chunk with no
                     # embedding yet).
                     Vector(vector) if vector is not None else None, status),
                )
            # Safe shrink: a shorter re-chunking of the same logical source must not leave
            # stale higher-index chunks behind (still "no duplicate logical chunks" -- this
            # removes indices that no longer exist, it never duplicates a surviving one).
            await conn.execute(
                """
                DELETE FROM chunks WHERE source_type = %s AND source_id = %s
                    AND source_version = %s AND chunk_index >= %s
                """,
                (source_type, source_id, source_version, len(pieces)),
            )
    return len(pieces)


async def embed_pending(batch_size: int = 16, max_batches: int = 1000) -> int:
    """Embeds chunks that have no embedding yet, or one from a different model than the active
    provider's (a model or provider switch), in small batches. Safe to run repeatedly and
    concurrently with indexing: each row update is guarded by the content hash it embedded."""
    provider = default_provider()
    if provider is None:
        return 0
    pool = await db.pool()
    done = 0
    for _ in range(max_batches):
        async with pool.connection() as conn:
            cursor = await conn.execute(
                """
                SELECT id, content, content_hash FROM chunks
                WHERE embedding_status <> 'EMBEDDED' OR embedding_model IS DISTINCT FROM %s
                ORDER BY id LIMIT %s
                """, (provider.embedding_model, batch_size))
            rows = await cursor.fetchall()
        if not rows:
            break
        vectors = await provider.embed([row[1] for row in rows])
        async with pool.connection() as conn, conn.transaction():
            for (chunk_id, _content, content_hash), vector in zip(rows, vectors):
                await conn.execute(
                    """
                    UPDATE chunks SET embedding = %s, embedding_model = %s, embedding_version = 1,
                        embedding_status = 'EMBEDDED', updated_at = now()
                    WHERE id = %s AND content_hash = %s
                    """, (Vector(vector), provider.embedding_model, chunk_id, content_hash))
        done += len(rows)
    if done:
        logger.info("Embedded %s pending chunk(s) with %s.", done, provider.embedding_model)
    return done
