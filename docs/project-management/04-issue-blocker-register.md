# ISSUE / BLOCKER REGISTER

## Learner-Centred Digital Education and Knowledge Platform

**Last Updated:** 2026-10-09
**Updated By:** Phase 1 implementation and verification

---

## Blocker Status Values

```text
OPEN
INVESTIGATING
WAITING
RESOLVED
```

---

## BLOCK-001 — Observability Architecture Decision Required

**Title:** OpenTelemetry/Jaeger vs. existing Micrometer/Brave/Zipkin stack
**Description:** The documented architecture (AGENTS.md §44, `docs/platform/14-observability-monitoring-audit.md`) specifies OpenTelemetry + Jaeger. The reused Gateway/Discovery/Authentication services already ship with Micrometer Tracing + Brave + Zipkin + Prometheus. Proceeding with Phase 0 instrumentation work (and eventually declaring Phase 0 `VERIFIED`) requires knowing which stack is authoritative.
**Phase:** Phase 0
**Affected Component:** `api-gateway`, `authentication-service`, `discovery-service`, `docker-compose.yml`
**Date Opened:** 2026-10-02
**Owner:** Repository maintainer
**Impact:** Phase 0 completion criterion "Jaeger displays traces" cannot be satisfied until a direction is chosen. Does not block Phase 1 functional work.
**Required Resolution:** A decision — migrate to OpenTelemetry+Jaeger (Option A) or accept Micrometer/Brave/Zipkin via ADR and update the architecture docs (Option B). See [[RISK-011]] in the Risk Register.
**Status:** **RESOLVED** — maintainer chose Option A (2026-10-02). Implemented as CHG-002.
**Resolved Date:** 2026-10-02
**Resolution Notes:** All three services migrated to `micrometer-tracing-bridge-otel` + `opentelemetry-exporter-otlp`; Jaeger (OTLP-native, `jaegertracing/all-in-one:1.62.0`) added to `docker-compose.yml`. Micrometer + Prometheus retained for metrics per maintainer direction. End-to-end trace-reaches-Jaeger verification result recorded in `docs/project-management/02-phase-notes/phase-00-foundation-alignment.md` (not assumed — actually executed).

---

## BLOCK-002 — Infrastructure Renaming Requires Explicit Approval Before Execution

**Title:** Rename `homecell-*` / `church_cell_db` / `church.*.events` artifacts
**Description:** `docker-compose.yml`, `infra/kafka/topics.conf`, and `authentication-service` demo data carried naming from the prior "Home Cell" project (see RISK-008, now MATERIALISED). The corrected names were already implied by the architecture documents (`education_platform_db`, `education.<domain>.events`). This was a cross-cutting change touching container names, the Postgres database name, Kafka topic names (and the Java constants that reference them), and demo role seed data — reversible but with a meaningful blast radius across 3 services + infra + compose, so it was held for explicit go-ahead rather than applied silently.
**Phase:** Phase 0
**Affected Component:** `docker-compose.yml`, `infra/kafka/topics.conf`, `authentication-service/src/main/java/.../kafka/KafkaTopicConstants.java`, `authentication-service/src/main/java/.../config/DemoDataInitializer.java`
**Date Opened:** 2026-10-02
**Owner:** Repository maintainer
**Impact:** None to current functionality if left as-is for now (services still start and work); blocks closing Phase 0 cleanly and risks a future agent assuming `church_cell_db` is intentional.
**Required Resolution:** Maintainer confirms the rename (tracked as CHG-001 in the Change Register) should be executed, then implementation agent performs the rename and regression-tests full `docker-compose up` (Postgres healthy → Kafka healthy → topics created → Discovery healthy → Authentication healthy → Gateway healthy).
**Status:** **RESOLVED** — maintainer approved (2026-10-02). Implemented as CHG-001.
**Resolved Date:** 2026-10-02
**Resolution Notes:** `.env`/`.env.example` never actually referenced `church_cell_db` (checked — only `JWT_SECRET`), so no change was needed there. No pre-existing `postgres-data` Docker volume existed locally (`docker volume ls` confirmed empty), so the DB name change has no migration concern — this is a fresh environment. All renamed artifacts verified via full-repo grep to have zero remaining references outside historical project-management records. Full regression (`mvn test` all 3 services, `docker compose config`, `docker compose up --build`) recorded in the Phase 0 phase note.

