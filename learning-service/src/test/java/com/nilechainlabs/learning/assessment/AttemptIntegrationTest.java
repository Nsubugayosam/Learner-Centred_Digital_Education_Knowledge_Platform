package com.nilechainlabs.learning.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.learning.access.EducatorScopeService;
import com.nilechainlabs.learning.service.LearnerProjectionService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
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

/**
 * Real signed-token permissions and restricted PostgreSQL. Proves the owner-approved OPEN
 * attempt-access policy: an independent learner with no organisation/educator/coaching
 * relationship, and no ASSESSMENT:CREATE authority, may attempt any PUBLISHED assessment.
 */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "debug=true", "spring.kafka.listener.auto-startup=false", "app.outbox.scheduling-enabled=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-ASSESSMENT-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class AttemptIntegrationTest {
  private static final String SECRET =
      "TEST-ONLY-ASSESSMENT-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP";
  private static final String QUESTIONS = "/api/v1/assessments/questions";
  private static final String ASSESSMENTS = "/api/v1/assessments";
  private static final UUID CONCEPT = UUID.fromString("30000000-0000-0000-0000-000000000002");
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("learning-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> postgres.getJdbcUrl()
        + "&currentSchema=learning_schema");
    registry.add("spring.datasource.username", () -> "learning_test");
    registry.add("spring.datasource.password", () -> "test-only-learning-password");
  }

  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  @Autowired EducatorScopeService scope;
  private UUID author;

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM outbox_events");
    jdbc.update("DELETE FROM assessment_attempt_responses");
    jdbc.update("DELETE FROM assessment_attempts");
    jdbc.update("DELETE FROM assessment_assessment_items");
    jdbc.update("DELETE FROM assessment_assessments");
    jdbc.update("DELETE FROM assessment_question_versions");
    jdbc.update("DELETE FROM assessment_questions");
    jdbc.update("DELETE FROM learner_projections");
    jdbc.update("DELETE FROM class_enrolment_projection");
    jdbc.update("DELETE FROM teacher_assignment_projection");
    author = UUID.randomUUID();
  }

  @Test
  void independentLearnerWithNoOrganisationOrEducatorRelationshipCanAttemptOpenAssessment()
      throws Exception {
    String assessmentId = publishedAssessment();
    UUID learnerUser = UUID.randomUUID();
    UUID learnerId = UUID.randomUUID();
    projections.project(learnerUser, learnerId);
    String learnerToken = learnerToken(learnerUser);
    http.perform(get(ASSESSMENTS + "/published").header("Authorization", learnerToken))
        .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(assessmentId))
        .andExpect(jsonPath("$[0].itemCount").value(1));
    http.perform(post(ASSESSMENTS + "/" + assessmentId + "/attempts")
        .header("Authorization", learnerToken)).andExpect(status().isCreated())
        .andExpect(jsonPath("$.attempt.status").value("STARTED"));
  }

  @Test
  void draftAssessmentCannotBeAttempted() throws Exception {
    JsonNode assessment = createAssessment(author, "Draft quiz", "QUIZ");
    UUID learnerUser = UUID.randomUUID();
    projections.project(learnerUser, UUID.randomUUID());
    http.perform(post(ASSESSMENTS + "/" + assessment.path("id").asText() + "/attempts")
        .header("Authorization", learnerToken(learnerUser))).andExpect(status().isNotFound());
  }

  @Test
  void fullAttemptFlowGradesAutomaticallyWithoutAnswerKeyLeakage(CapturedOutput output)
      throws Exception {
    String assessmentId = publishedAssessment();
    UUID learnerUser = UUID.randomUUID();
    projections.project(learnerUser, UUID.randomUUID());
    String learnerToken = learnerToken(learnerUser);
    JsonNode started = mapper.readTree(http.perform(post(ASSESSMENTS + "/" + assessmentId + "/attempts")
        .header("Authorization", learnerToken)).andExpect(status().isCreated())
        .andReturn().getResponse().getContentAsString());
    String attemptId = started.path("attempt").path("id").asText();
    String questionId = started.path("items").get(0).path("questionId").asText();
    assertThat(started.toString()).doesNotContain("expectedAnswer", "explanation");
    assertThat(eventCount("SubmissionStarted")).isEqualTo(1);
    http.perform(post(ASSESSMENTS + "/attempts/" + attemptId + "/responses")
        .header("Authorization", learnerToken).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", questionId, "answer", "4"))))
        .andExpect(status().isNoContent());
    JsonNode graded = mapper.readTree(http.perform(post(ASSESSMENTS + "/attempts/" + attemptId + "/submit")
        .header("Authorization", learnerToken)).andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString());
    assertThat(graded.path("attempt").path("status").asText()).isEqualTo("GRADED");
    assertThat(graded.path("attempt").path("score").asInt()).isEqualTo(1);
    assertThat(graded.path("items").get(0).path("correct").asBoolean()).isTrue();
    assertThat(graded.toString()).doesNotContain("expectedAnswer", "explanation");
    assertThat(output.getAll()).doesNotContain("expectedAnswer");
    assertThat(eventCount("SubmissionCompleted")).isEqualTo(1);
    assertThat(eventCount("AssessmentMarked")).isEqualTo(1);
    assertThat(eventCount("ResultPublished")).isEqualTo(1);
    var marked = mapper.readTree(jdbc.queryForObject(
        "SELECT envelope::text FROM outbox_events WHERE event_type='AssessmentMarked'", String.class));
    assertThat(marked.path("aggregateType").asText()).isEqualTo("AssessmentAttempt");
    assertThat(marked.path("payload").path("score").asInt()).isEqualTo(1);
    assertThat(marked.toString()).doesNotContain("expectedAnswer", "explanation");
    // CHG-049 contract: per-concept marks from each question's concept, summing to the total.
    JsonNode conceptResults = marked.path("payload").path("conceptResults");
    assertThat(conceptResults.size()).isEqualTo(1);
    assertThat(conceptResults.get(0).path("conceptId").asText()).isEqualTo(jdbc.queryForObject(
        "SELECT concept_id::text FROM assessment_questions WHERE question_id = ?::uuid",
        String.class, questionId));
    assertThat(conceptResults.get(0).path("score").asInt()).isEqualTo(1);
    assertThat(conceptResults.get(0).path("maximumScore").asInt()).isEqualTo(1);
  }

  @Test
  void submittedAttemptCannotBeMutatedOrRestarted() throws Exception {
    String assessmentId = publishedAssessment();
    UUID learnerUser = UUID.randomUUID();
    projections.project(learnerUser, UUID.randomUUID());
    String learnerToken = learnerToken(learnerUser);
    JsonNode started = mapper.readTree(http.perform(post(ASSESSMENTS + "/" + assessmentId + "/attempts")
        .header("Authorization", learnerToken)).andReturn().getResponse().getContentAsString());
    String attemptId = started.path("attempt").path("id").asText();
    String questionId = started.path("items").get(0).path("questionId").asText();
    http.perform(post(ASSESSMENTS + "/attempts/" + attemptId + "/responses")
        .header("Authorization", learnerToken).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", questionId, "answer", "4"))))
        .andExpect(status().isNoContent());
    http.perform(post(ASSESSMENTS + "/attempts/" + attemptId + "/submit")
        .header("Authorization", learnerToken)).andExpect(status().isOk());
    http.perform(post(ASSESSMENTS + "/attempts/" + attemptId + "/responses")
        .header("Authorization", learnerToken).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", questionId, "answer", "5"))))
        .andExpect(status().isConflict());
    http.perform(post(ASSESSMENTS + "/" + assessmentId + "/attempts")
        .header("Authorization", learnerToken)).andExpect(status().isConflict());
  }

  @Test
  void incompleteSubmissionIsRejected() throws Exception {
    String assessmentId = publishedAssessmentWithItems(2);
    UUID learnerUser = UUID.randomUUID();
    projections.project(learnerUser, UUID.randomUUID());
    String learnerToken = learnerToken(learnerUser);
    JsonNode started = mapper.readTree(http.perform(post(ASSESSMENTS + "/" + assessmentId + "/attempts")
        .header("Authorization", learnerToken)).andReturn().getResponse().getContentAsString());
    String attemptId = started.path("attempt").path("id").asText();
    String firstQuestion = started.path("items").get(0).path("questionId").asText();
    http.perform(post(ASSESSMENTS + "/attempts/" + attemptId + "/responses")
        .header("Authorization", learnerToken).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", firstQuestion, "answer", "4"))))
        .andExpect(status().isNoContent());
    http.perform(post(ASSESSMENTS + "/attempts/" + attemptId + "/submit")
        .header("Authorization", learnerToken)).andExpect(status().isConflict());
  }

  @Test
  void anotherLearnersAttemptIsNotAccessible() throws Exception {
    String assessmentId = publishedAssessment();
    UUID learnerUser = UUID.randomUUID();
    projections.project(learnerUser, UUID.randomUUID());
    JsonNode started = mapper.readTree(http.perform(post(ASSESSMENTS + "/" + assessmentId + "/attempts")
        .header("Authorization", learnerToken(learnerUser))).andReturn().getResponse()
        .getContentAsString());
    String attemptId = started.path("attempt").path("id").asText();
    UUID otherLearnerUser = UUID.randomUUID();
    projections.project(otherLearnerUser, UUID.randomUUID());
    http.perform(get(ASSESSMENTS + "/attempts/" + attemptId)
        .header("Authorization", learnerToken(otherLearnerUser))).andExpect(status().isNotFound());
  }

  @Test
  void unauthenticatedCannotAttemptAndQuestionAuthoringAuthorityIsNotRequired() throws Exception {
    http.perform(get(ASSESSMENTS + "/published")).andExpect(status().isUnauthorized());
    String assessmentId = publishedAssessment();
    UUID learnerUser = UUID.randomUUID();
    projections.project(learnerUser, UUID.randomUUID());
    // The learner token below carries no ASSESSMENT:CREATE authority at all, proving the OPEN
    // attempt policy is independent of the authoring permission used elsewhere in this module.
    http.perform(post(ASSESSMENTS + "/" + assessmentId + "/attempts")
        .header("Authorization", learnerToken(learnerUser))).andExpect(status().isCreated());
  }

  @Test
  void anOrganisationScopedAssessmentReachesOnlyLearnersItsAuthorTeachesThere() throws Exception {
    UUID school = UUID.randomUUID();
    UUID senior1 = UUID.randomUUID();
    UUID senior2 = UUID.randomUUID();
    Map<String, Object> scoped = Map.of("title", "Senior 1 quiz", "assessmentType", "QUIZ",
        "accessPolicy", "ORGANISATION_SCOPED", "organisationId", school);
    // ADR 0007: the permission alone is not enough; the author must teach in that organisation.
    http.perform(post(ASSESSMENTS).header("Authorization", authorized(author))
        .contentType("application/json").content(mapper.writeValueAsString(scoped)))
        .andExpect(status().isNotFound());
    for (Map<String, Object> invalid : List.<Map<String, Object>>of(
        Map.of("title", "Q", "assessmentType", "QUIZ", "accessPolicy", "ORGANISATION_SCOPED"),
        Map.of("title", "Q", "assessmentType", "QUIZ", "organisationId", school),
        Map.of("title", "Q", "assessmentType", "QUIZ", "accessPolicy", "COACHING_SCOPED"))) {
      http.perform(post(ASSESSMENTS).header("Authorization", authorized(author))
          .contentType("application/json").content(mapper.writeValueAsString(invalid)))
          .andExpect(status().isBadRequest());
    }
    scope.educatorAssigned(UUID.randomUUID(), school, senior1, author, UUID.randomUUID());
    JsonNode assessment = mapper.readTree(http.perform(post(ASSESSMENTS)
        .header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(scoped))).andExpect(status().isCreated())
        .andExpect(jsonPath("$.accessPolicy").value("ORGANISATION_SCOPED"))
        .andExpect(jsonPath("$.organisationId").value(school.toString()))
        .andReturn().getResponse().getContentAsString());
    String id = assessment.path("id").asText();
    JsonNode question = create(author, questionBody());
    http.perform(post(ASSESSMENTS + "/" + id + "/items").header("Authorization", authorized(author))
        .contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", question.path("id").asText()))))
        .andExpect(status().isCreated());
    http.perform(post(ASSESSMENTS + "/" + id + "/publish").header("Authorization", authorized(author)))
        .andExpect(status().isOk());
    String open = publishedAssessment();

    UUID taughtUser = UUID.randomUUID();
    UUID taught = UUID.randomUUID();
    projections.project(taughtUser, taught);
    scope.learnerEnrolled(UUID.randomUUID(), school, senior1, taught);
    UUID otherClassUser = UUID.randomUUID();
    UUID otherClass = UUID.randomUUID();
    projections.project(otherClassUser, otherClass);
    scope.learnerEnrolled(UUID.randomUUID(), school, senior2, otherClass);
    UUID independentUser = UUID.randomUUID();
    projections.project(independentUser, UUID.randomUUID());

    http.perform(get(ASSESSMENTS + "/published").header("Authorization", learnerToken(taughtUser)))
        .andExpect(jsonPath("$.length()").value(2));
    for (UUID outside : List.of(otherClassUser, independentUser)) {
      http.perform(get(ASSESSMENTS + "/published").header("Authorization", learnerToken(outside)))
          .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(open));
      http.perform(post(ASSESSMENTS + "/" + id + "/attempts")
          .header("Authorization", learnerToken(outside))).andExpect(status().isNotFound());
    }
    http.perform(post(ASSESSMENTS + "/" + id + "/attempts")
        .header("Authorization", learnerToken(taughtUser))).andExpect(status().isCreated());

    // When the author stops teaching there, the audience goes and nothing new can be published.
    scope.membershipEnded(school, "EDUCATOR", author, null);
    http.perform(get(ASSESSMENTS + "/published").header("Authorization", learnerToken(taughtUser)))
        .andExpect(jsonPath("$.length()").value(1));
    scope.educatorAssigned(UUID.randomUUID(), school, senior2, author, UUID.randomUUID());
    JsonNode second = mapper.readTree(http.perform(post(ASSESSMENTS)
        .header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(scoped))).andExpect(status().isCreated())
        .andReturn().getResponse().getContentAsString());
    http.perform(post(ASSESSMENTS + "/" + second.path("id").asText() + "/items")
        .header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", question.path("id").asText()))))
        .andExpect(status().isCreated());
    scope.membershipEnded(school, "EDUCATOR", author, null);
    http.perform(post(ASSESSMENTS + "/" + second.path("id").asText() + "/publish")
        .header("Authorization", authorized(author))).andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("NO_TEACHING_SCOPE"));
  }

  private String publishedAssessment() throws Exception {
    return publishedAssessmentWithItems(1);
  }

  private String publishedAssessmentWithItems(int itemCount) throws Exception {
    JsonNode assessment = createAssessment(author, "Quiz", "QUIZ");
    String id = assessment.path("id").asText();
    for (int index = 0; index < itemCount; index++) {
      JsonNode question = create(author, questionBody());
      http.perform(post(ASSESSMENTS + "/" + id + "/items").header("Authorization", authorized(author))
          .contentType("application/json")
          .content(mapper.writeValueAsString(Map.of("questionId", question.path("id").asText()))))
          .andExpect(status().isCreated());
    }
    http.perform(post(ASSESSMENTS + "/" + id + "/publish").header("Authorization", authorized(author)))
        .andExpect(status().isOk());
    return id;
  }

  private JsonNode createAssessment(UUID owner, String title, String type) throws Exception {
    Map<String, Object> body = Map.of("title", title, "assessmentType", type);
    return mapper.readTree(http.perform(post(ASSESSMENTS).header("Authorization", authorized(owner))
        .contentType("application/json").content(mapper.writeValueAsString(body)))
        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
  }

  private JsonNode create(UUID owner, Map<String, Object> body) throws Exception {
    return mapper.readTree(http.perform(post(QUESTIONS).header("Authorization", authorized(owner))
        .contentType("application/json").content(mapper.writeValueAsString(body)))
        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
  }

  private Map<String, Object> questionBody() {
    return new HashMap<>(Map.of("questionType", "NUMERIC", "conceptId", CONCEPT,
        "prompt", "Solve 2x + 3 = 11. What is x?", "expectedAnswer", "4",
        "explanation", "Subtract 3, then divide both sides by 2."));
  }

  private String authorized(UUID owner) throws Exception {
    return signed(owner.toString(), List.of("ASSESSMENT:CREATE"), SECRET,
        Instant.now().plusSeconds(300));
  }

  /** No ASSESSMENT:CREATE authority: proves the OPEN policy needs only authentication + profile. */
  private String learnerToken(UUID userId) throws Exception {
    return signed(userId.toString(), List.of("PROFILE:VIEW_OWN"), SECRET,
        Instant.now().plusSeconds(300));
  }

  private String signed(String identity, Object authorities, String secret, Instant expiry)
      throws Exception {
    var claims = new JWTClaimsSet.Builder().subject("test-user").claim("userId", identity)
        .claim("authorities", authorities).claim("roles", List.of()).issueTime(new Date())
        .expirationTime(Date.from(expiry)).jwtID(UUID.randomUUID().toString()).build();
    var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS512), claims);
    jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
    return "Bearer " + jwt.serialize();
  }

  private long eventCount(String type) {
    return jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE event_type=?",
        Long.class, type);
  }
}
