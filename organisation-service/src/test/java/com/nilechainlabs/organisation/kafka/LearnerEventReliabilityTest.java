package com.nilechainlabs.organisation.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.organisation.service.LearnerProjectionService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Exercises the real listener, error handler, Kafka offsets and PostgreSQL projection. */
@SpringBootTest(properties = {
    "eureka.client.enabled=false", "app.outbox.scheduling-enabled=false", "spring.flyway.create-schemas=true",
    "spring.kafka.consumer.group-id=organisation-service-test-group",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL",
    "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
    "spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.StringSerializer"
})
@EmbeddedKafka(kraft = true, partitions = 3,
    topics = {"education.learner.events", "education.learner.events.dlt"},
    brokerProperties = {"offsets.topic.num.partitions=3"},
    bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@Testcontainers
@DirtiesContext
class LearnerEventReliabilityTest {
  private static final String SOURCE = "education.learner.events";
  private static final String DLT = "education.learner.events.dlt";
  @Container
  @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withUrlParam("currentSchema", "organisation_schema");

  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired EmbeddedKafkaBroker broker;
  @MockitoSpyBean LearnerProjectionService projections;
  @MockitoSpyBean(name = "kafkaTemplate") KafkaTemplate<?, ?> kafka;
  @Autowired KafkaTemplate<String, String> sender;

  @BeforeEach
  void clear() {
    reset(projections, kafka);
    jdbc.update("DELETE FROM learner_projections");
  }

  @Test
  void duplicateAndLegacyDeliveryPreserveOneProjection() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    String event = event(user, learner, 1);
    send(event);
    send(event);
    String legacy = mapper.writeValueAsString(Map.of("eventType", "LearnerCreatedEvent",
        "eventVersion", "1.0", "payload", Map.of("userId", user, "learnerId", learner)));
    RecordMetadata last = send(legacy);
    awaitCommitted(last);
    assertThat(count(user)).isEqualTo(1);
    assertThat(projected(user)).isEqualTo(learner);
    verify(projections, times(3)).project(user, learner);
  }

  @Test
  void concurrentDatabaseDeliveryIsIdempotent() {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    CompletableFuture.allOf(
        CompletableFuture.runAsync(() -> projections.project(user, learner)),
        CompletableFuture.runAsync(() -> projections.project(user, learner))).join();
    assertThat(count(user)).isEqualTo(1);
    assertThat(projected(user)).isEqualTo(learner);
  }

  @Test
  void conflictingIdentityIsDeadLetteredWithoutOverwritingExistingLearner() throws Exception {
    UUID user = UUID.randomUUID();
    UUID existing = UUID.randomUUID();
    projections.project(user, existing);
    String conflict = event(user, UUID.randomUUID(), 1);
    try (Consumer<String, String> deadLetters = deadLetters()) {
      RecordMetadata source = send(conflict);
      ConsumerRecord<String, String> rejected = find(deadLetters, conflict);
      awaitCommitted(source);
      assertThat(header(rejected, "retryCount")).isEqualTo("0");
      assertThat(projected(user)).isEqualTo(existing);
      assertThat(count(user)).isEqualTo(1);
    }
  }

  @Test
  void transientFailureRetriesBeforeAcknowledging() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    doThrow(new DataAccessResourceFailureException("test outage"))
        .doCallRealMethod().when(projections).project(user, learner);
    RecordMetadata source = send(event(user, learner, 1));
    awaitCommitted(source);
    assertThat(projected(user)).isEqualTo(learner);
    verify(projections, times(2)).project(user, learner);
  }

  @Test
  void exhaustedRetriesPublishOriginalAndMetadataBeforeCommit() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    String original = event(user, learner, 1);
    doThrow(new DataAccessResourceFailureException("test outage"))
        .when(projections).project(user, learner);
    try (Consumer<String, String> deadLetters = deadLetters()) {
      RecordMetadata source = send(original);
      ConsumerRecord<String, String> deadLetter = find(deadLetters, original);
      awaitCommitted(source);
      assertThat(deadLetter.partition()).isEqualTo(source.partition());
      assertThat(header(deadLetter, "retryCount")).isEqualTo("2");
      assertThat(header(deadLetter, "consumer")).isEqualTo("organisation-service");
      assertThat(header(deadLetter, "failedAt")).isNotBlank();
      assertThat(header(deadLetter, "eventId"))
          .isEqualTo(mapper.readTree(original).path("eventId").asText());
      assertThat(header(deadLetter, KafkaHeaders.DLT_ORIGINAL_TOPIC)).isEqualTo(SOURCE);
      assertThat(deadLetter.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_MESSAGE)).isNull();
      assertThat(count(user)).isZero();
      verify(projections, times(3)).project(user, learner);
    }
  }

  @Test
  void unsupportedVersionGoesToDltAndCorrectedReplayCanProject() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    String original = event(user, learner, 2);
    try (Consumer<String, String> deadLetters = deadLetters()) {
      RecordMetadata source = send(original);
      ConsumerRecord<String, String> rejected = find(deadLetters, original);
      awaitCommitted(source);
      assertThat(header(rejected, "retryCount")).isEqualTo("0");
      assertThat(count(user)).isZero();
      var corrected = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(original);
      corrected.put("eventVersion", 1);
      awaitCommitted(send(mapper.writeValueAsString(corrected)));
      assertThat(projected(user)).isEqualTo(learner);
    }
  }

  @Test
  void failedDeadLetterPublicationCannotCommitSourceOffset() throws Exception {
    UUID user = UUID.randomUUID();
    String original = event(user, UUID.randomUUID(), 2);
    AtomicBoolean allowRecovery = new AtomicBoolean(false);
    AtomicInteger failedSends = new AtomicInteger();
    doAnswer(invocation -> {
      ProducerRecord<?, ?> record = invocation.getArgument(0);
      if (DLT.equals(record.topic()) && !allowRecovery.get()) {
        failedSends.incrementAndGet();
        return CompletableFuture.failedFuture(new IllegalStateException("test DLT unavailable"));
      }
      return invocation.callRealMethod();
    }).when(kafka).send(any(ProducerRecord.class));
    try (Consumer<String, String> deadLetters = deadLetters()) {
      RecordMetadata source = send(original);
      try {
        await().atMost(Duration.ofSeconds(20)).until(() -> failedSends.get() > 0);
        assertThat(committed(source)).isLessThanOrEqualTo(source.offset());
        assertThat(count(user)).isZero();
      } finally {
        allowRecovery.set(true);
      }
      find(deadLetters, original);
      awaitCommitted(source);
    } finally {
      allowRecovery.set(true);
    }
  }

  private String event(UUID user, UUID learner, int version) throws Exception {
    return mapper.writeValueAsString(Map.of(
        "eventId", UUID.randomUUID(), "eventType", "LearnerCreated", "eventVersion", version,
        "occurredAt", Instant.now().toString(), "producer", "learner-service",
        "correlationId", UUID.randomUUID(), "aggregateType", "Learner", "aggregateId", learner,
        "payload", Map.of("userId", user, "learnerId", learner)));
  }

  private RecordMetadata send(String value) throws Exception {
    return sender.send(new ProducerRecord<>(SOURCE, 0, "reliability-test", value))
        .get(10, java.util.concurrent.TimeUnit.SECONDS).getRecordMetadata();
  }

  private Consumer<String, String> deadLetters() {
    Map<String, Object> props = KafkaTestUtils.consumerProps(UUID.randomUUID().toString(), "false", broker);
    Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(props,
        new StringDeserializer(), new StringDeserializer()).createConsumer();
    List<TopicPartition> partitions = List.of(new TopicPartition(DLT, 0),
        new TopicPartition(DLT, 1), new TopicPartition(DLT, 2));
    consumer.assign(partitions);
    consumer.seekToBeginning(partitions);
    return consumer;
  }

  private ConsumerRecord<String, String> find(Consumer<String, String> consumer, String value) {
    List<ConsumerRecord<String, String>> records = new ArrayList<>();
    await().atMost(Duration.ofSeconds(25)).until(() -> {
      consumer.poll(Duration.ofMillis(200)).forEach(records::add);
      return records.stream().anyMatch(record -> value.equals(record.value()));
    });
    return records.stream().filter(record -> value.equals(record.value())).findFirst().orElseThrow();
  }

  private void awaitCommitted(RecordMetadata record) {
    await().atMost(Duration.ofSeconds(25)).until(() -> committed(record) > record.offset());
  }

  private long committed(RecordMetadata record) throws Exception {
    try (AdminClient admin = AdminClient.create(Map.of("bootstrap.servers", broker.getBrokersAsString()))) {
      var offsets = admin.listConsumerGroupOffsets("organisation-service-test-group")
          .partitionsToOffsetAndMetadata().get(5, java.util.concurrent.TimeUnit.SECONDS);
      var offset = offsets.get(new TopicPartition(record.topic(), record.partition()));
      return offset == null ? -1 : offset.offset();
    }
  }

  private long count(UUID user) {
    return jdbc.queryForObject("SELECT count(*) FROM learner_projections WHERE user_id = ?",
        Long.class, user);
  }

  private UUID projected(UUID user) {
    return jdbc.queryForObject("SELECT learner_id FROM learner_projections WHERE user_id = ?",
        UUID.class, user);
  }

  private String header(ConsumerRecord<?, ?> record, String name) {
    Header header = record.headers().lastHeader(name);
    return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
  }
}
