package com.nilechainlabs.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.notification.exception.InvalidLearningEventException;
import com.nilechainlabs.notification.kafka.LearningNotificationConsumer;
import com.nilechainlabs.notification.service.LearnerProjectionService;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** FR-139/140/141 and docs/platform/08 section 25 against real restricted PostgreSQL. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
class NotificationIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("notification-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url",
        () -> postgres.getJdbcUrl() + "&currentSchema=notification_schema");
    registry.add("spring.datasource.username", () -> "notification_test");
    registry.add("spring.datasource.password", () -> "test-only-notification-password");
  }

  private static final String ROUTE = "/api/v1/notifications";
  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  @Autowired LearningNotificationConsumer consumer;
  private final Acknowledgment ack = mock(Acknowledgment.class);
  private UUID user;
  private UUID learner;
  private UUID other;

  @BeforeEach
  void prepare() {
    for (String table : new String[] {"notifications", "notification_preferences",
        "delivery_attempts", "learner_projections"}) {
      jdbc.update("DELETE FROM " + table);
    }
    user = UUID.randomUUID();
    learner = UUID.randomUUID();
    other = UUID.randomUUID();
    projections.project(user, learner);
    projections.project(other, UUID.randomUUID());
  }

  private ConsumerRecord<String, String> record(UUID eventId, String type, String producer,
      Map<String, Object> payload) throws Exception {
    Map<String, Object> envelope = new LinkedHashMap<>();
    envelope.put("eventId", eventId);
    envelope.put("eventType", type);
    envelope.put("eventVersion", 1);
    envelope.put("occurredAt", Instant.now().toString());
    envelope.put("producer", producer);
    envelope.put("correlationId", "test");
    envelope.put("aggregateType", "X");
    envelope.put("aggregateId", UUID.randomUUID());
    envelope.put("payload", payload);
    return new ConsumerRecord<>("education.learning.events", 0, 0, "key",
        mapper.writeValueAsString(envelope));
  }

  private void assigned(UUID eventId, boolean tutor) throws Exception {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("learningActivityId", UUID.randomUUID());
    payload.put("learnerId", learner);
    payload.put("activityType", "PRACTICE");
    payload.put("conceptId", UUID.randomUUID());
    payload.put("organisationId", tutor ? null : UUID.randomUUID());
    payload.put("coachRelationshipId", tutor ? UUID.randomUUID() : null);
    payload.put("assignedByUserId", UUID.randomUUID());
    consumer.onLearningEvent(record(eventId, "LearningActivityAssigned", "learning-service",
        payload), ack);
  }

  private void result(UUID eventId, UUID attemptId) throws Exception {
    consumer.onLearningEvent(record(eventId, "ResultPublished", "learning-service", Map.of(
        "attemptId", attemptId, "assessmentId", UUID.randomUUID(), "learnerId", learner,
        "score", 3, "maximumScore", 4)), ack);
  }

  private RequestPostProcessor as(UUID who) {
    return jwt().jwt(token -> token.claim("userId", who.toString()));
  }

  @Test
  void assignedLearningAndResultsBecomeTheLearnersOwnNotificationsOnce() throws Exception {
    UUID assignedEvent = UUID.randomUUID();
    UUID attempt = UUID.randomUUID();
    assigned(assignedEvent, true);
    assigned(assignedEvent, true);
    result(UUID.randomUUID(), attempt);
    http.perform(get(ROUTE).with(as(user))).andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].type").value("RESULT_PUBLISHED"))
        .andExpect(jsonPath("$[0].body").value("You scored 3 out of 4."))
        .andExpect(jsonPath("$[0].link").value("/assessments/" + attempt))
        .andExpect(jsonPath("$[1].type").value("LEARNING_ASSIGNED"))
        .andExpect(jsonPath("$[1].body").value(
            "Your tutor assigned you practice. Find it in My activities."))
        .andExpect(jsonPath("$[1].status").value("UNREAD"));
    http.perform(get(ROUTE).with(as(other))).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void onlyTheRecipientCanMarkANotificationRead() throws Exception {
    assigned(UUID.randomUUID(), false);
    String id = jdbc.queryForObject("SELECT notification_id::text FROM notifications",
        String.class);
    http.perform(patch(ROUTE + "/" + id).with(as(other)).contentType("application/json")
        .content("{\"status\":\"READ\"}")).andExpect(status().isNotFound());
    http.perform(patch(ROUTE + "/" + id).with(as(user)).contentType("application/json")
        .content("{\"status\":\"UNREAD\"}")).andExpect(status().isBadRequest());
    http.perform(patch(ROUTE + "/" + id).with(as(user)).contentType("application/json")
        .content("{\"status\":\"READ\"}")).andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("READ"));
    http.perform(get(ROUTE + "?unreadOnly=true").with(as(user)))
        .andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void aSwitchedOffTypeIsNotCreated() throws Exception {
    http.perform(get(ROUTE + "/preferences").with(as(user)))
        .andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].enabled").value(true));
    http.perform(patch(ROUTE + "/preferences").with(as(user)).contentType("application/json")
        .content("{\"RESULT_PUBLISHED\":false}")).andExpect(status().isOk())
        .andExpect(jsonPath("$[1].enabled").value(false));
    http.perform(patch(ROUTE + "/preferences").with(as(user)).contentType("application/json")
        .content("{\"MARKETING\":true}")).andExpect(status().isBadRequest());
    result(UUID.randomUUID(), UUID.randomUUID());
    assigned(UUID.randomUUID(), false);
    assertThat(jdbc.queryForList("SELECT notification_type FROM notifications", String.class))
        .containsExactly("LEARNING_ASSIGNED");
  }

  @Test
  void untrustedMalformedOrUnresolvableFactsCreateNothing() throws Exception {
    assertThatThrownBy(() -> consumer.onLearningEvent(record(UUID.randomUUID(),
        "ResultPublished", "assessment-impostor", Map.of("learnerId", learner)), ack))
        .isInstanceOf(InvalidLearningEventException.class);
    assertThatThrownBy(() -> consumer.onLearningEvent(record(UUID.randomUUID(),
        "ResultPublished", "learning-service", Map.of("learnerId", learner, "score", -1,
            "maximumScore", 4, "attemptId", UUID.randomUUID())), ack))
        .isInstanceOf(InvalidLearningEventException.class);
    // A learner this service has not projected yet is retried, not silently dropped.
    assertThatThrownBy(() -> consumer.onLearningEvent(record(UUID.randomUUID(),
        "ResultPublished", "learning-service", Map.of("learnerId", UUID.randomUUID(),
            "attemptId", UUID.randomUUID(), "score", 1, "maximumScore", 1)), ack))
        .isInstanceOf(IllegalStateException.class);
    // Other Learning facts are not notifications.
    consumer.onLearningEvent(record(UUID.randomUUID(), "PracticeCompleted", "learning-service",
        Map.of("learnerId", learner)), ack);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM notifications", Integer.class)).isZero();
  }

  @Test
  void unknownRoutesAreDeniedAndOtherSchemasUnreachable() throws Exception {
    http.perform(get(ROUTE)).andExpect(status().isUnauthorized());
    http.perform(get(ROUTE + "/" + UUID.randomUUID()).with(as(user)))
        .andExpect(status().isForbidden());
    org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
        () -> jdbc.queryForList("SELECT * FROM other_domain.private_data"));
  }
}