---

## BLOCK-003 — Kafka Consumer-Group Coordination Broken (blocks the "local projection" pattern for every future service)

**Title:** Consumer groups never complete `FIND_COORDINATOR` — see RISK-014 for the full investigation
**Description:** Every `@KafkaListener` consumer in the platform subscribes successfully and fetches cluster metadata, but never actually joins a consumer group or receives a message — confirmed independently via the Kafka CLI's own `kafka-consumer-groups.sh --describe`, which fails identically with a `FIND_COORDINATOR`/`DisconnectException`. Blocks `library-service`'s `LearnerCreated` → local `learner_projections` consumption (built, unit-tested, cannot be verified end-to-end in this environment) and the pre-existing `authentication-service` `ServiceQueryConsumer` (never exercised by any test until this investigation). This is the documented "interested consumers create local projections" mechanism AGENTS.md §28 establishes as the platform's normal cross-service pattern — every future phase that needs it (Learning, Assessment, Learner Progress) is blocked the same way until this is fixed.
**Phase:** Phase 1 (discovered); affects all phases that need Kafka consumption
**Affected Component:** `kafka` service in `docker-compose.yml` (broker-level, not application code)
**Date Opened:** 2026-10-02
**Owner:** Repository maintainer
**Impact:** High. Kafka *production* is unaffected (verified working in multiple prior passes). Only *consumption* is blocked.
**Required Resolution:** See [[RISK-014]]'s Mitigation section for the investigated options (corrected KRaft listener config for a newer `apache/kafka` tag, or switching Kafka distribution image). CHG-004 fixed one contributing cause (`__consumer_offsets` provisioning) but did not fully resolve this.
**Status:** RESOLVED (current local stack reverified; historical root cause unconfirmed)
**Resolved Date:** 2026-10-06
**Resolution Notes:** Handover validation restored Docker Desktop and started the existing Compose stack on the retained named volumes, without changing Kafka image, listener settings, topics, or deleting data. A fresh CLI group reached Stable, and the actual library-service group reached Stable with one member. `scripts/verification/phase-01-reader-api.ps1` created two fresh learners and confirmed their projections were available through the authenticated library API; save/resume, bookmarks, and two-learner isolation passed. `kafka-consumer-groups.sh --describe --group library-service-group --timeout 10000` showed committed offsets 1/1 and zero lag on both partitions receiving new records. The earlier universal coordination-failure claim does not describe this tested state. No causal broker fix or compatibility claim for other environments is inferred. RISK-015 event durability/failure handling remains separate unfinished work.

**Subsequent increment (2026-10-06):** CHG-007 resolves the separately recorded RISK-015 for
LearnerCreated-to-Library. The source consumer group again has zero lag after the live outage,
duplicate/DLT and reader regression checks; see the Phase 1 note. No broker image/listener change
was introduced. RISK-016 remains open; subsequent CHG-008 resolves RISK-017 / ISSUE-001 below.

---

## ISSUE-001 — Authentication Invalid Signup Returns 500 and Logs Rejected Values

**Phase:** Foundation regression / Phase 1 readiness
**Affected Component:** Authentication GlobalExceptionHandler; public signup request validation
**Date Opened:** 2026-10-06
**Owner:** Implementation agent
**Evidence:** The local empty JSON signup readiness fixture reached backend validation but
returned HTTP 500. The generic exception handler logs MethodArgumentNotValidException with
field rejection details. Non-null rejected password/confirmation values could therefore enter
logs; the empty executed fixture itself contained no credential. See RISK-017.
**Impact:** Client validation failures are misclassified; secret-redaction assurance is missing.
This does not block the verified event/outbox increment, but requires correction before broader
rollout and is the next documented bounded task.
**Required Resolution:** Explicit safe HTTP 400 validation handling, no rejected-value logging
or response echo, and appropriate signup/security regression checks. Preserve authentication,
role ownership, and existing 2FA defaults.
**Status:** RESOLVED for the tested validation/malformed-body paths (2026-10-06).
**Resolution:** CHG-008 provides safe explicit HTTP 400 handlers and a Spring Web INFO logging
guard. Full Authentication verify passed 51 tests; seven new checks also passed with explicit
Boot debug mode. Rebuilt-stack checks verified error responses, valid signup, normal OTP rather
than token issuance, anonymous denial at Gateway/backend, no private test values in service logs,
and a Gateway/Authentication Jaeger validation trace. No owner decision or authentication-policy
change was needed. Subsequent CHG-009 verified RISK-016 database isolation for the four active
principals; RISK-012 vulnerability remediation is the next bounded follow-up. No new blocker
requiring owner input was identified by those corrections; Phase 1 exit criteria remain unmet.

