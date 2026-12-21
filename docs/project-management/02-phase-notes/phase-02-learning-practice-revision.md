# Phase 2 - Learning, Practice and Revision

**Status:** VERIFIED for the independent local Phase 2 scope. **Opened:** 2026-10-08. **Verified:** 2026-10-16.
Automatic progression follows AGENTS.md section 100 after the Phase 1 readiness gates passed.
Phase 1 evidence remains in its phase note and `../07-phase-01-readiness-checklist.md`.

## Source and scope

- Roadmap sections 39-48: Learning Service, goals, independent activities, practice, feedback,
  basic revision; independent learner exit journey without an organisation.
- Requirements matrix SR-LNG-001 through SR-LNG-011; service design Learning ownership;
  data architecture sections 56-60; API design sections 19-20.
- Goals belong to Learning, not Learner. Authentication remains the authority for users/tokens;
  Learner remains the authority for learner identity. Reading is not mastery; practice is not
  an official Assessment result. No AI or Progress interpretation is introduced here.

## First bounded implementation: independent goals

Implement the already documented `GET /api/v1/learning/goals` and
`POST /api/v1/learning/goals` in `learning-service` (SR-LNG-001).
Use `learning_schema`, its own restricted principal and owned Flyway migrations. Follow the
existing Library pattern for an idempotent, local learner projection from `LearnerCreated`;
derive ownership from the authenticated user, never a submitted learner or organisation ID.
Keep any learner reference logical, without cross-schema SQL or database foreign keys.

Start with title, optional description and target date, generated goal ID, resolved learner ID,
creator user ID and timestamps from the documented goal model. Fields described as potential
are not mandatory; goal types and lifecycle commands should be added with their actual use cases.
Creating or viewing a goal does not create mastery, evidence, practice completion or a grade.
The initial event catalogue does not require a GoalCreated event; do not add one incidentally.

Acceptance checks: authenticated learner can create/list their own goals with no organisation;
anonymous access is denied; another learner cannot see the goal; caller-supplied identity cannot
change ownership; invalid/oversized input cannot persist or leak through errors/logs; projection
lag has an explicit retryable response; real PostgreSQL migrations and schema isolation pass.
Extend the same frontend API client and learner workspace, then verify desktop/mobile Chromium,
Gateway-to-Learning tracing and image/dependency review before claiming runtime verification.

## Sequencing and boundaries

SR-LNG-004/005 assigned learning requires the relationship and educator scope checks documented
in the requirements matrix. Roadmap section 42 explicitly starts with independent activity and
adds organisation/coach activity later. Do not invent a permissive assignment API while those
relationships are unavailable. Study groups may follow later in Phase 2 or Phase 6 (section 40).
Record their status individually; neither the goal slice nor Phase 1 verifies them.

After goals, implement independent activities/sessions, then concept practice and educational
feedback, durable PracticeCompleted publication, and basic revision. Reuse the documented event
envelope, outbox, retry/DLT and correlation conventions when publishing those business facts.

## Preparation evidence

Repository inspection confirmed the two goal routes are already specified in API design section
20, and service/schema ownership is explicit. Existing runtime provisioning currently covers four
domains; extend its bounded manifest and isolation regression tests when adding Learning.
No Learning runtime, schema, topic or frontend goal capability was verified by this preparation.

No owner decision blocks this scope. RISK-012/018/020 remain reviewed maintenance/deployment
limitations. No commit is authorised; inherited and new work remains uncommitted.

## CHG-014: independent goal backend (2026-10-09)

Implemented `learning-service` with the two prescribed routes, private per-learner goal storage,
strict request fields and safe validation errors. The local learner projection, event version/
legacy handling, acknowledgement order and retry/DLT implementation follow the inspected Library
pattern. Kafka integration is not replaced by a Learner HTTP call or database join. Unknown routes
are denied. No goal event is invented and no practice or mastery state is written.

Actual verification: `mvn -B -ntp clean verify dependency:tree` passed 15 tests, zero failures,
errors or skips. Eight tests use actual PostgreSQL 16 and Spring MVC/security: restricted-role
Flyway migration, create/list without organisation, two-user isolation, caller identity rejection,
invalid token/anonymous denial, malformed/oversized input privacy under Boot debug, projection
lag/replay and cross-schema/role-escalation denial with SQLSTATE 42501. Seven consumer contract
tests verify accepted envelopes, invalid metadata/header rejection, safe malformed input,
unrelated-event acknowledgement and no acknowledgement before projection commit.

