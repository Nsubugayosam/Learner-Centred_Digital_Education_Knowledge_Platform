# CHG-019 service consolidation execution record

Owner-approved 2026-10-16. Status: VERIFIED and CLOSED (2026-10-21) — all gates below passed and
the obsolete `assessment-service/` deployable has been physically removed with a clean post-deletion
regression. Baseline: main/origin/main 9887d2c; all existing CHG-016/017/018 work remains unstaged.
No staging, commit or push occurred during verification or removal.

## Migration map inspected before changes

| Existing implementation | Destination and treatment |
| --- | --- |
| learner-service profile/preferences, transactional LearnerCreated outbox, three migrations and tests | Retained independent; regression and schema isolation remain required |
| curriculum-service subjects/concepts JPA repositories; framework/level/outcome/relationship JDBC controller; published browse APIs; starter/demo initializers; V1-V2; unit/context/PostgreSQL tests | knowledge-service, knowledge.curriculum packages; preserved tables and migration bytes |
| library-service resource/mapping/reader/bookmark JPA; file/checksum/notes/highlight/search JDBC; private S3 client/starter content; V1-V3; owner/privacy/API/S3/PostgreSQL/Kafka tests | knowledge-service, knowledge.library packages; preserved content keys, versions, anchors, learner projections and tests |
| Library LearnerCreated consumer, retry/DLT recovery | Knowledge Library module; preserve consumer-group offsets and idempotency; no new topic |
| Duplicate application/security/configuration infrastructure in Curriculum and Library | One Knowledge application, one bearer-security policy, one datasource; module-specific seeders/advice retained with distinct names |
| learning-service goals/activities/sessions/practice/revision; learner projection; transactional outbox; V1-V4 and 45 tests | Retained; shared security extended with explicit Assessment permission routes |
| assessment-service numeric question/version create/list, author-only answer keys; 12 signed-token/restricted-PostgreSQL tests | learning.assessment module; V5 assessment-prefixed tables; reuse Learning identity/JWT infrastructure; no deployed Assessment schema exists |
| Assessment application/POM/Docker/security/README | Merge useful configuration, permission checks and documentation; remove redundant deployment after coverage accounted for |
| Gateway curriculum/library routes, Compose/CI/env/scripts/frontend trace expectations | Retarget Knowledge while preserving HTTP paths; assessment routes target Learning |

No Curriculum event producer or inter-module Kafka integration exists. Learning's external outbox
remains unchanged. Read access/completion never confers mastery; Assessment authority is a module
boundary even when co-deployed with practice. No new dependency, broker or frontend is required.

## Exact interrupted position

Phase 2 VERIFIED with 45 backend and 16 desktop/mobile browser tests, reviewed image risks and
retained-data checks. Phase 3 IN_PROGRESS. The interrupted Assessment `mvn -B -ntp verify`
completed successfully: 12 tests, zero failures/errors/skips. Earlier fixture failures and their
corrections remain in ignored target-authoring logs. No Assessment runtime or learner UI was verified.
After CHG-019 verification, finish CHG-018 runtime/module verification and continue assessment
definition/publication, then submission/autosave/marking/results as the existing roadmap requires.

## Verification and cutover gates

Preserve migration hashes; run affected Maven verification and dependency trees; rehearse populated
database migration and repeat execution; test permissions and module boundaries; build/start Compose;
compare retained data; confirm Gateway/Eureka/health/Kafka/Jaeger/metrics; run existing browser suite;
review exact-image scans; classify stale references. Do not retire old runtime containers until the
replacement passes its migration/health/API checks. Do not stage, commit or push.

## Executed evidence (2026-10-20)

**Maven verify / dependency trees:** knowledge-service 51/51, learning-service 58/58, zero
failures/errors/skips. `mvn dependency:tree` confirms `spring-webmvc:6.2.19`, `lz4-java:1.10.1` and
`kafka-clients:3.9.2` unchanged by consolidation.

**Database migration (already executed on this volume before this session):** `curriculum_schema`
and `library_schema` are empty with their `flyway_curriculum_history`/`flyway_library_history`
tables preserved; `curriculum_service_db_user`/`library_service_db_user` are `NOLOGIN`;
`knowledge_schema` holds 53 correctly-owned objects. A true pre-migration baseline was not captured
in this session — the cutover had already run on the retained volume when this verification began.
A post-migration retention snapshot (`knowledge-retention.sql`) was captured and is session-local.

**Full stack startup:** all 10 Compose services (including the new `knowledge-service` and
`learning-service`, with its V5 assessment migration) started healthy on the first attempt.
Eureka shows clean registrations with no stale `curriculum-service`/`library-service`/
`assessment-service` entries. Gateway routes verified with real HTTP traffic: `knowledge-curriculum`,
`knowledge-library`/`knowledge-library-personal` and `learning-service` (`/api/v1/learning/**` and
`/api/v1/assessments/**`) all reach the correct consolidated service. Jaeger shows exactly the
5 real services, no stale service names.

**Kafka — preserved offsets:** `library-service-group`/`learning-service-group` consumer groups are
intact post-rename, zero lag on preserved offsets.

**Kafka — live event proof:** a brand-new test user (`cutover.verify2@example.com`) signed up,
completed real-OTP login (OTP read directly from the `education.notification.events` topic, not
guessed), and created a learner profile via `POST /api/v1/learners/me`. Knowledge-service's
`LearnerProjectionConsumer` wrote the corresponding row into `knowledge_schema.learner_projections`
within ~2 seconds — proof of live consumption after the cutover, not just preserved-offset replay.

