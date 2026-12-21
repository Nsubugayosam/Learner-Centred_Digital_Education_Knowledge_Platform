package com.nilechainlabs.notification.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.notification.exception.InvalidLearningEventException;
import com.nilechainlabs.notification.notification.NotificationService;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Roadmap 87's first notification events: {@code LearningActivityAssigned} and
 * {@code ResultPublished} from Learning's own topic (this service does not own it). The learner
 * in each fact is resolved to the recipient user through this service's LearnerCreated
 * projection; no other service is called and no other schema is read (AGENTS.md 26-29). Texts are
 * short and generic so no private content is copied (AGENTS.md 46, 90).
 */
@Component
public class LearningNotificationConsumer {
  static final String LEARNING_EVENTS_TOPIC = "education.learning.events";
  private final ObjectMapper objectMapper;
  private final NotificationService notifications;
  private final JdbcTemplate jdbc;

  /** Wires the JSON reader, the notification store and the learner projection. */
  public LearningNotificationConsumer(ObjectMapper objectMapper, NotificationService notifications,
      JdbcTemplate jdbc) {
    this.objectMapper = objectMapper;
    this.notifications = notifications;
    this.jdbc = jdbc;
  }

  /** Creates at most one notification per fact; every other Learning event is ignored. */
  @KafkaListener(topics = LEARNING_EVENTS_TOPIC, groupId = "${spring.kafka.consumer.group-id}",
      containerFactory = "learningContainerFactory")
  public void onLearningEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    JsonNode envelope;
    try {
      envelope = objectMapper.readTree(record.value());
    } catch (Exception ex) {
      throw new InvalidLearningEventException("Learning event JSON is invalid");
    }
    if (envelope == null || !envelope.isObject()) {
      throw new InvalidLearningEventException("Learning event envelope is missing");
    }
    String type = text(envelope, "eventType");
    if (!"LearningActivityAssigned".equals(type) && !"ResultPublished".equals(type)) {
      ack.acknowledge();
      return;
    }
    JsonNode version = envelope.get("eventVersion");
    if (version == null || !version.isIntegralNumber() || !version.canConvertToInt()
        || version.intValue() != 1) {
      throw new InvalidLearningEventException("Unsupported event version");
    }
    if (!"learning-service".equals(text(envelope, "producer"))) {
      throw new InvalidLearningEventException("Unexpected producer for learning events");
    }
    UUID eventId = uuid(envelope, "eventId");
    JsonNode payload = envelope.get("payload");
    if (payload == null || !payload.isObject()) {
      throw new InvalidLearningEventException("Learning event payload is missing");
    }
    UUID learnerId = uuid(payload, "learnerId");
    String previous = MDC.get("correlationId");
    String correlation = envelope.path("correlationId").asText("");
    if (correlation.matches("[A-Za-z0-9._-]{1,128}")) {
      MDC.put("correlationId", correlation);
    }
    try {
      UUID recipient = recipient(learnerId);
      if ("LearningActivityAssigned".equals(type)) {
        boolean fromTutor = payload.hasNonNull("coachRelationshipId");
        notifications.create(eventId, recipient, "LEARNING_ASSIGNED", "New learning assigned",
            (fromTutor ? "Your tutor" : "Your school or programme") + " assigned you "
                + activityName(text(payload, "activityType")) + ". Find it in My activities.",
            "/learn");
      } else {
        UUID attemptId = uuid(payload, "attemptId");
        int score = integer(payload, "score");
        int maximum = integer(payload, "maximumScore");
        notifications.create(eventId, recipient, "RESULT_PUBLISHED", "Your result is ready",
            "You scored " + score + " out of " + maximum + ".", "/assessments/" + attemptId);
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

  // A learner not yet projected is retried, then dead-lettered (projection lag, not bad input).
  private UUID recipient(UUID learnerId) {
    List<UUID> users = jdbc.queryForList("SELECT user_id FROM learner_projections "
        + "WHERE learner_id = ?", UUID.class, learnerId);
    if (users.isEmpty()) {
      throw new IllegalStateException("Learner is not projected yet");
    }
    return users.getFirst();
  }

  private static String activityName(String activityType) {
    return switch (activityType) {
      case "PRACTICE" -> "practice";
      case "READING" -> "reading";
      case "GUIDED_LEARNING" -> "guided learning";
      default -> throw new InvalidLearningEventException("Unknown activity type");
    };
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isTextual() || value.asText().isBlank()) {
      throw new InvalidLearningEventException("Learning event field missing or invalid: " + field);
    }
    return value.asText();
  }

  private static int integer(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()
        || value.intValue() < 0) {
      throw new InvalidLearningEventException("Learning event field invalid: " + field);
    }
    return value.intValue();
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
      throw new InvalidLearningEventException("Learning event identifier invalid: " + field);
    }
  }
}
