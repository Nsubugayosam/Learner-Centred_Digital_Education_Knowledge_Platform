# CHANGE REGISTER

## Learner-Centred Digital Education and Knowledge Platform

**Last Updated:** 2026-10-09
**Updated By:** Phase 1 implementation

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

**Date:** 2026-10-09. **Status:** IN_PROGRESS.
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
