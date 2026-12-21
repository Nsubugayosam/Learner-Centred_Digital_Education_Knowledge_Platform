package com.nilechainlabs.authentication.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

/** Exercises SR-DATA-001 credentials and retained migration ownership on real PostgreSQL 16. */
@Testcontainers(disabledWithoutDocker = true)
class DatabaseIsolationProvisioningTest {

  private record Service(String directory, String schema, String role, String password) {}

  private static final List<Service> SERVICES = List.of(
      new Service("authentication-service", "identity_schema", "authentication_service_db_user",
          "TestAuth'Quoted7!;StillData"),
      new Service("learner-service", "learner_schema", "learner_service_db_user", "TestLearner9!"),
      new Service("knowledge-service", "knowledge_schema", "knowledge_service_db_user", "TestKnowledge9!"),
      new Service("learning-service", "learning_schema", "learning_service_db_user", "TestLearning9!"),
      new Service("learner-progress-service", "learner_progress_schema",
          "learner_progress_service_db_user", "TestProgress9!"));

  @Container
  private final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withDatabaseName("education_platform_db")
      .withUsername("postgres")
      .withPassword("TestAdminOnly9!")
      .withEnv("PGDATABASE", "education_platform_db")
      .withEnv("PGUSER", "postgres")
      .withEnv("PGPASSWORD", "TestAdminOnly9!")
      .withEnv("AUTH_DB_PASSWORD", SERVICES.get(0).password())
      .withEnv("LEARNER_DB_PASSWORD", SERVICES.get(1).password())
      .withEnv("KNOWLEDGE_DB_PASSWORD", SERVICES.get(2).password())
      .withEnv("LEARNING_DB_PASSWORD", SERVICES.get(3).password())
      .withEnv("LEARNER_PROGRESS_DB_PASSWORD", SERVICES.get(4).password())
      .withCopyFileToContainer(MountableFile.forHostPath(Path.of(
          "../infra/postgres/provision-service-users.sh").toAbsolutePath()), "/permissions/provision-service-users.sh")
      .withCopyFileToContainer(MountableFile.forHostPath(Path.of(
          "../infra/postgres/provision-service-users.sql").toAbsolutePath()), "/permissions/provision-service-users.sql")
      .withCopyFileToContainer(MountableFile.forHostPath(Path.of(
          "../infra/postgres/consolidate-knowledge.sql").toAbsolutePath()), "/permissions/consolidate-knowledge.sql");

  @Test
  void freshDatabaseMigratesUsingRestrictedLoginsAndRejectsCrossSchemaAccess() throws Exception {
    // The original identity V1 schema statement requires administrator privilege. Keep it immutable.
    AuthenticationDatabaseMigrationMain.migrate(url("identity_schema"),
        postgres.getUsername(), postgres.getPassword());
    provisionSuccessfully();
    for (Service service : SERVICES) {
      migrate(service, service.role(), service.password());
    }
    for (Service service : SERVICES) {
      try (Connection connection = connect(service)) {
        assertThat(query(connection, "SELECT current_user")).isEqualTo(service.role());
        assertThat(query(connection, "SELECT rolsuper OR rolcreatedb OR rolcreaterole OR "
            + "rolreplication OR rolbypassrls OR rolinherit FROM pg_roles WHERE rolname = current_user"))
            .isEqualTo("f");
        execute(connection, "CREATE TABLE isolation_probe (id BIGSERIAL PRIMARY KEY, note TEXT)");
        assertThat(query(connection, "INSERT INTO isolation_probe(note) VALUES ('own') RETURNING id"))
            .isEqualTo("1");
        execute(connection, "UPDATE isolation_probe SET note = 'updated' WHERE id = 1");
        assertThat(query(connection, "SELECT note FROM isolation_probe WHERE id = 1")).isEqualTo("updated");
        execute(connection, "DELETE FROM isolation_probe WHERE id = 1");
        execute(connection, "CREATE FUNCTION future_probe() RETURNS INTEGER LANGUAGE SQL AS 'SELECT 1'");
        execute(connection, "CREATE TYPE isolation_status AS ENUM ('READY')");
        for (Service other : SERVICES) {
          if (other.equals(service)) {
            continue;
          }
          assertDenied(connection, "SELECT * FROM " + other.schema() + "." + history(other) + "");
          assertDenied(connection, "UPDATE " + other.schema() + ".flyway_schema_history SET success = false");
          assertDenied(connection, "CREATE TABLE " + other.schema() + ".intrusion (id INTEGER)");
          assertDenied(connection, "SET ROLE " + other.role());
        }
        assertDenied(connection, "CREATE TABLE public.intrusion (id INTEGER)");
        assertDenied(connection, "CREATE SCHEMA intrusion");
        assertDenied(connection, "CREATE ROLE intrusion");
        assertDenied(connection, "SET ROLE postgres");
      }
    }
    try (Connection admin = admin()) {
      for (Service service : SERVICES) {
        for (Service other : SERVICES) {
          if (!other.equals(service)) {
            assertThat(query(admin, "SELECT has_function_privilege('" + other.role() + "', '"
                + service.schema() + ".future_probe()', 'EXECUTE')")).isEqualTo("f");
            assertThat(query(admin, "SELECT has_type_privilege('" + other.role() + "', '"
                + service.schema() + ".isolation_status', 'USAGE')")).isEqualTo("f");
          }
        }
      }
    }
  }

