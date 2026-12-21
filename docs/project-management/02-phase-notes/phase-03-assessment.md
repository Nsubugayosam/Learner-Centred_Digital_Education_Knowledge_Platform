# Phase 3 - Assessment

**Status:** IN_PROGRESS. **Opened:** 2026-10-16 automatically after verified Phase 2.

## Authority and reconstructed state

Phase 2's checklist and phase note record the completed independent local journey. Roadmap 49-56
explicitly introduces assessment-service. No Assessment service, schema provisioning, runtime route
or frontend exists yet at opening. The existing Learning practice implementation remains separate.
Relevant reading: service design 69-78, data design 69-78, API design 21, security 51-53/131,
event design 73, SRS FR-082-091 and RTM SR-ASM-001-008. No Laboratory/commercial work is in scope.

Authentication already signs HS512 tokens with userId, authorities and roles. Domain permissions
are not automatically seeded by its platform bootstrap. Existing permission-management APIs remain
the authority for registering/assigning ASSESSMENT permissions. Assessment will enforce explicit
permission strings and ownership; neither a role label nor a browser-supplied context grants access.

## CHG-018 first bounded task

Implement a backend-only numeric question create/list slice in the documented service/schema.
Reuse existing Java/Spring/JDBC/Flyway/security/observability conventions and dependency versions.
Initial question/version rows are Assessment-owned, private to their author, and available only with
ASSESSMENT:CREATE. Exact version identities preserve the basis for later published assessments.
External concept/outcome references are logical UUIDs, not cross-schema FKs or permission grants.

Do not confuse completion of this slice with Phase 3 completion. Remaining work includes question-bank
grouping, assessment authoring/publication/version rules, access windows/attempt limits/AI policy,
owner-scoped autosave/submission, automated or authorised marking, authoritative result publication,
outbox/events, provisioning/Gateway/frontend integration, and real browser/network-interruption tests.
The Phase 3 exit is a real assessment with a valid authoritative result (roadmap 56).

## Current verification and risks

Implementation is starting; no Assessment tests or deployment are claimed yet. RISK-012/018/020
remain open from the reviewed baseline; follow artifact integrity and current vulnerability review.
There is no owner decision blocking this scope. Preserve all existing uncommitted work and do not
stage/commit/push. Update this note with executed evidence and the next action after the bounded task.

## Owner-approved boundary change during authoring (2026-10-16)

CHG-019 supersedes the standalone Assessment deployment described at opening. Assessment is now
an internal Learning module. The interrupted standalone `mvn verify` finished with 12 passing tests
and zero failures/errors/skips; it was never deployed. Those tests and the question-authoring code
are being migrated together. The original V1 was never applied to a retained database; it becomes
Learning V5 with assessment-prefixed tables. Full consolidated verification is pending.
See 09-service-consolidation.md for the migration map, evidence gates and exact continuation point.

## CHG-019 consolidation verification complete (2026-10-20)

All documented verification/cutover gates passed: Maven verify (knowledge-service 51/51,
learning-service 58/58), the already-executed database migration confirmed intact, full 10-service
Compose startup, correct Gateway/Eureka/Jaeger routing, Kafka preserved-offset and live-event proof,
the full 16-case Playwright regression suite, and an image security review showing no new
Critical/High finding from consolidation. Full evidence is in 09-service-consolidation.md. Two items
were disclosed rather than hidden: a `--remove-orphans` sequencing deviation (low practical impact,
recorded) and, at the time, an untracked, fully-superseded `assessment-service/` scaffold still on
disk pending the owner's decision. The owner has since approved its removal (2026-10-21); see
"CHG-019 fully closed" below.

