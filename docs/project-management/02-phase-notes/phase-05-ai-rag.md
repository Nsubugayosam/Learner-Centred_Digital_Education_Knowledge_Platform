# Phase 5 — AI + RAG

**Status:** IN_PROGRESS. **Opened:** 2026-10-23, automatically after Phase 4's exit criterion
(roadmap §65) was met end-to-end for an independent learner (CHG-026 through CHG-030), per
AGENTS.md §100's automatic phase progression — no unresolved blocker or architectural decision
required stopping *the phase transition itself*. Two genuine decision points inside the phase
(model provider, vector storage) were raised to the project owner before any implementation,
per AGENTS.md §100's explicit stop conditions ("new external dependency with significant
impact," a new infrastructure product requiring an ADR under §68/§80) — see below.

**Requirements:** `docs/platform/17-implementation-roadmap.md` §66-75 (Phase 5 definition);
`docs/platform/11-ai-rag-architecture.md` (full AI/RAG architecture, read in full before this
phase note was written, per AGENTS.md §71's startup procedure); AGENTS.md §12 (AI Service
ownership — non-authoritative); §17 (AI Is Non-Authoritative).

## Decisions made before any implementation

Two architectural decisions the documentation deliberately left open were raised to the project
owner (not decided unilaterally) before writing any code:

**ADR 0004 — AI model provider.** OpenAI, behind a provider-neutral adapter interface (never a
provider-specific type outside the adapter module), with model names and generation/embedding
configuration externalised separately, and designed so Anthropic (or another provider) can be
added later without redesigning `ai-service`. `OPENAI_API_KEY` is read from the environment,
never hardcoded or logged; if absent, `ai-service` still starts and degrades gracefully rather
than disabling core education (architecture doc §143, AGENTS.md's AI-non-authoritative/
fallback principles).

**ADR 0005 — Vector storage.** PostgreSQL + the `pgvector` extension, in a new `ai_schema`
inside the existing single-instance database (AGENTS.md §24), not a separate vector-database
product — consistent with "prefer simple architecture until evidence requires more" (§81) and
avoiding the technology-driven-scope AGENTS.md §80 warns against for a zero-chunk-indexed index.

## Blocker discovered during planning: no real publish-event trigger exists yet

