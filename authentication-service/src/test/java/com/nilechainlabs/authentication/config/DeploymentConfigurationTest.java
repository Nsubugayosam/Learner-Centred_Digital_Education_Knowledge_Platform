package com.nilechainlabs.authentication.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.FileSystemResource;

class DeploymentConfigurationTest {

  @Test
  void deploymentGuardsRequestLoggingAndPreservesNormalTwoFactorDefault() throws Exception {
    Path config = Path.of("src/main/resources/application.yml");
    assertThat(Files.isRegularFile(config)).isTrue();
    var properties = new YamlPropertySourceLoader()
        .load("deployment", new FileSystemResource(config)).getFirst();

    assertThat(properties.getProperty("logging.level.org.springframework.web")).isEqualTo("INFO");
    assertThat(properties.getProperty("app.security.enable-2fa"))
        .isEqualTo("${ENABLE_2FA_AUTH:true}");
    assertThat(properties.getProperty("spring.datasource.username"))
        .isEqualTo("${DB_USER:authentication_service_db_user}");
    assertThat(properties.getProperty("spring.datasource.password")).isEqualTo("${DB_PASS}");
  }

  @Test
  void deploymentRestrictsAllRuntimePrincipalsAndOrdersInfrastructureProvisioning() throws Exception {
    var loader = new YamlPropertySourceLoader();
    var compose = loader.load("compose", new FileSystemResource("../docker-compose.yml")).getFirst();
    String[][] services = {
        {"authentication-service", "authentication_service_db_user", "identity_schema", "AUTH_DB_PASSWORD"},
        {"learner-service", "learner_service_db_user", "learner_schema", "LEARNER_DB_PASSWORD"},
        {"curriculum-service", "curriculum_service_db_user", "curriculum_schema", "CURRICULUM_DB_PASSWORD"},
        {"library-service", "library_service_db_user", "library_schema", "LIBRARY_DB_PASSWORD"},
        {"learning-service", "learning_service_db_user", "learning_schema", "LEARNING_DB_PASSWORD"}
    };
    for (String[] service : services) {
      String prefix = "services." + service[0];
      assertThat(compose.getProperty(prefix + ".environment.DB_USER")).isEqualTo(service[1]);
      assertThat((String) compose.getProperty(prefix + ".environment.DB_PASS"))
          .startsWith("${" + service[3] + ":?");
      assertThat(compose.getProperty(prefix + ".environment.PGPASSWORD")).isNull();
      assertThat(compose.getProperty(prefix + ".depends_on.postgres-permissions-init.condition"))
          .isEqualTo("service_completed_successfully");
      var application = loader.load(service[0], new FileSystemResource(
          "../" + service[0] + "/src/main/resources/application.yml")).getFirst();
      assertThat(application.getProperty("spring.datasource.username"))
          .isEqualTo("${DB_USER:" + service[1] + "}");
      assertThat(application.getProperty("spring.datasource.password")).isEqualTo("${DB_PASS}");
      assertThat(application.getProperty("spring.flyway.default-schema")).isEqualTo(service[2]);
    }
    assertThat(compose.getProperty("services.authentication-database-migrations.image"))
        .isEqualTo(compose.getProperty("services.authentication-service.image"));
    assertThat(compose.getProperty("services.postgres-permissions-init.depends_on."
        + "authentication-database-migrations.condition")).isEqualTo("service_completed_successfully");
  }
}
