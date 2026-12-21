-- ai_schema itself is never created here: infra/postgres provisioning already created it
-- (owned by ai_service_db_user, with database-level CREATE deliberately withheld from every
-- service role -- AGENTS.md §24-27) before this ever runs in production. A disposable test
-- database that skips that provisioning script creates ai_schema itself, as its own admin
-- bootstrap step, before calling this migration (see tests/conftest.py).

-- ai_schema.chunks: the derived RAG retrieval index (docs/platform/11-ai-rag-architecture.md
-- §27: "the index remains derived regardless of implementation"). Never treated as an
-- authoritative Knowledge record -- Knowledge Service remains authoritative for the content
-- itself (AGENTS.md §7/§79).
--
-- Safe re-indexing without duplicate logical chunks (step 5): the logical identity of a chunk
-- is (source_type, source_id, source_version, chunk_index), enforced by the UNIQUE constraint
-- below. The indexer always upserts on this key (ON CONFLICT DO UPDATE), so re-delivering the
-- same ConceptPublished/ResourcePublished event -- or an explicit admin re-index -- can never
-- create a second row for the same logical chunk; it only ever refreshes the existing one.
--
-- embedding_status separates "chunk stored" from "chunk searchable": when no OPENAI_API_KEY is
-- configured (ADR 0004), chunks are still stored as PENDING with their content and provenance
-- intact, just not yet embedded -- retrieval only ever reads EMBEDDED rows, so a missing key
-- degrades retrieval quality (fewer/no results) rather than breaking indexing or crashing.
CREATE TABLE chunks (
    id BIGSERIAL PRIMARY KEY,
    source_type TEXT NOT NULL CHECK (source_type IN ('CONCEPT', 'RESOURCE')),
    source_id UUID NOT NULL,
    source_version INTEGER NOT NULL,
    chunk_index INTEGER NOT NULL,
    resource_id UUID,
    concept_id UUID,
    title TEXT,
    access_classification TEXT NOT NULL CHECK (access_classification IN ('PUBLIC', 'AUTHENTICATED')),
    published_status TEXT NOT NULL DEFAULT 'PUBLISHED',
    content TEXT NOT NULL,
    content_hash TEXT NOT NULL,
    embedding_model TEXT,
    embedding_version INTEGER,
    embedding public.vector(1536),
    embedding_status TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (embedding_status IN ('PENDING', 'EMBEDDED', 'FAILED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_chunks_logical_identity UNIQUE (source_type, source_id, source_version, chunk_index)
);
CREATE INDEX idx_chunks_source ON chunks (source_type, source_id);
CREATE INDEX idx_chunks_embedding_status ON chunks (embedding_status);

-- Kafka delivery can duplicate a message; this is the same idempotent-consumer convention every
-- other service uses (a unique constraint, never an application-level existence check).
CREATE TABLE processed_events (
    event_id UUID PRIMARY KEY,
    event_type TEXT NOT NULL,
    aggregate_id UUID NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
