# learner-service

The platform's Learner Profile owner — first new business service built in Phase 1
(docs/project-management/02-phase-notes/phase-01-learner-curriculum-library.md). Deliberately
separate from `authentication-service`'s `users` (AGENTS.md §7-9: `User != Learner`): a learner can
exist and use the platform fully independently of school/organisation membership.

## Responsibilities (this first slice)

- Owns `learner_schema.learners` — the Learner Profile (`userId` external reference to
  Authentication, `status`, `educationLevelReference`, `preferredLanguage`).
- Self-service only: `POST/GET/PATCH /api/v1/learners/me`, resolved from the caller's validated
  JWT `userId` claim — no cross-learner access yet (that's Organisation Service's relationship
  model once it exists, not something to invent here).
- Commits version-1 `LearnerCreated` intent to `learner_schema.outbox_events` in the same
  transaction as profile creation, then publishes to `education.learner.events` asynchronously.
  Kafka unavailability does not turn a committed profile into a lost event.

## Not yet implemented (tracked in the Phase 1 phase note, not silently skipped)

- Learner Preferences (separate key/value entity per docs/platform/07-data-architecture-database-design.md §19).
- Full Phase 1 content/browser journey (existing Curriculum and Library services are partial).
- Any cross-learner or admin view of learner profiles.

## Project structure

```
src/main/java/com/nilechainlabs/learner/
  LearnerServiceApplication.java
  config/      SecurityConfig
  controller/  LearnerController (self-service /api/v1/learners/me)
  service/     LearnerService
  security/    JwtDecoderFactory, JwtAuthenticationConverterFactory
  exception/   BusinessException, ConflictException, ResourceNotFoundException, ErrorResponse, GlobalExceptionHandler
  kafka/       EventPublisher, OutboxPublisher, OutboxScheduler, KafkaTopicConstants, KafkaHeaderConstants
  events/      LearnerCreatedEvent
  model/ repository/  learners entity + repository
  dto/         Request/response payloads
```

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `LEARNER_SERVICE_PORT` | `8082` | HTTP port |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5432` / `education_platform_db` | Postgres connection (schema: `learner_schema`) |
| `DB_USER` / `DB_PASS` | `learner_service_db_user` / *(required)* | Own-schema Postgres credentials; Compose injects `LEARNER_DB_PASSWORD` |
| `JWT_SECRET` | *(required)* | Shared HS512 secret used to validate every platform JWT |
| `EUREKA_URL` | `http://discovery-service:8761/eureka/` | Eureka registry |
| `KAFKA_BROKERS` | `localhost:9092` | Kafka bootstrap servers |

## Running locally

```bash
mvn spring-boot:run
```

Requires Postgres, Kafka, and Discovery Service reachable at the configured hosts, plus
`JWT_SECRET` and `DB_PASS` set. Apply the documented
[database provisioning](../infra/postgres/README.md) before first startup; runtime credentials
grant access only to the learner-owned schema in the tested local database.

## Testing

```bash
mvn clean verify
```

Unit tests (`LearnerServiceTest`) run without any external dependency. The Spring context boot
test (`LearnerServiceApplicationTests`) uses Testcontainers Postgres and is skipped automatically
if Docker isn't available (`disabledWithoutDocker = true`).

`TransactionalOutboxTest` uses actual PostgreSQL transactions with a controlled Kafka producer:
profile/intent rollback, unavailable-broker retries, stable event identity after acknowledgement
and database rollback, isolation of uncommitted intent, and concurrent publisher claims.
`CorrelationIdFilterTest` verifies bounded request metadata and restoration of thread context.

The publisher polls every second (`app.outbox.poll-delay-ms`), claiming up to 20 eligible rows
per poll in separate transactions. Failed sends stay pending, with backoff capped at 60 seconds;
they are not discarded. Publication is at least once. Library must tolerate redelivery after a
broker acknowledgement followed by database failure. See the
[event recovery runbook](../docs/project-management/06-phase-01-event-recovery-runbook.md).
