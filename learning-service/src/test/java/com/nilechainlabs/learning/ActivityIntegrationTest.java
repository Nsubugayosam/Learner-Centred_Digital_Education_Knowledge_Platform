package com.nilechainlabs.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.learning.activity.ActivityService;
import com.nilechainlabs.learning.activity.ActivityStatusRequest.Status;
import com.nilechainlabs.learning.activity.CreateActivityRequest;
import com.nilechainlabs.learning.kafka.LearningEventWriter;
import com.nilechainlabs.learning.kafka.OutboxPublisher;
import com.nilechainlabs.learning.service.LearnerProjectionService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Real restricted PostgreSQL, HTTP security, concurrent transitions and Kafka publication. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false",
    "spring.kafka.listener.auto-startup=false", "management.tracing.enabled=false", "debug=true",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@EmbeddedKafka(kraft = true, partitions = 3, topics = "education.learning.events",
    brokerProperties = {"offsets.topic.num.partitions=3"},
    bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@Testcontainers
@DirtiesContext
@ExtendWith(OutputCaptureExtension.class)
class ActivityIntegrationTest {
  private static final String ROUTE = "/api/v1/learning/activities";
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
  @Autowired ActivityService activities;
  @Autowired LearnerProjectionService projections;
  @Autowired OutboxPublisher publisher;
  @Autowired EmbeddedKafkaBroker broker;
  @Autowired PlatformTransactionManager transactions;
  @MockitoSpyBean(name = "kafkaTemplate") KafkaTemplate<?, ?> kafka;
  private UUID user;
  private UUID learner;

  @BeforeEach
  void clear() {
    jdbc.update("DELETE FROM outbox_events");
    jdbc.update("DELETE FROM learning_sessions");
    jdbc.update("DELETE FROM learning_activities");
    jdbc.update("DELETE FROM learner_projections");
    user = UUID.randomUUID();
    learner = UUID.randomUUID();
    projections.project(user, learner);
  }

  @Test
  void eventTopicIsDeclaredInInfrastructureManifest() throws Exception {
    var manifest = java.nio.file.Path.of(System.getProperty("basedir"), "..", "infra", "kafka", "topics.conf");
    assertThat(java.nio.file.Files.readAllLines(manifest)).contains(LearningEventWriter.TOPIC + ":3:1");
  }

  @Test
  void databaseCannotRepresentCompletedActivityWithoutCompletionTime() {
    UUID id = planned();
    assertThatThrownBy(() -> jdbc.update("""
        UPDATE learning_activities SET status='COMPLETED', started_at=CURRENT_TIMESTAMP
        WHERE learning_activity_id=?
        """, id)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    assertThat(activities.get(user, id).status()).isEqualTo("PLANNED");
  }

  @Test
  void independentHttpLifecycleCreatesOneSessionAndTwoFacts() throws Exception {
    var response = http.perform(post(ROUTE).with(jwt().jwt(t -> t.claim("userId", user.toString())))
        .contentType("application/json").content("{\"activityType\":\"READING\"}"))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PLANNED"))
        .andExpect(jsonPath("$.learnerId").value(learner.toString()))
        .andExpect(jsonPath("$.session").isEmpty()).andReturn();
    UUID id = UUID.fromString(mapper.readTree(response.getResponse().getContentAsString()).get("id").asText());
    patchStatus(user, id, "ACTIVE", 200);
    patchStatus(user, id, "ACTIVE", 200);
    patchStatus(user, id, "COMPLETED", 200);
    patchStatus(user, id, "COMPLETED", 200);
    http.perform(get(ROUTE + "/" + id).with(jwt().jwt(t -> t.claim("userId", user.toString()))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.session.status").value("COMPLETED"))
        .andExpect(jsonPath("$.session.endedAt").isNotEmpty())
        .andExpect(jsonPath("$.mastery").doesNotExist()).andExpect(jsonPath("$.grade").doesNotExist());
    assertThat(count("learning_sessions")).isEqualTo(1);
    assertThat(count("outbox_events")).isEqualTo(2);
    assertThat(jdbc.queryForList("SELECT status FROM outbox_events", String.class))
        .containsOnly("PENDING");
    List<String> types = jdbc.queryForList("SELECT event_type FROM outbox_events ORDER BY id", String.class);
    assertThat(types).containsExactly("LearningActivityStarted", "LearningActivityCompleted");
  }

  @Test
  void otherLearnerCannotDiscoverOrChangeActivity() throws Exception {
    UUID id = planned();
    UUID other = UUID.randomUUID();
    projections.project(other, UUID.randomUUID());
    http.perform(get(ROUTE).with(jwt().jwt(t -> t.claim("userId", other.toString()))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    for (UUID requested : List.of(id, UUID.randomUUID())) {
      http.perform(get(ROUTE + "/" + requested)
          .with(jwt().jwt(t -> t.claim("userId", other.toString()))))
          .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ACTIVITY_NOT_FOUND"));
      patchStatus(other, requested, "ACTIVE", 404);
    }
    assertThat(activities.get(user, id).status()).isEqualTo("PLANNED");
    assertThat(count("outbox_events")).isZero();
  }

  @Test
  void skippedBackwardsAndMissingIdentityCommandsFailClosed() throws Exception {
    UUID id = planned();
    http.perform(patch(ROUTE + "/" + id).with(jwt().jwt(t -> t.claim("userId", user.toString())))
        .contentType("application/json").content("{\"status\":\"COMPLETED\"}"))
        .andExpect(status().isConflict()).andExpect(header().doesNotExist("Retry-After"));
    patchStatus(user, id, "ACTIVE", 200);
    patchStatus(user, id, "PLANNED", 409);
    patchStatus(user, id, "COMPLETED", 200);
    patchStatus(user, id, "ACTIVE", 409);
    http.perform(get(ROUTE)).andExpect(status().isUnauthorized());
    http.perform(get(ROUTE).with(jwt())).andExpect(status().isUnauthorized());
    http.perform(get(ROUTE).header("Authorization", "Bearer invalid")).andExpect(status().isUnauthorized());
    assertThat(count("outbox_events")).isEqualTo(2);
  }

  @Test
  void concurrentStartsAndCompletionsAreIdempotent() {
    UUID id = planned();
    for (Status next : List.of(Status.ACTIVE, Status.COMPLETED)) {
      var futures = IntStream.range(0, 6)
          .mapToObj(i -> CompletableFuture.supplyAsync(() -> activities.transition(user, id, next)))
          .toList();
      futures.forEach(f -> assertThat(f.join().status()).isEqualTo(next.name()));
    }
    assertThat(count("learning_sessions")).isEqualTo(1);
    assertThat(count("outbox_events")).isEqualTo(2);
  }

  @Test
  void failedOutboxInsertRollsBackActivityAndSession() throws Exception {
    UUID id = planned();
    jdbc.execute("ALTER TABLE outbox_events ADD CONSTRAINT reject_test_intent CHECK (false) NOT VALID");
    try {
      patchStatus(user, id, "ACTIVE", 500);
      assertThat(activities.get(user, id).status()).isEqualTo("PLANNED");
      assertThat(activities.get(user, id).startedAt()).isNull();
      assertThat(count("learning_sessions")).isZero();
      assertThat(count("outbox_events")).isZero();
    } finally {
      jdbc.execute("ALTER TABLE outbox_events DROP CONSTRAINT reject_test_intent");
    }
  }

  @Test
  void forbiddenContextAndInvalidInputCannotPersistOrLeak(CapturedOutput output) throws Exception {
    String canary = "private-activity-" + UUID.randomUUID();
    for (String field : List.of("learnerId", "organisationId", "coachRelationshipId", "startedAt")) {
      var result = http.perform(post(ROUTE).with(jwt().jwt(t -> t.claim("userId", user.toString())))
          .contentType("application/json")
          .content(mapper.writeValueAsString(Map.of("activityType", "READING", field, canary))))
          .andExpect(status().isBadRequest()).andReturn();
      assertThat(result.getResponse().getContentAsString()).doesNotContain(canary);
    }
    for (String type : List.of("PRACTICE", "ASSESSMENT", "REVISION", canary)) {
      http.perform(post(ROUTE).with(jwt().jwt(t -> t.claim("userId", user.toString())))
          .contentType("application/json").content(mapper.writeValueAsString(Map.of("activityType", type))))
          .andExpect(status().isBadRequest());
    }
    assertThat(count("learning_activities")).isZero();
    assertThat(output.getAll()).doesNotContain(canary);
  }

  @Test
  void projectionLagAndPaginationRemainBounded() throws Exception {
    http.perform(post(ROUTE).with(jwt().jwt(t -> t.claim("userId", UUID.randomUUID().toString())))
        .contentType("application/json").content("{\"activityType\":\"READING\"}"))
        .andExpect(status().isConflict()).andExpect(header().string("Retry-After", "2"));
    planned();
    planned();
    http.perform(get(ROUTE + "?limit=1&offset=1")
        .with(jwt().jwt(t -> t.claim("userId", user.toString()))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    for (String query : List.of("?limit=0", "?limit=101", "?offset=-1", "?limit=x")) {
      http.perform(get(ROUTE + query).with(jwt().jwt(t -> t.claim("userId", user.toString()))))
          .andExpect(status().isBadRequest());
    }
  }

  @Test
  void uncommittedStateCannotBePublishedAndRollbackRemovesIntent() {
    UUID id = planned();
    assertThatThrownBy(() -> new TransactionTemplate(transactions).executeWithoutResult(state -> {
      activities.transition(user, id, Status.ACTIVE);
      assertThat(CompletableFuture.supplyAsync(publisher::publishNext).join()).isFalse();
      throw new IllegalStateException("rollback test");
    })).isInstanceOf(IllegalStateException.class);
    assertThat(activities.get(user, id).status()).isEqualTo("PLANNED");
    assertThat(count("learning_sessions")).isZero();
    assertThat(count("outbox_events")).isZero();
  }

  @Test
  @SuppressWarnings("unchecked")
  void brokerAcknowledgementThenDatabaseRollbackKeepsStableIdentity() {
    UUID id = planned();
    activities.transition(user, id, Status.ACTIVE);
    String original = jdbc.queryForObject("SELECT envelope::text FROM outbox_events", String.class);
    assertThatThrownBy(() -> new TransactionTemplate(transactions).executeWithoutResult(state -> {
      assertThat(publisher.publishNext()).isTrue();
      throw new IllegalStateException("simulated commit failure after broker acknowledgement");
    })).isInstanceOf(IllegalStateException.class);
    assertThat(jdbc.queryForObject("SELECT status FROM outbox_events", String.class)).isEqualTo("PENDING");
    assertThat(publisher.publishNext()).isTrue();
    assertThat(jdbc.queryForObject("SELECT envelope::text FROM outbox_events", String.class)).isEqualTo(original);
    assertThat(jdbc.queryForObject("SELECT status FROM outbox_events", String.class)).isEqualTo("PUBLISHED");
  }

  @Test
  @SuppressWarnings("unchecked")
  void brokerRetryPublishesStableOrderedVersionedFactsToActualKafka() throws Exception {
    UUID id = planned();
    MDC.put("correlationId", "activity-contract-test");
    try {
      activities.transition(user, id, Status.ACTIVE);
      activities.transition(user, id, Status.COMPLETED);
    } finally {
      MDC.remove("correlationId");
    }
    String original = jdbc.queryForObject("SELECT envelope::text FROM outbox_events ORDER BY id LIMIT 1", String.class);
    doReturn(CompletableFuture.failedFuture(new IllegalStateException("test broker outage")))
        .when(kafka).send(any(ProducerRecord.class));
    try {
      assertThat(publisher.publishNext()).isTrue();
      assertThat(publisher.publishNext()).isFalse();
      assertThat(jdbc.queryForObject("SELECT sum(retry_count) FROM outbox_events", Long.class)).isEqualTo(1);
    } finally {
      doCallRealMethod().when(kafka).send(any(ProducerRecord.class));
    }
    jdbc.update("UPDATE outbox_events SET next_attempt_at=CURRENT_TIMESTAMP");
    assertThat(publisher.publishNext()).isTrue();
    assertThat(publisher.publishNext()).isTrue();
    assertThat(publisher.publishNext()).isFalse();
    assertThat(jdbc.queryForList("SELECT status FROM outbox_events", String.class)).containsOnly("PUBLISHED");
    Map<String, Object> props = KafkaTestUtils.consumerProps("activity-" + UUID.randomUUID(), "false", broker);
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    try (var consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
        new StringDeserializer()).createConsumer()) {
      broker.consumeFromAnEmbeddedTopic(consumer, LearningEventWriter.TOPIC);
      var own = new java.util.ArrayList<org.apache.kafka.clients.consumer.ConsumerRecord<String, String>>();
      long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(15);
      while (own.size() < 2 && System.nanoTime() < deadline) {
        consumer.poll(Duration.ofMillis(500)).forEach(record -> {
          if (id.toString().equals(record.key())) own.add(record);
        });
      }
      assertThat(own).hasSize(2);
      assertThat(own.getFirst().value()).isEqualTo(original);
      assertThat(own.getFirst().offset()).isLessThan(own.getLast().offset());
      for (var record : own) {
        JsonNode event = mapper.readTree(record.value());
        assertThat(event.path("eventVersion").asInt()).isEqualTo(1);
        assertThat(event.path("producer").asText()).isEqualTo("learning-service");
        assertThat(event.path("aggregateId").asText()).isEqualTo(id.toString());
        assertThat(event.path("payload").path("learnerId").asText()).isEqualTo(learner.toString());
        assertThat(new String(record.headers().lastHeader("correlationId").value(), StandardCharsets.UTF_8))
            .isEqualTo("activity-contract-test");
        assertThat(new String(record.headers().lastHeader("eventId").value(), StandardCharsets.UTF_8))
            .isEqualTo(event.path("eventId").asText());
      }
    }
  }

  private UUID planned() {
    return activities.create(user, new CreateActivityRequest(CreateActivityRequest.Type.READING, null, null)).id();
  }

  private void patchStatus(UUID actor, UUID activityId, String next, int expected) throws Exception {
    http.perform(patch(ROUTE + "/" + activityId)
        .with(jwt().jwt(t -> t.claim("userId", actor.toString()))).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("status", next))))
        .andExpect(status().is(expected));
  }

  private long count(String table) {
    return jdbc.queryForObject("SELECT count(*) FROM " + table, Long.class);
  }
}
