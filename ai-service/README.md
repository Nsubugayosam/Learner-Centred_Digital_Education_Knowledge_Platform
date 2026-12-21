# ai-service

Non-authoritative AI assistance for the platform (AGENTS.md section 17): Explain, Simplify,
Example, Ask About Resource, Hint, Guided Reasoning, feedback on a learner's own explanation, and
draft practice ideas. Every answer is grounded in published Knowledge content retrieved from a
pgvector index; with no approved source, or no working model, the service answers honestly that
help is unavailable and the rest of the platform is unaffected.

## Choosing a model provider (ADR 0006)

All features go through one provider-neutral interface (`app/providers/base.py`). Pick the
adapter with `AI_PROVIDER` in the repository-root `.env`:

| `AI_PROVIDER` | Needs | Good for |
|---|---|---|
| `ollama` (default) | Ollama installed locally, two small models (~1.7 GB disk) | Fully local, no key, no data leaves the machine |
| `gemini` | `GEMINI_API_KEY` (free tier available) | Better and faster answers (~2 s); no local RAM or disk cost |
| `openai` | `OPENAI_API_KEY` (paid) | Optional cloud alternative |
| `none` | nothing | Degraded mode: AI panels answer "temporarily unavailable" |

Switching provider or model is configuration only: change `AI_PROVIDER` in `.env` and run
`docker compose up -d ai-service`. Each stored embedding records the model that
produced it, retrieval compares only vectors from the active model, and on start-up the service
re-embeds anything produced by another model in the background (also available as the admin
route `POST /api/v1/ai/admin/embed-pending`, authority `AI:REINDEX`).

### Optional fallback (off by default)

`AI_FALLBACK_PROVIDER` (for example `gemini`) is used only when the main provider fails, and only
for generation; embeddings always come from the main provider so retrieval stays in one vector
space. A cloud fallback (`gemini`, `openai`) is used **only** if `AI_FALLBACK_CLOUD_AUTHORIZED=true`,
which should be set only when the data has been approved for cloud processing. Without it, an
Ollama failure never sends anything to the cloud; the feature degrades instead.

### Privacy note for real learners

AI prompts contain learner-written text (questions, explanations, practice attempts). Check the
provider's current data terms before using it with real learners. At the time of writing,
Google's terms for the unpaid Gemini API tier allow submitted content to be used to improve
Google's products. Use the free tier for development and test data; for real learners use a paid
tier whose terms exclude this, or the local Ollama provider.

## Option A: Google Gemini

1. Create a key in Google AI Studio (https://aistudio.google.com/apikey).
2. In the repository-root `.env` (gitignored; never commit it, never paste it into chat or code):

   ```
   AI_PROVIDER=gemini
   GEMINI_API_KEY=your-key-here
   ```

   Optional: `GEMINI_CHAT_MODEL` (default `gemini-3.5-flash-lite`), `GEMINI_THINKING_LEVEL`
   (default `minimal`), `GEMINI_EMBEDDING_MODEL` (default `gemini-embedding-001`),
   `GEMINI_EMBEDDING_DIMENSIONS` (default `768`).

   Model choice, checked against the live API with a new key on 2026-10-30:
   `gemini-3.5-flash-lite` works (about 1-2 s per answer) and takes `thinkingLevel`, not
   `thinkingBudget`. `gemini-3.1-flash-lite` also works but needs `GEMINI_THINKING_LEVEL=`
   (empty) and `GEMINI_THINKING_BUDGET=0`. `gemini-2.5-flash-lite` is still listed but refused to
   new users ("no longer available"). The API does not say whether a model is on the free tier;
   check Google's pricing and rate-limit pages. Flash-Lite models are the ones offered for free use.
3. Restart the service: `docker compose up -d ai-service`.

The key is read only from the environment, sent only in the `x-goog-api-key` header, and never
logged or returned. Errors are classified from Google's machine-readable status only (the error
text is never quoted, since it can repeat the request): `invalid_credentials`,
`model_unavailable`, `quota_exhausted` (daily), `rate_limited` (per minute),
`provider_unavailable`, `timeout`, `network`, `blocked`. A short rate limit or overload is retried
once (waiting at most 3 s); everything else degrades that request with an honest message.
`GET /api/v1/ai/status` shows the problem kind, never the key.

## Option B: local Ollama (no key, no paid service)

Chosen for an Intel Core i5-1235U, 16 GB RAM, integrated Iris Xe graphics (Ollama runs on the CPU
here), limited disk, with the platform's other containers running at the same time.

| Purpose | Model | Disk | RAM while loaded | Why |
|---|---|---|---|---|
| Generation | `qwen3:1.7b` | ~1.4 GB | ~2 GB at a 4K context | Best small model for following grounded instructions and JSON mode; "thinking" is switched off per request |
| Embeddings | `nomic-embed-text` | ~0.3 GB | ~0.3 GB | Strong retrieval quality for its size (768 dimensions); uses query/document prefixes, configured by default |

