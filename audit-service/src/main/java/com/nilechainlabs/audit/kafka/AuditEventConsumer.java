package com.nilechainlabs.audit.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.audit.audit.AuditService;
import com.nilechainlabs.audit.audit.AuditService.NewRecord;
import com.nilechainlabs.audit.exception.InvalidAuditEventException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Selects the significant facts worth an audit record (docs/platform/14 sections 85, 96-97); not
 * every Kafka event is audited. Each topic trusts only its owning producer. Metadata is copied
 * from an allow-list of field names, so personal fields on an event (email, username, IP address,
 * display names) can never reach an audit record (section 91; AGENTS.md 46, 90).
 */
@Component
public class AuditEventConsumer {
  private static final Map<String, String> ORGANISATION = Map.of(
      "OrganisationCreated", "ORGANISATION", "MembershipCreated", "ORGANISATION",
      "MembershipEnded", "ORGANISATION", "LearnerEnrolled", "ORGANISATION",
      "EducatorAssigned", "ACCESS_CONTROL", "CoachRelationshipCreated", "ACCESS_CONTROL",
      "CoachRelationshipEnded", "ACCESS_CONTROL");
  private static final Map<String, String> LEARNING = Map.of("AssessmentPublished", "ASSESSMENT");
  private static final Map<String, String> KNOWLEDGE = Map.of(
      "ConceptPublished", "CONTENT", "ResourcePublished", "CONTENT");
  private static final Map<String, String> LABORATORY = Map.of("ExperimentPublished", "CONTENT");
  // Authentication's foundation events: class-name types and a textual "1.0" version.
  private static final Map<String, String> IDENTITY = Map.of(
      "UserRoleAssignedEvent", "ACCESS_CONTROL", "UserRoleRevokedEvent", "ACCESS_CONTROL",
      "UserStatusChangedEvent", "IDENTITY", "UserUpdatedEvent", "IDENTITY",
      "AccountLockedEvent", "SECURITY",
      "SuspiciousTokenReuseEvent", "SECURITY", "RoleCreatedEvent", "ACCESS_CONTROL",
      "RoleUpdatedEvent", "ACCESS_CONTROL", "RoleStatusChangedEvent", "ACCESS_CONTROL",
      "RoleDeletedEvent", "ACCESS_CONTROL");
  private static final List<String> METADATA = List.of("membershipRole", "reason", "status",
      "subjectId", "classId", "cohortId", "programmeId", "assessmentType", "itemCount", "roleName",
      "previousStatus", "newStatus", "experimentVersionId");
  private static final Set<String> ACCOUNT_FIELDS = Set.of(
      "username", "email", "firstName", "lastName", "otherName", "phoneNumber");
  private final ObjectMapper objectMapper;
  private final AuditService audit;

  public AuditEventConsumer(ObjectMapper objectMapper, AuditService audit) {
    this.objectMapper = objectMapper;
    this.audit = audit;
  }

