package com.nilechainlabs.learning.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

/** Real signed-token permissions and restricted PostgreSQL; assembly/publication never cross authors. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "debug=true", "spring.kafka.listener.auto-startup=false", "app.outbox.scheduling-enabled=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-ASSESSMENT-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class AssessmentAssemblyIntegrationTest {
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
  private UUID author;

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM outbox_events");
    jdbc.update("DELETE FROM assessment_assessment_items");
    jdbc.update("DELETE FROM assessment_assessments");
    jdbc.update("DELETE FROM assessment_question_versions");
    jdbc.update("DELETE FROM assessment_questions");
    author = UUID.randomUUID();
  }

  @Test
  void authorAssemblesAndPublishesAnAssessmentFromOwnQuestions() throws Exception {
    JsonNode assessment = createAssessment(author, "Algebra quiz", "QUIZ");
    assertThat(assessment.path("status").asText()).isEqualTo("DRAFT");
    assertThat(assessment.path("publishedAt").isNull()).isTrue();
    JsonNode question = create(author, questionBody());
    String id = assessment.path("id").asText();
    addItem(author, id, question.path("id").asText());
    http.perform(get(ASSESSMENTS + "/" + id + "/items").header("Authorization", authorized(author)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].questionId").value(question.path("id").asText()))
        .andExpect(jsonPath("$[0].position").value(1));
    assertThat(eventCount("AssessmentPublished")).isZero();
    JsonNode published = mapper.readTree(http.perform(post(ASSESSMENTS + "/" + id + "/publish")
        .header("Authorization", authorized(author))).andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString());
    assertThat(published.path("status").asText()).isEqualTo("PUBLISHED");
    assertThat(published.path("publishedAt").isNull()).isFalse();
    assertThat(eventCount("AssessmentPublished")).isEqualTo(1);
    var event = mapper.readTree(jdbc.queryForObject(
        "SELECT envelope::text FROM outbox_events WHERE event_type='AssessmentPublished'",
        String.class));
    assertThat(event.path("eventVersion").asInt()).isEqualTo(1);
    assertThat(event.path("aggregateType").asText()).isEqualTo("Assessment");
    assertThat(event.path("payload").path("assessmentId").asText()).isEqualTo(id);
  }

  @Test
  void publishingWithoutItemsIsRejectedAndRemainsDraft() throws Exception {
    JsonNode assessment = createAssessment(author, "Empty quiz", "QUIZ");
    http.perform(post(ASSESSMENTS + "/" + assessment.path("id").asText() + "/publish")
        .header("Authorization", authorized(author))).andExpect(status().isConflict());
    assertThat(jdbc.queryForObject(
        "SELECT status FROM assessment_assessments WHERE assessment_id=?",
        String.class, UUID.fromString(assessment.path("id").asText()))).isEqualTo("DRAFT");
  }

  @Test
  void publishedAssessmentRejectsFurtherItemsAndRepublication() throws Exception {
    JsonNode assessment = createAssessment(author, "Quiz", "QUIZ");
    String id = assessment.path("id").asText();
    JsonNode question = create(author, questionBody());
    addItem(author, id, question.path("id").asText());
    http.perform(post(ASSESSMENTS + "/" + id + "/publish").header("Authorization", authorized(author)))
        .andExpect(status().isOk());
    JsonNode second = create(author, questionBody());
    http.perform(post(ASSESSMENTS + "/" + id + "/items").header("Authorization", authorized(author))
        .contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", second.path("id").asText()))))
        .andExpect(status().isConflict());
    http.perform(post(ASSESSMENTS + "/" + id + "/publish").header("Authorization", authorized(author)))
        .andExpect(status().isConflict());
    assertThat(jdbc.queryForObject(
        "SELECT count(*) FROM assessment_assessment_items WHERE assessment_id=?",
        Integer.class, UUID.fromString(id))).isEqualTo(1);
  }

  @Test
  void addingSameQuestionTwiceIsRejectedWithoutDuplication() throws Exception {
    JsonNode assessment = createAssessment(author, "Quiz", "QUIZ");
    String id = assessment.path("id").asText();
    JsonNode question = create(author, questionBody());
    addItem(author, id, question.path("id").asText());
    http.perform(post(ASSESSMENTS + "/" + id + "/items").header("Authorization", authorized(author))
        .contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", question.path("id").asText()))))
        .andExpect(status().isConflict());
    assertThat(jdbc.queryForObject(
        "SELECT count(*) FROM assessment_assessment_items", Integer.class)).isEqualTo(1);
  }

  @Test
  void anotherAuthorCannotSeeOrAddToOrPublishSomeoneElsesAssessment() throws Exception {
    JsonNode assessment = createAssessment(author, "Private quiz", "QUIZ");
    String id = assessment.path("id").asText();
    UUID other = UUID.randomUUID();
    JsonNode othersQuestion = create(other, questionBody());
    http.perform(get(ASSESSMENTS).header("Authorization", authorized(other)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    http.perform(get(ASSESSMENTS + "/" + id).header("Authorization", authorized(other)))
        .andExpect(status().isNotFound());
    http.perform(post(ASSESSMENTS + "/" + id + "/items").header("Authorization", authorized(other))
        .contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", othersQuestion.path("id").asText()))))
        .andExpect(status().isNotFound());
    http.perform(post(ASSESSMENTS + "/" + id + "/publish").header("Authorization", authorized(other)))
        .andExpect(status().isNotFound());
  }

  @Test
  void cannotAddAnotherAuthorsQuestionToOwnAssessment() throws Exception {
    JsonNode assessment = createAssessment(author, "Quiz", "QUIZ");
    UUID other = UUID.randomUUID();
    JsonNode othersQuestion = create(other, questionBody());
    http.perform(post(ASSESSMENTS + "/" + assessment.path("id").asText() + "/items")
        .header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", othersQuestion.path("id").asText()))))
        .andExpect(status().isNotFound());
    assertThat(jdbc.queryForObject(
        "SELECT count(*) FROM assessment_assessment_items", Integer.class)).isZero();
  }

  @Test
  void unauthenticatedAndUnpermittedCallersAreDenied() throws Exception {
    http.perform(get(ASSESSMENTS)).andExpect(status().isUnauthorized());
    http.perform(post(ASSESSMENTS).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("title", "x", "assessmentType", "QUIZ"))))
        .andExpect(status().isUnauthorized());
    String learner = signed(author.toString(), List.of("PROFILE:VIEW_OWN"), SECRET,
        Instant.now().plusSeconds(300));
    http.perform(get(ASSESSMENTS).header("Authorization", learner)).andExpect(status().isForbidden());
  }

  @Test
  void blankTitleInvalidTypeAndForgedFieldsAreRejected() throws Exception {
    http.perform(post(ASSESSMENTS).header("Authorization", authorized(author))
        .contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("title", "  ", "assessmentType", "QUIZ"))))
        .andExpect(status().isBadRequest());
    http.perform(post(ASSESSMENTS).header("Authorization", authorized(author))
        .contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("title", "x", "assessmentType", "EXAM"))))
        .andExpect(status().isBadRequest());
    Map<String, Object> forged = new HashMap<>(Map.of("title", "x", "assessmentType", "QUIZ"));
    forged.put("status", "PUBLISHED");
    http.perform(post(ASSESSMENTS).header("Authorization", authorized(author))
        .contentType("application/json").content(mapper.writeValueAsString(forged)))
        .andExpect(status().isBadRequest());
    assertThat(jdbc.queryForObject(
        "SELECT count(*) FROM assessment_assessments", Integer.class)).isZero();
  }

  @Test
  void assessmentTitlesAreNotLogged(CapturedOutput output) throws Exception {
    String canary = "PRIVATE-ASSESSMENT-" + UUID.randomUUID();
    createAssessment(author, canary, "TEST");
    http.perform(get(ASSESSMENTS).header("Authorization", authorized(author))).andExpect(status().isOk());
    assertThat(output.getAll()).doesNotContain(canary);
  }

  private JsonNode createAssessment(UUID owner, String title, String type) throws Exception {
    Map<String, Object> body = Map.of("title", title, "assessmentType", type);
    return mapper.readTree(http.perform(post(ASSESSMENTS).header("Authorization", authorized(owner))
        .contentType("application/json").content(mapper.writeValueAsString(body)))
        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
  }

  private void addItem(UUID owner, String assessmentId, String questionId) throws Exception {
    http.perform(post(ASSESSMENTS + "/" + assessmentId + "/items")
        .header("Authorization", authorized(owner)).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", questionId))))
        .andExpect(status().isCreated());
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

  private String signed(String identity, Object authorities, String secret, Instant expiry)
      throws Exception {
    var claims = new JWTClaimsSet.Builder().subject("test-author").claim("userId", identity)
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
