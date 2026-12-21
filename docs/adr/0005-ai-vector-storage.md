# ADR 0005: RAG vector storage is PostgreSQL + pgvector in a new ai_schema

Date: 2026-10-23. Status: Accepted by explicit project-owner instruction (Phase 5 kickoff).

## Context

`docs/platform/11-ai-rag-architecture.md` §27 states three options without mandating one:
"PostgreSQL vector extension; dedicated vector database; search platform with vector support,"
adding "the architecture does not mandate one storage technology yet." AGENTS.md §80 separately
flags "Vector Database" as a technology requiring justification before adoption, and §68 lists
"adding a vector database" as an architectural decision needing an ADR. The database strategy
already in force for every other service (AGENTS.md §24) is one physical PostgreSQL instance with
schema-per-service; introducing a second, separate database product for `ai-service` alone would
be the first exception to that strategy, so it needed a real decision rather than a default.

## Decision

The project owner selected **PostgreSQL with the `pgvector` extension**, in a new `ai_schema`
inside the existing single `education_platform_db` instance — not a separate standalone vector
database product.

This keeps `ai-service` inside the already-established "one physical PostgreSQL database, schema
per service" strategy (AGENTS.md §24-27): no cross-schema SQL, no cross-service foreign keys, its
own least-privilege database role (`ai_service_db_user`) provisioned through the same guarded
`infra/postgres/provision-service-users.sql` script every other service already uses. No new
infrastructure component, no new operational surface (backup/monitoring/networking) beyond what
is already running, consistent with AGENTS.md §81 ("prefer simple architecture until evidence
requires more").

The retrieval index remains derived data in every sense the architecture document requires
(§171: "Retrieval Index: Derived") — it is rebuildable from the authoritative Curriculum/Library
sources and is never treated as those sources' own record.

## Alternatives considered

**A dedicated vector database** (e.g. Qdrant, Weaviate, Milvus) would likely out-perform pgvector
at very large index sizes or with advanced ANN-index tuning needs, but the platform has indexed
zero chunks so far — adopting a second database product before pgvector is demonstrated
insufficient would be exactly the "technology-driven scope" AGENTS.md §80 warns against. If a
genuine scale or latency need appears later, this ADR does not foreclose revisiting the decision;
it only rejects adopting the heavier option speculatively now.

**A search platform with vector support** (e.g. Elasticsearch/OpenSearch) was not separately
offered, for the same reason — AGENTS.md §80 names Elasticsearch explicitly as needing
justification, and no justification exists yet.

## Consequences

Chunk storage, embedding vectors, and source-provenance metadata (`chunk_id`, `source_type`,
`source_id`, `source_version`, `resource_id`, `concept_id`, `access_classification`,
`published_status`, `embedding_model`, `embedding_version` — the exact fields
`docs/platform/11-ai-rag-architecture.md` §14 requires) all live in `ai_schema` tables, migrated
and owned exclusively by `ai-service`, exactly like every other service's schema. If retrieval
volume or latency ever genuinely requires a dedicated vector database, that would be a new ADR
superseding this one, with the evidence that justified it recorded alongside the decision
(AGENTS.md §77).

## Related

ADR 0004 (model provider). `docs/platform/11-ai-rag-architecture.md` §14 (source provenance),
§25-27 (embeddings and vector storage), §171 (retrieval index is derived). AGENTS.md §24-27
(database architecture), §68/§80/§81 (ADR trigger, technology-driven scope, simple-architecture
preference).