  @Test
  void existingDataHistoryAndSequenceSurviveOwnershipAdoptionAndRepeatedProvisioning()
      throws Exception {
    for (Service service : SERVICES) {
      migrate(service, postgres.getUsername(), postgres.getPassword());
      try (Connection admin = admin()) {
        execute(admin, "CREATE TABLE " + service.schema()
            + ".retained_probe (id BIGSERIAL PRIMARY KEY, note TEXT)");
        execute(admin, "INSERT INTO " + service.schema() + ".retained_probe(note) VALUES ('retained')");
      }
    }
    provisionSuccessfully();
    provisionSuccessfully();
    for (Service service : SERVICES) {
      migrate(service, service.role(), service.password());
      try (Connection connection = connect(service)) {
        assertThat(query(connection, "SELECT note FROM retained_probe WHERE id = 1")).isEqualTo("retained");
        assertThat(query(connection, "INSERT INTO retained_probe(note) VALUES ('new') RETURNING id"))
            .isEqualTo("2");
        assertThat(query(connection, "SELECT pg_get_userbyid(nspowner) FROM pg_namespace WHERE nspname = '"
            + service.schema() + "'")).isEqualTo(service.role());
        assertThat(query(connection, "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
            + "WHERE n.nspname = '" + service.schema() + "' AND pg_get_userbyid(c.relowner) <> current_user"))
            .isEqualTo("0");
      }
    }
  }

  @Test
  void unexpectedOwnerAbortsWithoutChangingDataOrCreatingServiceRoles() throws Exception {
    try (Connection admin = admin()) {
      execute(admin, "CREATE ROLE unexpected_owner");
      execute(admin, "CREATE SCHEMA knowledge_schema AUTHORIZATION unexpected_owner");
      execute(admin, "CREATE TABLE knowledge_schema.retained_probe (note TEXT)");
      execute(admin, "INSERT INTO knowledge_schema.retained_probe VALUES ('retained')");
    }
    assertThat(provision().getExitCode()).isNotZero();
    try (Connection admin = admin()) {
      assertThat(query(admin, "SELECT note FROM knowledge_schema.retained_probe")).isEqualTo("retained");
      assertThat(query(admin, "SELECT pg_get_userbyid(nspowner) FROM pg_namespace WHERE nspname = 'knowledge_schema'"))
          .isEqualTo("unexpected_owner");
      assertThat(query(admin, "SELECT count(*) FROM pg_roles WHERE rolname LIKE '%_service_db_user'"))
          .isEqualTo("0");
    }
  }

  @Test
  void elevatedOrMemberServiceRoleRequiresReview() throws Exception {
    try (Connection admin = admin()) {
      execute(admin, "CREATE ROLE authentication_service_db_user LOGIN NOINHERIT SUPERUSER");
    }
    assertThat(provision().getExitCode()).isNotZero();
    try (Connection admin = admin()) {
      assertThat(query(admin, "SELECT count(*) FROM pg_namespace WHERE nspname LIKE '%_schema'"))
          .isEqualTo("1"); // information_schema only; no application schema was created.
      execute(admin, "ALTER ROLE authentication_service_db_user NOSUPERUSER");
      execute(admin, "GRANT postgres TO authentication_service_db_user");
    }
    assertThat(provision().getExitCode()).isNotZero();
  }

  @Test
  void missingCredentialFailsBeforeDatabaseChanges() throws Exception {
    var result = postgres.execInContainer("env", "AUTH_DB_PASSWORD=", "/bin/sh",
        "/permissions/provision-service-users.sh");
    assertThat(result.getExitCode()).isNotZero();
    try (Connection admin = admin()) {
      assertThat(query(admin, "SELECT count(*) FROM pg_roles WHERE rolname LIKE '%_service_db_user'"))
          .isEqualTo("0");
    }
  }

