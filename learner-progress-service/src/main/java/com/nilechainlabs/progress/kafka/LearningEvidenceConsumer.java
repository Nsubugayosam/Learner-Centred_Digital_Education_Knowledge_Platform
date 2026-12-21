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
import java.util.Map;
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
 * Roadmap §58-60's first reliable evidence inputs: {@code PracticeCompleted},
 * {@code AssessmentMarked} and {@code RevisionCompleted}, consumed from Learning's own
 * {@code education.learning.events} topic (this service does not own it — see
 * {@code infra/kafka/topics.conf}). Records the fact only; never interprets it here (SR-PRG-001).
 */
@Component
@RequiredArgsConstructor
public class LearningEvidenceConsumer {

  private static final String LEARNING_EVENTS_TOPIC = "education.learning.events";
  private static final Map<String, String> EVIDENCE_TYPES = Map.of(
      "PracticeCompleted", "PRACTICE_COMPLETED",
      "AssessmentMarked", "ASSESSMENT_MARKED",
      "RevisionCompleted", "REVISION_COMPLETED");
  private final ObjectMapper objectMapper;
  private final LearningEvidenceService evidence;

  /** Ignores every Learning event type this service does not yet interpret as evidence. */
  @KafkaListener(
      topics = LEARNING_EVENTS_TOPIC,
      groupId = "${spring.kafka.consumer.group-id}",
      containerFactory = "evidenceContainerFactory"
  )
  public void onLearningEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    Header header = record.headers().lastHeader(KafkaHeaderConstants.EVENT_TYPE);
    String headerType = header != null
        ? new String(header.value(), StandardCharsets.UTF_8) : null;
    if (headerType != null && !EVIDENCE_TYPES.containsKey(headerType)) {
      ack.acknowledge();
      return;
    }
    JsonNode envelope;
    try {
      envelope = objectMapper.readTree(record.value());
    } catch (Exception ex) {
      throw new InvalidEvidenceEventException("Learning event JSON is invalid");
    }
    if (envelope == null || !envelope.isObject()) {
      throw new InvalidEvidenceEventException("Learning event envelope is missing");
    }
    String type = text(envelope, "eventType");
    if (headerType != null && !headerType.equals(type)) {
      throw new InvalidEvidenceEventException("Event type header and envelope disagree");
    }
    String evidenceType = EVIDENCE_TYPES.get(type);
    if (evidenceType == null) {
      ack.acknowledge();
      return;
    }
    JsonNode version = envelope.get("eventVersion");
    if (version == null || !version.isIntegralNumber()
        || !version.canConvertToInt() || version.intValue() != 1) {
      throw new InvalidEvidenceEventException("Unsupported event version");
    }
    if (!"learning-service".equals(text(envelope, "producer"))) {
      throw new InvalidEvidenceEventException("Unexpected producer for learning evidence");
    }
    UUID eventId = uuid(envelope, "eventId");
    UUID aggregateId = uuid(envelope, "aggregateId");
    Instant occurredAt;
    try {
      occurredAt = Instant.parse(text(envelope, "occurredAt"));
    } catch (Exception ex) {
      throw new InvalidEvidenceEventException("Learning event occurrence time is invalid");
    }
    JsonNode payload = envelope.get("payload");
    if (payload == null || !payload.isObject()) {
      throw new InvalidEvidenceEventException("Learning event payload is missing");
    }
    UUID learnerId = uuid(payload, "learnerId");
    UUID conceptId = optionalUuid(payload, "conceptId");
    Integer score = optionalInt(payload, "score");
    Integer maximumScore = optionalInt(payload, "maximumScore");
    if ((score == null) != (maximumScore == null)) {
      throw new InvalidEvidenceEventException("Score fields are inconsistent");
    }
    // Validated in full before anything is written, so a bad breakdown records nothing.
    List<ConceptResult> perConcept = "ASSESSMENT_MARKED".equals(evidenceType)
        ? conceptResults(payload, score, maximumScore) : List.of();
    String previous = MDC.get("correlationId");
    String correlation = envelope.path("correlationId").asText("");
    if (correlation.matches("[A-Za-z0-9._-]{1,128}")) {
      MDC.put("correlationId", correlation);
    }
    try {
      evidence.record(eventId, learnerId, conceptId, evidenceType, aggregateId,
          score, maximumScore, occurredAt);
      // CHG-049 (RISK-023): the official marks per concept become concept-level evidence. Each
      // row's id is derived from (event, concept), so a redelivered event records nothing twice.
      for (ConceptResult result : perConcept) {
        evidence.record(UUID.nameUUIDFromBytes((eventId + ":" + result.conceptId())
                .getBytes(StandardCharsets.UTF_8)), learnerId, result.conceptId(), evidenceType,
            aggregateId, result.score(), result.maximumScore(), occurredAt);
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

  /** One concept's share of an official assessment mark. */
  record ConceptResult(UUID conceptId, int score, int maximumScore) {}

  /**
   * Optional, additive {@code conceptResults} of AssessmentMarked: absent on events from before
   * CHG-049. When present it must name each concept once, with valid marks that sum exactly to the
   * attempt's own score and maximum, so the breakdown can never claim more than was marked.
   */
  private static List<ConceptResult> conceptResults(JsonNode payload, Integer score,
      Integer maximumScore) {
    JsonNode results = payload.get("conceptResults");
    if (results == null || results.isNull()) {
      return List.of();
    }
    if (!results.isArray() || results.size() > 200 || score == null) {
      throw new InvalidEvidenceEventException("Concept results are invalid");
    }
    List<ConceptResult> parsed = new ArrayList<>();
    Set<UUID> seen = new HashSet<>();
    int scoreTotal = 0;
    int maximumTotal = 0;
    for (JsonNode result : results) {
      if (!result.isObject()) {
        throw new InvalidEvidenceEventException("Concept results are invalid");
      }
      UUID concept = uuid(result, "conceptId");
      Integer conceptScore = optionalInt(result, "score");
      Integer conceptMaximum = optionalInt(result, "maximumScore");
      if (!seen.add(concept) || conceptScore == null || conceptMaximum == null
          || conceptMaximum < 1 || conceptScore < 0 || conceptScore > conceptMaximum) {
        throw new InvalidEvidenceEventException("Concept results are invalid");
      }
      scoreTotal += conceptScore;
      maximumTotal += conceptMaximum;
      parsed.add(new ConceptResult(concept, conceptScore, conceptMaximum));
    }
    if (scoreTotal != score || maximumTotal != maximumScore) {
      throw new InvalidEvidenceEventException("Concept results do not match the overall mark");
    }
    return parsed;
  }

  static String text(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isTextual() || value.asText().isBlank()) {
      throw new InvalidEvidenceEventException("Learning event field missing or invalid: " + field);
    }
    return value.asText();
  }

  static UUID uuid(JsonNode node, String field) {
    try {
      String value = text(node, field);
      UUID id = UUID.fromString(value);
      if (!id.toString().equalsIgnoreCase(value)) {
        throw new IllegalArgumentException();
      }
      return id;
    } catch (Exception ex) {
      throw new InvalidEvidenceEventException("Learning event identifier invalid: " + field);
    }
  }

  private static UUID optionalUuid(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || value.isNull()) {
      return null;
    }
    return uuid(node, field);
  }

  private static Integer optionalInt(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || value.isNull()) {
      return null;
    }
    if (!value.isIntegralNumber() || !value.canConvertToInt()) {
      throw new InvalidEvidenceEventException("Learning event field invalid: " + field);
    }
    return value.intValue();
  }
}
