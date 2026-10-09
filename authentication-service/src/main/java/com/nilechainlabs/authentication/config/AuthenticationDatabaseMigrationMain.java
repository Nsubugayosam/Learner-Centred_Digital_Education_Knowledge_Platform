package com.nilechainlabs.authentication.config;

import java.sql.DriverManager;
import java.sql.SQLException;
import org.flywaydb.core.Flyway;

/** Infrastructure-only entrypoint for immutable identity migrations before permission adoption. */
public final class AuthenticationDatabaseMigrationMain {

  private AuthenticationDatabaseMigrationMain() {}

  /** Runs from the existing artifact without starting HTTP or identity business services. */
  public static void main(String[] args) throws SQLException {
    String database = required("PGDATABASE");
    if (!"education_platform_db".equals(database)) {
      throw new IllegalArgumentException(
          "Migration provisioning is restricted to education_platform_db");
    }
    String url = "jdbc:postgresql://" + required("PGHOST") + ":" + required("PGPORT")
        + "/" + database + "?currentSchema=identity_schema";
    migrate(url, required("PGUSER"), required("PGPASSWORD"));
  }

  static void migrate(String url, String username, String password) throws SQLException {
    try (var connection = DriverManager.getConnection(url, username, password);
        var statement = connection.createStatement()) {
      try (var result = statement.executeQuery(
          "SELECT rolsuper FROM pg_roles WHERE rolname = current_user")) {
        if (!result.next() || !result.getBoolean(1)) {
          throw new IllegalStateException(
              "Infrastructure migration requires its administrator principal");
        }
      }
      String ownershipQuery = "SELECT count(*) FROM pg_namespace WHERE nspname = 'identity_schema' "
          + "AND pg_get_userbyid(nspowner) NOT IN (current_user, 'authentication_service_db_user')";
      try (var result = statement.executeQuery(ownershipQuery)) {
        result.next();
        if (result.getInt(1) != 0) {
          throw new IllegalStateException(
              "Identity schema ownership requires review before migration");
        }
      }
      String objectQuery = "SELECT count(*) FROM pg_class c "
          + "JOIN pg_namespace n ON n.oid = c.relnamespace "
          + "WHERE n.nspname = 'identity_schema' AND pg_get_userbyid(c.relowner) "
          + "NOT IN (current_user, 'authentication_service_db_user')";
      try (var result = statement.executeQuery(objectQuery)) {
        result.next();
        if (result.getInt(1) != 0) {
          throw new IllegalStateException(
              "Identity object ownership requires review before migration");
        }
      }
    }
    Flyway.configure().dataSource(url, username, password)
        .schemas("identity_schema").defaultSchema("identity_schema")
        .locations("classpath:db/migration").load().migrate();
  }

  private static String required(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Missing provisioning environment variable: " + name);
    }
    return value;
  }
}
