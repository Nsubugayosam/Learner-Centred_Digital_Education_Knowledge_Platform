package com.nilechainlabs.progress.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.progress.evidence.LearningEvidenceService;
import com.nilechainlabs.progress.exception.InvalidEvidenceEventException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;

class LearningEvidenceConsumerTest {

  private static final String TOPIC = "education.learning.events";
  private LearningEvidenceService evidence;
  private LearningEvidenceConsumer consumer;
  private Acknowledgment ack;

  @BeforeEach
  void setUp() {
    evidence = mock(LearningEvidenceService.class);
    consumer = new LearningEvidenceConsumer(new ObjectMapper(), evidence);
    ack = mock(Acknowledgment.class);
  }

  @Test
  void practiceCompletedIsRecordedAsEvidenceWithConceptAndScore() throws Exception {
    UUID learner = UUID.randomUUID();
    UUID concept = UUID.randomUUID();
    UUID eventId = UUID.randomUUID();
    UUID attemptId = UUID.randomUUID();
    Instant occurredAt = Instant.now();
    consumer.onLearningEvent(record("PracticeCompleted", eventId, attemptId, occurredAt,
        Map.of("learnerId", learner, "conceptId", concept, "score", 3, "maximumScore", 3)), ack);
    verify(evidence).record(eventId, learner, concept, "PRACTICE_COMPLETED", attemptId, 3, 3,
        occurredAt);
    verify(ack).acknowledge();
  }

  @Test
  void assessmentMarkedIsRecordedWithoutAConceptId() throws Exception {
    UUID learner = UUID.randomUUID();
    UUID eventId = UUID.randomUUID();
    UUID attemptId = UUID.randomUUID();
    Instant occurredAt = Instant.now();
    consumer.onLearningEvent(record("AssessmentMarked", eventId, attemptId, occurredAt,
        Map.of("learnerId", learner, "score", 1, "maximumScore", 1)), ack);
    verify(evidence).record(eq(eventId), eq(learner), isNull(), eq("ASSESSMENT_MARKED"),
        eq(attemptId), eq(1), eq(1), eq(occurredAt));
    verify(ack).acknowledge();
  }

  @Test
  void revisionCompletedIsRecordedWithoutAScore() throws Exception {
    UUID learner = UUID.randomUUID();
    UUID concept = UUID.randomUUID();
    UUID eventId = UUID.randomUUID();
    UUID revisionId = UUID.randomUUID();
    Instant occurredAt = Instant.now();
    consumer.onLearningEvent(record("RevisionCompleted", eventId, revisionId, occurredAt,
        Map.of("learnerId", learner, "conceptId", concept)), ack);
    verify(evidence).record(eq(eventId), eq(learner), eq(concept), eq("REVISION_COMPLETED"),
        eq(revisionId), isNull(), isNull(), eq(occurredAt));
    verify(ack).acknowledge();
  }

  @Test
  void ignoresUnrelatedEventTypes() {
    ConsumerRecord<String, String> rec = new ConsumerRecord<>(TOPIC, 0, 0, "key", "{}");
    rec.headers().add(new RecordHeader(KafkaHeaderConstants.EVENT_TYPE,
        "LearningActivityStarted".getBytes(StandardCharsets.UTF_8)));
    consumer.onLearningEvent(rec, ack);
    verify(evidence, never()).record(any(), any(), any(), any(), any(), any(), any(), any());
    verify(ack).acknowledge();
  }

  @Test
  void malformedJsonIsRejectedWithoutAcknowledging() {
    ConsumerRecord<String, String> rec = new ConsumerRecord<>(TOPIC, 0, 0, "key",
        "private invalid input");
    assertThatThrownBy(() -> consumer.onLearningEvent(rec, ack))
        .isInstanceOf(InvalidEvidenceEventException.class);
    verify(evidence, never()).record(any(), any(), any(), any(), any(), any(), any(), any());
    verify(ack, never()).acknowledge();
  }

  @Test
  void unexpectedProducerIsRejected() throws Exception {
    UUID eventId = UUID.randomUUID();
    UUID aggregateId = UUID.randomUUID();
    String json = new ObjectMapper().writeValueAsString(Map.of(
        "eventId", eventId, "eventType", "PracticeCompleted", "eventVersion", 1,
        "occurredAt", Instant.now().toString(), "producer", "untrusted-service",
        "correlationId", "test", "aggregateType", "PracticeAttempt", "aggregateId", aggregateId,
        "payload", Map.of("learnerId", UUID.randomUUID())));
    ConsumerRecord<String, String> rec = new ConsumerRecord<>(TOPIC, 0, 0, "key", json);
    assertThatThrownBy(() -> consumer.onLearningEvent(rec, ack))
        .isInstanceOf(InvalidEvidenceEventException.class);
    verify(evidence, never()).record(any(), any(), any(), any(), any(), any(), any(), any());
    verify(ack, never()).acknowledge();
  }

