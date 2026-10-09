# curriculum-service

Owns the Subject/Concept hierarchy (docs/platform/07-data-architecture-database-design.md §36-42).
Second new business service built in Phase 1.

## Responsibilities (this first slice)

- Owns `curriculum_schema.subjects` and `curriculum_schema.concepts` (self-referencing
  `parentConceptId` models the Subject → Topic → Concept hierarchy without a rigid separate Topic
  entity).
- Public, read-only browsing: `GET /api/v1/curriculum/subjects`,
  `/subjects/{id}/concepts` (top-level), `/concepts/{id}`, `/concepts/{id}/children`.
- Seeds one demo Subject ("Mathematics") with two demo Concepts in non-prod profiles
  (`DemoDataInitializer`) so the "browse subject → open concept" journey has real content to
  demonstrate against.

## Not yet implemented

- `CurriculumFramework`, `LearningOutcome`, `ConceptRelationship`, `CurriculumVersion` entities.
- Any authoring/publication workflow (content is currently only seeded via `DemoDataInitializer`
  in non-prod).
- Any write/admin endpoints — this slice is read-only; write endpoints must add their own
  authorization when built (see `SecurityConfig`'s javadoc).

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `CURRICULUM_SERVICE_PORT` | `8083` | HTTP port |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5432` / `education_platform_db` | Postgres connection (schema: `curriculum_schema`) |
| `DB_USER` / `DB_PASS` | `curriculum_service_db_user` / *(required)* | Own-schema Postgres credentials; Compose injects `CURRICULUM_DB_PASSWORD` |
| `JWT_SECRET` | *(required)* | Shared HS512 secret (JWT infra wired up but not yet enforced on any route) |
| `EUREKA_URL` | `http://discovery-service:8761/eureka/` | Eureka registry |
| `SEED_DEMO_DATA` | `true` | Seeds one demo Subject + 2 Concepts (`!prod` only) |

## Running locally

```bash
mvn spring-boot:run
```

Set `JWT_SECRET` and `DB_PASS`, and apply the documented
[database provisioning](../infra/postgres/README.md) before first startup.

## Testing

```bash
mvn clean verify
```
