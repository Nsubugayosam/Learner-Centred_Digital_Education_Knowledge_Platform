# Knowledge Service

One Spring Boot deployment contains the existing Curriculum and Library modules (ADR 0002 / CHG-019).
Learner remains independent. Curriculum owns published knowledge structure; Library owns resources,
private object-backed content, reading state, bookmarks, highlights and annotations. Reading and
completion do not declare mastery. Existing public routes remain `/api/v1/curriculum/**` and
`/api/v1/library/**`, reached through the Gateway. Eureka/telemetry use `knowledge-service`.

Java packages are `com.nilechainlabs.knowledge.curriculum` and `.library`, retaining the existing
controller/service/repository/model conventions. Shared deployment configuration lives in `.config`.
Modules do not import each other's persistence internals. `ModuleBoundaryTest` enforces the current
absence of cross-module imports; introduce an explicit application interface if integration is needed.

One restricted `knowledge_service_db_user` owns `knowledge_schema`. Curriculum V1-V2 and Library
V1-V3 SQL files are byte-identical to their applied predecessors. Their separate Flyway histories
are `flyway_curriculum_history` and `flyway_library_history`. A version-zero baseline on a fresh
shared schema skips no domain migration. Existing histories are migrated intact, not baselined.
See [cutover procedure](../infra/postgres/README.md) before starting against an existing database.

The Library module consumes `education.learner.events` idempotently with the existing retry/DLT
handler. `library-service-group` is deliberately retained as the durable consumer-group identity;
changing a deployment name must not lose committed offsets. DLT telemetry identifies Knowledge.
No new Kafka topic or internal messaging hop was introduced. Object keys, file checksums/versions
and reader anchors remain unchanged. S3 credentials stay server-side.

Run `mvn -B -ntp verify` and `mvn -B -ntp dependency:tree`. Docker is required for PostgreSQL/S3
integration tests. Tests retain Curriculum browse, Library privacy/ownership/content and Kafka
reliability coverage. `KnowledgeMigrationIntegrationTest` rehearses populated-schema consolidation,
hash/history preservation, atomic failure, repeat execution and restricted runtime access.
Historical inherited Checkstyle violations are reported; Learning remains strictly enforced.

Production security readiness is separate from local capability verification; tracked image and
dependency risks remain in the risk register. No production-readiness claim follows from consolidation.