**Next action:** resume the CHG-018 question-authoring verification inside Learning's `assessment`
module — confirm the ported `QuestionController`/`QuestionService`/V5 migration/
`QuestionAuthoringIntegrationTest` behave correctly in the consolidated deployment (not just in the
superseded standalone scaffold), then continue Phase 3's remaining scope: question-bank grouping,
assessment authoring/publication/version rules, access windows/attempt limits, owner-scoped
autosave/submission, marking, authoritative result publication, outbox/events, Gateway/frontend
integration and real browser/network-interruption tests.

## CHG-018 live runtime verification in the consolidated deployment (2026-10-20)

Beyond the 12/12 Maven integration test already passing (`QuestionAuthoringIntegrationTest`,
confirmed re-run under consolidation), the question-authoring slice was exercised live through the
Gateway against the running consolidated stack, since no `ASSESSMENT:CREATE`-permissioned account
previously existed on this retained database:

1. Logged in as the seeded `super.admin1` (default bootstrap credentials; real OTP read from
   `education.notification.events`) and used the existing Authentication admin APIs to create the
   `ASSESSMENT:CREATE` permission, create an `ASSESSMENT_AUTHOR` role holding it, and assign that
   role to a test learner. `user-roles` is not Gateway-routed, so this one call went directly to
   authentication-service's own port — the Gateway surface itself was otherwise used throughout.
2. Re-authenticated the test learner (real OTP) and confirmed the new JWT carries `ASSESSMENT:CREATE`
   alongside their existing `PROFILE`/`NOTIFICATION` authorities.
3. `POST /api/v1/assessments/questions` through the Gateway created a real NUMERIC draft question;
   `GET /api/v1/assessments/questions` returned exactly that draft, owner-scoped.
4. Confirmed the row in `learning_schema.assessment_questions` with correct `created_by_user_id`
   and `DRAFT` status — the consolidated schema/table rename did not break persistence.
5. Confirmed denial: no token returns 401; a second real account (`super.admin1`, who has
   `PERMISSION:MANAGE`/`ROLE:MANAGE` but not `ASSESSMENT:CREATE`) returns 403 on the same route —
   proving role/permission possession is checked per-authority, not inferred from any admin-like
   role, consistent with AGENTS.md's Role ≠ Relationship/Permission ≠ Entitlement invariants.

CHG-018's question-authoring backend is now confirmed working end-to-end (Gateway → Learning's
Assessment module → `learning_schema`) in the actual consolidated deployment, not only in the
superseded standalone scaffold or the Maven test sandbox. Remaining Phase 3 scope (question-bank
grouping, assessment authoring/publication/version rules, access windows/attempt limits,
owner-scoped autosave/submission, marking, authoritative result publication, outbox/events,
frontend integration and browser tests) is unchanged and still open.

## CHG-019 fully closed: obsolete assessment-service physically removed (2026-10-21)

Owner approved removal of the superseded, untracked `assessment-service/`. Before deleting it, a
fresh migration-safety check compared it against `learning-service`'s `assessment` module across
domain model, application logic, controller/API, database migration, Kafka contract, outbox logic,
security configuration, test, Testcontainers setup, observability configuration, environment
configuration and documentation. Nothing unique remained; full detail is in
09-service-consolidation.md's "Stale reference classification" and "Removal and post-deletion
regression" sections. The directory was deleted. A repository search found no active configuration
reference anywhere (`docker-compose.yml`, Gateway, environment files, scripts, CI, tests, active
architecture docs) — only historical/governance mentions remain, which are intentionally kept.

The full stack had stopped between sessions (host/Docker restart) and was brought back up with plain
`docker compose up -d` (no `--build`, no `--remove-orphans`). Post-deletion regression: learning-service
58/58 tests pass; the live assessment create/list API works unchanged through the Gateway with data
surviving the restart; Eureka/Jaeger show exactly the 5 real services with no stale entries; Compose
config validates; actuator health is `UP` and `/actuator/prometheus` correctly requires
`SYSTEM_CONFIG:VIEW` (secured, not broken). CHG-019 is VERIFIED and CLOSED. Phase 3 continues into
its next unfinished increment per the roadmap.

