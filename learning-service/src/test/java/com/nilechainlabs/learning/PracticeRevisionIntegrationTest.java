package com.nilechainlabs.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.learning.practice.PracticeModels;
import com.nilechainlabs.learning.practice.PracticeService;
import com.nilechainlabs.learning.revision.RevisionService;
import com.nilechainlabs.learning.service.LearnerProjectionService;
import com.nilechainlabs.learning.web.LearningRequestException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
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

/** Actual restricted migrations, known-answer practice, privacy, ownership and atomic facts. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false",
    "spring.kafka.listener.auto-startup=false", "management.tracing.enabled=false", "debug=true",
    "app.seed-starter-practice=true", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class PracticeRevisionIntegrationTest {
  private static final UUID SET = UUID.fromString("50000000-0000-0000-0000-000000000001");
  private static final UUID CONCEPT = UUID.fromString("30000000-0000-0000-0000-000000000002");
  private static final String BASE = "/api/v1/learning/";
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
  @Autowired PracticeService practice;
  @Autowired RevisionService revisions;
  @Autowired LearnerProjectionService projections;
  private UUID user;
  private UUID learner;

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM outbox_events");
    jdbc.update("DELETE FROM practice_responses");
    jdbc.update("DELETE FROM practice_attempts");
    jdbc.update("DELETE FROM revision_activities");
    jdbc.update("DELETE FROM learner_projections");
    jdbc.update("UPDATE practice_sets SET status='PUBLISHED'");
    user = UUID.randomUUID(); learner = UUID.randomUUID(); projections.project(user, learner);
  }

  @Test
  void completeIndependentPracticeWithRetriesAndWrongAnswerIsNotMastery() throws Exception {
    var attempt = start();
    UUID id = attempt.attempt().id();
    var wrong = practice.respond(user, id, response(attempt, 0, "5"));
    assertThat(wrong.correct()).isFalse();
    assertThat(wrong.feedback()).contains("Subtracting 3", "Divide both sides");
    assertThat(practice.respond(user, id, response(attempt, 0, "4.000")).correct()).isTrue();
    practice.respond(user, id, response(attempt, 1, "15"));
    practice.respond(user, id, response(attempt, 2, "3"));
    var completed = practice.complete(user, id);
    assertThat(completed.attempt().score()).isEqualTo(2);
    assertThat(completed.attempt().maximumScore()).isEqualTo(3);
    assertThat(completed.attempt().learnerId()).isEqualTo(learner);
    assertThat(completed.responses()).hasSize(4);
    assertThat(completed.items().getFirst().latestAnswer().answer()).isEqualTo("4.000");
    assertThat(practice.complete(user, id)).isEqualTo(completed);
    assertThat(eventCount("PracticeCompleted")).isEqualTo(1);
    http.perform(get(BASE + "practice-attempts/" + id).with(jwt().jwt(t -> t.claim("userId", user.toString()))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.attempt.score").value(2))
        .andExpect(jsonPath("$.attempt.mastery").doesNotExist())
        .andExpect(jsonPath("$.attempt.grade").doesNotExist());
    var event = mapper.readTree(jdbc.queryForObject(
        "SELECT envelope::text FROM outbox_events WHERE event_type='PracticeCompleted'", String.class));
    assertThat(event.path("eventVersion").asInt()).isEqualTo(1);
    assertThat(event.path("aggregateType").asText()).isEqualTo("PracticeAttempt");
    assertThat(event.path("payload").path("score").asInt()).isEqualTo(2);
    assertThat(event.toString()).doesNotContain("feedback", "answer", "expected_answer", "mastery");
  }

  @Test
  void knownNumericExpectationsAndCompletionFreezeAreEnforced() {
    var attempt = start();
    for (int i = 0; i < 3; i++) {
      var result = practice.respond(user, attempt.attempt().id(), response(attempt, i, List.of("4", "15", "-3").get(i)));
      assertThat(result.correct()).isTrue(); assertThat(result.feedback()).contains("Check:");
    }
    assertThat(practice.complete(user, attempt.attempt().id()).attempt().score()).isEqualTo(3);
    assertThatThrownBy(() -> practice.respond(user, attempt.attempt().id(), response(attempt, 0, "0")))
        .isInstanceOf(LearningRequestException.class).extracting("code").isEqualTo("PRACTICE_CLOSED");
  }

  @Test
  void incompletePracticeCannotCompleteAndResponseMustBelongToSet() {
    var attempt = start(); UUID id = attempt.attempt().id();
    assertThatThrownBy(() -> practice.complete(user, id)).isInstanceOf(LearningRequestException.class)
        .extracting("code").isEqualTo("PRACTICE_INCOMPLETE");
    assertThatThrownBy(() -> practice.respond(user, id, new PracticeModels.ResponseRequest(UUID.randomUUID(), "4")))
        .isInstanceOf(LearningRequestException.class).extracting("code").isEqualTo("PRACTICE_ITEM_NOT_FOUND");
    assertThat(eventCount("PracticeCompleted")).isZero();
    assertThat(practice.get(user, id).attempt().status()).isEqualTo("ACTIVE");
  }

  @Test
  void catalogueHidesKeysAndDraftsButHistorySurvivesArchival() throws Exception {
    var attempt = start(); UUID id = attempt.attempt().id();
    String body = http.perform(get(BASE + "practice-sets?conceptId=" + CONCEPT)
        .with(jwt().jwt(t -> t.claim("userId", user.toString())))).andExpect(status().isOk())
        .andExpect(jsonPath("$[0].itemCount").value(3)).andReturn().getResponse().getContentAsString();
    assertThat(body).doesNotContain("expectedAnswer", "explanation");
    assertThat(mapper.writeValueAsString(attempt)).doesNotContain("expectedAnswer", "explanation");
    jdbc.update("UPDATE practice_sets SET status='ARCHIVED' WHERE practice_set_id=?", SET);
    assertThat(practice.sets(CONCEPT, 20, 0)).isEmpty();
    assertThatThrownBy(() -> start()).isInstanceOf(LearningRequestException.class);
    assertThat(practice.get(user, id).attempt().version()).isEqualTo(1);
  }

  @Test
  void repeatAttemptsHaveUniqueNumbersAndPrivateBoundedHistory() {
    var futures = IntStream.range(0, 4).mapToObj(i -> CompletableFuture.supplyAsync(this::start)).toList();
    assertThat(futures.stream().map(f -> f.join().attempt().attemptNumber()).toList())
        .containsExactlyInAnyOrder(1, 2, 3, 4);
    assertThat(practice.history(user, SET, 2, 0)).hasSize(2);
    assertThat(practice.history(user, SET, 2, 2)).hasSize(2);
    assertThat(eventCount("PracticeAttemptStarted")).isEqualTo(4);
  }

  @Test
  void otherLearnerCannotReadRespondCompleteOrSeePrivateHistory() throws Exception {
    var attempt = start(); UUID other = UUID.randomUUID(); projections.project(other, UUID.randomUUID());
    assertThat(practice.history(other, null, 20, 0)).isEmpty();
    for (UUID id : List.of(attempt.attempt().id(), UUID.randomUUID())) {
      http.perform(get(BASE + "practice-attempts/" + id).with(jwt().jwt(t -> t.claim("userId", other.toString()))))
          .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PRACTICE_ATTEMPT_NOT_FOUND"));
      http.perform(post(BASE + "practice-attempts/" + id + "/complete")
          .with(jwt().jwt(t -> t.claim("userId", other.toString())))).andExpect(status().isNotFound());
      http.perform(post(BASE + "practice-attempts/" + id + "/responses")
          .with(jwt().jwt(t -> t.claim("userId", other.toString()))).contentType("application/json")
          .content(mapper.writeValueAsString(response(attempt, 0, "4")))).andExpect(status().isNotFound());
    }
  }

  @Test
  void forgedIdentityScoreAndInvalidPrivateAnswersAreRejected(CapturedOutput output) throws Exception {
    var attempt = start(); UUID id = attempt.attempt().id(); String canary = "private-response-" + UUID.randomUUID();
    for (String field : List.of("learnerId", "organisationId", "score")) {
      http.perform(post(BASE + "practice-sets/" + SET + "/attempts")
          .with(jwt().jwt(t -> t.claim("userId", user.toString()))).contentType("application/json")
          .content(mapper.writeValueAsString(Map.of(field, canary)))).andExpect(status().isBadRequest());
      http.perform(post(BASE + "practice-attempts/" + id + "/complete")
          .with(jwt().jwt(t -> t.claim("userId", user.toString()))).contentType("application/json")
          .content(mapper.writeValueAsString(Map.of(field, canary)))).andExpect(status().isBadRequest());
    }
    for (String invalid : List.of(canary, "1e999999999", "NaN", "9999999999999", "0.123456789", " ")) {
      var result = http.perform(post(BASE + "practice-attempts/" + id + "/responses")
          .with(jwt().jwt(t -> t.claim("userId", user.toString()))).contentType("application/json")
          .content(mapper.writeValueAsString(response(attempt, 0, invalid))))
          .andExpect(status().isBadRequest()).andReturn();
      assertThat(result.getResponse().getContentAsString()).doesNotContain(canary);
    }
    assertThat(output.getAll()).doesNotContain(canary);
    assertThat(practice.get(user, id).responses()).isEmpty();
  }

  @Test
  void concurrencyProducesOnePracticeCompletionAndOneRevisionCompletion() {
    var attempt = start(); UUID id = attempt.attempt().id();
    for (int i = 0; i < 3; i++) practice.respond(user, id, response(attempt, i, "0"));
    var futures = IntStream.range(0, 5).mapToObj(i -> CompletableFuture.supplyAsync(() -> practice.complete(user, id))).toList();
    futures.forEach(f -> assertThat(f.join().attempt().score()).isZero());
    assertThat(eventCount("PracticeCompleted")).isEqualTo(1);
    var revision = revisions.schedule(user, new RevisionService.Request(CONCEPT, Instant.now()));
    var completions = IntStream.range(0, 5).mapToObj(i -> CompletableFuture.supplyAsync(() -> revisions.complete(user, revision.id()))).toList();
    completions.forEach(f -> assertThat(f.join().status()).isEqualTo("COMPLETED"));
    assertThat(eventCount("RevisionCompleted")).isEqualTo(1);
  }

  @Test
  void failedIntentRollsBackStartPracticeCompletionAndRevisionSchedule() {
    var attempt = start(); UUID id = attempt.attempt().id();
    for (int i = 0; i < 3; i++) practice.respond(user, id, response(attempt, i, "0"));
    jdbc.execute("ALTER TABLE outbox_events ADD CONSTRAINT reject_practice_intent CHECK(false) NOT VALID");
    try {
      assertThatThrownBy(this::start).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
      assertThat(practice.history(user, SET, 20, 0)).hasSize(1);
      assertThatThrownBy(() -> practice.complete(user, id)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
      assertThat(practice.get(user, id).attempt().status()).isEqualTo("ACTIVE");
      assertThatThrownBy(() -> revisions.schedule(user, new RevisionService.Request(CONCEPT, Instant.now())))
          .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
      assertThat(revisions.list(user, 20, 0)).isEmpty();
    } finally { jdbc.execute("ALTER TABLE outbox_events DROP CONSTRAINT reject_practice_intent"); }
  }

  @Test
  void revisionIsPrivateAndScheduleAndCompletionFactsDoNotContainMastery() throws Exception {
    var revision = revisions.schedule(user, new RevisionService.Request(CONCEPT, Instant.now().plusSeconds(86400)));
    UUID other = UUID.randomUUID(); projections.project(other, UUID.randomUUID());
    assertThat(revisions.list(other, 20, 0)).isEmpty();
    http.perform(post(BASE + "revision/" + revision.id() + "/complete")
        .with(jwt().jwt(t -> t.claim("userId", other.toString())))).andExpect(status().isNotFound());
    assertThat(revisions.complete(user, revision.id()).status()).isEqualTo("COMPLETED");
    assertThat(eventCount("RevisionScheduled")).isEqualTo(1);
    assertThat(eventCount("RevisionCompleted")).isEqualTo(1);
    for (String json : jdbc.queryForList("SELECT envelope::text FROM outbox_events", String.class)) {
      var event = mapper.readTree(json); assertThat(event.path("aggregateType").asText()).isEqualTo("RevisionActivity");
      assertThat(event.path("payload").path("conceptId").asText()).isEqualTo(CONCEPT.toString());
      assertThat(json).doesNotContain("mastery", "grade", "score");
    }
  }

  @Test
  void anonymousMissingIdentityAndUnboundedPagesFailClosed() throws Exception {
    for (String path : List.of("practice-sets", "practice-attempts", "revision")) {
      http.perform(get(BASE + path)).andExpect(status().isUnauthorized());
      http.perform(get(BASE + path).with(jwt())).andExpect(status().isUnauthorized());
      for (String query : List.of("?limit=101", "?offset=-1", "?limit=0")) {
        http.perform(get(BASE + path + query).with(jwt().jwt(t -> t.claim("userId", user.toString()))))
            .andExpect(status().isBadRequest());
      }
    }
  }

  private PracticeModels.Attempt start() { return practice.start(user, SET); }

  private PracticeModels.ResponseRequest response(PracticeModels.Attempt attempt, int position, String value) {
    return new PracticeModels.ResponseRequest(attempt.items().get(position).id(), value);
  }

  private long eventCount(String type) {
    return jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE event_type=?", Long.class, type);
  }
}
