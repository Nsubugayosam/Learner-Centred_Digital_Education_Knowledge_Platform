package com.nilechainlabs.progress.progress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nilechainlabs.progress.evidence.LearningEvidenceService;
import com.nilechainlabs.progress.service.LearnerProjectionService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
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

/** A recommendation is never a permanent label: it must disappear once evidence improves. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-PROGRESS-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class RecommendationIntegrationTest {
  private static final String SECRET =
      "TEST-ONLY-PROGRESS-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP";
  private static final String ROUTE = "/api/v1/progress/recommendations";

  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("progress-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> postgres.getJdbcUrl()
        + "&currentSchema=learner_progress_schema");
    registry.add("spring.datasource.username", () -> "progress_test");
    registry.add("spring.datasource.password", () -> "test-only-progress-password");
  }

  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired LearnerProjectionService projections;
  @Autowired LearningEvidenceService evidence;

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM concept_progress");
    jdbc.update("DELETE FROM learning_evidence");
    jdbc.update("DELETE FROM learner_projections");
  }

  @Test
  void needsReviewConceptIsRecommendedWithSuggestedActions() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, concept, "PRACTICE_COMPLETED", UUID.randomUUID(),
        0, 3, Instant.now());

    http.perform(get(ROUTE).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].conceptId").value(concept.toString()))
        .andExpect(jsonPath("$[0].reason").value("NEEDS_REVIEW"))
        .andExpect(jsonPath("$[0].suggestedActions").isArray())
        .andExpect(jsonPath("$[0].suggestedActions[0]").value("PRACTICE"))
        .andExpect(jsonPath("$[0].suggestedActions[1]").value("REVISION"));
  }

  @Test
  void secureOrDevelopingConceptsAreNotRecommended() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID secure = UUID.randomUUID();
    UUID developing = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, secure, "PRACTICE_COMPLETED", UUID.randomUUID(),
        9, 10, Instant.now());
    evidence.record(UUID.randomUUID(), learner, developing, "PRACTICE_COMPLETED", UUID.randomUUID(),
        6, 10, Instant.now());

    http.perform(get(ROUTE).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void recommendationIsNotAPermanentLabelAndDisappearsOnceEvidenceImproves() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, concept, "PRACTICE_COMPLETED", UUID.randomUUID(),
        0, 1, Instant.now());
    http.perform(get(ROUTE).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

    // Enough further correct evidence moves the aggregate ratio to SECURE (20/21 ≈ 0.95).
    evidence.record(UUID.randomUUID(), learner, concept, "PRACTICE_COMPLETED", UUID.randomUUID(),
        20, 20, Instant.now());
    http.perform(get(ROUTE).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void anotherLearnersRecommendationsAreNeverVisible() throws Exception {
    UUID ownerUser = UUID.randomUUID();
    UUID owner = UUID.randomUUID();
    projections.project(ownerUser, owner);
    evidence.record(UUID.randomUUID(), owner, UUID.randomUUID(), "PRACTICE_COMPLETED",
        UUID.randomUUID(), 0, 1, Instant.now());

    UUID otherUser = UUID.randomUUID();
    UUID other = UUID.randomUUID();
    projections.project(otherUser, other);
    http.perform(get(ROUTE).header("Authorization", authorized(otherUser)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void unauthenticatedIsDenied() throws Exception {
    http.perform(get(ROUTE)).andExpect(status().isUnauthorized());
  }

  @Test
  void paginationIsBounded() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    for (String query : List.of("?limit=0", "?limit=101", "?offset=-1")) {
      http.perform(get(ROUTE + query).header("Authorization", authorized(user)))
          .andExpect(status().isBadRequest());
    }
  }

  @Test
  void recommendationContentIsNeverLogged(CapturedOutput output) throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, concept, "PRACTICE_COMPLETED", UUID.randomUUID(),
        0, 1, Instant.now());
    http.perform(get(ROUTE).header("Authorization", authorized(user))).andExpect(status().isOk());
    assertThat(output.getAll()).doesNotContain(concept.toString());
  }

  private String authorized(UUID userId) throws Exception {
    var claims = new JWTClaimsSet.Builder().subject("test-user").claim("userId", userId.toString())
        .claim("authorities", List.of("PROFILE:VIEW_OWN")).claim("roles", List.of())
        .issueTime(new Date()).expirationTime(Date.from(Instant.now().plusSeconds(300)))
        .jwtID(UUID.randomUUID().toString()).build();
    var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS512), claims);
    jwt.sign(new MACSigner(SECRET.getBytes(StandardCharsets.UTF_8)));
    return "Bearer " + jwt.serialize();
  }
}
