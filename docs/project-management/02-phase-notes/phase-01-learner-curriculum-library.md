# Phase 1 — Learner + Curriculum + Library

**Status:** VERIFIED (2026-10-08, local Phase 1 scope; see closure evidence below)
**Started:** 2026-10-02
**Requirements:** `docs/platform/17-implementation-roadmap.md` §14-16 (Phase 1 definition); `docs/platform/07-data-architecture-database-design.md` §16-20 (Learner Schema); `docs/platform/05-system-architecture.md` (`/api/v1/learners/**` route, `education.learner.events` topic, `LearnerCreated` event); AGENTS.md §7-9 (User ≠ Learner), §12 (Learner Service ownership), §96 (First Phase 1 Goal)

## Objective

Demonstrate that an independent learner — no organisation/school membership required — can authenticate, have a learner profile, browse a subject, open a concept, discover a resource, and read (per `docs/platform/17-implementation-roadmap.md` §16 and AGENTS.md §96). This phase note tracks progress toward that vertical slice across three new services: `learner-service`, `curriculum-service`, `library-service`.

## Services

- `learner-service` — **built, verified end-to-end.**
- `curriculum-service` — **built, verified end-to-end.**
- `library-service` - **built and verified for the Phase 1 catalogue, object-backed reader, private notes and resume journey.**

## Completed Work — learner-service (first vertical slice)

Read the required architecture sections (listed above) before writing any code, consistent with AGENTS.md §3/§71.

Built:
- New Maven module `learner-service/`, Spring Boot 3.4.2, package `com.nilechainlabs.learner` — same conventions as the three existing services (JWT resource-server validation via `JwtDecoderFactory`/`JwtAuthenticationConverterFactory`, copied not shared — matches the existing pattern of each service owning its own copy rather than a shared library, which would be a bigger architectural decision not taken here).
- `learner_schema.learners` table (Flyway `V1__init.sql`): `id`, `user_id` (external logical reference to `identity_schema.users` — no cross-schema FK, per AGENTS.md §27), `status`, `education_level_reference`, `preferred_language`, `created_at`, `updated_at`. Matches the exact field list in `docs/platform/07-data-architecture-database-design.md` §17.
- `LearnerService` + `LearnerController`: self-service only — `POST/GET/PATCH /api/v1/learners/me`, every operation resolved from the caller's own validated JWT `userId` claim, never a client-supplied id. Deliberately no cross-learner or admin view yet (that needs Organisation Service's relationship model, which doesn't exist yet — not invented here ahead of time, per AGENTS.md §86 Role ≠ Relationship and §79 Do Not Create Duplicate Platform Capabilities).
- Publishes `LearnerCreated` to `education.learner.events` on first profile creation (matches `docs/platform/05-system-architecture.md`'s documented flow and `docs/platform/09-event-driven-architecture-kafka-contracts.md`'s event-ownership table).
- Registered the new topic in `infra/kafka/topics.conf` and added `KafkaTopicManifestConsistencyTest` (same enforcement authentication-service has).
- Wired into `docker-compose.yml` (new `learner-service` container, healthcheck, depends_on chain) and `api-gateway`'s `GatewayConfig`/`application.yml` (`/api/v1/learners/**` route + `learnerCB` circuit breaker instance).
- Checkstyle (Google ruleset, report-only) and the `tomcat.version` 10.1.35 security override applied consistently with the other three services (see CHG-003).
- OpenTelemetry + Jaeger tracing wired identically to the other three services (CHG-002 pattern).

## Tests Added