First verify passed but reported 48 formatting/Javadoc violations from reused classes. Corrected
those and enabled fail-on-violation for this new service. Final enforced Checkstyle: zero violations.
Existing services' lint policies were not weakened or silently changed. Final archive CRC passed
48,666 entries/137 nested archives. SHA-256:
`7df8383b46c6f8cfc86a7b6bb90cfb0b680802487df003a67dbadaf4b8d8b9a1`.
Ignored evidence: `learning-service/target-first-verify.log`, `target-final-verify.log`,
`target/surefire-reports/`, `target/checkstyle-result.xml`; dependency tree is in final verify log.

Important files: `learning-service/` implementation/migration/security/consumer/tests/README,
CI Java build and image-scan matrices, this phase note, tracker, CHG-014 and RTM status.
No known failing backend test remains. No runtime Learning image, live schema/principal, new
Kafka topic, Compose/Gateway route or frontend goal screen has been installed. Unit consumer
tests do not replace live Kafka retry/DLT verification for this new consumer. Goal HTTP tests
use a Spring Security JWT test principal; real Authentication/browser/tracing remain unverified.

## Next bounded integration

Extend the existing restricted-user provisioning manifest and its retained-data/isolation tests
for `learning_schema`; add Learning to Compose and existing Gateway/Next.js proxy routes.
Verify retained LearnerCreated events cover existing learners before relying on a new consumer
group; preserve documented replay/DLT controls and never backfill through cross-schema SQL.
Add the goal screen to the existing learner workspace/API client. Then run real OTP two-learner
desktop/mobile tests, Kafka recovery, Jaeger propagation and final image security/integrity checks.
SR-LNG-001 is backend-implemented with isolated checks passed, not yet a verified browser slice.
Activities, sessions, practice, feedback and revision remain NOT_STARTED; Phase 2 remains IN_PROGRESS.

### Final artifact review and command-wrapper evidence

Grype 0.119.0 completed the executable-JAR scan with seven matches: 1 Critical, 2 High, 4 Medium.
The database built 2026-10-07T06:31:48Z is valid; hash and normal 120-hour age validation remained
enabled. All seven package/version/advisory tuples match the previously reviewed Library baseline.
The Spring MVC vendor conditions were rechecked against this JSON-only controller; findings remain
under RISK-012, with no suppression or clean-security claim. This is an artifact scan, not an
image scan. Evidence: `target/grype.json`, `target/grype.stderr.log`.

PowerShell's native stderr redirection reported outer command status 1 for Maven's Mockito/JVM
warnings despite BUILD SUCCESS, and for Grype's directory-name warning despite its complete report.
Test XML independently confirms 8 + 7 cases, all passing with none skipped; Grype JSON validates
the expected source, Java coverage and database. The Maven wrapper was corrected to capture and
return `$LASTEXITCODE`; `mvn -B -ntp validate checkstyle:check` then explicitly returned
`MAVEN_EXIT_CODE=0` with zero violations (`target-wrapper-check.log`). No failing assertion or
scanner error is hidden or reclassified; preserve both original wrapper logs for diagnosis.

## CHG-015: independent goal journey VERIFIED (2026-10-09)

Previous pending-integration entries are dated history. Learning now runs internally in Compose
on port 8085, behind the existing Gateway/Next.js proxy. Goals support private creation/listing,
optional description/date, bounded pagination and projection retry. Five restricted database
principals are provisioned. No new goal event, grade, mastery calculation or commercial scope.

Executed checks: Learning full verify 22 tests, zero failures/errors/skips and enforced Checkstyle
zero; Gateway 39 tests (825 inherited report-only lint violations); focused provisioning/deployment
nine tests. Frontend lint/typecheck/production build passed, production npm audit zero findings.
Desktop Chromium and mobile Chromium each passed four cases with real OTP, Phase 1 read/resume
regression, goal persistence, two-learner isolation, forged identity/oversized input/origin denial.
Screenshots were inspected. Browser assertions verified Jaeger Gateway/Learning and separate
Gateway/Learner/Kafka/Learning traces; goal descriptions were absent from inspected trace responses.

Provisioning preserved 45 users, 31 profiles, ten reader states, one bookmark and three resources
at its before/after checkpoint. Browser checks subsequently add fixtures. Live schema-isolation
probes passed all five actual principals and rolled back. Tested Learning/Gateway archives passed
CRC and packaged/image/deployed hash matching. Learning JAR SHA256:
`c226ea67e7c9fd0f9f2d14e6c9b6c389b7c2beae284fa5ae984916e6994e091d`;
image repo digest `sha256:fa0adf1c466ee8a7a37b6afbaaea3fc554add1c6ced63c27a1bd9940154dc89f`.
Grype image report has 66 findings (1 Critical, 14 High, 36 Medium, 14 Low, 1 Unknown), including
seven Java matches. All tuples occur in the reviewed Library baseline. Valid DB/hash/age, image
repo digest and nine filesystem layers confirmed. RISK-012 remains OPEN; no clean-security claim.
The older artifact report in Maven target was removed by clean; final image evidence is outside it.