**Subsequent CHG-010 evidence (2026-10-07):** Existing dependency/OpenSSL upgrades passed all
152 six-service Maven tests and live database/Auth/header/privacy/Kafka-outage/DLT/reader/Jaeger
regressions. Initial generated-artifact, image-integrity and probe failures and fixes are recorded
in the active phase note; RISK-018 remains open for the unknown local integrity cause. Successful
uncached Learner recovery and final deployed checksums permit current runtime verification;
this is not a blocker requiring an owner decision. Final scans and the additional Gateway Netty
patch/regressions passed: four database-service images each 79 matches/1 Critical, Discovery 76/1,
Gateway 76/0. Library's initial OS-only report was rejected and a repeat confirmed Java findings;
see the phase note and RISK-018. RISK-012 remains open for MVC/other findings, lint enforcement
and unobserved hosted CI. CHG-010 is VERIFIED only for the bounded maintenance increment. Phase 1
content delivery, Next.js and Playwright are still incomplete.

**CHG-011 progress (2026-10-07):** The next existing Jackson/JDBC patch increment passed
155 Maven tests, all dependency trees, packaged/image/deployed identity and retained-data
checks, plus live database/Auth/OTP/privacy/event/outage/DLT/reader/Jaeger regressions.
All six final image scans now passed after the recovery below. An attempted large scanner-cache transfer stalled local
Docker API/HTTP probes; stale probe rows were rejected, and strict health passed after cancelling
only the transfer, without restarting services. Its incomplete temporary tool cache was removed;
platform volumes remain. Cancelled scans/transfers are excluded from evidence. No current
owner blocker is created. RISK-019 records a separate source-identified Library malformed-body
privacy/error verification task; no live leak is claimed. Phase 1 remains IN_PROGRESS.
Library/Gateway image scans completed with valid DB/Java coverage and matching image layers;
Authentication/Discovery then failed Grype DB checksum validation. The invalid cache is preserved
and a single refresh/sequential rerun passed; no checksum validation was bypassed. All six final
reports match expected image digests/layers and retain Java coverage: four database-service
images 67 matches/1 Critical, Discovery 65/1, Gateway 65/0, with no Jackson/JDBC findings.
CHG-011 is VERIFIED for its bounded scope. The local scan-completion blocker is cleared;
RISK-012/018/019 and Phase 1 content/browser gaps remain open. No owner decision is required.

**CHG-012 verification (2026-10-08):** Library unreadable-body handling and tested MVC
request/response privacy are VERIFIED; RISK-019 is resolved for that scope. Pre-fix MVC tests
reproduced 500 and synthetic-input debug leakage; all 38 Library tests and final seven-case
package check passed after correction. Missing generated-class compilation output recovered
with clean regeneration, but RISK-018's cause remains open. Stopped local containers restarted
on retained volumes. Gateway's transient 503 after recreation recovered during the readiness
wait. Live Boot-debug privacy, authenticated ownership, event/duplicate/DLT, normal OTP cleanup,
artifact identity and updated-image Grype checks passed. No current blocker requires owner
input. RISK-012 findings/quality gates and Phase 1 content/browser gaps remain open.

## CHG-013 Phase 1 closure and handover reconciliation (2026-10-09)

The preceding entries are dated history. Phase 1 content/browser gaps are now closed by the
2026-10-08 backend, real S3 and desktop/mobile Chromium evidence in the Phase 1 phase note and
readiness checklist. Four browser tests passed. No known failing Phase 1 functional test remains.
Resolved execution problems: competing local host ports (education-only loopback overrides),
Next.js external-origin mismatch (explicit PUBLIC_ORIGIN), an ambiguous test alert selector, and
repeated S3 upload checksum mismatch (precomputed SHA-256 and a real-provider regression test).
The incomplete OS-only final Library scan was rejected and its exact-image retry passed coverage
and identity checks. Existing volumes and the other project's containers were preserved.

