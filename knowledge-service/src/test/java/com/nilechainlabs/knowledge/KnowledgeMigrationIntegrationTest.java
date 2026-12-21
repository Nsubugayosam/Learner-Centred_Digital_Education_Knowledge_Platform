package com.nilechainlabs.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nilechainlabs.knowledge.config.KnowledgeMigrations;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Rehearse the actual administrator script with populated original schemas and histories. */
@Testcontainers
class KnowledgeMigrationIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @Test
  void retainsEveryRowAndHistoryRejectsMixedStateAndCanRunTwice() throws Exception {
    var dataSource = new DriverManagerDataSource(postgres.getJdbcUrl(),
        postgres.getUsername(), postgres.getPassword());
    var jdbc = new JdbcTemplate(dataSource);
    for (String module : new String[] {"curriculum", "library"}) {
      Flyway.configure().dataSource(dataSource).schemas(module + "_schema")
          .defaultSchema(module + "_schema").locations("classpath:db/" + module).load().migrate();
    }
    jdbc.execute("""
        INSERT INTO curriculum_schema.subjects VALUES
          ('20000000-0000-0000-0000-000000000001',null,'Retained','KEEP','PUBLISHED',now(),now(),null);
        INSERT INTO library_schema.resources VALUES
          ('40000000-0000-0000-0000-000000000001','ARTICLE','Retained','','PUBLISHED','en',
           'AUTHENTICATED',now(),now());
        INSERT INTO library_schema.reader_states VALUES
          (gen_random_uuid(),gen_random_uuid(),'40000000-0000-0000-0000-000000000001','p:2',35,now());
        INSERT INTO library_schema.bookmarks VALUES
          (gen_random_uuid(),gen_random_uuid(),'40000000-0000-0000-0000-000000000001','p:1','Private',now());
        CREATE ROLE knowledge_service_db_user LOGIN PASSWORD 'test-only' NOINHERIT;
        CREATE SCHEMA knowledge_schema AUTHORIZATION knowledge_service_db_user;
        REVOKE ALL ON SCHEMA public FROM PUBLIC;
        REVOKE CREATE,TEMPORARY ON DATABASE test FROM PUBLIC;
        """);
    Map<String, String> before = snapshot(jdbc, false);
    String migration = Files.readString(Path.of("../infra/postgres/consolidate-knowledge.sql"));
    jdbc.execute("CREATE TABLE knowledge_schema.subjects (id integer)");
    assertThatThrownBy(() -> jdbc.execute("BEGIN; " + migration + " COMMIT;"))
        .hasMessageContaining("Mixed Knowledge migration state");
    // A new connection verifies rollback preserved both original domains.
    assertThat(snapshot(jdbc, false)).isEqualTo(before);
    jdbc.execute("DROP TABLE knowledge_schema.subjects"); // disposable collision fixture only
    jdbc.execute("BEGIN; " + migration + " COMMIT;");
    assertThat(snapshot(jdbc, true)).isEqualTo(before);
    jdbc.execute("BEGIN; " + migration + " COMMIT;");
    assertThat(snapshot(jdbc, true)).isEqualTo(before);
    var restricted = new DriverManagerDataSource(postgres.getJdbcUrl()
        + "&currentSchema=knowledge_schema", "knowledge_service_db_user", "test-only");
    new KnowledgeMigrations().knowledgeMigrationStrategy()
        .migrate(Flyway.configure().dataSource(restricted).load());
    assertThat(snapshot(jdbc, true)).isEqualTo(before);
    var module = new JdbcTemplate(restricted);
    assertThat(module.queryForObject("SELECT count(*) FROM reader_states", Integer.class)).isEqualTo(1);
    jdbc.execute("CREATE SCHEMA private_identity; CREATE TABLE private_identity.users(id integer)");
    assertThatThrownBy(() -> module.queryForList("SELECT * FROM private_identity.users"))
        .hasRootCauseMessage("ERROR: permission denied for schema private_identity\n  Position: 15");
    assertThat(jdbc.queryForObject("""
        SELECT count(*) FROM pg_constraint c JOIN pg_class a ON a.oid=c.conrelid
        JOIN pg_class b ON b.oid=c.confrelid WHERE c.contype='f' AND a.relnamespace<>b.relnamespace
        """, Integer.class)).isZero();
  }

  private Map<String, String> snapshot(JdbcTemplate jdbc, boolean moved) {
    var result = new LinkedHashMap<String, String>();
    for (String module : new String[] {"curriculum", "library"}) {
      String schema = moved ? "knowledge_schema" : module + "_schema";
      String[] tables = module.equals("curriculum")
          ? new String[] {"subjects", "concepts", "curriculum_frameworks", "education_levels",
              "learning_outcomes", "concept_relationships", "flyway_schema_history"}
          : new String[] {"resources", "resource_curriculum_mappings", "learner_projections",
              "reader_states", "bookmarks", "books", "editions", "resource_files", "highlights",
              "resource_annotations", "flyway_schema_history"};
      for (String table : tables) {
        String physical = moved && table.equals("flyway_schema_history")
            ? "flyway_" + module + "_history" : table;
        result.put(module + "." + table, jdbc.queryForObject("SELECT md5(coalesce("
            + "string_agg(row_to_json(t)::text,'' ORDER BY row_to_json(t)::text),'')) FROM "
            + schema + "." + physical + " t", String.class));
      }
    }
    return result;
  }
}
