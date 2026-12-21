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

/** Real signed-token permissions and restricted PostgreSQL; a bank and its items never cross authors. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "debug=true", "spring.kafka.listener.auto-startup=false", "app.outbox.scheduling-enabled=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-ASSESSMENT-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class QuestionBankIntegrationTest {
  private static final String SECRET =
      "TEST-ONLY-ASSESSMENT-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP";
  private static final String QUESTIONS = "/api/v1/assessments/questions";
  private static final String BANKS = "/api/v1/assessments/question-banks";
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
    jdbc.update("DELETE FROM assessment_question_bank_items");
    jdbc.update("DELETE FROM assessment_question_banks");
    jdbc.update("DELETE FROM assessment_question_versions");
    jdbc.update("DELETE FROM assessment_questions");
    author = UUID.randomUUID();
  }

  @Test
  void authorCreatesBankAndAddsOwnQuestionThenListsIt() throws Exception {
    JsonNode bank = createBank(author, "Algebra basics", "Linear equations");
    assertThat(bank.path("createdByUserId").asText()).isEqualTo(author.toString());
    JsonNode question = create(author, questionBody());
    http.perform(post(BANKS + "/" + bank.path("id").asText() + "/questions")
        .header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", question.path("id").asText()))))
        .andExpect(status().isCreated());
    http.perform(get(BANKS + "/" + bank.path("id").asText() + "/questions")
        .header("Authorization", authorized(author)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(question.path("id").asText()));
  }

  @Test
  void addingSameQuestionTwiceIsRejectedWithoutDuplication() throws Exception {
    JsonNode bank = createBank(author, "Bank", null);
    JsonNode question = create(author, questionBody());
    Map<String, Object> link = Map.of("questionId", question.path("id").asText());
    http.perform(post(BANKS + "/" + bank.path("id").asText() + "/questions")
        .header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(link))).andExpect(status().isCreated());
    http.perform(post(BANKS + "/" + bank.path("id").asText() + "/questions")
        .header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(link))).andExpect(status().isConflict());
    assertThat(jdbc.queryForObject(
        "SELECT count(*) FROM assessment_question_bank_items", Integer.class)).isEqualTo(1);
  }

  @Test
  void anotherAuthorCannotSeeOrAddToSomeoneElsesBank() throws Exception {
    JsonNode bank = createBank(author, "Private bank", null);
    UUID other = UUID.randomUUID();
    JsonNode otherQuestion = create(other, questionBody());
    http.perform(get(BANKS).header("Authorization", authorized(other)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    http.perform(post(BANKS + "/" + bank.path("id").asText() + "/questions")
        .header("Authorization", authorized(other)).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", otherQuestion.path("id").asText()))))
        .andExpect(status().isNotFound());
    http.perform(get(BANKS + "/" + bank.path("id").asText() + "/questions")
        .header("Authorization", authorized(other))).andExpect(status().isNotFound());
  }

  @Test
  void cannotAddAnotherAuthorsQuestionToOwnBank() throws Exception {
    JsonNode bank = createBank(author, "My bank", null);
    UUID other = UUID.randomUUID();
    JsonNode othersQuestion = create(other, questionBody());
    http.perform(post(BANKS + "/" + bank.path("id").asText() + "/questions")
        .header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("questionId", othersQuestion.path("id").asText()))))
        .andExpect(status().isNotFound());
    assertThat(jdbc.queryForObject(
        "SELECT count(*) FROM assessment_question_bank_items", Integer.class)).isZero();
  }

  @Test
  void unauthenticatedAndUnpermittedCallersAreDenied() throws Exception {
    http.perform(get(BANKS)).andExpect(status().isUnauthorized());
    http.perform(post(BANKS).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("name", "x")))).andExpect(status().isUnauthorized());
    String learner = signed(author.toString(), List.of("PROFILE:VIEW_OWN"), SECRET,
        Instant.now().plusSeconds(300));
    http.perform(get(BANKS).header("Authorization", learner)).andExpect(status().isForbidden());
  }

  @Test
  void blankNameAndForgedOwnershipAreRejected() throws Exception {
    http.perform(post(BANKS).header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("name", "   "))))
        .andExpect(status().isBadRequest());
    Map<String, Object> forged = new HashMap<>(Map.of("name", "Bank"));
    forged.put("createdByUserId", "forged");
    http.perform(post(BANKS).header("Authorization", authorized(author)).contentType("application/json")
        .content(mapper.writeValueAsString(forged))).andExpect(status().isBadRequest());
    assertThat(jdbc.queryForObject(
        "SELECT count(*) FROM assessment_question_banks", Integer.class)).isZero();
  }

  @Test
  void bankNamesAreNotLogged(CapturedOutput output) throws Exception {
    String canary = "PRIVATE-BANK-" + UUID.randomUUID();
    createBank(author, canary, canary);
    http.perform(get(BANKS).header("Authorization", authorized(author))).andExpect(status().isOk());
    assertThat(output.getAll()).doesNotContain(canary);
  }

  private JsonNode createBank(UUID owner, String name, String description) throws Exception {
    Map<String, Object> body = new HashMap<>();
    body.put("name", name);
    body.put("description", description);
    return mapper.readTree(http.perform(post(BANKS).header("Authorization", authorized(owner))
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

  private String signed(String identity, Object authorities, String secret, Instant expiry)
      throws Exception {
    var claims = new JWTClaimsSet.Builder().subject("test-author").claim("userId", identity)
        .claim("authorities", authorities).claim("roles", List.of()).issueTime(new Date())
        .expirationTime(Date.from(expiry)).jwtID(UUID.randomUUID().toString()).build();
    var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS512), claims);
    jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
    return "Bearer " + jwt.serialize();
  }
}
