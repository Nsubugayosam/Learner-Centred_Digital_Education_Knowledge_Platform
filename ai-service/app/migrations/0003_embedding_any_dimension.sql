-- ADR 0006: providers produce embeddings of different sizes (OpenAI 1536, Gemini 768 by default,
-- nomic-embed-text 768, all-minilm 384). The column now accepts any dimension; retrieval only
-- compares rows whose embedding_model matches the active provider's, so vectors from different
-- models are never mixed. No vector index exists on this column, so nothing needs rebuilding.
ALTER TABLE chunks ALTER COLUMN embedding TYPE public.vector;
CREATE INDEX IF NOT EXISTS idx_chunks_embedding_model ON chunks (embedding_model);
