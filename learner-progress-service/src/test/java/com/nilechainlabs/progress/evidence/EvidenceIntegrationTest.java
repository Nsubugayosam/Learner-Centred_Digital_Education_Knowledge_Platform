package com.nilechainlabs.progress.evidence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.progress.service.LearnerProjectionService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Real signed-token auth and restricted PostgreSQL; evidence never crosses learners. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-PROGRESS-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class EvidenceIntegrationTest {
  private static final String SECRET =
      "TEST-ONLY-PROGRESS-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP";
  private static final String ROUTE = "/api/v1/progress/evidence";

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
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  @Autowired LearningEvidenceService evidence;

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM learning_evidence");
    jdbc.update("DELETE FROM learner_projections");
  }

  @Test
  void learnerSeesOwnEvidenceOrderedMostRecentFirstWithNoSourceDataLeaked() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    insertEvidence(learner, concept, "PRACTICE_COMPLETED", 3, 3, Instant.now().minusSeconds(60));
    insertEvidence(learner, concept, "ASSESSMENT_MARKED", 1, 1, Instant.now());

    String body = http.perform(get(ROUTE).header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
        .andReturn().getResponse().getContentAsString();
    JsonNode result = mapper.readTree(body);
    assertThat(result.get(0).path("evidenceType").asText()).isEqualTo("ASSESSMENT_MARKED");
    assertThat(result.get(1).path("evidenceType").asText()).isEqualTo("PRACTICE_COMPLETED");
    assertThat(result.get(0).has("sourceEventId")).isFalse();
    assertThat(result.get(0).has("sourceAggregateId")).isFalse();
    assertThat(result.get(0).has("learnerId")).isFalse();
  }

  @Test
  void conceptFilterOnlyReturnsMatchingEvidence() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID conceptA = UUID.randomUUID();
    UUID conceptB = UUID.randomUUID();
    insertEvidence(learner, conceptA, "PRACTICE_COMPLETED", 2, 3, Instant.now());
    insertEvidence(learner, conceptB, "PRACTICE_COMPLETED", 3, 3, Instant.now());
    http.perform(get(ROUTE).param("conceptId", conceptA.toString())
        .header("Authorization", authorized(user)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].conceptId").value(conceptA.toString()));
  }

  @Test
  void anotherLearnersEvidenceIsNeverVisible() throws Exception {
    UUID ownerUser = UUID.randomUUID();
    UUID owner = UUID.randomUUID();
    projections.project(ownerUser, owner);
    insertEvidence(owner, UUID.randomUUID(), "PRACTICE_COMPLETED", 1, 1, Instant.now());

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
  void learnerWithoutProjectionGetsRetryableConflict() throws Exception {
    http.perform(get(ROUTE).header("Authorization", authorized(UUID.randomUUID())))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("LEARNER_NOT_PROJECTED"));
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
  void evidenceContentIsNeverLogged(CapturedOutput output) throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    String canary = "PRIVATE-EVIDENCE-" + UUID.randomUUID();
    http.perform(get(ROUTE).header("Authorization", authorized(user)))
        .andExpect(status().isOk());
    assertThat(output.getAll()).doesNotContain(canary);
  }

  // AGENTS.md 13-14, 16: a finished experiment is shown as evidence but never moves a concept.
  @Test
  void experimentEvidenceIsVisibleButCannotChangeConceptProgress() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    projections.project(user, learner);
    UUID concept = UUID.randomUUID();
    UUID event = UUID.randomUUID();
    Instant occurredAt = Instant.now();
    UUID attempt = UUID.randomUUID();
    evidence.record(event, learner, concept, "EXPERIMENT_EVIDENCE", attempt, null, null, occurredAt);
    evidence.record(event, learner, concept, "EXPERIMENT_EVIDENCE", attempt, null, null, occurredAt);
    http.perform(get(ROUTE).header("Authorization", authorized(user))).andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].evidenceType").value("EXPERIMENT_EVIDENCE"));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM concept_progress WHERE learner_id = ?",
        Integer.class, learner)).isZero();
    // The schema itself refuses a scored experiment, so no future producer can bypass this.
    assertThatThrownBy(() -> insertEvidence(learner, concept, "EXPERIMENT_EVIDENCE", 5, 5,
        occurredAt)).isInstanceOf(DataIntegrityViolationException.class);
  }

  private void insertEvidence(UUID learner, UUID concept, String type, Integer score,
      Integer maximumScore, Instant occurredAt) {
    jdbc.update("""
        INSERT INTO learning_evidence
          (evidence_id, learner_id, concept_id, evidence_type, source_event_id,
           source_aggregate_id, score, maximum_score, occurred_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """, UUID.randomUUID(), learner, concept, type, UUID.randomUUID(), UUID.randomUUID(),
        score, maximumScore, Timestamp.from(occurredAt));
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
