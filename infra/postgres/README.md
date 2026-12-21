# Service database permissions

Implements the existing schema-per-service architecture and RISK-016 correction, supporting
SR-DATA-001. The physical database remains `education_platform_db`; only the six active services
are provisioned. No domain table definition is introduced by this infrastructure step.

| Runtime service | Database login / schema owner | Owned schema | Injected password |
|---|---|---|---|
| Authentication | `authentication_service_db_user` | `identity_schema` | `AUTH_DB_PASSWORD` |
| Learner | `learner_service_db_user` | `learner_schema` | `LEARNER_DB_PASSWORD` |
| Knowledge | `knowledge_service_db_user` | `knowledge_schema` | `KNOWLEDGE_DB_PASSWORD` |
| Learning | `learning_service_db_user` | `learning_schema` | `LEARNING_DB_PASSWORD` |
| Learner Progress | `learner_progress_service_db_user` | `learner_progress_schema` | `LEARNER_PROGRESS_DB_PASSWORD` |
| AI | `ai_service_db_user` | `ai_schema` | `AI_DB_PASSWORD` |

The `pgvector` extension (ADR 0005) is installed once into `public` (the conventional,
un-scoped location — its own operator/cast functions would otherwise trip the "unexpected
service objects" ownership guard if installed inside a managed schema), and `ai_service_db_user`
is granted bare `USAGE` on `public` so its own migrations can reference `public.vector(...)` by
qualified name. No other role receives this grant, and no table/sequence/function access on
`public` is granted to anyone — `public` has no tables.

Populate the distinct password variables in ignored `.env` alongside the existing JWT secret;
the example file deliberately leaves them empty. `POSTGRES_ADMIN_PASSWORD` is required only for
PostgreSQL and its one-shot infrastructure jobs; retain the actual existing administrator password
when adopting an existing volume, since changing an environment variable does not rotate a stored
PostgreSQL password. `DB_PASS` has no application default. Runtime
services receive only their own password and never the provisioning administrator credentials.
The existing local administrator password was retained and moved to ignored environment injection;
no administrator rotation was performed. Production secret management/rotation and restricted
network exposure remain deployment work, not verified here.

## Startup order

1. PostgreSQL becomes healthy on its existing named volume.
2. `authentication-database-migrations` uses the existing Authentication image's standalone
   `AuthenticationDatabaseMigrationMain` entrypoint. It starts no HTTP/business service and
   runs only the existing identity Flyway migrations as the infrastructure administrator.
   This preserves immutable V1: its `CREATE SCHEMA IF NOT EXISTS` statement requires database
   CREATE even when the schema already exists. Runtime roles never receive that privilege.
3. `postgres-permissions-init` executes this directory's script/SQL against the same database.
   One transaction with an advisory lock creates/reuses the five logins, transfers existing
   schemas/tables/sequences to their documented owner and applies grants. Passwords are read from
   the provisioning process environment, escaped as SQL data, stored as SCRAM verifiers, and not echoed.
   Session-local SQL logging guards protect password statements; no global logging setting changes.
4. All five runtime services wait for successful provisioning. Their own Flyway startup validates
   the retained history and handles their remaining owned migrations using restricted credentials.

Normal fresh startup is `docker compose up -d --build`. The migration step and Authentication
runtime share the same explicitly named image; build Authentication before running provisioning
jobs separately. The active phase note records the local verified-JAR/uncompressed-export workaround
for Docker build failures; that does not replace the standard service Dockerfiles.

## Permission boundaries and retained data

Each login has CONNECT to this database and USAGE/CREATE within its own schema, including the
ownership needed for Flyway DDL. It has no superuser, database/role-creation, replication, bypass-RLS
or inherited-role authority. Database CREATE/TEMP and schema/object PUBLIC grants are removed in
this database; other service logins have no owned-schema access. Future functions/types also have
their normally public privileges removed. PostgreSQL's cumulative
[PUBLIC/role grants](https://www.postgresql.org/docs/16/sql-grant.html) require explicit revocation;
selecting a search path alone is insufficient.

Ownership adoption preserves rows, indexes, sequence positions and Flyway history. It never uses
global `REASSIGN OWNED`, drops a schema/table, resets a volume, edits an applied migration or repairs
checksums. Repeated provisioning uses the supplied credentials; deliberate credential changes must
be coordinated with recreation of the affected runtime service.

The current-phase scope accepts only the five listed application schemas, existing administrator
or expected service owners, ordinary/partitioned tables, indexes and sequences, and service logins
with no role memberships or elevated flags. Unexpected owners, roles, schemas, views, routines or
custom types stop provisioning for review rather than being silently changed. Extend this bounded
manifest/ownership handling when a documented later phase requires it. The identity migration
entrypoint likewise refuses unexpected identity owners before applying migrations.

## Verification

`DatabaseIsolationProvisioningTest` uses disposable PostgreSQL 16 with the actual scripts and
all five services' real Flyway migrations. It verifies fresh restricted migration/startup, own
CRUD/sequence use, cross-schema read/write/DDL denial, denied role switching/public-schema access,
safe quoted-password handling, future function/type privileges, retained rows/history/ownership,
idempotent reprovisioning, missing credentials and unexpected authority/owner rejection.

Use `scripts/verification/database-schema-isolation.ps1` for the retained local stack after
successful provisioning and service recreation. Its disposable DDL/CRUD probes are rolled back;
it prints no passwords or domain row contents. The phase note distinguishes disposable-test
evidence, retained-stack evidence, and remaining deployment limits.
# Knowledge consolidation cutover (CHG-019 / ADR 0002)

Active application ownership is Authentication/identity_schema, Learner/learner_schema,
Knowledge/knowledge_schema and Learning/learning_schema. Legacy Curriculum/Library roles are kept
with NOLOGIN solely for rollback; restoring their login must be an explicit rollback step.

1. Stop the previous Curriculum and Library writers/consumer. Preserve their containers until the
   replacement passes verification. Do not remove volumes. Take a private `pg_dump -Fc` backup and
   verify it can restore into a disposable database.
2. Capture `scripts/verification/knowledge-retention.sql` output as the administrator. It emits only
   table counts and sorted row hashes, including both original Flyway histories.
3. Rehearse provisioning on a disposable restored copy. `provision-service-users.sh` now requires
   KNOWLEDGE_DB_PASSWORD instead of separate Curriculum/Library runtime passwords. It invokes
   `consolidate-knowledge.sql` inside its transaction after creating the restricted Knowledge role.
4. The migration takes bounded exclusive table locks, rejects unexpected/mixed objects, moves
   tables/indexes/owned sequences without copying rows, renames only Flyway history tables/indexes,
   and transfers ownership. Applied migration SQL/checksums are immutable. Empty old schemas remain
   as rollback evidence; old roles have no access to moved tables. No destructive reset or repair.
5. Repeat the retention probe immediately after provisioning and require identical output. Start
   Knowledge; both histories must validate, services register and Gateway browse/reader APIs pass.
   Only then retire the old containers. Re-run provisioning and schema-isolation probes.
6. If the guarded transaction fails it rolls back. If application validation fails after commit,
   keep writers stopped and investigate before retrying. A rollback before new writes can reverse
   each table move/history rename and restore the recorded original owners; verify against the
   before hashes. Never restore a snapshot over newer writes without reconciliation/owner approval.

Backup evidence must remain ignored and private. Fresh installs run the preserved module migrations
directly in knowledge_schema. Assessment was never deployed separately and uses Learning V5.