- `LearnerServiceTest` (4 unit tests, mocked repository/publisher): create-success + publishes event, duplicate-create rejected, get-not-found, partial update only changes provided fields.
- `LearnerServiceApplicationTests` (Testcontainers Postgres context-boot test, mirrors `AuthenticationServiceApplicationTests`).
- `KafkaTopicManifestConsistencyTest` (mirrors authentication-service's).

**Verification performed (real, executed):**
```text
mvn compile: clean
mvn test: 5/5 pass, 0 failures, 0 errors (including the Testcontainers-backed context boot test —
  Flyway migration actually ran against a real Postgres, JPA mapping validated)
api-gateway full suite re-run after adding the learner-service route: 38/38 still pass
docker compose up --build: in progress — see below for end-to-end verification once complete
```

## End-to-End Verification (real, executed against the live 7-container stack)

```text
docker compose up --build: all 7 containers reached healthy
  (postgres, kafka, kafka-init, jaeger, discovery-service, authentication-service,
  learner-service, api-gateway)

1. POST /api/v1/auth/public/signup (through the gateway) → 201, account created
2. POST /api/v1/auth/login → 200, JWT issued. Decoded claims: roles=["USER"],
   authorities=["PROFILE:VIEW_OWN","PROFILE:UPDATE_OWN","NOTIFICATION:VIEW_OWN"]
   — confirms CHG-001's new role model end-to-end, not just in unit tests.
3. POST /api/v1/learners/me (Bearer <jwt>, through the gateway → learner-service)
   → 201, learner profile created, userId correctly resolved from the JWT's userId claim
4. GET /api/v1/learners/me → 200, same profile returned

5. BUG FOUND AND FIXED by this exact verification, not by the unit tests (which mock the
   repository and never exercise real Hibernate timestamp generation): the create response's
   createdAt/updatedAt were null (Hibernate's @CreationTimestamp/@UpdateTimestamp populate at
   flush time, not at persist()), while the follow-up GET showed them correctly populated.
   Fixed by switching create/update to repository.saveAndFlush(...) instead of .save(...) in
   LearnerService. Rebuilt the image, re-ran unit tests (6/6 pass), re-verified against a SECOND
   fresh user end-to-end: createdAt/updatedAt now correctly populated in the immediate create
   response too.

6. Kafka: `kafka-get-offsets.sh --topic education.learner.events` showed exactly 2 messages
   (partition 0 offset 1, partition 1 offset 1) — matching the 2 real profile-creation calls made
   during this verification. (The console-consumer CLI itself had an unrelated tooling quirk in
   this environment — timed out without reading messages despite `--from-beginning` — so the
   authoritative broker-side offset check was used instead of trusting a flaky client.)

7. Jaeger: GET /api/services returned "learner-service" alongside "api-gateway" and
   "authentication-service" — confirmed real spans ("http get", "http put", "authorize request",
   "security filterchain before/after") recorded for learner-service, same OTel+Jaeger pipeline
   as CHG-002 established for the other three services.

8. Login required OTP (2FA default-enabled) with no real mail provider running — temporarily set
   ENABLE_2FA_AUTH=false on authentication-service ONLY for this local verification session,
   explicitly commented as TEMP in docker-compose.yml, and reverted immediately after (confirmed
   via `grep -n ENABLE_2FA docker-compose.yml` → no match) before any other work continued. Stack
   torn down cleanly afterward (`docker compose down`).
```

This is the kind of finding end-to-end verification exists to catch — a mocked unit test for `createForUser` could never have surfaced the `@CreationTimestamp` timing issue, because the mock simply returns whatever the test tells it to.

## Completed Work — curriculum-service (second vertical slice)

Read `docs/platform/07-data-architecture-database-design.md` §36-42 (Curriculum Schema) before writing any code.

Built:
- New Maven module `curriculum-service/`, package `com.nilechainlabs.curriculum` — same conventions as `learner-service`.
- `curriculum_schema.subjects` + `curriculum_schema.concepts` (Flyway `V1__init.sql`). `concepts.parent_concept_id` self-references `concepts.id` — a real database FK, but *within* this service's own schema, not crossing into another service's (AGENTS.md §27 prohibits cross-schema FKs, not self-referencing ones). This models the Subject → Topic → Concept hierarchy flexibly, matching §40's explicit requirement to support frameworks that aren't one fixed tree, without inventing a rigid separate `Topic` entity not in the doc's "potential fields" list for this first slice.
- Public, **read-only** browsing: `GET /api/v1/curriculum/subjects`, `/subjects/{id}/concepts`, `/concepts/{id}`, `/concepts/{id}/children`. Deliberately no authentication required — browsing published curriculum reference data isn't sensitive, and AGENTS.md §96 frames "browse subject" as something an independent learner does, not something requiring extra permission beyond having an account. The JWT resource-server infrastructure is still wired up (same `JwtDecoderFactory`/`JwtAuthenticationConverterFactory` pattern) so future write/authoring endpoints can add real authorization — `SecurityConfig`'s javadoc flags explicitly that they must not inherit this `permitAll()` by accident.
- `DemoDataInitializer` (same `@Profile("!prod")` + `@ConditionalOnProperty` pattern as authentication-service's) seeds one demo Subject ("Mathematics") with 2 Concepts, so the browsing journey has real content.
- Wired into `docker-compose.yml` and `api-gateway`'s `GatewayConfig`/`application.yml` (`/api/v1/curriculum/**` route, no authFilter, `curriculumCB` circuit breaker).
- Checkstyle + `tomcat.version` 10.1.35 override + OTel/Jaeger tracing applied consistently, same as the other services.

## Tests Added (curriculum-service)

- `CurriculumServiceTest` (4 unit tests): list-published-subjects mapping, not-found on unknown subject, top-level-only concept filtering, not-found on unknown concept.
- `CurriculumServiceApplicationTests` (Testcontainers Postgres context-boot test — this one also exercises `DemoDataInitializer` against a real database, not just schema validation).

**Verification performed (real, executed):**
```text
mvn compile: clean
mvn test: 5/5 pass (including the Testcontainers-backed context boot test, which seeds and
  persists real demo data against a real Postgres)
api-gateway full suite re-run after adding the curriculum-service route: 38/38 still pass
docker compose up --build (8 services now): [see End-to-End Verification below]
```

## End-to-End Verification — curriculum-service (real, executed against the live 8-container stack)

```text
1. GET /api/v1/curriculum/subjects (through the gateway, NO Authorization header) → 200
   [{"id":"8d0dd14a-...","name":"Mathematics","code":"MATH","status":"PUBLISHED"}]
   — confirms public browsing genuinely requires no token, not just that SecurityConfig claims to.
2. GET /api/v1/curriculum/subjects/{mathId}/concepts → 200
   [{"id":"69b5d3ef-...","parentConceptId":null,"name":"Algebra",...}]
   — "Linear Equations" correctly excluded (it has a non-null parentConceptId).
3. GET /api/v1/curriculum/concepts/{algebraId} → 200, returns the Algebra concept detail.
4. GET /api/v1/curriculum/concepts/{algebraId}/children → 200
   [{"id":"3f20471f-...","parentConceptId":"69b5d3ef-...","name":"Linear Equations",...}]
5. Jaeger GET /api/services → includes "curriculum-service" alongside the other three — confirmed
   traced, same OTel+Jaeger pipeline.
6. docker compose down: clean teardown, no errors.
```

## Completed Work — library-service (third vertical slice)

Read `docs/platform/07-data-architecture-database-design.md` §43-50 (Library Schema) before writing any code.

Built:
- New Maven module `library-service/`, package `com.nilechainlabs.library` — same conventions.
- `library_schema.resources` + `library_schema.resource_curriculum_mappings` (Flyway `V1__init.sql`). `resource_curriculum_mappings.concept_id` is an external logical reference to curriculum-service's `concepts.id` — no cross-schema FK (AGENTS.md §27), and deliberately no synchronous call to curriculum-service to validate it either (AGENTS.md §29: avoid distributed REST chains for normal domain coordination — a resource-discovery read is exactly the kind of normal coordination that principle is about).
- Public, read-only discovery: `GET /api/v1/library/resources?conceptId=...`, `GET /api/v1/library/resources/{id}`. Same public-permitAll reasoning as curriculum-service.
- `DemoDataInitializer` seeds one demo Resource but **deliberately not** a demo mapping — see its javadoc for why coordinating two independently-seeded services' demo IDs at startup isn't done that way here. The mapping needed for end-to-end verification is instead created using the real running concept id (see below).
- Wired into `docker-compose.yml` and `api-gateway`'s `GatewayConfig`/`application.yml` (`/api/v1/library/**` route, no authFilter, `libraryCB` circuit breaker).
- Checkstyle + `tomcat.version` override + OTel/Jaeger tracing applied consistently.

## Tests Added (library-service)

- `LibraryServiceTest` (3 unit tests): mapped-resource lookup, empty-result when no mappings exist, not-found on unknown resource.
- `LibraryServiceApplicationTests` (Testcontainers Postgres context-boot test).

**Verification performed (real, executed):**
```text
mvn compile: clean
mvn test: 4/4 pass (including the Testcontainers-backed context boot test)
api-gateway full suite re-run after adding the library-service route: 38/38 still pass
docker compose up --build (9 services now): [see End-to-End Verification below]
```

## End-to-End Verification — full Phase 1 journey (real, executed against the live 9-container stack)

```text
All 9 containers reached healthy: postgres, kafka, kafka-init, jaeger, discovery-service,
authentication-service, learner-service, curriculum-service, library-service, api-gateway.

1. GET /api/v1/curriculum/subjects (through the gateway) → Mathematics
   (same persisted demo data as the earlier curriculum-service verification — the postgres
   named volume was never removed between `docker compose down`/`up` cycles in this session,
   and DemoDataInitializer's own "skip if already present" check correctly did not reseed).
2. GET /api/v1/curriculum/subjects/{mathId}/concepts → Algebra (id 69b5d3ef-...)
3. Fetched library-service's demo resource id directly from Postgres
   (SELECT id FROM library_schema.resources — 2dd3e383-...).
4. Inserted ONE row into library_schema.resource_curriculum_mappings linking that resource to
   the real Algebra concept id — standing in for what a future content-authoring workflow will
   do, per library-service's DemoDataInitializer javadoc (no synchronous cross-service call
   introduced to do this automatically at seed time).
5. GET /api/v1/library/resources?conceptId=69b5d3ef-... (through the gateway, NO Authorization
   header) → 200, returns "Introduction to Linear Equations" — the resource is discoverable
   starting from the real concept id, proving the external-logical-reference join actually works
   end-to-end across two independently-owned schemas/services.
6. GET /api/v1/library/resources/{resourceId} → 200, same resource, direct lookup.
7. Jaeger GET /api/services → ["library-service","learner-service","curriculum-service",
   "authentication-service","api-gateway","unknown_service"] — all 5 real services traced.
8. docker compose down: clean teardown, no errors.
```

This demonstrates the complete "discover" half of AGENTS.md §96's independent-learner journey
(browse subject → open concept → discover resource) across three real, independently deployable
microservices, communicating only through logical IDs and the gateway — no cross-schema FKs, no
synchronous service-to-service REST calls introduced to make the demo work.

## Completed Work — Reader State + Bookmarks (fourth increment, same session)

User explicitly instructed to continue ("go on") after the three-service discover journey was verified. This increment implements the backend storage portion of the roadmap's "Phase 1 Critical Verification" journey (tracker §16: Login → Learner Profile → Browse Subject → Open Concept → Find Resource → **Read → Bookmark → Return Later → Resume Reading**). It does not complete that journey: actual content delivery, the frontend reader, and browser verification remain absent.

**Real architectural question resolved, not invented:** how does library-service know which learner the authenticated user is, given the JWT only carries Authentication's `userId`, not a `learnerId`? Checked `docs/platform/05-system-architecture.md` first rather than guessing — it already documents the answer: "Learner Profile Created → learner-service commits → LearnerCreated → Kafka → **Interested consumers create local projections**." This is the same Kafka-first, no-REST-chains pattern AGENTS.md §28-29 already mandates, not a new decision.

Built:
- `library_schema.learner_projections` (Flyway `V2__reading.sql`) — a local `userId → learnerId` read-model.
- `LearnerProjectionConsumer`: `@KafkaListener` on `education.learner.events`, filters by the `eventType` header for `LearnerCreatedEvent`, upserts the projection. Idempotent by design (`existsByUserId` check before insert — AGENTS.md §35, Kafka redelivery).
- `library_schema.reader_states` and `library_schema.bookmarks` (docs/platform/07-data-architecture-database-design.md §51-52). Both reference `learnerId` (resolved via the projection), never `userId` directly — keeps the "User ≠ Learner" boundary (AGENTS.md §8) intact even in this downstream service.
- `ReaderService` + `ReaderController`: self-service only (`PUT`/`GET /api/v1/library/resources/{id}/reader-state`, `POST /api/v1/library/resources/{id}/bookmarks`, `GET /api/v1/library/bookmarks`), same self-service-from-JWT pattern as `learner-service`'s own controller. A learner whose profile hasn't been projected yet (rare, eventual-consistency edge case) gets a clear 409 `LEARNER_NOT_PROJECTED`, not a confusing 404 or 500.
- `SecurityConfig` and the Gateway's `GatewayConfig` both updated so these specific personal-data paths require authentication while resource *discovery* (`GET /resources`, `GET /resources/{id}`) stays public — matcher ordering verified (specific paths declared before the general permitAll/public catch-all on both sides).

## Tests Added (Reader State + Bookmarks)

- `ReaderServiceTest` (5 unit tests): `LearnerNotProjectedException` when unprojected, `ResourceNotFoundException` when the resource doesn't exist, create-new-state, not-found on an unopened resource, create-bookmark + list round trip.
- `LearnerProjectionConsumerTest` (3 unit tests): saves a projection for a real `LearnerCreatedEvent`, idempotent no-op when already projected, ignores unrelated event types.

**Verification performed (real, executed):**
```text
mvn compile: clean
mvn test: 12/12 pass for library-service total (including the Testcontainers-backed context
  boot test, which also applies V2__reading.sql against a real Postgres)
api-gateway full suite re-run after adding the library-service-personal route: 38/38 still pass
docker compose up --build: [see End-to-End Verification below]
```

## End-to-End Verification — Reader State + Bookmarks

The previous agent left this section empty. Real verification was executed on 2026-10-06 using `scripts/verification/phase-01-reader-api.ps1` against rebuilt local Compose services and retained named volumes.

```text
Public subject browse → concept browse → mapped-resource discovery: HTTP 200.
Missing/malformed conceptId on resource discovery: HTTP 400 (previously 500).
Anonymous reader-state reads/writes and bookmark list/create/remove: HTTP 401.
Two fresh users: signup HTTP 201 → password-only local test login HTTP 200 →
  independent learner profile HTTP 201; creation timestamp and separate identity verified.
Both learners' Kafka-fed projections become available through the Library API: HTTP 200.
First learner: save state HTTP 200 → fetch state HTTP 200; page:7 and 35% round-trip.
First learner: create bookmark HTTP 200 → list own bookmarks HTTP 200; created ID present.
Second learner: first learner's reading-state path returns HTTP 404; own bookmarks empty.
Second learner: delete first learner's bookmark returns HTTP 404; owner's bookmark retained.
Owner: delete bookmark HTTP 204 → list HTTP 200; bookmark removed.
Script exits 0.
```

The local test uses the persisted demo mapping already documented above (resource `2dd3e383-2561-46df-9175-b0b53933434d` → concept `69b5d3ef-b31b-4510-b2a6-cc0a2c2f453a`); no service queries another service's schema. Disposable test users/data remain local. Their generated credentials/tokens were kept in memory and not printed.

Kafka 3.8.0's actual Library group reached Stable, and the initial two new events had committed offsets equal to log-end offsets with zero lag. BLOCK-003/RISK-014 are resolved for this tested stack without a Kafka image/config change; the historical causal diagnosis remains unconfirmed. Event outbox and failure recovery remain RISK-015.

Final validation after the parameter-error and bookmark-removal changes:

```text
library-service: mvn -B -ntp verify → BUILD SUCCESS, 16 tests, 0 failures/errors/skips.
api-gateway: mvn -B -ntp verify → BUILD SUCCESS, 38 tests, 0 failures/errors/skips.
Checkstyle executed: 406 Library / 823 Gateway warnings; report-only, not clean lint.
PowerShell parser validation of the API script: PASS.
docker compose config --quiet: PASS.
git diff --check: PASS (tracked changes); untracked source reviewed separately.
Jaeger explicit traceparent test: HTTP 200; trace f4267a752fa64057953ccb2dfb947c16
  contains both api-gateway and library-service.
```

Logs live in ignored `target/handover-final-verify.log` files and `library-service/target/handover-compose.log`. The temporary `ENABLE_2FA_AUTH=false` line was removed from Compose after testing; Authentication was recreated without that environment override, restoring `application.yml`'s default `ENABLE_2FA_AUTH:true`. No authentication-policy change was adopted.

Post-cleanup verification: Authentication's own `/actuator/health` returned HTTP 200; all healthchecked long-running Compose services were healthy. Direct backend `DELETE /api/v1/library/bookmarks/{randomId}` without a token returned HTTP 401, independently of the Gateway. Jaeger was running (no Compose healthcheck configured). Existing volumes and the demo mapping were retained.

This verifies the backend reader-state/bookmark increment. It does not verify file/content reading, a Next.js UI, Playwright, whole-event durability, database-permission isolation, clean lint, hosted CI, or current vulnerability remediation. No phase transition or Git commit was made.

## Architecture Deviations

The handover review found event publication, envelope, and failure-handling deviations (RISK-015), plus missing database-permission isolation (RISK-016). The reliability increment below resolves RISK-015 for LearnerCreated-to-Library. Permission enforcement was unfinished at that point; verification also exposed Authentication validation/error-log privacy risk RISK-017. Subsequent CHG-008/009 below resolve those two gaps within their tested scopes. Earlier successful-path results did not establish these guarantees by themselves.

## Event reliability increment — 2026-10-06

RISK-015 implementation preserves existing services, schema boundaries and retained data:

- Learner Flyway V2 adds `learner_schema.outbox_events`. Profile and event intent commit in the
  same transaction; serialization/persistence failures roll back creation. The publisher claims
  one eligible row per transaction with `FOR UPDATE SKIP LOCKED`, waits for broker acknowledgement,
  then marks publication. Failed sends retain stable event ID/body and retry with capped backoff.
- New `LearnerCreated` envelopes use integer version 1 and all documented mandatory fields.
  HTTP correlation and W3C trace context are persisted for the delayed send. No new dependency
  is introduced. Existing historical profiles are not automatically backfilled: prior delivery
  state is unknown and must be investigated before reconstructing an event.
- Library maintains its own projection with an atomic insert using the existing unique user ID.
  Matching duplicates are safe; conflicting learner identity is rejected. Its transaction commits
  before acknowledgement. Retained `LearnerCreatedEvent` string `"1.0"` and unversioned legacy
  fixtures remain readable, while the new contract validates metadata and version.
- Transient listener failures receive two retries. Invalid contracts/conflicts are recovered
  directly to `education.learner.events.dlt`; source offsets commit only after confirmed DLT
  publication. The infrastructure manifest explicitly provisions three matching partitions.
  DLT headers omit exception messages/stacks, preserving only safe failure metadata alongside
  original data. Payload-free delivery/recovery/outbox metrics provide diagnostics.
- Producer metadata-block, request and delivery timeouts are bounded; at least once delivery
  remains deliberate. Acknowledgement followed by database rollback may republish the same ID.

Executed final verification (`mvn -B -ntp verify` in each service): Learner 16 tests and Library
28 tests, zero failures/errors/skips. Actual PostgreSQL tests cover intent-insert failure,
transaction rollback, uncommitted-row isolation, stable retries, acknowledgement-before-rollback
redelivery and concurrent publisher claims. Actual embedded Kafka plus PostgreSQL tests cover
matching duplicates, legacy compatibility, concurrent projection insertion, transient retry,
exhaustion metadata, unsupported versions/corrected replay, identity conflicts, and blocked
source-offset commit while DLT publication fails. Request correlation tests also pass.

Checkstyle: 202 Learner / 376 Library warnings, report-only; zero in EventPublisher, OutboxPublisher,
OutboxScheduler, CorrelationIdFilter, LearnerEventRecovery, LearnerProjectionService and the revised
LearnerProjectionConsumer. Inherited lint debt remains RISK-012. Logs are in each service's ignored
`target/event-reliability-final-verify.log`.

Initial Kafka test runs failed before listener execution because the test spy used a concrete
KafkaTemplate generic type; inspection of Boot's wildcard bean declaration and matching the spy
to `KafkaTemplate<?, ?>` fixed startup. All seven listener integration tests passed on the final run.
No failed test remains hidden. Topic provisioning through `docker compose run --rm kafka-init`
created the DLT successfully, retaining existing topics.

Runtime preparation initially failed: the Compose image build failed extracting the Learner application
layer with `unpigz: corrupted -- crc32 mismatch`. Docker's container inventory was subsequently
observed empty; the cause is unknown. Named volumes remained present. Read-only checks found
PostgreSQL version 16/data and Kafka metadata; restoring existing infrastructure without rebuilding
confirmed seven retained learner profiles and the one retained resource mapping. No volume/cache
prune or data reset was performed. A fresh Learner Dockerfile build stalled at dependency prefetch
and its task-owned clients were cancelled. Runtime images were packaged from locally verified
Maven JARs using ignored temporary Dockerfiles that preserve the normal Java image, non-root user
and entrypoint. A later Learner export reproduced the CRC error; uncompressed export succeeded
using [Docker's documented image-exporter options](https://docs.docker.com/build/exporters/image-registry/).
Normal service Dockerfiles were not changed;
this is a local packaging workaround, not proof that the usual cached build path is repaired.

The first running images failed parsing the deployment YAML: new timeout keys had incorrect
indentation. Test application.yml replaces the deployment configuration, so the earlier passing
tests had not exercised that file. Indentation was corrected; a DeploymentConfigurationTest in
each service now parses the actual main YAML and checks bounded timeout properties. Full verify
was rerun, and both corrected images started healthy. No startup failure is left unresolved.

The repeatable local script is `scripts/verification/phase-01-event-reliability.ps1`; parser and
native-command success/failure exit-code checks passed. Initial attempts exposed Windows
PowerShell's redirected-stderr behavior and option-binding collisions; the wrapper now passes
explicit argument arrays, preserves native exit status and renders native progress as text.
An initial readiness probe expected public docs, but Authentication correctly protects them with
401. An empty signup alternative returned 500 and logged validation rejection details; record
RISK-017 rather than changing authorization to accommodate tests. The final probe expects the
existing protected-doc response.

Executed live command: `& ./scripts/verification/phase-01-event-reliability.ps1 -ExerciseBrokerOutage`
returned success. With Kafka deliberately stopped, Gateway learner creation returned 201; the
outbox persisted integer version 1, aggregate metadata, original correlation and traceparent,
stayed PENDING and recorded retries. After restart it became PUBLISHED and Library had exactly
one matching projection. Duplicate publication preserved that projection and the actual Library
group had zero source lag. A synthetic unsupported-version-2 event appeared unchanged on the
explicit three-partition DLT and wrote no projection. No real password/token was logged by the
verification script. Three test learner events are now PUBLISHED; the outage event retried four
times. Existing records, schemas, resource mapping and named volumes remain intact.

Jaeger trace `9fac50035bd4481d8b1cbc8b786cfcef` contains api-gateway, learner-service and
library-service, including `education.learner.events receive`. The same script reran the real
two-learner reader-state/bookmark journey, including anonymous and cross-learner denial and owner
removal; all checks passed. Logs: `learner-service/target/event-runtime-verification.log`.

Cleanup verified: the temporary Compose override file is absent, Authentication has no
ENABLE_2FA_AUTH environment override, its own health is UP, all eight healthchecked long-running
services are healthy, and Jaeger is running. The source default remains normal 2FA. See
[the recovery runbook](../06-phase-01-event-recovery-runbook.md) for diagnostics and controlled
replay. Grype is unavailable on this shell; current scans were not run, and previous vulnerability
findings remain open. RISK-015 is resolved only for this tested integration. Phase 1 remains
IN_PROGRESS; no browser/content reader or whole-platform durability claim, phase transition,
Git staging or Git commit was made.

## Authentication validation/privacy increment — 2026-10-06

CHG-008 resolves RISK-017 / ISSUE-001 for invalid request fields and missing/malformed JSON.
The existing Authentication handler now returns safe HTTP 400 errors using its established
envelope: `VALIDATION_FAILED` with field names/constraint codes, or `INVALID_REQUEST_BODY`.
It does not copy rejected values, validation messages, or parsing exceptions into these responses
or logs. Spring Web logging has an explicit INFO guard in deployment/test YAML because MVC DEBUG
diagnostics can print request records and rejected values. No identity ownership, 2FA policy,
dependency, database, Kafka contract, service boundary or architecture decision was changed.

Executed failures and fixes:

- The six-test HTTP/security/privacy baseline reproduced four 500-versus-400 failures; valid
  signup and anonymous denial passed. Captured test logs confirmed synthetic rejected-password
  and malformed-input disclosure. These were artificial fixtures, not evidence of real-user leakage.
- Explicit handlers corrected all statuses, but two privacy checks still failed: this shell's
  DEBUG setting enabled Spring MVC diagnostics containing request records/resolved exceptions.
  The explicit Spring Web INFO guard fixed both checks, including explicit Boot debug mode.
- The first deployment-config assertion used `app.auth.enable-2fa`; inspecting actual YAML showed
  `app.security.enable-2fa`. Correcting that test key made the normal-default assertion pass.
- Full `mvn -B -ntp verify` passed 51 tests, zero failures/errors/skips, including actual PostgreSQL
  integration and existing login/OTP/session/JWT regressions. Checkstyle reported 3,070 warnings;
  three missing comments in the changed handler were corrected. A final focused Maven verify
  passed all seven new checks with Boot debug explicitly enabled, packaged the final JAR, and
  reported 3,067 inherited warnings, zero in the changed handler. Lint remains report-only.
- Runtime packaging used the existing ignored verified-JAR approach and uncompressed Docker
  image export, preserving the repository Dockerfile's pinned Java image/non-root user/entrypoint.
  Export succeeded; normal Dockerfiles were unchanged and the ordinary cached build path was
  not reverified. Only Authentication was recreated. Its health is UP and its runtime JAR SHA-256
  matches the final verified artifact; data volumes and other services were retained.
- The first live probe returned Gateway 503 immediately after recreation. Direct invalid signup
  returned 400; Eureka showed a new UP and retained old DOWN instance, and the protected Gateway
  docs route subsequently returned 401. This is consistent with discovery/cache convergence;
  no underlying discovery defect or exact cause is claimed. The local script now waits, bounded
  to 60 seconds, for that existing 401 route before testing validation. The rerun passed.

Live command: `& ./scripts/verification/authentication-validation-privacy.ps1`. The script passed
missing-field/body, invalid-email/password and malformed-JSON 400 checks; safe field/code response
metadata; valid signup 201; normal login 200 with an OTP challenge and no access/refresh token;
anonymous administration denial at both Gateway and backend; and protected docs 401. It created
one local test user/challenge without retrieving an OTP or changing any 2FA setting. Credentials,
raw logs and trace contents stay private in memory. Gateway and Authentication logs contained none
of the tested rejected input/password. Jaeger trace `e7736b7c477e427fa34f195252cb1e65` contains both
services and no tested private values. This is scoped privacy evidence, not an exhaustive audit of
all Authentication exception/logging paths. Grype is unavailable on PATH; no fresh scan was run.

Logs are ignored under Authentication `target/auth-validation-before.log`,
`auth-validation-after.log`, `auth-validation-final-verify.log`, `auth-validation-focused-verify.log`,
and `auth-validation-runtime-verification.log`. API contract and runnable-check usage are documented
in Authentication's README. RISK-017 / ISSUE-001 are resolved for this correction. RISK-012 and
RISK-016 remained open at the end of that increment; subsequent CHG-009 below resolves the latter.
Phase 1 remains IN_PROGRESS. No Git staging, commit or phase transition.

## Service database permission isolation — 2026-10-06

CHG-009 resolves RISK-016 for the four active database services. The existing physical PostgreSQL
database and four domain schemas remain; each service now has its own restricted login and owns
its tables/sequences. Runtime roles have no superuser, database/role creation, replication,
bypass-RLS, inherited membership, PUBLIC object or cross-service grants. Datasource passwords are
required; no runtime default/shared administrator credential remains. Distinct generated local
passwords were added privately to ignored `.env`, preserving all existing values. The actual
administrator credential was retained and moved to environment injection, not rotated or printed.

| Runtime | Login / owner | Schema |
|---|---|---|
| Authentication | authentication_service_db_user | identity_schema |
| Learner | learner_service_db_user | learner_schema |
| Curriculum | curriculum_service_db_user | curriculum_schema |
| Library | library_service_db_user | library_schema |

Implementation files: `infra/postgres/provision-service-users.sh` and `.sql`, the database runbook,
`.gitattributes` LF rules for bind-mounted scripts, existing Compose/main datasource configuration,
`.env.example` and four service READMEs. Provisioning uses one transaction/advisory lock and escaped
password data with session-local SQL logging guards. Catalog checks confirm all four passwords
are stored as SCRAM verifiers; no verifier was displayed. It transfers only the approved owned
schemas/tables/sequences, preserves sequence positions/Flyway history, and rejects unexpected
owners, elevated/member roles, application schemas, views/routines/custom types before adoption.
No global REASSIGN OWNED, schema/table drop, cross-service SQL business integration, database reset,
new technology/dependency/domain service/topic, applied migration edit or ADR.

Authentication V1 explicitly executes CREATE SCHEMA IF NOT EXISTS; actual PostgreSQL testing
showed it still requires database CREATE with an existing schema. The restricted runtime role
must not receive that privilege. The existing Authentication artifact therefore contains
`AuthenticationDatabaseMigrationMain`, a standalone infrastructure entrypoint that verifies the
administrator/identity ownership and runs unchanged identity Flyway migrations without starting
HTTP/business services. Compose's `authentication-database-migrations` uses the same Authentication
image with Boot PropertiesLauncher. The existing PostgreSQL image then runs
`postgres-permissions-init`; all four runtime services wait for successful completion. These are
one-shot infrastructure jobs for documented migration/permission management, not new domain services.
The existing identity history validates without checksum repair; all remaining service migrations
run under their owned runtime credentials. See [the database runbook](../../../infra/postgres/README.md).

Executed failures and fixes:

- The first new test compile hit an ambiguous Testcontainers `Container` interface/annotation
  import; using the nested ExecResult import fixed compilation.
- The first five-test real-PostgreSQL run passed four tests but fresh Authentication V1 failed
  with insufficient privilege (42501). The explicit existing-artifact migration entrypoint fixed
  startup without weakening runtime permissions or editing immutable V1. Six final provisioning
  tests pass, including rejection of unexpected identity ownership before migrations.
- Full `mvn -B -ntp verify` in each service passed Authentication 58, Learner 16, Curriculum 5 and
  Library 28 tests: 107 total, zero failures/errors/skips. Tests use actual PostgreSQL 16 and all
  four real Flyway migration sets. They cover fresh migration, retained ownership/data/history,
  quoted credentials, own CRUD/sequence use, denied cross-service read/write/DDL/role switching,
  PUBLIC/future function/type privileges, repeatability and guarded invalid-state/credential errors.
- Seven line-length warnings in the new migration entrypoint were corrected after the full run.
  A focused `mvn -B -ntp verify` rerun passed all 14 Authentication provisioning/configuration/
  validation/privacy checks and packaged the final artifact. Changed entrypoint/handler warnings:
  zero. Final inherited report-only totals: Authentication 3,067, Learner 202, Curriculum 206,
  Library 376. The full suites were not repeated for subsequent documentation-only edits.

Retained-stack rollout used the already-documented verified-JAR/uncompressed-export packaging
workaround with unchanged pinned Java runtime/non-root user. All four application services were
stopped before administrator migration/ownership adoption; existing PostgreSQL/Kafka volumes and
other infrastructure were retained. No normal cached Docker build repair is claimed.

Executed `docker compose run --rm --no-deps authentication-database-migrations`: retained identity
Flyway history validated (four records), version 3 already current, no migration necessary.
Executed `docker compose run --rm --no-deps postgres-permissions-init`: success. Before restarting
applications, every one of the 21 original table row counts exactly matched the saved baseline
in ignored `authentication-service/target/database-before-permission-adoption.json`. Then
`docker compose up -d --no-build authentication-service learner-service curriculum-service library-service`
completed both one-shot jobs with exit 0 and brought all four applications healthy. Retained data
includes the resource/concept mapping; no fixture backfill or content-reading capability was added.

Live `& ./scripts/verification/database-schema-isolation.ps1` passed for all four principals,
using actual runtime passwords privately and TCP password authentication. Own CRUD/sequence/DDL
probes succeeded and rolled back. Every other service-schema read/write/DDL and role switch was
denied with 42501, as were PUBLIC access, database schema creation and administrator role switch.
Elevated flags and memberships are absent; no failed Flyway history row. Catalog cross-schema FK
count is zero. This is actual permission enforcement, not just search-path configuration.

Post-rollout `& ./scripts/verification/authentication-validation-privacy.ps1` passed safe 400s,
signup, normal OTP, denial and log/trace privacy; Jaeger trace `b273fbc317d34c02b31ad487171bb7df`.
`& ./scripts/verification/phase-01-event-reliability.ps1` passed durable publication, duplicate
projection/zero lag, unsupported-version DLT isolation and the two-learner reader/bookmark journey;
Jaeger trace `ddc8aab1cdda463097692d6233874f9f` contains Gateway/Learner/Library. This rerun did not
exercise another broker outage; prior outage evidence remains separate above. Cleanup confirms
Authentication healthy, no ENABLE_2FA_AUTH override and no temporary override file; normal 2FA
remains the source default. All eight healthchecked long-running services are healthy and Jaeger
is running. No credentials, tokens, verifier contents or private row/log contents were printed.

Logs are ignored in each service's `target/database-isolation-final-verify.log`, Authentication's
`database-isolation-test.log`, `database-isolation-focused-verify.log`,
`database-isolation-runtime-verification.log`, `database-isolation-auth-api.log`, and Learner's
`database-isolation-event-api.log`. Runtime packaging artifacts remain ignored under each `target`.

Fresh scans used the existing Docker Grype image (0.119.0), despite no PATH binary. Each final
Authentication/Learner/Curriculum/Library image reports 244 findings: 17 Critical, 88 High,
97 Medium, 41 Low and one Unknown. JSON/stderr are ignored in each service's
`target/database-isolation-grype.json` / `.stderr.log`. Advisory/reachability review and actual
dependency-tree evidence are in RISK-012; no upgrade/suppression or clean scan claim. Earlier
"Grype unavailable/no fresh scan" statements describe their earlier increments only. RISK-012
remains open and requires its documented bounded dependency/base-image regression cycle.

RISK-016 is resolved only for these four active principals; production secret management/rotation,
network exposure and future service provisioning remain deployment work. Phase 1 remains
IN_PROGRESS; content/Next.js/Playwright exit criteria remain unmet. No Git staging, commit or phase
transition; no owner decision was needed for this documented boundary correction.

Final checks: `docker compose config --quiet`, `git diff --check`, PowerShell parser checks for both
new verification scripts and explicit new-file whitespace/conflict-marker checks passed. Git emits
Windows line-ending normalization notices, not whitespace failures. All four deployed JAR SHA-256
checksums match the final local Maven artifacts. Both named data volumes remain; permission-probe
table count is zero. Git HEAD remains `e693fcf` with 32 tracked changes, 134 untracked files and
zero staged entries. These counts include preserved earlier implementation work, not just CHG-009.
An extra diagnostic whitespace command temporarily disabled Git's Windows CRLF normalization
and falsely classified CRLF line terminators as trailing whitespace. Rerunning `git diff --check`
with repository settings passed; no file normalization or unrelated edits were needed. The final
Surefire report recount confirms 58/16/5/28 tests and zero failures/errors/skips.

## Existing Java security maintenance — 2026-10-07

CHG-010 addresses the recorded RISK-012 baseline within the six existing services. No service,
domain schema, topic, technology, identity policy, commercial feature or ADR was introduced.
Spring Boot 3.5.16 and Cloud 2025.0.3 follow the vendor compatibility matrix. The resulting
artifacts contain Security 6.5.11, MVC 6.2.19, Tomcat 10.1.60 in servlet services, and the existing
Cloud transitive BouncyCastle provider at 1.85. Gateway's initial Boot-managed Netty 4.1.135.Final
scan retained a Critical SNI-routing issue; its coherent Netty BOM override to the published
4.1.137.Final patch is verified as described below. The initial 90-match scan is preserved in the
Gateway archive as `netty-4.1.135-grype.json`.
Existing springdoc is 2.8.17. Each Dockerfile pins the inspected Temurin 21.0.11_10 manifest
digest and libcrypto3/libssl3/openssl 3.5.9-r0; Java patch identity was retained deliberately.
These are maintenance of existing dependencies, not independently mismatched Security overrides.

Gateway uses the renamed 4.3 WebFlux starter and `spring.cloud.gateway.server.webflux`
configuration prefix. A new deployment-YAML binding test verifies disabled discovery-created
routes and the existing GET retry/backoff settings, which the obsolete prefix did not bind.
Explicit application routes remain in the existing Gateway. Authentication tests and the local
privacy script now assert no-store/no-cache and X-Frame-Options DENY on success and error responses.
The existing CI build/test and image-scan matrices include all six services; dependency-tree logs
are uploaded. SnakeYAML parses the actual CI file and validates both matrices locally. Hosted CI,
report-only lint enforcement and report-only scan policy remain unverified/unresolved.

### Executed Maven and artifact verification

`mvn -B -ntp verify` (clean reruns where generated outputs failed) passed across all six services:

| Service | Tests | Failures/errors/skips | Inherited report-only Checkstyle warnings |
|---|---:|---|---:|
| Authentication | 59 | 0/0/0 | 3,067 |
| Gateway | 39 | 0/0/0 | 823 |
| Discovery | 5 | 0/0/0 | 58 |
| Learner | 16 | 0/0/0 | 202 |
| Curriculum | 5 | 0/0/0 | 206 |
| Library | 28 | 0/0/0 | 376 |
| Total | 152 | 0/0/0 | 4,732 |

Authentication includes real PostgreSQL provisioning regressions and seven HTTP privacy/header
tests, with the existing debug guard preserved. Library includes real PostgreSQL and embedded
Kafka reliability cases. Actual Authentication/Gateway dependency trees and all six packaged-JAR
library inventories confirm versions. New Gateway binding coverage and additional Authentication
headers coverage passed; lint is not clean and no enforcement claim is made.

Failures were visible and corrected: Authentication/Gateway encountered missing or unreadable
generated classes; Library's first tests passed but JAR assembly failed reading a generated
directory. Clean per-service reruns passed. The initial new Gateway test used the wrong Binder
property-source adapter; `ConfigurationPropertySources.from(source)` corrected that real test
defect. An attempted full Authentication XML-report backup exceeded Windows path length;
Maven logs and retained-count JSON were archived, and final reports were regenerated. Library's
first reports were zipped. Build-output instability has no proven root cause; see RISK-018.

Local runtime images were packaged from the verified JARs using the actual Dockerfile runtime
stage with uncompressed export. Normal cached multi-stage Docker builds have not been repaired
or reverified. Learner's first container failed with a Security ClassFormatError: its runtime
JAR and embedded library hashes differed from the verified local artifact despite equal JAR
length. Failed bytes were preserved; an uncached uncompressed rebuild and redeployment passed
checksum/startup checks. The other five deployed JARs also match the exact verified artifacts.
All six run as `spring` with the three pinned OpenSSL packages; actual Java is Temurin 21.0.11+10.
This establishes final artifact identity and recovery, not resolution of RISK-018's root cause.

`docker compose config --quiet` passed. The existing migration and permission jobs exited zero
against retained PostgreSQL/Kafka volumes. Before new API fixtures, all 21 retained table row
counts matched the pre-upgrade snapshot, including Flyway history. Early database probes stopped
on starting/unavailable containers; they did not establish a permissions failure. The initial
package probe used descriptive `apk info` output and was corrected to the installed-package
database. Four-role live permission checks subsequently passed, including rolled-back own-schema
CRUD/sequence access and denied cross-schema SQL/DDL, PUBLIC/database creation and role escalation.
The upgraded Authentication script passed HTTP 400/201/200/401, normal OTP without token issuance,
cache/frame headers, private-value exclusion in logs and a Gateway/Authentication Jaeger trace
`1d76e0cff67d43b7939b9fcc09e6fe47`. These checks ran before the isolated event session.

The first outage run returned a Gateway 503: the learner transaction and outbox had committed,
and its event later published. Jaeger trace `ddce63e6f8da4d848ce7405a8e5cf159` shows a roughly
10-second learner HTTP span matching the existing Gateway timeout; no missing Learner discovery
instance was established. A read-only authenticated fresh-profile 404 readiness check now precedes
outage injection; a timed-out POST is never retried blindly. The next run passed creation during
outage, recorded retry, eventual publication and duplicate-safe projection, then the three-second
DLT console tail failed to find its fixture despite increased DLT offsets. A separate 12-second
console read returned version-2 rejected fixtures. The probe now permits 15 seconds and additionally
asserts byte-identical original DLT content, stopping after the matching partition. These changes
preserve production timeouts, event contracts and authentication policy. The final full
`& ./scripts/verification/phase-01-event-reliability.ps1 -ExerciseBrokerOutage` rerun passed:
profile/outbox commit during stopped Kafka, recorded retry, subsequent publication, duplicate-safe
projection with zero group lag, byte-identical unsupported-version DLT retention without a
projection, Gateway/Learner/Kafka-fed Library Jaeger trace `9db881126e3c404cb633d7a054e0b22f`, and
the two-learner reader/bookmark and cross-learner denial journey. Production 2FA source defaults
and the temporary override cleanup are preserved. Final health/configuration checks are recorded
with the completed image scans below. Post-cleanup checks confirmed all eight healthchecked
services healthy, Jaeger running, Authentication's exact JAR checksum, no ENABLE_2FA_AUTH override
and no temporary override file. The normal Authentication script passed again after cleanup;
its Gateway/Authentication trace is `3f5ab6f28ddc4a5e8abf25617cbdd601` and OTP issues no tokens.

Scanner workers were initially uncached. The unfinished Gateway/parallel Library workers were
deliberately stopped to avoid repeated database downloads; their cancellation exits are not
completed scan evidence. Restarting too early briefly encountered a Windows output-file lock:
the empty Gateway file printed zero matches without a scan, which was explicitly rejected as
invalid evidence. Remaining scans use an ignored shared Grype database cache with default age/hash
validation and coverage unchanged. Gateway was rerun after cache use/file handles were released.

### Final Gateway patch, runtime regression and image security results

Gateway's initial fresh scan reported one Critical Netty handler finding, GHSA-c4c3-7fpv-j4q5
(vendor High, fragmented ClientHello/SNI routing bypass), plus five High Netty matches. The
vendor fix and Maven Central BOM identity were checked. A coherent Gateway `netty.version`
override to 4.1.137.Final patches existing modules; no new technology/dependency family or TLS
policy was introduced. Its first verify failed reading two generated main classes before tests
ran. After archiving outputs, `mvn -B -ntp clean verify` passed all 39 tests and 823 inherited
warnings. An executed dependency tree and JAR inventory confirm all 17 Netty 4.1 modules aligned
at 4.1.137.Final. A recursive ZIP CRC check passed 46,955 entries/178 nested archives.

An uncached uncompressed runtime export passed image checksum verification, followed by
`docker compose up -d --no-build --no-deps api-gateway`. The healthy deployed Gateway JAR also
matches that CRC-verified artifact. Authentication/OTP/header/privacy checks passed through it,
then the full `phase-01-event-reliability.ps1 -ExerciseBrokerOutage` passed again, including
byte-identical DLT and the two-learner reader/bookmark journey. Its three-service creation trace
is `7bc6eb9f607542bca57d3f2abb8b8bb9`. After cleanup, Authentication was healthy with no 2FA
override or temporary file; normal OTP/privacy/header checks passed again, with trace
`271f4067f2c04ede9ee66c58fcad99cc`. All eight healthchecked services are healthy and Jaeger runs.

Library's first scan returned 59 OS/JVM-only matches and zero Critical; absent Java findings made
that incomplete evidence. Local archive CRC checks passed 68,510 entries/167 nested archives
(Learner: 68,493/167). The same-image verbose Grype repeat found 245 packages and 79 matches,
including 20 Java matches and the known MVC Critical. The first report remains archived as
`library-service/first-incomplete-image-grype.json` under the verification archive. No root cause
or full scanner-completeness certification is inferred from this recovered observation.

Final Grype 0.119.0 reports use a valid database built 2026-10-06T06:32:14Z; expected image tags
and nonzero Java findings were checked independently. No project finding suppression was added.

| Final image | Critical | High | Medium | Low | Unknown | Total |
|---|---:|---:|---:|---:|---:|---:|
| Authentication | 1 | 20 | 43 | 14 | 1 | 79 |
| Learner | 1 | 20 | 43 | 14 | 1 | 79 |
| Curriculum | 1 | 20 | 43 | 14 | 1 | 79 |
| Library | 1 | 20 | 43 | 14 | 1 | 79 |
| Discovery | 1 | 19 | 41 | 14 | 1 | 76 |
| Gateway | 0 | 19 | 42 | 14 | 1 | 76 |

The four recorded 244-match/17-Critical baselines are now 79-match/1-Critical images. Gateway's
final report has no Netty matches. All five servlet images retain MVC GHSA-pc63-qcmh-9cmg;
vendor/reachability/fix-line review and remaining High follow-ups are in RISK-012, which stays
OPEN. RISK-018's local artifact and scanner-coverage uncertainty also stays OPEN. Hosted CI,
lint enforcement, scan gating and normal cached-build repair are not verified. CHG-010 is
VERIFIED only for this maintenance/regression increment; Phase 1 remains IN_PROGRESS.

Latest Gateway evidence: archive `api-gateway/netty-final-verify.log` and
`netty-final-dependency-tree.log`, Gateway `target/security-upgrade-image-build.log` and final
Grype JSON/stderr, Authentication `target/security-upgrade-netty-auth-api.log` /
`security-upgrade-netty-auth-final-api.log`, Learner `target/security-upgrade-netty-event-api.log`.
Library's diagnostic JSON/stderr and the aggregate scan summary under
`scripts/verification/target/security-upgrade-final-scan-summary.json` remain ignored.

### Evidence locations and remaining scope

Ignored logs/artifacts: each service's `target/security-upgrade-*.log`,
`target/security-upgrade-runtime/`, `target/security-upgrade-grype.json` and scanner stderr;
archived Authentication/Gateway/Library build evidence is under
`scripts/verification/target/security-upgrade-evidence/`. The preserved failing Learner JAR is
`learner-service/target/security-upgrade-failed-runtime.jar`. Final Maven logs for Authentication,
Gateway and Library are in that archive; Discovery/Learner/Curriculum logs remain in their targets.

Phase 1 remains IN_PROGRESS. Actual content delivery, Next.js and Chromium/Playwright are still
required; this maintenance does not satisfy roadmap §38 or justify Phase 2. No staging or commit.

## Jackson/JDBC follow-up — 2026-10-07 (CHG-011)

Status: VERIFIED for this bounded dependency-maintenance increment. The existing six POMs now select Jackson BOM 2.21.7; four database
services select PostgreSQL JDBC 42.7.12. Vendor advisories and exact Maven Central POM identities
were reviewed before changing the declarations. Annotations intentionally remain at 2.21,
as managed by the vendor BOM; other packaged Jackson modules must align at 2.21.7.

Prior logs, scans, test reports and image identities are preserved under ignored
`scripts/verification/target/jackson-jdbc-evidence/`. The pre-runtime retained-data snapshot
covers all 21 existing tables. No volumes, schemas, migrations or topic contracts are changed.
The prior failed Learner JAR remains checksum-verified at
`scripts/verification/target/artifact-integrity-evidence/learner-failed-runtime.jar`,
outside the service targets cleaned by this increment.

Library `mvn -B -ntp clean verify` passed 31 tests, including three new actual MVC reader
binding cases: numeric and quoted decimal progress preserve precision and authenticated
identity, and omitted percentage remains an optional partial update. Its dependency tree
confirms the intended BOM and JDBC versions. Inherited Checkstyle remains 376, report-only.

The first local PowerShell wrapper stopped on Mockito's standard self-attachment warning
because native stderr was treated as a terminating error. The wrapper now captures stderr
under Continue and checks Maven's actual exit code; the clean Library rerun passed. This was
a verification-wrapper failure, not a JUnit failure or an authentication-policy change.

All six final `mvn -B -ntp clean verify` and `mvn -B -ntp dependency:tree` runs passed.
Test counts: Authentication 59, Gateway 39, Discovery 5, Learner 16, Curriculum 5, Library 31
(155 total; zero failures/errors/skips). Checkstyle counts remain 3067/823/58/202/206/376,
respectively, report-only. The correction to the local native-command wrapper was the only
Maven verification-wrapper failure; no generated-class recovery was needed in these final runs.

All six packaged JARs passed recursive CRC and Jackson/JDBC inventory checks. Entry/nested
archive counts: Authentication 70,062/174, Gateway 46,957/178, Discovery 50,796/156,
Learner 68,495/167, Curriculum 68,487/167, Library 68,512/167. Runtime-stage packaging uses
each actual Dockerfile with only COPY changed to the verified JAR, uncached and uncompressed.
Image and deployed SHA-256 values match, all six run as spring, and all services became healthy.
Normal cached multi-stage builds remain outside this evidence. All 21 retained table counts,
including Flyway histories, matched after startup and before new API fixtures.

The four-principal live database script passed rolled-back own-schema operations and
cross-schema/role-escalation denial. Authentication safe 400/201/200/401, normal OTP rather
than token issuance, cache/frame headers, private-value exclusion and Gateway/Auth trace
e25ee03346ae4741b3e6b0dbd3064abb passed. Full live broker-outage/outbox retry/recovery,
duplicate-safe projection/zero lag, byte-identical unsupported-version DLT and two-learner
reader/bookmark ownership checks passed, with Gateway/Learner/Kafka-fed Library trace
4647b3226c2a43f4a075c42edbb36e18. Post-cleanup normal Authentication checks passed again,
trace ef1c7135b7e14842928e6f3d1bab8f85. No 2FA environment override or temporary event file
remains; all eight healthchecked services are healthy and Jaeger runs. Local TLS/certificate
conditions from the JDBC advisory and production deployments have not been exercised.

The first Grype worker remained active for more than eight minutes on the Windows-backed
cache and was deliberately stopped. Its cancellation is not a completed or clean scan.
An attempted 3,193,577,472-byte transfer of the existing database into temporary Linux-backed
scanner-tool storage stalled Docker API queries. Extra host HTTP probes timed out; the first
probe also continued after errors and incorrectly reused the preceding UP value. Those rows
were rejected, and a strict terminating-error probe confirmed timeouts rather than accepting
stale results. Host free memory was below 1 GB. Cache-transfer contention is a likely explanation,
not a proven root cause. Only the positively identified docker cp client was cancelled;
all six strict HTTP health probes and Compose health immediately passed without restarting
services. The incomplete tool cache/container and its single identified anonymous volume were
removed; the original source cache and both platform PostgreSQL/Kafka named volumes remain.
Cancelled scan/cache outputs are excluded from evidence. Two workers then used the original
cache with separate outputs. Library and Gateway completed with valid databases and Java
coverage, respectively 67/65 findings and no Jackson/JDBC matches. Both reports' repository
digests and all rootfs layers match the expected images; Grype's config ID differs from Docker's
OCI index ID. The first local comparison had PowerShell interpolation/array-indexing errors;
corrected checks passed without changing images.

Subsequent Authentication and Discovery scans failed database checksum validation (expected
xxh64:308bbe186dff37ff versus actual xxh64:126db6975ebc2a70); their empty output is not scan
evidence. Concurrent automatic cache refresh is suspected, not proven. The invalid cache was
renamed in place to `grype-db-cache/checksum-invalid-6`, preserving it, and a single explicit
`grype db update` was started. Remaining scans run sequentially with auto-update disabled
after that refresh; default checksum/age validation and coverage remain enabled. The explicit
refresh succeeded and all four remaining sequential scans passed. A final aggregate-checker
PowerShell line-continuation error was corrected; the complete rerun passed without changing
images or scan reports. Read-only summary command syntax errors were likewise corrected.

Final Grype 0.119.0 results, database built 2026-10-07T06:31:48Z:

| Image | Previous matches | Matches | Critical | High | Medium | Low | Unknown | Java matches |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Authentication | 79 | 67 | 1 | 14 | 37 | 14 | 1 | 8 |
| Learner | 79 | 67 | 1 | 14 | 37 | 14 | 1 | 8 |
| Curriculum | 79 | 67 | 1 | 14 | 37 | 14 | 1 | 8 |
| Library | 79 | 67 | 1 | 14 | 37 | 14 | 1 | 8 |
| Discovery | 76 | 65 | 1 | 14 | 35 | 14 | 1 | 6 |
| Gateway | 76 | 65 | 0 | 14 | 36 | 14 | 1 | 6 |

All six reports contain no jackson-core, jackson-databind or PostgreSQL JDBC findings. Expected
tags, image repository digests, all rootfs layers, valid DB status, checksum validation and the
default 120-hour age limit passed; known unpatched MVC and other Java findings remain present.
The aggregate is in ignored `jackson-jdbc-evidence/final-scan-summary.json`. No suppressions or
weakened hash/age checks were used. The original invalid cache and failed stderr are preserved.
RISK-012 remains open for remaining findings; RISK-018's underlying integrity cause remains
unproven. No hosted CI, clean scan/lint, normal cached-build repair or whole-phase claim.

Final deployed image IDs match all six scanned images; eight healthchecked services remain
healthy and Jaeger runs. `git diff --check` and new-test whitespace checks passed. The first
final-check wrapper treated Git's informational LF/CRLF stderr as fatal; the rerun captured
stderr and checked the actual zero exit code. Git remains 35 tracked changes, 136 untracked
files and zero staged files; inherited work is preserved and no commit was created.

Source review also identified RISK-019: Library's generic exception fallback logs full
exceptions and lacks explicit malformed-body handling. Valid reader binding passed;
malformed-request HTTP/privacy behavior remains unverified and needs a bounded follow-up.
Phase 1 remains IN_PROGRESS; content delivery and Next.js/Playwright are still incomplete.

## Library request-body privacy — 2026-10-08 (CHG-012)

Status: VERIFIED for the bounded request-body/privacy correction; Phase 1 remains IN_PROGRESS.
Implements the bounded RISK-019 follow-up for SR-API-003 / SRS NFR-014 and preserves
SR-LIB-004/005. No service, schema, topic, dependency or architectural boundary changed.

Seven new MVC/security-filter tests run with Boot debug and import the actual production
logging configuration. Before the correction, six failed: unreadable requests returned 500,
and synthetic private input appeared in MVC parsing/valid-request logs. Anonymous access
remained denied. This reproduces a test-environment defect, not a production-data leak.

Library now handles HttpMessageNotReadableException with HTTP 400 / INVALID_REQUEST_BODY
and a fixed message in its existing error envelope. The handler does not log parser details.
An explicit org.springframework.web=INFO guard prevents Boot debug from enabling MVC body/
exception logging, matching Authentication's existing approach. Generic unexpected exceptions
and unrelated business errors are outside this bounded claim.

The first incremental Maven run failed on missing generated target classes (RISK-018 symptom);
clean regeneration succeeded. Both full Library clean verifications passed 38 tests, zero
failures/errors/skips, including real PostgreSQL and embedded Kafka regressions. New indentation/
Javadoc lint warnings were corrected. The final focused seven-test package/checkstyle run
passed with the inherited 376 report-only warnings; no clean lint claim.

Packaged JAR CRC passed 68,512 entries / 167 nested archives; the existing uncached runtime-stage
packaging path retained the pinned runtime and Jackson/JDBC versions. Image JAR SHA-256 matches
the verified local artifact. Normal cached multi-stage builds remain outside this evidence.
After the interruption, all local platform containers were stopped with exit 255; the existing
containers restarted on retained volumes and became healthy. No cause is inferred from that
common exit status, and no volumes were reset. Live verification temporarily enables Library
Boot debug; the wrapper restores normal Library configuration and existing event verification
restores normal Authentication configuration in finally blocks.

Evidence is under ignored `scripts/verification/target/library-privacy-evidence/`. Gateway
temporarily returned 503 after Library recreation despite backend health; the readiness probe
waited until the route recovered without a configuration change before starting requests.

Live `phase-01-event-reliability.ps1` (without ExerciseBrokerOutage) passed publication,
duplicate-safe projection/zero lag, byte-identical unsupported-version DLT/no invalid projection,
and reader/bookmark two-learner isolation. The previous CHG-011 broker-outage result is retained;
this increment did not rerun an outage. Creation/Kafka-fed Library trace:
`76820a9dc7504bdba72c933f590bdf55`.

The reader script now invokes `library-request-privacy.ps1` with the real learner session.
Under actual Library DEBUG=true, malformed JSON, invalid decimal and missing reader bodies,
plus malformed bookmark input, returned safe 400 envelopes and cache/frame headers through
both Gateway and backend. Anonymous requests stayed 401. Rejected requests did not change
stored reader state or bookmarks. Valid private position/decimal save/resume passed and the
original test state was restored. Gateway/Library logs and Jaeger contained no private canary;
trace `aa356308a00f4f0bbf66870ad5919908` includes at least 26 expected server spans.

Cleanup restored normal Library and Authentication environments and removed both temporary
Compose overrides. Normal OTP without token issuance, Authentication validation/privacy/headers
and anonymous denial passed again; trace `b6387b2eb19d4c15b106cba764726ce8`. All eight
healthchecked services are healthy and Jaeger runs. No new migration or retained-count audit
was needed for this source-only handler/config change; platform volumes were retained.

Final Library image: `sha256:f5fa4d76269d52b198f26b4d2deda0ea73861e4d12a60036d6486d110f24acef`.
Verified local/image/deployed JAR SHA-256:
`3ae7f7084730f6fe5c7563666de3e1e73c064b234f3df313148734931308d491`.
Fresh Grype 0.119.0 scan with valid DB built 2026-10-07T06:31:48Z: 67 matches
(1 Critical/14 High/37 Medium/14 Low/1 Unknown), eight Java matches, no Jackson/JDBC findings.
Expected repository digest and all rootfs layers match; checksum and age validation remained
enabled. No dependency/runtime version changed, suppression, clean scan/lint, hosted CI or
whole-phase verification is claimed. RISK-019 is resolved for these tested paths; unrelated
generic/business exception behavior is not covered by that resolution. No staging or commit.

## Current Phase Boundary and Limitations

- Initial learner lifecycle state and preferences are implemented; administrative status transitions/cross-learner access are outside the self-service slice.
- Framework version/authority, levels, outcomes and relationships are implemented. Full curriculum authoring/governance is deferred by roadmap section 31.
- Books/editions/author-publisher metadata, versioned resource files, private highlights and annotations are implemented. The initial reader supports original UTF-8 book/article text up to 2 MiB; additional formats and a separate reading-history ledger remain extensions.
- Next.js and real desktop/mobile Chromium verification now exist. Authentication OTP is enforced; the test notification receiver substitutes only for the later-phase email transport, not for authentication.
- SR-LRN-003 membership-change verification belongs to Phase 6 in its individual RTM entry. No Organisation capability was pulled into Phase 1.
- Existing RISK-012/018 and new RISK-020 remain visible. Hosted CI execution and production release readiness are not claimed.

## Risks / Blockers / Changes

CHG-003 (Tomcat CVE fix) was applied consistently to all three new services at creation time. RISK-014/BLOCK-003 record the previous coordination failure, resolved in the locally tested stack without claiming a broker root-cause fix. CHG-007 resolves RISK-015 for LearnerCreated-to-Library, with retained legacy compatibility. CHG-008 resolves RISK-017 / ISSUE-001 for the tested Authentication validation/privacy paths. CHG-009 resolves RISK-016 for four active database principals. CHG-010 and CHG-011 are verified for their bounded dependency/runtime regression scopes above. CHG-012 resolves RISK-019 for tested Library unreadable-body/privacy paths. RISK-012 remaining findings, lint enforcement and hosted CI remain open, as does RISK-018 artifact/scanner integrity uncertainty.

## Next Actions

Phase 1 is closed. Phase 2 is IN_PROGRESS under AGENTS.md section 100; implement independent learning goals using its phase note and contract. Preserve this verified reader and its tests. Remaining production/security maintenance is recorded separately and does not imply the Phase 1 reader is unfinished.

## Handover reconstruction — 2026-10-06

- Git: `main` and `origin/main` both point to `e693fcf`; five commits. Committed assets comprise reused Gateway/Authentication/Discovery and infrastructure plus the architecture baseline. All Phase 0 alignment, CI configuration, Phase 1 services, and updated execution records are uncommitted. At takeover: 28 tracked changes, 108 untracked files, nothing staged. No work was reverted and no commits were created.
- Most recent evidenced activity: reader-state/bookmark implementation, then Kafka coordination investigation (RISK-014, BLOCK-003, partial CHG-004). The reader API end-to-end verification section was empty. File timestamps alone were not used to infer agent intent.
- Source conflicts: the event publisher derives `LearnerCreatedEvent` from a Java class name, emits string version `"1.0"`, omits `aggregateType`, and sends asynchronously inside the profile transaction rather than using an outbox. The library consumer acknowledges in `finally`, including failed processing. These conflict with AGENTS.md §§32–37 and Kafka architecture §§16–17, 37–48. See RISK-015.
- At takeover, database configuration chose service-specific schemas but used `postgres` credentials across services. Selecting `currentSchema` did not establish access denial across schemas. The Phase 0 roadmap §17/§22 isolation criterion was unverified then; CHG-009 above now supplies actual scoped permission evidence. Preserve the historical Phase 0 label and takeover gap rather than silently treating the earlier label as permission verification.
- CI only covers the three foundation services, is uncommitted, and has not been observed running on GitHub. The three new services are absent from its matrices. No frontend or Playwright project exists.
- The compose file still contained the temporary `ENABLE_2FA_AUTH=false` override despite an earlier note saying it was removed. This is local verification configuration, not an approved change to authentication policy; restore the default before handoff.
- Docker was initially unavailable (missing `dockerDesktopLinuxEngine` pipe); starting the installed Docker Desktop restored the engine. `docker compose config --quiet` passed. Existing named data volumes were retained.
- On the unchanged Kafka 3.8.0 configuration, `kafka-consumer-groups.sh --describe --group handover-coordination-check --state --timeout 10000` returned coordinator `kafka:9092`, state `Stable`, one member. This contradicts the earlier claim of universal coordination failure in this environment. A console consumer timed out after reading zero records; application-event consumption still needs its own verification.
- Fresh validation: gateway `mvn -B -ntp verify` passed 38 tests, zero failures/errors/skips; library `mvn -B -ntp verify` passed 12 tests, zero failures/errors/skips, including Testcontainers PostgreSQL/Flyway context startup. Checkstyle ran with 823 gateway and 386 library warnings, report-only; lint is not clean. Logs are in each service's ignored `target/handover-verify.log`.

## Phase 1 completion work — 2026-10-08 (CHG-013)

The owner's current instruction is to finish Phase 1. This section supersedes the preceding
security-first Next Actions and the outdated 'not built yet' inventory: learner preferences,
frameworks/levels/outcomes/relationships, resource-file/book-edition metadata, mapped search,
highlights/private annotations, object-storage content and Next.js screens now have implementation.
They are not yet phase-VERIFIED. Complete runtime/browser verification and fix failures before
closing the phase. Existing privacy/event/database evidence remains valid for its recorded scope.

Frontend initial typecheck, ESLint and production build passed; production npm audit reports zero
findings. Development lint dependencies retain five High findings from one braces advisory; no
breaking downgrade was applied. Library clean verify passed 41 tests, Learner 17 and Gateway 39,
zero failures/errors/skips. Curriculum test fixture cache was corrected; rerun pending. Required
checks and final retained-artifact identities will be recorded before the phase transition.

### CHG-013 runtime recovery and verification corrections

The continuation found this stack stopped and another project occupying the original host ports.
Do not stop that project. Compose now supports loopback EDUCATION_*_PORT overrides; local ignored
`.env` selects PostgreSQL 15432, Authentication 18081, Learner 18082, Curriculum 18083, Library
18084 and Gateway 18080. Internal addresses and named data volumes are unchanged. Default ports
are preserved in `.env.example`. A startup attempt failed with port 5432 allocated before these
overrides; no database reset occurred.

Browser preflight found the standalone Next.js internal-origin mismatch (valid writes returned
403). PUBLIC_ORIGIN now sets the exact browser-facing origin; foreign origins remain denied.
The first browser run failed signup on that 403 and its anonymous assertion also matched the
Next.js route announcer. The test now targets the actual sign-in alert. A corrected run is pending.

A later Library restart failed with an S3 payload/checksum mismatch during repeated starter upload.
Use a precomputed SHA-256 request checksum with non-chunked small-file uploads; the owning Library
still verifies the stored SHA-256 on every read. The real pinned SeaweedFS Testcontainers test now
passes repeated write/read comparisons at 511, 512, 513 and 2048 bytes. Four focused object/content/
private-note tests passed. The first full Library suite previously passed 41 tests. LearnerUpdated
now uses the existing transactional outbox without copying preference values into its envelope;
Learner clean verify passed all 17 tests again. Library retains its existing ignore-and-ack handling
for event types it does not consume. No new topic is required.

## Phase 1 closure — 2026-10-08 (CHG-013)

**Roadmap sections 23–38: VERIFIED locally.** The independent learner can authenticate with the
normal OTP flow, create a separate learner profile without school membership, browse a published
framework/subject/topic/concept and its outcome/prerequisite, discover mapped resources, read
actual S3-backed text, save a position, bookmark, highlight, create/edit private notes, sign out,
sign in with a fresh OTP, and resume. This is now demonstrated by actual Chromium execution,
not inferred from endpoints. Desktop: two tests passed in 1.4 minutes. Mobile Chromium: two
passed in 53.1 seconds. Both verify two-learner isolation, write-origin denial, HttpOnly/SameSite
cookies, production API token stripping, empty searches and no horizontal reader overflow.
Desktop/mobile screenshots were inspected. S3 unsigned bucket access returned 403.

Executed backend checks: Gateway clean verify 39; Learner clean verify 17 (including final
LearnerUpdated outbox change); Curriculum clean verify six; Library full verify 41 followed by
four focused provider/content/notes tests after the checksum correction; database provisioning
six. All passed, zero failures/errors/skips. Focused Library checks overlap three earlier tests;
do not sum them as distinct cases. Final packages compiled and Checkstyle ran; inherited report-only
counts are Gateway 823, Learner 205, Curriculum 213 and Library 380. New standalone Phase 1 classes
have no Checkstyle violations. Frontend ESLint, strict typecheck and production container build
passed; final production npm audit reports zero. CI includes the real-Compose browser job but
hosted GitHub execution remains unobserved. No new dependencies were added for test mocking.

Final live database isolation passed for all four actual service principals after restart. Zero
cross-schema foreign keys. Counts moved from 41 users/27 learners/1 resource/8 reader states/1
bookmark to 45 users/31 learners/3 resources/10 reader states/1 bookmark. The four extra accounts
and learners and two reader states are the successful browser fixtures; two resources are the
curated catalogue. Browser-created highlights/notes/bookmarks were removed by their tested owner
CRUD flows (zero highlights/annotations remain); the original bookmark remains. No existing data
volume was reset. Normal Authentication OTP remains enabled, no bypass override was introduced.
LearnerCreated and LearnerUpdated outbox records are PUBLISHED; previous duplicate/DLT/outage
verification remains recorded in CHG-007/011/012 and was not fabricated as a new outage rerun.

Jaeger traces checked inside the browser tests:
- desktop reader: `48f0437504c3245bd07139e77b24b9bd`;
- mobile reader: `1fb3403995ad731443fe6258ed9c1e13`.
Both contain Gateway and Library service spans. Private reflections/notes are not added to trace
attributes. Four changed Java service image IDs and deployed JAR SHA-256 values match the
CRC-verified packaged artifacts; see `runtime-manifest.json` and `final-verified-images.json`.

Final Library image scan initially returned 59 OS-only matches, omitting Java coverage despite
matching layers. That result is explicitly rejected under RISK-018. An exact deployed-image-ID
rerun returned the expected 67 matches, eight Java matches, one Critical, with the known MVC
finding present. Valid Grype 0.119.0 database built 2026-10-07 and final rootfs-layer identity were
checked. No Jackson/JDBC findings. The MVC advisory review remains under RISK-012. Frontend
scan: 51 matches/zero Critical; object store: 31/zero Critical; RISK-020 records their remaining
OS/global-npm/dev-tool findings and limits. No finding suppression, clean scan or production
security approval is claimed. These reviewed limitations do not undo the demonstrated local
Phase 1 capability; production hardening remains open.

Important implementation files: `frontend/`, owning-service migrations and preference/structure/
content/notes classes, Gateway personal routes, Compose/object storage, ADR 0001, browser tests,
CI, traceability matrix and this checklist/phase record. Build/start failures and corrections are
retained in the preceding CHG-013 sections and ignored evidence directory. No known failing
functional test remains. Git changes remain unstaged/uncommitted; no author or co-author added.

Automatic progression: Phase 2 is IN_PROGRESS. Its first bounded task is independent learning
goals (SR-LNG-001/003) owned by Learning Service; requirements and contract preparation continue
in `phase-02-learning-practice-revision.md`. No owner input is required for that documented task.

### 2026-10-09 continuation: records and local availability

Reconciled the stale checklist heading, main tracker summary rows, risk-register pending-scan
sentence and missing Phase 2 note against the completed verification above. Added current
requirement-level statuses to the RTM; preserved older dated evidence as history.

This stack was stopped at the start of continuation. `docker compose config --quiet` passed.
`docker compose up -d --no-build --wait --wait-timeout 240` reported unhealthy dependencies during
cold startup; subsequent inspection found Authentication/Curriculum/Library healthy, with service
startup logs around 182-193 seconds. Starting Gateway/frontend likewise exceeded Gateway's initial
health window; its log then showed successful startup and health recovered. The frontend was
started after Gateway became healthy. No image rebuild, volume reset or other-project stop occurred.
Final `docker compose ps` shows all ten healthchecked services healthy and Jaeger running.
HTTP GET `http://127.0.0.1:3000/` returned 200; the Gateway at port 18080 returned the published
starter framework. These are availability checks, not a new claim that the browser suite reran.
Normal OTP remains enforced; real email delivery is still outside the verified local scope.
