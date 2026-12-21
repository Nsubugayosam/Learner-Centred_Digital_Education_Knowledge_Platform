package com.nilechainlabs.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.audit.exception.InvalidAuditEventException;
import com.nilechainlabs.audit.kafka.AuditEventConsumer;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** FR-156/157 and docs/platform/14 sections 83-97. Records cannot be deleted, so ids are unique. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
class AuditIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("audit-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url",
        () -> postgres.getJdbcUrl() + "&currentSchema=audit_schema");
    registry.add("spring.datasource.username", () -> "audit_test");
    registry.add("spring.datasource.password", () -> "test-only-audit-password");
  }

  private static final String ROUTE = "/api/v1/audit/events";
  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired AuditEventConsumer consumer;
  private final Acknowledgment ack = mock(Acknowledgment.class);

  private ConsumerRecord<String, String> standard(UUID eventId, String type, String producer,
      UUID aggregateId, Map<String, Object> payload) throws Exception {
    Map<String, Object> envelope = new LinkedHashMap<>();
    envelope.put("eventId", eventId);
    envelope.put("eventType", type);
    envelope.put("eventVersion", 1);
    envelope.put("occurredAt", Instant.now().toString());
    envelope.put("producer", producer);
    envelope.put("correlationId", "corr-1");
    envelope.put("aggregateType", "Membership");
    envelope.put("aggregateId", aggregateId);
    envelope.put("payload", payload);
    return new ConsumerRecord<>("topic", 0, 0, "key", mapper.writeValueAsString(envelope));
  }

  private ConsumerRecord<String, String> identity(UUID eventId, String type,
      Map<String, Object> payload) throws Exception {
    Map<String, Object> envelope = new LinkedHashMap<>();
    envelope.put("eventId", eventId);
    envelope.put("eventType", type);
    envelope.put("eventVersion", "1.0");
    envelope.put("occurredAt", Instant.now().toString());
    envelope.put("producer", "authentication-service");
    envelope.put("correlationId", null);
    envelope.put("aggregateId", "key");
    envelope.put("payload", payload);
    return new ConsumerRecord<>("education.identity.events", 0, 0, "key",
        mapper.writeValueAsString(envelope));
  }

  private RequestPostProcessor auditor() {
    return jwt().jwt(token -> token.claim("userId", UUID.randomUUID().toString()))
        .authorities(new SimpleGrantedAuthority("AUDIT:VIEW"));
  }

  private int recordsFor(String targetId) {
    return jdbc.queryForObject("SELECT count(*) FROM audit_events WHERE target_id = ?",
        Integer.class, targetId);
  }

  @Test
  void filtersWholeUtcDaysBeforePaging() throws Exception {
    UUID membership = UUID.randomUUID();
    UUID org = UUID.randomUUID();
    for (String time : new String[]{"2026-04-01T23:59:59Z", "2026-04-02T00:00:00Z",
        "2026-04-02T23:59:59.999999Z", "2026-04-03T00:00:00Z"}) {
      var record = standard(UUID.randomUUID(), "MembershipEnded", "organisation-service",
          membership, Map.of("membershipId", membership, "organisationId", org, "membershipRole", "LEARNER"));
      var envelope = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(record.value());
      envelope.put("occurredAt", time);
      consumer.onOrganisationEvent(new ConsumerRecord<>("topic", 0, 0, "key", envelope.toString()), ack);
    }
    String route = ROUTE + "?targetId=" + membership;
    String day = route + "&fromDate=2026-04-02&toDate=2026-04-02";
    http.perform(get(day).with(auditor())).andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
    http.perform(get(day + "&limit=1&offset=1").with(auditor()))
        .andExpect(jsonPath("$[0].occurredAt").value("2026-04-02T00:00:00Z"));
    for (String filter : new String[]{"&fromDate=2026-04-02", "&toDate=2026-04-02"}) {
      http.perform(get(route + filter).with(auditor())).andExpect(jsonPath("$.length()").value(3));
    }
    for (String filter : new String[]{"&fromDate=2026-02-29", "&toDate=bad",
        "&fromDate=2026-04-03&toDate=2026-04-02"}) {
      http.perform(get(route + filter).with(auditor())).andExpect(status().isBadRequest());
    }
    http.perform(get(day).with(jwt())).andExpect(status().isForbidden());
  }

  @Test
  void aSignificantFactIsRecordedOnceWithOnlyAllowedMetadata() throws Exception {
    UUID eventId = UUID.randomUUID();
    UUID membership = UUID.randomUUID();
    UUID organisation = UUID.randomUUID();
    Map<String, Object> payload = Map.of("membershipId", membership, "organisationId", organisation,
        "membershipRole", "LEARNER", "reason", "MEMBER_LEFT", "learnerName", "Private Person");
    consumer.onOrganisationEvent(standard(eventId, "MembershipEnded", "organisation-service",
        membership, payload), ack);
    consumer.onOrganisationEvent(standard(eventId, "MembershipEnded", "organisation-service",
        membership, payload), ack);
    assertThat(recordsFor(membership.toString())).isEqualTo(1);
    http.perform(get(ROUTE + "?targetId=" + membership).with(auditor())).andExpect(status().isOk())
        .andExpect(jsonPath("$[0].eventType").value("MembershipEnded"))
        .andExpect(jsonPath("$[0].category").value("ORGANISATION"))
        .andExpect(jsonPath("$[0].actorType").value("SERVICE"))
        .andExpect(jsonPath("$[0].targetType").value("Membership"))
        .andExpect(jsonPath("$[0].organisationId").value(organisation.toString()))
        .andExpect(jsonPath("$[0].correlationId").value("corr-1"))
        .andExpect(jsonPath("$[0].metadata.reason").value("MEMBER_LEFT"))
        .andExpect(jsonPath("$[0].metadata.learnerName").doesNotExist());
  }

  @Test
  void publishingAnExperimentRecordsWhoDidItAndAttemptsAreNotAudited() throws Exception {
    UUID experiment = UUID.randomUUID();
    UUID publisher = UUID.randomUUID();
    UUID version = UUID.randomUUID();
    Map<String, Object> envelope = new LinkedHashMap<>(mapper.readValue(standard(UUID.randomUUID(),
        "ExperimentPublished", "laboratory-service", experiment,
        Map.of("experimentVersionId", version)).value(), Map.class));
    envelope.put("aggregateType", "Experiment");
    envelope.put("actorUserId", publisher);
    consumer.onLaboratoryEvent(new ConsumerRecord<>("topic", 0, 0, "key",
        mapper.writeValueAsString(envelope)), ack);
    http.perform(get(ROUTE + "?targetId=" + experiment).with(auditor())).andExpect(status().isOk())
        .andExpect(jsonPath("$[0].category").value("CONTENT"))
        .andExpect(jsonPath("$[0].actorType").value("USER"))
        .andExpect(jsonPath("$[0].targetType").value("Experiment"))
        .andExpect(jsonPath("$[0].metadata.experimentVersionId").value(version.toString()));
    UUID attempt = UUID.randomUUID();
    consumer.onLaboratoryEvent(standard(UUID.randomUUID(), "ExperimentCompleted",
        "laboratory-service", attempt, Map.of()), ack);
    assertThat(recordsFor(attempt.toString())).isZero();
    assertThatThrownBy(() -> consumer.onLaboratoryEvent(standard(UUID.randomUUID(),
        "ExperimentPublished", "learning-service", experiment, Map.of()), ack))
        .isInstanceOf(InvalidAuditEventException.class);
  }

  @Test
  void identityFactsKeepTheActorAndDropPersonalFields() throws Exception {
    UUID user = UUID.randomUUID();
    UUID admin = UUID.randomUUID();
    Map<String, Object> assigned = new LinkedHashMap<>();
    assigned.put("userId", user);
    assigned.put("username", "private.person");
    assigned.put("roleId", UUID.randomUUID());
    assigned.put("roleName", "TEACHER");
    assigned.put("assignedBy", admin.toString());
    consumer.onIdentityEvent(identity(UUID.randomUUID(), "UserRoleAssignedEvent", assigned), ack);
    Map<String, Object> locked = new LinkedHashMap<>();
    locked.put("userId", user);
    locked.put("email", "private@example.test");
    locked.put("ipAddress", "10.0.0.9");
    consumer.onIdentityEvent(identity(UUID.randomUUID(), "AccountLockedEvent", locked), ack);
    // Sign-ins are operational noise, not audit records.
    consumer.onIdentityEvent(identity(UUID.randomUUID(), "UserLoggedInEvent",
        Map.of("userId", user)), ack);
    String stored = jdbc.queryForList("SELECT metadata::text FROM audit_events WHERE target_id = ?",
        String.class, user.toString()).toString();
    assertThat(recordsFor(user.toString())).isEqualTo(2);
    assertThat(stored).contains("TEACHER").doesNotContain("private", "10.0.0.9");
    http.perform(get(ROUTE + "?targetId=" + user + "&category=ACCESS_CONTROL").with(auditor()))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].actorType").value("USER"))
        .andExpect(jsonPath("$[0].actorUserId").value(admin.toString()));
    http.perform(get(ROUTE + "?targetId=" + user + "&category=SECURITY").with(auditor()))
        .andExpect(jsonPath("$[0].actorType").value("SYSTEM"));

    UUID roleId = UUID.randomUUID();
    for (String type : new String[] {"RoleCreatedEvent", "RoleUpdatedEvent", "RoleStatusChangedEvent"}) {
      Map<String, Object> roleFact = new LinkedHashMap<>();
      roleFact.put("roleId", roleId);
      roleFact.put("roleName", "REVIEWER");
      roleFact.put("createdBy", admin.toString());
      roleFact.put("changedBy", admin.toString());
      roleFact.put("description", "private description must not be copied");
      consumer.onIdentityEvent(identity(UUID.randomUUID(), type, roleFact), ack);
    }
    consumer.onIdentityEvent(identity(UUID.randomUUID(), "RoleDeletedEvent",
        Map.of("roleId", roleId, "roleName", "REVIEWER", "deletedBy", admin.toString(),
            "reason", "Retired after review")), ack);
    http.perform(get(ROUTE + "?targetId=" + roleId + "&category=ACCESS_CONTROL").with(auditor()))
        .andExpect(jsonPath("$.length()").value(4))
        .andExpect(jsonPath("$[0].targetType").value("Role"))
        .andExpect(jsonPath("$[0].actorUserId").value(admin.toString()));
    String roleMetadata = jdbc.queryForList("SELECT metadata::text FROM audit_events WHERE target_id = ?",
        String.class, roleId.toString()).toString();
    assertThat(roleMetadata).doesNotContain("private description");

    UUID updatedUser = UUID.randomUUID();
    Map<String, Object> updateFact = new LinkedHashMap<>();
    updateFact.put("userId", updatedUser);
    updateFact.put("changedBy", admin.toString());
    updateFact.put("changedFields", List.of("firstName", "phoneNumber"));
    updateFact.put("email", "private@example.test");
    updateFact.put("phoneNumber", "+256700000000");
    consumer.onIdentityEvent(identity(UUID.randomUUID(), "UserUpdatedEvent", updateFact), ack);
    http.perform(get(ROUTE + "?targetId=" + updatedUser + "&category=IDENTITY").with(auditor()))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].actorUserId").value(admin.toString()))
        .andExpect(jsonPath("$[0].targetType").value("User"));
    String updateMetadata = jdbc.queryForList("SELECT metadata::text FROM audit_events WHERE target_id = ?",
        String.class, updatedUser.toString()).toString();
    assertThat(updateMetadata).contains("firstName", "phoneNumber")
        .doesNotContain("private@example.test", "+256700000000");
  }

  @Test
  void onlyAuditViewersCanReadAndNobodyCanWriteThroughTheApi() throws Exception {
    http.perform(get(ROUTE)).andExpect(status().isUnauthorized());
    http.perform(get(ROUTE).with(jwt().jwt(token -> token.claim("userId",
        UUID.randomUUID().toString())).authorities(
            new SimpleGrantedAuthority("USER:MANAGE")))).andExpect(status().isForbidden());
    http.perform(post(ROUTE).with(auditor())).andExpect(status().isForbidden());
    http.perform(delete(ROUTE + "/" + UUID.randomUUID()).with(auditor()))
        .andExpect(status().isForbidden());
    http.perform(get(ROUTE + "/" + UUID.randomUUID()).with(auditor()))
        .andExpect(status().isNotFound());
    http.perform(get(ROUTE + "?limit=101").with(auditor())).andExpect(status().isBadRequest());
  }

  @Test
  void theDatabaseRefusesToRewriteHistoryEvenForThisService() throws Exception {
    UUID target = UUID.randomUUID();
    consumer.onOrganisationEvent(standard(UUID.randomUUID(), "MembershipEnded",
        "organisation-service", target, Map.of("organisationId", UUID.randomUUID())), ack);
    for (String statement : new String[] {
        "UPDATE audit_events SET event_type = 'Changed' WHERE target_id = '" + target + "'",
        "DELETE FROM audit_events WHERE target_id = '" + target + "'",
        "TRUNCATE audit_events"}) {
      assertThatThrownBy(() -> jdbc.execute(statement)).hasMessageContaining("append-only");
    }
    assertThat(recordsFor(target.toString())).isEqualTo(1);
  }

  @Test
  void untrustedOrMalformedFactsAreRejectedAndOrdinaryFactsIgnored() throws Exception {
    UUID target = UUID.randomUUID();
    assertThatThrownBy(() -> consumer.onOrganisationEvent(standard(UUID.randomUUID(),
        "MembershipEnded", "learning-service", target, Map.of()), ack))
        .isInstanceOf(InvalidAuditEventException.class);
    assertThatThrownBy(() -> consumer.onLearningEvent(new ConsumerRecord<>("t", 0, 0, "k",
        "not json"), ack)).isInstanceOf(InvalidAuditEventException.class);
    consumer.onLearningEvent(standard(UUID.randomUUID(), "PracticeCompleted", "learning-service",
        target, Map.of()), ack);
    assertThat(recordsFor(target.toString())).isZero();
  }
}
