package com.nilechainlabs.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.analytics.exception.InvalidAnalyticsEventException;
import com.nilechainlabs.analytics.kafka.AnalyticsEventConsumer;
import com.nilechainlabs.analytics.service.LearnerProjectionService;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** FR-142 to FR-145 and docs/platform/10 sections 116-117 against real restricted PostgreSQL. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false", "analytics.minimum-group-size=3",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
class AnalyticsIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("analytics-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url",
        () -> postgres.getJdbcUrl() + "&currentSchema=analytics_schema");
    registry.add("spring.datasource.username", () -> "analytics_test");
    registry.add("spring.datasource.password", () -> "test-only-analytics-password");
  }

  private static final String ROUTE = "/api/v1/analytics";
  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  @Autowired AnalyticsEventConsumer consumer;
  private final Acknowledgment ack = mock(Acknowledgment.class);
  private UUID user;
  private UUID learner;
  private UUID admin;
  private UUID school;

  @BeforeEach
  void prepare() throws Exception {
    for (String table : new String[] {"activity_facts", "organisation_memberships",
        "learner_projections"}) {
      jdbc.update("DELETE FROM " + table);
    }
    user = UUID.randomUUID();
    learner = UUID.randomUUID();
    admin = UUID.randomUUID();
    school = UUID.randomUUID();
    projections.project(user, learner);
    member("MembershipCreated", UUID.randomUUID(), "ORG_ADMIN", admin, null);
  }

  private ConsumerRecord<String, String> record(UUID eventId, String type, String producer,
      Map<String, Object> payload) throws Exception {
    Map<String, Object> envelope = new LinkedHashMap<>();
    envelope.put("eventId", eventId);
    envelope.put("eventType", type);
    envelope.put("eventVersion", 1);
    envelope.put("occurredAt", Instant.now().toString());
    envelope.put("producer", producer);
    envelope.put("payload", payload);
    return new ConsumerRecord<>("t", 0, 0, "k", mapper.writeValueAsString(envelope));
  }

  private void learning(String type, Map<String, Object> payload) throws Exception {
    consumer.onLearningEvent(record(UUID.randomUUID(), type, "learning-service", payload), ack);
  }

  private void member(String type, UUID membership, String role, UUID userId, UUID learnerId)
      throws Exception {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("membershipId", membership);
    payload.put("organisationId", school);
    payload.put("userId", userId);
    payload.put("learnerId", learnerId);
    payload.put("membershipRole", role);
    consumer.onOrganisationEvent(record(UUID.randomUUID(), type, "organisation-service", payload),
        ack);
  }

  private RequestPostProcessor as(UUID who, String... authorities) {
    var post = jwt().jwt(token -> token.claim("userId", who.toString()));
    for (String authority : authorities) {
      post = post.authorities(new SimpleGrantedAuthority(authority));
    }
    return post;
  }

  @Test
  void aLearnerSeesOnlyTheirOwnSummaryAndReplayNeverDoubleCounts() throws Exception {
    UUID eventId = UUID.randomUUID();
    Map<String, Object> practice = Map.of("learnerId", learner, "score", 2, "maximumScore", 3);
    consumer.onLearningEvent(record(eventId, "PracticeCompleted", "learning-service", practice),
        ack);
    consumer.onLearningEvent(record(eventId, "PracticeCompleted", "learning-service", practice),
        ack);
    learning("RevisionCompleted", Map.of("learnerId", learner));
    learning("AssessmentMarked", Map.of("learnerId", learner, "assessmentId", UUID.randomUUID(),
        "score", 1, "maximumScore", 2));
    consumer.onKnowledgeEvent(record(UUID.randomUUID(), "ResourceAccessed", "knowledge-service",
        Map.of("learnerId", learner, "resourceId", UUID.randomUUID())), ack);
    http.perform(get(ROUTE + "/learners/" + learner).with(as(user))).andExpect(status().isOk())
        .andExpect(jsonPath("$.practiceCompleted").value(1))
        .andExpect(jsonPath("$.revisionCompleted").value(1))
        .andExpect(jsonPath("$.assessmentsMarked").value(1))
        .andExpect(jsonPath("$.resourcesOpened").value(1))
        .andExpect(jsonPath("$.activeDays").value(1));
    http.perform(get(ROUTE + "/learners/" + learner).with(as(admin)))
        .andExpect(status().isNotFound());
  }

  @Test
  void organisationCountsAreSuppressedForSmallGroupsAndOnlyForItsAdmins() throws Exception {
    member("MembershipCreated", UUID.randomUUID(), "LEARNER", user, learner);
    learning("PracticeCompleted", Map.of("learnerId", learner));
    String route = ROUTE + "/organisations/" + school;
    http.perform(get(route).with(as(admin))).andExpect(status().isOk())
        .andExpect(jsonPath("$.learnerCount").value(1))
        .andExpect(jsonPath("$.suppressed").value(true))
        .andExpect(jsonPath("$.practiceCompleted").doesNotExist());
    UUID leaving = UUID.randomUUID();
    member("MembershipCreated", leaving, "LEARNER", UUID.randomUUID(), UUID.randomUUID());
    member("MembershipCreated", UUID.randomUUID(), "LEARNER", UUID.randomUUID(), UUID.randomUUID());
    http.perform(get(route).with(as(admin))).andExpect(jsonPath("$.suppressed").value(false))
        .andExpect(jsonPath("$.learnerCount").value(3))
        .andExpect(jsonPath("$.activeLearners").value(1))
        .andExpect(jsonPath("$.practiceCompleted").value(1));
    http.perform(get(route).with(as(user))).andExpect(status().isNotFound());
    // Leaving drops the group under the threshold again; a late Created cannot reopen it.
    member("MembershipEnded", leaving, "LEARNER", UUID.randomUUID(), UUID.randomUUID());
    member("MembershipCreated", leaving, "LEARNER", UUID.randomUUID(), UUID.randomUUID());
    http.perform(get(route).with(as(admin))).andExpect(jsonPath("$.suppressed").value(true));
  }

  @Test
  void platformViewsNeedThePermissionAndHideSmallAudiences() throws Exception {
    UUID popular = UUID.randomUUID();
    UUID niche = UUID.randomUUID();
    for (int index = 0; index < 3; index++) {
      learning("AssessmentMarked", Map.of("learnerId", UUID.randomUUID(), "assessmentId", popular,
          "score", index == 0 ? 0 : 1, "maximumScore", 1));
    }
    learning("AssessmentMarked", Map.of("learnerId", learner, "assessmentId", niche,
        "score", 1, "maximumScore", 1));
    http.perform(get(ROUTE + "/assessments").with(as(user))).andExpect(status().isForbidden());
    http.perform(get(ROUTE + "/assessments").with(as(admin, "ANALYTICS:VIEW")))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].assessmentId").value(popular.toString()))
        .andExpect(jsonPath("$[0].learners").value(3))
        .andExpect(jsonPath("$[0].averagePercent").value(67));
    http.perform(get(ROUTE + "/resources").with(as(admin, "ANALYTICS:VIEW")))
        .andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void untrustedOrInconsistentFactsAreRejectedAndOthersIgnored() throws Exception {
    assertThatThrownBy(() -> consumer.onLearningEvent(record(UUID.randomUUID(),
        "PracticeCompleted", "assessment-impostor", Map.of("learnerId", learner)), ack))
        .isInstanceOf(InvalidAnalyticsEventException.class);
    assertThatThrownBy(() -> learning("AssessmentMarked", Map.of("learnerId", learner,
        "assessmentId", UUID.randomUUID(), "score", 5, "maximumScore", 2)))
        .isInstanceOf(InvalidAnalyticsEventException.class);
    learning("PracticeAttemptStarted", Map.of("learnerId", learner));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM activity_facts", Integer.class)).isZero();
    http.perform(get(ROUTE + "/learners/" + learner)).andExpect(status().isUnauthorized());
  }
}