Closure-record conflicts found on continuation were the stale pending checklist heading, pending
scan sentence and absent Phase 2 note referenced by the tracker. They are reconciled against the
executed evidence; no architecture or owner decision was needed. RISK-012/018/020 remain open
maintenance/deployment limitations, not newly completed security work. Hosted CI and real email
delivery remain unverified. Phase 2 is IN_PROGRESS under AGENTS.md section 100.

**CHG-014 continuation:** Independent goal backend added and isolated verification passed
(15 tests, zero failures/errors/skips; enforced Checkstyle zero). There is no known failing
Learning backend test or owner decision. Live provisioning, Kafka recovery, Gateway/frontend
integration and browser/tracing checks remain implementation work, not completed capabilities.
The Phase 1 cold-start health-window failures recovered without resetting data; all healthchecked
services are healthy and the frontend/Gateway probes pass. PowerShell native-warning wrapper
statuses and their validation are recorded in the Phase 2 note. Reviewed dependency findings
remain open under RISK-012; no clean-security or production-readiness claim is made.

## CHG-015 integration recovery (2026-10-09)

Goals are VERIFIED, Phase 2 remains IN_PROGRESS. Three historical missing projections were recovered
through the owning Learner outbox: preview/atomic rejection/repeat-zero/unchanged-profile checks
passed; three facts published and all 42 profiles matched Learning projections with zero lag.
No owner decision or direct consumer edit was needed. Kafka test schema configuration, container
startup timeout, transient Gateway readiness and invalid scanner-reference failures were corrected
and rerun as recorded in the phase note. Eight browser tests, 22 Learning tests, 39 Gateway tests,
nine provisioning/deployment tests and five-principal isolation passed. RISK-012/018/020 and hosted
CI/email delivery remain limitations; no current goal functional blocker remains.

## CHG-016 activity/session closure (2026-10-09)

The independent activity slice is VERIFIED; Phase 2 remains IN_PROGRESS. The first activity test
context failed because a typed Kafka spy did not match the Boot bean; the existing named wildcard
spy resolved it. Initial 14 Checkstyle violations were corrected. Full 31-case regression and final
12-case activity suite passed (34 unique final cases), followed by 12 desktop/mobile browser cases.
The deployed migration/retention/schema/HTTP/Kafka/trace/image checks passed. No known activity
functional blocker remains. Existing dependency/lint/integrity/hosted-CI/email limitations persist.
External commit 9887d2c advanced main/origin during this work; it is preserved and the phase note
explains which later UI/test/docs changes remain uncommitted. No agent commit/push occurred.

## CHG-017 execution review (2026-10-16)

Practice/revision functional checks passed: 45 Learning tests and 16 desktop/mobile browser cases,
with actual Kafka/HTTP traces and all five runtime principal probes. Initial seven line-length
violations were corrected. The schema probe's expected final psql denial leaked exit 3 despite
passing assertions; explicit success exit corrected the reporting, and the rerun passed with zero.
No assertion was removed or weakened. Grype's stale database was refreshed normally; the completed
Learning image report and newly reported findings are reviewed under RISK-012. Frontend image review
is the remaining closure check at this entry. No owner input or current functional blocker is known.

After the interrupted session, all education containers had stopped. A retained-volume, no-build
restart succeeded on October 16. Seven goals/five activities (including browser fixtures), two
completed practice attempts and two completed revisions persist, with no pending Learning outbox
events or failed migrations. The deployed JAR hash is unchanged. No volume reset or data recovery
was needed. Stale per-service tracker rows were reconciled against recorded verified evidence.

Final closure: frontend scan completed with valid DB/identity/layer coverage and no new finding
tuples (51 reviewed findings, RISK-020). All Phase 2 local readiness gates are recorded in
08-phase-02-readiness-checklist.md. Phase 2 VERIFIED; Phase 3 IN_PROGRESS automatically. Open
maintenance risks remain visible and no current functional blocker requires owner input.

### CHG-019 reconciliation (2026-10-16)

The owner explicitly resolved the deployment-boundary conflict: Curriculum/Library belong in
Knowledge, Assessment in Learning. Existing standalone-service roadmap wording is superseded by
ADR 0002 and updated documents. Consolidation verification is in progress; no owner decision is
needed. Resume the unfinished Phase 3 authoring task after the migration verification gates.

