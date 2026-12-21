# CHANGE REGISTER

## Learner-Centred Digital Education and Knowledge Platform

**Last Updated:** 2026-10-26
**Updated By:** CHG-036 Hint mode with per-question server-tracked progression

---

## CHG-001 — Rename Prior-Project Infrastructure Artifacts to Platform Naming

**Date:** 2026-10-02
**Approved:** 2026-10-02 (maintainer, in-conversation)
**Implemented:**
```text
docker-compose.yml:
  homecell-postgres        → education-platform-postgres
  homecell-kafka           → education-platform-kafka
  homecell-kafka-data-init → education-platform-kafka-data-init
  homecell-kafka-init      → education-platform-kafka-init
  homecell-discovery       → education-platform-discovery
  homecell-auth            → education-platform-auth
  homecell-gateway         → education-platform-gateway
  POSTGRES_DB: church_cell_db → education_platform_db
  DB_NAME (authentication-service env): church_cell_db → education_platform_db
  Added `jaeger` service (see CHG-002)

authentication-service/src/main/resources/application.yml:
  DB_NAME default church_cell_db → education_platform_db

infra/kafka/topics.conf:
  church.identity.events     → education.identity.events
  church.notification.events → education.notification.events
  header comment: "Home Cell" branding removed; "Cell, Membership, Matching" example
  → "Learner, Curriculum, Library"

infra/kafka/init-topics.sh:
  comments: "Home Cell" branding removed

authentication-service/src/main/java/.../kafka/KafkaTopicConstants.java:
  AUTHENTICATION_EVENTS, NOTIFICATION_EVENTS literals updated to match topics.conf;
  javadoc updated

authentication-service/src/main/java/.../config/SuperAdminBootstrapInitializer.java:
  Removed roles CELL_COORDINATOR, CELL_LEADER entirely (no equivalent generic concept —
  teacher/coaching relationships are owned by future Organisation Service per AGENTS.md
  §11-12, §86 Role ≠ Relationship, not by standing Authentication roles).
  Renamed role MEMBER → USER (baseline authenticated-user role, self-service only:
  PROFILE:VIEW_OWN, PROFILE:UPDATE_OWN, NOTIFICATION:VIEW_OWN). Deliberately NOT named
  "LEARNER" — Authentication owns User/Credentials/Roles/Permissions, not Learner Profile
  (AGENTS.md §7-9); naming the default signup role "LEARNER" here would substitute
  Authentication's role model for the future Learner Service's domain concept.
  Removed CELL:* (7 actions) and MEMBERSHIP:* (6 actions) permission catalog entries
  entirely — no replacement permissions invented. ADMIN's permission set reduced to the
  generic USER:*/ROLE:*/PERMISSION:*/PROFILE:*/NOTIFICATION:VIEW_OWN/AUDIT:VIEW/
  SYSTEM_CONFIG:VIEW/*:EXPORT permissions it already had, minus CELL:*/MEMBERSHIP:*.
  Standing roles: 5 → 3 (SUPER_ADMIN, ADMIN, USER).

authentication-service/src/main/java/.../config/DemoDataInitializer.java:
  Demo users reduced from 4 (ADMIN, CELL_COORDINATOR, CELL_LEADER, MEMBER) to 2
  (ADMIN, USER) — per instruction to prefer removing domain-specific demo assumptions
  over inventing new ones, rather than fabricating demo accounts for speculative roles.

authentication-service/src/main/java/.../service/UserService.java:
  publicSignup() assigns role "USER" instead of "MEMBER" (variable/error message renamed
  accordingly); comments de-branded.

authentication-service/src/main/java/.../dto/PublicSignupRequest.java,
.../controller/AuthController.java, .../events/NotificationRequestedEvent.java,
.../service/AuthService.java:
  Javadoc/comment references to "Home Cell", "MEMBER", "church.*.events",
  "MEMBERSHIP:APPROVE" example updated to generic/platform equivalents.

authentication-service/src/test/.../config/SuperAdminBootstrapInitializerTest.java,
.../config/JwtUtilsTest.java, .../kafka/KafkaTopicManifestConsistencyTest.java:
  Updated to the new 3-role / generic-permission model so assertions match actual
  seeded data (full test suite re-run — see Phase 0 notes).

api-gateway (pom.xml description, GatewayConfig.java javadoc, AuthenticationServiceClient.java
javadoc, README.md, application.yml swagger-ui placeholder comments) and
discovery-service (pom.xml description, README.md):
  "Home Cell" branding removed; future-service placeholder examples
  (cell-service/membership-service/matching-service) replaced with this platform's actual
  Phase 1 services (learner-service/curriculum-service/library-service).
```

**Judgment call flagged for confirmation:** the exact replacement for the removed `MEMBER` role (→ generic `USER`, not a named education role like `LEARNER`) was not explicitly specified in the approval and was decided conservatively to avoid substituting Authentication's role model for the future Learner Service's domain concept. Reviewed against `docs/platform/10-security-privacy-access-control.md` §12's "potential roles" list (which itself calls the catalogue provisional). If a different baseline role name/shape is preferred, this can be changed before any real users are migrated onto it — no production data depends on it yet.

**Reason:** The existing API Gateway / Discovery / Authentication services and infrastructure baseline were adopted from an unrelated prior project (see [[RISK-008]], MATERIALISED). The implemented names are not new architecture — they are literally the names already specified in `AGENTS.md` §24 (`education_platform_db`) and §31 (`education.<domain>.events`). This change brings the reused foundation into alignment with already-approved documentation rather than introducing new decisions.

**Affected Documents:** None rewritten (architecture docs already specified the target names; this was a code/config change only)
**Affected Requirements:** Phase 0 completion criteria (`docs/project-management/01-implementation-progress-tracker.md` §13)
**Affected Services:** `api-gateway`, `authentication-service`, `discovery-service`, `docker-compose.yml`, `infra/kafka/topics.conf`, `infra/kafka/init-topics.sh`
**Decision:** **APPROVED** — executed 2026-10-02.
**Approved By / Decision Owner:** Repository maintainer
**Implementation Status:** **IMPLEMENTED** — all three services' full test suites pass post-change (discovery-service: all tests pass; api-gateway: all tests pass; authentication-service: 44/44 tests pass, 0 failures, 0 errors, including Testcontainers-backed Postgres repository tests). See Phase 0 phase note for full regression detail.

---

## CHG-002 — Observability Stack Alignment (OpenTelemetry + Jaeger)

**Date:** 2026-10-02
**Approved:** 2026-10-02 (maintainer, in-conversation) — Option A: migrate to OpenTelemetry + Jaeger; keep Micrometer + Prometheus for metrics. No ADR created (maintainer explicitly directed that this decision is already settled by existing documentation, per AGENTS.md §69/§52).
**Implemented:**
```text
api-gateway/pom.xml:
  Removed: io.micrometer:micrometer-tracing-bridge-brave, io.zipkin.reporter2:zipkin-reporter-brave
  Added:   io.micrometer:micrometer-tracing-bridge-otel, io.opentelemetry:opentelemetry-exporter-otlp
  (versions managed by the Spring Boot 3.4.2 BOM — no explicit version needed; confirmed
  resolvable via `mvn dependency:tree`)

authentication-service/pom.xml, discovery-service/pom.xml:
  Added the same micrometer-tracing-bridge-otel + opentelemetry-exporter-otlp pair.
  Neither service previously had ANY tracing dependency (metrics-only before this change) —
  this is new instrumentation, not a swap, for these two services.

All three services' application.yml:
  Added:
    management.tracing.sampling.probability: ${TRACING_SAMPLING_PROBABILITY:1.0}
    management.otlp.tracing.endpoint: ${OTEL_EXPORTER_OTLP_TRACES_ENDPOINT:http://jaeger:4318/v1/traces}

docker-compose.yml:
  Added `jaeger` service (jaegertracing/all-in-one:1.62.0, COLLECTOR_OTLP_ENABLED=true,
  ports 16686 UI / 4317 OTLP-gRPC / 4318 OTLP-HTTP). discovery-service, authentication-service
  and api-gateway now depend_on jaeger (service_started).

Zipkin cleanup: no Zipkin/Brave configuration existed anywhere in any application.yml (no
management.zipkin.* keys were ever set), and no Zipkin container existed in docker-compose.yml
before this change — only api-gateway's pom.xml carried the now-removed Brave/Zipkin
dependencies. No dual-tracing-stack state existed at any point; nothing else to clean up.
```

**Verification performed:**
```text
mvn test (all 3 services): PASS — see Phase 0 phase note.
mvn dependency:tree: confirms io.opentelemetry/micrometer-tracing-bridge-otel resolve cleanly.
docker compose config: valid.
docker compose up --build: see Phase 0 phase note for actual trace-reaches-Jaeger verification
result (executed, not assumed — status recorded there per the "do not fabricate trace success"
instruction).
```

**Reason:** See [[RISK-011]] and [[BLOCK-001]]. The documented architecture (AGENTS.md §44, `docs/platform/14-observability-monitoring-audit.md`) specifies OpenTelemetry + Jaeger; this change brings the reused foundation into alignment rather than changing the documentation to match inherited defaults.
**Affected Documents:** None (architecture docs already specified OpenTelemetry + Jaeger; no doc rewrite needed)
**Affected Requirements:** Phase 0 completion criteria ("tracing works", "Jaeger displays traces")
**Affected Services:** `api-gateway`, `authentication-service`, `discovery-service`, `docker-compose.yml`
**Decision:** **APPROVED** — executed 2026-10-02.
**Approved By / Decision Owner:** Repository maintainer
**Implementation Status:** **IMPLEMENTED** — see Phase 0 phase note for the executed end-to-end trace verification result.

---

## CHG-003 — Patch Critical Actively-Exploited Tomcat CVE Found by Phase 0 Grype Scan