Historical recovery: zero Kafka lag still left three October 2 ACTIVE profiles unprojected.
Separate operator inventories confirmed Authentication accounts, absent creation outbox intent
and no retained creation fact. Four other no-outbox profiles already had projections and were
excluded. The scoped operator recovery uses only Learner's restricted principal and UTC source
timestamps, standard version-one envelopes and the existing scheduler. Mixed existing/missing
selection rejected atomically; three-record preview rolled back; execution queued three; repeat
queued zero. Profile row hashes were unchanged. All three published; 42/42 source user/learner
mappings matched Learning projections, with zero source lag in all partitions. No direct consumer
mutation or cross-schema application SQL. See the event recovery runbook for controlled replay.

Failures retained: Kafka ServiceConnection omitted currentSchema (fixed container URL parameter;
22-test rerun passed); overloaded provisioning-container startup (sequential nine-test rerun passed);
initial desktop signup hit transient Gateway discovery readiness (unchanged four-test rerun passed);
invalid Grype reference (validated image tag/digest, successful complete rerun); initial recovery
inventory included seven no-outbox profiles (guard rejected before mutation, then narrowed to the
three missing projections). No assertions, OTP enforcement or scanner validation were weakened.
A documentation/code-generation command used an unavailable Windows Python alias and made no edits;
rerun with installed Node.js succeeded and files were checked.

Ignored evidence: scripts/verification/target/phase-02-goals/ contains desktop initial/rerun/mobile
logs, desktop-passed/mobile-passed reports and screenshots, schema-isolation/provisioning/retained
count logs, verified-images.json, historical-recovery[-rerun].log, projection-coverage-after.json,
learning-image-grype-rerun.json and security-review.json. Maven evidence:
learning-service/target-integration-rerun.log, api-gateway/target-learning-route-verify.log,
authentication-service/target-learning-provisioning-rerun.log; preserve initial failed logs.

No known goal functional failure remains. RISK-012/018/020, hosted CI and real email delivery remain
limitations. Phase 2 remains IN_PROGRESS. CHG-016 now implements independent activities/sessions;
practice, feedback and revision remain unimplemented. No Git staging or commits.

## CHG-016: activity/session implementation in progress

Existing Learning Service now implements independent READING/GUIDED_LEARNING create/list/detail
and status PATCH. PLANNED -> ACTIVE opens one session; ACTIVE -> COMPLETED closes it. Commands
are owner-scoped, row-locked and idempotent for the current state. Skips/backwards transitions are
rejected. Activity/session/outbox writes share one transaction. The inspected Learner publisher
is reused under Learning ownership, with stable version-one facts, retry/order/metrics and trace
headers. Infrastructure manifest now includes education.learning.events; it still needs local
provisioning before deploying this implementation. No application auto-creation is enabled.

Shared identity/projection lookup and safe error handling now serve goals and activities. Only
projection lag carries Retry-After; an invalid lifecycle command does not suggest automatic retry.
Unknown identity/context/status timestamp fields are rejected. Concept/resource references are
optional logical UUIDs, not validation of resource access or existence. No activity self-report
updates mastery or official Assessment results.

My activities and narrow proxy routes are implemented in the same Next.js learner workspace.
Browser tests cover create/start/complete/resume, ownership, HTTP tracing and actual Kafka facts.
Frontend lint/typecheck passed. Initial Checkstyle 14 violations were fixed. Initial new tests
failed setup because the generic Kafka spy did not match Boot's bean; using the existing named
wildcard-spy pattern fixed it. Full verify then passed 31 tests and zero Checkstyle violations.
Additional focused checks and final deployed/browser/image verification are still running.

### CHG-016 final deployed verification (2026-10-09)

The preceding in-progress entry is superseded for this bounded activity/session slice.
**Status: VERIFIED** for personal READING/GUIDED_LEARNING activity/session lifecycle only.
Phase 2 remains IN_PROGRESS: concept practice, feedback, PracticeCompleted and revision are next.

