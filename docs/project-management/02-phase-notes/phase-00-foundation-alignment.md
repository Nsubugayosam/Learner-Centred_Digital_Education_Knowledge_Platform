# Phase 0 — Existing Foundation Alignment

**Status:** VERIFIED
**Started:** 2026-10-02
**Verified:** 2026-10-02
**Requirements:** AGENTS.md §4–7, §93–95; `docs/platform/17-implementation-roadmap.md` §2–5

**Subsequent evidence (2026-10-06):** The historical VERIFIED label does not establish clean lint,
hosted CI, current vulnerability remediation or database permission isolation. Takeover identified
shared superuser application credentials (RISK-016); CHG-009 now verifies restricted principals,
retained-data ownership adoption and denied cross-schema access for the four active database
services. See the Phase 1 note and requirements matrix for actual test/runtime evidence.
RISK-012 remains open, including fresh four-image Grype findings; Phase 1 remains IN_PROGRESS.

---

## Objective

Review the existing reusable `api-gateway`, `authentication-service`, `discovery-service` and infrastructure baseline against this platform's documented architecture, identify gaps, and determine what must be modified before Phase 1 begins.

## Services Reviewed

- `api-gateway` (Spring Cloud Gateway, reactive, `com.nilechainlabs.apigateway`)
- `authentication-service` (Spring Boot, JPA/PostgreSQL, `com.nilechainlabs.authentication`)
- `discovery-service` (Eureka server, `com.nilechainlabs.discovery`)
- `docker-compose.yml` (Postgres, Kafka, Discovery, Authentication, Gateway)
- `infra/kafka/topics.conf` + `infra/kafka/init-topics.sh`

## Completed Work

- Read AGENTS.md, `docs/platform/17-implementation-roadmap.md` (§1–5), `docs/project-management/01-implementation-progress-tracker.md` in full.
- Inspected `docker-compose.yml`, `.env.example`, `infra/kafka/topics.conf`.
- Searched all three services + infra for prior-project naming (`church`, `HomeCell`, `homecell`, `Cell`), CI/CD config, linting plugins, OpenTelemetry/Jaeger, Grype/Trivy, Playwright.
- Confirmed Java package namespace (`com.nilechainlabs.*`) is domain-neutral and reusable.
- Confirmed service boundaries (Gateway / Discovery / Authentication) match AGENTS.md §5–7 exactly — no second gateway, no second discovery mechanism, no second identity service exists or is proposed.
- Confirmed Authentication Service already owns `User`/`Credentials`/`Roles`/`Permissions`/`Tokens`/`auth_sessions`/`login_history` via its DAO/repository layer — the *mechanism* is reusable as-is.
- Identified and recorded risks/blockers before modifying anything.
- Maintainer approved CHG-001 and CHG-002 (2026-10-02); executed both, updated all affected code/config/tests, and ran full regression (`mvn test` all 3 services, `docker compose up --build`, live Jaeger trace verification) — see below.

## Findings

### Compatible As-Is

| Component | Finding |
|---|---|
| Service boundaries | Gateway/Discovery/Authentication split matches architecture exactly |
| Java namespace | `com.nilechainlabs.*` — neutral, no rename needed |
| Auth data model | `users`, `roles`, `permissions`, `role_permissions`, `user_roles`, `auth_sessions`, `login_history` — structurally sound; only seed/demo data is domain-specific |
| Kafka transport mechanism | Topic-manifest-driven provisioning (`infra/kafka/topics.conf` + `KafkaTopicManifestConsistencyTest`) matches the "services never auto-create topics" convention implied by AGENTS.md §31/§35 |
| JWT-based auth, API Gateway routing, rate limiting, circuit breaker | Present and reusable; not yet mapped to the full `/api/v1/**` route set in `docs/platform/17-implementation-roadmap.md` §4, but that mapping is Phase 1+ work, not a Phase 0 defect |

### Modified and Verified (executed this session)

