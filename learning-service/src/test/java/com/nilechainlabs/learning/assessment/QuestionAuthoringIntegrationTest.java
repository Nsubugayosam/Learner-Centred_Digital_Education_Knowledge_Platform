package com.nilechainlabs.learning.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import java.sql.SQLException;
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

/** Real signed-token permissions and restricted PostgreSQL, without mocked author identities. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "debug=true", "spring.kafka.listener.auto-startup=false", "app.outbox.scheduling-enabled=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-ASSESSMENT-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class QuestionAuthoringIntegrationTest {
  private static final String SECRET =
      "TEST-ONLY-ASSESSMENT-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP";
  private static final String ROUTE = "/api/v1/assessments/questions";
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
    jdbc.update("DELETE FROM assessment_question_versions");
    jdbc.update("DELETE FROM assessment_questions");
    author = UUID.randomUUID();
  }

  @Test
  void authorizedAuthorCreatesVersionedNumericQuestionWithoutLearnerOrOrganisation() throws Exception {
    Map<String, Object> body = request();
    UUID outcome = UUID.randomUUID(); body.put("learningOutcomeId", outcome);
    body.put("expectedAnswer", "4.0000");
    JsonNode created = create(author, body);
    assertThat(created.path("version").asInt()).isEqualTo(1);
    assertThat(created.path("status").asText()).isEqualTo("DRAFT");
    assertThat(created.path("expectedAnswer").asText()).isEqualTo("4");
    assertThat(created.path("createdByUserId").asText()).isEqualTo(author.toString());
    assertThat(created.path("learningOutcomeId").asText()).isEqualTo(outcome.toString());
    assertThat(created.path("id").asText()).isNotEqualTo(created.path("questionVersionId").asText());
    http.perform(get(ROUTE).header("Authorization", authorized(author)))
        .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(created.path("id").asText()))
        .andExpect(jsonPath("$[0].prompt").value(body.get("prompt")));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM assessment_question_versions", Integer.class)).isEqualTo(1);
  }

  @Test
  void anAiAssistedDraftIsStillAuthoredKeyedAndDraftOnly() throws Exception {
    assertThat(create(author, request()).path("origin").asText()).isEqualTo("AUTHORED");
    Map<String, Object> fromAi = request();
    fromAi.put("origin", "AI_ASSISTED");
    JsonNode created = create(author, fromAi);
    assertThat(created.path("origin").asText()).isEqualTo("AI_ASSISTED");
    assertThat(created.path("status").asText()).isEqualTo("DRAFT");
    // The author still owns the key and explanation: an AI-assisted item without them is refused.
    for (String required : List.of("expectedAnswer", "explanation")) {
      Map<String, Object> keyless = request();
      keyless.put("origin", "AI_ASSISTED");
      keyless.remove(required);
      http.perform(post(ROUTE).header("Authorization", authorized(author))
          .contentType("application/json").content(mapper.writeValueAsString(keyless)))
          .andExpect(status().isBadRequest());
    }
    Map<String, Object> unknown = request();
    unknown.put("origin", "AI_GENERATED");
    http.perform(post(ROUTE).header("Authorization", authorized(author))
        .contentType("application/json").content(mapper.writeValueAsString(unknown)))
        .andExpect(status().isBadRequest());
    assertThat(jdbc.queryForObject("SELECT count(*) FROM assessment_questions WHERE origin = "
        + "'AI_ASSISTED'", Integer.class)).isEqualTo(1);
  }

  @Test
  void anonymousAndOrdinaryLearnerCannotReadOrCreateKeys() throws Exception {
    http.perform(get(ROUTE)).andExpect(status().isUnauthorized());
    http.perform(post(ROUTE).contentType("application/json").content(mapper.writeValueAsString(request())))
        .andExpect(status().isUnauthorized());
    String learner = signed(author.toString(), List.of("PROFILE:VIEW_OWN"), List.of("USER"),
        SECRET, Instant.now().plusSeconds(300), JWSAlgorithm.HS512);
    http.perform(get(ROUTE).header("Authorization", learner)).andExpect(status().isForbidden());
    http.perform(post(ROUTE).header("Authorization", learner).contentType("application/json")
        .content(mapper.writeValueAsString(request()))).andExpect(status().isForbidden());
  }

  @Test
  void roleLabelsAndOtherAssessmentPermissionsDoNotGrantAuthoring() throws Exception {
    for (String permission : List.of("ASSESSMENT:VIEW_RESULT", "ASSESSMENT:MARK", "USER:MANAGE")) {
      String token = signed(author.toString(), List.of(permission),
          List.of("SUPER_ADMIN", "TEACHER"), SECRET, Instant.now().plusSeconds(300), JWSAlgorithm.HS512);
      http.perform(get(ROUTE).header("Authorization", token)).andExpect(status().isForbidden());
    }
    for (Object malformed : List.of("ASSESSMENT:CREATE", Map.of("ASSESSMENT:CREATE", true),
        List.of("", " ", 7))) {
      String token = signed(author.toString(), malformed, List.of("ADMIN"), SECRET,
          Instant.now().plusSeconds(300), JWSAlgorithm.HS512);
      http.perform(get(ROUTE).header("Authorization", token)).andExpect(status().isForbidden());
    }
  }

  @Test
  void samePermissionDoesNotExposeAnotherAuthorsDraftKeys() throws Exception {
    create(author, request());
    UUID other = UUID.randomUUID();
    http.perform(get(ROUTE).header("Authorization", authorized(other)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    create(other, request());
    http.perform(get(ROUTE).header("Authorization", authorized(other)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].createdByUserId").value(other.toString()));
    http.perform(get(ROUTE).param("authorId", author.toString())
        .header("Authorization", authorized(other)))
        .andExpect(status().isOk()).andExpect(jsonPath("$[0].createdByUserId").value(other.toString()));
  }

  @Test
  void forgedOwnerStatusVersionAndContextAreRejected() throws Exception {
    for (String field : List.of("createdByUserId", "learnerId", "organisationId", "status",
        "version", "questionVersionId", "id")) {
      Map<String, Object> body = request(); body.put(field, "forged");
      http.perform(post(ROUTE).header("Authorization", authorized(author))
          .contentType("application/json").content(mapper.writeValueAsString(body)))
          .andExpect(status().isBadRequest());
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM assessment_questions", Integer.class)).isZero();
  }

  @Test
  void malformedOrMissingIdentityAndUntrustedTokensFailClosed() throws Exception {
    for (String identity : new String[] {null, "", "not-a-uuid", "1-1-1-1-1"}) {
      String token = signed(identity, List.of("ASSESSMENT:CREATE"), List.of(), SECRET,
          Instant.now().plusSeconds(300), JWSAlgorithm.HS512);
      http.perform(get(ROUTE).header("Authorization", token)).andExpect(status().isUnauthorized());
    }
    for (String token : List.of(
        signed(author.toString(), List.of("ASSESSMENT:CREATE"), List.of(), SECRET,
            Instant.now().minusSeconds(120), JWSAlgorithm.HS512),
        signed(author.toString(), List.of("ASSESSMENT:CREATE"), List.of(), SECRET + "-wrong",
            Instant.now().plusSeconds(300), JWSAlgorithm.HS512),
        signed(author.toString(), List.of("ASSESSMENT:CREATE"), List.of(), SECRET,
            Instant.now().plusSeconds(300), JWSAlgorithm.HS256))) {
      http.perform(get(ROUTE).header("Authorization", token)).andExpect(status().isUnauthorized());
    }
  }

  @Test
  void invalidPrivateInputIsNotEchoedOrLogged(CapturedOutput output) throws Exception {
    String canary = "PRIVATE-QUESTION-" + UUID.randomUUID();
    for (String field : List.of("prompt", "explanation", "expectedAnswer")) {
      Map<String, Object> body = request(); body.put(field, canary.repeat(150));
      String result = http.perform(post(ROUTE).header("Authorization", authorized(author))
          .contentType("application/json").content(mapper.writeValueAsString(body)))
          .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
      assertThat(result).doesNotContain(canary);
    }
    assertThat(output.getAll()).doesNotContain(canary);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM assessment_questions", Integer.class)).isZero();
  }

  @Test
  void validPrivateDraftAndKeyAreNotLogged(CapturedOutput output) throws Exception {
    String canary = "PRIVATE-DRAFT-" + UUID.randomUUID();
    Map<String, Object> body = request(); body.put("prompt", canary); body.put("explanation", canary);
    body.put("expectedAnswer", "937462835109.12345678");
    create(author, body);
    http.perform(get(ROUTE).header("Authorization", authorized(author))).andExpect(status().isOk());
    assertThat(output.getAll()).doesNotContain(canary, "937462835109.12345678");
  }

  @Test
  void unsupportedTypesAndNumericFormatsAreRejected() throws Exception {
    for (String key : List.of("NaN", "Infinity", "1e3", "1/2", "1234567890123", "1.123456789")) {
      Map<String, Object> body = request(); body.put("expectedAnswer", key);
      http.perform(post(ROUTE).header("Authorization", authorized(author))
          .contentType("application/json").content(mapper.writeValueAsString(body)))
          .andExpect(status().isBadRequest());
    }
    Map<String, Object> body = request(); body.put("questionType", "UNSUPPORTED");
    http.perform(post(ROUTE).header("Authorization", authorized(author))
        .contentType("application/json").content(mapper.writeValueAsString(body)))
        .andExpect(status().isBadRequest());
    body = request(); body.put("prompt", "  ");
    http.perform(post(ROUTE).header("Authorization", authorized(author))
        .contentType("application/json").content(mapper.writeValueAsString(body)))
        .andExpect(status().isBadRequest());
    assertThat(jdbc.queryForObject("SELECT count(*) FROM assessment_questions", Integer.class)).isZero();
  }

  @Test
  void versionInsertFailureRollsBackQuestionAndReturnsSafeError() throws Exception {
    jdbc.execute("ALTER TABLE assessment_question_versions ADD CONSTRAINT force_failure CHECK (false)");
    try {
      String body = http.perform(post(ROUTE).header("Authorization", authorized(author))
          .contentType("application/json").content(mapper.writeValueAsString(request())))
          .andExpect(status().isInternalServerError()).andReturn().getResponse().getContentAsString();
      assertThat(body).doesNotContain("force_failure", "INSERT", "expected_answer");
      assertThat(jdbc.queryForObject("SELECT count(*) FROM assessment_questions", Integer.class)).isZero();
    } finally { jdbc.execute("ALTER TABLE assessment_question_versions DROP CONSTRAINT force_failure"); }
  }

  @Test
  void paginationIsBoundedAndUnsupportedRoutesAreDenied() throws Exception {
    for (int index = 0; index < 3; index++) create(author, request());
    String first = http.perform(get(ROUTE).param("limit", "1").header("Authorization", authorized(author)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
        .andReturn().getResponse().getContentAsString();
    String second = http.perform(get(ROUTE).param("limit", "1").param("offset", "1")
        .header("Authorization", authorized(author))).andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();
    assertThat(mapper.readTree(first).get(0).path("id").asText())
        .isNotEqualTo(mapper.readTree(second).get(0).path("id").asText());
    for (String query : List.of("?limit=0", "?limit=101", "?offset=-1", "?limit=bad")) {
      http.perform(get(ROUTE + query).header("Authorization", authorized(author)))
          .andExpect(status().isBadRequest());
    }
    http.perform(patch(ROUTE).header("Authorization", authorized(author)).contentType("application/json")
        .content("{}")).andExpect(status().isForbidden());
    http.perform(post("/api/v1/assessments/submissions").header("Authorization", authorized(author))
        .contentType("application/json").content("{}")).andExpect(status().isForbidden());
  }

  @Test
  void restrictedSchemaCannotAccessOtherDomainsAndHasNoCrossSchemaForeignKeys() {
    assertThat(jdbc.queryForObject("SELECT current_user", String.class)).isEqualTo("learning_test");
    assertDenied(() -> jdbc.queryForList("SELECT * FROM other_domain.private_data"));
    assertDenied(() -> jdbc.update("UPDATE other_domain.private_data SET id=1 WHERE false"));
    assertDenied(() -> jdbc.execute("CREATE TABLE public.forbidden (id INTEGER)"));
    assertDenied(() -> jdbc.execute("SET ROLE test"));
    assertThat(jdbc.queryForObject("""
        SELECT count(*) FROM pg_constraint c JOIN pg_class owned ON c.conrelid=owned.oid
        JOIN pg_namespace n ON owned.relnamespace=n.oid JOIN pg_class other ON c.confrelid=other.oid
        WHERE c.contype='f' AND n.nspname='learning_schema'
          AND other.relnamespace<>owned.relnamespace
        """, Integer.class)).isZero();
  }

  private void assertDenied(Runnable statement) {
    assertThatThrownBy(statement::run).rootCause().isInstanceOf(SQLException.class)
        .satisfies(failure -> assertThat(((SQLException) failure).getSQLState()).isEqualTo("42501"));
  }

  private JsonNode create(UUID owner, Map<String, Object> body) throws Exception {
    return mapper.readTree(http.perform(post(ROUTE).header("Authorization", authorized(owner))
        .contentType("application/json").content(mapper.writeValueAsString(body)))
        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
  }

  private Map<String, Object> request() {
    return new HashMap<>(Map.of("questionType", "NUMERIC", "conceptId", CONCEPT,
        "prompt", "Solve 2x + 3 = 11. What is x?", "expectedAnswer", "4",
        "explanation", "Subtract 3, then divide both sides by 2."));
  }

  private String authorized(UUID owner) throws Exception {
    return signed(owner.toString(), List.of("ASSESSMENT:CREATE"), List.of(), SECRET,
        Instant.now().plusSeconds(300), JWSAlgorithm.HS512);
  }

  private String signed(String identity, Object authorities, List<String> roles, String secret,
      Instant expiry, JWSAlgorithm algorithm) throws Exception {
    var claims = new JWTClaimsSet.Builder().subject("test-author").claim("userId", identity)
        .claim("authorities", authorities).claim("roles", roles).issueTime(new Date())
        .expirationTime(Date.from(expiry)).jwtID(UUID.randomUUID().toString()).build();
    var jwt = new SignedJWT(new JWSHeader(algorithm), claims);
    jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
    return "Bearer " + jwt.serialize();
  }
}