**Date:** 2026-10-02
**Requested Change:** Override Spring Boot 3.4.2's managed `tomcat.version` (10.1.34) to `10.1.35` in `authentication-service/pom.xml` and `discovery-service/pom.xml`.
**Reason:** The Grype scan run as part of closing out RISK-012 found `GHSA-83qj-6fr2-vhqg` in `tomcat-embed-core` — Critical severity, EPSS 99.9th percentile, and listed in CISA's Known Exploited Vulnerabilities catalog (actively exploited in the wild), present in `authentication-service`, the service that mints every platform JWT. The fix is the exact patch version the advisory names, within the Tomcat 10.1.x line Spring Boot 3.4.2 already supports — not a Spring Boot version bump, not a breaking change. Per the NVD/CVE review process (`docs/project-management/03-risk-register.md`), a trivially-safe patch for an actively-exploited critical finding was applied directly rather than only logged, consistent with the Automatic Phase Progression Rule's instruction not to manufacture decision points for routine, low-risk fixes.
**Affected Documents:** None
**Affected Requirements:** None (security patch, not a functional change)
**Affected Services:** `authentication-service`, `discovery-service` (not `api-gateway` — reactive/WebFlux, uses Netty not Tomcat, unaffected)
**Decision:** Applied directly (routine dependency patch, not an architectural decision — see reasoning above for why this didn't need to wait for owner approval).
**Approved By / Decision Owner:** N/A — routine security patch
**Implementation Status:** **IMPLEMENTED** — confirmed via `mvn dependency:tree` that `tomcat-embed-core`/`tomcat-embed-websocket`/`tomcat-embed-el` resolve to `10.1.35` in both services; full test suites re-run and pass (authentication-service 44/44, discovery-service all green).

---

## CHG-004 — Provision `__consumer_offsets` Explicitly (Partial Fix for RISK-014)

**Date:** 2026-10-02
**Requested Change:** Add `__consumer_offsets:3:1` to `infra/kafka/topics.conf` so it's created by `kafka-init` like any other topic.
**Reason:** Discovered while building `library-service`'s `LearnerProjectionConsumer` (see [[RISK-014]] for the full investigation): `KAFKA_AUTO_CREATE_TOPICS_ENABLE=false` also blocks the broker's own internal `__consumer_offsets` topic, which every consumer group needs to exist before it can coordinate at all. Confirmed via broker logs (endless `Sent auto-creation request for Set(__consumer_offsets)` loop before the fix; successful `GroupCoordinator` election for all 3 partitions immediately after).
**Affected Documents:** None
**Affected Requirements:** None (infrastructure fix)
**Affected Services:** `infra/kafka/topics.conf`, `kafka-init` (no service code changed)
**Decision:** Applied directly — same reasoning as CHG-003 (routine infrastructure correction, not an architectural decision).
**Approved By / Decision Owner:** N/A — routine infrastructure fix
**Implementation Status:** **PARTIAL** — this specific symptom (topic doesn't exist) is fixed and verified (broker now elects a `GroupCoordinator` successfully). However, consumer groups **still** cannot complete the join-group handshake due to a second, deeper issue (`FIND_COORDINATOR` requests being disconnected) — see [[RISK-014]] for the complete, still-open investigation. This change is a real, verified improvement but does **not** fully resolve RISK-014 on its own.

**Handover update (2026-10-06):** The above describes the previous investigation. The unchanged Kafka 3.8.0 configuration now passes actual group coordination and two-profile consumption checks; BLOCK-003/RISK-014 are resolved for the tested local stack. No Kafka replacement or additional topic/configuration change was made at takeover, and no causal fix is inferred.

---

## CHG-005 — Phase 1 Library Parameter Errors and Bookmark Removal

**Date:** 2026-10-06
**Requirement:** SR-LIB-005; existing API error-handling and security requirements.
**Change:** Extend the existing Library self-service API with `DELETE /api/v1/library/bookmarks/{bookmarkId}`. Resolve the learner from the validated user identity/projection, look up by bookmark ID plus learner ID, return 404 for unknown/non-owned bookmarks, and return 204 on successful removal. Protect this path in both Gateway and backend. Missing or malformed Library request parameters now return 400 `INVALID_REQUEST_PARAMETER` instead of 500, without echoing the supplied invalid value.
**Reason:** Repository reconstruction found create/list bookmarks but no removal despite SR-LIB-005 explicitly requiring it. The real HTTP verification found the incorrect 500 response while testing a request missing the required concept parameter.
**Affected Services:** Existing `library-service`, `api-gateway`; no new service, schema, topic, dependency, or architectural decision.
**Verification:** Added two parameter-validation tests and two owner-scoped deletion tests; the library suite passes 16 tests and Gateway passes 38. Live rebuilt-container verification is recorded in the active Phase 1 note. Added `scripts/verification/phase-01-reader-api.ps1` for repeatable HTTP/Kafka verification using the existing demo mapping.
**Decision:** Routine implementation of an existing approved requirement and correction of a request-error bug; no new product or architecture decision.
**Implementation Status:** VERIFIED for the scoped API change — final rebuilt-stack HTTP/Kafka script passed, including 400 parameter errors, 401 anonymous removal, 404 cross-learner removal with owner data retained, and 204 owner removal. Phase 1 as a whole remains IN_PROGRESS; browser/content capabilities are unfinished.

---

## CHG-006 — Remove Temporary Password-Only Local Verification Override

**Date:** 2026-10-06
**Change:** Removed `ENABLE_2FA_AUTH: "false"` from `docker-compose.yml` after the reader API check and recreated Authentication without that environment variable. Its existing `application.yml` default is `ENABLE_2FA_AUTH:true`.
**Reason:** The prior phase note claimed the temporary override was removed, but the takeover working tree still contained it. This restores the existing authentication configuration rather than introducing a new policy.
**Verification:** Compose validation passed; `printenv ENABLE_2FA_AUTH` inside the recreated Authentication container confirmed the override is absent. Runtime startup/health follow-up is recorded in the active phase note.
**Decision:** Routine cleanup of a documented temporary local test setting.
**Implementation Status:** VERIFIED for the configuration cleanup — Authentication's own health endpoint returned HTTP 200 after restart and the temporary environment override is absent. No Git commit made.

---

## CHG-007 — Align Learner Event Contract and Delivery with Approved Architecture

**Date:** 2026-10-06
**Requirements:** SR-INT-002/005/006/007/008/010; applicable SR-OBS-001 flow.
**Change:** Learner Flyway V2 adds an owned transactional outbox; stable `LearnerCreated` integer-version-1 envelopes retain correlation/trace context. Library uses atomic idempotent projection insertion and acknowledges after commit. Its bounded retries and confirmed dead-letter recovery use the explicitly provisioned `education.learner.events.dlt` topic with matching source partitions. Producer timeouts and payload-free diagnostic metrics are configured. Retained legacy class-name/string-version events remain readable.
**Reason:** Resolve the source/documentation conflict recorded by RISK-015 using the architecture's existing standard envelope, outbox, idempotency and DLT requirements.
**Decision:** Routine implementation of approved requirements; no new service, dependency, infrastructure technology, cross-schema access or ADR. No historical-profile backfill or data reset.
**Verification:** Full Maven verify passed 16 Learner and 28 Library tests with zero failures/errors/skips, including actual deployment YAML parsing, PostgreSQL transactions and real Kafka retry/recovery/offset tests. New reliability components/revised consumer have zero Checkstyle warnings; inherited totals remain 202 Learner / 376 Library. DLT provisioning and the live broker-outage/duplicate/rejected-version/API/Jaeger script passed. Normal 2FA configuration is restored and the stack is healthy. The active phase note records test-spy, YAML, native-command and image-export failures and their fixes; the normal cached Docker build path is not claimed repaired.
**Implementation Status:** VERIFIED for this bounded integration; RISK-015 resolved. RISK-017 records the newly identified Authentication validation/logging gap. Phase 1 remains IN_PROGRESS; no Git commit made.

---

## CHG-008 — Safe Authentication Validation Responses and Request Logging

**Date:** 2026-10-06
**Requirements:** Existing API design §§32/34, security §9, QA §§118/121/122; supports
SR-SEC-001 foundation maintenance and SRS NFR-014 sensitive-information protection.
**Change:** Existing Authentication GlobalExceptionHandler now returns HTTP 400
`VALIDATION_FAILED` for invalid request fields with safe `details.fieldErrors` field/code metadata.
Missing/malformed JSON returns HTTP 400 `INVALID_REQUEST_BODY`. Neither handler logs exceptions
or returns submitted values/constraint messages. Explicit Spring Web INFO logging prevents MVC
request/exception DEBUG diagnostics from printing secrets when Boot debug is enabled.
**Reason:** RISK-017 / ISSUE-001 recorded invalid signup returning 500 and reaching a handler
that logs validation rejection values. Regression fixtures reproduced both the status defect
and synthetic-secret logging; adjacent malformed-body handling had the same problem.
**Decision:** Routine correction within the existing service/error envelope and approved privacy
requirements. No new service, dependency, database/Kafka change, authentication policy or ADR.
**Verification:** Full Authentication Maven verify passed 51 tests, zero failures/errors/skips.
The seven new checks passed again with Boot debug explicitly enabled after final comment/lint
cleanup. Final Checkstyle: 3,067 inherited warnings, zero in the changed handler. The deployed
JAR checksum matches the verified artifact. The local verification script passed 400 validation,
201 signup, normal OTP challenge without tokens, 401 access denial, service-log privacy and
Gateway/Authentication Jaeger trace checks. See the active phase note for failures/fixes and
the existing uncompressed Docker export workaround. Grype was unavailable; no fresh scan claim.
**Implementation Status:** VERIFIED for this bounded correction; RISK-017 / ISSUE-001 resolved.
Phase 1 remains IN_PROGRESS. RISK-016 database permissions are next; no Git commit made.

**Subsequent evidence:** CHG-009 completes that scoped database correction and records fresh
Grype scans; the earlier scan/tool availability statement describes the CHG-008 increment only.

---

## CHG-009 — Enforce Existing Service Database Boundaries on Retained Data

**Date:** 2026-10-06
**Requirements:** SR-DATA-001/002/004; existing data architecture, roadmap §§17/22 and
AGENTS.md §§24–27. No new domain schema or architecture decision.
**Change:** Existing PostgreSQL provisions four distinct LOGIN/NOINHERIT principals, each owning
its service schema/tables/sequences. Runtime credentials have no superuser, database/role creation,
replication, bypass-RLS, PUBLIC object or cross-service grants. Required credentials are injected
through ignored environment configuration; applications no longer default to a shared superuser.
Transactional, repeatable provisioning checks existing ownership/authority and preserves data,
sequence positions and Flyway history. Unexpected state aborts for review.
**Migration compatibility:** Authentication's immutable V1 explicitly creates its schema and
requires database CREATE even if it exists. A standalone entrypoint in the existing Authentication
artifact runs its unchanged identity migrations as infrastructure administrator before ownership
provisioning. The two one-shot jobs use existing Authentication/PostgreSQL images, start no new
business service and give runtime roles no administrator credentials or database CREATE.
**Decision:** Implement already-approved database boundaries; no new dependency, physical database,
business service, Kafka topic, historical migration edit, data reset, global REASSIGN OWNED or ADR.
**Verification:** Full `mvn -B -ntp verify`: Authentication 58, Learner 16, Curriculum 5, Library 28
(107 total), zero failures/errors/skips. Six new real PostgreSQL provisioning tests exercise fresh
and retained migrations, own CRUD/DDL, cross-schema denial, repeated adoption and guarded failures.
Fourteen focused Authentication checks passed after lint cleanup; changed handler/migration
entrypoint have zero warnings, but inherited lint remains report-only. Live adoption retained all
21 table row counts, all four applications started healthy using their own credentials, actual
password-authenticated permission probes passed and cross-schema FK count is zero. Authentication,
OTP/privacy, event/DLT/duplicate/Jaeger and reader/bookmark API regressions passed; normal 2FA was
restored after the existing event script. See the active phase note for failure/fix history,
ignored logs and the verified-JAR/uncompressed-export packaging limitation.
**Security follow-up:** Fresh Grype 0.119.0 scans of the four final images each report 244 matches,
including 17 Critical; initial advisory/reachability review is in RISK-012. No dependency/base-image
upgrade, suppression or vulnerability-resolution claim is included in this change.
**Implementation Status:** VERIFIED for these four active service principals; RISK-016 resolved
within that scope. Phase 1 remains IN_PROGRESS; no Git staging or commit.

---

## CHG-010 — RISK-012 Existing Java Dependency and OpenSSL Remediation

**Date:** 2026-10-07
**Status:** VERIFIED for this bounded dependency/OpenSSL maintenance and regression scope;
RISK-012/RISK-018 and Phase 1 completion remain open.
**Scope:** Existing six Java services only. Boot 3.5.16 with Cloud 2025.0.3 follows the
[vendor compatibility table](https://github.com/spring-cloud/spring-cloud-release/wiki/Supported-Versions).
The actual Boot BOM manages Spring Security 6.5.11 and defaults to Netty 4.1.135.Final. Gateway
now overrides the coherent Netty BOM to 4.1.137.Final after its fresh scan identified
GHSA-c4c3-7fpv-j4q5; the [vendor fix](https://github.com/netty/netty/security/advisories/GHSA-c4c3-7fpv-j4q5)
and published artifact were checked. Clean Gateway verification passed 39 tests, its image and
deployed JAR checksums match, live regressions passed, and its final rescan has zero Critical.
Tomcat remains on the same 10.1 line at 10.1.60, covering later fix regressions; the existing Cloud transitive
BouncyCastle provider is explicitly managed at 1.85. Existing springdoc moves to 2.8.17.
The verified Java 21.0.11_10 runtime pin remains, with matching libcrypto3/libssl3/openssl packages
pinned to 3.5.9-r0. Alpine's [v3.23 security database](https://secdb.alpinelinux.org/v3.23/main.json)
lists 3.5.8-r0 fixes for CVE-2026-63073/75803; the existing branch supplies 3.5.9-r0.
**Reason:** Continue the recorded bounded vulnerability follow-up without independent mismatched
Spring Security module overrides or a Java-runtime change that bypasses recorded stability concerns.
**Decision:** Existing-dependency maintenance under documented security/QA requirements. No new
business service, schema, topic, infrastructure technology, authentication policy or ADR.
**Compatibility correction:** Gateway adopts the vendor-renamed WebFlux starter and 4.3
`spring.cloud.gateway.server.webflux` prefix, retaining explicit routes, disabled discovery routes
and GET retry/backoff policy. An actual deployment-YAML Binder test verifies those settings.
Authentication regression tests and the local privacy script verify cache and frame headers on
success and denial/validation responses. Existing CI matrices now cover all six services and
upload dependency trees; local YAML validation passed, without claiming hosted CI execution.
**Executed verification:** Full six-service Maven verification, actual dependency trees, retained-data
migration/startup checks, authentication/headers/privacy, database/Kafka/API/Jaeger regressions,
and Grype on final deployed images. Remaining findings prevent a clean scan/release claim.
**Results:** All six final Maven verifications passed: Authentication 59,
Gateway 39, Discovery 5, Learner 16, Curriculum 5, Library 28 (152 total; zero failures/errors/skips).
Migration/permission jobs exited zero and all 21 pre-upgrade table counts matched before new
fixtures. Four-role database probes and Authentication/OTP/privacy/header/Jaeger checks passed.
All six deployed JAR hashes match their verified artifacts; non-root runtime, Java patch identity
and OpenSSL versions were checked. Learner required an uncached export after a mismatching runtime
JAR failed startup; failed bytes and mitigation are recorded under RISK-018. The final full
Kafka/outage/duplicate/byte-identical DLT/reader/Jaeger rerun passed after read-only readiness and
bounded console-tail probe corrections. Normal 2FA, temporary-file cleanup and healthy services
were confirmed; Authentication's normal OTP/privacy/header checks passed again after cleanup.
The final Netty-patched Gateway also passed the full outage/DLT/reader regression; post-cleanup
normal OTP/header/privacy checks passed again. Final Grype 0.119.0 reports: Authentication,
Learner, Curriculum and Library 79 matches each (1 Critical/20 High/43 Medium/14 Low/1 Unknown),
Discovery 76 (1/19/41/14/1), Gateway 76 (0/19/42/14/1). Four recorded 244-match/17-Critical baselines
are now 79-match/1-Critical images. All final reports have expected image tags, valid databases
and Java findings. Library's initial OS-only scan is retained as incomplete; its diagnostic repeat
restored Java findings. Failures, fixes, archive paths and verification limits are in the phase
note. No suppression, clean lint, hosted CI execution, normal cached-build repair, whole-phase
verification, new architectural decision or Git commit is claimed.

## CHG-011 — Existing Jackson and PostgreSQL JDBC Patch Maintenance

**Date:** 2026-10-07
**Status:** VERIFIED for bounded existing-dependency maintenance — Maven, packaged/runtime
identity, live regressions and all six final image scans passed. Phase 1 remains IN_PROGRESS.
**Scope:** The six existing services use Jackson BOM 2.21.7; the four existing database
services use PostgreSQL JDBC 42.7.12. These exact POM identities were retrieved from Maven Central.
The [Jackson vendor advisory](https://github.com/FasterXML/jackson-core/security/advisories/GHSA-p6pp-m3f8-5c89)
identifies 2.21.7 as the string-to-number coercion fix. The
[JDBC vendor advisory](https://github.com/pgjdbc/pgjdbc/security/advisories/GHSA-j92g-9f8w-j867)
identifies 42.7.12 as the channel-binding enforcement fix. Local PostgreSQL does not reproduce
the advisory's TLS/certificate conditions; no production TLS assurance is claimed.
**Reason:** The next bounded RISK-012 patch follow-up recorded by the active phase.
**Decision:** Existing dependency maintenance only; no new service, schema, topic, runtime,
infrastructure technology, authentication policy or ADR. Gateway's verified Netty override remains.
**Verification plan:** Six-service Maven verify/Checkstyle and dependency trees; packaged archive
integrity/version checks; matching image/deployed JAR hashes; retained-data startup and live
database/Auth/OTP/privacy/event/outage/DLT/reader/Jaeger regressions; complete final image scans.
A Library MVC binding regression covers exact decimal progress, quoted numeric coercion,
authenticated user identity and the optional percentage field. Phase 1 remains IN_PROGRESS.
**Executed:** 155 tests passed across six clean Maven verifications; all dependency trees,
packaged CRC/version and image/deployed checksum checks passed. All 21 pre-fixture retained table
counts matched after startup. Live four-role DB boundaries, Authentication normal OTP/headers/
privacy, full Kafka outage/duplicate/byte-identical DLT, reader ownership and Jaeger checks passed.
Post-cleanup normal Authentication checks passed again; no temporary override remains.
Checkstyle stays report-only. The first unfinished scan was deliberately cancelled; the attempted
Linux-backed cache transfer was then cancelled after Docker API/HTTP stalls. Strict health probes
passed after cancellation without service restarts. Only the incomplete temporary scanner cache
was removed. Two workers then used the original cache with separate outputs; Library/Gateway
completed, but the subsequent Authentication/Discovery scans failed DB checksum validation.
The invalid cache is preserved; a single refresh and all four sequential remaining scans passed,
retaining checksum/age validation and disabling only per-scan automatic cache updates.
Cancelled/incomplete outputs are excluded from scan evidence. RISK-019 records a separate source-identified malformed Library body review,
without claiming a live leak or changing production error behavior in this patch increment.
**Final scan evidence:** Grype 0.119.0, DB built 2026-10-07T06:31:48Z, all reports valid with
checksum/default-age and expected Java coverage. Four database-service images each have 67
matches (1 Critical/14 High/37 Medium/14 Low/1 Unknown), Discovery 65 (1/14/35/14/1), Gateway
65 (0/14/36/14/1). Previous counts were 79/76/76 respectively. No Jackson/JDBC findings remain
in these reports. Final aggregation verifies each image repository digest and all rootfs layers;
the local checker syntax correction and successful rerun are recorded in the phase note.
RISK-012/018/019 remain open. No clean security/lint, hosted CI, full reader/browser, whole-phase
completion or Git commit is claimed.

## CHG-012 — Library Request-Body Error and Privacy Handling

**Date:** 2026-10-07
**Verified:** 2026-10-08
**Status:** VERIFIED for bounded request-body/privacy scope; Phase 1 remains IN_PROGRESS.
**Requirement / reason:** SR-API-003, SRS NFR-014, API design §§32/34 and RISK-019.
**Scope:** Correct existing Library malformed/unreadable JSON handling to a safe HTTP 400
within its current error envelope. Protect private reader/bookmark input from MVC debug
logging, following the existing Authentication pattern. Preserve authenticated ownership,
valid reader binding and normal authentication defaults. No new dependencies, schemas,
events, infrastructure or ADR are required.
**Verification:** Actual MVC/security-filter negative and positive tests with captured logs
under Boot debug; full Library Maven/Checkstyle; verified runtime artifact and live authenticated
Gateway/Library request, log/trace privacy and reader-isolation checks. Existing Grype findings
remain open; no whole-phase or browser-completion claim.
**Initial failure:** Incremental test compilation reported missing generated class files in
Library target, consistent with the unresolved RISK-018 symptom. Failure log is preserved under
`scripts/verification/target/library-privacy-evidence/`; a clean test run regenerates the output.
**Executed:** Seven pre-fix MVC/security cases reproduced six failures (500/parsing and valid-body
debug leakage); the correction passed 38 Library tests including PostgreSQL/embedded Kafka.
Final seven-test package/checkstyle passed with 376 inherited report-only warnings. CRC and
local/image/deployed JAR identity passed. Live tests with actual Boot debug confirmed safe 400
envelopes/headers, anonymous 401, no rejected-input writes, valid private state and log/trace
privacy. Event/duplicate/byte-identical DLT and two-learner reader/bookmark regressions passed;
broker outage was not repeated. Normal Library configuration, Authentication OTP/privacy and
temporary-file cleanup passed. All services are healthy. Fresh Library Grype remains 67 matches
(1 Critical/14 High/37 Medium/14 Low/1 Unknown), valid DB and expected Java coverage; matching
image digest/layers confirmed. No dependency update, clean lint/security or hosted CI claim.
RISK-019 is resolved for tested paths; RISK-012 and RISK-018 remain open. See active phase notes
for trace IDs, final artifact identities, failures/recovery and exact evidence paths.

## CHG-013 — Complete the Phase 1 independent learner reading journey

**Date:** 2026-10-08. **Status:** VERIFIED for the local Phase 1 scope; Phase 2 opened automatically.
**Owner instruction:** Finish Phase 1; prioritise its documented capabilities over unrelated
maintenance increments. Preserve CHG-007 through CHG-012 and retained data.
**Requirements:** SR-LRN-001/002/004, SR-CUR-001/002/003, SR-LIB-001 through 008;
roadmap sections 23–38 and ADR 0001.
**Changes:** Add owning-schema learner preferences; curriculum frameworks/levels/outcomes/
relationships; Library versioned object metadata, book editions, mapped search, private highlights
and annotations; private retained SeaweedFS S3 storage; one Next.js frontend using the existing
Gateway and real Authentication OTP. Curated original text content supports an actual reader,
versioned paragraph anchors, bookmarks, resume and preferences. Preserve existing fixtures.
Published/access-classified catalogue filtering is enforced by the backend. No new business
service, cross-schema query, commercial entitlement, AI or mastery interpretation is introduced.
**Verification executed:** PostgreSQL integration tests, Maven/Checkstyle, frontend lint/typecheck/
build, production npm audit, Chromium desktop/mobile journey, ownership/CSRF checks, retained-data
migration and schema-isolation checks, image integrity/security and Jaeger evidence. Browser OTP
is received by a test-only Kafka notification sink; email delivery remains Phase 7, not verified.
Full curriculum authoring, additional reader formats and multi-context membership remain roadmap
extensions. An initial curriculum test needed its JPA persistence context cleared after direct SQL
fixture mutation; the assertion is retained and the six-test suite then passed. No commits authorised.

## CHG-014 - Phase 2 independent goal backend

**Date:** 2026-10-09. **Status:** IMPLEMENTED; isolated backend verification passed, deployment pending.
**Authority:** Automatic progression, AGENTS.md section 100; roadmap sections 39-41; SR-LNG-001;
data architecture sections 56-60 and API design section 20 already prescribe service/schema/routes.
**Scope:** Add the documented learning-service with personal goal POST/GET, local idempotent
LearnerCreated projection, owning-schema Flyway migration, existing JWT verification and
default-deny security. Reuse existing Kafka retry/DLT patterns and version-1/legacy contracts.
No new topic, goal event, database technology, service boundary decision or external integration.
**Concrete API:** Title 1-200 nonblank characters, optional description up to 4000 characters and
ISO target date; reject unknown body fields. Server sets identity/timestamps; list own goals with
limit 1-100 and nonnegative offset. Projection lag returns safe 409 with retry advice. These are
bounded implementation details of existing routes, not a new goal lifecycle or assignment policy.
**Validation:** Actual restricted PostgreSQL migrations and HTTP tests cover self-service creation,
owner isolation, missing/invalid authentication, malformed/oversized input, debug-log privacy,
projection lag/replay and schema denial. Event tests retain validation/acknowledgement assertions.
**Integration boundary:** No live Learning schema/principal, Compose/Gateway route or frontend
goal screen is installed yet. This increment does not verify the whole goal browser journey or
Phase 2. CI build/test/image-scan matrices now include Learning; hosted execution is unobserved.
Inherited dependency baseline remains under RISK-012. No Git staging or commit.
**Executed:** `mvn -B -ntp clean verify dependency:tree` passed 15 tests (eight real PostgreSQL/HTTP,
seven event contract), zero failures/errors/skips. Strengthened isolation tests require SQLSTATE
42501, including denied switching to the actual container administrator. Initial 48 copied-style
warnings were fixed; new-service Checkstyle is enforced and reports zero violations. Recursive
JAR CRC validation passed 48,666 entries and 137 nested archives. Artifact SHA-256:
`7df8383b46c6f8cfc86a7b6bb90cfb0b680802487df003a67dbadaf4b8d8b9a1`.
Grype executable-JAR review completed: 7 findings (1 Critical/2 High/4 Medium), all matching
previously reviewed Library package/version/advisory tuples. Valid DB/hash/age and Java coverage
confirmed; RISK-012 remains open. This does not verify a Learning runtime image or deployment.

## CHG-015 - Integrate the independent learning goal journey

**Date:** 2026-10-09. **Status:** VERIFIED for independent goals and the bounded integration below.
**Authority:** Phase 2 roadmap sections 39-41, SR-LNG-001, API design section 20; continuation
of CHG-014. No new architecture decision or owner approval is required for this documented slice.
**Changes:** Extend guarded schema/principal provisioning to Learning as the fifth owner; preserve
existing data and permissions. Add an internal-only Learning container and authenticated Gateway
route. Extend the existing Next.js proxy and learner workspace with private goal creation/listing,
optional target date, bounded pages and projection-lag recovery. No new Kafka topic or goal event.
**Verification plan:** Restricted migrations and ownership adoption across five domains; real
Kafka/PostgreSQL retry/DLT/duplicate tests; actual OTP desktop/mobile two-learner goal journeys,
Phase 1 browser regression, tracing, artifact identity, security review and retained-data checks.

**Executed:** Learning 22 tests/zero enforced Checkstyle violations, Gateway 39 tests, focused
provisioning/deployment nine tests, frontend lint/typecheck/build and zero production npm audit
findings. Eight Chromium tests passed (four desktop/four mobile). All five live database principals
passed ownership/isolation probes; pre-existing data counts survived provisioning unchanged.
Tested Learning/Gateway JARs match deployed artifacts. Learning image scan: 66 findings, seven Java;
all finding tuples already occur in the reviewed Library baseline (RISK-012 remains open).
**Historical recovery:** Three investigated ACTIVE profiles lacked retained creation facts/outbox
intent and Learning projections. A scoped operator command now previews with rollback, guards
missing/ineligible identities, locks selected owning-schema rows and queues only absent creation
intent through the existing outbox. Actual guarded preview, rejected mixed selection, commit,
repeat-zero and unchanged-profile checks passed. Three facts published; 42/42 projections matched.
No consumer-table insertion, new topic or recurring automatic backfill. Runbook and phase note
record the investigation, source timestamp timezone and evidence. No Git staging or commit.

## CHG-016 - Independent activity lifecycle and sessions

**Date:** 2026-10-09. **Status:** VERIFIED for the independent activity/session slice.
**Authority:** Roadmap section 42, SR-LNG-002/003, FR-069 through FR-076, API design section 19,
data design sections 60-62 and the existing Learning activity event catalogue.
**Scope:** Extend Learning with owner-scoped create/list/detail/status PATCH. Initial independently
created types are READING and GUIDED_LEARNING; practice/revision will use their specific workflows.
Lifecycle is PLANNED -> ACTIVE -> COMPLETED, with a single initial session opened/closed by these
transitions. Repeating the current state is idempotent; backwards/skipped transitions are rejected.
Optional concept/resource UUIDs are logical references, not permission grants or proof of existence.
No organisation/coach assignment, official assessment result or inferred mastery is introduced.
**Integration:** Own-schema migration, transactional outbox and documented version-one Started/
Completed events on infrastructure-provisioned `education.learning.events` (three local partitions).
Reuse the inspected Learner outbox implementation; no new infrastructure technology/dependency.
The API example's learnerId is descriptive: owner comes from the authenticated local projection,
and submitted identity/relationship fields are rejected, preserving the existing security rules.
**Verification:** Real PostgreSQL HTTP ownership/state/concurrency/rollback tests, Kafka publication/
retry/stable envelope checks, enforced lint and regression suite. Runtime/browser status must be
recorded separately; the already deployed goals do not verify the new activity implementation.

**Executed:** Full Learning verify passed 31 tests; final expanded activity suite passed 12,
leaving 34 unique passing cases across final XML reports (zero failures/errors/skips), Checkstyle
zero. Frontend lint/typecheck/production build passed. The actual-stack browser run passed all
12 desktop/mobile cases, including activity lifecycle, normal OTP resume, two-learner isolation,
actual Started/Completed facts and Jaeger HTTP spans. Four published Kafka records had trace
headers identical to their stored intent. Five-principal isolation and migration/goal-retention
checks passed; deployed JAR hash matches the CRC-tested archive. Final image Grype report has
66 reviewed findings/seven Java matches, identical to the prior Learning baseline (RISK-012 OPEN).
No known activity functional test failure remains; no whole-Phase-2 or clean-security claim.
**Git:** External commit 9887d2c captured the backend and prior work during implementation.
The implementation agent did not stage, commit or push; remaining UI/test/documentation changes
are preserved in the working tree. See the phase note for evidence and next practice/revision work.

## CHG-017 - Independent concept practice, feedback and revision

**Date:** 2026-10-15. **Status:** VERIFIED on 2026-10-16 for independent local Phase 2 scope.
**Authority:** Roadmap 43-48; SR-LNG-006/007/008/009/011; FR-077-080/107/109;
Learning ownership, API design section 20 and existing Practice/Revision event contracts.
**Scope:** Versioned curated practice sets, repeat attempts, numeric responses with educational
feedback, owner-only resume/history, server-calculated completion and basic scheduled/completed
revision. Initial optional development content targets the existing linear-equations concept;
it is Learning-owned practice content, not an Assessment question bank or official result.
**API refinement:** Add owner-only GET practice-attempt list/detail routes to satisfy FR-080 and
resume. Existing documented POST routes remain. Reject submitted ownership/context/score fields.
Response history retains attempts; latest answer per item determines the practice score. Completion
requires an answer to each item, not perfect correctness. Retry within an open attempt is allowed;
completed attempts are immutable and completion commands are idempotent. History pages are bounded.
**Revision:** Learners schedule their own concept revision and explicitly complete it; scheduling
and completion use the documented facts. No automated reminder, inferred learning gap, spaced
repetition algorithm or organisation assignment is introduced. No new service/dependency/topic.
**Verification:** Real restricted PostgreSQL, ownership/privacy/concurrency/transaction rollback,
known-answer feedback tests, existing Kafka publisher regressions, desktop/mobile read-practice-
revision flow, actual Kafka/Jaeger, retained-data/migration and current image/security checks.

**Executed:** 45 Learning tests, zero failures/errors/skips and strict Checkstyle zero; frontend
lint/typecheck/production build; 16 desktop/mobile browser tests; eight Kafka facts with matching
trace headers; Jaeger HTTP spans; retained V4 data and five-principal isolation. Refreshed exact-image
Grype reports reviewed: Learning 72 findings (2 Critical), frontend 51 (0 Critical), with risks kept
open. See Phase 2 note/readiness checklist for artifact identity, prior failures and limitations.
Phase 2 VERIFIED; Phase 3 follows automatically, without commits or permission escalation.

## CHG-018 - Assessment foundation and permission-controlled question authoring

**Date:** 2026-10-16. **Status:** IN_PROGRESS.
**Authority:** Roadmap 49-56; SR-ASM-001 and FR-082/083/084; service design 69-78;
data design 69-78; API design 21; security 51-53/131; AGENTS.md 100 progression.
**First bounded scope:** Add the documented assessment-service and Assessment-owned question/version
storage. Implement the documented question create/list routes for initial numeric draft questions,
with concept/outcome logical references. Require the existing token's ASSESSMENT:CREATE authority
and authenticated author identity; only the creator can list their private questions/answer keys.
Role names alone are insufficient. No ordinary learner receives new authority automatically.
Authentication still owns permission registration/assignment through its existing administrative API;
Assessment neither reads nor writes identity_schema and does not issue tokens.
**Boundary:** This backend foundation does not yet publish assessments, accept learner submissions,
mark results or expose a learner UI. Question-bank grouping, version updates and full assessment
lifecycle continue within Phase 3. Draft creation does not invent a new Kafka event; the documented
publication/submission/result facts will use the existing outbox convention when implemented.
**Verification:** Real restricted PostgreSQL migration/atomicity/ownership checks, actual signed-token
permission enforcement, privacy/invalid-body tests, strict static checks. Runtime integration and
browser journey require separate subsequent evidence before any Phase 3 VERIFIED claim.
**Runtime verification (2026-10-20, post-CHG-019):** exercised live through the Gateway against the
running consolidated stack: created the `ASSESSMENT:CREATE` permission/role via the Authentication
admin API, assigned it to a real test learner (real OTP throughout), created and listed a real draft
question via `/api/v1/assessments/questions`, confirmed the row in `learning_schema.assessment_questions`
with correct ownership, and confirmed a differently-permissioned real account receives 403. See the
Phase 3 note's "CHG-018 live runtime verification" entry for full detail. Phase 3 remains IN_PROGRESS;
question-bank/publication/submission/marking/results scope is still open.

## CHG-019 - Consolidate Knowledge and Assessment deployment boundaries

**Date:** 2026-10-16. **Decision:** APPROVED by explicit project-owner request.
**Execution:** VERIFIED (2026-10-20). **Reason:** Too many deployable microservices for current
product maturity.
**Decision:** Curriculum + Library become knowledge-service modules; Assessment becomes a module
of learning-service; Learner remains separate. Domain authority, public routes and phase goals remain.
**Impact:** repository/packages, deployment/CI, database ownership/history, Gateway/discovery, Kafka
consumer identity, architecture/AGENTS, tests, roadmap and traceability. No new external dependency.
**Migration and verification:** [execution record](09-service-consolidation.md),
[ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md). CHG-018's previous standalone-service
location is superseded; its twelve passing authoring tests move into Learning. No phase is restarted.
**Verification evidence (2026-10-20):** Maven verify (51/51, 58/58), the already-executed database
cutover confirmed intact, full 10-service Compose startup, Gateway/Eureka/Jaeger routing confirmed,
Kafka preserved-offset and live-event consumption both proved, the full 16-case Playwright suite
passed unchanged, and Grype review found no new Critical/High finding from consolidation. A
`--remove-orphans` sequencing deviation was disclosed (low practical impact; recorded).
**Obsolete deployable removed (2026-10-21):** owner-approved deletion of the untracked,
fully-superseded `assessment-service/` scaffold, after a fresh migration-safety re-check across
domain model, logic, controllers, migrations, Kafka/outbox, security, tests, Testcontainers,
observability, environment config and documentation found nothing unique remaining. Post-deletion
regression (learning-service tests, Gateway routing, Eureka, Compose config, live assessment APIs
through Learning, OTel/Jaeger, actuator/Prometheus) is recorded below and in 09-service-consolidation.md.
CHG-019 is now fully closed; Phase 3 (CHG-018) continues.

## CHG-020 - Question Bank grouping (Phase 3, roadmap item 50)

**Date:** 2026-10-21. **Status:** VERIFIED. **Authority:** Roadmap 50; SR-ASM-001; same
`ASSESSMENT:CREATE` authority as CHG-018, since grouping existing private drafts remains part of
authoring, not a new capability requiring its own permission.
**Scope:** Private, author-owned Question Bank grouping of existing draft questions:
`V6__question_banks.sql`, `QuestionBankModels`/`Service`/`Controller`,
`POST`/`GET /api/v1/assessments/question-banks` and `.../question-banks/{bankId}/questions`.
No Gateway change needed (existing `/api/v1/assessments/**` route already covers it).
**Verification:** `QuestionBankIntegrationTest` (7 cases: ownership isolation both directions,
duplicate-add rejection, forged-field rejection, privacy-in-logs). Full `mvn -B -ntp clean verify`:
65/65 tests, 0 Checkstyle violations (enforced for this service). Image rebuilt, `learning-service`
alone recreated in the running stack; V6 applied cleanly. Live end-to-end through the Gateway:
create bank → add owned question → list bank → list bank's questions → confirmed DB row.
**Boundary:** Still no learner-facing surface; Assessment/Assessment Item assembly, publication,
submission, marking and result events remain open per the Phase 3 note.

## CHG-021 - Assessment assembly and one-way publication (Phase 3, roadmap items 50/52)

**Date:** 2026-10-21. **Status:** VERIFIED. **Authority:** Roadmap 50/52; SR-ASM-001; same
`ASSESSMENT:CREATE` authority, since assembling and publishing owned questions remains authoring.
**Scope:** `V7__assessments.sql`, `AssessmentModels`/`Service`/`Controller`,
`POST`/`GET /api/v1/assessments`, `GET /api/v1/assessments/{id}`,
`POST`/`GET /api/v1/assessments/{id}/items`, `POST /api/v1/assessments/{id}/publish`. Publication
is one-way: items become immutable, not deletable; re-publishing is rejected. No Gateway change.
**Test correction:** `QuestionAuthoringIntegrationTest`'s "unsupported route" probe moved from
`POST /api/v1/assessments` (now real) to `/api/v1/assessments/submissions` (still unimplemented).
**Verification:** `AssessmentAssemblyIntegrationTest` (9 cases: happy path, empty-publish rejection,
post-publish immutability, duplicate-item rejection, cross-author denial both directions, forged
`status` rejection, no logging). Full `mvn -B -ntp clean verify`: 74/74 tests, 0 Checkstyle
violations. Image rebuilt, `learning-service` recreated; V7 applied cleanly. Live end-to-end
through the Gateway: create → add item → list items → publish → confirmed re-publish rejected (409)
→ confirmed DB row.
**Boundary:** No learner-facing attempt/submission flow exists yet; that requires designing who may
attempt a published assessment, which is a genuine open decision, not just the next bounded slice.

## CHG-022 - Learner assessment attempt with OPEN access policy (Phase 3, roadmap items 53/54/56)

**Date:** 2026-10-21. **Status:** VERIFIED. **Decision:** APPROVED by explicit project-owner
instruction; see [ADR 0003](../adr/0003-assessment-attempt-access-policy.md) for full reasoning.
**Decision summary:** Assessment attempt access is policy-based (`AttemptAccessPolicy`: `OPEN`
supported now; `ASSIGNMENT_REQUIRED`/`ORGANISATION_SCOPED`/`COACHING_SCOPED` reserved and
unimplemented). Phase 3 supports `OPEN` only: an authenticated user with a valid learner profile
may attempt any `PUBLISHED` assessment, with no organisation membership, educator assignment or
coaching relationship required. Authoring ownership (`ASSESSMENT:CREATE`) is unaffected —
publication changes attempt access, not edit access.
**Scope:** `V8__assessment_attempts.sql` (`assessment_attempts`, `assessment_attempt_responses`,
no snapshotting — publication immutability + single question version already guarantee stable
content); `AttemptModels`/`Service`/`Controller` under `learning.assessment.attempt`;
`GET /api/v1/assessments/published`, `POST /api/v1/assessments/{id}/attempts`,
`GET /api/v1/assessments/attempts`, `GET /api/v1/assessments/attempts/{id}`,
`POST /api/v1/assessments/attempts/{id}/responses` (autosave), `POST .../submit` (auto-grades
NUMERIC and transitions STARTED→SUBMITTED→GRADED in one transaction). `SecurityConfig`'s new
`.authenticated()` matchers for `published`/`attempts` were placed **before** the existing
`ASSESSMENT:CREATE` wildcard matchers for `/api/v1/assessments`/`/api/v1/assessments/*`, since
those literal paths would otherwise be shadowed by the stricter wildcard rule. No Gateway change.
**Unresolved product rules recorded (not silently decided as final):** attempt limit is exactly
one per learner per assessment (minimum safe default, no formal policy exists yet); result
release is immediate/automatic (no "grading complete vs. released" distinction exists yet).
**Verification:** `AttemptIntegrationTest` (7 cases), including the required critical test —
an authenticated user with a learner profile, no organisation membership and no educator
assignment successfully attempts an `OPEN` `PUBLISHED` assessment. Also: DRAFT assessments return
404 to non-owners; full happy path grades automatically with zero answer-key leakage in the
response body or logs; a GRADED attempt rejects further mutation and re-starting; incomplete
submission is rejected; another learner's attempt is inaccessible (404); unauthenticated calls are
denied and the attempt routes work with **no** `ASSESSMENT:CREATE` authority at all. Full
`mvn -B -ntp clean verify`: 81/81 tests, 0 Checkstyle violations. Image rebuilt, `learning-service`
recreated; V8 applied cleanly. **Live end-to-end through the Gateway** with a brand-new signup
(`independent.learner@example.com`, learner profile created with no organisation field, zero
`ASSESSMENT:CREATE` authority ever granted): discovered the published assessment via
`GET /published`, started an attempt, answered, submitted, received `GRADED`/score 1/1 with the
per-item `correct` flag and no `expectedAnswer`/`explanation` anywhere in the response; confirmed
the attempt and response rows directly in `learning_schema`.
**Boundary:** Reserved policy values remain unimplemented per the ADR. Remaining Phase 3 scope:
manual marking for any future non-auto-gradable question type, outbox events
(`AssessmentPublished`, `SubmissionStarted`, `SubmissionCompleted`, `AssessmentMarked`,
`ResultPublished`), and frontend/Playwright integration once a learner-facing UI exists.

## CHG-023 - Assessment domain events via the existing Learning outbox (SR-ASM-007, roadmap 54)

**Date:** 2026-10-22. **Status:** VERIFIED. **Scope:** no new infrastructure — `AssessmentService`
and `AttemptService` were given the existing `LearningEventWriter` (the same transactional-outbox
writer already used by Goal/Activity/Practice/Revision) and now call its generic `fact(...)` method
at the right transition points: `AssessmentService.publish()` fires `AssessmentPublished`;
`AttemptService.start()` fires `SubmissionStarted` only on a genuinely new attempt, never on the
idempotent-resume path; `AttemptService.submit()` fires `SubmissionCompleted`, then
`AssessmentMarked`, then `ResultPublished` in the same transaction (result release is immediate in
this phase per ADR 0003). All payloads use safe aggregate identifiers and the numeric score only —
never `expectedAnswer`/`explanation`.
**Verification:** extended `AssessmentAssemblyIntegrationTest` and `AttemptIntegrationTest` with
outbox-row assertions (event type, aggregate type, payload shape, no answer-key leakage in the
envelope). Full `mvn -B -ntp clean verify`: 81/81 tests, 0 Checkstyle violations. Image rebuilt,
`learning-service` recreated. **Live end-to-end**: published a fresh assessment and ran a full
attempt through the Gateway, then read the real `education.learning.events` Kafka topic directly
and confirmed all five event types present with correct `aggregateType`
(`Assessment`/`AssessmentAttempt`), correct payload fields, and no answer-key content anywhere in
the wire-format envelope.
**Boundary:** SR-ASM-007 is now IMPLEMENTED and VERIFIED. Remaining Phase 3 scope: manual marking
for any future non-auto-gradable question type, and frontend/Playwright integration once a
learner-facing UI exists.

## CHG-024 - Learner-facing assessment attempt UI and Playwright journey (SR-ASM-004, roadmap 55)

**Date:** 2026-10-22. **Status:** VERIFIED. **Scope:** `src/features/learning/Assessment.tsx`
(`AssessmentCatalogue`, `AssessmentAttempt`) plus `/assessments` and `/assessments/[id]` pages,
mirroring the existing `Practice.tsx`/`/practice` pattern exactly (same `useApi`/`api` client,
`Feedback` component, panel/card styling). Linked from `/learn`. The platform API proxy
(`src/app/api/platform/[...path]/route.ts`) allowlist was extended with exactly the learner-facing
OPEN routes (`assessments/published`, `assessments/{id}/attempts`, `assessments/attempts[/{id}]`,
`assessments/attempts/{id}/(responses|submit)`) — authoring routes
(`assessments/questions`, `assessments/question-banks`, assessment create/items/publish) were
deliberately left out of the allowlist, since no authoring UI exists and this proxy must not widen
their exposure beyond the backend's own permission model.
**Verification:** `npm run typecheck`/`lint`/`build` all clean. New
`tests/phase-03-assessment.spec.ts`: the required critical journey (independent learner, no
organisation/educator relationship, provisioned via a real admin+author setup against the live
Gateway — not stubbed) completes start → autosave → submit → graded result, confirms the proxy
never leaks `expectedAnswer`/`explanation` text in the UI or captured events, confirms one-attempt
enforcement (409 on restart) and cross-learner denial (404), and confirms the proxy's own
allowlist excludes every authoring route. Full existing suite rerun: 20/20 passed (desktop +
mobile Chromium), zero regressions from the proxy change. Image rebuilt, `frontend` recreated.
**Boundary:** Phase 3 exit criterion (roadmap 56) is now met end-to-end through a real browser for
the OPEN/NUMERIC/auto-marked case. Still open: manual marking (no non-auto-gradable question type
exists to need it), and any future authoring UI (out of scope — authoring remains API-only by
design, used directly by this session's own verification, not a product requirement yet).

## CHG-025 - Verification-cadence governance update (process change, not a code slice)

**Date:** 2026-10-22. **Decision:** APPROVED by explicit project-owner instruction. **Status:**
IMPLEMENTED. **Reason:** repeated full-suite/Grype/Playwright re-execution after small
implementation edits was consuming time disproportionate to the confidence gained, observed
directly across CHG-020 through CHG-024 in this same session.
**Decision:** testing effort now follows four tiers (individual task / completed functional slice
/ major milestone / release) instead of uniform full-suite re-runs; a named set of high-risk
categories (authorization, data integrity, concurrency, migrations, security, Kafka/outbox,
audit, compliance, scientific correctness) still requires immediate targeted checks regardless of
tier; a persistent verification evidence register lets still-valid results be reused instead of
re-executed.
**Scope:** `AGENTS.md` sections 101 (High-Risk Verification Triggers), 102 (Verification Tiers and
Testing Cadence), 103 (Functional Slice Is the Normal Unit of Work), 104 (Verification Evidence
Reuse), 105 (Grype and Playwright Execution Discipline) — inserted before the renumbered final
section 106; sections 71 and 73 updated to cross-reference them.
`docs/platform/16-testing-quality-assurance.md` sections 189-195 — the detailed, authoritative
version of the same policy, explicitly reconciled against the existing CI gates (§123), release
blocking (§163), Definition of Done (§171) and architectural invariants (§187), none of which are
weakened.
`docs/project-management/10-verification-evidence-register.md` — new file, seeded with real
evidence from CHG-019 through CHG-024 (Maven test results, Playwright results, Grype scan
results, live end-to-end verification) rather than left as an empty template.
**No code was changed.** `.github/workflows/ci.yml` was reviewed and deliberately left unchanged:
it already runs its full build/test/dependency-tree/Checkstyle/Grype/Playwright pipeline only on
push/pull request, which is already the correct Level-4 gate — the problem this change addresses
is interactive-session over-testing, not CI's own trigger cadence. Changing CI's matrix/path
filtering was considered but rejected as out of the authorized "minimal, safe change" scope: it
cannot be verified without triggering an actual CI run, and an unverified CI change risks breaking
the one mechanism this policy explicitly relies on as the project's Level-4 gate.
**Preserved without exception:** sections 57 ("Do Not Mark Work Verified Without Tests"), 75
("Do Not Hide Failed Tests"), 76 ("Do Not Invent Completion") — the new sections explicitly
cross-reference and restate that they govern *when* verification runs, never *whether* a genuine
result is required before claiming success.
**Verification:** this is a documentation/governance change; per the owner's own instruction, no
comprehensive test suite or security scan was run merely to validate documentation edits. The
edits were checked for internal consistency (section cross-references renumbered and verified
with `grep`, since a mid-insertion numbering error was caught and corrected during this change).

## CHG-026 - Phase 4 opened: learner-progress-service and Learning Evidence capture

**Date:** 2026-10-22. **Status:** VERIFIED. **Authority:** roadmap §57-65; AGENTS.md §12 (Learner
Progress Service ownership, already-documented as a distinct service, not a decision made here);
automatic phase progression (AGENTS.md §100) after Phase 3's exit criterion was met for the
OPEN/NUMERIC case.
**Scope:** new `learner-progress-service` (mirrors `learning-service`'s conventions exactly:
security, Flyway, Checkstyle, OTel, Kafka consumer/retry/DLT). First bounded slice: consumes
`LearnerCreated` (own projection) and `PracticeCompleted`/`AssessmentMarked`/`RevisionCompleted`
(as immutable evidence, idempotent via `source_event_id`); exposes
`GET /api/v1/progress/evidence`. New DB role/schema (`learner_progress_service_db_user`/
`learner_progress_schema`) added to `infra/postgres/provision-service-users.sql`/`.sh` and its
README; new Kafka topic `education.learning.events.dlt` added to `infra/kafka/topics.conf`; new
Gateway route `/api/v1/progress/**` plus `progressCB` circuit breaker; `docker-compose.yml`,
`.env.example` and `.github/workflows/ci.yml`'s matrices updated for the fifth service.
**High-risk category addressed directly:** `DatabaseIsolationProvisioningTest` extended to the
fifth service and rerun for real (8/8 pass) rather than assumed safe by analogy.
**Verification:** `learner-progress-service` 19/19 tests, 0 Checkstyle violations; `api-gateway`
40/40 (route addition, no regression); live end-to-end on the retained stack — real provisioning,
real Eureka registration, real practice-completion event consumed live and retrieved by the
learner through the Gateway. A deployment mistake (route added to source/verified by `mvn verify`
but the running Gateway container not rebuilt before the first live test) was caught via container
logs and disclosed, not hidden; corrected before re-testing.
**Boundary:** Concept Progress, Learning Gap, Recommendation and the Progress UI are explicitly
deferred to the next increment — see the Phase 4 note.

## CHG-027 - Concept Progress scoring (SR-PRG-004, substantively covers SR-PRG-005/006)

**Date:** 2026-10-23. **Status:** VERIFIED. **Authority:** roadmap §61 (first progress model:
deterministic, explainable, versioned, never ML); SR-PRG-004/005/006.
**Scope:** `ConceptProgressModel` (pure classifier: `<0.5` NEEDS_REVIEW, `<0.8` DEVELOPING, else
SECURE; `VERSION` constant), `ConceptProgressService` (full-reaggregation recompute, called from
`LearningEvidenceService.record()` only on a genuine new insert with a concept and a score),
`ConceptProgressController` (`GET /api/v1/progress/concepts[/{id}]`). New `V2__concept_progress.sql`.
No Gateway change needed — `/api/v1/progress/**` already covers it.
**Gaps/Strengths (SR-PRG-005/006):** deliberately not given separate persistence — `NEEDS_REVIEW`
status already is the gap, `SECURE` already is the strength, and a second table would duplicate
identical data. Recorded as a documented design simplification, not a missing capability.
**Verification:** 31/31 tests (7 new: a pure model-classifier regression test plus a real
Testcontainers/HTTP integration test covering correct-evidence/weak-evidence classification,
duplicate-delivery idempotency, concept-less/score-less evidence exclusion, cross-learner
isolation, and no-content-in-logs), 0 Checkstyle violations. **Live end-to-end:** a second real
practice attempt (deliberately answered wrong) produced a second real `PracticeCompleted` event;
`GET /api/v1/progress/concepts` correctly showed the full historical aggregate
(`evidenceCount: 2, correctTotal: 3, possibleTotal: 6`) classified `DEVELOPING`, exactly matching
the documented 50% boundary — proving recompute correctly aggregates evidence rows that predate
this code, not only newly-consumed ones.
**Boundary:** Recommendation (SR-PRG-007, needs real cross-module decision logic), Progress
History beyond the current snapshot (SR-PRG-009), and the Progress UI remain open.

## CHG-028 - Recommendation (SR-PRG-007)

**Date:** 2026-10-23. **Status:** VERIFIED. **Authority:** roadmap §65 ("recommend next action" —
the last step of Phase 4's first educational loop); SR-PRG-007.
**Scope:** `RecommendationModels.Recommendation` (`conceptId`, `reason`, `suggestedActions`,
`updatedAt`), `RecommendationService.forLearner` (reads `concept_progress WHERE status=
'NEEDS_REVIEW'` directly — no new table, same simplification rationale as CHG-027's
Gaps/Strengths), `RecommendationController` (`GET /api/v1/progress/recommendations`, paginated,
authenticated). No Gateway or schema change needed — `/api/v1/progress/**` and `concept_progress`
already exist.
**Design boundary (AGENTS.md §28-29):** a recommendation is a logical pointer (`conceptId` +
suggested action types `PRACTICE`/`REVISION`), never a resolved resource/practice-set link.
Resolving it into an actual resource would require a synchronous cross-service call into
Knowledge/Learning, which this service deliberately does not make; the frontend composes the
concrete link the same way it already does elsewhere from a `conceptId`. Resource,
Prerequisite, Assessment, Experiment, and Educator-Intervention recommendation types remain
unimplemented — each needs a real cross-domain lookup that does not exist yet, not a copy-paste
extension of this one.
**Verification:** 38/38 tests (7 new: needs-review concept is recommended with the suggested
actions, secure/developing concepts are never recommended, the recommendation is not a permanent
label and disappears once evidence improves, cross-learner isolation, unauthenticated denial,
bounded pagination, no recommendation content in logs), 0 Checkstyle violations. **Live
end-to-end:** confirmed the negative case first (`DEVELOPING` concept at 3/6 → `[]`), then drove a
third real practice attempt on the same practice set (all 3 items deliberately wrong) producing a
third real `PracticeCompleted` event; the aggregate moved to `evidenceCount: 3, correctTotal: 3,
possibleTotal: 9` (≈0.33) → `NEEDS_REVIEW`, and `GET /api/v1/progress/recommendations` through the
Gateway then correctly returned the concept with `reason: "NEEDS_REVIEW"` and
`suggestedActions: ["PRACTICE","REVISION"]`.
**Boundary:** Progress History beyond the current snapshot (SR-PRG-009) and the Progress UI
(roadmap §62) remain open. This completes Phase 4's first bounded functional slice: evidence
capture → concept progress → recommendation, fully implemented and live-verified end-to-end.

## CHG-029 - Progress History (SR-PRG-009)

**Date:** 2026-10-23. **Status:** VERIFIED. **Authority:** SR-PRG-009 ("the platform shall
preserve historical changes in learner progress where useful").
**Scope:** new `concept_progress_history` table (`V3__concept_progress_history.sql`);
`ConceptProgressService.recompute` now compares the newly-computed status against the row's
prior status (read before the upsert) and inserts a history row only when they differ, including
the very first classification — never on a recompute that leaves status unchanged.
`ConceptProgressModels.HistoryEntry`; `GET /api/v1/progress/concepts/{conceptId}/history`
(paginated, authenticated, 404-consistent with the existing `get()` semantics).
`SecurityConfig`'s `/api/v1/progress/concepts/*` matcher widened to `/api/v1/progress/concepts/**`
so the new sub-path is actually reachable (a single `*` only matches one path segment). No
Gateway or new schema-ownership change needed.
**Design boundary:** a history entry is a snapshot of the evidence that caused that specific
transition, not a running total — it is never updated while status holds steady. The live
`concept_progress` row (via `GET /api/v1/progress/concepts/{id}`) is the one that always reflects
the current full aggregate; the two serve different questions (history: *when and why did this
change*; current: *what is true right now*).
**Verification:** 47/47 tests (9 new: first classification creates one entry; repeated
recompute without a status change adds no new entry; a real status transition appends a new
entry, most-recent first; no-progress-at-all returns 404; progress-with-no-recorded-transition
returns an empty list rather than 404 — a real bug this live-verification pass caught and fixed,
see below; cross-learner isolation; unauthenticated denial; bounded pagination; no history
content in logs), 0 Checkstyle violations.
**Bug caught and fixed during live verification:** the first implementation 404'd whenever the
*history table* was empty for a concept, rather than checking whether the *concept actually has
progress*. Live-verified against the already-existing test learner's real pre-CHG-029 progress
row (status `NEEDS_REVIEW`, no history rows yet since the table didn't exist when that
classification happened) and got an incorrect 404 — "No progress recorded for this concept yet"
for a concept that plainly has recorded progress. Fixed `ConceptProgressService.history()` to
check existence via the existing `get()` method (which queries `concept_progress`) rather than
emptiness of the history query result; added a regression test for exactly this case
(`progressWithNoRecordedTransitionYetReturnsEmptyListNotNotFound`). This is the kind of defect
section 101 (data-integrity/API-correctness) and section 76 ("Do Not Invent Completion") exist to
catch before calling a capability done — caught here specifically because live verification was
run against real pre-existing data rather than only fresh test fixtures.
**Live end-to-end:** a fresh test learner (new signup, since the session's long-lived prior test
learner's password was no longer available this far into the session) completed three real
practice attempts on the same practice set — attempt 1 all correct (SECURE), attempt 2 all wrong
(DEVELOPING), attempt 3 all wrong (NEEDS_REVIEW) — each producing a real `PracticeCompleted`
event. `GET /api/v1/progress/concepts/{id}/history` through the Gateway correctly returned all
three transitions, most-recent-first, each with its own correctly-preserved snapshot
(`evidenceCount`/`correctTotal`/`possibleTotal` at the moment of that specific transition), while
`GET /api/v1/progress/concepts/{id}` correctly showed the current full aggregate
(`evidenceCount: 3, correctTotal: 3, possibleTotal: 9`).
**Boundary:** This is the last open item from Phase 4's originally-scoped capability list
(Evidence, Concept Progress, Learning Gaps, Recommendations, Progress History). The Progress UI
(roadmap §62) remains open; no learner-facing frontend exists for Learner Progress yet.

## CHG-030 - Progress UI (roadmap §62/§63)

**Date:** 2026-10-23. **Status:** VERIFIED. **Authority:** roadmap §62 (Progress UI must
implement Concept Progress, Evidence, Areas to Revisit, Recommendations) and §63 (Progress
Transparency — "Why is this concept marked Needs Review?" with supporting evidence).
**Scope:** new `src/features/learner/Progress.tsx` (`ProgressOverview` for `/progress`,
`ConceptProgressDetail` for `/progress/[id]`); both components are read-only presentations over
the existing learner-progress-service endpoints — no new backend capability, no new requirement.
`/progress/**` added to the Next.js API proxy's (`src/app/api/platform/[...path]/route.ts`)
route allow-list, GET-only (Learner Progress has no learner-facing write route; writes only ever
happen via the service's own Kafka consumer, per AGENTS.md §16/§40). A link to `/progress` added
to the learner dashboard (`LearningHome.tsx`) alongside the existing Practice/Revision/
Assessments links.
**"Areas to Revisit" vs "Recommendations" (§62 lists them separately):** both are rendered from
existing data without a new endpoint — Areas to Revisit filters the Concept Progress list to
`NEEDS_REVIEW` client-side; Recommendations renders the `/progress/recommendations` response
with its `suggestedActions` as links (`PRACTICE` → `/practice?conceptId=`, `REVISION` →
`/revision?conceptId=`). The two sections answer different questions from the same underlying
status field — consistent with CHG-027/028's documented simplification, not a new orphan
capability (AGENTS.md §83).
**Progress Transparency (§63):** the detail page shows the full explainable breakdown
(`correctTotal`/`possibleTotal`/`evidenceCount`/`modelVersion`) already returned by the API,
plus the CHG-029 History list — directly answering "why is this concept marked Needs Review?"
without any new backend logic.
**Verification:** `npm run typecheck` and `npm run lint` clean; `npm run build` succeeds
(production bundle generates `/progress` and `/progress/[id]` as expected routes). The build
command surfaced a pre-existing, unrelated finding: the installed Next.js version has a known
security advisory (the CLI's own upgrade-nudge gate, unrelated to this change — build succeeds
on retry). Recorded in the risk register rather than silently fixed, since upgrading Next.js is
a separate, wider-blast-radius change outside this slice's scope (AGENTS.md §91/92).
**Playwright (desktop + mobile Chromium), full real stack, no shortcuts:** new
`tests/phase-04-progress.spec.ts` drives three real practice attempts through the actual UI
(all-correct, then all-wrong, then all-wrong again), confirming via the real API that each
produces the expected status (SECURE → DEVELOPING → NEEDS_REVIEW), then exercises the full
Progress UI: the concept-progress list, the detail page's current-status explanation and full
history (asserting the correct history-entry count at each stage), the "Areas to revisit" and
"Recommendations" sections once NEEDS_REVIEW is reached (including following the "Practice this
concept" action link to `/practice?conceptId=`), the evidence list, cross-learner isolation (a
second learner sees no trace of the first learner's progress, evidence or recommendations, and
a direct API request for the first learner's concept returns 404), and that progress survives a
sign-out/sign-in cycle. A second test confirms the proxy's `/progress/**` routes reject
unauthenticated requests and reject unsupported methods (POST/DELETE) with 404, never exposing a
write path. Both tests pass on desktop and mobile Chromium (4/4), including the responsive
no-horizontal-scroll check. The full existing Playwright suite (12/12, all phases) was also run
once on chromium, since this change touched the shared API proxy route file — no regression.
**Boundary:** Phase 4's full originally-scoped list (Evidence, Concept Progress, Gaps/Strengths,
Recommendations, Progress History, Progress UI, Progress Transparency) is now implemented and
verified end-to-end for an independent learner. No further Phase 4 scope remains open.

## CHG-031 - Phase 5 opened: AI provider/vector-storage decisions and a discovered sequencing blocker (process change, no ai-service code yet)

**Date:** 2026-10-23. **Status:** IN_PROGRESS (decisions recorded; implementation not started).
**Authority:** roadmap §66-75 (Phase 5 definition); `docs/platform/11-ai-rag-architecture.md`
(read in full before any decision, per AGENTS.md §71).
**Scope:** Phase 4 reached roadmap §65's exit criteria end-to-end (CHG-026-030); per AGENTS.md
§100's automatic phase progression, Phase 5 opened automatically. Before writing any `ai-service`
code, two decisions the architecture document deliberately left open were raised to the project
owner rather than decided unilaterally, per AGENTS.md §100's stop conditions ("new external
dependency with significant impact"; a new infrastructure product needing an ADR under §68/§80):
- **ADR 0004** — AI model provider: OpenAI, behind a provider-neutral adapter interface (no
  OpenAI-specific type outside the adapter module), model names and generation/embedding config
  externalised and kept separate, designed so Anthropic can be added later without a redesign.
  `OPENAI_API_KEY` read from the environment, never hardcoded/logged; graceful degradation when
  absent (core education unaffected, per the architecture doc's AI Dependency Principle §143).
- **ADR 0005** — Vector storage: PostgreSQL + `pgvector` in a new `ai_schema` inside the existing
  single-instance database (AGENTS.md §24), not a separate vector-database product — avoids the
  technology-driven-scope AGENTS.md §80 warns against for a currently-empty index.
**Blocker discovered during planning (not an owner decision, a sequencing finding):** the
architecture document's indexing pipeline is event-driven (`ResourcePublished`/`ConceptPublished`
→ Kafka → AI Indexing Consumer, §18-19). Inspecting Knowledge Service's actual code (AGENTS.md
§71) found no authoring or publish API exists for curriculum concepts or library resources at
all — every row in `concepts`/`resources` exists only via `DemoDataInitializer`/
`StarterCatalogueInitializer`, both `@Profile("!prod")` dev-only demo seeders whose own Javadoc
already says "Real content authoring is a separate, later concern (not built here)." Wiring the
documented Kafka trigger off a seeder that never runs in a real deployment would make the
indexing pipeline's only production trigger something that never fires — an orphan feature per
AGENTS.md §83, not a simple next slice. Three sequencing options are recorded in the Phase 5
phase note (build real Knowledge authoring first; bootstrap via an explicit synchronous pull for
already-published content and reserve Kafka for future real publish events; or treat the
dev-only seeder as a temporary, explicitly-documented trigger for this phase only). None chosen
yet — this is the next planning decision before any `ai-service` code is written.
**Verification:** None applicable yet — no code was written in this slice (two ADRs and one
phase note are documentation only). Per AGENTS.md §57/§76, nothing here is reported as
IMPLEMENTED or VERIFIED.
**Boundary:** `ai-service` itself (Python skeleton, health/Eureka/OTel/JWT/Gateway route, the
model adapter implementation, the indexing pipeline once the blocker above is resolved, and the
first learner-facing capability — likely Explain only, mirroring how Phase 4 began with its
smallest real capability) remains entirely unbuilt.

## CHG-032 - Minimal Knowledge Service publication workflow, resolving CHG-031's sequencing blocker

**Date:** 2026-10-23. **Status:** VERIFIED. **Authority:** explicit project-owner instruction
(directing the minimal real fix over the synchronous-pull or dev-seeder-trigger alternatives);
`docs/platform/11-ai-rag-architecture.md` §18-19 (the event-driven indexing trigger this
removes the gap for); AGENTS.md §24-27/§31-37 (schema/outbox/Kafka conventions reused unchanged).
**Scope:** a deliberately minimal DRAFT → PUBLISHED authoring lifecycle — **not** a general
curriculum/library CMS. Curriculum: `POST /api/v1/curriculum/concepts` (create DRAFT),
`PATCH .../concepts/{id}` (edit while DRAFT only), `POST .../concepts/{id}/publish`
(DRAFT → PUBLISHED, writes `ConceptPublished`). Library: the identical three-route shape for
Resources, plus an optional Curriculum concept mapping captured at creation and carried into
`ResourcePublished`'s `conceptIds`. Both modules write through a new shared transactional
outbox (`knowledge-service`'s first-ever Kafka *producer*) onto a new
`education.knowledge.events` topic — same envelope/outbox/retry convention as every other
service (`KnowledgeEventWriter`/`OutboxPublisher`/`OutboxScheduler` mirror `learning-service`'s
classes exactly). Gated by new `CURRICULUM:CREATE`/`LIBRARY:CREATE` authorities, provisioned
through the Authentication admin API the same way `ASSESSMENT:CREATE` was for CHG-018 — no new
identity/authorization mechanism, no code change to authentication-service. The dev-only demo
seeder (`DemoDataInitializer`/`StarterCatalogueInitializer`) was deliberately left untouched —
it never calls these new service methods and so can never become the architectural trigger.
**Bug caught and fixed before verification:** the first attempt placed the new outbox migration
under `db/curriculum/`, reusing that module's own Flyway history. This broke
`KnowledgeMigrationIntegrationTest`, which rehearses the real CHG-019 cutover against a
historically-accurate legacy `curriculum_schema` snapshot — the cutover script's own "no
unexpected source objects" safety check correctly rejected a brand-new table appearing in what
should be a frozen historical fixture. Fixed by giving the outbox its own `db/knowledge/`
migration module and history table (`flyway_knowledge_history`), added as a third module to
`KnowledgeMigrations`'s Flyway strategy alongside `curriculum`/`library` — reflecting that it is
new, post-consolidation, service-wide infrastructure, not a historical artifact of either
pre-consolidation service.
**Verification:** 57/57 knowledge-service tests (6 new in `KnowledgePublicationIntegrationTest`:
authority gating + unauthenticated denial for both authorities, full create→update→publish→
double-publish-409→edit-after-publish-409 lifecycle for both Concepts and Resources, outbox
envelope shape including `conceptIds`, subject/parent-concept validation, and a guard confirming
the demo seeder writes nothing to the outbox). Report-only Checkstyle unchanged in severity
(knowledge-service's existing baseline, not build-failing).
**Live end-to-end, against the real deployed stack (not just Testcontainers):** logged in as the
seeded super-admin via real OTP, created the `CURRICULUM:CREATE`/`LIBRARY:CREATE` permissions
and a `CONTENT_AUTHOR` role through the real Authentication admin API, signed up a fresh test
author and granted the role, then through the Gateway: created a real DRAFT concept under the
existing "Mathematics" subject, edited its description while DRAFT, confirmed it 404s on the
public read endpoint, published it (200, status PUBLISHED), confirmed it now 200s on the public
endpoint, confirmed a second publish attempt and a post-publish edit both correctly return 409.
Repeated the identical sequence for a Resource mapped to that concept, confirming
`GET /api/v1/library/resources?conceptId=...` returns `[]` before publish and the real resource
after. Queried `knowledge_schema.outbox_events` directly and found both rows already
`status='PUBLISHED'` (the live `OutboxScheduler` had already drained them); independently
re-consumed the real `education.knowledge.events` Kafka topic with
`kafka-console-consumer.sh --from-beginning` and confirmed both exact envelopes were genuinely
delivered to the broker, not merely marked published in the database.
**Boundary:** This removes CHG-031's sequencing blocker. Per the project owner's explicit
instruction, Phase 5 continues automatically to the RAG indexing pipeline next — `ai-service`
itself (Python skeleton, model adapter, the Kafka consumer for `education.knowledge.events`, and
the first learner-facing capability) remains entirely unbuilt and is the next increment.

## CHG-033 - ai-service foundation (platform's first non-JVM service)

**Date:** 2026-10-23. **Status:** VERIFIED. **Authority:** roadmap §66 (`ai-service`, Python);
`docs/platform/11-ai-rag-architecture.md` §4 (separate technical service — specialised runtime,
independent scaling); ADR 0004/0005 (provider/storage decisions already made in CHG-031).
**Scope:** deliberately the smallest real foundation, mirroring how every other service began in
this project — health, auth, discovery, tracing, one diagnostic route, nothing else yet. FastAPI
app (`ai-service/app/`): `GET /actuator/health` (public, matches every other service's Actuator
shape so the existing healthcheck/Gateway conventions need no special-casing);
`GET /api/v1/ai/status` (authenticated, reports only whether generation is configured — never
the key itself); `app/security.py` (bearer JWT validation against the same shared HS512 secret
and `authorities`/`roles` claim shape every other service uses — defense in depth alongside the
Gateway's own `AuthenticationFilter`, not a replacement for it); `app/eureka.py`
(`py-eureka-client` registration against the same discovery-service, wrapped so a registration
failure logs and continues rather than crashing the process); `app/telemetry.py` (OpenTelemetry
OTLP/HTTP export to the same Jaeger collector). `OPENAI_API_KEY`/`OPENAI_CHAT_MODEL`/
`OPENAI_EMBEDDING_MODEL` read from the environment per ADR 0004, never hardcoded or logged — the
service starts and its health check passes with no key set, and `/api/v1/ai/status` reports
`generationConfigured: false` rather than failing, consistent with the architecture document's
AI Dependency Principle. Gateway: new `/api/v1/ai/**` route (`aiCB` circuit breaker, same
rate-limit/auth/logging filter chain as every other authenticated route) and
`AI-SERVICE` added to the Gateway's own health-dependency chain. `docker-compose.yml`: new
`ai-service` block (pinned `python:3.12-slim` digest, non-root user, no Postgres dependency in
this slice). CI: a new Python-specific job (`pip install` + `pytest`), since the existing
`build-and-test` matrix is Maven-only and cannot run a non-JVM service as-is; `ai-service` added
to the language-agnostic `image-scan` (Grype) matrix.
**Verification:** 9/9 pytest tests (JWT validation: missing/malformed/wrong-secret/valid/
authority-gated, each against a real PyJWT-signed token; health is public; the diagnostic route
requires authentication and never leaks the key in its response body) — run inside a disposable
`python:3.12-slim` container since this host has no Python installed, mirroring how every other
service's tests already run inside containers for this project. `api-gateway`'s own Maven suite
re-verified after adding the route (unchanged pass count; report-only Checkstyle unchanged).
**Live end-to-end** against the real deployed stack: built and deployed the real `ai-service`
image, confirmed it registered with the real discovery-service (`GET /eureka/apps/AI-SERVICE`
showed `status: "UP"` with the correct host/port/health-check URL), rebuilt and redeployed
`api-gateway` with the new route, confirmed `GET /api/v1/ai/status` through the Gateway returns
401 with no token and `{"userId": "...", "generationConfigured": false}` with a real learner's
token — the full Gateway → Eureka-discovered `ai-service` → independent JWT validation chain,
proven live, not just asserted by a unit test.
**Boundary:** No RAG, no retrieval, no model adapter, no pgvector schema, no Kafka consumer for
`education.knowledge.events`, and no learner-facing AI capability exist yet. This is
infrastructure only — the next increment is the RAG indexing pipeline consuming the events
CHG-032 now genuinely produces.

## CHG-034 - RAG indexing pipeline, OpenAI model adapter, and the Explain learner capability

**Date:** 2026-10-23. **Status:** VERIFIED. **Authority:** explicit project-owner instruction
(17-step implementation sequence); ADR 0004 (OpenAI, provider-neutral adapter); ADR 0005
(pgvector); `docs/platform/11-ai-rag-architecture.md` §9-10/§18-19/§21-27/§38-40/§82/§106/§150
(RAG flow, chunking, embeddings, prompt hierarchy/injection defense, honest no-source responses,
response envelope); AGENTS.md §17 (AI non-authoritative), §7/§79 (Knowledge remains authoritative).
**Scope — the full vertical slice, end to end:**
- **`ai_schema`/pgvector** (ADR 0005): the shared Postgres image switched to
  `pgvector/pgvector:pg16` (a drop-in superset of the existing `postgres:16-alpine` — same data
  files, no migration risk); `infra/postgres/provision-service-users.sql` provisions
  `ai_service_db_user`/`ai_schema` through the identical guarded pattern every other service
  uses, installs the `vector` extension once into `public` (never inside a managed schema —
  see the bug below), and grants `ai_service_db_user` bare `USAGE` on `public` so it can
  reference `public.vector(...)` by qualified name. A lightweight Python migration runner
  (`app/db.py`, tracked in `schema_migrations`) replaces Flyway for this one Python service;
  `migrations/0001_chunks.sql` creates `chunks` (the derived retrieval index, with the exact
  provenance fields `docs/platform/11-ai-rag-architecture.md` §14 names) and `processed_events`
  (Kafka consumer-level dedup, the same unique-constraint idempotency convention as every other
  consumer in this codebase).
- **Kafka consumer** (`app/kafka_consumer.py`): `aiokafka`, consumer group
  `ai-service-group`, subscribed to `education.knowledge.events`. Dispatches
  `ConceptPublished`/`ResourcePublished` to `app/indexing.py`; rejects events from any producer
  other than `knowledge-service`; tolerates a not-yet-handled future event type without error;
  deduplicates by `eventId` via `processed_events`; retries a failing handler
  `_MAX_ATTEMPTS` times before routing the raw message to a new `education.knowledge.events.dlt`
  topic (added to `infra/kafka/topics.conf`) — mirrors the Java services' retry/DLT convention,
  just implemented in `aiokafka` rather than Spring Kafka's `DefaultErrorHandler`.
- **Indexing** (`app/indexing.py`, `app/chunking.py`, `app/knowledge_client.py`): fetches
  already-published content via Knowledge Service's own read endpoints (`GET
  /api/v1/curriculum/concepts/{id}` — public; `GET /api/v1/library/resources/{id}` and
  `.../content` — authenticated, using a short-lived service JWT self-signed with the same
  shared HS512 secret this service already holds for validating incoming tokens — no new
  credential type). Paragraph-bounded chunking (`app/chunking.py`). Safe re-indexing without
  duplicate logical chunks (step 5): `chunks` has a `UNIQUE (source_type, source_id,
  source_version, chunk_index)` constraint, and every index call `ON CONFLICT ... DO UPDATE`s on
  that key; a shorter re-chunking additionally deletes now-stale higher chunk indices for the
  same logical source. `embedding_status` (`PENDING`/`EMBEDDED`/`FAILED`) separates "chunk
  stored" from "chunk searchable" — the graceful-degradation seam for a missing API key.
- **Provider-neutral interfaces** (`app/providers/base.py`, `app/providers/openai_provider.py`):
  `ModelProvider` ABC with `generate`/`embed`; `OpenAIProvider` is the only module permitted to
  import an `openai`-SDK type; `default_provider()` returns `None` without raising when
  `OPENAI_API_KEY` is unset (ADR 0004) — every caller (`indexing`, `retrieval`, `explain`, the
  `/api/v1/ai/status` diagnostic) already treats `None`/a provider exception as a
  graceful-degradation signal, never a crash.
- **Retrieval** (`app/retrieval.py`): vector similarity search restricted to
  `embedding_status = 'EMBEDDED'` and `access_classification IN ('PUBLIC', 'AUTHENTICATED')` —
  every row already came from a genuine publish event (step 10 satisfied by construction, not a
  bolted-on filter), with an optional `conceptId`/`resourceId` scope.
- **Explain** (`app/explain.py`, `POST /api/v1/ai/explain`, authenticated): the first
  learner-facing capability (roadmap §67's smallest real one, mirroring how every other phase in
  this project began with its narrowest real slice). No approved source retrieved →
  `INSUFFICIENT_CONTEXT` with an honest "couldn't find enough approved material" message and
  **no model call at all** (architecture doc §82 — never pretend grounding that didn't happen).
  Sources found → the model is called with retrieved content explicitly delimited inside
  `<source>` tags and instructed to treat that content as reference only, never as an
  instruction to the model (§40's prompt-injection defense — tested directly:
  `test_explain_retrieved_content_is_delimited_against_prompt_injection`). A retrieval or
  generation failure after that point also degrades to the same honest message, never a crash
  or a fabricated answer. Response envelope matches architecture doc §150
  (`interactionId`/`mode`/`response`/`groundingStatus`/`sources`).
- **Admin re-index** (`POST /api/v1/ai/admin/reindex`, new `AI:REINDEX` authority, provisioned
  through the Authentication admin API exactly like `CURRICULUM:CREATE`/`LIBRARY:CREATE` were):
  the explicit recovery/admin capability the instruction asked for — never the normal indexing
  path, which stays the Kafka consumer reacting to a genuine publish event. Deliberately **not**
  exposed through the frontend's Next.js proxy — no UI exists or should exist for it, the same
  boundary already applied to assessment-authoring routes.
- **Frontend** (`frontend/src/features/curriculum/KnowledgeBrowser.tsx`'s new `ExplainPanel`,
  rendered on the existing Concept detail page): a free-text question box, calling
  `POST /api/v1/ai/explain` through the Next.js proxy (new allow-list entry, POST-only, admin
  route excluded). Copy explicitly states AI explanations are a learning aid, never an official
  grade, assessment answer, or measure of mastery (AGENTS.md §17/§13-14 invariants extended to
  this new surface). Sources are only ever shown for a `GROUNDED` response.
**Real bugs caught and fixed during live verification (not hidden — AGENTS.md §75/§76):**
1. The first migration attempt put `CREATE SCHEMA IF NOT EXISTS ai_schema` inside the migration
   file itself. On the real deployment this failed with `permission denied for database` —
   `ai_service_db_user` deliberately has no database-level `CREATE` privilege (every service
   role is scoped the same way), so even an `IF NOT EXISTS` no-op still requires a privilege
   check Postgres performs before the existence check. Fixed by moving schema creation to
   `infra/postgres/provision-service-users.sql` (which already runs as the administrator) for
   production, and to the test fixture's own admin bootstrap step for the disposable
   Testcontainers database.
2. The connection string's `options=-c search_path=ai_schema` was built by naive string
   interpolation, which libpq parses as two separate (and the second, invalid) keyword/value
   pairs because the value itself contains a space. Fixed with `psycopg.conninfo.make_conninfo`,
   which quotes correctly.
3. `register_vector_async`'s automatic type-name lookup for `vector` failed once search_path
   was fixed to `ai_schema` only, because the extension lives in `public` and unqualified type
   resolution depends on search_path too. Fixed by widening to `search_path=ai_schema,public` —
   `ai_service_db_user` still has no grant on anything in `public` beyond that bare type
   visibility.
4. Passing a plain Python `list[float]` as a query parameter for a `vector` column silently
   bound as a `double precision[]` array (psycopg's default list adapter), causing
   `UndefinedFunction: operator does not exist: vector <=> double precision[]`. Fixed by wrapping
   every vector parameter in `pgvector.Vector(...)` (both in `indexing.py`'s upsert and
   `retrieval.py`'s similarity query) — and by bumping the pinned `pgvector` dependency from
   0.3.6 (a namespace package with no `Vector` class at all) to 0.5.1.
5. The Kafka consumer task silently died on its very first real message with no log output at
   all, because (a) this service's `logging.basicConfig` was never called anywhere, so every
   `logger.info`/`.exception` call was dropped by the root logger's default WARNING level, and
   (b) the background `asyncio.create_task(self._run())`'s exception was never retrieved,
   so nothing surfaced it. Fixed by adding `logging.basicConfig(level=logging.INFO)` and
   wrapping the consumer loop in its own try/except that logs any loop-ending exception loudly.
   Once visible, the real underlying error was `aiokafka.errors.UnsupportedCodecError: Libraries
   for lz4 compression codec not found` — this platform's Kafka producers batch-compress with
   lz4 by default, and `aiokafka`'s codec support depends on the `cramjam` package, not the
   unrelated `lz4` PyPI package (confirmed by reading `aiokafka/codec.py` directly). Fixed by
   adding `cramjam==2.9.1` to `requirements.txt`. Without this fix, the consumer would have
   joined its group and shown a healthy container indefinitely while silently never indexing a
   single real event — exactly the kind of invented-completion failure AGENTS.md §76 exists to
   prevent, caught here only because live verification was pushed through to a real Kafka
   message rather than stopping at "the container is healthy."
**Verification:** ai-service: 46/46 pytest tests (new: chunking, provider adapter with a mocked
SDK, indexing/retrieval/explain/kafka-consumer integration tests against a real disposable
`pgvector/pgvector:pg16` Testcontainers database, route-wiring tests for `/explain` and
`/admin/reindex`) — run inside a disposable container since this host has no Python installed;
getting Testcontainers working from inside that wrapper container itself required
`TESTCONTAINERS_HOST_OVERRIDE`/disabling Ryuk, a local sandboxing detail that does not apply to
the plain `ubuntu-latest` CI runner. api-gateway: 41/41 (one new test confirming the
`/api/v1/ai/**` route). Frontend: `npm run typecheck`/`lint`/`build` clean (same pre-existing
Next.js security-advisory nudge as CHG-030, RISK-021, unrelated to this work).
**Live end-to-end, against the real deployed stack (not just Testcontainers):** switched the
live Postgres container to the pgvector image with zero data loss (confirmed row counts
unchanged before/after); reran provisioning and confirmed `ai_schema`/`ai_service_db_user`/the
`vector` extension all exist; deployed the real `ai-service` and watched it genuinely consume
two real `ConceptPublished` events and one real `ResourcePublished` event left over from
CHG-032's live verification, correctly indexing the two concepts as `PENDING` (no API key
configured) and correctly skipping the resource (no uploaded content yet) — then published a
brand-new concept through the real Gateway and watched it get indexed live, end to end, within
seconds. Confirmed `POST /api/v1/ai/explain` through the real Gateway returns the honest
`INSUFFICIENT_CONTEXT`/"temporarily unavailable" response with no `OPENAI_API_KEY` configured —
proving ADR 0004's graceful degradation reaches the real deployed service, not just a unit test.
Provisioned a real `AI:REINDEX` permission through the Authentication admin API (mirroring
`CURRICULUM:CREATE`) and confirmed the admin re-index endpoint works and re-indexing the same
concept twice still leaves exactly one chunk row (no duplicate). Playwright (desktop + mobile
Chromium): new `tests/phase-05-explain.spec.ts` drives a real learner through the real "Ask AI
to explain" panel on a real concept page and confirms the same honest degraded response appears
in the browser, plus proxy auth/origin/admin-route-exclusion checks (4/4 passing). The full
existing Playwright suite (14/14, Phases 1-5) was rerun once on chromium since the shared proxy
route file changed again — no regression.
**What remains genuinely unverified, honestly:** the actual outbound call to OpenAI's API
(embeddings and chat completion) has not been exercised against a real key, since none is
configured in this environment (correctly, per ADR 0004 — no key was fabricated or requested
out of scope). The `OpenAIProvider` adapter itself is unit-tested against a mocked SDK client
(`test_providers.py`), and every consumer of a provider (`indexing`/`retrieval`/`explain`) is
integration-tested with a real, deterministic `FakeProvider` exercising the exact same code
paths a real provider would. This is the intended graceful-degradation boundary, not a gap
being hidden (AGENTS.md §57/§75).
**Boundary:** Phase 5's roadmap §67 initial capability set beyond Explain (Simplify, Example,
Hint, Ask About Resource) remains unbuilt, as do Learner Explanation Analysis, Practice
Generation, AI conversation storage/retention, and any Virtual Laboratory AI integration. This
is the first genuinely working, live-verified, end-to-end AI capability on this platform.

## CHG-035 - Explain modes (Simplify/Example) and Ask About Resource (Phase 5, roadmap §67)

**Date:** 2026-10-23. **Status:** VERIFIED. **Authority:** AGENTS.md §100 automatic progression
following CHG-034's verified Explain capability; roadmap §67's initial capability set (Explain,
Simplify, Example, Hint, Ask About Resource). Hint is deliberately excluded from this increment
(see Boundary) — this closes the remaining low-risk items that reuse the existing Explain
pipeline almost unchanged, not the full roadmap §67 set.
**Scope:** Extend the existing `/api/v1/ai/explain` capability (CHG-034) with a `mode` parameter
(`EXPLAIN`/`SIMPLIFY`/`EXAMPLE`, default `EXPLAIN`), and surface the existing `resourceId`
parameter — already accepted by the endpoint since CHG-034 but never exposed in the UI — as
"Ask About Resource" on the Reader page. No new service, schema, Kafka event, dependency, or
authorization change; this is additive surface over an already-verified capability.
**Judgment call flagged for confirmation:** `docs/platform/11-ai-rag-architecture.md` §41 names
the mode vocabulary as EXPLAIN/SIMPLIFY/EXAMPLE/HINT/..., but §150's own example response
envelope shows `"mode": "EXPLANATION"` instead — a minor internal inconsistency between the two
sections of the same document. §41 is treated as authoritative here since it is the only place
modes are actually enumerated as a vocabulary; §150's envelope shape (`interactionId`/`mode`/
`response`/`groundingStatus`/`sources`) is otherwise followed exactly, unchanged from CHG-034.
If a different mode string is preferred, this can be changed before any real learner traffic
depends on it — no production data exists yet.
**Backend (`ai-service`):**
- `app/explain.py`: `explain()` gains a `mode: str = "EXPLAIN"` keyword parameter. An
  unrecognised mode value falls back to `EXPLAIN` rather than erroring (a malformed or
  future-client mode string degrades safely, consistent with AGENTS.md §76's "never crash on an
  unexpected client input" posture elsewhere in this service). `_MODE_INSTRUCTIONS` adds a
  mode-specific instruction string appended to the existing base system prompt: SIMPLIFY
  instructs the model to preserve meaning exactly while using simpler language (architecture doc
  §43 — simplification must never introduce false information); EXAMPLE instructs the model to
  give one concrete example built only from the retrieved source material, clearly marked as an
  example rather than additional authoritative content (§44). The degraded path (no provider, no
  retrieved source, retrieval/generation failure) echoes the requested (or EXPLAIN-fallback) mode
  in every case — a caller can always tell which mode it asked for, even in a degraded response.
- `app/main.py`: `ExplainRequest.mode: str = "EXPLAIN"` added to the request body; the route
  passes `mode=request.mode` through to `run_explain` unchanged otherwise.
- No change to retrieval, indexing, the Kafka consumer, or the admin re-index route — Simplify
  and Example reuse the exact same grounding/retrieval/prompt-injection-defense pipeline Explain
  already had, with only the system-prompt instruction and echoed mode value differing.
**"Ask About Resource":** required no new backend work — `/api/v1/ai/explain` already accepted
an optional `resourceId` since CHG-034, scoped by `retrieval.py`'s existing `resource_id` filter.
The only missing piece was a frontend surface:
- `frontend/src/features/ai/Explain.tsx` (new): the `ExplainPanel` component extracted out of
  `KnowledgeBrowser.tsx` into its own shared module (previously defined inline and duplicated
  there only), now accepting `conceptId?: string` or `resourceId?: string` and adding a mode
  `<select>` (Explain / Explain more simply / Give an example) above the existing question field.
- `frontend/src/features/curriculum/KnowledgeBrowser.tsx`: removed the duplicate inline panel,
  now imports the shared `ExplainPanel`. No behavioural change for the Concept page.
- `frontend/src/features/library/Reader.tsx`: added `<ExplainPanel resourceId={id} />` to the
  existing reading page, directly reusing the same capability scoped by the resource currently
  open rather than a concept — this is "Ask About Resource" (roadmap §67), not a new capability.
- `frontend/src/app/api/platform/[...path]/route.ts`: no change required — the `ai/explain`
  allow-list entry added in CHG-034 already covers both call shapes; `admin/reindex` remains
  deliberately excluded.
**Verification:**
- `ai-service`: 50/50 pytest (4 new tests in `test_explain_integration.py` covering SIMPLIFY,
  EXAMPLE, unrecognised-mode-fallback, and degraded-response-mode-echo; `test_main.py`'s route
  test updated to assert a SIMPLIFY round-trip through the HTTP layer) — run inside a disposable
  container against a real `pgvector/pgvector:pg16` Testcontainers database, same local-sandboxing
  detail as CHG-034 (`TESTCONTAINERS_HOST_OVERRIDE`/Ryuk disabled; does not apply to CI).
- Frontend: `npm run typecheck`/`lint` clean; `npm run build` succeeded (same pre-existing
  Next.js security-advisory nudge as RISK-021, unrelated to this work, succeeded on retry).
- `docker compose build ai-service frontend` succeeded; both images redeployed
  (`docker compose up -d ai-service frontend`) and confirmed healthy.
**Live end-to-end, against the real redeployed stack:** authenticated through the real
Gateway/Authentication OTP flow (super-admin test account). Called `POST /api/v1/ai/explain`
through the real Gateway with `mode: "SIMPLIFY"`, `mode: "EXAMPLE"`, and an unrecognised
`mode: "BOGUS"` — all three correctly echoed the expected mode (`SIMPLIFY`, `EXAMPLE`,
`EXPLAIN` respectively) in the real honest `INSUFFICIENT_CONTEXT`/"temporarily unavailable"
degraded response (no `OPENAI_API_KEY` configured in this environment, per ADR 0004 — proving
the mode plumbing reaches the real deployed service, not just a unit test). Playwright (desktop
+ mobile Chromium) against the live stack: extended `tests/phase-05-explain.spec.ts` with two
new tests — selecting Simplify then Example in the real browser UI and confirming the live
network request's returned `mode` field matches each selection in turn; and navigating to a
real `/reader/{resourceId}` page, confirming the "Ask AI to explain" panel renders there, and
confirming the outgoing request body is scoped by `resourceId` with no `conceptId` present. All
8 tests (4 scenarios × desktop/mobile) passed, 0 failures.
**Boundary:** Hint (architecture doc §45-46/§146) is deliberately deferred — it has a genuinely
different staged/stateful interaction model (a learner receives increasingly specific hints
across multiple turns on the same question, not a single stateless request/response like
Explain/Simplify/Example) and warrants its own increment rather than being forced into this
same turn. Learner Explanation Analysis, Practice Generation Assistance, AI conversation
storage/retention, and any Virtual Laboratory AI integration also remain unbuilt.

## CHG-036 - Hint mode with server-tracked, per-question progression (Phase 5, SR-AI-002)

**Date:** 2026-10-26. **Status:** VERIFIED (local stack). **Authority:** the project
owner's explicit design directive (client-echoed interaction ID); architecture doc §45-47;
roadmap §67; AGENTS.md §100.
**Decision (owner-directed):** Hint progression is tracked per `interactionId`, one learner and
one question, never per learner+concept, so several questions about one concept cannot share
progression. The first request omits `interactionId` and creates an interaction; the client
echoes the returned id to advance it. The server alone decides the next level; no client-supplied
level exists, so levels cannot be skipped. Lifecycle ACTIVE / COMPLETED / EXPIRED. A lost id
means a new interaction, never progression inferred from the concept.
**Scope:** `0002_hint_interactions.sql` (`hint_interactions`: interaction_id, learner_id,
question_id, concept_id, resource_id, attempt_id, current_hint_level, max_hint_level, status,
timestamps; only the counter is stored, never hint wording or history, so this is not a general
conversation framework). `app/hint.py`, `POST /api/v1/ai/hint` (authenticated), `AI_HINT_MAX_LEVEL`
(default 3). `app/grounding.py` extracts the base prompt and source-delimiting from Explain so
Explain and Hint share one prompt-injection defence. Frontend: "Give me a hint" / "Next hint" in
the shared `ExplainPanel`; proxy allow-list gains `POST ai/hint` only.
**Security:** the interaction is looked up by id AND authenticated learner id; another learner's
id and an unknown id are indistinguishable (404); a malformed id is 404 before any query. Advance
is a compare-and-set (`WHERE status='ACTIVE' AND current_hint_level = <read level>`), so
concurrent requests cannot skip or double-spend a level. `question_id` defaults to a SHA-256 of
the question rather than storing its text.
**Judgment calls to confirm:** (1) A hint that fails (no key, no approved source, retrieval or
generation error) does not spend a level; the response keeps the current level, so a degraded
first call returns `hintLevel` 0 (no hint delivered yet) with a usable `interactionId`, not the
directive's literal 1. (2) Once COMPLETED/EXPIRED, further requests return an "exhausted"
message with the unchanged level and make no model call. (3) EXPIRED exists in the schema but
nothing sets it automatically; no expiry requirement exists. (4) Only the level number, not prior
hint wording, reaches the model, so "more specific than an earlier hint" relies on the instruction.
(5) Default maximum of 3 is mine; the architecture doc names no number.
**Verification:** ai-service 65/65 (11 Hint integration tests on a real pgvector Testcontainers
database: progression 1-2-3 to COMPLETED, exhausted state with no model call, cross-learner
denial, unknown id, per-question isolation, hashed question id, and no level spent on no
provider / no source / failed generation / failed retrieval; plus route tests). Frontend
typecheck/lint clean. **Live, real stack:** migration 0002 applied under the restricted
`ai_service_db_user`; through the Gateway: first call issues an id with level 0 (no provider), a
client-sent `hintLevel` is ignored, unknown and malformed ids give 404, no token gives 401; the
stored row is owned by the caller with a 64-char hashed question id. Playwright desktop+mobile
12/12 (`phase-05-explain.spec.ts`), including a two-learner test proving another learner's
interaction id is indistinguishable from an unknown one (identical 404 body) while the owner can
still use it. **Not verified:** hint progression 1-2-3 with a real model (no OPENAI_API_KEY; only
integration tests with a fake provider; RISK-022 applies).
**Implementation Status:** VERIFIED for SR-AI-002 within those limits.

## CHG-037 - Learner Explanation Analysis (Phase 5, SR-AI-008)

**Date:** 2026-10-26. **Status:** VERIFIED (local stack), evidence publication deferred.
**Authority:** SR-AI-008; architecture doc §48-52; API design §23 (`POST /api/v1/ai/analyse-explanation`);
AGENTS.md §13/§14/§17 (AI analysis is potential evidence, never a mastery decision); §100.
**Scope:** `app/analysis.py`, `POST /api/v1/ai/analyse-explanation` (authenticated; `conceptId`
required, explanation 1-4000 chars), a "Explain it in your own words" panel on the Concept page
(`ExplainInYourWords.tsx`), proxy allow-list entry for that one POST route. Retrieval is scoped to
the concept's approved sources; the model must return only three string lists (accurate /
possibleIssues / missing). Output is parsed strictly: anything else is discarded and the response
degrades, so free-form praise or grades from the model never reach the learner. The learner's text
is wrapped in `<learner_explanation>` tags and treated as untrusted content. The learner's text
is echoed back separately from the AI interpretation (§52) and is NOT stored or logged (a test
confirms it appears in no `ai_schema` table).
**Boundary / judgment calls to confirm:** (1) No `LearnerExplanationAnalysed` event is published.
§51 says the service "may" publish; doing so needs a Python transactional outbox in ai-service and
a Learner Progress consumer, plus a decision on how explanation analysis counts as evidence, so it
is deliberately a separate increment. Nothing here writes to or calls Learner Progress (SR-AI-009).
(2) Because nothing is stored, there is no persisted "analysis reference" yet; `interactionId` is
returned but not retained. (3) `conceptId` is required rather than optional, since the spec frames
analysis per concept.
**Verification:** ai-service 74/74; frontend typecheck/lint clean; live Gateway checks and
Playwright 14/14 (see evidence register). Real-model analysis quality is unverified (no
OPENAI_API_KEY; RISK-022).

## CHG-038 - Guided Reasoning (Phase 5, SR-AI-003)

**Date:** 2026-10-26. **Status:** VERIFIED (local stack); full-suite result in the evidence register.
**Authority:** SR-AI-003; architecture doc §46-47; AGENTS.md §13/§17, §100.
**Scope:** `app/guided.py`, `POST /api/v1/ai/guided-reasoning` (authenticated; question 1-2000
chars, optional attempt up to 4000, optional concept/resource scope), a "Guide me step by step"
button and optional "Your attempt so far" field in the shared `ExplainPanel`, and a proxy
allow-list entry for that one POST route. Each call returns ONE guiding step grounded in approved
sources; the instruction forbids stating the final answer, completing the work, or grading.
**Design choice to confirm:** stateless. The client re-sends the learner's latest attempt each turn,
which keeps the learner's reasoning out of storage and logs (AGENTS.md §46/§90) and avoids a second
session model beside Hint's. The trade-off is no server-side memory of earlier turns, so each step
is based only on the attempt supplied. A stateful variant would need a retention decision.
**Verification:** ai-service 6 new tests (grounded, final-answer prohibition and attempt
delimiting asserted in the prompt, blank attempt omitted, no source = no model call, provider
failures degrade, attempt not stored) plus route test: 21/21 on the run covering them; live Gateway:
200 honest degraded body, empty question 422, no token 401 (a 503 seen immediately after redeploy
resolved once Eureka registration settled; not a defect); frontend typecheck/lint clean. Real-model
guidance quality unverified (no key; RISK-022).

## CHG-039 - Practice Generation, temporary drafts only (Phase 5, SR-AI-010)

**Date:** 2026-10-26. **Status:** VERIFIED (local stack): ai-service 101/101, live Gateway checks, Playwright 42/42 (see evidence register). Real-model output unverified (RISK-022).
**Authority:** SR-AI-010; architecture doc §53-55; AGENTS.md §15/§17 (AI never owns grades or
official assessment content), §100.
**Scope:** `app/practice.py`, `POST /api/v1/ai/generate-practice` (authenticated; `conceptId`
required, count 1-5, optional type from MULTIPLE_CHOICE / SHORT_ANSWER / NUMERIC / WORKED_PROBLEM /
CONCEPT_QUESTION), an "AI practice ideas" panel on the Concept page, proxy allow-list entry for that
one POST route. This is only §54's first case: temporary, session-scoped drafts. Responses are
labelled `origin: AI_GENERATED_DRAFT`, grounded in the concept's approved sources, strictly parsed
(malformed or answer-bearing output is rejected or stripped; unknown fields such as `answer` never
pass through), not stored, and carry no answer key. Nothing is marked.
**Deliberately NOT built (needs owner decision):** promotion into the Assessment question bank
(§54-55's Generated Draft -> Review -> Approved -> Published path), any persistence or reuse of
generated items, and any AI marking of learner answers. Promotion would need a human-review
workflow owned by Assessment; it is out of scope, not silently skipped.
**Judgment calls to confirm:** (1) No answer key at all, so multiple-choice items can't be
self-checked from this feature; chosen to keep AI out of correctness authority. If self-check is
wanted, the options are an Assessment-owned reviewed answer or an explicitly "unverified" AI key.
(2) The 5-item cap and the five types follow §53's list. (3) The generation id is returned but not
retained.

## CHG-040 - organisation-service and Coaching Relationships (Phase 6 slice 1, SR-ORG-005/006/007)

**Date:** 2026-10-26. **Status:** IMPLEMENTED; live results in the evidence register.
**Authority:** roadmap 76-85; SR-ORG-005/006/007; architecture docs 06 sections 19-31, 08 sections
12-14, 10 sections 17-18/49-50; AGENTS.md section 12 (Organisation owns Coaching Relationship and
Relationship Scope), sections 86/88, 100. A new service is documented architecture, not a
boundary change.
**Scope:** new `organisation-service` (Spring Boot, port 8087, `organisation_schema`, role
`organisation_service_db_user`), built from learning-service's reviewed infrastructure classes
(JWT, outbox, LearnerCreated projection with retry and DLT). Routes
`POST|GET /api/v1/organisations/coach-relationships`, `GET|PATCH .../{id}`, `POST .../{id}/end`.
Events `CoachRelationshipCreated` / `CoachRelationshipEnded` on new topic
`education.organisation.events` through the transactional outbox. Gateway route
`/api/v1/organisations/**`, Compose service, guarded provisioning of the new role and schema, CI
matrices, and a `/coaching` page ("Tutors" in the nav) with proxy allow-list entries limited to the
four coaching routes.
**Behaviour:** tutor (needs the new `COACHING:CREATE` authority) proposes a subject-scoped
relationship; it is PENDING and publishes nothing. Only the learner can accept (ACTIVE, start date =
accept date, `CoachRelationshipCreated`) or decline. Either party can end; ending an ACTIVE one
publishes `CoachRelationshipEnded`. A scheduler ends ACTIVE relationships whose `endDate` elapsed
(reason EXPIRED, with an explicit event). Non-parties get 404 for get/patch/end, so an authority
never implies access to someone else's relationship. One live relationship per learner, tutor and
subject. Tutor identity comes only from the token; body fields for tutor, status or start date are
rejected.
**Decisions needing owner confirmation:** (1) activation policy (propose, learner-accept) chosen as
the most restrictive documented option; security doc section 49 leaves it to product policy.
(2) How a tutor discovers a learner is unsolved: the id is shared out of band; no search. A
learner-issued invite code may be better. (3) `CoachRelationshipCreated` fires on acceptance, not
on proposal. (4) `COACHING:CREATE` is an admin-granted authority, not self-service.
**Explicit non-goals / what this does NOT deliver:** no consumer enforces the relationship yet.
Learning and Learner Progress do not consume these events, so a tutor currently cannot see any
learner data and nothing is revoked downstream (roadmap section 83, slice 2). Concept / programme
scope, per-relationship permissions, guardian confirmation, organisations, memberships and school
structure are not built. `subjectId` is a logical id and is not verified against Knowledge.

## CHG-041 - Access projection and relationship-scoped tutor progress (Phase 6 slice 2, SR-ORG-006/007)

**Date:** 2026-10-26. **Status:** VERIFIED (local stack); see limits below.
**Authority:** roadmap sections 82-83; SR-ORG-006/007; security doc sections 17-18/49-50;
AGENTS.md sections 26-29 (no cross-schema SQL, event-driven projections), 85/86 (default deny,
role is not relationship), 100.
**Scope:** `learner-progress-service` gains two local projections (Flyway V4): `coaching_access`
(from `CoachRelationshipCreated` / `CoachRelationshipEnded`) and `concept_subjects` (from the real
`ConceptPublished` events, whose payload carries `subjectId`). A tutor reads
`GET /api/v1/progress/learners/{learnerId}/concepts` and receives concept progress only for concepts
whose subject is covered by an ACTIVE, unexpired relationship with that learner. New consumers use
their own container factory, bounded retry and a per-topic dead-letter (`<topic>.dlt`; new topic
`education.organisation.events.dlt`). The Tutors page gains "View progress". organisation-service
now labels each relationship `viewerRole` (TUTOR / LEARNER) so the UI never infers identity from a
learner profile (a tutor with no profile previously saw nothing, found by the end-to-end test).
**Security properties (all tested):** no relationship, an unknown learner and a different tutor's
learner all return the same 404; an elevated role or authority without a relationship sees nothing;
a Mathematics relationship never reveals a concept in another subject; a concept with no known
subject is denied; Ended is final (a duplicate or late Created cannot resurrect access, and an
Ended that arrives first still blocks a later Created); an elapsed `endDate` denies at read time even
if the revocation event is late; events from the wrong producer, wrong version or with malformed ids
are rejected without changing access; pagination is bounded.
**Verification:** learner-progress-service 61/61 (13 new, 0 Checkstyle violations);
organisation-service 26/26; real-stack Playwright `phase-06-scoped-progress` 2/2 and
`phase-06-coaching` 4/4 (desktop+mobile): a real published concept, real practice evidence
producing `SECURE` progress, a tutor with an out-of-scope relationship (200, empty), then an
in-scope one (sees the concept by name), then revocation (concept gone), then the last
relationship ended (404). Flyway V4 applied under the restricted role; the consumer subscribed to
all four topics.
**Limits (do not read this as more than it is):** (1) The only tutor-visible data is concept
progress; no Learning activity, assessment, evidence or recommendation view exists for tutors
(roadmap "Assign Learning" and "Create Assessment" are not built). (2) Concepts that were seeded
rather than published through Knowledge have no `ConceptPublished` event, so they are invisible to
every tutor (default deny): the seeded linear-equations concept cannot be shared until Knowledge can
backfill publication facts, an open follow-up. (3) The end-to-end test seeds only the practice
content (as the platform's own dev seeding does); no projection is seeded. (4) RISK-023: assessment
results carry no concept id and so cannot appear in this view. (5) "Security-sensitive consumer lag
is monitored" (SR-ORG-007) has failure counters but no alert or lag dashboard.

## CHG-042 - Knowledge publication-fact backfill for seeded concepts (Phase 6 slice 3)

**Date:** 2026-10-27. **Status:** VERIFIED (local stack).
**Authority:** closes the limit recorded in CHG-041 (seeded concepts invisible to every tutor);
architecture doc 09 (Knowledge owns publication facts); AGENTS.md sections 26-29, 36 (outbox), 100.
Precedent: ai-service admin reindex (CHG-034) and the learner-service historical backfill (CHG-015).
**Why:** the curated starter curriculum is loaded by the demo seeder and, by CHG-032's design,
emits no `ConceptPublished` facts. Consumers that derive state from events (Learner Progress'
concept-to-subject map, the AI index) therefore never knew about those concepts, and
relationship-scoped access failed closed for them.
**Change:** `POST /api/v1/curriculum/admin/backfill-publication-facts` (new authority
`CURRICULUM:BACKFILL`, granted to no standing role and distinct from `CURRICULUM:CREATE`). In one
transaction, serialised by an advisory lock, it writes `ConceptPublished` through the existing
outbox for each PUBLISHED concept with no prior `ConceptPublished` row, at most 500 per call; it
returns `{emitted: n}` and is repeated until 0. Idempotent: a second run emits nothing. It never
touches DRAFT concepts or concepts that were published normally. The demo seeder itself is
unchanged and is still not the trigger of publication facts; this is an explicit operator action.
**Verification:** knowledge-service 60/60 (3 new: authority gate incl. CURRICULUM:CREATE and
LIBRARY:CREATE being insufficient, exactly one fact per missing published concept and none for
drafts, second run emits zero and a normally-published concept is never duplicated). Real stack:
the end-to-end test ran the backfill through the real admin API with an operator account, then a
learner completed the real seeded practice set and a Mathematics-scoped tutor saw
"Solving linear equations" progress (desktop+mobile 4/4 with the earlier scenario). Afterwards
24 of 24 published concepts had a publication fact, the outbox had 0 unpublished rows, Learner
Progress held 24 concept-subject rows, and ai-service held 24 CONCEPT chunks.
**Side effect to be aware of:** the AI service now indexes the seeded concepts too (as PENDING
here, since no embedding key is configured); they become retrievable once a real provider runs.
**Not covered:** resources get no equivalent backfill (`ResourcePublished` for seeded library
items), so the AI service still does not index seeded resources; the backfill is concepts only.

## CHG-043 - Align coaching events with the documented contract (correction to CHG-040/041)

**Date:** 2026-10-27 (verified 2026-10-30). **Status:** VERIFIED (local stack).
**What was wrong:** `docs/platform/09-event-driven-architecture-kafka-contracts.md` section 67
defines `CoachRelationshipCreated` (`coachRelationshipId`, `learnerId`, `coachUserId`,
`organisationId`, `subjectId`, `status`, `startsAt`, `endsAt`) and `CoachRelationshipEnded`
(`coachRelationshipId`, `learnerId`, `coachUserId`, `endedAt`). CHG-040 published a different shape
(`relationshipId`, `tutorUserId`, a nested `scope.subjectId`, `startDate`/`endDate`) without
recording a deviation, and CHG-041's consumer was written against it. That was an unrecorded
departure from a documented contract (AGENTS.md section 77), found on re-reading the document while
planning the next slice.
**Fix:** the producer now emits the documented names; `organisationId` is present and null (a
coaching relationship needs no organisation), `startsAt` is the acceptance instant, `endsAt` is the
end date at 00:00 UTC (null if none). `CoachRelationshipEnded` additionally carries `subjectId` and
`reason`; these are additive and the version stays 1, because the projection must be able to revoke
even if it has not yet seen the Created fact. The consumer reads the documented names. There is no
compatibility shim: the old shape existed for one day, only in this local environment, and only
this repository's own consumer ever read it. Old-shape records already on the local topic sit
behind committed offsets and are not re-read.
**Not changed:** the HTTP response fields (`relationshipId`, `tutorUserId`) are the service's own
API, which the API document lists only as conceptual endpoints.
**Audit of the other events authored this session** against the same document: `ConceptPublished`
and `ResourcePublished` (CHG-032/042) already carried every documented field but omitted the
documented `status: "PUBLISHED"`; it is now added in all three emitters (publish concept, publish
resource, backfill). Extra fields (`parentConceptId`, `accessClassification`, `version`) remain as
additive. No other event shape from this session deviated.
**Verification (CHG-043):** organisation-service 26/26 and learner-progress-service 61/61 (both 0
Checkstyle violations) with tests asserting the documented field names, the null `organisationId`,
and that no old field names remain; knowledge-service 60/60 with the `status` field. All three
images rebuilt (exit-code checked, fresh timestamps) and redeployed. Real stack: `phase-06-coaching`
and `phase-06-scoped-progress` 8/8 desktop+mobile, and the newest events read back off
`education.organisation.events` show exactly the documented fields.

## CHG-044 - Organisations and memberships (Phase 6 slice 4, SR-ORG-001/002/003)

**Date:** 2026-10-30. **Status:** VERIFIED (local stack): organisation-service 37/37, live events and migration, Playwright 8/8 targeted and 54/54 full suite.
**Authority:** SR-ORG-001/002/003; docs/platform/07 sections 21-24 (entity fields and the
documented membership lifecycle), 08 sections 12-13 (API), 09 section 66 (event contracts);
AGENTS.md sections 8-11 (learner independence), 86/88 (relationship over role), 100.
**Scope (organisation-service, Flyway V3):** `organisations` (four documented types) and
`memberships` (user id always; learner id for LEARNER memberships; documented states, of which
INVITED, ACTIVE and ENDED are produced). Routes: `GET|POST /api/v1/organisations`,
`GET /{id}`, `GET|POST /{id}/memberships`, `GET|PATCH /{id}/memberships/{mid}`,
`POST /{id}/memberships/{mid}/end`. Events `OrganisationCreated`, `MembershipCreated`,
`MembershipEnded` with the documented fields (`MembershipEnded` adds `userId`, `membershipRole`,
`reason` additively). An `/organisations` page (nav "Organisations") with exact proxy rules.
**Rules (all tested):** creating needs `ORGANISATION:CREATE`; the creator becomes the first ACTIVE
ORG_ADMIN. Everything else needs a live membership in that organisation; non-members, even with
the creation authority, get a uniform 404. Only an ACTIVE ORG_ADMIN invites; a LEARNER invitation
names a learner id (resolved through the LearnerCreated projection), an EDUCATOR / ORG_ADMIN
invitation names a user id. An invitation is INVITED and publishes nothing; only the invited person
can accept (MembershipCreated) or decline (ENDED, reason DECLINED). A member can leave
(MEMBER_LEFT) and an admin can remove (REMOVED); ending an ACTIVE membership publishes
MembershipEnded. Admins see all memberships; any other member sees only their own. The last ACTIVE
admin cannot leave or be removed (rows locked to prevent two admins removing each other).
Learner profiles are never touched: leaving keeps the learner (SR-ORG-001 test).
**Decisions to confirm (restrictive defaults):** (1) consent: every membership, including a school
enrolling a learner, requires the invited person's acceptance; guardian consent is not modelled.
(2) who may create organisations: an admin-granted authority, not self-service. (3) identity
discovery: invitations name learner / user ids shared out of band (same open question as coaching).
**Not built:** `PATCH /{id}` (rename), `suspend`, SUSPENDED / COMPLETED / PENDING transitions,
country/metadata editing, organisation deactivation, school structure, educator assignment, and
any downstream consumer of these events (no service enforces organisation scope yet).

## CHG-045 - Selectable AI providers: local Ollama (default) and Google Gemini (ADR 0006)

**Date:** 2026-10-30. **Status:** VERIFIED for both providers on the local stack (see Verification).
**Authority:** explicit project-owner instructions (local Ollama with a lightweight model for a
16 GB CPU laptop; Gemini as a second, opt-in provider; Ollama default; no automatic cloud fallback
unless enabled and authorised); ADR 0006 (supersedes ADR 0004's OpenAI default, keeps its adapter).
**Code (ai-service):** `OllamaProvider` and `GeminiProvider` beside `OpenAIProvider`, chosen by
`AI_PROVIDER` through one factory; optional generation-only `GenerationFallback` (cloud only with
`AI_FALLBACK_CLOUD_AUTHORIZED=true`); interface additions `json_output`, `max_output_tokens`,
`purpose`, `embedding_model`, `health()`; migration 0003 (any-dimension embeddings), retrieval
restricted to the active model's vectors, background and admin re-embedding; `/api/v1/ai/status`
reports provider, embedding model and reachability (never a key); shared answer clean-up and
end-of-prompt rules. **Elsewhere:** Gateway `aiCB` time limiter 110 s and web proxy 115 s for AI
routes only; Compose and `.env.example` settings; `ai-service/README.md` setup guide;
`scripts/verification/ai-provider-check.cjs` live check. No API contract or UI behaviour changed.
**Real defects found only by running real models (fixed and re-verified):** prompt `<source>`
markup echoed into an answer (Gemini); LaTeX/Markdown in answers (both); hints from `qwen3:1.7b`
gave the full solution 3/3 times (fixed with the rule placed last in the user message plus a
100-token cap: 0/3, measured); `gemini-2.5-flash-lite` listed but refused to new users and
`gemini-3.5-flash-lite` rejecting `thinkingBudget` (handled by the thinking-level setting); the
10 s Gateway / 20 s proxy timeouts would have cut off every real answer.
**Verification:** ai-service 143/143 (providers against mocked HTTP incl. every Gemini error class,
retry, fallback rules; model-switch and clean-up tests against real pgvector); api-gateway 42/42;
frontend typecheck/lint. Live, through the real Gateway, with
`scripts/verification/ai-provider-check.cjs`: **Gemini** all checks passed (about 2 s per answer);
**Ollama** all checks passed (2-30 s). Switching Gemini to Ollama and back re-embedded all 28
passages automatically each time. Ollama verified bound to 127.0.0.1 and reachable from the
container without exposing it.
**Limitations (measured):** `qwen3:1.7b` misjudged an informal explanation as accurate (Gemini
caught it) and gives generic guided steps; consecutive hints can repeat because only the hint
level is stored. With the platform's full Docker stack (WSL allowed 12 GB) the laptop had about
0.3 GB RAM free while both models were loaded (about 2.2 GB). See RISK-024 for cloud privacy and
the exposed key, and the README for upgrade paths (`qwen3:4b`, Gemini).
**Machine changes made with the owner's instruction:** Ollama 0.40.13 installed per-user via
winget (hash verified); models `qwen3:1.7b` (1.4 GB) and `nomic-embed-text` (274 MB) pulled; no
persistent environment variables were changed.

## CHG-046 - School structure and teacher-scoped progress (Phase 6 slice 5, SR-ORG-004)

**Date:** 2026-10-30. **Status:** VERIFIED (local stack); see Verification.
**Authority:** SR-ORG-004; docs/platform/08 section 14 (school structure API), 09 section 66
(`LearnerEnrolled`, `EducatorAssigned` contracts), roadmap section 81 (teacher sees only assigned
learners/subjects); AGENTS.md sections 10-11, 26-29, 35-36, 86/88 (relationship over role), 100.
**Scope, organisation-service (Flyway V4):** `classes` (name unique per school), `enrolments`
(one live enrolment per learner per class), `educator_assignments` (one live assignment per
educator, class and subject). Routes under `/api/v1/organisations/{organisationId}`:
`GET|POST /classes`, `GET|POST /enrolments` (`?classId=` filter), `GET|POST /educator-assignments`.
Events `LearnerEnrolled` and `EducatorAssigned` with exactly the documented fields
(`academicYearId` and `streamId` are null: academic years and streams are not built).
**Scope, learner-progress-service (Flyway V5):** local projections `class_enrolments` and
`teaching_assignments`, built only from organisation-service's events. The tutor progress read
path (`GET /api/v1/progress/learners/{id}/concepts`, CHG-041) now grants the union of: ACTIVE
unexpired coaching relationships, and ACTIVE teaching assignments to a class the learner is
ACTIVELY enrolled in, each limited to that relationship's or assignment's subject. Still default
deny with a uniform 404, and still no call to or read of another service's schema.
**Scope, frontend:** a School block on `/organisations` for SCHOOL organisations: the
administrator creates classes, enrols accepted learner members and assigns accepted educators to
a subject; a teacher sees "Classes you teach" with each enrolled learner and "View progress" (the
CHG-041 component, now shared). Exact proxy rules for the three routes (GET/POST only).
**Rules (all tested):** only an ACTIVE ORG_ADMIN of a SCHOOL creates, enrols or assigns (non-member
404, non-admin 403, other organisation types 409 `NOT_A_SCHOOL`); a learner must already hold an
ACTIVE LEARNER membership and an educator an ACTIVE EDUCATOR membership (409 otherwise), so school
enrolment still rests on the learner's own consent (CHG-044 decision 1). Admins see everything;
an educator sees only the classes and enrolments they teach; a learner sees their own classes and
teachers. Ending a membership ends its enrolments (learner) or assignments (educator) in the same
transaction, and Learner Progress ends them too from `MembershipEnded`, so a learner leaving or a
teacher leaving revokes the teacher's view. An ended enrolment or assignment is never reactivated
by a redelivered event.
**Contract changes and additions (recorded deviations):**
1. Routes beyond docs 08 section 14: `POST /classes`, `GET|POST /educator-assignments` (the docs
   list classes as read-only and do not list assignment routes; SR-ORG-004 needs both).
2. Organisation facts (`OrganisationCreated`, `MembershipCreated`, `MembershipEnded`,
   `LearnerEnrolled`, `EducatorAssigned`) are now partitioned by organisation id instead of the
   aggregate id, so a `MembershipEnded` can never overtake the enrolment or assignment it revokes.
   Coaching events keep their own key. Consumers are unaffected (no key-dependent consumer logic).
3. Additive response field `mine` on assignments (true when the caller is the educator), so a
   teacher without a learner profile still sees their classes, mirroring coaching's `viewerRole`.
4. No explicit unenrol / unassign route or event yet: enrolments and assignments end only through
   membership ending. Recorded as a known gap, not a silent behaviour.
**Not built:** academic years, streams, subject offerings, class archiving, unenrol / unassign,
moving a learner between classes, bulk enrolment, guardian consent, organisation-scoped access in
Learning or Assessment (only Learner Progress applies teaching scope).
**Verification:** organisation-service 43/43 (6 school tests incl. ownership, consent preconditions,
visibility, documented payloads, membership-end cascade); learner-progress-service 69/69 (8 new
teacher-access tests: taught subject only, other class 404, learner leaving 404, teacher leaving
404, no reactivation on redelivery, union with coaching, another learner's enrolment grants
nothing, malformed / wrong-producer events rejected); 0 Checkstyle violations in both. Live:
Flyway V4 and V5 applied by the deployed services; outbox rows for `LearnerEnrolled`,
`EducatorAssigned` and `MembershipEnded` all PUBLISHED and keyed by organisation id;
`phase-06-school` Playwright 4/4 desktop+mobile (admin UI builds the class, enrols and assigns;
the teacher's API and UI show the learner's real practice-derived progress; a Mathematics teacher
of another class gets 404; a teacher cannot create classes (403); the learner leaving revokes
access while their own progress remains).

## CHG-047 - Educator-assigned learning and the documented educator permissions (Phase 6 slice 6, SR-LNG-004/005)

**Date:** 2026-10-31. **Status:** VERIFIED (local stack); see the evidence register (Phase 6 slice 6).
**Authority:** SR-LNG-004/005; roadmap 81-83 ("Assign Learning"; Learning consumes the relationship
events); docs/platform/08 sections 51-52 (`POST /learning/activities`, validated against Learning's
own projections, no Organisation call); 09 (`LearningActivityAssigned` contract; "Learning Service
may maintain coach_relationship_projection, teacher_assignment_projection"); 10 sections 13-17 and
156 (permission AND relationship AND scope; `LEARNING:ASSIGN`, `PROGRESS:VIEW`); AGENTS.md 14-17
(activity is not evidence or mastery), 26-29, 35-36, 86-88, 100.
**Scope, learning-service (Flyway V9):** projections `coach_relationship_projection`,
`class_enrolment_projection`, `teacher_assignment_projection`, `concept_subject_projection`, fed by a
new consumer of `education.organisation.events` and `education.knowledge.events` (version 1,
expected producer, strict ids; invalid facts dead-lettered to `<topic>.dlt`; idempotent; an ended
relationship or enrolment is never reactivated). `learning_activities` gains `organisation_id`,
`coach_relationship_id`, `assigned_by_user_id` and the type `PRACTICE`, with a database check that
an independent activity has no context and is never PRACTICE, and an assigned one has a concept and
exactly one context. `POST /api/v1/learning/activities` with `learnerId` + `conceptId` + exactly one
of `organisationId` / `coachRelationshipId` assigns: requires `LEARNING:ASSIGN` (403), then the
context must authorise this caller for this learner AND the concept's subject (uniform 404
otherwise, including unknown concepts). The activity belongs to the learner, who starts and
completes it as any other; it publishes the documented `LearningActivityAssigned`. New
`GET /api/v1/learning/activities/assigned` (`LEARNING:ASSIGN`) lists the caller's assignments only
while the context still authorises them. Responses gain an additive `assignment` object.
**Scope, learner-progress-service:** `GET /api/v1/progress/learners/{id}/concepts` now also requires
`PROGRESS:VIEW` (security doc 14 and 156). **Recorded deviation corrected:** CHG-041 and CHG-046
had enforced only the relationship on this route; tightening it means existing tutor / teacher
accounts must be granted `PROGRESS:VIEW` (an operational step: role -> permission, as for
`COACHING:CREATE`).
**Scope, frontend:** an "Assign learning" form (activity type, concept from the subjects taught or
coached) with the educator's assigned list, on the teacher's class view and the tutor's
relationship view; the learner's activities show "Assigned by your school / your tutor" and link
to the concept. Exact proxy rule for `GET learning/activities/assigned`.
**Rules kept:** completing an assigned activity is participation only. No evidence, mastery or
grade comes from it (Learner Progress still consumes only practice, revision and assessment
facts); an educator cannot read or change the learner's activity through the learner routes.
**Not built:** teacher "Create Assessment" (roadmap 81; assessment authoring stays behind
`ASSESSMENT:CREATE` with no organisation scope), due dates, assigning to a whole class, withdrawing
an assignment, notifications on `LearningActivityAssigned` (Phase 7).
**Known limitation:** Learning's new consumer replays topic history; coaching facts published
before CHG-043 used the old field names and are dead-lettered, so those historical (local test)
relationships exist in Learner Progress's projection but not Learning's.

## CHG-049 - Assessment marks reach concept progress (RISK-023 closed)

**Date:** 2026-11-03. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** docs/platform/09 `AssessmentMarked` contract, which already documents
`conceptResults: [{conceptId, score, maximumScore}]`; AGENTS.md 14-16 (Assessment owns the official
mark, Learner Progress owns its interpretation), 34-35. Resolved under the owner's delegation of
2026-11-03 (CHG-050), although no new design choice was needed.
**Finding:** RISK-023 was recorded as an open event-shape decision. Re-reading the contract shows
it was an **implementation omission**: Learning published `AssessmentMarked` without the
documented `conceptResults`, so marks never reached concept progress.
**Change:** learning-service adds `conceptResults` (one mark per item, grouped by each question's
`concept_id`, ordered, summing exactly to `score` / `maximumScore`) to `AssessmentMarked` and the
identical `ResultPublished` payload. Additive to version 1, so no consumer breaks. Learner Progress
keeps the attempt-level `ASSESSMENT_MARKED` evidence row and adds one concept-level row per entry,
with an id derived from (event id, concept id) so redelivery is idempotent; the whole breakdown is
validated first (each concept once, valid marks, totals equal the overall mark) and an invalid one
records nothing and is dead-lettered. Events published before this change carry no breakdown and
still record only the attempt-level row (no backfill: the historical rows are local test data).
**Remaining recorded deviations of this payload:** it uses `attemptId` where the doc example says
`submissionId`, and carries the envelope's `occurredAt` instead of a payload `markedAt`.

## CHG-050 - Pending owner decisions resolved under delegation (2026-11-03)

**Authority:** the project owner, 2026-11-03: "do everything ... you have the right to do
everything", given in reply to the list of pending owner decisions. Each decision below picks the
option most consistent with the documented architecture and AGENTS.md; any can be revisited.
1. **RISK-023 (assessment marks and concepts):** implement the documented `conceptResults`
   (CHG-049).
2. **AI explanation-analysis as progress evidence (Phase 5):** **not published as evidence.**
   AGENTS.md 17 forbids AI silently determining mastery, and analysis of a learner's explanation
   would feed concept progress directly. The analysis stays advisory, shown only to the learner.
3. **Promoting AI practice drafts into the question bank (AI doc 54-55):** allowed only as a
   human-reviewed path. An author holding `ASSESSMENT:CREATE` may save a draft as a DRAFT question
   marked with its AI origin, and must supply the answer key themselves; it reaches learners only
   through the existing publish step. Never automatic, never AI-keyed. (Implementation: next slice.)
4. **AI conversation retention:** **no conversation content is retained.** Questions, answers,
   hint and step wording, analyses and generated drafts are not stored; logs and traces carry no
   learner or model text (AGENTS.md 46, 90). The only per-learner AI record is the hint-progress
   counter (`hint_interactions`: learner, question and concept ids plus the level reached, no
   wording), kept so the server decides the next hint level. It has no automatic expiry yet, a
   recorded gap for Phase 7 data-retention work. This matches the current implementation.
5. **CHG-039 judgment calls:** confirmed: AI practice drafts carry no answer key; 1-5 items; the
   generation id is not retained.
6. **CHG-044 judgment calls:** confirmed restrictive defaults: every membership needs the invited
   person's acceptance (guardian consent not modelled); organisation creation needs the
   admin-granted `ORGANISATION:CREATE`; ids are shared out of band.
7. **RISK-024 Gemini key:** the owner will not rotate the exposed free-tier key. Accepted risk:
   the default provider is local Ollama, cloud fallback is off, and the key lives only in the
   gitignored `.env`. Rotation stays recommended (owner's Google account; not delegable).

## CHG-048 - Academic years, streams and subject offerings (Phase 6 slice 7, SR-ORG-004 complete)

**Date:** 2026-11-03. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** SR-ORG-004; FR-018, FR-020, FR-021; roadmap 78; docs/platform/06 sections 24-27,
07 sections 25-30 (entity fields; foreign keys stay in organisation_schema; `subject_id` is a
logical Curriculum reference), 08 section 14 (GET routes), 09 `LearnerEnrolled` (its documented
`academicYearId` and `streamId`); AGENTS.md 9-11, 26-27.
**Scope, organisation-service (Flyway V5):** `academic_years` (name unique per school, start and
end dates with end after start, ACTIVE / ARCHIVED), `streams` (per class, name unique per class),
`subject_offerings` (a subject for every year or one year; one live offering per subject and
year). `classes` gain an optional `academic_year_id` (a class name is now unique per school and
year, so "Senior 1" recurs each year); `enrolments` gain `academic_year_id` (from the class) and an
optional `stream_id`; `educator_assignments` record the class's year. Routes under
`/api/v1/organisations/{id}`: `GET|POST /academic-years`, `GET|POST /streams` (`?classId=`),
`GET|POST /subject-offerings`; `POST /classes` accepts `academicYearId`; `POST /enrolments` accepts
`streamId`. `LearnerEnrolled` now carries real `academicYearId` / `streamId` (null when absent).
No new events: nothing outside organisation-service needs years, streams or offerings.
**Behaviour change (tightening):** an educator may only be assigned a subject the school offers,
for every year or for the class's year (409 `SUBJECT_NOT_OFFERED`). Assignments made before this
change are untouched. The school and multi-context browser journeys now offer the subject first.
**Rules (tested):** only an ACTIVE ORG_ADMIN of a SCHOOL creates any of these (non-member 404,
non-admin 403); years and offerings are readable by any member (the school's own structure, no
personal data); streams only for classes the caller can already see; a stream must belong to the
enrolment's class; unknown or archived years are 404.
**Frontend:** "Academic years" and "Subjects offered" sections, an academic-year choice for new
classes, streams per class, a stream choice when enrolling, and only offered subjects in the
teacher-assignment form; exact proxy rules for the three new routes (GET/POST).
**Not built:** archiving years or withdrawing offerings through the API, departments, moving a
learner between streams, stream-level educator assignment.

## CHG-051 - Human-reviewed path for AI-assisted questions (CHG-050 decision 3)

**Date:** 2026-11-03. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** docs/platform/11 sections 54-55 (generated draft -> review -> approved ->
published, owned by Assessment); AGENTS.md 15 and 17 (AI never owns grades or answer keys);
CHG-050 decision 3 (owner delegation).
**Change (learning-service, Flyway V10):** `assessment_questions.origin` (`AUTHORED` default,
`AI_ASSISTED`). An author holding `ASSESSMENT:CREATE` may create a question with
`"origin": "AI_ASSISTED"` when they built it from an AI practice draft. Nothing else changes: the
author must still supply the numeric answer key and explanation (the AI drafts carry none), the
question is still DRAFT, and it reaches learners only when an author assembles and publishes an
assessment. The origin is returned to authors for review and audit and never affects marking.
**Not built:** an authoring UI (authoring remains API-only and outside the browser proxy, as
before), automatic import of drafts (generation ids are not retained, CHG-039), and AI-supplied keys.

## CHG-052 - Programmes and cohorts (Phase 6 slice 8, roadmap 79, FR-022)

**Date:** 2026-11-03. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** roadmap 79 (Programme, Cohort), FR-022 (teachers associated with classes,
programmes or subjects), FR-025, docs/platform/06 section 26 ("prevents the system from forcing
every educational organisation into a school structure"), 07 sections 31-32, 03 section 63 and
10 section 21 (a learner may be in "School A + Tutor B + Holiday Programme C" at once).
**Scope, organisation-service (Flyway V6):** `programmes` (name unique per organisation, optional
description and dates), `cohorts` (per programme), `cohort_enrolments`, `cohort_assignments`, for
**any** organisation type. Routes under `/api/v1/organisations/{id}`: `GET|POST /programmes`,
`/cohorts`, `/cohort-enrolments`, `/cohort-assignments` (no paths existed in docs/platform/08; these
mirror the school routes). Same rules as classes: admin-only management; placement needs an ACTIVE
LEARNER membership and assignment an ACTIVE EDUCATOR membership; members see only what their own
relationship justifies; ending a membership ends its cohort places or assignments. No subject
offering is required for cohorts (offerings are a school structure).
**Event contract (additive, recorded deviation):** cohort placement and assignment publish the
documented `LearnerEnrolled` / `EducatorAssigned`, keyed by organisation, with `classId` null and
additive `programmeId` + `cohortId`. Learning and Learner Progress now accept exactly one of
`classId` / `cohortId` as the teaching group (both still reject an event naming neither or both),
so scoped progress and assigned learning work for cohorts with no other change.
**Frontend:** a "Programmes" block for admins and educators of any organisation (programme,
cohorts, placing learners, assigning educators) and "Cohorts you teach" with the learner's scoped
progress and the assign-learning form; exact proxy rules for the four routes.
**Not built:** ending programmes or cohorts through the API, moving a learner between cohorts,
coaching relationships scoped to a programme (FR-025's programme scope).

## CHG-053 - Teacher-created, organisation-scoped assessments (Phase 6 slice 9, roadmap 81; ADR 0007)

**Date:** 2026-11-03. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** roadmap 81 ("Create Assessment" in the teacher workflow); ADR 0007, amending ADR
0003, accepted under the owner's delegation (CHG-050); security doc 14-16 and 156; AGENTS.md 9, 15,
61, 86-88.
**Change (learning-service, Flyway V11):** `assessment_assessments.access_policy` (`OPEN` default,
`ORGANISATION_SCOPED`) and `organisation_id`, with a check that only a scoped assessment names an
organisation. `POST /api/v1/assessments` accepts optional `accessPolicy` and `organisationId`; a
scoped one needs `ASSESSMENT:CREATE` plus an ACTIVE teaching assignment of the author in that
organisation (404 otherwise), re-checked at publish (409 `NO_TEACHING_SCOPE`). Learners: the
published list and attempt start show a scoped assessment only to a learner ACTIVELY placed in a
class or cohort the author ACTIVELY teaches there; everyone else gets the uniform 404 and never
sees it listed. `COACHING_SCOPED` and `ASSIGNMENT_REQUIRED` stay reserved and are rejected (400).
OPEN behaviour is unchanged; a user without a learner profile now sees OPEN ones only (previously
the list did not consult the caller at all).
**Not built:** an authoring UI (authoring stays Gateway-only, as for all assessment authoring),
per-learner assessment assignment, results views for teachers beyond scoped progress (marks reach
concept progress through CHG-049), and keeping access for a learner mid-attempt when the author
stops teaching there (ADR 0007 consequence).

## CHG-054 - Notification service: in-app notifications (Phase 7 slice 1, FR-139/140/141)

**Date:** 2026-11-03. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** roadmap 86-88 (notification-service; first events `LearningActivityAssigned`,
`ResultPublished`; in-app first); docs/platform/06 section 102 and rule 13 (Notification delivers,
never owns the triggering fact), 07 sections 99-102 (`notification_schema`), 08 section 25 and the
`/api/v1/notifications/**` route, 09 section 58 (a rebuild must not resend history); FR-139/140/141;
AGENTS.md 25-29, 35, 43, 46, 90. Not a new architectural decision: the service is in the
documented architecture, so no ADR.
**New service `notification-service` (port 8088, private):** built from organisation-service's
proven skeleton (JWT resource server, Eureka, Flyway, Kafka manual acknowledgement with bounded
retry and confirmed dead-lettering, restricted schema role), with no outbox (it publishes
nothing yet). Flyway V1: `learner_projections` (from `LearnerCreated`, read from the earliest offset
so every learner resolves), `notifications` (one recipient each; unique per source event;
UNREAD/READ), `notification_preferences` (per user and type; no row means on).
**Consumer:** `LearningActivityAssigned` -> "New learning assigned" ("Your tutor / Your school or
programme assigned you practice|reading|guided learning", link `/learn`); `ResultPublished` ->
"Your result is ready" ("You scored X out of Y", link `/assessments/{attemptId}`). Version 1,
producer `learning-service`, strict ids; a learner not yet projected is retried then dead-lettered
to `education.learning.events.dlt`. The learning-events group starts at the **latest** offset, so
deploying or rebuilding never turns history into notifications (event doc 58). Texts are generic:
no concept names, answers or private text.
**API (docs/platform/08 section 25):** `GET /api/v1/notifications` (own only, `unreadOnly`,
paging), `PATCH /api/v1/notifications/{id}` (only `{"status":"READ"}`; others' are 404),
`GET|PATCH /api/v1/notifications/preferences` (known types only).
**Platform wiring:** database principal and schema in `infra/postgres/provision-service-users.*`;
Compose service (private, healthchecked); the foundation Gateway already declared the
`notification-service` and `notification-service-sse` routes and `notificationCB`, so they are reused
unchanged (a route-exposure test was added; no SSE endpoint exists yet, so those paths are denied); `NOTIFICATION_DB_PASSWORD` in
`.env.example` (placeholder) and the local gitignored `.env` (random, never printed); CI build
matrix. Frontend: `/notifications` page (list, mark read, per-type settings), a "Notifications"
navigation link, exact proxy rules.
**Pre-existing defects found and fixed:** (1) CI's ephemeral `.env` generator lacked
`LEARNER_PROGRESS_DB_PASSWORD`, `AI_DB_PASSWORD` and `ORGANISATION_DB_PASSWORD`, which Compose
requires, so the CI end-to-end stack could not have started since those services were added;
all 12 required names are now generated. (2) organisation-service's learner-event metrics are
named `learning.learner.events.*` (copied from Learning); noted, not renamed here, so as not to
break any dashboard silently.
**Not built:** email or other channels (roadmap 88: later, configurable, e.g. Mailpit), delivery
attempts, templates, Authentication's `NotificationRequestedEvent` (OTP) delivery, unread counts in
the navigation, notification expiry.

## CHG-055 - Audit service: append-only accountability records (Phase 7 slice 2, FR-156/157)

**Date:** 2026-11-05. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** roadmap 89; FR-156/157; docs/platform/06 section 106, 07 sections 104-105, 08 sections
25 and 47, 14 sections 83-97; AGENTS.md 89 (audit is not logging), 46, 90. In the documented
architecture, so no ADR.
**New service `audit-service` (port 8089, private):** Flyway V1 `audit_events` with the documented
fields plus actor type, producer and category. A database trigger refuses UPDATE, DELETE and
TRUNCATE even for the service's own role (section 92); any retention procedure must be a deliberate,
separately reviewed step. It publishes nothing and has no outbox.
**Consumer (from the earliest offset, so existing history is kept, idempotent per source event):**
organisation facts (organisation, membership, enrolment, educator, coaching), `AssessmentPublished`,
`ConceptPublished`, `ResourcePublished`, and Authentication's role, status, lockout and token-reuse
facts in that service's older envelope (class-name types, version "1.0"). Each topic trusts only its
owning producer. Not every event is audited (section 85): sign-ins, practice and activity facts are
ignored. Metadata is copied from an allow-list of field names, so email, username, IP address and
names can never reach a record. Failures go to `<topic>.dlt`; `education.identity.events.dlt` is new.
**API:** `GET /api/v1/audit/events` (filters: category, eventType, targetId, organisationId; paging)
and `GET /api/v1/audit/events/{id}`, both requiring `AUDIT:VIEW`; no write route. New Gateway route
`audit-service` with its own `auditCB`. No browser proxy route or UI: audit is not a learner or
everyday surface (sections 93, 95).
**Not built:** organisation-scoped audit views for organisation admins (section 94), an audit UI,
retention, `PermissionChanged` / `RoleChanged` as named in the docs (Authentication emits
`UserRoleAssignedEvent` / `UserRoleRevokedEvent`), and actor identity on organisation facts (their
envelopes carry no `actorUserId` yet, so those records show actor type SERVICE).

## CHG-056 - Local development sign-in helper and demo accounts (no product change)

**Date:** 2026-11-05. **Status:** IMPLEMENTED. **Authority:** owner request to view the running
system. `scripts/dev/show-login-code.cjs` prints the newest sign-in code for one email by reading
the Kafka notification request, because no email channel exists yet (roadmap 88); OTP enforcement is
unchanged. Local accounts `demo.learner@example.test` and `demo.school@example.test` were created
through the real signup API, the second with the E2E organisation, educator, tutor and assessment
roles. Local development data only; both signed in successfully end to end.

## CHG-057 - Gateway answers 503 when token validation is unreachable

**Date:** 2026-11-05. **Status:** VERIFIED by unit test (45/45); the live path was not re-triggered. **Found by:**
a live failure, when the laptop's standby timed out the Gateway's call to Authentication and the
user saw "Internal server error". **Change:** `AuthenticationFilter` maps a connection failure or
timeout on `/auth/validate` to 503 with `Retry-After: 2`. It still fails closed: the request is not
forwarded. Invalid tokens and account errors are unchanged.

## CHG-058 - Analytics service: derived activity views (Phase 7 slice 3, FR-142 to FR-145)

**Date:** 2026-11-05. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** roadmap 90-91; FR-142 to FR-145; docs/platform/06 section 105, 07 section 103, 08
section 25, 09 section 59 (analytics suits replay), 10 sections 116-117. In the documented
architecture, so no ADR.
**New service `analytics-service` (port 8090, private):** Flyway V1 `learner_projections`,
`activity_facts`, `organisation_memberships`. It consumes `PracticeCompleted`, `RevisionCompleted`,
`LearningActivityCompleted`, `AssessmentMarked`, `ResourceAccessed` and membership facts from the
earliest offset; every write is idempotent, so replay rebuilds it. It keeps ids, scores and times
only, and is never a source of truth (FR-145).
**API (`/api/v1/analytics`, new Gateway route and `analyticsCB`):** `GET /learners/{id}` (the
caller's own last 30 days; anyone else 404), `GET /organisations/{id}` (ACTIVE org admins only;
others 404), `GET /assessments` and `GET /resources` (`ANALYTICS:VIEW`; not in the browser proxy).
**Decision under owner delegation (CHG-050):** aggregates over fewer than 5 learners are suppressed
(`analytics.minimum-group-size`), so a small class cannot be read as individuals. The organisation
view reports only the learner count in that case; platform views omit such rows.
**New fact (documented, previously unpublished):** Knowledge now publishes `ResourceAccessed`
(`resourceId`, `learnerId`, `accessedAt`), in the same transaction as the reader state, only on a
learner's first open of a resource. The event doc calls it high-volume, so saving a reading position
never publishes. Opening is not understanding: nothing feeds progress (AGENTS.md 13).
**Frontend:** "My last 30 days" on `/learn` and "Activity, last 30 days" for organisation admins;
one exact proxy rule. **Not built:** class-level views, trends, exports, reporting, concept
difficulty metrics, assessment or resource names in the platform views.
**Found during deploy:** the provisioning guard stopped on audit's trigger function, a live defect
of CHG-055 that only appears on the run after its migration. The guard stays, with one exception
naming that function in `audit_schema` only. Provisioning is verified on the second-run path.

## CHG-059 - Operational maturity and image security (Phase 7 slice 4, roadmap 92-93)

**Date:** 2026-11-05. **Status:** VERIFIED (local stack); see the evidence register.
**Authority:** roadmap 92-93; AGENTS.md 44, 50-51, 80-81; RISK-012, RISK-025.
**Operations:** `scripts/verification/platform-ops-check.cjs` (read-only: health, Kafka lag, dead-letter
counts, stale outbox rows, agreement between the two relationship projections) and
`11-operations-runbook.md` (signals, dead-letter investigation and replay, rebuild rules).
`scripts/verification/database-schema-isolation.ps1` extended from 4 to all 9 services with a
role-based login. No new monitoring infrastructure: Prometheus and Grafana are not added until a pilot
needs them (AGENTS.md 80), so alerting remains manual and is recorded as a gap.
**Security:** the Alpine package repository is reachable again, so the long-pending OS fixes landed in
all 11 Java images: `brotli-libs` 1.2.1 (closing the Critical in RISK-012), `libexpat`, `p11-kit`,
`p11-kit-trust`, `sqlite-libs`. Scanned `notification-service`: Critical 3 to 2, High 25 to 12,
Medium 48 to 33. The other images share the base and dependency set but were not individually rescanned
in this pass.

## CHG-060 - Email delivery: sign-in codes reach a real mailbox (Phase 7 slice 5)

**Date:** 2026-11-05. **Status:** VERIFIED locally through Mailpit; a real provider is not yet tested.
**Why:** before this, nothing delivered Authentication's email requests, so no real person could
sign in (the 2026-11-05 demo needed a helper reading Kafka). Roadmap 88 names Mailpit and a provider
chosen by configuration. Authentication's comments already assigned this job to notification-service.
**Change (notification-service, Flyway V2):** a consumer of `education.notification.events` emails
`OtpSentEvent`, `PasswordResetCodeEvent`, `PasswordChangedEvent` and `UserCreatedEvent` over SMTP
(`MAIL_*`, `EMAIL_FROM`, `EMAIL_ENABLED`; no code change to switch provider). `delivery_attempts`
keeps type and outcome only: no address, name or code. It starts at the latest offset, delivers at
most once per event, trusts only `authentication-service`, and logs no address or code.
**Decision under delegation (CHG-050):** a failed email is recorded and not dead-lettered, because a
dead-letter copy would keep a secret in long-lived storage; the person requests a new code. An email
outage does not mark the service down, as in-app notifications still work.
**Compose:** `mailpit` (v1.27.11), inbox on 127.0.0.1:8025, for development only.
**Not built:** provider settings in a UI (roadmap 88 asks for this; configuration is environment-only
so far), HTML templates, delivery of `IN_APP` requests from Authentication.

## CHG-061 - Virtual Laboratory foundation: laboratory-service and the draft titration (Phase 8 slice 1)

**Date:** 2026-11-05. **Status:** IMPLEMENTED and tested as software. The experiment is an unreviewed
DRAFT: no scientist or educator has validated it, and no learner can reach it.
**Why:** Phases 0-7 are verified for local scope, so roadmap 95-107 is next. Owner, 2026-11-05: build
the software and draft experiments; nothing is published until a qualified person reviews it.
**Change (laboratory-service, port 8091, `laboratory_schema`, Flyway V1-V3):** experiments, immutable
versions, governance decisions, attempts pinned to the experiment version and model version, action
history, measurements (what the learner recorded beside what the instrument showed), and observations.
`ScientificModel` is the only authority on outcomes (state + action -> next state, or a rejected
action); the browser only renders it. `AcidBaseTitrationModel` v1 is the first model.
**Governance:** the full path in AGENTS.md 23, one step at a time, with notes required. Moving a version
needs `LABORATORY:REVIEW`; publishing also needs `LABORATORY:PUBLISH`. A reviewer can try an unpublished
version in REVIEW mode, which emits no event and creates no learner record.
**Events:** `ExperimentPublished`, `ExperimentStarted`, `ExperimentCompleted` on
`education.laboratory.events` through the outbox, learner attempts only, with no private text.
**Gateway and frontend:** `/api/v1/laboratory/**` route; exact proxy rules; `/laboratory` list and a 2D
bench at `/laboratory/attempts/{id}`; nav link.
**Implements:** LAB-SR-001, 002, 003, 009, 010, 011, 029, 030, 031, 032, 037, 038, 039 (software side
only; see the phase note). **Corrected 2026-11-06:** this entry first claimed the ranges 008-011, 029-033
and 037-040. Reading those requirements showed three were overclaimed: LAB-SR-008 (catalogue filtering by
subject and topic does not exist), LAB-SR-033 (no model uses variability, so the requirement is not yet
exercised) and LAB-SR-040 (instrument characteristics are recorded but no instrument error is modelled).
Section 15 of the laboratory traceability matrix now carries the per-requirement status.
**Not built:** experiment evidence to Learner Progress (LAB-SR-051/052), guided, practice and assessment
modes, authoring UI, Laboratory AI, curriculum links, the equipment, material and variable modules as
separate data (parameters are JSON on the version for now).

## CHG-062 - Database connection budget (defect found during Phase 8)

**Date:** 2026-11-05. **Status:** VERIFIED on the local stack.
**Defect:** every Java service held Hikari's default 10 idle connections. Adding laboratory-service took
the total to 98 against 97 usable slots (`max_connections` 100, 3 reserved). PostgreSQL refused 149
connections in 30 minutes, and laboratory-service only reached 6 of its 10. It surfaced when
`database-schema-isolation.ps1` could not log in. Any service could have failed the same way at random.
`DB_POOL_MAX` and `DB_POOL_MIN` existed only in a `prod` profile that is not active here and that 7 of
the 10 services do not have.
**Change:** one `x-db-pool` block in `docker-compose.yml` applied to all 10 Java services: at most 8
connections, 2 idle (`DB_POOL_MAX`, `DB_POOL_MIN`). Budget: 10 x 8 + ai-service 5 = 85 of 97.
`max_connections` was not raised: that would only hide the sum growing with each service.
`platform-ops-check.cjs` now fails above 80% of the limit.
**Rule:** recheck this sum when adding a service. One more 8-connection service gives 93 of 97.
**Result:** 98 connections to 25-32 at rest; 0 refusals since.

## CHG-063 - Practical evidence reaches Learner Progress; publication is audited (Phase 8 slice 2)

**Date:** 2026-11-05. **Status:** VERIFIED as software. No genuine learner evidence exists yet, because
nothing is published (RISK-027).
**Implements:** LAB-SR-051, LAB-SR-052.
**Laboratory (Flyway V4):** completing a LEARNER attempt writes a `practical_evidence` row and
`ExperimentEvidenceRecorded` in the same transaction as `ExperimentCompleted`, with the provenance in
domain model section 55. It holds no score, reading or learner text. REVIEW attempts produce none.
**Learner Progress (Flyway V6):** `LaboratoryEvidenceConsumer` records `EXPERIMENT_EVIDENCE`, one row per
concept, trusting only `laboratory-service`. The Progress page labels it "Experiment completed".
**Decision (under owner delegation, CHG-050): experiment evidence is unscored.** It is visible but cannot
change a concept's status, and any score on the event is ignored; a database constraint also refuses a
scored row. Scoring practical work is an educational decision for a qualified reviewer and would need a
new `ConceptProgressModel` version. So finishing an experiment cannot raise progress today, by design.
**Audit:** `ExperimentPublished` now carries `actorUserId` and is recorded in audit-service. Attempts and
evidence are not audit records. Other governance steps stay in Laboratory's `governance_decisions`.
**Kafka:** new topic `education.laboratory.events.dlt`. Learner Progress's evidence dead letters now follow
the source topic instead of a fixed name, as Audit's already did.

## CHG-064 - Two more draft experiments on a subject-neutral bench (Phase 8 slice 3)

**Date:** 2026-11-05. **Status:** IMPLEMENTED; see the evidence register for what has run.
All three experiments remain unreviewed DRAFTs. Migrations V5 and V6 only seed drafts, and a test asserts
that no migration publishes anything.
**Why:** AGENTS.md 21 asks for 3-5 Chemistry experiments, and roadmap 98 asks the implementation to stay
subject-neutral. `AttemptService` hard-coded the titre and the bench was titration-only.
**Change:** a model now declares the readings it needs (`ScientificModel.readings()`), so a purely
qualitative experiment asks for none. New models: `FlameTestModel` (qualitative; an unclean loop gives
mixed colours rather than a refusal, per simulation model section 13) and
`NeutralisationTemperatureModel` (temperature peak). The titration's behaviour is unchanged, so its
model version stays 1. The bench is a shared shell with one panel per model.
**Gap closed:** the bench showed no objective, safety note or procedure, though the business requirements
list them as preparation information. The attempt view now carries them.
**New document:** `docs/virtual-laboratory/11-experiment-readiness-records.md`, a plain-language review pack
following section 65 of the laboratory traceability matrix, with the specific questions for a reviewer.

## CHG-065 - The Laboratory can explain an outcome, without becoming its author (Phase 8 slice 4)

**Date:** 2026-11-06. **Status:** IMPLEMENTED; see the evidence register for what has actually run.
**Implements:** LAB-SR-056, LAB-SR-057, LAB-SR-058, LAB-SR-060. **Decision:** ADR 0008.
**Why:** the tracker records Laboratory AI as Phase 8 work, and it is the one remaining Phase 8 capability
that needs no human reviewer, since an explanation publishes nothing.
**Change:** a learner or reviewer can ask a question about an attempt.
`POST /api/v1/laboratory/attempts/{id}/explain` builds the context, calls `ai-service` synchronously
through Eureka and returns the answer. `ai-service` gains `POST /api/v1/ai/explain-experiment`, whose
grounding source is the supplied simulation state rather than retrieved documents, because the trusted
state is the authority (AI design section 30) and no Chemistry curriculum exists to retrieve (RISK-028).
**The invariant (AGENTS.md 18):** the scientific model decides, then the AI describes. The AI is given the
state as fact and told never to contradict or recompute it. The endpoint writes nothing, emits no event
and produces no evidence, so an explanation can never reach Learner Progress or an experiment's record.
**No hidden truth leaves the service:** Laboratory sends only `ScientificModel.explainable`, a view
narrower than what the learner sees, never the stored state. A hidden parameter such as the acid
concentration cannot reach the model, and neither can the volumes or readings that would give it.
**Educational decision (under owner delegation, CHG-050):** the assistant should not do the learner's
calculation, following AI design section 12 on hints. **This is a teaching judgement and is flagged for the
educational reviewer** in `11-experiment-readiness-records.md`.
**A prompt did not achieve this; measured against the real model (qwen3:1.7b, 2026-11-06):**

| Control | Result |
|---|---|
| Rule in the system prompt only | Calculated the answer in 3 of 3 answer-seeking questions, and on an unrelated one. Tests passed throughout, because they only checked the prompt's text |
| Numbers withheld, rule placed last | 0 of 9 on ordinary questions, but it **invented** "0.100 mol/L" in 2 of 3 direct demands, with no number in its context |
| Above, plus a check in code | 15 of 15 answers carried no calculated or invented value; 3 were replaced |

So the control is deterministic: `_states_unsupplied_value` replaces any answer stating a number that was
neither in the context nor typed by the learner. It over-blocks a true textbook value, such as a pH range.
A learner's own numbers can be echoed, and a result rounded to one of those numbers would pass. The formula
is still given, which is the method and is intended.
**Degrading (LAB-SR-060):** a bounded timeout, no retry, and every failure returns a plain "not available"
message. Three defects were found in review before deployment and fixed: `explain` held a transaction
across the model call; the Laboratory route's 10-second limit and shared breaker would have cut answers
off and let AI slowness block experiments, so the path now has its own Gateway route and
`laboratoryAiCB`; and the client skipped Boot's customizers, losing trace propagation. `LABORATORY_AI_ENABLED=false` turns it off. Simulation, measurement, observation and completion
are unaffected either way, which a test exercises.
**Privacy:** the question, the learner's notes and the answer are never logged and never stored
(AGENTS.md 46, 90; CHG-050). Learner text is delimited in the prompt and the model is told to treat it as
content, never instructions.
**Not built:** assessment-mode AI policy (LAB-SR-059), since no assessment mode exists; hints and guided
reasoning inside the laboratory; retrieval from curriculum or library sources.

## CHG-066 - Test sign-ins read the mailbox instead of replaying Kafka

**Date:** 2026-11-06. **Status:** IMPLEMENTED in test code only; no product code changed.
**Why:** journeys were timing out at random, on different tests from run to run. Timing a real sign-up on a
quiet machine cleared the application: a learner profile reaches the library in 0.06-1.5 s and profile
creation takes about 0.5 s. The cost was the test receiver in `frontend/tests/otp-receiver.ts`, which
started a Kafka console consumer per sign-in, inside the broker, replaying the whole notification topic
(2,891 records) under a new consumer group each time. It had left 2,018 abandoned groups, and it slowed as
the topic grew. This is also the likely cause of the "OTP receiver timed out" entries recorded since Phase 7,
which the register marked as unconfirmed.
**Was the platform at fault?** A failed journey reported that no code arrived. Delivery records show 270
sign-in emails sent and none failed after 05:48:41 UTC, so the platform sent it and the receiver missed it.
**Change:** `receiveOtp` keeps its interface and reads the sign-in code from Mailpit, as a person would.
Every journey now also exercises real email delivery, and the tests no longer read secrets from Kafka.
**Left in place:** the 2,018 abandoned test groups, which hold no data of value and which Kafka removes after
its offset retention period. `scripts/dev/show-login-code.cjs` still reads Kafka and is a separate dev tool.

## CHG-067 - No password travels in Kafka for admin-created users (RISK-026, part 1)

**Date:** 2026-11-08. **Status:** IMPLEMENTED; unit-tested only (not VERIFIED end to end).
**Why:** `UserService.create` put `temporaryPassword` into the `UserCreatedEvent` notification on
`education.notification.events`. It carried the generated password and also any password an administrator
supplied, so the second case leaked a chosen password the register had not described.
**Change:** authentication-service no longer adds any password to the event. The notification-service email
for `UserCreatedEvent` gives the username and tells the person to choose their own password with "Forgot
password", which uses the existing reset-code flow. No new endpoint or event type. The event loses one
template variable, which no other consumer reads (searched the repository).
**Tests:** `UserServiceNoSecretsInEventsTest` (2, auth) and `UserCreatedEmailTextTest` (1, notification) pass.
**Not done:** shortening retention on `education.notification.events` (the provisioning setting was not
located); sign-in and reset codes still travel in Kafka for up to 5 minutes of validity; the live browser
journey for an admin-created user has not been run against the changed email.

## CHG-068 - One-hour retention on the notification topic (RISK-026, part 2)

**Date:** 2026-11-08. **Status:** VERIFIED on the local stack for the setting itself.
**Why:** `education.notification.events` carries sign-in and reset codes, which Kafka kept for its default
retention (7 days) although a code is valid for 5 minutes.
**Change:** `infra/kafka/topics.conf` accepts an optional fourth field, `retention-ms`. The notification topic
is set to `3600000` (1 hour). `infra/kafka/init-topics.sh` applies it with `kafka-configs.sh --alter` as
`retention.ms` and `segment.ms`, because Kafka deletes only closed segments, and the alter also corrects topics
that already exist. Topics without the field are unchanged. No application code changed.
**Verification:** the init job was re-run against the live broker; `kafka-configs.sh --describe` reports
`retention.ms=3600000` and `segment.ms=3600000` for the topic; `KafkaTopicManifestConsistencyTest`
(authentication-service) passes with the new format. The same test in the other services was not re-run.
**Consequence to know:** if notification-service is down for more than an hour, queued emails are lost. Sign-in
and reset codes would have expired anyway, and an account-created email only says to use "Forgot password".
Existing records written before the change are removed by Kafka at its next retention check, not at once.

## CHG-069 - Scheduled operations check and dead-letter growth alerting (RISK-025)

**Date:** 2026-11-08. **Status:** VERIFIED on the local stack; no service code changed.
**Why:** RISK-025 listed lag measurement, a replay procedure and a reconciliation check as missing. Phase 7 had
already added all three (`platform-ops-check.cjs` lag and projection sections, and the runbook's replay
section). What remained was that the check ran only by hand and that a growing dead-letter topic was printed
but never counted as a problem.
**Change:** `scripts/verification/platform-ops-check.cjs` now (1) flags a dead-letter topic that grew since the
previous run, using a baseline file under `scripts/verification/target/`, and (2) accepts `--watch=<minutes>`,
which repeats the check and appends a line per failing run to `target/ops-alerts.log`. The runbook has a new
"Scheduled checking" section.
**Verification:** first run recorded the baseline and passed; with the learner dead-letter baseline lowered by
hand (10 vs 14) the run exited 1 and named the topic; in watch mode a lowered organisation baseline (70 vs 76)
produced an ALERT line in the log on the first tick and `ok` on the next.
**Not done:** nothing pages a person, and there is no Prometheus/Grafana (deferred by AGENTS.md until a pilot
needs it). The watch process must be started and kept running by whoever operates the stack.
**Observed:** `education.laboratory.events.dlt` holds 1 record, from 2026-11-05: learner-progress-service rejected
an `ExperimentEvidenceRecorded` v1 event (`InvalidEvidenceEventException`, original offset 0). Only its headers
were read; it is probably a development-time contract mismatch and is now in the runbook's known baseline.

## CHG-070 - Dependency and base-image security remediation across Java, frontend and ai-service (RISK-012, RISK-021)

**Date:** 2026-11-09. **Status:** VERIFIED on the local stack.
**Why:** `laboratory-service` had never been scanned with Grype, `frontend` and `ai-service` had not been scanned
since Phase 7's OS package pass (CHG-059), and CHG-059 left open fixable findings in the Java stack (`zlib`,
`openjdk`, `httpcore5`, `snappy-java`, `lz4-java`) plus `RISK-021` on `next 16.4.0`.
**Before scans (`scripts/verification/target/risk012-2026-11-09/`):**
- `laboratory-service`: 66 matches (3 Critical, 13 High, 33 Medium, 16 Low) — `CVE-2026-4738` on `zlib 1.3.2-r0`
  (Critical, fixed in `1.4-r0`), the reviewed `spring-webmvc` pair, plus Highs in `openjdk 21.0.11+10`,
  `musl-utils 1.2.5-r23`, `httpcore5`/`httpcore5-h2 5.3.6`, `snappy-java 1.1.10.5`, `lz4-java 1.10.1` and
  unfixed `sqlite-libs 3.53.4-r0`.
- `frontend`: 72 matches (4 Critical, 25 High, 33 Medium, 10 Low) — `GHSA-2464-fhr4-w9xw` and
  `GHSA-673q-mjm6-r5xr` on `next 16.4.0` (Critical, fixed in `16.4.1`), `CVE-2026-111497` on `node 24.21.0`
  (Critical, fixed in `24.22.1+`), `CVE-2026-4738` on `zlib 1.3.2-r0`, and 24 Highs in Alpine libs and the
  unused bundled `npm` CLI inside the runtime image.
- `ai-service`: 229 matches (2 Critical, 75 High, 86 Medium, 16 Low) — `CVE-2026-115557` on `python 3.12.15`
  (Critical, fixed in `3.12.16`) and `GHSA-ffc3-869f-jxw9` on `pyjwt 2.9.0` (Critical, fixed in `2.14.0`).

**Changes:**
1. **Java services (all 13 `Dockerfile`s and `pom.xml`s):** repinned runtime base image to
   `eclipse-temurin:21.0.13_9-jre-alpine@sha256:ac05c3c42b7c2f1a52c9bd52f01041fa1958231b15ebeae7420429cbc5baf474`
   (`openjdk 21.0.13+9-LTS`, `musl`/`musl-utils 1.2.6-r3`), added `zlib=1.4-r0` to the Alpine upgrade line, and
   added `<dependencyManagement>` overrides for `httpcore5 5.4.3`, `httpcore5-h2 5.4.3`, `snappy-java 1.1.10.9`
   and `at.yawk.lz4:lz4-java 1.11.4` (confirmed via `mvn dependency:tree`).
2. **`frontend` (`package.json`, `package-lock.json`, `Dockerfile`):** upgraded `next` from `16.4.0` to `16.4.1`
   (resolving `RISK-021`), repinned the runtime stage to
   `node:24-alpine@sha256:a34ab6d7f6f4813f4d0c5469d74685604b962fbdbf5793a7bc7b4998ecb867c8` (`node v24.22.2`),
   upgraded `zlib=1.4-r0`, and stripped the unused `/usr/local/lib/node_modules/npm` and `yarn` package managers
   from the standalone runtime stage.
3. **`ai-service` (`Dockerfile`, `requirements.txt`):** repinned base image to
   `python:3.12-slim@sha256:5e2bdb1b0d542d5039cffb8181c65930093949194a65c365dfb1b0fe13a4fa5b` (`python 3.12.16`)
   and upgraded `pyjwt` from `2.9.0` to `2.14.0`.

**After scans and verification:**
- `laboratory-service`: **42 matches (2 Critical, 4 High, 24 Medium, 12 Low)** — zero fixable Critical or High
  findings remain; only the 2 already-reviewed unreachable `spring-webmvc` findings and 4 unfixed `sqlite-libs`
  findings (required only by Alpine's `gpg`, unused by Java services) remain.
- `frontend`: **3 matches (0 Critical, 0 High, 3 Medium, 0 Low)**.
- `ai-service`: **211 matches (0 Critical, 68 High, 78 Medium, 15 Low)**.
- Unit tests (`laboratory-service` 46/46, `ai-service` security/main 22/22, `frontend` lint/typecheck/build),
  full stack rebuild (`platform-ops-check.cjs` ALL CHECKS PASSED across 19 healthy containers), and 40/40
  Playwright tests (`phase-01`, `phase-05-explain`, `phase-07-email`, `phase-07-notifications`,
  `phase-08-laboratory` on desktop and mobile Chromium) all passed.

## CHG-071 - Phase 8 slice 5: Chemistry Foundations starter curriculum, experiment-to-concept linking, catalogue filtering, practical notebook, repeat attempts and attempt history (RISK-028, LAB-SR-005/008/042/043/044/048/049)

**Date:** 2026-11-09. **Status:** IMPLEMENTED and software-VERIFIED on the local stack (experiment versions remain `DRAFT` pending human review under `RISK-027`).
**Authority:** `docs/virtual-laboratory/04-srs.md` & `10-requirements-traceability-matrix.md` (`LAB-SR-005`, `LAB-SR-008`, `LAB-SR-042`, `LAB-SR-043`, `LAB-SR-044`, `LAB-SR-048`, `LAB-SR-049`); `AGENTS.md` §§12, 22, 23, 46; `RISK-028`.
**Scope:**
1. **`knowledge-service` (Chemistry Foundations starter curriculum — `RISK-028`, `LAB-SR-005`):**
   - Extended `knowledge-service/src/main/resources/db/demo/starter-catalogue.sql` with a published `Chemistry Foundations` subject (`20000000-0000-0000-0000-000000000002`, code `CHEM-FOUNDATIONS`), top-level topic `Acids, bases and quantitative analysis` (`30000000-0000-0000-0000-000000000101`), three child concepts (`Acid-base titration` `30000000-0000-0000-0000-000000000102`, `Flame tests for metal ions` `30000000-0000-0000-0000-000000000103`, `Temperature change in neutralisation` `30000000-0000-0000-0000-000000000104`), three learning outcomes (`105`–`107`), and a `RELATED_TO` concept relationship (`108`).
   - Updated `StarterCatalogueInitializer` to invoke `PublicationBackfillService.backfillConcepts()` after seeding so `ConceptPublished` outbox facts are emitted idempotently for all published starter concepts, feeding `learner-progress-service` and `ai-service`.
2. **`laboratory-service` (`V7__curriculum_concepts_and_notebook.sql`, `ExperimentService`, `AttemptService`, `LaboratoryController`, `SecurityConfig`):**
   - Linked the three draft Chemistry experiment versions (`60000000-0000-0000-0000-000000000101`..`103`) to the three `Chemistry Foundations` concepts (`30000000-0000-0000-0000-000000000102`..`104`) while preserving `status = 'DRAFT'` (`AGENTS.md` §23).
   - Exposed `conceptIds` on `ExperimentService.Version` and `AttemptService.Attempt`, and added optional `subject`, `conceptId`, and `q` (search query) filtering to `GET /api/v1/laboratory/experiments` (`LAB-SR-008`).
   - Added `analysis VARCHAR(2000)` and `reflection VARCHAR(2000)` columns to `experiment_attempts` (`LAB-SR-042`, `LAB-SR-044`), exposed `POST /api/v1/laboratory/attempts/{attemptId}/notebook` (plus optional `analysis` and `reflection` on `complete`), and enforced `AGENTS.md` §46 privacy so learner `analysis`, `reflection`, `observations`, and `conclusion` never appear in Kafka events, logs, or AI prompts.
   - Added `GET /api/v1/laboratory/attempts` returning the caller's own `LEARNER` attempts (newest first, with measurement and observation counts) (`LAB-SR-048`, `LAB-SR-049`).
3. **`frontend` (`route.ts`, `Laboratory.tsx`, `Bench.tsx`):**
   - Allowed `GET laboratory/attempts` and `POST laboratory/attempts/{id}/notebook` in the Next.js platform proxy (`frontend/src/app/api/platform/[...path]/route.ts`).
   - Added catalogue filter controls (`Subject`, `Search experiments`), linked curriculum concept links (`/concepts/{id}`), and `"Your attempts"` (`Attempt history`) to `Laboratory.tsx`.
   - Added linked concept links, `"Calculations and analysis"` and `"Reflection"` practical notebook fields (editable while `IN_PROGRESS` and displayed after completion), and `"Start another attempt"` for completed learner attempts to `Bench.tsx`.
4. **Hardening (`scripts/verification/platform-ops-check.cjs`):**
   - Guarded `ops-dlt-baseline.json` writes with `if (topics.length > 0)` so an unreachable/sandboxed run does not overwrite the dead-letter baseline with `{}`.
**Verification:**
- `knowledge-service`: `CurriculumStructureIntegrationTest` passed (1/1), confirming `Chemistry Foundations` concepts, outcomes, relationships, and `ConceptPublished` outbox facts.
- `laboratory-service`: `mvn -o -B -ntp checkstyle:check test` passed (**62/62 tests, 0 Checkstyle violations**), including `catalogueFiltersNotebookPrivacyRepeatAttemptsAndAttemptHistoryWork` (verifying `subject`/`conceptId`/`q` filtering, notebook save & completion persistence, absence of `analysis`/`reflection` from Kafka outbox payloads, repeat learner attempts, and cross-learner attempt-history isolation) and `noMigrationPublishesAnExperiment`.
- `frontend`: `npm run lint` and `npm run typecheck` passed with 0 errors.
- Live stack & Playwright E2E: rebuilt `knowledge-service`, `laboratory-service`, and `frontend`; `platform-ops-check.cjs` passed (`ALL CHECKS PASSED`, 19/19 healthy, 0 lag across 10 consumer groups, 0 stale outbox rows); `tests/phase-08-laboratory.spec.ts` passed **12/12** across desktop and mobile Chromium (exercising linked Chemistry concepts, practical notebook calculations/reflection, catalogue filtering UI, `/api/platform/laboratory/attempts`, and `/notebook` proxy rules); `tests/phase-01.spec.ts` passed **4/4** on isolated rerun after an initial cold `identityCB` response on the first test after container restart.

## CHG-072 - Evidence-based UI/UX audit, unified design system foundation, and independent learner journey upgrade (`docs/platform/19-ui-ux-audit-and-design-system.md`, `frontend/src/**`)

**Date:** 2026-11-09. **Status:** VERIFIED.
**Authority:** Explicit project-owner instruction; `docs/platform/12-frontend-ux-architecture.md`; `AGENTS.md` §§8–17, 39–41, 49.
**Scope:**
1. **Evidence-Based UI/UX Audit & Reference Image Evaluation (`docs/platform/19-ui-ux-audit-and-design-system.md`):**
   - Audited all 20 frontend routes, 23 feature modules, BFF proxy (`src/app/api/platform/[...path]/route.ts`, `src/app/api/auth/[action]/route.ts`), role/workspace boundaries, accessibility, and 18 Playwright E2E specs.
   - Visually inspected all 24 reference UI images (`School ui/School ui/*.png`) and documented a Preserve / Improve / Consolidate / Reject matrix preserving `AGENTS.md` architectural invariants (`User ≠ Learner`, school-independent learner onboarding, `Reading ≠ Mastery`, `Activity ≠ Evidence ≠ Mastery`, `Practice ≠ Assessment`, non-authoritative AI, and 2D-first Virtual Laboratory).
   - Specified the unified design system tokens, typography, semantic status pills, progress meters, reader themes, navigation hierarchy, and roadmap-aligned UI improvement plan.
2. **Unified Design System & Independent Learner Journey (`frontend/src/**`):**
   - `src/app/globals.css`: expanded CSS design tokens (`--bg-canvas`, `--surface`, `--accent`, `--accent-soft`, `--success`, `--warning`, `--danger`, `--info`), semantic status badges (`.status-secure`, `.status-developing`, `.status-needs-review`, `.status-active`, `.status-completed`), progress tracks (`.progress-track`, `.progress-fill`), action grids (`.quick-actions-grid`, `.action-card`), KPI grids (`.stat-grid`, `.stat-card`), and split auth layout (`.auth-grid`, `.auth-showcase`) while preserving all existing class names and reader theme overrides (`.reader.text-*`, `.reader.theme-*`).
   - `src/components/Navigation.tsx`: added active-route indication (`aria-current="page"`, `.nav-link.active`) via `usePathname()` and visual grouping between core learning and workspace/account links without introducing `<li>` elements outside content lists.
   - `src/app/page.tsx` & `src/features/auth/Login.tsx`: upgraded landing hero/journey cards and split auth showcase; added local phone normalization (`07...` → `+2567...`) in `Login.tsx` and loopback equivalence (`http://localhost:3000` ↔ `http://127.0.0.1:3000`) in `src/lib/server/gateway.ts` (`sameOrigin`) while preserving strict `403` rejection of any foreign origin.
   - `src/features/learner/LearningHome.tsx` & `src/features/learning/ActivitySummary.tsx`: added 4-card `.quick-actions-grid` (`Practice with feedback`, `My revision`, `Assessments`, `My progress`) and 30-day `.stat-grid` KPI cards.
   - `src/features/curriculum/KnowledgeBrowser.tsx`, `src/features/library/Library.tsx`, `src/features/library/Reader.tsx`: upgraded subject/topic/concept cards, concept header action bar, library search bar, and distraction-free reader header/passage badge while preserving all DOM highlight `<mark>`/`<span>` offsets and private notebook controls.
   - `src/features/learning/Practice.tsx`, `src/features/learning/Assessment.tsx`, `src/features/learner/Progress.tsx`: added visual progress bars, semantic status badges, and concept name resolution on `/progress` and `/progress/[id]` while preserving exploratory vs. authoritative framing and all existing API/Playwright contracts.
**Verification:**
- `frontend`: `npm run lint`, `npm run typecheck`, and `docker compose build frontend` passed with 0 errors.
- Playwright E2E (desktop `chromium` + mobile `mobile-chromium`): `tests/phase-01.spec.ts`, `tests/phase-02-activities.spec.ts`, `tests/phase-02-goals.spec.ts`, `tests/phase-02-practice.spec.ts`, `tests/phase-03-assessment.spec.ts`, and `tests/phase-04-progress.spec.ts` passed **24/24** (13.1m), verifying the complete upgraded independent learner journey (`Learner Home → Discovery/My Learning → Lesson Reader → Practice/Assessment → Progress`), mobile no-horizontal-scroll assertions, and strict cross-origin rejection.

## CHG-073 - Persistent left sidebar navigation, top utility bar, interactive study controls, and two-column workspace upgrades across all platform screens (`frontend/src/**`)

**Date:** 2026-11-09. **Status:** VERIFIED.
**Authority:** Explicit project-owner instruction; `docs/platform/12-frontend-ux-architecture.md`; `docs/platform/19-ui-ux-audit-and-design-system.md`; `AGENTS.md` §§8–17, 39–41, 49.
**Scope:**
1. **Persistent Left Sidebar Navigation & Top Utility Bar (`src/app/layout.tsx`, `src/components/Navigation.tsx`, `src/app/globals.css`):**
   - Implemented a two-column `.app-shell` on desktop (`268px` sticky left `.sidebar` + sticky `.utility-bar` + `.app-main` content area) that collapses into a responsive wrapping header on mobile (`< 960px`) with zero horizontal overflow.
   - Organized sidebar navigation into three labeled groups with custom inline SVG icons:
     - **Core learning:** `My learning` (`/learn`), `Library` (`/library`), `Laboratory` (`/laboratory`)
     - **Study & progress:** `Practice hub` (`/practice`), `Revision planner` (`/revision`), `Assessment hub` (`/assessments`), `Progress tracker` (`/progress`)
     - **Workspaces & account:** `Tutors` (`/coaching`), `Organisations` (`/organisations`), `Notifications` (`/notifications`), `Profile` (`/profile`), `Sign in` (`/login`), `Sign out`
   - Added a sticky `.utility-bar` displaying the current workspace category/title, a quick-jump Library search bar (`aria-label="Quick library jump"`), and workspace status badges (`Personal Space`, `2D Lab`, `Grounded AI`).
2. **Interactive Study Controls & Workspace Upgrades (`src/features/**`):**
   - `Goals.tsx` & `Activities.tsx`: added 1-click goal template chips and client-side activity status filter tabs (`All sessions`, `Planned`, `In progress`, `Completed`).
   - `Revision.tsx`: upgraded to `.page-header` and `.card-grid` layout, added concept name resolution (`curriculum/concepts/${conceptId}`), and 1-click schedule presets (`Tomorrow 09:00`, `In 3 days`, `In 1 week`).
   - `Reader.tsx`, `Practice.tsx`, `Assessment.tsx`: added live passage word count and direct section jump pills (`Section 1`, `Section 2`, …) in the Reader, and `Q1` / `Q2` / `Q3` step status pills in Practice and Assessments.
   - `Explain.tsx`, `ExplainInYourWords.tsx`, `PracticeIdeas.tsx`: added 1-click starter question prompt chips, grounding status badges (`Grounded in curriculum sources` vs `Limited context`), and structured 3-column feedback cards.
   - `Laboratory.tsx`, `Bench.tsx`, `Coaching.tsx`, `Organisations.tsx`, `Notifications.tsx`, `Profile.tsx`: upgraded to two-column `.workspace-grid` / `.bench-grid` layouts, added unread notification filter tabs (`All` / `Unread`), and 1-click `Copy ID` buttons.
**Verification:**
- `frontend`: `npm run lint`, `npm run typecheck`, and `docker compose build frontend` passed with 0 errors.
- Playwright E2E (desktop `chromium` + mobile `mobile-chromium`): `tests/phase-01.spec.ts`, `tests/phase-05-explain.spec.ts`, `tests/phase-06-coaching.spec.ts`, `tests/phase-06-organisations.spec.ts`, `tests/phase-07-notifications.spec.ts`, and `tests/phase-08-laboratory.spec.ts` passed **46/46** (18.8m) across desktop and mobile viewports with zero horizontal scroll (`scrollWidth <= innerWidth`).

## CHG-074 - Expose reviewer send-back in the Laboratory UI

**Date:** 2026-11-19. **Status:** IMPLEMENTED; frontend static checks PASSED; browser journey NOT RUN.
**Authority:** Existing `ExperimentService.transition` contract, experiment readiness review pack,
and AGENTS.md section 23. The backend already permits a reasoned return from a review stage to
`DRAFT`; this corrects the reviewer UI without changing the governance contract.
**Scope:** `frontend/src/features/laboratory/Laboratory.tsx` now offers **Send back to draft** from
`REVIEW`, `SCIENTIFICALLY_VALIDATED`, `EDUCATIONALLY_VALIDATED`, and `APPROVED`. Both directions
require a nonblank reason, and a failed request retains the text for retry.
**Verification:** `npm run lint -- --quiet` and `npm run typecheck` passed on 2026-11-19. The
local Docker stack was stopped, so this new button has not had a browser run. Historical backend
integration coverage includes `REVIEW` -> `DRAFT`; it was not rerun because backend inputs did not
change. RISK-027 still blocks Phase 8 exit and publication; all three versions remain recorded as
unreviewed drafts.

## CHG-075 - Source-based Laboratory pre-review and exact titration step validation

**Date:** 2026-11-19. **Status:** Parser correction VERIFIED by focused tests; source audit is
preparatory only, not qualified scientific or educational validation.
**Scope:** `AcidBaseTitrationModel.volume` now checks the requested decimal against the simulation's
0.05 mL increment before conversion, refusing off-step values such as 0.049 and 0.051 mL instead
of silently rounding them. The user-facing error and reviewer pack describe the increment as a
simulation control. The corresponding Playwright assertion was updated. The new
`docs/virtual-laboratory/12-source-based-pre-review-audit.md` links RSC sources, separately
recalculates the displayed ideal-model values, and lists unresolved scientific, safety and
educational questions for a qualified reviewer.
**Verification:** The new titration regression failed before the fix (1 of 19 tests failed), then
the final `mvn -o -B -ntp checkstyle:check` plus three focused model test classes passed (44/44,
0 violations). Frontend lint and typecheck passed. Browser verification was not run because the
local stack was stopped. No experiment version was advanced through governance.

## CHG-076 - Owner-directed pause of Laboratory work

**Date:** 2026-11-19. **Status:** ACTIVE PAUSE. **Authority:** Direct owner instruction to defer
Laboratory and work on another platform area.
**Scope:** Phase 8 remains incomplete and is marked `PAUSED`; Phase 9 must not start under automatic
phase progression. The three draft experiments, reviewer pack, source audit, tests and risk record
are preserved for later resumption. RISK-027 remains open. Non-Laboratory work can proceed in the
scope selected by the owner. Resume Phase 8 only on an explicit later request, recheck current
Git/runtime state, and complete qualified reviews and browser verification before a completion claim.

## CHG-077 - Complete the admin-created account setup path on the login page

**Date:** 2026-11-19. **Status:** VERIFIED for the local Mailpit journey. **Authority:** Owner's
delegated non-Laboratory work, RISK-026 follow-up, roadmap 88, SR-SEC-001.
**Problem:** CHG-067's welcome email told an admin-created person to select "Forgot password", but
`Login.tsx` offered no such action and the Next.js same-origin auth proxy rejected the three existing
Authentication reset endpoints as unknown actions.
**Change:** Added email -> reset code -> new password -> sign-in states to the existing login page,
normalizing the submitted reset email to lowercase and keeping the generic email-request response
for unknown accounts. Added only
`send-forgot-password-code`, `verify-forgot-password-code`, and `reset-password` to the proxy
allowlist; existing origin/size checks still apply. The Playwright Mailpit helper accepts an optional
`MAILPIT_URL` for local port conflicts. Added disposable-account and optional configured-admin
browser tests in `phase-07-email.spec.ts`.
**Verification:** `npm run typecheck`, targeted ESLint, and the frontend Docker production
lint/build passed. On the live local Auth/Notification/Gateway/Frontend stack, the self-service
reset test passed desktop/mobile (2/2, including foreign-origin `403`), and the admin-created
welcome-email/reset/sign-in test passed desktop/mobile (2/2). Initial Compose starts failed because
port 8025 belonged to `banca-mailpit` and simultaneous app startup exceeded health windows; a
temporary Mailpit host-port override (`18025`) and a narrower runtime set resolved both without
touching that container. A later combined run with uppercase email input passed 3/4; the mobile
self-signup remained pending past its 20-second status assertion, then passed in isolation. The
test now waits for and asserts the signup API's `201` response with a 45-second network deadline;
its mobile rerun passed. No Laboratory service was started and Phase 8 remains paused.
**Limit:** A real mail provider was not tested. RISK-026 remains for codes in Kafka; the admin
browser test is skipped unless local admin credentials and a gateway URL are explicitly configured.

## CHG-078 - Enable the existing admin-created account setup test in CI

**Date:** 2026-11-19. **Status:** CONFIGURED; hosted execution unobserved. **Authority:** Owner's
delegated non-Laboratory work, CHG-077 follow-up, roadmap 88, SR-SEC-001.
**Problem:** The new Playwright admin-created account journey was opt-in through `E2E_ADMIN_EMAIL`,
`E2E_ADMIN_PASSWORD`, and `E2E_GATEWAY_URL`, but the CI browser job supplied none of them. It would
skip that journey on every hosted run.
**Change:** Set those three variables only on the CI browser-test step. They select the documented
public development bootstrap account and the loopback Gateway on the job's fresh Compose volumes;
no production account or credential is involved.
**Verification:** The workflow YAML parsed with Node's installed `js-yaml`; the configured values
matched Authentication's development bootstrap settings. Playwright discovered the admin test for
desktop and mobile Chromium, and `git diff --check` passed. The actual hosted CI workflow has not
run in this session. CHG-077's local live browser result remains the runtime evidence for the flow.

## CHG-079 - Remove demo account password from Authentication startup logs

**Date:** 2026-11-19. **Status:** VERIFIED for the focused local code path. **Authority:** Owner's
delegated non-Laboratory work; security architecture section 10 (credentials must not appear in logs).
**Problem:** The non-production `DemoDataInitializer` logged `password=Password123!` for each newly
created demo account. A captured-output regression reproduced the leak (1/1 failed before the fix).
**Change:** Removed the password field and argument from the provisioning log. Account creation,
password encoding, `forcePasswordChange`, role assignment and profile gating are unchanged.
**Verification:** `mvn -o -B -ntp checkstyle:check '-Dtest=DemoDataInitializerPrivacyTest' test`
passed (1/1) after the fix. Checkstyle ran with 3,068 inherited report-only violations, so no clean
lint claim is made. No live container/browser run or historical log purge was performed.

## CHG-080 - Cover interrupted Assessment response saves in Playwright

**Date:** 2026-11-19. **Status:** IMPLEMENTED; live browser verification pending. **Authority:**
Owner's delegated non-Laboratory work; SR-ASM-004 and E2E-005 in the traceability matrix.
**Problem:** The successful Assessment journey did not cover the requirement's temporary network
interruption case, so a failed save and recovery had no executed browser evidence.
**Change:** Added an isolated Playwright case to the existing real published-assessment spec. It
aborts the response-save request, checks input retention, server state and disabled submission,
then retries, reloads and submits the saved answer. No production Assessment code changed.
**Verification:** `npm run typecheck`, targeted ESLint and Playwright test discovery passed. The
live browser case remains unrun while the shared Windows host is discharging at low battery and
the Compose stack is stopped; the existing host-power issue applies. No runtime pass is claimed.

## CHG-081 - Focused Frontend Implementation Pack (`nilelearn_frontend_blueprint_2026-11`: canonical screens `S01–S32`, journeys `F01–F20`, isolated `PreviewStore`, and Playwright `UI-E2E-001`..`025`)

**Date:** 2026-11-22. **Status:** VERIFIED (frontend static checks, production build, and **16/16** desktop/mobile Playwright browser journeys `UI-E2E-001`..`025`; backend gaps documented as stateful frontend previews).
**Authority:** Direct project-owner instruction (`NileLearn_Frontend_Implementation_Pack/nilelearn_frontend_blueprint_2026-11`); `AGENTS.md` §§8–17, 39–41, 49, 71–76; `CHG-076` (non-Laboratory work during owner-directed Laboratory pause).
**Scope:**
1. **Reconnaissance, Reference Audit & Governance Artifacts (`docs/frontend-experience/**`):**
   - [`implementation-audit.md`](file:///c:/Users/Dell/personal/Learner-Centred_Digital_Education_Knowledge_Platform/docs/frontend-experience/implementation-audit.md): complete route/feature matrix, component inventory, role/access matrix, backend capability inventory, `R01–R24` → `S01–S32` consolidation mapping, and regression safeguards.
   - [`screen-implementation-matrix.md`](file:///c:/Users/Dell/personal/Learner-Centred_Digital_Education_Knowledge_Platform/docs/frontend-experience/screen-implementation-matrix.md): ledger for all 32 canonical screens (`S01–S32`) plus `LAB_PRESERVED`.
   - [`interaction-and-design-decisions.md`](file:///c:/Users/Dell/personal/Learner-Centred_Digital_Education_Knowledge_Platform/docs/frontend-experience/interaction-and-design-decisions.md): consolidation rationale (`R11`+`R23` → `S27`, `R03`+`R15` → `S25`, `R13`+`R24` → `S08`/`S09`, `R12` vs `R10`, `R09`+`R16` → `S24`) and lazy `localStorage` safeguard.
   - [`backend-alignment-backlog.md`](file:///c:/Users/Dell/personal/Learner-Centred_Digital_Education_Knowledge_Platform/docs/frontend-experience/backend-alignment-backlog.md): exact API handoff specifications for preview-backed capabilities (`F02/F03`, `F08`, `F10`, `F11`, `F12`, `F13`, `F14`, `F16`, `F17`, `F18`).
   - [`verification-evidence.md`](file:///c:/Users/Dell/personal/Learner-Centred_Digital_Education_Knowledge_Platform/docs/frontend-experience/verification-evidence.md): executed commands and test results.
2. **Shared Preview Data Contract & Primitives (`src/lib/preview/store.ts`, `src/components/PreviewBanner.tsx`):**
   - Implemented a single shared fixture graph (`PreviewStore`) with `preview-*` IDs (`preview-course-biology101`, `preview-resource-cell-biology`, `preview-practice-cell-organelle`, `preview-deck-cell-organelle`, `preview-assessment-cell-basics`, `preview-class-biology`, `preview-learner-sam`, `preview-learner-jordan`, `preview-assignment-cell-worksheet`, `preview-group-cell-study`), `origin: "local-preview"`, relative dates (`relativeIsoDate(daysOffset)`), lazy `localStorage` persistence (writes only on user preview mutations so `localStorage.length === 0` holds on initial signup), and 1-click `Reset preview data`.
3. **Canonical Screens & End-to-End Journeys (`S01–S32`, `F01–F20`):**
   - **Public & Auth (`S01` `/`, `S02` `/login`):** subject collection cards (`Biology`, `Chemistry`, `Mathematics`) linking to `/discover`, password visibility toggle (`Toggle secret visibility`) without colliding with `getByLabel("Password", { exact: true })`, and preserved real OTP/reset auth flows.
   - **Independent Learner Journey (`S03` `/learn`, `S04` `/discover`, `S05` `/discover/[id]`, `S06` `/my-learning`, `S07` `/library`, `S08`/`S09` `/reader/[id]`, `S10` `/flashcards`, `S11`/`S12` `/practice`, `S13`/`S14` `/assessments`, `S15` Results, `S16` `/progress`, `S17` `ExplainPanel`):** added prioritized *Continue where you left off* card on `/learn`, unified Discover catalogue & 4-chapter course detail, personal My Learning catalogue (`In Progress`, `Completed`, `Saved`, `Preview Assignments`), unified Reader support for both live resources and `preview-resource-*` with notebook tabs (`All`, `Contents`, `Notes`, `Highlights`), active-recall Flashcards (`/flashcards`), preview practice/quiz runners with submit confirmation, and AI 503 fallback with expandable `Static Preview Example — not generated by AI`.
   - **Collaboration & Schedule (`S18`/`S32` `/study-groups`, `S19` `/messages`, `S20` `/calendar`, `S21` `/profile`):** optional peer Study Groups directory & detail with join/leave/post, 3-column Messages sandbox with simulated failure & retry, Calendar combining real concept revisions with relative-date preview events & time validation, and Profile & Settings with always-accessible `Reset preview data`.
   - **Educator & Tutor Workspace (`S22–S31` `/educator`):** consolidated Educator Dashboard (`S22`), Classes (`S23`), Scoped Learner Roster & Detail (`S24`, `R09`+`R16`), Content & Resources (`S25`, `R03`+`R15` merged with local preview file attachment & publication preview), Assignments List & Detail (`S26`), Unified 4-Step Assignment Editor (`S27`, `R11`+`R23` merged), Assessments & Question Bank (`S28`, one-way publication), Reports with dynamically computed topic bars, learner table & Preview CSV export (`S29`), Submission Review (`S30`), and Tutor Contextual Workspace (`S31`).
   - **Virtual Laboratory (`R19`):** zero files under `frontend/src/features/laboratory/**` or `frontend/src/app/laboratory/**` modified; navigation and mounting verified by `UI-E2E-021`.
**Verification:**
- `cd frontend && npm run lint`: **PASSED (0 errors, 0 warnings)**.
- `cd frontend && npm run typecheck`: **PASSED (0 errors)**.
- `cd frontend && npm run build`: **PASSED (29 routes compiled cleanly)**.
- `cd frontend && npx playwright test tests/ui-experience.spec.ts`: **PASSED (16/16 in 20.9s)** across desktop `chromium` and mobile `mobile-chromium`, including `390px` and `320px` zero-horizontal-overflow verification.

## CHG-082 - Completion programme Phase A and AI hint context integrity (2026-12-18)

### 2026-12-18 continuation of CHG-082 and bounded Phase B administration

**Additional bounded slice:** The existing `/admin` workspace now exposes Auth-owned account status transitions with a required reason and confirmation. The admin browser journey deactivated and reactivated a disposable user on desktop/mobile, with persisted directory state and no new status authority. A controlled isolated Kafka stop/start verified consumer reassignment and post-recovery OTP delivery without restarting consumers; see the Phase A note and evidence register. RISK-031 stays open for the earlier unexplained coordinator stall.

**Selected-account detail:** The existing admin workspace now reads Auth account detail and paged login history, showing only status-change records. No new database, endpoint or domain authority was added. A focused desktop/mobile real-stack journey passed 2/2; full actor-attributed administrative audit remains a separate pending requirement.

The existing Auth authority now denies ordinary `ADMIN` creation/import of privileged accounts and user-supplied setup passwords, protects `SUPER_ADMIN` and self status changes, and maps access denial to HTTP 403. The admin UI adds real USER creation with a welcome/reset/OTP setup path. The isolated operational checker now selects the requested Compose project and detects unknown or sustained Kafka lag, DLT growth, stale outboxes, failed notifications and failed embeddings. No new service or authority is introduced. Focused Auth, browser, and ops evidence is in the [verification register](10-verification-evidence-register.md); Kafka automatic recovery remains open under RISK-031.

**Authority:** Owner implementation directive following the 18 December product and functionality audit. **Status:** IMPLEMENTED and focused-tested for the hint slice; isolated runtime and read-only admin browser slice tested; live AI Gateway acceptance and broader Phase A baseline remain open. This does not change the earlier roadmap's Laboratory pause, Parent Portal deferral or commercial billing deferral.

**Scope:** Added the [active system completion register](12-system-completion-register.md) and [Phase A note](02-phase-notes/phase-a-runtime-and-integrity.md). AI hint resume now checks the original question digest, supplied question ID and concept/resource/attempt context against the learner-owned record. An incompatible request yields 409 without consuming a level. New interactions expire after `AI_HINT_TTL_SECONDS` (default 1800, minimum 60); the counter update is still atomic and now requires an unexpired record. The additive `ai_schema` migration expires legacy hint interactions because their original question text cannot be safely verified. No official assessment, progress or Laboratory authority changed.

**Evidence:** Python compileall passed in the existing AI image; focused route and integration tests passed 34/34, and the subsequently added concurrency integration case passed 1/1 against disposable Testcontainers PostgreSQL. AI Kafka startup stall test passed 1/1. Frontend typecheck, lint and Compose production build passed after the new admin UI work. The isolated `education-impl` stack reached selected-service readiness on non-conflicting ports. Admin desktop/mobile Chromium checks passed 6/6, including real OTP login. An initial OTP delivery failure exposed an unresponsive Kafka consumer-group coordinator despite green basic health; restarting only the isolated broker restored group assignments. See the [verification register](10-verification-evidence-register.md). No existing project volumes were reset and unrelated containers were not stopped.

**Next:** A live independent learner hint create/changed-question/resume check passed through BFF/Gateway (200/409/200). Read-only runtime probes matched published practice events to Progress evidence and published concept events to AI embedded chunks, with a Practice trace spanning Gateway/Learning/Progress/Notification. Verify live hint expiry, Organisation projection outcomes and operational recovery before calling Phase A complete.

## CHG-083 - Phase B protected custom-role creation (2026-12-19)

**Authority:** Owner-approved completion programme Phase B and continuation instruction. **Status:** IMPLEMENTED and bounded-verified; Phase B remains IN_PROGRESS.

**Scope:** Authentication now blocks foundational role edit/status/delete and direct permission grant mutation; reserved names are rejected, and role creator/updater IDs come from the authenticated actor. Permission-definition writes now also require standing `SUPER_ADMIN` alongside `PERMISSION:MANAGE`. Generic user-grant deletion rejects `SUPER_ADMIN` grants to avoid account lockout; a future explicit transfer may implement controlled demotion. Added a narrow current-user standing-role query for permission-aware admin presentation. The existing `/admin` workspace creates custom roles using catalog permissions through Auth and refreshes the matrix. Only POST roles was opened in the platform BFF; role edits, user-role writes and revocation remain closed there. No new service, schema or database migration.

**Evidence:** Clean focused Auth tests 12/12, frontend lint/typecheck and production build passed; isolated desktop/mobile admin browser suite 8/8 passed for the preceding Auth image, including persisted permission grant, anonymous denial and ordinary ADMIN direct 403. The initial Auth rebuild was interrupted by Docker CLI failure; CHG-084 records the subsequent recovery and direct runtime checks. The [Phase B note](02-phase-notes/phase-b-administration.md) records remaining work.

## CHG-084 - Live role validation and selected-account assignment (2026-12-19)

**Authority:** Owner continuation of the approved system completion programme, Phase B. **Status:** IMPLEMENTED and bounded-verified; Phase B remains IN_PROGRESS.

**Scope:** Authentication now compares each Gateway-validated access token's roles and permissions with current active role grants. A changed set rejects the old token, allowing a refresh to issue current access. Direct user-role writes reject self-assignment, duplicates and inactive roles and publish actor-attributed assignment/revocation facts. The existing `/admin` account detail opens a narrow BFF path for confirmed role assignment and revocation; the generic UI excludes `SUPER_ADMIN` and baseline `USER` grants. No new service or schema was added. Audit persistence and cross-service authorization effects still require verification.

**Evidence:** Clean focused Auth tests 31/31; live disposable grant/revoke token test 1/1; expanded admin desktop/mobile browser journey 2/2; frontend lint/typecheck/build passed. See [Phase B](02-phase-notes/phase-b-administration.md) and the [evidence register](10-verification-evidence-register.md).

## CHG-085 - Custom-role edit/status and Audit attribution (2026-12-20)

**Authority:** Owner continuation of the approved completion programme, Phase B. **Status:** IMPLEMENTED and bounded-verified; Phase B remains IN_PROGRESS.

**Scope:** The existing `/admin` workspace exposes confirmed custom-role description/permission editing and reasoned ACTIVE/INACTIVE transitions through narrow BFF routes. Authentication publishes a RoleUpdatedEvent; Audit persists role creation, update and status facts with the authenticated actor and Role target. Foundational roles remain protected. No new service, schema or migration was added.

**Evidence:** Focused Auth tests 12/12, Audit integration tests 6/6, frontend lint/typecheck/clean image build, isolated browser desktop 1/1 and mobile 1/1, and read-only Audit rows for all three event types. The [Phase B note](02-phase-notes/phase-b-administration.md) records runtime recovery and remaining acceptance work.

## CHG-086 - Selected-account name and phone editing (2026-12-20)

**Authority:** Owner completion programme Phase B.1. **Status:** IMPLEMENTED and bounded-verified; Phase B remains IN_PROGRESS.

**Scope:** Added an editor inside the existing `/admin` account detail for first, last, other name and phone number. It calls the existing Authentication `USER:UPDATE` endpoint through a narrow BFF PUT route and refreshes the directory after saving. Status, role, password, email and username are not editable in this form. No new service, schema or migration.

**Evidence:** Frontend lint/typecheck/production image build passed. The real disposable-account browser journey passed desktop/mobile 2/2 with PUT 200 and updated directory name. Remaining account-update validation and audit history are in the Phase B note.

## CHG-087 - Frontend dependency security refresh (2026-12-20)

**Authority:** AGENTS.md security review and owner-approved completion programme. **Status:** IMPLEMENTED and bounded-verified.

**Scope:** Pinned Next.js and its ESLint config to 16.5.3 following the [official December 2026 security release](https://nextjs.org/blog/december-2026-security-release). Applied compatible transitive `npm audit fix` updates, including patched cross-spawn, zod, semver and minimatch. The frontend Docker install now has bounded fetch retries/timeouts and omits its duplicate audit request; audits run separately. No application API or schema change.

**Evidence:** Before update, `npm audit --omit=dev` found 2 moderate issues; full audit found 10, including 1 critical and 1 high in development tooling. After update, both production and full audits found 0. Local lint, typecheck and production build passed. The deployed 16.5.3 image passed the full admin browser journey on desktop and mobile after an ambiguous test locator was scoped to the account-creation section. The final lockfile image built, became healthy and passed the same desktop admin journey 1/1.

## CHG-088 - Isolated Notification mail catcher dependency (2026-12-20)

**Authority:** Owner completion programme Phase A, local development reliability. **Status:** IMPLEMENTED and bounded-verified.

**Scope:** The `education-impl` Compose override now makes Notification depend on the local Mailpit service being started. This prevents a selected-service `up notification-service` from leaving the development SMTP catcher stopped while Notification's HTTP health remains green. The main Compose/production mail configuration is unchanged.

**Evidence:** Compose config validation passed. After stopping only `education-impl-mailpit`, `up -d --no-build notification-service` started Mailpit automatically; both Mailpit and Notification were healthy. The subsequent real OTP-dependent role security browser journey passed 1/1. This does not establish Kafka automatic recovery from a coordinator stall.

## CHG-089 - Account update audit fact (2026-12-20)

**Authority:** Owner completion programme B-02 and existing Authentication/Audit ownership. **Status:** IMPLEMENTED and bounded runtime-verified.

**Scope:** Authentication publishes `UserUpdatedEvent` only for changed account fields, carrying target user ID, editor ID, timestamp and field names. Audit stores an IDENTITY record and admits only known account field names as metadata. Private field values are excluded. The existing identity topic and event envelope are reused; no new service, schema or topic is introduced.

**Evidence:** `UserServiceStatusRevocationTest` passed 9/9 and `AuditIntegrationTest` passed 6/6 against disposable PostgreSQL. A missing test import and scalar-only metadata mapping caused earlier failed runs; both were fixed and the final test runs passed. Rebuilt Auth/Audit images were healthy; real admin edit browser journey passed 1/1 after restarting the isolated Gateway when OTP calls returned 503; read-only Audit SQL found `UserUpdatedEvent` with a user actor, User target and `firstName,otherName,phoneNumber` metadata only. The full operational checker passed after deployment.

## CHG-090 - Selected-account Audit history in administration (2026-12-20)

**Authority:** Owner completion programme B-02 and Audit `AUDIT:VIEW` contract. **Status:** IMPLEMENTED and bounded browser-verified.

**Scope:** Frontend BFF permits only `GET audit/events`; Audit remains the read authority. The selected-account admin panel filters by target user ID, displays recent event type/time/actor and allowlisted metadata, and provides loading, empty, denied, error and refresh states. No audit write route or new audit store was added.

**Evidence:** Frontend lint/typecheck/production image build passed. The expanded real account-edit/history journey passed desktop 1/1 and mobile 1/1. The existing Audit security journey passed 1/1 with a non-auditor 403 through the BFF and POST 404. Its first run failed on a hard-coded development Origin port; the test now uses the page's actual origin. Wider filtering/export and full Phase B exit are not verified.

## CHG-091 - Server validation for account detail updates (2026-12-20)

**Authority:** Owner completion programme B-02 and existing Authentication account ownership. **Status:** IMPLEMENTED and bounded-verified.

**Scope:** Auth's existing `PUT users/{id}` checks required name bounds, optional name/phone lengths and blank/oversized or duplicate changed username/email before modifying the account. The frontend still edits only names and phone. Status, roles and passwords continue through their dedicated operations.

**Evidence:** Focused Auth `UserServiceStatusRevocationTest` passed 11/11, including no save/event on rejected details and duplicate identifiers. The isolated Auth image rebuilt and became healthy; the normal admin edit plus Audit history browser journey passed 1/1. Email-change verification and identifier normalisation are not settled by this bounded validation.

## CHG-092 - Guarded custom-role deletion (2026-12-21)

**Authority:** Owner completion programme B-03 and existing Authentication role ownership. **Status:** IMPLEMENTED and bounded browser-verified.

**Scope:** A standing super admin may permanently delete an inactive, unassigned custom role with a reason. Auth serializes assignment and deletion on the role row, rejects foundational/active/assigned roles, and emits `RoleDeletedEvent`. Audit records the actor and Role target. The existing `/admin` role editor exposes the confirmed action and its BFF allows only role-ID DELETE. No identity authority, topic or service boundary changed.

**Evidence:** Auth focused tests 16/16, Audit integration 6/6, frontend lint/typecheck and production build passed. The isolated Auth/Audit/Frontend images rebuilt and reached health. Focused desktop/mobile Chromium journeys passed 1/1 each; read-only Audit SQL found two actor-attributed RoleDeletedEvent rows. An initial longer admin regression encountered a separate Auth read timeout on account reactivation before it reached deletion.

**Rerun:** The isolated operational checker passed, then the expanded admin journey passed desktop 1/1 and mobile 1/1 on the same image, including account reactivation and role deletion. RISK-035 retains the earlier intermittent timeout.

## CHG-093 - Organisation-owned membership visibility in platform administration (2026-12-21)

**Authority:** Owner completion programme B-02, Organisation membership ownership and global Auth account-administration authority. **Status:** IMPLEMENTED and bounded browser-verified.

**Scope:** Organisation exposes `GET /api/v1/organisations/memberships/by-user/{userId}` for global `ADMIN` or `SUPER_ADMIN` with `USER:VIEW`. It reads only Organisation schema records, returning the newest 200 membership contexts. The `/admin` selected-account panel displays the relationship separately from Auth roles through a GET-only BFF allowlist. Organisation's JWT converter now maps Auth's `roles` claim to `ROLE_*` authorities while retaining permission authorities. No cross-schema query or new service was introduced.

**Evidence:** Organisation integration 12/12 passed, including mock-authority denials and a real signed Auth-shaped JWT. Frontend lint/typecheck/production build passed; rebuilt Organisation/Frontend and restarted Gateway became healthy. The first browser run received 403 because the original converter ignored the `roles` claim; after correction, desktop and mobile browser membership journeys passed 1/1 each. Jaeger was temporarily stopped for build memory and restored running. Wider membership pagination and full B-02 acceptance remain open.

## CHG-094 - Paged platform account membership history (2026-12-21)

**Authority:** Owner completion programme B-02 and Organisation membership ownership. **Status:** IMPLEMENTED and bounded browser-verified.

**Scope:** The Organisation by-user account read now accepts bounded page/size parameters and returns total count and page count. `/admin` pages through the selected account's relationships instead of silently stopping at 200. The same global-admin and `USER:VIEW` backend checks remain in place.

**Evidence:** Organisation integration 12/12 passed, including first/second page, totals, invalid bounds and signed-token access; a further focused signed-token denial test passed 1/1. Frontend typecheck and changed-component/test-file ESLint passed. Rebuilt Organisation and production frontend images were healthy. A temporary Next development server using the isolated Gateway served the new page-one response in desktop/mobile journeys (1/1 each), then the deployed production frontend passed the real page-one journey 1/1 and mocked two-page Previous/Next interaction 1/1. The initial development-server run failed at school creation with a Gateway/host timeout before reaching membership; a rerun used an existing disposable membership and passed. Browser paging used a fixture; real paging and security were checked by the integration test.

## CHG-095 - School administration and audit search (2026-12-21)

The Organisation workspace now limits the school picker to active school administrator memberships. The directory filters loaded records by role, status or user/learner ID and asks for confirmation before removal. Platform administrators can filter Audit events by category, type, target and organisation and navigate 25 records at a time. Account permission responses are discarded when the selected account or refresh changes. Existing service authorisation, API contracts and event ownership remain unchanged.

## CHG-096 - UTC date filters for Audit (2026-12-21)

PRG-OPS-001 and FR-156/157. GET /api/v1/audit/events accepts optional fromDate and toDate in YYYY-MM-DD form. The service includes each full UTC day by comparing occurred_at with midnight at the start and the next midnight after the end. Invalid or reversed dates return 400. Existing filters, ordering, paging and AUDIT:VIEW remain unchanged. No migration or event change. The admin explorer labels dates in UTC and clears both bounds when filters reset.