- Full Maven verify passed 31 tests; final focused activity verify passed 12 (three added guards).
  Final XML suites total 34 unique cases, zero failures/errors/skips. Enforced Checkstyle zero.
  The extra tests verify topic-manifest consistency, database completion timestamp constraints
  and broker acknowledgement followed by database rollback with stable publication identity.
- Frontend lint/typecheck and production Docker build passed. The deployed frontend's full
  Chromium suite passed 12 cases in 4.7 minutes: six desktop/six mobile, covering Phase 1,
  goals and activities. Activity checks use normal OTP, start/complete/session state, fresh-login
  persistence, second-learner denial, proxy boundaries, actual Kafka facts and Jaeger HTTP spans.
  Desktop/mobile screenshots were inspected; overflow assertions passed.
- The existing infrastructure initializer provisioned education.learning.events, three partitions,
  replication factor one. Application auto-creation remains disabled. Learning and frontend were
  recreated without resetting volumes. All three Learning migrations succeeded; three existing
  goals remained three before browser tests added their new fixtures. All five runtime database
  principals passed own-schema/denial probes, which rolled back.
- Actual Kafka trace probe examined four published Started/Completed records: four matched their
  stored W3C traceparent headers, zero invalid/missing headers. This verifies producer propagation;
  no future Progress/Analytics production consumer has been implemented or claimed.
- Archive CRC passed 48,683 entries/137 nested archives. Local/image/deployed JAR SHA256:
  b81d088f6cbdad001551ce368fbfb5954648a5a6da02f37129b5fdb6358026ba.
  Final image repo digest: sha256:e345475743ed05ba07698895b388c1cc024223e08f35f1c4de58567dac71861d.
  Grype completed with valid unchanged database/hash/age settings and verified digest/nine layers:
  66 findings, seven Java matches; 1 Critical/14 High/36 Medium/14 Low/1 Unknown. All tuples match
  the reviewed CHG-015 Learning baseline. No dependency/image finding was suppressed or called clean.
- Documentation whitespace check initially found one extra README EOF blank line; corrected and
  rerun successfully. No activity functional test failure remains. The initial test-spy setup and
  14 lint failures above remain recorded; no test assertion was removed to obtain passing results.

Evidence: ignored scripts/verification/target/phase-02-activities/ contains packaging/startup/topic
logs, goals-before.txt, schema-isolation.log, verified-images.json, test-summary.json, browser-all.log,
retained browser reports/screenshots, kafka-trace-propagation.json, learning-image-grype.json and
security-review.json. Learning logs: target-activity-compile.log, target-activity-verify.log (initial
setup failure), target-activity-rerun.log (31-case full pass), target-activity-final.log (12-case pass).
Earlier CHG-015 evidence is preserved separately. Its historical recovery also produced matching
Library identities for all three recovered profiles, confirmed by a separate owner-inventory check.

Git changed externally during work: main/origin moved from e693fcf to 9887d2c, timestamp
2026-10-09T23:33:22+03:00. That commit includes prior foundation/Phase 1/goals work and an intermediate
activity backend snapshot (278 changed paths). This implementation agent did not stage, commit,
push or add attribution. Preserve the commit and subsequent working-tree UI/test/docs changes;
do not mistake the intermediate committed snapshot for the final verified activity state.

Next bounded task: practice sets/attempts/responses and educational feedback under roadmap 43-44,
SR-LNG-006/007/008/011 and FR-077/078/079/080. Use the current curriculum's stable concept references,
Learning-owned practice content/state, existing outbox/topic, and documented practice routes.
Support repeat attempts and appropriate history; scores remain practice evidence, never official
Assessment results or global mastery. Then implement basic scheduled/completed independent revision
(roadmap 45, SR-LNG-009, FR-107/109). Advanced revision recommendations belong to later Progress work.
No owner decision blocks that documented scope. RISK-012/018/020, hosted CI and email delivery remain
limitations; no Phase 3 progression until the complete Phase 2 independent journey is verified.

## CHG-017 continuation (2026-10-15)

Repository-first reconstruction confirmed main/origin at 9887d2c with preserved CHG-016 UI/tests/docs
changes. All education containers were stopped, with retained volumes. No previous slice was restarted
or replaced. The roadmap's next task was concept practice/feedback, then basic personal revision.

**Status: IMPLEMENTED, final runtime verification in progress.** V4 adds practice sets/items,
attempts/responses and revision in learning_schema, with same-schema FKs and external logical IDs.
Numeric questions have hints and deterministic explanatory feedback. Retries append private history;
completion requires responses, not correctness. The server scores latest answers and freezes completed
attempts. Repeated/concurrent completion emits one intent. Scheduled/completed revision is explicit
learner activity, without Progress inference, reminders, official grades or mastery. Versioned optional
development exercises reference the existing linear-equations concept; seed reruns preserve content.

