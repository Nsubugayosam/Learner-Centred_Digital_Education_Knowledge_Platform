package com.nilechainlabs.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.learning.exception.InvalidLearnerEventException;
import com.nilechainlabs.learning.service.LearnerProjectionService;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Actual restricted PostgreSQL migrations and HTTP ownership/validation enforcement. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false", "spring.kafka.listener.auto-startup=false",
    "management.tracing.enabled=false", "debug=true",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class GoalIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("learning-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> postgres.getJdbcUrl() + "&currentSchema=learning_schema");
    registry.add("spring.datasource.username", () -> "learning_test");
    registry.add("spring.datasource.password", () -> "test-only-learning-password");
  }

  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  private UUID user;
  private UUID learner;
  private static final String ROUTE = "/api/v1/learning/goals";

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM learning_goals");
    jdbc.update("DELETE FROM learner_projections");
    user = UUID.randomUUID();
    learner = UUID.randomUUID();
    projections.project(user, learner);
  }

  @Test
  void independentGoalPersistsAndRemainsPrivate() throws Exception {
    String body = mapper.writeValueAsString(Map.of("title", "  Improve algebra  ",
        "description", "Practise linear equations", "targetDate", "2026-12-31"));
    http.perform(post(ROUTE).with(jwt().jwt(token -> token.claim("userId", user.toString())))
        .contentType("application/json").content(body))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Improve algebra"))
        .andExpect(jsonPath("$.learnerId").value(learner.toString()))
        .andExpect(jsonPath("$.createdByUserId").value(user.toString()))
        .andExpect(jsonPath("$.targetDate").value("2026-12-31"))
        .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"));
    http.perform(get(ROUTE).with(jwt().jwt(token -> token.claim("userId", user.toString()))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    UUID other = UUID.randomUUID();
    projections.project(other, UUID.randomUUID());
    http.perform(get(ROUTE).with(jwt().jwt(token -> token.claim("userId", other.toString()))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM learning_goals", Integer.class)).isEqualTo(1);
  }

  @Test
  void clientCannotSupplyIdentityOrContext() throws Exception {
    for (String field : new String[] {"learnerId", "createdByUserId", "organisationId"}) {
      http.perform(post(ROUTE).with(jwt().jwt(token -> token.claim("userId", user.toString())))
          .contentType("application/json")
          .content(mapper.writeValueAsString(Map.of("title", "Goal", field, UUID.randomUUID()))))
          .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM learning_goals", Integer.class)).isZero();
  }

  @Test
  void invalidPrivateInputIsAtomicAndAbsentFromDebugOutput(CapturedOutput output) throws Exception {
    String privateText = "private-goal-canary-" + UUID.randomUUID();
    for (String body : new String[] {"{\"title\":\" \"}",
        mapper.writeValueAsString(Map.of("title", privateText.repeat(10))),
        mapper.writeValueAsString(Map.of("title", "Goal", "description", privateText.repeat(200))),
        mapper.writeValueAsString(Map.of("title", "Goal", "targetDate", privateText)),
        "{\"title\":\"" + privateText}) {
      var result = http.perform(post(ROUTE)
          .with(jwt().jwt(token -> token.claim("userId", user.toString())))
          .contentType("application/json").content(body))
          .andExpect(status().isBadRequest()).andReturn();
      assertThat(result.getResponse().getContentAsString()).doesNotContain(privateText);
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM learning_goals", Integer.class)).isZero();
    assertThat(output.getAll()).doesNotContain(privateText);
  }

  @Test
  void anonymousInvalidTokenAndMissingIdentityAreDenied() throws Exception {
    http.perform(get(ROUTE)).andExpect(status().isUnauthorized());
    http.perform(post(ROUTE).contentType("application/json").content("{}"))
        .andExpect(status().isUnauthorized());
    http.perform(get(ROUTE).header("Authorization", "Bearer invalid"))
        .andExpect(status().isUnauthorized());
    http.perform(get(ROUTE).with(jwt())).andExpect(status().isUnauthorized());
    http.perform(get("/api/v1/learning/unimplemented").with(jwt())).andExpect(status().isForbidden());
  }

  @Test
  void projectionLagHasSafeRetryResponse() throws Exception {
    http.perform(post(ROUTE).with(jwt().jwt(token -> token.claim("userId", UUID.randomUUID().toString())))
        .contentType("application/json").content("{\"title\":\"Goal\"}"))
        .andExpect(status().isConflict()).andExpect(header().string("Retry-After", "2"))
        .andExpect(jsonPath("$.code").value("LEARNER_NOT_PROJECTED"));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM learning_goals", Integer.class)).isZero();
  }

  @Test
  void invalidPaginationCannotReadUnboundedData() throws Exception {
    for (String query : new String[] {"?limit=0", "?limit=101", "?offset=-1", "?offset=x"}) {
      http.perform(get(ROUTE + query).with(jwt().jwt(token -> token.claim("userId", user.toString()))))
          .andExpect(status().isBadRequest());
    }
  }

  @Test
  void projectionReplayIsIdempotentAndConflictsCannotChangeIdentity() {
    projections.project(user, learner);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM learner_projections", Integer.class)).isEqualTo(1);
    assertThatThrownBy(() -> projections.project(user, UUID.randomUUID()))
        .isInstanceOf(InvalidLearnerEventException.class);
    assertThat(jdbc.queryForObject("SELECT learner_id FROM learner_projections WHERE user_id=?",
        UUID.class, user)).isEqualTo(learner);
  }

  @Test
  void restrictedRuntimeCannotReadOrModifyAnotherDomain() {
    assertThat(jdbc.queryForObject("SELECT current_user", String.class)).isEqualTo("learning_test");
    for (String sql : new String[] {"SELECT * FROM other_domain.private_data",
        "INSERT INTO other_domain.private_data VALUES (1)", "CREATE TABLE other_domain.forbidden (id int)",
        "CREATE SCHEMA forbidden", "SET ROLE test"}) {
      assertThatThrownBy(() -> jdbc.execute(sql))
          .isInstanceOf(org.springframework.dao.DataAccessException.class)
          .rootCause().isInstanceOf(java.sql.SQLException.class)
          .extracting(error -> ((java.sql.SQLException) error).getSQLState()).isEqualTo("42501");
    }
  }
}