Smaller alternatives if disk or RAM is tighter: `qwen3:0.6b` (~0.5 GB; noticeably weaker
answers) and `all-minilm` for embeddings (~46 MB, 384 dimensions; set both
`OLLAMA_EMBED_QUERY_PREFIX=` and `OLLAMA_EMBED_DOCUMENT_PREFIX=` empty). A larger step up is
`qwen3:4b` (~2.6 GB disk, ~4 GB RAM) if answer quality is not good enough.

### Install and pull (Windows)

```powershell
winget install --id Ollama.Ollama -e
# Keep memory predictable next to the Docker stack (applies to new Ollama processes):
setx OLLAMA_NUM_PARALLEL 1
setx OLLAMA_MAX_LOADED_MODELS 2
# Restart Ollama from the tray (or sign out and in) so the settings apply, then:
ollama pull qwen3:1.7b
ollama pull nomic-embed-text
ollama list
```

Check it answers locally (should print a short reply, then a list of models):

```powershell
ollama run qwen3:1.7b --think=false "Say hello in five words."
curl http://localhost:11434/api/tags
```

Ollama listens on `127.0.0.1:11434` only. The ai-service container reaches it through
`host.docker.internal`; nothing about Ollama is exposed to the browser or the network.

### Configure

```
AI_PROVIDER=ollama
# Defaults shown; override only if needed:
OLLAMA_BASE_URL=http://host.docker.internal:11434
OLLAMA_CHAT_MODEL=qwen3:1.7b
OLLAMA_EMBEDDING_MODEL=nomic-embed-text
OLLAMA_NUM_CTX=4096        # context window; larger costs RAM and time
OLLAMA_NUM_PREDICT=384     # answer length cap; keeps CPU latency reasonable
OLLAMA_KEEP_ALIVE=5m       # unload after 5 idle minutes to give RAM back
AI_RETRIEVAL_LIMIT=4       # source passages per prompt; fewer is faster
```

Then `docker compose up -d ai-service`. Measured on this laptop: about 15 s for the first answer
(model loading), then 2-15 s; practice generation up to about 30 s.

### Memory on a 16 GB laptop

Loaded, the two models use about 2.2 GB. Measured on 2026-10-30 with this platform's full Docker
stack running, the machine had about 0.3 GB free, because Docker's WSL VM was allowed 12 GB
(`%USERPROFILE%\.wslconfig`, `memory=12GB`). If things slow down while using Ollama:

- lower the WSL limit, e.g. `memory=9GB` in `.wslconfig`, then `wsl --shutdown` and restart
  Docker Desktop (this affects every Docker project on the machine);
- stop containers from other projects while working here;
- restart Jaeger occasionally (`docker compose restart jaeger`); it keeps traces in memory;
- keep `OLLAMA_KEEP_ALIVE` short (default 5m) so the models unload when idle. Timeouts are layered so the service always answers
first: provider (Ollama 100 s, Gemini 60 s) < Gateway AI route (110 s) < web proxy (115 s).

## Verify the integration

1. Status (authenticated, through the Gateway; never shows a key):
   `GET /api/v1/ai/status` returns `provider`, `embeddingModel`, `reachable` and, for Ollama,
   `missingModels` (empty when both models are pulled).
2. Embeddings: the logs show `Embedded N pending chunk(s) with <model>` shortly after start-up.
3. An answer: open a concept page (for example "Solving linear equations"), ask "Explain this
   simply". A real answer shows `groundingStatus: GROUNDED` and a source list; logs show
   `Ollama generation done` or `Gemini generation done` with token counts.
4. Graceful degradation: stop Ollama (or use a wrong key) and ask again. The panel says help is
   temporarily unavailable, and reading, practice and assessment keep working.

## What a small local model can and cannot do here

| Feature | `qwen3:1.7b` | Notes |
|---|---|---|
| Explain / Simplify / Example / Ask About Resource | Adequate | Short, grounded answers; occasionally generic. |
| Hint / Guided Reasoning | Adequate | Follows "do not give the final answer" most of the time; not guaranteed. Only the hint level is stored, not earlier hint wording, so consecutive hints can be similar. |
| Feedback on an explanation | Usable with caveats | JSON mode makes the shape reliable; judgement of subtle misconceptions is weak. Malformed output is rejected and degrades honestly. |
| Practice ideas | Usable with caveats | Questions can be shallow or occasionally ambiguous; they are labelled unreviewed drafts with no answers. |
| Mathematics accuracy | Weak | Small models make arithmetic and reasoning slips. Nothing here marks or grades, and the scientific model / assessment remain authoritative (AGENTS.md sections 15/17/18). |

If quality is not acceptable, use `qwen3:4b` locally or `AI_PROVIDER=gemini`.

## Tests

`pip install -r requirements-test.txt && python -m pytest`. Provider adapters are tested against
mocked HTTP (no key or install needed); retrieval, indexing and re-embedding run against a real
`pgvector/pgvector:pg16` database via Testcontainers.