### CHG-019 verification closure (2026-10-20)

All verification/cutover gates passed; see 09-service-consolidation.md for full evidence. No
functional blocker remains; Phase 3 (CHG-018) resumes next. Two items are disclosed rather than
hidden, neither of which blocks further work:

- A `docker compose up -d --build --remove-orphans` command used during this verification removed
  the old, already-decommissioned `education-platform-curriculum`/`education-platform-library`
  containers, contradicting the runbook's "preserve until verified" instruction. Caught and
  disclosed immediately; practical impact assessed as low since those containers' DB roles were
  already `NOLOGIN`. Not reversed because verification has since passed and the containers held
  no reachable state.
- `assessment-service/` was an untracked, fully-superseded scaffold (its logic already lived in
  `learning-service`'s `assessment` package). Deletion was initially blocked by the sandbox's
  destructive-action guard. **Resolved 2026-10-21:** the owner explicitly approved removal; a fresh
  migration-safety re-check found nothing unique, the directory was physically deleted, and
  post-deletion regression (learning-service 58/58 tests, Gateway routing, Eureka, Compose config,
  live assessment APIs, Jaeger, actuator/Prometheus) passed. See 09-service-consolidation.md.


## ISSUE - Long local test runs interrupted by host standby and shared Docker (2026-11-05)

**Status:** OPEN, workaround in place, not blocking. Full Playwright runs were invalidated on
2026-10-31 and 2026-11-03, and one test failed on 2026-11-05, because the laptop entered Modern
Standby or all containers on the shared Docker engine were stopped together (including the unrelated
`banca-*` project; the stopper was not identified). **Workaround:** chunked runs, and reruns only after
the cause is identified from Windows and Docker events. **Resolution:** keep the laptop awake during
regressions, or run them in hosted CI, whose credential defect is now fixed (not yet exercised).


## BLOCKER - Phase 8 cannot close without a human scientific review (2026-11-05)

**Status:** OPEN, blocks Phase 8 exit and any publication; does not block further draft software work.
See RISK-027. **Needs:** an owner-named qualified reviewer. This is not delegable to the implementing
agent: AGENTS.md 100 lists a scientific-validation decision as one requiring a subject expert.

**2026-11-19 owner direction:** Laboratory is paused for later; non-Laboratory work may continue.
The blocker remains open for Phase 8 exit and publication. The source-based pre-review audit is
preparatory only and did not create a qualified reviewer or advance a draft.


## ISSUE - Host power state invalidates long local test runs (2026-11-05, extends the 2026-11-05 entry)

**Status:** OPEN, not blocking, workaround known. An 88-test regression failed 13 tests while the laptop ran
on battery down to 12% charge, with the CPU ceiling reported as 1.30 GHz. The failures were timeouts and
Gateway 503s in journeys that pass on mains power. A keep-awake request prevents standby; it does nothing
about power-source throttling. **Workaround:** run regressions on mains power, in chunks, and check the
battery state before starting. **Resolution:** run them in hosted CI, whose credential defect is fixed but
which has not yet been exercised.

## ISSUE - Docker CLI stalled during isolated Auth rebuild (2026-12-19)

**Status:** RESOLVED 2026-12-19 for final Phase B permission-definition runtime verification. Both the scoped
`education-impl` Auth Compose rebuild and an independent read-only `docker inspect` stopped
returning output; a later `docker version` request also stalled. Docker Desktop's WSL VM and
engine processes were present, and unrelated containers were still running. Only the two stuck
client processes from this session were stopped; no shared-engine restart was performed. The
final source passed clean focused Auth tests 12/12 and frontend lint/typecheck passed, but the
new Auth image and direct browser denial test remain unverified. **Next:** restore Docker CLI
responsiveness without affecting unrelated workloads if possible, rebuild only isolated Auth,
then run `phase-b-admin-security.spec.ts` against that image. **Resolution:** the owner explicitly
authorized a development-server restart. Docker Desktop and its WSL VM were restarted, the
`education-impl` stack and Notification consumer recovered, the rebuilt Auth image became healthy,
and the direct browser security check passed 1/1. The larger Phase B scope remains in progress.
