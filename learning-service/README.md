# Learning Service

Phase 2 independent goals, activities, practice and revision, preserving learner independence.
Authority: roadmap sections 39-48, service design Learning ownership, data architecture sections
56-60 and API design section 20. This service owns `learning_schema`; it does not own learner
identity, official grades or mastery. Authentication, Gateway and Discovery are reused.

## API contract

All routes require the existing Authentication access token with a valid `userId` claim.

| Route | Request | Result |
|---|---|---|
| `POST /api/v1/learning/goals` | Required nonblank `title` (max 200); optional `description` (max 4000) and ISO `targetDate` | 201, persisted goal |
| `GET /api/v1/learning/goals?limit=50&offset=0` | Limit 1-100, offset >= 0 | 200, own goals ordered newest first with stable ID tie-breaker |

Responses contain `id`, `learnerId`, `title`, `description`, `targetDate`, `createdByUserId`,
`createdAt` and `updatedAt`. The backend sets identity and timestamps. Unknown body fields are
rejected; organisation membership is not required. Goal text is private and is not sent to Kafka.
No goal lifecycle, teacher assignment or GoalCreated event is claimed by this initial slice.

No local learner projection returns 409 `LEARNER_NOT_PROJECTED` with `Retry-After: 2`; the caller
should create a learner profile if absent, then retry after asynchronous propagation. Invalid
requests return safe 400 responses without rejected values; absent/invalid identity returns 401.
Unsupported paths are denied. Direct backend APIs accept bearer tokens; browser cookie/origin
handling remains the existing frontend proxy's responsibility when integrated.

## Identity and database boundaries

The service consumes `LearnerCreated` version 1 from `education.learner.events`, including the
existing legacy replay format. Its own consumer group starts at the earliest retained offset.
It projects user-to-learner IDs locally, acknowledges after commit, ignores unrelated events,
retries transient failures and confirms publication to the existing learner DLT before recovery.
The consumer/recovery logic follows the existing Library implementation. Replaying the same
identity is idempotent; conflicting identity mappings never overwrite the established projection.
Historical identities whose events are no longer retained require a controlled replay/backfill;
never compensate with cross-schema SQL. Verify retained-event coverage during deployment.

Flyway expects a pre-provisioned `learning_schema` owned by `learning_service_db_user` with no
other schema privileges. Runtime requires `DB_PASS` and `JWT_SECRET`; optional host/database,
Kafka, Eureka, tracing and port configuration matches existing services. Default internal port
is 8085, with no host-published port. CHG-015 extends the existing guarded provisioning to the
fifth service, with `LEARNING_DB_PASSWORD` injected only into provisioning and Learning. Compose
starts the service after successful provisioning, Kafka and Discovery health. Gateway handles
`/api/v1/learning/**`; the frontend allowlists the implemented goal methods and shows My goals
inside My learning. See the phase note for executed deployment verification and its limits.

## Verification

Run `mvn -B -ntp clean verify` with Docker available. Disposable PostgreSQL tests run migrations
as a restricted role and verify persistence, ownership, privacy under Boot debug, invalid input,
projection lag, replay and database denial. Unit contract tests cover event validation and
acknowledgement ordering. Seven additional real Kafka/PostgreSQL tests cover duplicate and legacy
events, concurrent projection, transient failure, exhausted retry/DLT metadata, unsupported
versions/corrected replay and failed-DLT offset protection. Tests fail rather than skip without Docker.
The goal HTTP tests use Spring Security's authenticated JWT test principal; invalid bearer-token
rejection exercises the configured decoder. Real Authentication-to-Gateway-to-Learning browser
and Jaeger evidence is recorded separately; it cannot be inferred from these isolated tests.

See the active Phase 2 phase note for executed results, remaining integration work and the
existing RISK-012/018/020 dependency/artifact/deployment limitations.

## Independent activities and sessions (CHG-016)

`POST /api/v1/learning/activities` accepts `activityType` (`READING` or `GUIDED_LEARNING`),
optional `conceptId` and `resourceId`. Ownership is always resolved from the token and local
learner projection. References are logical IDs, not a grant of access to curriculum/content.
Organisation, coach, assigned owner and caller timestamps are not accepted in this personal slice.

