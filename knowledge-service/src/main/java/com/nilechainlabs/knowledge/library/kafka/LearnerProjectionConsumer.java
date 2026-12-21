package com.nilechainlabs.knowledge.library.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.knowledge.library.exception.InvalidLearnerEventException;
import com.nilechainlabs.knowledge.library.service.LearnerProjectionService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Maintains a local {@code userId → learnerId} projection by consuming learner-service's
 * {@code LearnerCreated} events, per docs/platform/05-system-architecture.md's documented flow:
 * "Learner Profile Created → learner-service commits → LearnerCreated → Kafka → Interested
 * consumers create local projections." This is how this service resolves "which learner is the
 * authenticated user" without a synchronous REST call to learner-service (AGENTS.md §28-29) and
 * without a cross-schema database FK (AGENTS.md §27).
 *
 * <p>Projection insertion is atomic and idempotent through database uniqueness. Legacy class-name
 * events remain readable during migration to the documented LearnerCreated version-1 contract.
 * Topic name is referenced directly here (not via a shared constant) because this service does
 * not own {@code education.learner.events} — learner-service does; see
 * {@code infra/kafka/topics.conf} for the authoritative manifest.
 */
@Component
@RequiredArgsConstructor
public class LearnerProjectionConsumer {

  private static final String LEARNER_EVENTS_TOPIC = "education.learner.events";
  private final ObjectMapper objectMapper;
  private final LearnerProjectionService projections;

  /** Validates creation facts and acknowledges only after the local transaction commits. */
  @KafkaListener(
      topics = LEARNER_EVENTS_TOPIC,
      groupId = "${spring.kafka.consumer.group-id}",
      containerFactory = "kafkaListenerContainerFactory"
  )
  public void onLearnerEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    Header header = record.headers().lastHeader(KafkaHeaderConstants.EVENT_TYPE);
    String headerType = header != null
        ? new String(header.value(), StandardCharsets.UTF_8) : null;
    if (headerType != null && !isCreated(headerType)) {
      ack.acknowledge();
      return;
    }
    JsonNode envelope;
    try {
      envelope = objectMapper.readTree(record.value());
    } catch (Exception ex) {
      throw new InvalidLearnerEventException("Learner event JSON is invalid");
    }
    if (envelope == null || !envelope.isObject()) {
      throw new InvalidLearnerEventException("Learner event envelope is missing");
    }
    String type = text(envelope, "eventType");
    if (headerType != null && !headerType.equals(type)) {
      throw new InvalidLearnerEventException("Event type header and envelope disagree");
    }
    if (!isCreated(type)) {
      ack.acknowledge();
      return;
    }
    JsonNode version = envelope.get("eventVersion");
    boolean legacy = "LearnerCreatedEvent".equals(type);
    if (legacy) {
      if (version != null && !(version.isTextual() && "1.0".equals(version.asText()))) {
        throw new InvalidLearnerEventException("Unsupported legacy LearnerCreated version");
      }
    } else if (version == null || !version.isIntegralNumber()
        || !version.canConvertToInt() || version.intValue() != 1) {
      throw new InvalidLearnerEventException("Unsupported LearnerCreated version");
    }
    JsonNode payload = envelope.get("payload");
    if (payload == null || !payload.isObject()) {
      throw new InvalidLearnerEventException("LearnerCreated payload is missing");
    }
    UUID userId = uuid(payload, "userId");
    UUID learnerId = uuid(payload, "learnerId");
    if (!legacy) {
      uuid(envelope, "eventId");
      if (!"learner-service".equals(text(envelope, "producer"))
          || !"Learner".equals(text(envelope, "aggregateType"))
          || !learnerId.equals(uuid(envelope, "aggregateId"))) {
        throw new InvalidLearnerEventException("LearnerCreated aggregate metadata is invalid");
      }
      text(envelope, "correlationId");
      try {
        Instant.parse(text(envelope, "occurredAt"));
      } catch (Exception ex) {
        throw new InvalidLearnerEventException("LearnerCreated occurrence time is invalid");
      }
    }
    String previous = MDC.get("correlationId");
    String correlation = envelope.path("correlationId").asText("");
    if (correlation.matches("[A-Za-z0-9._-]{1,128}")) {
      MDC.put("correlationId", correlation);
    }
    try {
      projections.project(userId, learnerId);
    } finally {
      if (previous == null) {
        MDC.remove("correlationId");
      } else {
        MDC.put("correlationId", previous);
      }
    }
    // Database transaction is committed. Any earlier failure escapes without acknowledging.
    ack.acknowledge();
  }

  private static boolean isCreated(String type) {
    return "LearnerCreated".equals(type) || "LearnerCreatedEvent".equals(type);
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isTextual() || value.asText().isBlank()) {
      throw new InvalidLearnerEventException("Learner event field missing or invalid: " + field);
    }
    return value.asText();
  }

  private static UUID uuid(JsonNode node, String field) {
    try {
      String value = text(node, field);
      UUID id = UUID.fromString(value);
      if (!id.toString().equalsIgnoreCase(value)) {
        throw new IllegalArgumentException();
      }
      return id;
    } catch (Exception ex) {
      throw new InvalidLearnerEventException("Learner event identifier invalid: " + field);
    }
  }
}