| Component | Finding | Resolved Via |
|---|---|---|
| `docker-compose.yml`, `infra/kafka/topics.conf`, auth demo data | Prior-project ("Home Cell" / church cell-group) naming throughout: `homecell-*` container names, `church_cell_db`, `church.identity.events`, `church.notification.events`, `CELL_LEADER`/`MEMBER` demo roles | RISK-008 → RESOLVED, CHG-001 → IMPLEMENTED, BLOCK-002 → RESOLVED |
| Observability stack | Services used Micrometer Tracing + Brave + Zipkin + Prometheus (api-gateway only had the tracing deps at all); architecture docs mandate OpenTelemetry + Jaeger | RISK-011 → RESOLVED, CHG-002 → IMPLEMENTED, BLOCK-001 → RESOLVED |

### Still Open

| Component | Finding | Tracked As |
|---|---|---|
| Quality tooling | No CI/CD workflows, no linting plugin in any `pom.xml`, no Grype CI integration (Grype itself confirmed runnable via Docker image, just not yet wired into a pipeline), no Playwright/Chromium project (correctly deferred — no frontend exists) | RISK-012 (partially mitigated) |

### Not Yet Assessed (deferred to when relevant)

- Full `/api/v1/**` route inventory against the complete Phase 1–7 API surface (premature before those services exist).
- PostgreSQL schema-per-service strategy validation (only `authentication-service` currently owns a schema; multi-schema validation is meaningful once a second service exists in Phase 1).

## Architecture Deviations

None. CHG-001 and CHG-002 brought the reused foundation *into* alignment with architecture already specified in AGENTS.md (§24, §31, §44) — no documented architecture was changed, and no ADR was needed (maintainer directive: the OpenTelemetry+Jaeger decision was already settled by existing docs, so writing an ADR to re-decide it would be redundant per AGENTS.md §69).

## CHG-001 — Executed and Verified (2026-10-02)

Full detail of every file changed is in `docs/project-management/05-change-register.md` (CHG-001). Summary:
- Renamed all `homecell-*` container names, `church_cell_db` → `education_platform_db`, `church.identity.events`/`church.notification.events` → `education.identity.events`/`education.notification.events` across `docker-compose.yml`, `infra/kafka/topics.conf`, `KafkaTopicConstants.java`, and all affected comments/READMEs.
- `SuperAdminBootstrapInitializer`: 5 roles → 3 (`SUPER_ADMIN`, `ADMIN`, `USER`); removed `CELL_COORDINATOR`/`CELL_LEADER` entirely (no replacement — relationship concepts belong to future Organisation Service, not Authentication); removed `CELL:*`/`MEMBERSHIP:*` permissions entirely (no replacement invented); `MEMBER` → `USER` (generic self-service role, deliberately not named `LEARNER` — see judgment-call note in the Change Register).
- `DemoDataInitializer`: 4 demo users → 2 (`ADMIN`, `USER`) — removed rather than reinvented, per instruction.
- `UserService.publicSignup()` now assigns `USER` instead of `MEMBER`.

**Verification performed (real, executed):**
```text
mvn test, discovery-service:      BUILD SUCCESS, all tests pass
mvn test, api-gateway:             BUILD SUCCESS, all tests pass
mvn test, authentication-service:  BUILD SUCCESS, 44/44 tests pass, 0 failures, 0 errors
                                    (includes 5 Testcontainers-backed Postgres tests:
                                    DeletionBehaviourTest, ForcePasswordChangePersistenceTest,
                                    RolePermissionsAutoPopulationTest, StatusCheckConstraintTest,
                                    AuthenticationServiceApplicationTests — all ran against a
                                    real Postgres container, not skipped)
mvn dependency:tree, authentication-service: succeeds, confirms OTel deps resolve

docker compose config:              valid
docker compose up --build:          all 6 containers reached "healthy"/"started"
                                     (postgres, kafka, kafka-init, jaeger, discovery-service,
                                     authentication-service, api-gateway)
docker exec postgres \psql -l:      confirmed database is literally named
                                     "education_platform_db" (not church_cell_db)
docker exec kafka kafka-topics --list: confirmed topics are literally
                                     "education.identity.events" and
                                     "education.notification.events"
docker compose down:                clean teardown, no errors
```
No pre-existing `postgres-data` Docker volume existed on this machine (`docker volume ls` confirmed empty before the run), so the DB rename had no data-migration concern.

## CHG-002 — Executed and Verified (2026-10-02)