## Question Bank grouping implemented and verified (2026-10-21)

Roadmap item 50 (Question Bank) implemented as the next bounded Phase 3 increment, following the
same conventions as CHG-018: private, author-owned grouping of existing draft questions, reusing
the `ASSESSMENT:CREATE` authority rather than inventing a new permission for what is still part of
the authoring workflow.

**Implemented:** `V6__question_banks.sql` (`assessment_question_banks`,
`assessment_question_bank_items`, same-schema foreign keys only); `QuestionBankModels`/
`QuestionBankService`/`QuestionBankController` under `learning.assessment.questionbank`;
`POST`/`GET /api/v1/assessments/question-banks` and `POST`/`GET
/api/v1/assessments/question-banks/{bankId}/questions`; `SecurityConfig` extended with the same
`ASSESSMENT:CREATE` matchers. No Gateway change was needed — its existing `/api/v1/assessments/**`
wildcard route already covers the new paths.

**Tested:** `QuestionBankIntegrationTest` (7 cases) added to the existing Testcontainers/signed-JWT
pattern: owner creates a bank and adds their own question to it; adding the same question twice is
rejected (409) without duplication; another author cannot see or add to someone else's bank (404,
not information-leaking); an author cannot add another author's question to their own bank (404);
unauthenticated/unpermitted calls are denied (401/403); blank name and forged-ownership fields are
rejected (400, unknown-property deserialization failure); bank names are never logged.

**Verified:** `mvn -B -ntp clean verify` — 65/65 tests pass (58 existing + 7 new), zero
failures/errors/skips, 0 Checkstyle violations (enforced, not report-only, for this service). The
image was rebuilt and `learning-service` alone was recreated in the running Compose stack (no
`--build`/`--remove-orphans` on the other services); V6 applied cleanly alongside the existing
V1-V5 history. Live end-to-end through the Gateway: created a bank, added an existing owned draft
question to it, listed the bank (shows in the author's own list), listed its questions (shows the
added question), and confirmed the join-table row directly in `learning_schema`.

No Gateway, environment, CI or script change was required. No frontend/Playwright change: no
learner-facing UI exists yet for Assessment authoring (unchanged scope boundary from CHG-018).
Remaining Phase 3 scope: Assessment/Assessment Item (assembling a bank's questions into a published
assessment), access windows/attempt limits, owner-scoped autosave/submission, marking, authoritative
result publication, outbox/events (`AssessmentPublished`, `SubmissionStarted`, `SubmissionCompleted`,
`AssessmentMarked`, `ResultPublished`), and frontend/Playwright integration once a learner-facing
surface exists. Phase 3 exit criterion (roadmap 56) remains: a learner completes a real assessment
and receives a valid authoritative result.

## Assessment assembly and publication implemented and verified (2026-10-21)

Roadmap items 50/52 (Assessment, Assessment Item, "Create Assessment → Publish") implemented as the
next bounded increment: an author assembles their own draft questions into a typed
(QUIZ/TEST/ASSIGNMENT) assessment and publishes it once. Publication is one-way — a published
assessment's items become immutable rather than deletable, and re-publishing is rejected.

**Implemented:** `V7__assessments.sql` (`assessment_assessments`, `assessment_assessment_items`,
same-schema foreign keys only, `UNIQUE(assessment_id, item_position)`); `AssessmentModels`/
`Service`/`Controller` under `learning.assessment.assembly`; `POST`/`GET /api/v1/assessments`,
`GET /api/v1/assessments/{id}`, `POST`/`GET /api/v1/assessments/{id}/items`,
`POST /api/v1/assessments/{id}/publish`. `SecurityConfig` extended with the same
`ASSESSMENT:CREATE` authority, ordered after the existing `questions`/`question-banks` literal
matchers so the new `/api/v1/assessments/*` wildcards cannot shadow them. No Gateway change needed.
The existing `QuestionAuthoringIntegrationTest` assertion that `POST /api/v1/assessments` was
unsupported was corrected to probe `/api/v1/assessments/submissions` instead, which genuinely
remains unimplemented — the old assertion was testing something that is no longer true once this
increment landed, not a regression.

