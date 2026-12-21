package com.nilechainlabs.progress.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.progress.access.CoachingAccessService;
import com.nilechainlabs.progress.exception.InvalidAccessEventException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Maintains the two local security projections (roadmap section 83). Relationship facts come from
 * organisation-service and each concept's subject from knowledge-service; this service never
 * calls either, and never reads their schemas (AGENTS.md section 26-29). Handling is idempotent
 * through database uniqueness, so redelivery is safe (section 35).
 */
@Component
public class CoachingAccessConsumer {
  static final String ORGANISATION_EVENTS_TOPIC = "education.organisation.events";
  static final String KNOWLEDGE_EVENTS_TOPIC = "education.knowledge.events";
  private final ObjectMapper objectMapper;
  private final CoachingAccessService access;

  public CoachingAccessConsumer(ObjectMapper objectMapper, CoachingAccessService access) {
    this.objectMapper = objectMapper;
    this.access = access;
  }

  /** Grants on CoachRelationshipCreated, revokes on CoachRelationshipEnded; ignores the rest. */
  @KafkaListener(topics = ORGANISATION_EVENTS_TOPIC,
      groupId = "${spring.kafka.consumer.group-id}", containerFactory = "accessContainerFactory")
  public void onOrganisationEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    JsonNode envelope = envelope(record, "organisation-service");
    String type = text(envelope, "eventType");
    JsonNode payload = envelope.get("payload");
    boolean school = "LearnerEnrolled".equals(type) || "EducatorAssigned".equals(type)
        || "MembershipEnded".equals(type);
    if (!school && !"CoachRelationshipCreated".equals(type)
        && !"CoachRelationshipEnded".equals(type)) {
      ack.acknowledge();
      return;
    }
    if (payload == null || !payload.isObject()) {
      throw new InvalidAccessEventException("Organisation event payload is missing");
    }
    if (school) {
      withCorrelation(envelope, () -> school(type, payload));
      ack.acknowledge();
      return;
    }
    // Documented contract (docs/platform/09): coachRelationshipId, learnerId, coachUserId,
    // subjectId; Ended also carries subjectId as an additive field so it can revoke on its own.
    UUID relationshipId = uuid(payload, "coachRelationshipId");
    UUID learnerId = uuid(payload, "learnerId");
    UUID tutorUserId = uuid(payload, "coachUserId");
    UUID subjectId = uuid(payload, "subjectId");
    withCorrelation(envelope, () -> {
      if ("CoachRelationshipCreated".equals(type)) {
        access.granted(relationshipId, learnerId, tutorUserId, subjectId, endDate(payload));
      } else {
        access.revoked(relationshipId, learnerId, tutorUserId, subjectId);
      }
    });
    ack.acknowledge();
  }

  /** Records only each concept's subject; every other Knowledge event is ignored. */
  @KafkaListener(topics = KNOWLEDGE_EVENTS_TOPIC,
      groupId = "${spring.kafka.consumer.group-id}", containerFactory = "accessContainerFactory")
  public void onKnowledgeEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    JsonNode envelope = envelope(record, "knowledge-service");
    if (!"ConceptPublished".equals(text(envelope, "eventType"))) {
      ack.acknowledge();
      return;
    }
    JsonNode payload = envelope.get("payload");
    if (payload == null || !payload.isObject()) {
      throw new InvalidAccessEventException("Concept event payload is missing");
    }
    UUID conceptId = uuid(payload, "conceptId");
    UUID subjectId = uuid(payload, "subjectId");
    withCorrelation(envelope, () -> access.conceptPublished(conceptId, subjectId));
    ack.acknowledge();
  }

  /** Documented LearnerEnrolled / EducatorAssigned / MembershipEnded fields (docs/platform/09). */
  private void school(String type, JsonNode payload) {
    UUID organisationId = uuid(payload, "organisationId");
    switch (type) {
      case "LearnerEnrolled" -> access.enrolled(uuid(payload, "enrolmentId"), organisationId,
          group(payload), uuid(payload, "learnerId"));
      case "EducatorAssigned" -> access.assigned(uuid(payload, "assignmentId"), organisationId,
          group(payload), uuid(payload, "educatorUserId"), uuid(payload, "subjectId"));
      default -> {
        // membershipRole and userId are additive fields on MembershipEnded; a learner's own
        // membership also carries learnerId.
        String role = text(payload, "membershipRole");
        JsonNode learner = payload.get("learnerId");
        access.membershipEnded(organisationId, role, uuid(payload, "userId"),
            learner == null || learner.isNull() ? null : uuid(payload, "learnerId"));
      }
    }
  }

  /**
   * The teaching group of LearnerEnrolled / EducatorAssigned: a school class, or (CHG-052) a
   * programme cohort carried in the additive cohortId. Exactly one must be named; both are random
   * ids, so they share the projection's group column without colliding.
   */
  private static UUID group(JsonNode payload) {
    JsonNode classId = payload.get("classId");
    JsonNode cohortId = payload.get("cohortId");
    boolean hasClass = classId != null && !classId.isNull();
    boolean hasCohort = cohortId != null && !cohortId.isNull();
    if (hasClass == hasCohort) {
      throw new InvalidAccessEventException("Event must name exactly one class or cohort");
    }
    return uuid(payload, hasClass ? "classId" : "cohortId");
  }

  private JsonNode envelope(ConsumerRecord<String, String> record, String expectedProducer) {
    JsonNode envelope;
    try {
      envelope = objectMapper.readTree(record.value());
    } catch (Exception ex) {
      throw new InvalidAccessEventException("Event JSON is invalid");
    }
    if (envelope == null || !envelope.isObject()) {
      throw new InvalidAccessEventException("Event envelope is missing");
    }
    JsonNode version = envelope.get("eventVersion");
    if (version == null || !version.isIntegralNumber() || !version.canConvertToInt()
        || version.intValue() != 1) {
      throw new InvalidAccessEventException("Unsupported event version");
    }
    if (!expectedProducer.equals(text(envelope, "producer"))) {
      throw new InvalidAccessEventException("Unexpected producer for this topic");
    }
    return envelope;
  }

  private static void withCorrelation(JsonNode envelope, Runnable work) {
    String previous = MDC.get("correlationId");
    String correlation = envelope.path("correlationId").asText("");
    if (correlation.matches("[A-Za-z0-9._-]{1,128}")) {
      MDC.put("correlationId", correlation);
    }
    try {
      work.run();
    } finally {
      if (previous == null) {
        MDC.remove("correlationId");
      } else {
        MDC.put("correlationId", previous);
      }
    }
  }

  /** endsAt is an instant at the start of the first day access no longer applies (UTC). */
  private static LocalDate endDate(JsonNode payload) {
    JsonNode value = payload.get("endsAt");
    if (value == null || value.isNull()) {
      return null;
    }
    try {
      return Instant.parse(value.asText()).atZone(ZoneOffset.UTC).toLocalDate();
    } catch (Exception ex) {
      throw new InvalidAccessEventException("Relationship end time is invalid");
    }
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isTextual() || value.asText().isBlank()) {
      throw new InvalidAccessEventException("Event field missing or invalid: " + field);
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
      throw new InvalidAccessEventException("Event identifier invalid: " + field);
    }
  }
}