`GET /api/v1/learning/activities` lists own activities with the same bounded `limit`/`offset`
convention as goals. `GET /api/v1/learning/activities/{id}` includes its session if started.
`PATCH /api/v1/learning/activities/{id}` accepts only `status`: PLANNED -> ACTIVE -> COMPLETED.
Repeating the current state is harmless; skipped/backward transitions return 409 without retry
advice. Unknown/other-owned IDs return the same 404. Only learner-projection lag has Retry-After.

Starting opens one session and queues LearningActivityStarted; completion closes it and queues
LearningActivityCompleted. Activity/session/intent writes commit atomically. Row locks prevent
concurrent duplicate transitions. Own-schema outbox publication reuses the inspected Learner
retry/order/acknowledgement design, with Learning metrics and standard correlation/trace headers.
Infrastructure provisions `education.learning.events`; applications do not create it. No official
grade, mastery, practice result or RevisionCompleted fact is inferred from this lifecycle.

Additional integration tests use restricted PostgreSQL and real Kafka to exercise owner isolation,
concurrent commands, invalid transitions, schema timestamp constraints, atomic rollback, source
manifest consistency, stable retry, and broker acknowledgement followed by transaction rollback.
Browser/runtime/image evidence and any remaining failures are in the Phase 2 note.

## Practice and revision (CHG-017)

Implements SR-LNG-006/007/008/009/011 and FR-077-080/107/109 in the existing schema.
`GET /api/v1/learning/practice-sets` lists published sets, optionally filtered by `conceptId`.
`POST /api/v1/learning/practice-sets/{id}/attempts` opens another numbered personal attempt.
`GET /api/v1/learning/practice-attempts` lists own history (optional `practiceSetId`);
`GET /api/v1/learning/practice-attempts/{id}` returns its summary, questions, latest feedback and
last 100 responses. Lists use `limit` 1-100 and nonnegative `offset`. Answer keys are never returned.

`POST /api/v1/learning/practice-attempts/{id}/responses` accepts `itemId` and numeric `answer`
(up to 12 integer/eight fractional digits, optional minus). Each retry appends private feedback.
`POST /api/v1/learning/practice-attempts/{id}/complete` requires every question to have a response;
the server counts the latest correct answers. Incorrect answers do not prevent completion.
Completed attempts cannot receive more responses; start another attempt to practise again.
Completion is row-locked/idempotent and atomically queues PracticeCompleted. Starting queues
PracticeAttemptStarted. Payloads contain logical IDs and completion score/times, never answers.
Practice feedback is not an official grade or a declaration of mastery.

`POST /api/v1/learning/revision` accepts `conceptId` and ISO `scheduledAt`; `GET` lists the
owner's activities. `POST /api/v1/learning/revision/{id}/complete` records explicit completion,
including before the planned time if the learner revises early. RevisionScheduled/RevisionCompleted
use the same transactional outbox. Repeated completion emits no additional intent. References
are logical IDs, not access grants. No automatic reminders, Progress recommendations or assignments.

Optional local fixture: `APP_SEED_STARTER_PRACTICE=true` (Compose) adds three original numeric
linear-equation exercises for the existing curriculum concept. It is disabled by default and
under `prod`. Published set/item IDs identify immutable versions; seed reruns never update them.
Changed educational content must use new set/item identities and a new version, preserving old
attempts. This initial slice has no public content-authoring API and introduces no Assessment bank.

`PracticeRevisionIntegrationTest` verifies known answers, retries/history, server scores, private
ownership, forged fields, concurrent transitions, rollback when outbox insertion fails and bounded
queries using real restricted PostgreSQL. See the phase note for current runtime/browser results.
# Assessment module (CHG-019)

Assessment now runs inside this deployment under `com.nilechainlabs.learning.assessment`.
It exclusively owns formal question versions and future official results; practice remains formative.
The migrated first slice provides GET/POST `/api/v1/assessments/questions`, requiring the actual
Authentication-issued `ASSESSMENT:CREATE` authority and canonical user identity. Author-private
answer keys are never learner response DTOs. Role labels alone grant no authoring permission.
The never-deployed Assessment V1 becomes Learning V5 with `assessment_questions` and
`assessment_question_versions`; applied Learning V1-V4 remain unchanged. The twelve original
signed-token/ownership/privacy/atomicity tests move with the code. There is no new service, schema,
dependency or topic. Assessment lifecycle/submission/marking remains Phase 3 work.

