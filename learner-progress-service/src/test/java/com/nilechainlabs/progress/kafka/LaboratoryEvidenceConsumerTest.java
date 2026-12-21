package com.nilechainlabs.progress.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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

class LaboratoryEvidenceConsumerTest {
  private static final String TYPE = "ExperimentEvidenceRecorded";
  private final UUID learner = UUID.randomUUID();
  private final UUID attempt = UUID.randomUUID();
  private final UUID eventId = UUID.randomUUID();
  private final Instant occurredAt = Instant.parse("2026-11-05T10:00:00Z");
  private LearningEvidenceService evidence;
  private LaboratoryEvidenceConsumer consumer;
  private Acknowledgment ack;

  @BeforeEach
  void setUp() {
    evidence = mock(LearningEvidenceService.class);
    consumer = new LaboratoryEvidenceConsumer(new ObjectMapper(), evidence);
    ack = mock(Acknowledgment.class);
  }

  private Map<String, Object> payload(Object concepts) {
    Map<String, Object> payload = new HashMap<>();
    payload.put("learnerId", learner.toString());
    payload.put("experimentAttemptId", attempt.toString());
    payload.put("conceptIds", concepts);
    return payload;
  }

  private ConsumerRecord<String, String> record(String type, String producer,
      Map<String, Object> payload) throws Exception {
    Map<String, Object> envelope = new HashMap<>();
    envelope.put("eventId", eventId.toString());
    envelope.put("eventType", type);
    envelope.put("eventVersion", 1);
    envelope.put("occurredAt", occurredAt.toString());
    envelope.put("producer", producer);
    envelope.put("payload", payload);
    ConsumerRecord<String, String> record = new ConsumerRecord<>("education.laboratory.events", 0,
        0L, "key", new ObjectMapper().writeValueAsString(envelope));
    record.headers().add(new RecordHeader(KafkaHeaderConstants.EVENT_TYPE,
        type.getBytes(StandardCharsets.UTF_8)));
    return record;
  }

  @Test
  void evidenceWithoutConceptsIsOneRowWithNoScore() throws Exception {
    consumer.onLaboratoryEvent(record(TYPE, "laboratory-service", payload(List.of())), ack);
    verify(evidence).record(eventId, learner, null, "EXPERIMENT_EVIDENCE", attempt, null, null,
        occurredAt);
    verify(ack).acknowledge();
  }

  @Test
  void eachConceptGetsItsOwnRowAndAScoreOnTheEventIsNeverTaken() throws Exception {
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    Map<String, Object> payload = payload(List.of(first.toString(), second.toString()));
    payload.put("score", 10);
    payload.put("maximumScore", 10);
    consumer.onLaboratoryEvent(record(TYPE, "laboratory-service", payload), ack);
    verify(evidence).record(any(), eq(learner), eq(first), eq("EXPERIMENT_EVIDENCE"), eq(attempt),
        isNull(), isNull(), eq(occurredAt));
    verify(evidence).record(any(), eq(learner), eq(second), eq("EXPERIMENT_EVIDENCE"), eq(attempt),
        isNull(), isNull(), eq(occurredAt));
    verify(evidence, times(2)).record(any(), any(), any(), any(), any(), isNull(), isNull(), any());
  }

  @Test
  void otherLaboratoryFactsAreIgnored() throws Exception {
    consumer.onLaboratoryEvent(record("ExperimentCompleted", "laboratory-service",
        payload(List.of())), ack);
    verify(evidence, never()).record(any(), any(), any(), any(), any(), any(), any(), any());
    verify(ack).acknowledge();
  }

  @Test
  void anotherProducerAndABadConceptListAreRejectedBeforeAnythingIsWritten() throws Exception {
    ConsumerRecord<String, String> forged = record(TYPE, "learning-service", payload(List.of()));
    assertThatThrownBy(() -> consumer.onLaboratoryEvent(forged, ack))
        .isInstanceOf(InvalidEvidenceEventException.class);
    UUID concept = UUID.randomUUID();
    ConsumerRecord<String, String> repeated = record(TYPE, "laboratory-service",
        payload(List.of(concept.toString(), concept.toString())));
    assertThatThrownBy(() -> consumer.onLaboratoryEvent(repeated, ack))
        .isInstanceOf(InvalidEvidenceEventException.class);
    ConsumerRecord<String, String> malformed = record(TYPE, "laboratory-service",
        payload(List.of("not-a-uuid")));
    assertThatThrownBy(() -> consumer.onLaboratoryEvent(malformed, ack))
        .isInstanceOf(InvalidEvidenceEventException.class);
    verify(evidence, never()).record(any(), any(), any(), any(), any(), any(), any(), any());
    verify(ack, never()).acknowledge();
  }
}