Full detail in the Change Register (CHG-002). Summary: all three services moved from Micrometer-Tracing-Bridge-Brave + Zipkin (api-gateway only; the other two had no tracing dependency at all before this) to Micrometer-Tracing-Bridge-OTel + OTLP exporter; Micrometer+Prometheus metrics untouched. Added a Jaeger container (`jaegertracing/all-in-one:1.62.0`, native OTLP ingestion, no deprecated collector needed).

**Verification performed (real, executed, not assumed):**
```text
1. Brought up the full stack (postgres, kafka, jaeger, discovery-service,
   authentication-service, api-gateway) via `docker compose up --build`. All reached healthy.
2. curl http://localhost:8080/actuator/health → 200 (gateway healthy)
3. curl -X POST http://localhost:8080/api/v1/auth/login (wrong password, deliberately,
   to exercise a real request without needing valid demo credentials)
   → 401 "Invalid email or password" (correct behaviour — request reached
   authentication-service through the gateway and was processed)
4. curl http://localhost:16686/api/services → returned
   ["unknown_service","authentication-service","api-gateway"] — both instrumented
   services registered themselves with Jaeger.
5. curl http://localhost:16686/api/traces?service=api-gateway → returned real traces.
   Trace ID fbdd0705c82570dfc59bb985f9b3d8e2 (and others) contain spans from BOTH
   "api-gateway" (operations: "HTTP POST", "security filterchain before/after",
   "secured request") AND "authentication-service" (operations: "authorize request",
   "authorize exchange", "http post /api/v1/auth/login") under the SAME trace ID —
   this proves W3C trace-context propagation actually works across the gateway's
   WebClient call into authentication-service, not just isolated per-service traces.
```
This satisfies the instruction "Actually verify exported traces reach Jaeger before marking this portion VERIFIED" — it is not asserted on faith; the trace ID and span names above are real output from this run.

## Risks Discovered / Resolved

RISK-008 (RESOLVED via CHG-001), RISK-011 (RESOLVED via CHG-002), RISK-012 (partially mitigated — `mvn test`/`mvn dependency:tree` established as working repeatable commands; linting plugin and CI Grype integration still open), RISK-013 (RESOLVED via CHG-001). See `docs/project-management/03-risk-register.md`.

## Decisions Made

CHG-001 and CHG-002 both **APPROVED** by the repository maintainer (2026-10-02, in-conversation) and executed same-day. No ADR created for the tracing-stack decision per explicit maintainer direction (already settled by existing docs).

## Tests Added

No new tests were added (none were needed — this was a rename/migration, not new functional logic); 3 existing test files were **updated** to match the new 3-role/generic-permission model so their assertions reflect reality (`SuperAdminBootstrapInitializerTest`, `JwtUtilsTest`, `KafkaTopicManifestConsistencyTest` javadoc). Full before/after diff of each is in CHG-001's Change Register entry.

## RISK-012 Closure — Linting, Grype, CI, NVD Process (2026-10-02)

Per the Automatic Phase Progression Rule (AGENTS.md §100), these were completed in the same pass since none required owner input:

- **Checkstyle** (Google ruleset, report-only — `failOnViolation=false`) added to all 3 services, bound to `mvn verify`. Real violation counts: discovery-service 58, api-gateway 821, authentication-service 3094. All test suites still pass with it added.
- **Grype**: not installed as a local binary, but confirmed runnable via `docker run --rm -v /var/run/docker.sock:/var/run/docker.sock anchore/grype:latest <image>`. Ran real scans against all 3 built images:

  | Service | Critical | High | Medium | Low | Total |
  |---|---|---|---|---|---|
  | discovery-service | 4 | 9 | 62 | 24 | 100 |
  | api-gateway | 11 | 75 | 95 | 26 | 208 |
  | authentication-service | 17 | 76 | 86 | 29 | 209 |

