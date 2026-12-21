package com.nilechainlabs.progress.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.progress.exception.InvalidLearnerEventException;
import com.nilechainlabs.progress.service.LearnerProjectionService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;

class LearnerProjectionConsumerTest {

  private LearnerProjectionService projections;
  private LearnerProjectionConsumer consumer;
  private Acknowledgment ack;

  @BeforeEach
  void setUp() {
    projections = mock(LearnerProjectionService.class);
    consumer = new LearnerProjectionConsumer(new ObjectMapper(), projections);
    ack = mock(Acknowledgment.class);
  }

  @Test
  void savesProjectionForLearnerCreatedEvent() {
    UUID userId = UUID.randomUUID();
    UUID learnerId = UUID.randomUUID();
    ConsumerRecord<String, String> record = legacyRecord(userId, learnerId);
    consumer.onLearnerEvent(record, ack);
    verify(projections).project(userId, learnerId);
    verify(ack).acknowledge();
  }

  @Test
  void propagatesProjectionFailureWithoutAcknowledging() {
    UUID userId = UUID.randomUUID();
    UUID learnerId = UUID.randomUUID();
    ConsumerRecord<String, String> record = legacyRecord(userId, learnerId);
    doThrow(new org.springframework.dao.DataAccessResourceFailureException("test outage"))
        .when(projections).project(userId, learnerId);
    assertThatThrownBy(() -> consumer.onLearnerEvent(record, ack))
        .isInstanceOf(org.springframework.dao.DataAccessResourceFailureException.class);
    verify(ack, never()).acknowledge();
  }

  @Test
  void malformedJsonIsRejectedWithoutAcknowledging() {
    ConsumerRecord<String, String> record = new ConsumerRecord<>("education.learner.events", 0, 0,
        "key", "private invalid input");
    assertThatThrownBy(() -> consumer.onLearnerEvent(record, ack))
        .isInstanceOf(InvalidLearnerEventException.class)
        .hasMessage("Learner event JSON is invalid");
    verify(projections, never()).project(any(), any());
    verify(ack, never()).acknowledge();
  }

  @Test
  void versionOneEnvelopeCommitsBeforeAcknowledging() throws Exception {
    UUID user = UUID.randomUUID();
    UUID learner = UUID.randomUUID();
    consumer.onLearnerEvent(versionOneRecord(user, learner), ack);
    var order = org.mockito.Mockito.inOrder(projections, ack);
    order.verify(projections).project(user, learner);
    order.verify(ack).acknowledge();
  }

  @Test
  void ignoresUnrelatedEventTypes() {
    ConsumerRecord<String, String> record = new ConsumerRecord<>("education.learner.events", 0, 0,
        "key", "{}");
    record.headers().add(new RecordHeader(KafkaHeaderConstants.EVENT_TYPE,
        "SomeOtherEvent".getBytes(StandardCharsets.UTF_8)));
    consumer.onLearnerEvent(record, ack);
    verify(projections, never()).project(any(), any());
    verify(ack).acknowledge();
  }

  private ConsumerRecord<String, String> versionOneRecord(UUID user, UUID learner)
      throws Exception {
    String json = new ObjectMapper().writeValueAsString(Map.of(
        "eventId", UUID.randomUUID(), "eventType", "LearnerCreated", "eventVersion", 1,
        "occurredAt", Instant.now().toString(), "producer", "learner-service",
        "correlationId", "consumer-contract-test", "aggregateType", "Learner",
        "aggregateId", learner, "payload", Map.of("userId", user, "learnerId", learner)));
    return new ConsumerRecord<>("education.learner.events", 0, 0, "key", json);
  }

  private ConsumerRecord<String, String> legacyRecord(UUID userId, UUID learnerId) {
    String json = """
        {"eventType":"LearnerCreatedEvent","payload":{"userId":"%s","learnerId":"%s"}}
        """.formatted(userId, learnerId);
    ConsumerRecord<String, String> record = new ConsumerRecord<>("education.learner.events", 0, 0,
        "key", json);
    record.headers().add(new RecordHeader(KafkaHeaderConstants.EVENT_TYPE,
        "LearnerCreatedEvent".getBytes(StandardCharsets.UTF_8)));
    return record;
  }
}
