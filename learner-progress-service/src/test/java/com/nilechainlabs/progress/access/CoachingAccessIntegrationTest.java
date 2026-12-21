package com.nilechainlabs.progress.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.progress.evidence.LearningEvidenceService;
import com.nilechainlabs.progress.exception.InvalidAccessEventException;
import com.nilechainlabs.progress.kafka.CoachingAccessConsumer;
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

/** SR-ORG-006/007: events in, relationship-scoped progress out, against the real schema. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-PROGRESS-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
class CoachingAccessIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("progress-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> postgres.getJdbcUrl()
        + "&currentSchema=learner_progress_schema");
    registry.add("spring.datasource.username", () -> "progress_test");
    registry.add("spring.datasource.password", () -> "test-only-progress-password");
  }

  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearningEvidenceService evidence;
  @Autowired CoachingAccessConsumer consumer;
  private final Acknowledgment ack = mock(Acknowledgment.class);
  private final UUID maths = UUID.randomUUID();
  private final UUID biology = UUID.randomUUID();
  private UUID tutor;
  private UUID learner;
  private UUID algebra;
  private UUID cells;

  @BeforeEach
  void prepare() throws Exception {
    for (String table : new String[] {"concept_progress", "learning_evidence", "coaching_access",
        "concept_subjects", "class_enrolments", "teaching_assignments"}) {
      jdbc.update("DELETE FROM " + table);
    }
    tutor = UUID.randomUUID();
    learner = UUID.randomUUID();
    algebra = UUID.randomUUID();
    cells = UUID.randomUUID();
    publishConcept(algebra, maths);
    publishConcept(cells, biology);
    for (UUID concept : new UUID[] {algebra, cells}) {
      evidence.record(UUID.randomUUID(), learner, concept, "PRACTICE_COMPLETED",
          UUID.randomUUID(), 3, 3, Instant.now());
    }
  }

  private ConsumerRecord<String, String> record(String topic, String producer, String type,
      Map<String, Object> payload) throws Exception {
    Map<String, Object> envelope = new LinkedHashMap<>();
    envelope.put("eventId", UUID.randomUUID());
    envelope.put("eventType", type);
    envelope.put("eventVersion", 1);
    envelope.put("occurredAt", Instant.now().toString());
    envelope.put("producer", producer);
    envelope.put("correlationId", "test-correlation");
    envelope.put("aggregateType", "X");
    envelope.put("aggregateId", UUID.randomUUID());
    envelope.put("payload", payload);
    return new ConsumerRecord<>(topic, 0, 0, "k", mapper.writeValueAsString(envelope));
  }

  private void publishConcept(UUID concept, UUID subject) throws Exception {
    consumer.onKnowledgeEvent(record("education.knowledge.events", "knowledge-service",
        "ConceptPublished", Map.of("conceptId", concept, "subjectId", subject, "version", 1)), ack);
  }

  private Map<String, Object> relationship(UUID id, UUID subject, String endDate) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("coachRelationshipId", id);
    payload.put("learnerId", learner);
    payload.put("coachUserId", tutor);
    payload.put("organisationId", null);
    payload.put("subjectId", subject);
    payload.put("status", "ACTIVE");
    if (endDate != null) {
      payload.put("endsAt", endDate);
    }
    return payload;
  }

  private void grant(UUID id, UUID subject, String endDate) throws Exception {
    consumer.onOrganisationEvent(record("education.organisation.events", "organisation-service",
        "CoachRelationshipCreated", relationship(id, subject, endDate)), ack);
  }

  private void revoke(UUID id, UUID subject) throws Exception {
    consumer.onOrganisationEvent(record("education.organisation.events", "organisation-service",
        "CoachRelationshipEnded", relationship(id, subject, null)), ack);
  }

  /** An educator account: the documented PROGRESS:VIEW permission plus any extra authorities. */
  private RequestPostProcessor as(UUID user, String... authorities) {
    return jwt().jwt(token -> token.claim("userId", user.toString())).authorities(
        java.util.stream.Stream.concat(java.util.stream.Stream.of("PROGRESS:VIEW"),
            java.util.Arrays.stream(authorities))
            .map(name -> (org.springframework.security.core.GrantedAuthority)
                new SimpleGrantedAuthority(name)).toList());
  }

  private String route(UUID learnerId) {
    return "/api/v1/progress/learners/" + learnerId + "/concepts";
  }

  @Test
  void tutorSeesOnlyConceptsInsideTheRelationshipSubject() throws Exception {
    grant(UUID.randomUUID(), maths, null);
    http.perform(get(route(learner)).with(as(tutor))).andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].conceptId").value(algebra.toString()))
        .andExpect(jsonPath("$[0].status").value("SECURE"));
  }

  @Test
  void mathematicsScopeNeverImpliesBiology() throws Exception {
    grant(UUID.randomUUID(), maths, null);
    String body = http.perform(get(route(learner)).with(as(tutor))).andReturn().getResponse()
        .getContentAsString();
    assertThat(body).doesNotContain(cells.toString());
  }

  @Test
  void aConceptWithNoKnownSubjectIsDeniedNeverAllowed() throws Exception {
    UUID unknown = UUID.randomUUID();
    evidence.record(UUID.randomUUID(), learner, unknown, "PRACTICE_COMPLETED", UUID.randomUUID(),
        3, 3, Instant.now());
    grant(UUID.randomUUID(), maths, null);
    String body = http.perform(get(route(learner)).with(as(tutor))).andReturn().getResponse()
        .getContentAsString();
    assertThat(body).doesNotContain(unknown.toString());
  }

  @Test
  void noRelationshipIsIndistinguishableFromAnUnknownLearner() throws Exception {
    var withoutRelationship = http.perform(get(route(learner)).with(as(tutor)))
        .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
    var unknownLearner = http.perform(get(route(UUID.randomUUID())).with(as(tutor)))
        .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
    assertThat(withoutRelationship).isEqualTo(unknownLearner);
  }

  @Test
  void aPrivilegedRoleWithoutARelationshipSeesNothing() throws Exception {
    http.perform(get(route(learner)).with(as(UUID.randomUUID(), "USER:MANAGE", "AUDIT:VIEW",
        "ASSESSMENT:CREATE", "COACHING:CREATE"))).andExpect(status().isNotFound());
  }

  @Test
  void aLiveRelationshipWithoutThePermissionIsRefused() throws Exception {
    grant(UUID.randomUUID(), maths, null);
    http.perform(get(route(learner)).with(jwt().jwt(token -> token.claim("userId",
        tutor.toString())))).andExpect(status().isForbidden());
  }

  @Test
  void anotherTutorWithTheirOwnLearnerStillSeesNothingHere() throws Exception {
    grant(UUID.randomUUID(), maths, null);
    http.perform(get(route(learner)).with(as(UUID.randomUUID()))).andExpect(status().isNotFound());
  }

  @Test
  void endingRevokesAndALateOrDuplicateCreatedCannotResurrectAccess() throws Exception {
    UUID id = UUID.randomUUID();
    grant(id, maths, null);
    http.perform(get(route(learner)).with(as(tutor))).andExpect(status().isOk());
    revoke(id, maths);
    http.perform(get(route(learner)).with(as(tutor))).andExpect(status().isNotFound());
    grant(id, maths, null);
    http.perform(get(route(learner)).with(as(tutor))).andExpect(status().isNotFound());
  }

  @Test
  void anEndedEventArrivingBeforeCreatedStillBlocksAccess() throws Exception {
    UUID id = UUID.randomUUID();
    revoke(id, maths);
    grant(id, maths, null);
    http.perform(get(route(learner)).with(as(tutor))).andExpect(status().isNotFound());
  }

  @Test
  void anElapsedEndDateDeniesEvenIfTheRevocationEventIsLate() throws Exception {
    grant(UUID.randomUUID(), maths, null);
    jdbc.update("UPDATE coaching_access SET end_date = current_date - 1");
    http.perform(get(route(learner)).with(as(tutor))).andExpect(status().isNotFound());
    jdbc.update("UPDATE coaching_access SET end_date = current_date + 1");
    http.perform(get(route(learner)).with(as(tutor))).andExpect(status().isOk());
  }

  @Test
  void redeliveryIsIdempotent() throws Exception {
    UUID id = UUID.randomUUID();
    grant(id, maths, null);
    grant(id, maths, null);
    publishConcept(algebra, maths);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM coaching_access", Integer.class))
        .isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM concept_subjects", Integer.class))
        .isEqualTo(2);
  }

  @Test
  void twoLiveRelationshipsForOneSubjectDoNotDuplicateRows() throws Exception {
    grant(UUID.randomUUID(), maths, null);
    grant(UUID.randomUUID(), maths, null);
    http.perform(get(route(learner)).with(as(tutor))).andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void unrelatedEventsAreAcknowledgedAndIgnored() throws Exception {
    consumer.onKnowledgeEvent(record("education.knowledge.events", "knowledge-service",
        "ResourcePublished", Map.of("resourceId", UUID.randomUUID())), ack);
    consumer.onOrganisationEvent(record("education.organisation.events", "organisation-service",
        "SomethingElse", Map.of()), ack);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM coaching_access", Integer.class)).isZero();
    verify(ack, org.mockito.Mockito.atLeast(2)).acknowledge();
  }

  @Test
  void malformedOrUntrustedEventsAreRejectedWithoutChangingAccess() throws Exception {
    UUID id = UUID.randomUUID();
    assertThatThrownBy(() -> consumer.onOrganisationEvent(record("education.organisation.events",
        "learning-service", "CoachRelationshipCreated", relationship(id, maths, null)), ack))
        .isInstanceOf(InvalidAccessEventException.class);
    Map<String, Object> noScope = relationship(id, maths, null);
    noScope.remove("subjectId");
    assertThatThrownBy(() -> consumer.onOrganisationEvent(record("education.organisation.events",
        "organisation-service", "CoachRelationshipCreated", noScope), ack))
        .isInstanceOf(InvalidAccessEventException.class);
    Map<String, Object> badId = relationship(id, maths, null);
    badId.put("learnerId", "not-a-uuid");
    assertThatThrownBy(() -> consumer.onOrganisationEvent(record("education.organisation.events",
        "organisation-service", "CoachRelationshipCreated", badId), ack))
        .isInstanceOf(InvalidAccessEventException.class);
    assertThatThrownBy(() -> consumer.onKnowledgeEvent(record("education.knowledge.events",
        "organisation-service", "ConceptPublished",
        Map.of("conceptId", UUID.randomUUID(), "subjectId", maths)), ack))
        .isInstanceOf(InvalidAccessEventException.class);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM coaching_access", Integer.class)).isZero();
  }

  @Test
  void paginationIsBoundedAndAnonymousIsDenied() throws Exception {
    grant(UUID.randomUUID(), maths, null);
    http.perform(get(route(learner) + "?limit=0").with(as(tutor))).andExpect(status().isBadRequest());
    http.perform(get(route(learner) + "?limit=101").with(as(tutor))).andExpect(status().isBadRequest());
    http.perform(get(route(learner) + "?offset=-1").with(as(tutor))).andExpect(status().isBadRequest());
    http.perform(get(route(learner))).andExpect(status().isUnauthorized());
  }
}