**Tested:** `AssessmentAssemblyIntegrationTest` (9 cases): full assemble-and-publish happy path;
publishing with zero items rejected (409) and assessment stays DRAFT; a published assessment
rejects both further item additions and re-publication, items count unchanged; duplicate item add
rejected (409) without duplication; another author cannot see, add to, or publish someone else's
assessment (404s, not information-leaking); an author cannot add another author's question to
their own assessment (404); unauthenticated/unpermitted calls denied (401/403); blank title/invalid
type/forged `status` field rejected (400); titles never logged.

**Verified:** `mvn -B -ntp clean verify` — 74/74 tests pass (65 existing + 9 new), 0 Checkstyle
violations. Image rebuilt, `learning-service` alone recreated in the running stack; V7 applied
cleanly alongside V1-V6. Live end-to-end through the Gateway: created a QUIZ assessment, added an
owned draft question as an item, listed the item (position 1), published (status → PUBLISHED,
`publishedAt` set), confirmed re-publish correctly rejected with 409, and confirmed the row
directly in `learning_schema.assessment_assessments`.

**Remaining Phase 3 scope (unchanged in substance):** the learner-facing flow — start, answer,
autosave, submit, mark, result — plus outbox events (`AssessmentPublished`, `SubmissionStarted`,
`SubmissionCompleted`, `AssessmentMarked`, `ResultPublished`) and frontend/Playwright integration.
These require a learner-facing access model (who may attempt a published assessment, and under
what relationship/entitlement) that has not yet been designed — this is the next decision point to
work through, not merely the next bounded slice to copy the existing pattern onto.

## Owner decision: OPEN attempt-access policy, then learner attempt flow implemented (2026-10-21)

The owner resolved the access-model decision explicitly: see
[ADR 0003](../adr/0003-assessment-attempt-access-policy.md) and CHG-022. Attempt access is modelled
as an explicit `AttemptAccessPolicy` (`OPEN` supported now; `ASSIGNMENT_REQUIRED`/
`ORGANISATION_SCOPED`/`COACHING_SCOPED` reserved, unimplemented, fail-closed) rather than a silent
"published means open forever" assumption. For this phase, any authenticated user with a valid
learner profile may attempt any PUBLISHED assessment — no organisation, educator or coaching
relationship required, consistent with the platform's independent-learner principle (AGENTS.md
9-10, 61). Authoring ownership is untouched: publication changes attempt access, not edit access.

**Implemented:** `V8__assessment_attempts.sql`; `AttemptModels`/`Service`/`Controller` under
`learning.assessment.attempt`; `GET /api/v1/assessments/published`,
`POST /api/v1/assessments/{id}/attempts`, `GET /api/v1/assessments/attempts[/{id}]`,
`POST .../attempts/{id}/responses` (autosave, upsert-latest-answer), `POST .../submit` (auto-grades
NUMERIC and moves STARTED→SUBMITTED→GRADED in one transaction, since both states are reached
atomically until a manually-marked question type exists). No question/version snapshotting:
publication immutability plus single-version questions already guarantee stable attempt content,
so a snapshot table would duplicate an invariant that already holds. `SecurityConfig`'s new
`.authenticated()` matchers for the learner-facing literal paths (`published`, `attempts`) had to
be declared *before* the existing `ASSESSMENT:CREATE` wildcard matchers for
`/api/v1/assessments`/`/api/v1/assessments/*`, since Spring Security matches in declaration order
and those literals would otherwise be swallowed by the stricter wildcard rule first.