`docs/platform/11-ai-rag-architecture.md` §18-19 documents RAG indexing as event-driven:
`ResourcePublished`/`ConceptPublished` → Kafka → AI Indexing Consumer. Before building this, the
actual Knowledge Service code was inspected (AGENTS.md §71's "inspect existing code before
proposing replacement architecture"), and it has **no authoring or publish API at all** for
curriculum concepts or library resources — every `concepts`/`resources` row in the system today
exists only because of `DemoDataInitializer`/`StarterCatalogueInitializer`, which are
`@Profile("!prod")`, dev-only demo seeders, explicitly documented in their own Javadoc as "Real
content authoring is a separate, later concern (not built here)." The traceability matrix
already records this gap independently ("general curriculum authoring remains future scope").

This means the documented event-driven indexing trigger has no real, production-firing source
to consume yet — wiring `ConceptPublished`/`ResourcePublished` events off the dev-only demo
seeder would make the indexing pipeline's only trigger something that never runs in a real
deployment, which is the kind of orphan/premature feature AGENTS.md §83 asks to stop and
examine rather than build past silently.

**This blocker, not an unresolved owner decision, is why implementation has not yet started on
`ai-service` itself in this slice.** It does not meet AGENTS.md §100's literal stop-condition
list (it is not a destructive action, security ambiguity, or commercial decision), so it was
handled as a sequencing judgement rather than another owner question — recorded here, with the
options considered, so the choice is auditable:

1. Build the real authoring/publish workflow for Knowledge Service first (a substantial,
   separate slice — curriculum/library authoring has never existed in this platform).
2. Bootstrap the retrieval index via an explicit, synchronous pull from Knowledge Service for
   already-published content (AGENTS.md §30 permits synchronous APIs for "selected explicit
   interactions where architecture requires immediate response"), and design the Kafka consumer
   to pick up *future* publish events once a real authoring workflow exists — without inventing
   that workflow now.
3. Treat the dev-only seeder as a legitimate (if narrow) publish trigger for this phase only,
   clearly documented as temporary, and revisit once real authoring exists.

## Blocker resolved: CHG-032 — minimal Knowledge Service publication workflow

The project owner chose option 1 above, scoped to the minimum that removes the architectural
gap — explicitly **not** a synchronous pull (option 2) and **not** the dev-only seeder as a
trigger (option 3), and explicitly **not** a general curriculum/library CMS.

Built: a DRAFT → PUBLISHED lifecycle for Concepts (`POST /api/v1/curriculum/concepts`,
`PATCH .../concepts/{id}` while DRAFT, `POST .../concepts/{id}/publish`) and Resources
(`POST /api/v1/library/resources`, `PATCH .../resources/{id}` while DRAFT,
`POST .../resources/{id}/publish`, with an optional Curriculum concept mapping captured at
creation). Publishing writes `ConceptPublished`/`ResourcePublished` through a new shared
transactional outbox (`knowledge-service`'s first-ever Kafka *producer* — it previously only
consumed), onto a new `education.knowledge.events` topic, mirroring every other service's
outbox convention exactly. Gated by new `CURRICULUM:CREATE`/`LIBRARY:CREATE` authorities,
provisioned through the Authentication admin API the same way `ASSESSMENT:CREATE` was for
CHG-018 — no new identity/authorization mechanism. The dev-only demo seeder was not touched.

One implementation subtlety found and fixed before this reached live verification: the new
outbox migration was first added under `db/curriculum/` (reusing that module's own Flyway
history), which broke `KnowledgeMigrationIntegrationTest` — that test rehearses the real CHG-019
cutover against a historically-accurate legacy `curriculum_schema` snapshot, and a brand-new
table appearing there failed the cutover script's own "no unexpected source objects" safety
check. Fixed by giving the outbox its own `db/knowledge/` migration module/history
(`flyway_knowledge_history`), reflecting that it is new, post-consolidation, service-wide
infrastructure, not a historical artifact of either pre-consolidation service.

**Verified:** 57/57 knowledge-service tests (6 new: authority gating for both authorities,
unauthenticated denial, full create→update→publish→double-publish-conflict lifecycle for both
Concepts and Resources, outbox envelope shape, subject/parent-concept validation). **Live
end-to-end** against the real deployed stack (not just Testcontainers): provisioned a real
`CURRICULUM:CREATE`/`LIBRARY:CREATE` role via the Authentication admin API, granted it to a
fresh test author, and drove a real concept and a real resource through create → edit-while-
DRAFT → confirm-invisible-while-DRAFT → publish → confirm-visible → confirm-double-publish-409
→ confirm-edit-after-publish-409. Independently read both resulting events back off the real
`education.knowledge.events` Kafka topic with `kafka-console-consumer.sh`, confirming the
outbox's `PUBLISHED` rows were genuinely delivered, not just marked so. Confirmed the demo seeder
writes nothing to the outbox.

This removes the sequencing blocker. Per the project owner's explicit instruction ("after the
Knowledge publication path and events are implemented and verified, continue Phase 5 RAG
indexing automatically") and AGENTS.md §100, the next step — `ai-service`'s Kafka consumer for
`education.knowledge.events` — proceeds automatically, without a further approval checkpoint.

## CHG-033 - ai-service foundation (the platform's first non-JVM service)

The smallest real foundation, mirroring how every other service in this project began: health,
auth, discovery, tracing, one diagnostic route — nothing else yet. FastAPI; `GET
/actuator/health` (public); `GET /api/v1/ai/status` (authenticated, reports only whether
generation is configured, never the key). Bearer JWT validation against the same shared HS512
secret and `authorities`/`roles` claim shape as every other service (defense in depth alongside
the Gateway's own filter). `py-eureka-client` registration against the same discovery-service,
wrapped so a failure logs and continues rather than crashing. OpenTelemetry OTLP/HTTP export to
the same Jaeger collector. `OPENAI_API_KEY`/`OPENAI_CHAT_MODEL`/`OPENAI_EMBEDDING_MODEL` read
from the environment per ADR 0004 — absent key means graceful degradation, never a startup
failure. Gateway: new `/api/v1/ai/**` route. `docker-compose.yml`: new `ai-service` block
(pinned `python:3.12-slim`, non-root, no Postgres yet). CI: a new Python job (the Java matrix
can't run it) plus `ai-service` added to the image-scan matrix.

**Verified:** 9/9 pytest tests, run inside a disposable container (this host has no Python
installed — mirrors how every other service already tests inside containers here).
**Live end-to-end:** the real deployed `ai-service` registered with the real discovery-service
(`status: "UP"`, confirmed via `GET /eureka/apps/AI-SERVICE`); through the redeployed real
Gateway, `GET /api/v1/ai/status` returned 401 unauthenticated and
`{"userId": "...", "generationConfigured": false}` for a real learner's token — the full
Gateway → Eureka-discovered `ai-service` → independent JWT validation chain, proven live.

## CHG-034 - RAG indexing pipeline, OpenAI model adapter, and the Explain learner capability

The full vertical slice, end to end, per the project owner's explicit 17-step instruction.
`ai_schema`/pgvector (ADR 0005): the shared Postgres image switched to `pgvector/pgvector:pg16`
(zero data loss — confirmed row counts unchanged); `ai_service_db_user`/`ai_schema` provisioned
through the same guarded script every service uses; a lightweight Python migration runner
(`app/db.py`, tracked in `schema_migrations`) replaces Flyway for this one service. Kafka
consumer (`app/kafka_consumer.py`, `aiokafka`, group `ai-service-group`) on
`education.knowledge.events`: idempotent by `eventId` (`processed_events`), bounded retry then
a new `education.knowledge.events.dlt` topic. Indexing (`app/indexing.py`) fetches
already-published content via Knowledge Service's own read endpoints — a self-signed, 30-second
service JWT (same shared secret this service already holds) for the one authenticated `/content`
call, no new credential type. Safe re-indexing without duplicate logical chunks: `chunks` has a
`UNIQUE (source_type, source_id, source_version, chunk_index)` upsert key. `embedding_status`
(`PENDING`/`EMBEDDED`/`FAILED`) is the graceful-degradation seam for a missing API key.
Provider-neutral `ModelProvider` interface (`app/providers/base.py`), `OpenAIProvider` the one
module allowed to touch the SDK's own types, `default_provider()` returning `None` without
raising when `OPENAI_API_KEY` is unset. Retrieval (`app/retrieval.py`) restricted to
`EMBEDDED` + `PUBLIC`/`AUTHENTICATED` rows only. **Explain** (`POST /api/v1/ai/explain`) — the
first learner-facing capability: no approved source → honest `INSUFFICIENT_CONTEXT`, no model
call at all; sources found → retrieved content delimited inside `<source>` tags with explicit
prompt-injection instructions; any failure degrades to the same honest message, never a crash
or an invented answer. Admin re-index (`POST /api/v1/ai/admin/reindex`, new `AI:REINDEX`
authority) is the explicit recovery path the instruction asked for — never the normal trigger,
and deliberately excluded from the frontend's proxy. Frontend: a new "Ask AI to explain" panel
on the existing Concept detail page, copy stating explanations are a learning aid, never a
grade or mastery measure.

**Real bugs caught and fixed during live verification** (recorded in full in CHG-034 of the
change register, not hidden): schema creation needed to move out of the migration file
(`ai_service_db_user` has no database-level `CREATE`, by design); the connection string's
`options` value needed proper libpq quoting (`psycopg.conninfo.make_conninfo`); `search_path`
needed `public` added so `register_vector_async` could resolve the `vector` type by name;
every vector query parameter needed wrapping in `pgvector.Vector(...)` (a bare Python list
silently binds as `double precision[]`, not `vector`); `pgvector` needed bumping from 0.3.6 (no
`Vector` class at all) to 0.5.1; and — the most consequential one — the Kafka consumer task
was silently dying on its first real message with zero log output, because logging was never
configured at all (so every log call was dropped) and an `asyncio.create_task`'s exception is
never surfaced unless something awaits it. Once visible, the real cause was
`aiokafka.errors.UnsupportedCodecError` — this platform's Kafka producers batch-compress with
lz4, and `aiokafka`'s codec support needs `cramjam`, not the unrelated `lz4` PyPI package.
Without this fix the container would have stayed healthy indefinitely while never indexing a
single real event — exactly the invented-completion failure AGENTS.md §76 exists to catch,
found only because verification was pushed through to a real Kafka message rather than stopping
at "the container is healthy."

**Verified:** ai-service 46/46 pytest tests (including real pgvector/Kafka-shaped integration
tests against a disposable Testcontainers database); api-gateway 41/41 (new route test);
frontend typecheck/lint/build clean. **Live end-to-end:** watched the real service index two
real pre-existing events and a brand-new concept published through the real Gateway, confirmed
`POST /api/v1/ai/explain` degrades honestly with no API key configured, confirmed the admin
reindex path works and re-indexing twice never duplicates a chunk. Playwright (desktop + mobile
Chromium): new `tests/phase-05-explain.spec.ts` (4/4); full existing suite rereun once on
chromium (14/14, Phases 1-5) — no regression.

**What remains genuinely unverified:** the actual outbound call to OpenAI's API, since no real
key is configured in this environment (correctly — none was fabricated or requested out of
scope). The adapter itself is unit-tested against a mocked SDK client; every consumer of a
provider is integration-tested against a real, deterministic fake exercising the identical code
paths. This is the intended degradation boundary, not a hidden gap.

## CHG-035 — Explain modes (Simplify/Example) and Ask About Resource

Extended the existing, already-verified Explain capability (CHG-034) rather than building a new
one: `/api/v1/ai/explain` gained a `mode` parameter (`EXPLAIN`/`SIMPLIFY`/`EXAMPLE`, unrecognised
values falling back to `EXPLAIN`), each adding a mode-specific instruction to the same base
system prompt and grounding/retrieval/prompt-injection-defense pipeline — no change to
retrieval, indexing, the Kafka consumer, or admin reindex. "Ask About Resource" needed no new
backend work at all: the endpoint already accepted an optional `resourceId` since CHG-034; the
only missing piece was a frontend surface, so `ExplainPanel` was extracted into its own shared
`frontend/src/features/ai/Explain.tsx` module (previously defined inline on the Concept page
only) and rendered on the Reader page scoped by `resourceId` instead of `conceptId`.

**Verified:** ai-service 50/50 pytest (4 new tests: Simplify, Example, unrecognised-mode
fallback, degraded-response-mode-echo); frontend typecheck/lint/build clean; both images
rebuilt and redeployed, confirmed healthy. **Live end-to-end against the real redeployed
stack:** `POST /api/v1/ai/explain` through the real Gateway with `mode: "SIMPLIFY"`,
`"EXAMPLE"`, and an unrecognised `"BOGUS"` value all correctly echoed the expected mode in the
honest degraded response (no API key configured, per ADR 0004). Playwright (desktop + mobile
Chromium) against the live stack: two new tests in `tests/phase-05-explain.spec.ts` — switching
modes in the real browser UI and confirming the live request's returned mode matches each
selection; and opening a real `/reader/{resourceId}` page, confirming the panel renders there,
and confirming the outgoing request is scoped by `resourceId` with no `conceptId` present. All
8 tests (4 scenarios × desktop/mobile) passed.

Full detail, including the mode-vocabulary judgment call (architecture doc §41 vs. §150's
example envelope), is recorded in CHG-035 of the change register.

## Remaining Phase 5 scope (not yet started)

Hint (architecture doc §45-46/§146) is deliberately deferred — it has a genuinely different
staged/stateful multi-turn interaction model, not a single stateless request/response like
Explain/Simplify/Example, and warrants its own increment. Also remaining: Learner Explanation
Analysis, Practice Generation Assistance, AI conversation storage/retention, and any Virtual
Laboratory AI integration.

## CHG-036 - Hint mode (2026-10-26)

Owner-directed design: hint progression lives in `ai_schema.hint_interactions`, keyed by a
server-issued interactionId (one learner, one question). The first `POST /api/v1/ai/hint` omits the
id; the client echoes it to advance. The server alone picks the next level (maximum
`AI_HINT_MAX_LEVEL`, default 3); advance is a compare-and-set; other learners' and unknown ids are
both a 404. Failed hints (no key, no source, errors) never spend a level, so a degraded first call
returns level 0 with a reusable id (a judgment call vs the directive's literal level 1). Once
COMPLETED/EXPIRED the service answers "no more hints" without a model call; nothing sets EXPIRED
yet. Only the counter is persisted. `app/grounding.py` now holds the prompt-injection defence shared
with Explain.

Verified: ai-service 65/65; frontend typecheck/lint; live migration under the restricted role;
live Gateway checks; Playwright 12/12 desktop+mobile incl. two-learner denial. Unverified: real
model hint wording (RISK-022). Next: Learner Explanation Analysis (SR-AI-008).

Environment note: the Docker engine died mid-session (host restart); stack restarted from retained
volumes with no data loss. Full-suite Playwright rerun result is recorded in the evidence register.

## CHG-037 - Learner Explanation Analysis (2026-10-26)

`POST /api/v1/ai/analyse-explanation` plus an "Explain it in your own words" panel on the Concept
page. Grounded in the concept's approved sources, strict three-list output parsing (malformed model
output degrades, never passes through), learner text kept separate from AI feedback and never
stored. Not a grade and not mastery: no Learner Progress call, and no Kafka evidence event yet
(deferred: needs a Python outbox plus a Learner Progress consumer and an evidence-semantics
decision). Verified: ai-service 74/74, live Gateway checks, Playwright 14/14 desktop+mobile.

Open: full-suite Playwright was last run before the analysis UI (35/36, one load-induced Jaeger
timing flake that passed in isolation); re-run at the next milestone. The Docker engine crashed
twice this session (host-side); both times the stack restarted from retained volumes.

Remaining Phase 5: Guided Reasoning (SR-AI-003), Practice Generation (SR-AI-010), evidence
publication for explanation analysis, AI conversation retention policy, Virtual Laboratory AI.

## CHG-038 - Guided Reasoning (2026-10-26)

`POST /api/v1/ai/guided-reasoning`: one grounded guiding step per call, never the final answer,
stateless (the client re-sends its attempt; nothing stored). UI: "Guide me step by step" plus an
optional attempt field in the shared panel. Verified: ai-service tests, live Gateway checks,
typecheck/lint. Note: right after a redeploy the Gateway returns 503 for the AI route until Eureka
registration settles (~seconds); tests and scripts should retry.

Remaining Phase 5: Practice Generation (SR-AI-010, needs its own governance design per §53-55),
explanation-analysis evidence publication, AI conversation retention policy, Virtual Laboratory AI.

## CHG-039 - Practice Generation (2026-10-26)

`POST /api/v1/ai/generate-practice` plus an "AI practice ideas" panel. Temporary, unreviewed,
answer-free drafts grounded in approved sources; not stored, not marked, not promoted to the
question bank (that governance path in §54-55 is Assessment-owned and not built).

Remaining Phase 5: explanation-analysis evidence publication (Python outbox + Learner Progress
consumer + evidence-semantics decision), Practice promotion/governance workflow (owner decision),
AI conversation retention policy, Virtual Laboratory AI integration (Phase 8+), and the one thing
never exercised: a real model call (RISK-022).

## CHG-045 - Real models: local Ollama (default) and Google Gemini (2026-10-30)

The long-standing Phase 5 gap (no real model ever called, RISK-022) is closed for two providers.
All capabilities were verified live through the Gateway with `gemini-3.5-flash-lite` and with local
`qwen3:1.7b`, and the AI browser spec passed 18/18 with real local answers. Running real models
found defects that fake providers could not (echoed prompt markup, LaTeX/Markdown, hints leaking
full solutions on the small model, unusable listed Gemini models, request timeouts far too short);
all fixed and re-verified. Measured limits of the 1.7B model are in CHG-045 and the ai-service
README. Phase 5 stays unclosed only for the owner decisions already listed (evidence publication,
practice promotion, conversation retention) and the cloud privacy position (RISK-024).
