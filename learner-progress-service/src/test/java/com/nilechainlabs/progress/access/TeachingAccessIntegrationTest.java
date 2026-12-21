package com.nilechainlabs.progress.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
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

/** SR-ORG-004 / roadmap 81: a teacher's scoped view, built only from Organisation's facts. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false", "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-PROGRESS-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers
class TeachingAccessIntegrationTest {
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
  private final UUID school = UUID.randomUUID();
  private final UUID senior1 = UUID.randomUUID();
  private final UUID senior2 = UUID.randomUUID();
  private UUID teacher;
  private UUID learner;
  private UUID learnerUser;
  private UUID algebra;
  private UUID cells;

  @BeforeEach
  void prepare() throws Exception {
    for (String table : new String[] {"concept_progress", "learning_evidence", "coaching_access",
        "concept_subjects", "class_enrolments", "teaching_assignments"}) {
      jdbc.update("DELETE FROM " + table);
    }
    teacher = UUID.randomUUID();
    learner = UUID.randomUUID();
    learnerUser = UUID.randomUUID();
    algebra = UUID.randomUUID();
    cells = UUID.randomUUID();
    knowledge(algebra, maths);
    knowledge(cells, biology);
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
    return new ConsumerRecord<>(topic, 0, 0, school.toString(), mapper.writeValueAsString(envelope));
  }

  private void knowledge(UUID concept, UUID subject) throws Exception {
    consumer.onKnowledgeEvent(record("education.knowledge.events", "knowledge-service",
        "ConceptPublished", Map.of("conceptId", concept, "subjectId", subject)), ack);
  }

  private void organisation(String type, Map<String, Object> payload) throws Exception {
    consumer.onOrganisationEvent(record("education.organisation.events", "organisation-service",
        type, payload), ack);
  }

  private UUID enrol(UUID classId) throws Exception {
    UUID enrolment = UUID.randomUUID();
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("enrolmentId", enrolment);
    payload.put("learnerId", learner);
    payload.put("organisationId", school);
    payload.put("academicYearId", null);
    payload.put("classId", classId);
    payload.put("streamId", null);
    organisation("LearnerEnrolled", payload);
    return enrolment;
  }

  private void assign(UUID classId, UUID subject) throws Exception {
    organisation("EducatorAssigned", Map.of("assignmentId", UUID.randomUUID(),
        "organisationId", school, "educatorUserId", teacher, "subjectId", subject,
        "classId", classId));
  }

  private void membershipEnded(String role, UUID userId, UUID learnerId) throws Exception {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("membershipId", UUID.randomUUID());
    payload.put("organisationId", school);
    payload.put("learnerId", learnerId);
    payload.put("endedAt", Instant.now().toString());
    payload.put("userId", userId);
    payload.put("membershipRole", role);
    payload.put("reason", "MEMBER_LEFT");
    organisation("MembershipEnded", payload);
  }

  private RequestPostProcessor as(UUID user) {
    return jwt().jwt(token -> token.claim("userId", user.toString()))
        .authorities(new SimpleGrantedAuthority("PROGRESS:VIEW"));
  }

  private String route() {
    return "/api/v1/progress/learners/" + learner + "/concepts";
  }

  @Test
  void aTeacherSeesOnlyTheSubjectTheyTeachToTheLearnersClass() throws Exception {
    enrol(senior1);
    assign(senior1, maths);
    http.perform(get(route()).with(as(teacher))).andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].conceptId").value(algebra.toString()));
  }

  @Test
  void teachingAnotherClassGivesNoAccess() throws Exception {
    enrol(senior1);
    assign(senior2, maths);
    http.perform(get(route()).with(as(teacher))).andExpect(status().isNotFound());
  }

  @Test
  void theLearnerLeavingTheSchoolRevokesAccess() throws Exception {
    enrol(senior1);
    assign(senior1, maths);
    membershipEnded("LEARNER", learnerUser, learner);
    http.perform(get(route()).with(as(teacher))).andExpect(status().isNotFound());
    assertThat(jdbc.queryForObject("SELECT status FROM class_enrolments", String.class))
        .isEqualTo("ENDED");
  }

  @Test
  void theTeacherLeavingTheSchoolRevokesAccess() throws Exception {
    enrol(senior1);
    assign(senior1, maths);
    membershipEnded("EDUCATOR", teacher, null);
    http.perform(get(route()).with(as(teacher))).andExpect(status().isNotFound());
  }

  @Test
  void redeliveryCannotReactivateAnEndedEnrolment() throws Exception {
    UUID enrolment = enrol(senior1);
    assign(senior1, maths);
    membershipEnded("LEARNER", learnerUser, learner);
    Map<String, Object> again = new LinkedHashMap<>();
    again.put("enrolmentId", enrolment);
    again.put("learnerId", learner);
    again.put("organisationId", school);
    again.put("classId", senior1);
    organisation("LearnerEnrolled", again);
    http.perform(get(route()).with(as(teacher))).andExpect(status().isNotFound());
    assertThat(jdbc.queryForObject("SELECT count(*) FROM class_enrolments", Integer.class))
        .isEqualTo(1);
  }

  @Test
  void teachingAndCoachingScopesCombineForTheSameEducator() throws Exception {
    enrol(senior1);
    assign(senior1, maths);
    organisation("CoachRelationshipCreated", Map.of("coachRelationshipId", UUID.randomUUID(),
        "learnerId", learner, "coachUserId", teacher, "subjectId", biology, "status", "ACTIVE"));
    http.perform(get(route()).with(as(teacher))).andExpect(jsonPath("$.length()").value(2));
  }

  @Test
  void anotherLearnersEnrolmentNeverGrantsAccessToThisLearner() throws Exception {
    Map<String, Object> other = new LinkedHashMap<>();
    other.put("enrolmentId", UUID.randomUUID());
    other.put("learnerId", UUID.randomUUID());
    other.put("organisationId", school);
    other.put("classId", senior1);
    organisation("LearnerEnrolled", other);
    assign(senior1, maths);
    http.perform(get(route()).with(as(teacher))).andExpect(status().isNotFound());
  }

  @Test
  void malformedOrUntrustedSchoolEventsAreRejected() throws Exception {
    Map<String, Object> noClass = new LinkedHashMap<>();
    noClass.put("enrolmentId", UUID.randomUUID());
    noClass.put("learnerId", learner);
    noClass.put("organisationId", school);
    assertThatThrownBy(() -> organisation("LearnerEnrolled", noClass))
        .isInstanceOf(InvalidAccessEventException.class);
    assertThatThrownBy(() -> consumer.onOrganisationEvent(record("education.organisation.events",
        "learning-service", "EducatorAssigned", Map.of("assignmentId", UUID.randomUUID())), ack))
        .isInstanceOf(InvalidAccessEventException.class);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM teaching_assignments", Integer.class))
        .isZero();
  }

  @Test
  void aProgrammeCohortScopesATeacherLikeAClass() throws Exception {
    UUID cohort = UUID.randomUUID();
    UUID programme = UUID.randomUUID();
    Map<String, Object> placed = new LinkedHashMap<>();
    placed.put("enrolmentId", UUID.randomUUID());
    placed.put("learnerId", learner);
    placed.put("organisationId", school);
    placed.put("classId", null);
    placed.put("programmeId", programme);
    placed.put("cohortId", cohort);
    organisation("LearnerEnrolled", placed);
    Map<String, Object> teaches = new LinkedHashMap<>();
    teaches.put("assignmentId", UUID.randomUUID());
    teaches.put("organisationId", school);
    teaches.put("educatorUserId", teacher);
    teaches.put("subjectId", maths);
    teaches.put("classId", null);
    teaches.put("programmeId", programme);
    teaches.put("cohortId", cohort);
    organisation("EducatorAssigned", teaches);
    http.perform(get(route()).with(as(teacher))).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].conceptId").value(algebra.toString()));
    Map<String, Object> both = new LinkedHashMap<>(placed);
    both.put("enrolmentId", UUID.randomUUID());
    both.put("classId", senior1);
    assertThatThrownBy(() -> organisation("LearnerEnrolled", both))
        .isInstanceOf(InvalidAccessEventException.class);
  }
}
