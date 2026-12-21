# ADR 0006: Selectable AI providers: local Ollama (default) and Google Gemini, alongside OpenAI

Date: 2026-10-30. Status: Accepted by explicit project-owner instruction. Supersedes ADR 0004's
choice of OpenAI as the default provider; ADR 0004's provider-neutral adapter principle is kept.

## Context

ADR 0004 made OpenAI the first adapter. No OpenAI key was ever provisioned, so no real model had
run (RISK-022). The project owner then required (1) local, unpaid inference through Ollama with a
lightweight model for their laptop (Intel Core i5-1235U, 16 GB RAM, integrated graphics, limited
disk), and (2) Google Gemini as a second, opt-in provider with a key configured locally; Ollama to
stay the default; and no automatic cloud fallback unless explicitly enabled and the data is
authorised for cloud processing.

## Decision

`AI_PROVIDER` selects the adapter: `ollama` (default), `gemini`, `openai`, `none`. Every feature
calls only `app.providers.base.ModelProvider`; switching is configuration, not code.

- **Ollama (default, local):** `qwen3:1.7b` (Q4_K_M, about 1.9 GB in RAM at a 4K context) with
  thinking disabled per request, 384-token default answer cap, 5-minute keep-alive; embeddings
  `nomic-embed-text` (768 dimensions) with its query/document prefixes. Ollama stays bound to
  127.0.0.1; ai-service reaches it via `host.docker.internal` (verified working without exposing
  Ollama to the network).
- **Gemini (opt-in, cloud):** official REST API via httpx (no SDK). `gemini-3.5-flash-lite` with
  `thinkingLevel: minimal`, `gemini-embedding-001` at 768 dimensions. Chosen by testing the live
  API with a new key: `gemini-2.5-flash-lite` is listed but refused to new users;
  `gemini-3.5-flash-lite` rejects `thinkingBudget` and accepts `thinkingLevel`. Errors are
  classified (`invalid_credentials`, `model_unavailable`, `quota_exhausted`, `rate_limited`,
  `provider_unavailable`, `timeout`, `network`, `blocked`); a short rate limit or overload is
  retried once. The key travels only in the `x-goog-api-key` header and is never logged.
- **Fallback:** `AI_FALLBACK_PROVIDER` is off by default. When set it covers generation only
  (embeddings stay with the primary so retrieval never mixes vector spaces), and a cloud fallback
  is used only when `AI_FALLBACK_CLOUD_AUTHORIZED=true`.
- **Interface additions (backwards compatible):** `json_output` and `max_output_tokens` on
  `generate`, `purpose` on `embed`, `embedding_model` and `health()` on the provider.
- **Vector storage:** `chunks.embedding` accepts any dimension (migration 0003); retrieval compares
  only rows whose `embedding_model` matches the active provider; a background job and an admin
  route re-embed rows from another model. Verified live switching Gemini to Ollama (28 passages).
- **Timeouts (AI routes only):** provider (Gemini 60 s, Ollama 100 s) < Gateway `aiCB` 110 s <
  web proxy 115 s; other routes keep 10 s / 20 s.
- **Small-model prompting:** each capability's constraint is repeated at the end of the user
  message, hints and guided steps get a tight output cap, and answers pass through a plain-text
  clean-up (echoed source tags, LaTeX and Markdown removed).

## Consequences

- No paid service is required. Measured on the target laptop: Gemini about 2 s per answer; local
  `qwen3:1.7b` about 15 s cold, 2-15 s warm (practice generation up to about 30 s).
- **What the local model cannot do reliably** (measured 2026-10-30): explanation feedback misjudged
  an informal explanation as accurate, and guided steps can be generic. Hints leaked the full
  solution 3/3 times until the end-of-prompt rule and output cap were added (then 0/3). Use Gemini,
  or `qwen3:4b` locally, where quality matters.
- **Memory:** with Docker's WSL VM allowed 12 GB on a 15.4 GB laptop, adding the 2.2 GB of loaded
  models left about 0.3 GB free. Options are recorded in the ai-service README.
- **Privacy:** learner-written text goes to whichever provider is active; the unpaid Gemini tier is
  for development and test data only (RISK-024).
- AI stays non-authoritative for every provider (AGENTS.md sections 15/17/18).