  /** Membership, enrolment, educator and coaching facts. */
  @KafkaListener(topics = "education.organisation.events",
      groupId = "${spring.kafka.consumer.group-id}")
  public void onOrganisationEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    standard(record, "organisation-service", ORGANISATION);
    ack.acknowledge();
  }

  /** Assessment publication; other Learning facts are not audit records. */
  @KafkaListener(topics = "education.learning.events",
      groupId = "${spring.kafka.consumer.group-id}")
  public void onLearningEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    standard(record, "learning-service", LEARNING);
    ack.acknowledge();
  }

  /** Content publication. */
  @KafkaListener(topics = "education.knowledge.events",
      groupId = "${spring.kafka.consumer.group-id}")
  public void onKnowledgeEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    standard(record, "knowledge-service", KNOWLEDGE);
    ack.acknowledge();
  }

  /** Publication of an experiment; attempts and evidence are not audit records. */
  @KafkaListener(topics = "education.laboratory.events",
      groupId = "${spring.kafka.consumer.group-id}")
  public void onLaboratoryEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    standard(record, "laboratory-service", LABORATORY);
    ack.acknowledge();
  }

  /** Role, account-status and security facts from Authentication. */
  @KafkaListener(topics = "education.identity.events",
      groupId = "${spring.kafka.consumer.group-id}")
  public void onIdentityEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
    JsonNode envelope = envelope(record);
    String type = text(envelope, "eventType");
    String category = IDENTITY.get(type);
    if (category != null) {
      if (!"1.0".equals(envelope.path("eventVersion").asText())) {
        throw new InvalidAuditEventException("Unsupported event version");
      }
      trustedProducer(envelope, "authentication-service");
      JsonNode payload = payload(envelope);
      UUID actor = firstUuid(payload, "assignedBy", "revokedBy", "changedBy",
          "createdBy", "deletedBy");
      String roleId = payload.hasNonNull("roleId") ? text(payload, "roleId") : null;
      boolean roleFact = roleId != null && payload.get("userId") == null;
      audit.record(new NewRecord(uuid(envelope, "eventId"), type, category,
          actor == null ? "SYSTEM" : "USER", actor, roleFact ? "Role" : "User",
          roleFact ? roleId : text(payload, "userId"), null,
          correlation(envelope), "authentication-service", occurredAt(envelope),
          metadata(payload)));
    }
    ack.acknowledge();
  }

  private void standard(ConsumerRecord<String, String> record, String producer,
      Map<String, String> audited) {
    JsonNode envelope = envelope(record);
    String type = text(envelope, "eventType");
    String category = audited.get(type);
    if (category == null) {
      return;
    }
    JsonNode version = envelope.get("eventVersion");
    if (version == null || !version.isIntegralNumber() || version.intValue() != 1) {
      throw new InvalidAuditEventException("Unsupported event version");
    }
    trustedProducer(envelope, producer);
    JsonNode payload = payload(envelope);
    UUID actor = firstUuid(envelope, "actorUserId");
    audit.record(new NewRecord(uuid(envelope, "eventId"), type, category,
        actor == null ? "SERVICE" : "USER", actor, text(envelope, "aggregateType"),
        text(envelope, "aggregateId"), firstUuid(payload, "organisationId"),
        correlation(envelope), producer, occurredAt(envelope), metadata(payload)));
  }

  private JsonNode envelope(ConsumerRecord<String, String> record) {
    JsonNode envelope;
    try {
      envelope = objectMapper.readTree(record.value());
    } catch (Exception ex) {
      throw new InvalidAuditEventException("Event JSON is invalid");
    }
    if (envelope == null || !envelope.isObject()) {
      throw new InvalidAuditEventException("Event envelope is missing");
    }
    return envelope;
  }

  private static void trustedProducer(JsonNode envelope, String expected) {
    if (!expected.equals(text(envelope, "producer"))) {
      throw new InvalidAuditEventException("Unexpected producer for this topic");
    }
  }

  private static JsonNode payload(JsonNode envelope) {
    JsonNode payload = envelope.get("payload");
    if (payload == null || !payload.isObject()) {
      throw new InvalidAuditEventException("Event payload is missing");
    }
    return payload;
  }

  private static Map<String, String> metadata(JsonNode payload) {
    Map<String, String> kept = new LinkedHashMap<>();
    for (String field : METADATA) {
      JsonNode value = payload.get(field);
      if (value != null && value.isValueNode() && !value.isNull()
          && value.asText().length() <= 64) {
        kept.put(field, value.asText());
      }
    }
    JsonNode changedFields = payload.get("changedFields");
    if (changedFields != null && changedFields.isArray()
        && changedFields.size() <= ACCOUNT_FIELDS.size()) {
      List<String> fields = new java.util.ArrayList<>();
      for (JsonNode field : changedFields) {
        if (!field.isTextual() || !ACCOUNT_FIELDS.contains(field.asText())) {
          fields.clear();
          break;
        }
        fields.add(field.asText());
      }
      if (!fields.isEmpty()) {
        kept.put("changedFields", String.join(",", fields));
      }
    }
    return kept;
  }

  private static String correlation(JsonNode envelope) {
    String value = envelope.path("correlationId").asText("");
    return value.matches("[A-Za-z0-9._-]{1,128}") ? value : null;
  }

  private static Instant occurredAt(JsonNode envelope) {
    try {
      return Instant.parse(text(envelope, "occurredAt"));
    } catch (Exception ex) {
      throw new InvalidAuditEventException("Event occurrence time is invalid");
    }
  }

  // Some actor fields hold a non-id marker for system changes; those mean "no user actor".
  private static UUID firstUuid(JsonNode node, String... fields) {
    for (String field : fields) {
      JsonNode value = node.get(field);
      if (value != null && value.isTextual()) {
        try {
          return UUID.fromString(value.asText());
        } catch (IllegalArgumentException notAnId) {
          continue;
        }
      }
    }
    return null;
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isTextual() || value.asText().isBlank()
        || value.asText().length() > 64) {
      throw new InvalidAuditEventException("Event field missing or invalid: " + field);
    }
    return value.asText();
  }

  private static UUID uuid(JsonNode node, String field) {
    try {
      return UUID.fromString(text(node, field));
    } catch (IllegalArgumentException ex) {
      throw new InvalidAuditEventException("Event identifier invalid: " + field);
    }
  }
}
