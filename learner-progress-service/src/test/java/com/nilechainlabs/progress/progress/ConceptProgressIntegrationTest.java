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

/** Drives the real consumer-facing service method, not raw SQL, to exercise real recompute wiring. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-PROGRESS-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class ConceptProgressIntegrationTest {
  private static final String SECRET =
      "TEST-ONLY-PROGRESS-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP";
  private static final String ROUTE = "/api/v1/progress/concepts";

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
  void sufficientCorrectEvidenceClassifiesSecureWithExplainableTotals() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, concept, "PRACTICE_COMPLETED",
        UUID.randomUUID(), 4, 5, Instant.now());

    http.perform(get(ROUTE).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].status").value("SECURE"))
        .andExpect(jsonPath("$[0].modelVersion").value(ConceptProgressModel.VERSION))
        .andExpect(jsonPath("$[0].evidenceCount").value(1))
        .andExpect(jsonPath("$[0].correctTotal").value(4))
        .andExpect(jsonPath("$[0].possibleTotal").value(5));
    http.perform(get(ROUTE + "/" + concept).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SECURE"));
  }

  @Test
  void accumulatingWeakEvidenceMovesStatusToNeedsReview() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, concept, "PRACTICE_COMPLETED",
        UUID.randomUUID(), 3, 3, Instant.now());
    http.perform(get(ROUTE + "/" + concept).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SECURE"));

    evidence.record(UUID.randomUUID(), learner, concept, "ASSESSMENT_MARKED",
        UUID.randomUUID(), 0, 3, Instant.now());
    http.perform(get(ROUTE + "/" + concept).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DEVELOPING"))
        .andExpect(jsonPath("$.evidenceCount").value(2))
        .andExpect(jsonPath("$.correctTotal").value(3))
        .andExpect(jsonPath("$.possibleTotal").value(6));
  }

  @Test
  void duplicateEventDeliveryDoesNotDoubleCountTowardProgress() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    UUID eventId = UUID.randomUUID();
    evidence.record(eventId, learner, concept, "PRACTICE_COMPLETED", UUID.randomUUID(), 1, 2,
        Instant.now());
    evidence.record(eventId, learner, concept, "PRACTICE_COMPLETED", UUID.randomUUID(), 1, 2,
        Instant.now());
    http.perform(get(ROUTE + "/" + concept).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.evidenceCount").value(1))
        .andExpect(jsonPath("$.possibleTotal").value(2));
  }

  @Test
  void conceptlessOrScorelessEvidenceNeverCreatesProgress() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    evidence.record(UUID.randomUUID(), learner, null, "ASSESSMENT_MARKED", UUID.randomUUID(),
        1, 1, Instant.now());
    UUID concept = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, concept, "REVISION_COMPLETED", UUID.randomUUID(),
        null, null, Instant.now());
    http.perform(get(ROUTE).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    http.perform(get(ROUTE + "/" + concept).header("Authorization", authorized(user)))
        .andExpect(status().isNotFound());
  }

  @Test
  void anotherLearnersProgressIsNeverVisible() throws Exception {
    UUID ownerUser = UUID.randomUUID();
    UUID owner = UUID.randomUUID();
    projections.project(ownerUser, owner);
    UUID concept = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), owner, concept, "PRACTICE_COMPLETED", UUID.randomUUID(),
        5, 5, Instant.now());

    UUID otherUser = UUID.randomUUID();
    UUID other = UUID.randomUUID();
    projections.project(otherUser, other);
    http.perform(get(ROUTE).header("Authorization", authorized(otherUser)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    http.perform(get(ROUTE + "/" + concept).header("Authorization", authorized(otherUser)))
        .andExpect(status().isNotFound());
  }

  @Test
  void unauthenticatedIsDenied() throws Exception {
    http.perform(get(ROUTE)).andExpect(status().isUnauthorized());
  }

  @Test
  void progressContentIsNeverLogged(CapturedOutput output) throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, concept, "PRACTICE_COMPLETED", UUID.randomUUID(),
        2, 2, Instant.now());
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