The existing outbox now accepts explicit Learning aggregate types. PracticeAttemptStarted,
PracticeCompleted, RevisionScheduled and RevisionCompleted share the same envelope/topic/retry/trace
mechanism. Responses and free text stay out of events. Next.js adds practice/history/detail/revision
routes and links from concepts, reading and My learning through the existing narrow proxy/API client.

Executed so far:
- Initial compilation passed; Checkstyle found seven line-length violations, corrected without
  changing behavior. Full `mvn -B -ntp clean verify` then passed 45 tests, no failures/errors/skips,
  Checkstyle zero. Eleven new PostgreSQL integration tests cover known answers, retries, history,
  privacy/ownership, forged fields, concurrent attempt numbering/completion and outbox rollback.
- Frontend lint/typecheck and production Compose image build passed. Production npm audit: zero.
- Archive integrity: 48,704 entries/137 nested archives. Local/image/deployed JAR SHA256:
  aeb263b5a97eb7ed54dc5f0e10849a6d38c7448f32baf354a871041de89bbe66.
- Retained-stack V4 succeeded; five preexisting goals and three activities remained unchanged.
  Existing services and frontend are healthy. Database principal assertions all passed; the probe
  wrapper leaked expected final psql denial status 3. Explicit success exit fixes that reporting bug;
  the rerun is recorded separately. No permission assertion was weakened.
- Grype correctly rejected its October 7 database as stale. Refresh is running with default
  age/checksum validation; old results are not claimed as current. Browser suite is running.

Evidence (ignored): scripts/verification/target/phase-02-practice/ and Learning
target-practice-compile.log / target-practice-verify.log. Prior evidence remains intact.
The per-service tracker had stale NOT_STARTED/preferences/content rows despite verified phase notes;
these were reconciled to the recorded scoped evidence. No owner architecture decision was needed.

### CHG-017 final verification and Phase 2 closure (2026-10-16)

The preceding pending entries are superseded. **Phase 2 is VERIFIED for roadmap 39-48's independent
local capability scope.** Checklist: `../08-phase-02-readiness-checklist.md`.

- Full deployed Chromium suite passed 16 cases in 5.5 minutes on October 15 (eight desktop/eight
  mobile). Includes Phase 1, goals/activities, read-practice-feedback-revision, incorrect retries,
  retained private history, fresh OTP login, second-owner denial, CSRF and unsupported routes.
  Desktop practice/mobile revision screenshots were inspected; overflow assertions passed.
- Eight actual PracticeAttemptStarted/PracticeCompleted/RevisionScheduled/RevisionCompleted Kafka
  records matched stored event metadata, correlation and W3C headers; zero invalid/missing. Browser
  Jaeger checks found Gateway/Learning spans. Future Progress consumers are not claimed.
- All five schema-principal probes passed; the success-exit correction reran with exit zero.
  On October 16, stopped containers restarted without rebuilding/resetting volumes: seven goals,
  five activities (including browser fixtures), two completed practices and two completed revisions
  persisted; pending outbox and failed migrations both zero. Tested/image/deployed JAR hash remains
  aeb263b5a97eb7ed54dc5f0e10849a6d38c7448f32baf354a871041de89bbe66.
- Grype 0.119.0 refreshed normally to valid DB built 2026-10-15T06:30:36Z. Learning image repository
  digest/all nine layers match; 72 findings: 2 Critical/15 High/39 Medium/15 Low/1 Unknown, 13 Java.
  Six newly reported tuples were reviewed using vendor advisories, source and Maven dependency tree
  in RISK-012. Frontend digest/all seven layers match; 51 findings: 0 Critical/17 High/25 Medium/9 Low,
  no new tuples versus its reviewed baseline. All npm image matches are in bundled global npm,
  not app production dependencies; current production audit again zero. No suppression or claim
  of clean security. RISK-012/018/020 and hosted CI/email delivery limitations remain open.

Evidence directory now also contains browser-passed/, browser-report/, test-summary.json,
runtime-images.json, schema-isolation-rerun.log, kafka-trace-propagation.json, retained-before/after,
resume-state.txt, complete Learning/frontend image scans and separate security-review JSON reports.
Local readiness is complete; general practice authoring, additional question types, relationship/group
scope and advanced revision remain documented extensions. No known functional failure or owner
decision blocks Phase 3. AGENTS.md 100 automatically opens Assessment; see its new phase note.
No staging, commits, pushes or attribution changes were made.