  @Test
  void missingLearningCredentialCannotPartiallyProvisionRoles() throws Exception {
    var result = postgres.execInContainer("env", "LEARNING_DB_PASSWORD=", "/bin/sh",
        "/permissions/provision-service-users.sh");
    assertThat(result.getExitCode()).isNotZero();
    try (Connection admin = admin()) {
      assertThat(query(admin, "SELECT count(*) FROM pg_roles WHERE rolname LIKE '%_service_db_user'"))
          .isEqualTo("0");
    }
  }

  @Test
  void missingLearnerProgressCredentialCannotPartiallyProvisionRoles() throws Exception {
    var result = postgres.execInContainer("env", "LEARNER_PROGRESS_DB_PASSWORD=", "/bin/sh",
        "/permissions/provision-service-users.sh");
    assertThat(result.getExitCode()).isNotZero();
    try (Connection admin = admin()) {
      assertThat(query(admin, "SELECT count(*) FROM pg_roles WHERE rolname LIKE '%_service_db_user'"))
          .isEqualTo("0");
    }
  }

  @Test
  void identityMigrationRejectsUnexpectedOwnerBeforeTouchingData() throws Exception {
    try (Connection admin = admin()) {
      execute(admin, "CREATE ROLE unexpected_owner");
      execute(admin, "CREATE SCHEMA identity_schema AUTHORIZATION unexpected_owner");
      execute(admin, "CREATE TABLE identity_schema.retained_probe (note TEXT)");
      execute(admin, "INSERT INTO identity_schema.retained_probe VALUES ('retained')");
    }
    assertThrows(IllegalStateException.class, () -> AuthenticationDatabaseMigrationMain.migrate(
        url("identity_schema"), postgres.getUsername(), postgres.getPassword()));
    try (Connection admin = admin()) {
      assertThat(query(admin, "SELECT note FROM identity_schema.retained_probe")).isEqualTo("retained");
      assertThat(query(admin, "SELECT to_regclass('identity_schema.users') IS NULL")).isEqualTo("t");
    }
  }

  private ExecResult provision() throws Exception {
    return postgres.execInContainer("/bin/sh", "/permissions/provision-service-users.sh");
  }

  private void provisionSuccessfully() throws Exception {
    var result = provision();
    String diagnostic = result.getStderr();
    for (Service service : SERVICES) {
      diagnostic = diagnostic.replace(service.password(), "<test-secret>");
      assertThat(result.getStdout()).doesNotContain(service.password());
      assertThat(result.getStderr()).doesNotContain(service.password());
    }
    assertThat(result.getExitCode()).as("Provisioning stderr: %s", diagnostic).isZero();
  }

  private String history(Service service) {
    return service.directory().equals("knowledge-service") ? "flyway_curriculum_history" : "flyway_schema_history";
  }

  private void migrate(Service service, String username, String password) {
    if (service.directory().equals("knowledge-service")) {
      for (String module : new String[] {"curriculum", "library"}) {
        Flyway.configure().dataSource(url(service.schema()), username, password)
            .schemas(service.schema()).defaultSchema(service.schema())
            .table("flyway_" + module + "_history").baselineOnMigrate(true).baselineVersion("0")
            .locations("filesystem:" + Path.of("..", service.directory(), "src/main/resources/db", module))
            .load().migrate();
      }
      return;
    }
    Flyway.configure().dataSource(url(service.schema()), username, password)
        .schemas(service.schema()).defaultSchema(service.schema()).createSchemas(true)
        .locations("filesystem:" + Path.of("..", service.directory(), "src/main/resources/db/migration"))
        .load().migrate();
  }

  private String url(String schema) {
    return postgres.getJdbcUrl() + (postgres.getJdbcUrl().contains("?") ? "&" : "?")
        + "currentSchema=" + schema;
  }

  private Connection connect(Service service) throws SQLException {
    return DriverManager.getConnection(url(service.schema()), service.role(), service.password());
  }

  private Connection admin() throws SQLException {
    return DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
  }

  private static void execute(Connection connection, String sql) throws SQLException {
    try (var statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private static String query(Connection connection, String sql) throws SQLException {
    try (var statement = connection.createStatement(); var result = statement.executeQuery(sql)) {
      assertThat(result.next()).isTrue();
      return result.getString(1);
    }
  }

  private static void assertDenied(Connection connection, String sql) {
    SQLException failure = assertThrows(SQLException.class, () -> execute(connection, sql));
    assertThat(failure.getSQLState()).isEqualTo("42501");
  }
}