**Unresolved product rules, recorded rather than silently finalised:** attempt limit is exactly
one per learner per assessment (`UNIQUE(learner_id, assessment_id)` — the minimum safe default,
since no formal attempt-limit policy exists yet); result release is immediate/automatic (no
"grading complete" vs. "released to learner" distinction exists yet, so FR-090's "where assessment
policy allows" has no policy to consult — the simplest documented behaviour is used).

**Tested:** `AttemptIntegrationTest` (7 cases) — critically, the platform-invariant test the owner
required: an authenticated user with a learner profile, no organisation membership, no educator
assignment, and (separately) **no `ASSESSMENT:CREATE` authority at all** successfully attempts an
OPEN PUBLISHED assessment. Also: DRAFT assessments 404 to non-owners (existence not leaked); the
full happy path grades automatically with zero answer-key leakage in the response body or captured
logs; a GRADED attempt rejects further response mutation and rejects re-starting; incomplete
submission (not every item answered) is rejected; another learner's attempt returns 404, never a
cross-learner read.

**Verified:** `mvn -B -ntp clean verify` — 81/81 tests, 0 Checkstyle violations (enforced). Image
rebuilt, `learning-service` recreated in the running stack; V8 applied cleanly alongside V1-V7.
**Live end-to-end through the Gateway**, using a brand-new real signup
(`independent.learner@example.com`) that never held `ASSESSMENT:CREATE`: real-OTP login, learner
profile created with no organisation field, discovered the published assessment via
`GET /api/v1/assessments/published`, started an attempt, answered via autosave, submitted, received
`GRADED` with score 1/1 and per-item `correct:true` — with no `expectedAnswer`/`explanation` ever
present in any response — and confirmed both the attempt and response rows directly in
`learning_schema.assessment_attempts`/`assessment_attempt_responses`.

**Remaining Phase 3 scope:** manual marking for any future non-auto-gradable question type, and
frontend/Playwright integration once a learner-facing UI exists. Phase 3 exit criterion (roadmap
56) — a learner completes a real assessment and receives a valid authoritative result — is now
substantively met at the API layer for the OPEN/NUMERIC/auto-marked case; it is not yet exercised
through a browser.

## Assessment domain events implemented and verified (2026-10-22, CHG-023)

SR-ASM-007/roadmap 54 required `AssessmentPublished`, `SubmissionStarted`, `SubmissionCompleted`,
`AssessmentMarked` and `ResultPublished`. These were wired into the existing `LearningEventWriter`
transactional outbox already used by Goal/Activity/Practice/Revision — no new infrastructure, just
calling the same `fact(...)` method at the publish/start/submit transition points in
`AssessmentService`/`AttemptService`. `start()` only fires `SubmissionStarted` for a genuinely new
attempt, never when idempotently resuming one already STARTED. `submit()` fires
`SubmissionCompleted` → `AssessmentMarked` → `ResultPublished` in one transaction, consistent with
ADR 0003's immediate-result-release decision. Payloads carry only safe aggregate identifiers and
the numeric score, never `expectedAnswer`/`explanation`.

Both existing integration tests were extended with outbox-row assertions (event type, aggregate
type, payload shape, no answer-key leakage). Full `mvn -B -ntp clean verify`: 81/81 tests, 0
Checkstyle violations. Live-verified by publishing a fresh assessment and running a complete
attempt through the Gateway against the running stack, then reading the real
`education.learning.events` Kafka topic directly: all five event types were present with correct
`aggregateType` (`Assessment` for publication, `AssessmentAttempt` for the attempt lifecycle),
correct payload fields, and no answer-key content in the wire envelope. SR-ASM-007 is now
IMPLEMENTED and VERIFIED.

## Learner-facing UI and Playwright journey implemented and verified (2026-10-22, CHG-024)

Roadmap 55 (Assessment Playwright Tests) and SR-ASM-004's browser-journey requirement are now
satisfied. `AssessmentCatalogue`/`AssessmentAttempt` were built mirroring `Practice.tsx`'s existing
pattern exactly — same `useApi`/`api` client, same `Feedback` component, same panel styling — at
`/assessments` and `/assessments/[id]`, linked from `/learn`. The platform API proxy's allowlist
was extended with only the learner-facing OPEN routes; every authoring route
(`questions`, `question-banks`, assessment create/items/publish) was deliberately left out, since
no authoring UI exists and the proxy must not widen their exposure.

No authoring UI exists, so the new `tests/phase-03-assessment.spec.ts` provisions a real published
assessment itself: it logs into the seeded `super.admin1` account directly against the live
Gateway (discovering the host-mapped port at runtime via `docker port`, never hardcoding it),
creates the `ASSESSMENT:CREATE` permission/role if not already present, signs up a fresh author
account, assigns the role, and uses that real author token to create/assemble/publish one
question. This is real backend provisioning, not a stub or mock — the same admin workflow
performed manually during CHG-018/022 verification, just automated.

The test then drives the actual browser: a fresh independent-learner signup (no organisation, no
educator relationship) discovers the assessment on `/assessments`, starts an attempt, answers via
autosave, submits, and sees the graded result (score, per-item correct/incorrect) — with assertions
that `expectedAnswer`/`explanation` never appear in the page, the API responses, or the captured
`SubmissionStarted`/`SubmissionCompleted`/`AssessmentMarked`/`ResultPublished` Kafka events. It also
confirms the one-attempt limit (409 on restart), cross-learner denial (404), and that the proxy's
allowlist excludes every authoring route (404, not merely 401/403).

One transient cold-start timeout occurred on the first chromium run (inside the generic, already-
passing `signup()` helper) and did not reproduce on rerun — recorded as a flake, not a defect.
Full existing Playwright suite rerun afterward: 20/20 passed across desktop and mobile Chromium,
confirming zero regression from the proxy allowlist change. `npm run typecheck`/`lint`/`build` all
clean. Image rebuilt, `frontend` recreated in the running stack.

**Phase 3 exit criterion (roadmap 56) is now met end-to-end through a real browser** for the
OPEN/NUMERIC/auto-marked case: an independent learner with no organisation or educator relationship
completes a real assessment and receives a valid authoritative result. Remaining scope is narrow:
manual marking (no non-auto-gradable question type exists yet to need it) and any future authoring
UI (deliberately out of scope — authoring stays API-only by design for now, not a product gap).

## Assessment response interruption follow-up, 2026-11-19 (CHG-080)

The earlier browser journey verified a successful response save but did not exercise the temporary
network interruption explicitly named by SR-ASM-004. A new case in `phase-03-assessment.spec.ts`
provisions a real published assessment, interrupts only the learner's response-save request,
checks that the typed answer remains visible while the server still has no answer and submission
stays disabled, then retries, reloads and submits the recovered answer. TypeScript, targeted ESLint
and Playwright discovery passed locally. The live browser run is not yet recorded: the stack is
stopped, other project containers occupy its default ports, and this host is discharging at 24%.
The issue register already records low-battery throttling of earlier long browser runs. This
follow-up is IMPLEMENTED as a test, not VERIFIED for the interruption journey. Phase 8 remains
paused by owner direction.

### 2026-12-18 isolated-stack verification

The deferred `SR-ASM-004` interruption case now passed desktop and mobile Chromium (2/2,
15.7 s) against the isolated `education-impl` stack. It used a real published Assessment and
verified aborted save, retained input, unsaved server state, retry, reload and official submission.
The first run could not find the old fixed Gateway container; the shared test helper now accepts
`E2E_COMPOSE_PROJECT`. The next run reached the intended aborted-save notice but used an ambiguous
alert locator; the assertion now targets that notice. Frontend lint and typecheck passed afterward.
The November status above is historical; this specific interruption case is now browser-verified.
