package com.nilechainlabs.analytics.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.analytics.analytics.AnalyticsService;
import com.nilechainlabs.analytics.exception.InvalidAnalyticsEventException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Turns learning and membership facts into derived rows (roadmap 91). Each topic trusts only its
 * owning producer; replay is safe because every write is idempotent (event design 59). Only ids,
 * scores and times are kept: no names, prompts or answers.
 */
@Component
public class AnalyticsEventConsumer {
  private static final Map<String, String> LEARNING = Map.of("PracticeCompleted", "PRACTICE",
      "RevisionCompleted", "REVISION", "LearningActivityCompleted", "ACTIVITY",
      "AssessmentMarked", "ASSESSMENT");
  private final ObjectMapper objectMapper;
  private final AnalyticsService analytics;

  public AnalyticsEventConsumer(ObjectMapper objectMapper, AnalyticsService analytics) {
    this.objectMapper = objectMapper;
    this.analytics = analytics;
  }

  /** Practice, revision, activity completion and marked assessments. */
  @KafkaListener(topics = "education.learning.events",
      groupId = "${spring.kafka.consumer.group-id}", containerFactory = "analyticsContainerFactory")
  public void onLearningEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    JsonNode envelope = envelope(record);
    String activity = LEARNING.get(text(envelope, "eventType"));
    if (activity != null) {
      trusted(envelope, "learning-service");
      JsonNode payload = payload(envelope);
      Integer score = integerOrNull(payload, "score");
      Integer maximum = integerOrNull(payload, "maximumScore");
      if ((score == null) != (maximum == null) || score != null && (score < 0 || score > maximum)) {
        throw new InvalidAnalyticsEventException("Score fields are inconsistent");
      }
      analytics.recordActivity(uuid(envelope, "eventId"), uuid(payload, "learnerId"), activity,
          "ASSESSMENT".equals(activity) ? uuid(payload, "assessmentId") : null, score, maximum,
          occurredAt(envelope));
    }
    ack.acknowledge();
  }

  /** The first time a learner opens a resource. */
  @KafkaListener(topics = "education.knowledge.events",
      groupId = "${spring.kafka.consumer.group-id}", containerFactory = "analyticsContainerFactory")
  public void onKnowledgeEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    JsonNode envelope = envelope(record);
    if ("ResourceAccessed".equals(text(envelope, "eventType"))) {
      trusted(envelope, "knowledge-service");
      JsonNode payload = payload(envelope);
      analytics.recordActivity(uuid(envelope, "eventId"), uuid(payload, "learnerId"),
          "RESOURCE_OPENED", uuid(payload, "resourceId"), null, null, occurredAt(envelope));
    }
    ack.acknowledge();
  }

  /** Membership facts decide who an organisation's learners and admins are. */
  @KafkaListener(topics = "education.organisation.events",
      groupId = "${spring.kafka.consumer.group-id}", containerFactory = "analyticsContainerFactory")
  public void onOrganisationEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    JsonNode envelope = envelope(record);
    String type = text(envelope, "eventType");
    if ("MembershipCreated".equals(type) || "MembershipEnded".equals(type)) {
      trusted(envelope, "organisation-service");
      JsonNode payload = payload(envelope);
      UUID membership = uuid(payload, "membershipId");
      UUID organisation = uuid(payload, "organisationId");
      String role = text(payload, "membershipRole");
      UUID user = uuidOrNull(payload, "userId");
      UUID learner = uuidOrNull(payload, "learnerId");
      if ("MembershipCreated".equals(type)) {
        analytics.membershipCreated(membership, organisation, role, user, learner);
      } else {
        analytics.membershipEnded(membership, organisation, role, user, learner);
      }
    }
    ack.acknowledge();
  }

  private JsonNode envelope(ConsumerRecord<String, String> record) {
    JsonNode envelope;
    try {
      envelope = objectMapper.readTree(record.value());
    } catch (Exception ex) {
      throw new InvalidAnalyticsEventException("Event JSON is invalid");
    }
    if (envelope == null || !envelope.isObject()) {
      throw new InvalidAnalyticsEventException("Event envelope is missing");
    }
    return envelope;
  }

  private static void trusted(JsonNode envelope, String producer) {
    JsonNode version = envelope.get("eventVersion");
    if (version == null || !version.isIntegralNumber() || version.intValue() != 1) {
      throw new InvalidAnalyticsEventException("Unsupported event version");
    }
    if (!producer.equals(text(envelope, "producer"))) {
      throw new InvalidAnalyticsEventException("Unexpected producer for this topic");
    }
  }

  private static JsonNode payload(JsonNode envelope) {
    JsonNode payload = envelope.get("payload");
    if (payload == null || !payload.isObject()) {
      throw new InvalidAnalyticsEventException("Event payload is missing");
    }
    return payload;
  }

  private static Instant occurredAt(JsonNode envelope) {
    try {
      return Instant.parse(text(envelope, "occurredAt"));
    } catch (Exception ex) {
      throw new InvalidAnalyticsEventException("Event occurrence time is invalid");
    }
  }

  private static Integer integerOrNull(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || value.isNull()) {
      return null;
    }
    if (!value.isIntegralNumber() || !value.canConvertToInt()) {
      throw new InvalidAnalyticsEventException("Event field invalid: " + field);
    }
    return value.intValue();
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isTextual() || value.asText().isBlank()) {
      throw new InvalidAnalyticsEventException("Event field missing or invalid: " + field);
    }
    return value.asText();
  }

  private static UUID uuidOrNull(JsonNode node, String field) {
    JsonNode value = node.get(field);
    return value == null || value.isNull() ? null : uuid(node, field);
  }

  private static UUID uuid(JsonNode node, String field) {
    try {
      return UUID.fromString(text(node, field));
    } catch (IllegalArgumentException ex) {
      throw new InvalidAnalyticsEventException("Event identifier invalid: " + field);
    }
  }
}
