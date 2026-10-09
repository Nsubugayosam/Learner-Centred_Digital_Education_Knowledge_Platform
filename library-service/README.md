# library-service

Owns the Resource Catalogue (docs/platform/07-data-architecture-database-design.md §43-50).
Third new business service built in Phase 1 — completes the independent-learner "discover a
resource" step (AGENTS.md §96).

## Responsibilities (this first slice)

- Owns `library_schema.resources` and `library_schema.resource_curriculum_mappings`.
  `resource_curriculum_mappings.concept_id` is an external logical reference to
  curriculum-service's `concepts.id` — no cross-schema FK, and no synchronous call to
  curriculum-service to validate it either (AGENTS.md §27, §29).
- Public, read-only discovery: `GET /api/v1/library/resources?conceptId=...`,
  `GET /api/v1/library/resources/{id}`.
- Self-service (authenticated) reading state: `PUT`/`GET /api/v1/library/resources/{id}/reader-state`,
  `POST /api/v1/library/resources/{id}/bookmarks`, `GET /api/v1/library/bookmarks`,
  `DELETE /api/v1/library/bookmarks/{bookmarkId}` (204 for an owned bookmark; 404 for an unknown
  or another learner's bookmark). Every method
  resolves "the current learner" from the caller's own `userId` JWT claim via a local
  `learner_projections` table — see `ReaderService`'s javadoc.
- Consumes learner-service's `LearnerCreated` events (`education.learner.events`) to maintain that
  local `userId → learnerId` projection — the documented "interested consumers create local
  projections" pattern (docs/platform/05-system-architecture.md), not a synchronous call to
  learner-service (AGENTS.md §28-29). See `LearnerProjectionConsumer`.
- Seeds one demo Resource in non-prod profiles. Deliberately does **not** seed a demo mapping —
  see `DemoDataInitializer`'s javadoc for why wiring two independently-seeded services' demo data
  together at startup isn't done that way here.

## Not yet implemented

- `Book`, `Edition`, `Author`/`Publisher`, `ResourceFile` entities (§46-49).
- `Highlight`, `ResourceAnnotation`, `ReadingHistory` (§53-55).
- Object storage integration for actual resource *content* delivery — reader-state/bookmarks
  track position in a resource, but there is no file/content storage yet to read from.
- Any admin/authoring endpoints — all write endpoints here are self-service only.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `LIBRARY_SERVICE_PORT` | `8084` | HTTP port |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5432` / `education_platform_db` | Postgres connection (schema: `library_schema`) |
| `DB_USER` / `DB_PASS` | `library_service_db_user` / *(required)* | Own-schema Postgres credentials; Compose injects `LIBRARY_DB_PASSWORD` |
| `JWT_SECRET` | *(required)* | Shared HS512 secret, enforced on personal reading-state/bookmark routes |
| `EUREKA_URL` | `http://discovery-service:8761/eureka/` | Eureka registry |
| `SEED_DEMO_DATA` | `true` | Seeds one demo Resource (`!prod` only) |

## Running locally

```bash
mvn spring-boot:run
```

Set `JWT_SECRET` and `DB_PASS`, and apply the documented
[database provisioning](../infra/postgres/README.md) before first startup. Kafka-fed learner
projections and personal reader state remain in `library_schema` under this service's principal.

## Testing

```bash
mvn clean verify
```

Real local API/Kafka verification (PowerShell, from the repository root):

```powershell
& ./scripts/verification/phase-01-reader-api.ps1
```

This requires the running Compose stack, its Mathematics/Algebra demo catalogue with a mapped
resource, and an isolated password-only authentication verification session. The script creates
two local test accounts, verifies their Kafka-fed learner projections, saves/resumes reading
state, and checks bookmark create/list/removal plus anonymous and cross-learner denial. Generated
credentials and tokens stay in memory. Restore normal 2FA configuration after the verification
session. The retained mapping used for handover verification is recorded in the Phase 1 note;
the demo initializer does not provision it on a fresh database.

`GET /api/v1/library/resources` requires `conceptId`; missing or malformed parameters return
400 `INVALID_REQUEST_PARAMETER`.

Learner projections accept the documented `LearnerCreated` integer version 1 envelope and
retained legacy `LearnerCreatedEvent` string version `"1.0"` (or unversioned legacy fixtures).
Atomic database uniqueness makes matching duplicates safe; conflicting identity records are
rejected. The listener acknowledges after the projection transaction commits. Transient failures
have two retries; invalid contracts are recovered directly to `education.learner.events.dlt`.
Source offsets advance only after confirmed dead-letter publication. This topic is explicitly
provisioned by the infrastructure manifest; it has the same partition count as its source.

`LearnerEventReliabilityTest` uses embedded Kafka and Testcontainers PostgreSQL for duplicate,
concurrent, retry, dead-letter, source-offset, identity-conflict, and corrected-replay checks.
The [event recovery runbook](../docs/project-management/06-phase-01-event-recovery-runbook.md)
describes diagnostics, controlled replay, and the local broker-outage/API/tracing script.