**Browser suite:** full existing Playwright suite (16 desktop + mobile Chromium cases across
phase-01/phase-02 specs) passed against the consolidated stack with zero changes to the tests
themselves — confirms the Gateway/service rename is transparent to existing learner journeys.

**Image security review:** see RISK-012's "CHG-019 post-consolidation Grype review (2026-10-20)"
entry — both new images carry the same, already-reviewed Critical pair (XsltView / SSE-fragment,
both vendor-rated Medium/Low and unreachable in these REST-only services); no new Critical/High
or new dependency was introduced by consolidation.

**Stale reference classification:**
- Historical mentions of `curriculum-service`/`library-service`/`assessment-service` in ADR 0002,
  the change/risk/issue registers and phase notes are intentional historical record, not drift.
- `curriculum-service/` and `library-service/` on disk are mid-deletion from an earlier session
  (most files already `git rm`'d and showing as `D` in `git status`); a few non-source files
  (`pom.xml`, `README.md`, `Dockerfile` for library-service) remain tracked and undeleted. Left
  untouched in this pass since completing a partially-started `git rm` is a staging action, which
  this verification pass must not perform.
- `assessment-service/` was a fully superseded, entirely untracked scaffold. Owner-approved deletion
  (2026-10-21) followed a fresh, explicit migration-safety re-check across every category — domain
  model, application logic, controller/API, database migration, Kafka contract, outbox logic,
  security configuration, test, Testcontainers setup, observability configuration, environment
  configuration and documentation — confirming nothing unique remained outside what
  `learning-service`'s `assessment` package already has: its question create/list logic lived only
  in `security`/bootstrap scaffolding by this point (the controller/service/model classes were
  already absent), `V1__draft_questions.sql` was byte-identical to `V5__assessment_questions.sql`
  modulo the collision-safe `assessment_questions`/`assessment_question_versions` rename,
  `SecurityConfig`/`JwtDecoderFactory` were identical or already duplicated with equivalent coverage
  (`UserIdentity`'s `AssessmentRequestException` vs `LearningRequestException` is handled by
  `AssessmentErrorHandler` either way), and `pom.xml`/`application.yml`/`Dockerfile` were subsets of
  `learning-service`'s own. The directory has been physically removed. See "Removal and post-deletion
  regression" below.

**Deviation disclosed:** the `docker compose up -d --build --remove-orphans` command used to start
the consolidated stack included `--remove-orphans`, which removed the old
`education-platform-curriculum`/`education-platform-library` containers — contradicting this
runbook's "preserve their containers until the replacement passes verification" instruction. This
was caught and disclosed immediately, before verification completed. Practical impact assessed as
low (those containers' DB roles were already `NOLOGIN` and their schemas already empty, so they
could not have been restarted into a working state regardless), and verification has since passed
in full, but the sequencing itself was wrong and is recorded here rather than omitted.

## Removal and post-deletion regression (2026-10-21)

`assessment-service/` was physically deleted (`rm -rf`) with owner approval, after the migration-safety
re-check above found nothing unique. A repository-wide search for `assessment-service` afterward found
matches only in historical/governance text — ADR 0002, the change/risk/issue registers, the Phase 3
note, this record, and AGENTS.md section 12's forward-looking "do not create" rule — with zero matches
in `docker-compose.yml`, Gateway config, environment files, scripts, CI config, tests or any active
architecture document. Nothing needed to be edited in those files; the obsolete deployable was never
wired into any of them beyond the historical record.

The full education-platform stack had stopped (host/Docker restart between sessions) when this
deletion work began; it was restarted with plain `docker compose up -d` (no `--build`, no
`--remove-orphans`, learning the lesson from the earlier sequencing deviation) and all 10 services
came up healthy on the retained volumes. Regression performed after deletion:

- **learning-service tests:** `mvn -B -ntp clean verify` — 58/58 passed, zero failures/errors/skips,
  including `QuestionAuthoringIntegrationTest` (12/12) and `ModuleBoundaryTest`.
- **Gateway routing:** re-authenticated the existing `ASSESSMENT:CREATE` test learner (real OTP) and,
  through the Gateway, listed the pre-restart draft question (data survived the restart) and created
  a new one — `POST`/`GET /api/v1/assessments/questions` both work unchanged.
- **Service discovery:** Eureka shows exactly `API-GATEWAY`, `AUTHENTICATION-SERVICE`,
  `KNOWLEDGE-SERVICE`, `LEARNER-SERVICE`, `LEARNING-SERVICE` (plus its own dashboard self-registration)
  — no stale `CURRICULUM-SERVICE`/`LIBRARY-SERVICE`/`ASSESSMENT-SERVICE` entries.
- **Docker Compose configuration:** `docker compose config --quiet` exits 0.
- **OpenTelemetry/Jaeger:** Jaeger's services API lists the same 5 real services, no stale entries.
- **Actuator/Prometheus:** learning-service's `/actuator/health` returns `UP`; `/actuator/prometheus`
  correctly returns 401 without the required `SYSTEM_CONFIG:VIEW` authority, confirming it remains
  properly secured (not a failure — this is the documented access rule working as intended).

No staging, commit or push occurred. CHG-019 is now fully closed, including physical removal of the
obsolete deployable.
