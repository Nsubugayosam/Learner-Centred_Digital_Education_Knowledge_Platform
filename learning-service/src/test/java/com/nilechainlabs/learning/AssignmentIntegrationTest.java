package com.nilechainlabs.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.learning.exception.InvalidAccessEventException;
import com.nilechainlabs.learning.kafka.EducatorScopeConsumer;
import com.nilechainlabs.learning.service.LearnerProjectionService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** SR-LNG-004/005: permission + relationship + subject scope, from Learning's own projections. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false",
    "spring.kafka.listener.auto-startup=false", "management.tracing.enabled=false",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
class AssignmentIntegrationTest {
  private static final String ROUTE = "/api/v1/learning/activities";
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("learning-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> postgres.getJdbcUrl() + "&currentSchema=learning_schema");
    registry.add("spring.datasource.username", () -> "learning_test");
    registry.add("spring.datasource.password", () -> "test-only-learning-password");
  }

  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  @Autowired EducatorScopeConsumer consumer;
  private final Acknowledgment ack = mock(Acknowledgment.class);
  private final UUID maths = UUID.randomUUID();
  private final UUID biology = UUID.randomUUID();
  private final UUID senior1 = UUID.randomUUID();
  private final UUID senior2 = UUID.randomUUID();
  private UUID school;
  private UUID teacher;
  private UUID learnerUser;
  private UUID learner;
  private UUID algebra;
  private UUID cells;

  @BeforeEach
  void prepare() throws Exception {
    for (String table : new String[] {"learning_sessions", "learning_activities", "outbox_events",
        "learner_projections", "coach_relationship_projection", "class_enrolment_projection",
        "teacher_assignment_projection", "concept_subject_projection"}) {
      jdbc.update("DELETE FROM " + table);
    }
    school = UUID.randomUUID();
    teacher = UUID.randomUUID();
    learnerUser = UUID.randomUUID();
    learner = UUID.randomUUID();
    algebra = UUID.randomUUID();
    cells = UUID.randomUUID();
    projections.project(learnerUser, learner);
    knowledge(algebra, maths);
    knowledge(cells, biology);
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
    return new ConsumerRecord<>(topic, 0, 0, "key", mapper.writeValueAsString(envelope));
  }

  private void knowledge(UUID concept, UUID subject) throws Exception {
    consumer.onKnowledgeEvent(record("education.knowledge.events", "knowledge-service",
        "ConceptPublished", Map.of("conceptId", concept, "subjectId", subject)), ack);
  }

  private void organisation(String type, Map<String, Object> payload) throws Exception {
    consumer.onOrganisationEvent(record("education.organisation.events", "organisation-service",
        type, payload), ack);
  }

  private void enrol(UUID classId) throws Exception {
    organisation("LearnerEnrolled", Map.of("enrolmentId", UUID.randomUUID(), "learnerId", learner,
        "organisationId", school, "classId", classId));
  }

  private void teach(UUID classId, UUID subject) throws Exception {
    organisation("EducatorAssigned", Map.of("assignmentId", UUID.randomUUID(),
        "organisationId", school, "educatorUserId", teacher, "subjectId", subject,
        "classId", classId));
  }

  private UUID coach(UUID coachUser, UUID subject, Instant endsAt) throws Exception {
    UUID relationship = UUID.randomUUID();
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("coachRelationshipId", relationship);
    payload.put("learnerId", learner);
    payload.put("coachUserId", coachUser);
    payload.put("organisationId", null);
    payload.put("subjectId", subject);
    payload.put("status", "ACTIVE");
    payload.put("endsAt", endsAt == null ? null : endsAt.toString());
    organisation("CoachRelationshipCreated", payload);
    return relationship;
  }

  private RequestPostProcessor educator(UUID user) {
    return jwt().jwt(token -> token.claim("userId", user.toString()))
        .authorities(new SimpleGrantedAuthority("LEARNING:ASSIGN"));
  }

  private RequestPostProcessor plain(UUID user) {
    return jwt().jwt(token -> token.claim("userId", user.toString()));
  }

  private ResultActions assign(RequestPostProcessor who, Map<String, Object> body) throws Exception {
    return http.perform(post(ROUTE).with(who).contentType("application/json")
        .content(mapper.writeValueAsString(body)));
  }

  private Map<String, Object> schoolBody(UUID concept) {
    return Map.of("activityType", "PRACTICE", "conceptId", concept, "learnerId", learner,
        "organisationId", school);
  }

  private int count(String table) {
    return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
  }

