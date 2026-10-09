# authentication-service

The platform's Identity/Authentication Service — the only service that owns users, roles,
permissions, sessions, and login history. It mints and validates every platform JWT, and
implements the platform's RBAC model: three standing roles (`SUPER_ADMIN`, `ADMIN`, `USER`) and a
fixed `RESOURCE:ACTION` permission catalog (`USER:*`, `ROLE:*`, `PERMISSION:*`, `PROFILE:*`,
`NOTIFICATION:VIEW_OWN`, `AUDIT:VIEW`, `SYSTEM_CONFIG:VIEW`). It has no knowledge of learner
profiles, organisation membership, or coaching relationships — that domain logic belongs to future
services (Learner, Organisation), kept deliberately separate from Authentication's roles
(AGENTS.md §7-8, §86: Role ≠ Relationship).

## Responsibilities

- Authentication: email/password + OTP login, JWT issuance (HS512, minimal claims —
  `sub`/`userId`/`username`/`authorities`/`roles`), refresh-token rotation with reuse detection,
  logout.
- Self-service password flows: forgot/reset/change password, backed by a configurable local
  password policy (`app.password-policy.*`).
- Session management: list/revoke own sessions, admin-visible login history.
- Users/Roles/Permissions/Role-Permissions/User-Roles CRUD, bulk user import, effective-permissions
  lookup, CSV export of the permission matrix/role members/login history.
- Publishes identity domain events (`UserLoggedInEvent`, `PasswordChangedEvent`,
  `UserStatusChangedEvent`, `UserRoleAssignedEvent`/`RevokedEvent`, `RoleCreatedEvent`,
  `RoleStatusChangedEvent`, `SuspiciousTokenReuseEvent`, ...) to Kafka
  (`education.identity.events`) and outbound notification requests to `education.notification.events` —
  Kafka is the only backend service-to-service communication mechanism per this platform's
  architecture, no direct REST calls between services.
- Answers `USER_BY_ID`/`USERS_BY_ROLE`/`USERS_ALL`/`ROLES_ALL`/`PERMISSIONS_ALL` identity lookups
  over Kafka (`ServiceQueryConsumer`) so other services never need a direct DB read or REST call
  into this one.
- Seeds the platform's bootstrap floor on every boot, including prod (`SuperAdminBootstrapInitializer`):
  the permission catalog, the three standing roles, and two super-admin accounts.

## Project structure

```
src/main/java/com/nilechainlabs/authentication/
  AuthenticationServiceApplication.java
  config/      JwtUtils, SecurityConfig, CacheConfig, JpaAuditingConfig,
               SuperAdminBootstrapInitializer, DemoDataInitializer
  controller/  AuthController (auth/users/roles/permissions/role-permissions/user-roles),
               ExportController (CSV export)
  service/     AuthService, UserService, RoleService, PermissionService, RolePermissionService,
               UserRoleService, SessionService, LoginHistoryService, PasswordPolicyService
  security/    JwtAuthenticationConverterFactory, JwtDecoderFactory, JwtClaimsSupport,
               RequestContext, SchedulerLockExempt
  exception/   ErrorResponse, BusinessException, ConflictException, ResourceNotFoundException,
               AccountNotActiveException, GlobalExceptionHandler
  kafka/       KafkaConfig, EventPublisher, KafkaTopicConstants, KafkaHeaderConstants,
               AbstractServiceQueryConsumer, ServiceQueryEvent, ServiceQueryConsumer
  events/      Domain event payload classes published via EventPublisher
  model/ dao/ repository/   users, roles, permissions, role_permissions, user_roles,
               auth_sessions, login_history — plain JPA entities + repository/DAO pairs
  dto/         Request/response payloads
```

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `AUTH_SERVICE_PORT` | `8081` | HTTP port |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5432` / `education_platform_db` | Postgres connection (schema: `identity_schema`) |
| `DB_USER` / `DB_PASS` | `authentication_service_db_user` / *(required)* | Own-schema Postgres credentials; Compose injects `AUTH_DB_PASSWORD` |
| `JWT_SECRET` | *(required)* | Shared HS512 secret used to sign/validate every platform JWT |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` (7d) | Refresh-token lifetime |
| `EUREKA_URL` | `http://discovery-service:8761/eureka/` | Eureka registry |
| `KAFKA_BROKERS` | `localhost:9092` | Kafka bootstrap servers |
| `SUPERADMIN_1_EMAIL` / `_PASSWORD`, `SUPERADMIN_2_EMAIL` / `_PASSWORD` | dev-safe defaults | The two bootstrap super-admin accounts (no defaults in prod) |
| `SEED_DEMO_DATA` | `true` | Seeds one demo user for `ADMIN` and one for `USER` (`!prod` only) |
| `OTP_EXPIRY_SECONDS` | `300` | OTP validity window |
| `ENABLE_2FA_AUTH` | `true` | Require OTP on login |
| `MAX_FAILED_ATTEMPTS` / `FAILED_ATTEMPT_WINDOW_MINUTES` / `LOCK_DURATION_MINUTES` | `5` / `15` / `15` | Account lockout policy |
| `MAX_ACTIVE_SESSIONS` | `3` | Oldest session auto-revoked past this limit |
| `PASSWORD_MIN_LENGTH` / `_MIN_UPPERCASE` / `_MIN_LOWERCASE` / `_MIN_DIGITS` / `_MIN_SPECIAL_CHARS` | `8`/`1`/`1`/`1`/`1` | Local password policy |

## Running locally

```bash
mvn spring-boot:run
```

Requires Postgres and Kafka reachable at the configured hosts, plus `JWT_SECRET` and `DB_PASS` set.
Apply the documented [database provisioning](../infra/postgres/README.md) before first startup.
Its standalone migration entrypoint uses this service's existing artifact/immutable Flyway SQL
as an infrastructure job; administrator credentials are absent from the runtime service.

## Testing

```bash
mvn clean verify
```

Unit/mock tests (services, JWT, scheduler-lock ArchUnit guard) run without any external
dependency. Repository-level tests (`DeletionBehaviourTest`, `StatusCheckConstraintTest`,
`RolePermissionsAutoPopulationTest`, `ForcePasswordChangePersistenceTest`) and the Spring context
boot test use Testcontainers Postgres and are skipped automatically if Docker isn't available
(`disabledWithoutDocker = true`).

Invalid request fields return HTTP 400 with `errorCode: VALIDATION_FAILED`; `details.fieldErrors`
contains field names and constraint codes, never rejected values or constraint messages.
Missing/malformed JSON bodies return HTTP 400 `INVALID_REQUEST_BODY`. The existing error envelope,
valid-signup response and authentication policy are preserved. Spring Web logging stays at INFO
because its DEBUG diagnostics can print request records and validation exceptions with passwords.
The privacy regression tests explicitly enable Boot debug mode to exercise this guard.

For the running local Compose stack, execute:

```powershell
& ./scripts/verification/authentication-validation-privacy.ps1
```

This checks safe error responses, valid signup, the normal OTP challenge, anonymous access denial,
Gateway/Authentication logs and a Jaeger validation trace. It creates one local test user and an
OTP challenge without changing 2FA settings or printing credentials, logs or trace contents.