  @Test
  void inconsistentScoreFieldsAreRejected() throws Exception {
    UUID learner = UUID.randomUUID();
    Map<String, Object> payload = new HashMap<>(Map.of("learnerId", learner, "score", 2));
    ConsumerRecord<String, String> rec = record("PracticeCompleted", UUID.randomUUID(),
        UUID.randomUUID(), Instant.now(), payload);
    assertThatThrownBy(() -> consumer.onLearningEvent(rec, ack))
        .isInstanceOf(InvalidEvidenceEventException.class);
    verify(evidence, never()).record(any(), any(), any(), any(), any(), any(), any(), any());
    verify(ack, never()).acknowledge();
  }

  @Test
  void assessmentConceptResultsBecomeConceptEvidenceWithStableIds() throws Exception {
    UUID learner = UUID.randomUUID();
    UUID algebra = UUID.randomUUID();
    UUID geometry = UUID.randomUUID();
    UUID eventId = UUID.randomUUID();
    UUID attemptId = UUID.randomUUID();
    Instant occurredAt = Instant.now();
    consumer.onLearningEvent(record("AssessmentMarked", eventId, attemptId, occurredAt,
        Map.of("learnerId", learner, "score", 3, "maximumScore", 5, "conceptResults", List.of(
            Map.of("conceptId", algebra, "score", 2, "maximumScore", 2),
            Map.of("conceptId", geometry, "score", 1, "maximumScore", 3)))), ack);
    verify(evidence).record(eq(eventId), eq(learner), isNull(), eq("ASSESSMENT_MARKED"),
        eq(attemptId), eq(3), eq(5), eq(occurredAt));
    verify(evidence).record(UUID.nameUUIDFromBytes((eventId + ":" + algebra)
        .getBytes(StandardCharsets.UTF_8)), learner, algebra, "ASSESSMENT_MARKED", attemptId, 2, 2,
        occurredAt);
    verify(evidence).record(UUID.nameUUIDFromBytes((eventId + ":" + geometry)
        .getBytes(StandardCharsets.UTF_8)), learner, geometry, "ASSESSMENT_MARKED", attemptId, 1, 3,
        occurredAt);
    verify(ack).acknowledge();
  }

  @Test
  void aConceptBreakdownThatDoesNotMatchTheMarkRecordsNothing() throws Exception {
    UUID learner = UUID.randomUUID();
    UUID concept = UUID.randomUUID();
    for (List<Map<String, Object>> bad : List.of(
        List.<Map<String, Object>>of(Map.of("conceptId", concept, "score", 2, "maximumScore", 2)),
        List.<Map<String, Object>>of(Map.of("conceptId", concept, "score", 1, "maximumScore", 1),
            Map.of("conceptId", concept, "score", 0, "maximumScore", 1)),
        List.<Map<String, Object>>of(Map.of("conceptId", concept, "score", 3, "maximumScore", 2)))) {
      assertThatThrownBy(() -> consumer.onLearningEvent(record("AssessmentMarked",
          UUID.randomUUID(), UUID.randomUUID(), Instant.now(), Map.of("learnerId", learner,
              "score", 1, "maximumScore", 2, "conceptResults", bad)), ack))
          .isInstanceOf(InvalidEvidenceEventException.class);
    }
    verify(evidence, never()).record(any(), any(), any(), any(), any(), any(), any(), any());
    verify(ack, never()).acknowledge();
  }

  private ConsumerRecord<String, String> record(String eventType, UUID eventId,
      UUID aggregateId, Instant occurredAt, Map<String, Object> payload) throws Exception {
    String json = new ObjectMapper().writeValueAsString(Map.of(
        "eventId", eventId, "eventType", eventType, "eventVersion", 1,
        "occurredAt", occurredAt.toString(), "producer", "learning-service",
        "correlationId", "test", "aggregateType", "x", "aggregateId", aggregateId,
        "payload", payload));
    return new ConsumerRecord<>(TOPIC, 0, 0, "key", json);
  }
}
