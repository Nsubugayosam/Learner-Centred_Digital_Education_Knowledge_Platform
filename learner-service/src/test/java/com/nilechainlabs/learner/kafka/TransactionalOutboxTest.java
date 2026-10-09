package com.nilechainlabs.learner.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.learner.service.LearnerService;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** SR-INT-002/006: actual PostgreSQL transactions, including concurrent claims and rollback. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.kafka.listener.auto-startup=false"})
@Testcontainers(disabledWithoutDocker = true)
class TransactionalOutboxTest {
  @Container
  @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

  @Autowired LearnerService learners;
  @Autowired OutboxPublisher publisher;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired PlatformTransactionManager transactions;
  @MockitoBean KafkaTemplate<String, String> kafka;

  @BeforeEach
  void clear() {
    jdbc.update("DELETE FROM outbox_events");
    jdbc.update("DELETE FROM learners");
    reset(kafka);
    when(kafka.send(any(ProducerRecord.class)))
        .thenReturn(CompletableFuture.completedFuture(null));
  }

  @Test
  void profileAndVersionedIntentCommitTogetherWithoutSending() throws Exception {
    UUID user = UUID.randomUUID();
    String previous = MDC.get("correlationId");
    MDC.put("correlationId", "outbox-contract-test");
    UUID learner;
    try {
      learner = learners.createForUser(user).id();
    } finally {
      if (previous == null) {
        MDC.remove("correlationId");
      } else {
        MDC.put("correlationId", previous);
      }
    }
    JsonNode event = mapper.readTree(body());
    assertThat(event.path("eventType").asText()).isEqualTo("LearnerCreated");
    assertThat(event.path("eventVersion").isIntegralNumber()).isTrue();
    assertThat(event.path("eventVersion").asInt()).isEqualTo(1);
    assertThat(UUID.fromString(event.path("eventId").asText())).isNotNull();
    assertThat(event.path("producer").asText()).isEqualTo("learner-service");
    assertThat(event.path("aggregateType").asText()).isEqualTo("Learner");
    assertThat(event.path("aggregateId").asText()).isEqualTo(learner.toString());
    assertThat(event.path("payload").path("userId").asText()).isEqualTo(user.toString());
    assertThat(event.path("correlationId").asText()).isEqualTo("outbox-contract-test");
    assertThat(jdbc.queryForObject("SELECT status FROM outbox_events", String.class))
        .isEqualTo("PENDING");
    verifyNoInteractions(kafka);
  }

  @Test
  void rolledBackProfileLeavesNoPublicationIntent() {
    TransactionTemplate transaction = new TransactionTemplate(transactions);
    assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
      learners.createForUser(UUID.randomUUID());
      throw new IllegalStateException("rollback verification");
    })).isInstanceOf(IllegalStateException.class);
    assertThat(count("learners")).isZero();
    assertThat(count("outbox_events")).isZero();
    verifyNoInteractions(kafka);
  }

  @Test
  void failedIntentInsertRollsBackProfile() {
    jdbc.execute("ALTER TABLE outbox_events ADD CONSTRAINT test_reject_outbox CHECK (false) NOT VALID");
    try {
      assertThatThrownBy(() -> learners.createForUser(UUID.randomUUID()))
          .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
      assertThat(count("learners")).isZero();
      assertThat(count("outbox_events")).isZero();
      verifyNoInteractions(kafka);
    } finally {
      jdbc.execute("ALTER TABLE outbox_events DROP CONSTRAINT test_reject_outbox");
    }
  }

  @Test
  void uncommittedIntentIsInvisibleToAnotherWorker() {
    new TransactionTemplate(transactions).executeWithoutResult(status -> {
      learners.createForUser(UUID.randomUUID());
      assertThat(CompletableFuture.supplyAsync(publisher::publishNext).join()).isFalse();
    });
    assertThat(publisher.publishNext()).isTrue();
  }

  @Test
  void brokerFailureRetainsStableEventForRetry() {
    learners.createForUser(UUID.randomUUID());
    String original = body();
    when(kafka.send(any(ProducerRecord.class))).thenReturn(
        CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")));
    assertThat(publisher.publishNext()).isTrue();
    assertThat(jdbc.queryForObject("SELECT retry_count FROM outbox_events", Integer.class))
        .isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT status FROM outbox_events", String.class))
        .isEqualTo("PENDING");
    assertThat(body()).isEqualTo(original);
    assertThat(publisher.publishNext()).isFalse();
    jdbc.update("UPDATE outbox_events SET next_attempt_at = CURRENT_TIMESTAMP");
    when(kafka.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.completedFuture(null));
    assertThat(publisher.publishNext()).isTrue();
    assertThat(jdbc.queryForObject("SELECT published_at IS NOT NULL FROM outbox_events", Boolean.class))
        .isTrue();
    assertSamePublicationTwice(original);
  }

  @Test
  void rollbackAfterBrokerAckSafelyRepublishesSameIdentity() {
    learners.createForUser(UUID.randomUUID());
    String original = body();
    assertThatThrownBy(() -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
      assertThat(publisher.publishNext()).isTrue();
      throw new IllegalStateException("simulated database commit failure after broker ack");
    })).isInstanceOf(IllegalStateException.class);
    assertThat(jdbc.queryForObject("SELECT status FROM outbox_events", String.class))
        .isEqualTo("PENDING");
    assertThat(publisher.publishNext()).isTrue();
    assertSamePublicationTwice(original);
  }

  @Test
  void concurrentWorkersCannotClaimSamePendingRow() throws Exception {
    learners.createForUser(UUID.randomUUID());
    CompletableFuture<SendResult<String, String>> brokerAck = new CompletableFuture<>();
    CompletableFuture<Void> claimed = new CompletableFuture<>();
    when(kafka.send(any(ProducerRecord.class))).thenAnswer(invocation -> {
      claimed.complete(null);
      return brokerAck;
    });
    CompletableFuture<Boolean> first = CompletableFuture.supplyAsync(publisher::publishNext);
    try {
      claimed.get(3, TimeUnit.SECONDS);
      assertThat(publisher.publishNext()).isFalse();
    } finally {
      brokerAck.complete(null);
    }
    assertThat(first.get(3, TimeUnit.SECONDS)).isTrue();
    verify(kafka, times(1)).send(any(ProducerRecord.class));
  }

  private String body() {
    return jdbc.queryForObject("SELECT envelope::text FROM outbox_events", String.class);
  }

  private long count(String table) {
    // Table names are fixed test constants, never user input.
    return jdbc.queryForObject("SELECT count(*) FROM " + table, Long.class);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private void assertSamePublicationTwice(String expected) {
    ArgumentCaptor<ProducerRecord<String, String>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
    verify(kafka, times(2)).send(captor.capture());
    List<ProducerRecord<String, String>> deliveries = captor.getAllValues();
    assertThat(deliveries).allSatisfy(record -> {
      assertThat(record.topic()).isEqualTo("education.learner.events");
      assertThat(record.value()).isEqualTo(expected);
      assertThat(record.headers().lastHeader("eventId")).isNotNull();
      assertThat(record.headers().lastHeader("correlationId")).isNotNull();
    });
  }
}