  @Test
  void aTeacherAssignsInTheTaughtSubjectAndTheLearnerOwnsTheActivity() throws Exception {
    enrol(senior1);
    teach(senior1, maths);
    String body = assign(educator(teacher), schoolBody(algebra)).andExpect(status().isCreated())
        .andExpect(jsonPath("$.learnerId").value(learner.toString()))
        .andExpect(jsonPath("$.status").value("PLANNED"))
        .andExpect(jsonPath("$.assignment.organisationId").value(school.toString()))
        .andExpect(jsonPath("$.assignment.assignedByUserId").value(teacher.toString()))
        .andExpect(jsonPath("$.assignment.coachRelationshipId").doesNotExist())
        .andReturn().getResponse().getContentAsString();
    String id = mapper.readTree(body).get("id").asText();
    JsonNode event = mapper.readTree(jdbc.queryForObject(
        "SELECT envelope::text FROM outbox_events WHERE event_type = 'LearningActivityAssigned'", String.class));
    assertThat(event.path("payload").path("learningActivityId").asText()).isEqualTo(id);
    assertThat(event.path("payload").path("learnerId").asText()).isEqualTo(learner.toString());
    assertThat(event.path("payload").path("activityType").asText()).isEqualTo("PRACTICE");
    assertThat(event.path("payload").path("conceptId").asText()).isEqualTo(algebra.toString());
    assertThat(event.path("payload").path("organisationId").asText()).isEqualTo(school.toString());
    assertThat(event.path("payload").path("coachRelationshipId").isNull()).isTrue();
    assertThat(event.path("payload").path("assignedByUserId").asText()).isEqualTo(teacher.toString());
    // The learner sees it as their own activity and moves it through the usual lifecycle.
    http.perform(get(ROUTE).with(plain(learnerUser))).andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].assignment.organisationId").value(school.toString()));
    for (String next : new String[] {"ACTIVE", "COMPLETED"}) {
      http.perform(patch(ROUTE + "/" + id).with(plain(learnerUser)).contentType("application/json")
          .content("{\"status\":\"" + next + "\"}")).andExpect(status().isOk());
    }
    // The teacher cannot act on the learner's activity as if it were theirs.
    http.perform(get(ROUTE + "/" + id).with(educator(teacher))).andExpect(status().is4xxClientError());
    http.perform(get(ROUTE + "/assigned").with(educator(teacher)))
        .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].status").value("COMPLETED"));
  }

  @Test
  void thePermissionIsRequiredEvenWithARelationship() throws Exception {
    enrol(senior1);
    teach(senior1, maths);
    assign(plain(teacher), schoolBody(algebra)).andExpect(status().isForbidden());
    http.perform(get(ROUTE + "/assigned").with(plain(teacher))).andExpect(status().isForbidden());
    assertThat(count("learning_activities")).isZero();
  }

  @Test
  void thePermissionAloneNeverReachesALearnerOutsideTheRelationshipOrSubject() throws Exception {
    enrol(senior1);
    teach(senior2, maths);
    assign(educator(teacher), schoolBody(algebra)).andExpect(status().isNotFound());
    teach(senior1, maths);
    assign(educator(teacher), schoolBody(cells)).andExpect(status().isNotFound());
    assign(educator(teacher), schoolBody(UUID.randomUUID())).andExpect(status().isNotFound());
    assign(educator(teacher), Map.of("activityType", "READING", "conceptId", algebra,
        "learnerId", learner, "organisationId", UUID.randomUUID())).andExpect(status().isNotFound());
    assign(educator(UUID.randomUUID()), schoolBody(algebra)).andExpect(status().isNotFound());
    assertThat(count("learning_activities")).isZero();
    assertThat(count("outbox_events")).isZero();
  }

  @Test
  void aCoachAssignsOnlyInsideALiveRelationshipAndItsSubject() throws Exception {
    UUID tutor = UUID.randomUUID();
    UUID relationship = coach(tutor, biology, null);
    Map<String, Object> body = Map.of("activityType", "GUIDED_LEARNING", "conceptId", cells,
        "learnerId", learner, "coachRelationshipId", relationship);
    assign(educator(tutor), body).andExpect(status().isCreated())
        .andExpect(jsonPath("$.assignment.coachRelationshipId").value(relationship.toString()));
    assign(educator(tutor), Map.of("activityType", "READING", "conceptId", algebra,
        "learnerId", learner, "coachRelationshipId", relationship)).andExpect(status().isNotFound());
    assign(educator(UUID.randomUUID()), body).andExpect(status().isNotFound());
    UUID expired = coach(tutor, biology, Instant.now().minus(1, ChronoUnit.DAYS));
    assign(educator(tutor), Map.of("activityType", "READING", "conceptId", cells,
        "learnerId", learner, "coachRelationshipId", expired)).andExpect(status().isNotFound());
    organisation("CoachRelationshipEnded", Map.of("coachRelationshipId", relationship,
        "learnerId", learner, "coachUserId", tutor, "subjectId", biology, "reason", "ENDED"));
    assign(educator(tutor), body).andExpect(status().isNotFound());
    // The learner keeps what was assigned; the tutor no longer sees it.
    http.perform(get(ROUTE).with(plain(learnerUser))).andExpect(jsonPath("$.length()").value(1));
    http.perform(get(ROUTE + "/assigned").with(educator(tutor))).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void leavingTheSchoolEndsTheTeachersScopeAndARedeliveryCannotRestoreIt() throws Exception {
    UUID enrolment = UUID.randomUUID();
    organisation("LearnerEnrolled", Map.of("enrolmentId", enrolment, "learnerId", learner,
        "organisationId", school, "classId", senior1));
    teach(senior1, maths);
    assign(educator(teacher), schoolBody(algebra)).andExpect(status().isCreated());
    Map<String, Object> ended = new LinkedHashMap<>();
    ended.put("membershipId", UUID.randomUUID());
    ended.put("organisationId", school);
    ended.put("learnerId", learner);
    ended.put("userId", learnerUser);
    ended.put("membershipRole", "LEARNER");
    organisation("MembershipEnded", ended);
    organisation("LearnerEnrolled", Map.of("enrolmentId", enrolment, "learnerId", learner,
        "organisationId", school, "classId", senior1));
    assign(educator(teacher), schoolBody(algebra)).andExpect(status().isNotFound());
    http.perform(get(ROUTE + "/assigned").with(educator(teacher))).andExpect(jsonPath("$.length()").value(0));
    http.perform(get(ROUTE).with(plain(learnerUser))).andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void ambiguousOrIncompleteAssignmentsAreRejected() throws Exception {
    enrol(senior1);
    teach(senior1, maths);
    UUID relationship = UUID.randomUUID();
    assign(educator(teacher), Map.of("activityType", "READING", "conceptId", algebra, "learnerId",
        learner, "organisationId", school, "coachRelationshipId", relationship))
        .andExpect(status().isBadRequest());
    assign(educator(teacher), Map.of("activityType", "READING", "conceptId", algebra,
        "learnerId", learner)).andExpect(status().isBadRequest());
    assign(educator(teacher), Map.of("activityType", "READING", "learnerId", learner,
        "organisationId", school)).andExpect(status().isBadRequest());
    // A learner's own activity still cannot carry a context or be PRACTICE.
    assign(plain(learnerUser), Map.of("activityType", "PRACTICE")).andExpect(status().isBadRequest());
    assertThat(count("learning_activities")).isZero();
  }

  @Test
  void malformedOrUntrustedScopeEventsAreRejected() throws Exception {
    assertThatThrownBy(() -> organisation("LearnerEnrolled", Map.of("enrolmentId", UUID.randomUUID(),
        "learnerId", learner, "organisationId", school))).isInstanceOf(InvalidAccessEventException.class);
    assertThatThrownBy(() -> consumer.onOrganisationEvent(record("education.organisation.events",
        "learning-service", "EducatorAssigned", Map.of("assignmentId", UUID.randomUUID())), ack))
        .isInstanceOf(InvalidAccessEventException.class);
    assertThatThrownBy(() -> consumer.onKnowledgeEvent(record("education.knowledge.events",
        "knowledge-service", "ConceptPublished", Map.of("conceptId", "not-a-uuid",
            "subjectId", maths)), ack)).isInstanceOf(InvalidAccessEventException.class);
    assertThat(count("class_enrolment_projection") + count("teacher_assignment_projection")).isZero();
  }

  @Test
  void aProgrammeCohortTeacherAssignsLikeAClassTeacher() throws Exception {
    UUID cohort = UUID.randomUUID();
    Map<String, Object> placed = new LinkedHashMap<>();
    placed.put("enrolmentId", UUID.randomUUID());
    placed.put("learnerId", learner);
    placed.put("organisationId", school);
    placed.put("classId", null);
    placed.put("cohortId", cohort);
    organisation("LearnerEnrolled", placed);
    Map<String, Object> teaches = new LinkedHashMap<>();
    teaches.put("assignmentId", UUID.randomUUID());
    teaches.put("organisationId", school);
    teaches.put("educatorUserId", teacher);
    teaches.put("subjectId", maths);
    teaches.put("classId", null);
    teaches.put("cohortId", cohort);
    organisation("EducatorAssigned", teaches);
    assign(educator(teacher), schoolBody(algebra)).andExpect(status().isCreated());
    assign(educator(teacher), schoolBody(cells)).andExpect(status().isNotFound());
    Map<String, Object> neither = new LinkedHashMap<>(teaches);
    neither.put("assignmentId", UUID.randomUUID());
    neither.remove("cohortId");
    assertThatThrownBy(() -> organisation("EducatorAssigned", neither))
        .isInstanceOf(InvalidAccessEventException.class);
  }
}
