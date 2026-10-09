# Phase 2 - Learning, Practice and Revision

**Status:** IN_PROGRESS. **Opened:** 2026-10-08. **Updated:** 2026-10-09.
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
