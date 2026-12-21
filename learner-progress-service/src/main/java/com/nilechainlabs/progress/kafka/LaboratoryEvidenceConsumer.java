package com.nilechainlabs.progress.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.progress.evidence.LearningEvidenceService;
import com.nilechainlabs.progress.exception.InvalidEvidenceEventException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * LAB-SR-052: records {@code ExperimentEvidenceRecorded} from Laboratory's own topic. It is
 * recorded without a score whatever the event carries, so it is shown to the learner but can never
 * change a concept's status: practical evidence is not mastery (AGENTS.md 14, 16).
 */
@Component
@RequiredArgsConstructor
public class LaboratoryEvidenceConsumer {
  private static final String LABORATORY_EVENTS_TOPIC = "education.laboratory.events";
  private static final String EVIDENCE_EVENT = "ExperimentEvidenceRecorded";
  private static final String EVIDENCE_TYPE = "EXPERIMENT_EVIDENCE";
  private final ObjectMapper objectMapper;
  private final LearningEvidenceService evidence;

  /** Ignores every other Laboratory fact; one row per concept, or one without a concept. */
  @KafkaListener(
      topics = LABORATORY_EVENTS_TOPIC,
      groupId = "${spring.kafka.consumer.group-id}",
      containerFactory = "evidenceContainerFactory"
  )
  public void onLaboratoryEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    Header header = record.headers().lastHeader(KafkaHeaderConstants.EVENT_TYPE);
    String headerType = header != null
        ? new String(header.value(), StandardCharsets.UTF_8) : null;
    if (headerType != null && !EVIDENCE_EVENT.equals(headerType)) {
      ack.acknowledge();
      return;
    }
    JsonNode envelope;
    try {
      envelope = objectMapper.readTree(record.value());
    } catch (Exception ex) {
      throw new InvalidEvidenceEventException("Laboratory event JSON is invalid");
    }
    if (envelope == null || !envelope.isObject()) {
      throw new InvalidEvidenceEventException("Laboratory event envelope is missing");
    }
    String type = LearningEvidenceConsumer.text(envelope, "eventType");
    if (headerType != null && !headerType.equals(type)) {
      throw new InvalidEvidenceEventException("Event type header and envelope disagree");
    }
    if (!EVIDENCE_EVENT.equals(type)) {
      ack.acknowledge();
      return;
    }
    JsonNode version = envelope.get("eventVersion");
    if (version == null || !version.isIntegralNumber()
        || !version.canConvertToInt() || version.intValue() != 1) {
      throw new InvalidEvidenceEventException("Unsupported event version");
    }
    if (!"laboratory-service".equals(LearningEvidenceConsumer.text(envelope, "producer"))) {
      throw new InvalidEvidenceEventException("Unexpected producer for laboratory evidence");
    }
    UUID eventId = LearningEvidenceConsumer.uuid(envelope, "eventId");
    Instant occurredAt;
    try {
      occurredAt = Instant.parse(LearningEvidenceConsumer.text(envelope, "occurredAt"));
    } catch (Exception ex) {
      throw new InvalidEvidenceEventException("Laboratory event occurrence time is invalid");
    }
    JsonNode payload = envelope.get("payload");
    if (payload == null || !payload.isObject()) {
      throw new InvalidEvidenceEventException("Laboratory event payload is missing");
    }
    UUID learnerId = LearningEvidenceConsumer.uuid(payload, "learnerId");
    UUID attemptId = LearningEvidenceConsumer.uuid(payload, "experimentAttemptId");
    // Validated in full before anything is written, so a bad list records nothing.
    List<UUID> concepts = concepts(payload);
    String previous = MDC.get("correlationId");
    String correlation = envelope.path("correlationId").asText("");
    if (correlation.matches("[A-Za-z0-9._-]{1,128}")) {
      MDC.put("correlationId", correlation);
    }
    try {
      if (concepts.isEmpty()) {
        evidence.record(eventId, learnerId, null, EVIDENCE_TYPE, attemptId, null, null,
            occurredAt);
      }
      // Each id is derived from (event, concept), so a redelivered event records nothing twice.
      for (UUID concept : concepts) {
        evidence.record(UUID.nameUUIDFromBytes((eventId + ":" + concept)
                .getBytes(StandardCharsets.UTF_8)), learnerId, concept, EVIDENCE_TYPE, attemptId,
            null, null, occurredAt);
      }
    } finally {
      if (previous == null) {
        MDC.remove("correlationId");
      } else {
        MDC.put("correlationId", previous);
      }
    }
    ack.acknowledge();
  }

  private static List<UUID> concepts(JsonNode payload) {
    JsonNode values = payload.get("conceptIds");
    if (values == null || values.isNull()) {
      return List.of();
    }
    if (!values.isArray() || values.size() > 200) {
      throw new InvalidEvidenceEventException("Concept list is invalid");
    }
    List<UUID> concepts = new ArrayList<>();
    Set<UUID> seen = new HashSet<>();
    for (JsonNode value : values) {
      UUID concept;
      try {
        concept = UUID.fromString(value.asText());
      } catch (IllegalArgumentException ex) {
        throw new InvalidEvidenceEventException("Concept list is invalid");
      }
      if (!value.isTextual() || !seen.add(concept)) {
        throw new InvalidEvidenceEventException("Concept list is invalid");
      }
      concepts.add(concept);
    }
    return concepts;
  }
}