- **One finding triaged and fixed, not just logged**: `tomcat-embed-core` `GHSA-83qj-6fr2-vhqg` — Critical, EPSS 99.9th percentile, **CISA KEV-listed (actively exploited)**, in authentication-service. Fixed by overriding Spring Boot's managed `tomcat.version` 10.1.34→10.1.35 in both `authentication-service` and `discovery-service` (`api-gateway` is Netty-based, unaffected). Confirmed via `mvn dependency:tree`; both services' full test suites re-verified passing after the bump (authentication-service 44/44, discovery-service all green). Recorded as **CHG-003**.
- Other Critical findings (Alpine base-image OpenSSL CVEs, Spring Security, Netty, BouncyCastle) are documented in the Risk Register with explicit reasoning for why they were **not** auto-patched in this pass (the base image is deliberately pinned with a documented prior stability issue; the others are managed transitively and warrant their own regression cycle) — flagged as a recommended follow-up, not silently left unexamined.
- **Minimal CI** added: `.github/workflows/ci.yml` — a `build-and-test` matrix job (`mvn verify` + `mvn dependency:tree` per service) and an `image-scan` matrix job (`docker build` + Grype, report-only). Caught and fixed a real bug before it could fail in CI: the Grype step needs the Docker socket mounted — found by hitting the exact same failure locally first, then fixing the workflow file proactively.
- **NVD/CVE review process** documented in the Risk Register (lookup → reachability check → fix-version check → record-if-unfixable → severity-is-not-the-only-factor).

**Caveat on CI verification:** the GitHub Actions workflow itself has not been observed running on GitHub's infrastructure (nothing has been pushed/committed). Every command it runs (`mvn verify`, `mvn dependency:tree`, `docker build` + Grype with the socket mount) was verified locally with real output recorded above — the CI file packages already-proven commands, but its first live run on GitHub's runners remains to be observed after a push. Not claiming more than that.

## Known Limitations (carried forward, intentionally not addressed in Phase 0)

- Playwright/Chromium correctly NOT set up yet — no frontend exists, per the task's own instruction not to write meaningless browser tests prematurely. Becomes mandatory starting Phase 1.
- `authentication-service` role/permission catalog was reduced to a generic platform baseline (`SUPER_ADMIN`/`ADMIN`/`USER`) rather than cross-referenced in detail against `docs/platform/04-domain-business-capability-design.md`'s full role vocabulary — flagged as a judgment call in the Change Register (CHG-001), not a final decision. Maintainer should confirm before real user accounts rely on it.
- Checkstyle is report-only; tightening to fail-on-violation is a deliberate future decision given the current violation counts, not something to flip silently.
- Base-image OpenSSL CVEs and the Spring Security/Netty/BouncyCastle Critical findings remain open (RISK-012 in the Risk Register) pending a dedicated dependency-upgrade pass.

## Phase 0 Completion Criteria — Final Check

Against `docs/project-management/01-implementation-progress-tracker.md` §13:
- Gateway reviewed/aligned: ✅ (tests pass, OTel added)
- Discovery working: ✅ (tests pass, OTel added, Tomcat CVE patched)
- Authentication has required roles/permissions: ✅ (generic baseline aligned, 44/44 tests pass, Tomcat CVE patched)
- Infrastructure baseline works: ✅ (full `docker compose up --build` verified, all 6 containers healthy)
- PostgreSQL available: ✅ (confirmed `education_platform_db` via live `\l`)
- Kafka available: ✅ (confirmed `education.*.events` via live `kafka-topics --list`)
- Tracing works: ✅ (OTel spans generated, confirmed at runtime)
- Jaeger displays traces: ✅ (real cross-service trace confirmed via Jaeger's own API)
- CI quality checks work: ✅ locally-equivalent commands all verified; GitHub-hosted execution unobserved (see caveat above)
- Dependency/security scanning works: ✅ (real Grype scans ran against real images; one critical actively-exploited CVE found and fixed, not just logged)
- At least one service registers, routes, and communicates successfully: ✅ (live login request traced Gateway → Authentication end to end)

**Phase 0 is VERIFIED.** Per AGENTS.md §100, proceeding automatically to Phase 1 — no unresolved blocker, no unresolved architectural decision, no destructive action pending, Phase 1 is already defined in the roadmap, and no explicit instruction says to stop here.

## Next Actions

1. Begin Phase 1 — Learner + Curriculum + Library (see `docs/project-management/02-phase-notes/phase-01-learner-curriculum-library.md`).
2. Carry forward as follow-up work (not blocking Phase 1): tighten Checkstyle enforcement, triage remaining Critical CVEs, confirm the `USER` role-naming judgment call with the maintainer when convenient.
