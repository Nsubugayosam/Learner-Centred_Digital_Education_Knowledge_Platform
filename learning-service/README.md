# Learning Service

Phase 2 independent goal backend, implementing SR-LNG-001 and preserving learner independence.
Authority: roadmap sections 39-48, service design Learning ownership, data architecture sections
56-60 and API design section 20. This service owns `learning_schema`; it does not own learner
identity, official grades or mastery. Authentication, Gateway and Discovery are reused.

## API contract

Both routes require the existing Authentication access token with a valid `userId` claim.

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
