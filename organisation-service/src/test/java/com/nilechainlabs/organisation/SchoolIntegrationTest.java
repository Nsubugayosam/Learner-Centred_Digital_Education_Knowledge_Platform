package com.nilechainlabs.organisation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.organisation.service.LearnerProjectionService;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** SR-ORG-004 against the real restricted PostgreSQL schema and the real security chain. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false",
    "spring.kafka.listener.auto-startup=false", "management.tracing.enabled=false",
    "organisation.coaching.expiry-interval-ms=3600000",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
class SchoolIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("organisation-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url",
        () -> postgres.getJdbcUrl() + "&currentSchema=organisation_schema");
    registry.add("spring.datasource.username", () -> "organisation_test");
    registry.add("spring.datasource.password", () -> "test-only-organisation-password");
  }

  private static final String ROUTE = "/api/v1/organisations";
  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  private UUID admin;
  private UUID learnerUser;
  private UUID learner;
  private UUID teacher;
  private UUID outsider;
  private UUID school;
  private UUID learnerMembership;
  private UUID teacherMembership;
  private final UUID maths = UUID.randomUUID();

  @BeforeEach
  void prepare() throws Exception {
    for (String table : new String[] {"cohort_assignments", "cohort_enrolments", "cohorts",
        "programmes", "educator_assignments", "enrolments", "streams", "classes",
        "subject_offerings", "academic_years",
        "memberships", "organisations", "outbox_events", "learner_projections"}) {
      jdbc.update("DELETE FROM " + table);
    }
    admin = UUID.randomUUID();
    learnerUser = UUID.randomUUID();
    learner = UUID.randomUUID();
    teacher = UUID.randomUUID();
    outsider = UUID.randomUUID();
    projections.project(learnerUser, learner);
    school = create("SCHOOL");
    learnerMembership = invite(Map.of("membershipRole", "LEARNER", "learnerId", learner));
    teacherMembership = invite(Map.of("membershipRole", "EDUCATOR", "userId", teacher));
    offer(Map.of("subjectId", maths)).andExpect(status().isCreated());
  }

  private ResultActions send(String path, UUID who, Object body) throws Exception {
    return http.perform(post(ROUTE + "/" + school + path).with(as(who))
        .contentType("application/json").content(mapper.writeValueAsString(body)));
  }

  private ResultActions offer(Map<String, Object> body) throws Exception {
    return send("/subject-offerings", admin, body);
  }

  private UUID year(String name, String start, String end) throws Exception {
    return UUID.fromString(json(send("/academic-years", admin, Map.of("name", name,
        "startDate", start, "endDate", end)).andExpect(status().isCreated()))
        .get("academicYearId").asText());
  }

  private UUID classIn(String name, UUID yearId) throws Exception {
    return UUID.fromString(json(send("/classes", admin, Map.of("name", name,
        "academicYearId", yearId)).andExpect(status().isCreated())).get("classId").asText());
  }

  private RequestPostProcessor as(UUID user, String... authorities) {
    List<GrantedAuthority> granted = Arrays.stream(authorities)
        .map(name -> (GrantedAuthority) new SimpleGrantedAuthority(name)).toList();
    return jwt().jwt(token -> token.claim("userId", user.toString())).authorities(granted);
  }

  private JsonNode json(ResultActions result) throws Exception {
    return mapper.readTree(result.andReturn().getResponse().getContentAsString());
  }

  private UUID create(String type) throws Exception {
    return UUID.fromString(json(http.perform(post(ROUTE).with(as(admin, "ORGANISATION:CREATE"))
        .contentType("application/json")
        .content("{\"name\":\"Org " + UUID.randomUUID() + "\",\"organisationType\":\"" + type + "\"}"))
        .andExpect(status().isCreated())).get("organisationId").asText());
  }

  private UUID invite(Map<String, Object> body) throws Exception {
    return UUID.fromString(json(http.perform(post(ROUTE + "/" + school + "/memberships")
        .with(as(admin)).contentType("application/json")
        .content(mapper.writeValueAsString(body))).andExpect(status().isCreated()))
        .get("membershipId").asText());
  }

  private void accept(UUID membership, UUID who) throws Exception {
    http.perform(patch(ROUTE + "/" + school + "/memberships/" + membership).with(as(who))
        .contentType("application/json").content("{\"status\":\"ACTIVE\"}"))
        .andExpect(status().isOk());
  }

  private UUID createClass(String name) throws Exception {
    return UUID.fromString(json(http.perform(post(ROUTE + "/" + school + "/classes")
        .with(as(admin)).contentType("application/json")
        .content("{\"name\":\"" + name + "\",\"educationLevelReference\":\"S1\"}"))
        .andExpect(status().isCreated())).get("classId").asText());
  }

  private ResultActions enrol(UUID classId) throws Exception {
    return http.perform(post(ROUTE + "/" + school + "/enrolments").with(as(admin))
        .contentType("application/json")
        .content("{\"classId\":\"" + classId + "\",\"learnerId\":\"" + learner + "\"}"));
  }

  private ResultActions assign(UUID classId) throws Exception {
    return http.perform(post(ROUTE + "/" + school + "/educator-assignments").with(as(admin))
        .contentType("application/json").content(mapper.writeValueAsString(Map.of(
            "classId", classId, "educatorUserId", teacher, "subjectId", maths))));
  }

  private JsonNode lastPayload(String type) throws Exception {
    return mapper.readTree(jdbc.queryForObject("SELECT envelope::text FROM outbox_events "
        + "WHERE event_type = ? ORDER BY id DESC LIMIT 1", String.class, type)).get("payload");
  }

  @Test
  void onlySchoolAdminsCreateClassesAndOnlyInSchools() throws Exception {
    accept(learnerMembership, learnerUser);
    String body = "{\"name\":\"Senior 1\"}";
    http.perform(post(ROUTE + "/" + school + "/classes").with(as(learnerUser))
        .contentType("application/json").content(body)).andExpect(status().isForbidden());
    http.perform(post(ROUTE + "/" + school + "/classes").with(as(outsider))
        .contentType("application/json").content(body)).andExpect(status().isNotFound());
    createClass("Senior 1");
    http.perform(post(ROUTE + "/" + school + "/classes").with(as(admin))
        .contentType("application/json").content("{\"name\":\"senior 1\"}"))
        .andExpect(status().isConflict());
    UUID academy = create("ACADEMY");
    http.perform(post(ROUTE + "/" + academy + "/classes").with(as(admin))
        .contentType("application/json").content(body))
        .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_A_SCHOOL"));
  }

  @Test
  void enrolmentNeedsAnAcceptedLearnerMembershipAndPublishesTheDocumentedFact() throws Exception {
    UUID senior1 = createClass("Senior 1");
    enrol(senior1).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_A_MEMBER"));
    accept(learnerMembership, learnerUser);
    enrol(senior1).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ACTIVE"));
    enrol(senior1).andExpect(status().isConflict());
    JsonNode enrolled = lastPayload("LearnerEnrolled");
    assertThat(enrolled.get("learnerId").asText()).isEqualTo(learner.toString());
    assertThat(enrolled.get("organisationId").asText()).isEqualTo(school.toString());
    assertThat(enrolled.get("classId").asText()).isEqualTo(senior1.toString());
    assertThat(enrolled.get("academicYearId").isNull()).isTrue();
    assertThat(enrolled.get("streamId").isNull()).isTrue();
    http.perform(post(ROUTE + "/" + school + "/enrolments").with(as(admin))
        .contentType("application/json")
        .content("{\"classId\":\"" + UUID.randomUUID() + "\",\"learnerId\":\"" + learner + "\"}"))
        .andExpect(status().isNotFound());
  }

  @Test
  void assignmentNeedsAnAcceptedEducatorMembershipAndPublishesTheDocumentedFact() throws Exception {
    UUID senior1 = createClass("Senior 1");
    assign(senior1).andExpect(status().isConflict());
    accept(teacherMembership, teacher);
    assign(senior1).andExpect(status().isCreated());
    assign(senior1).andExpect(status().isConflict());
    JsonNode assigned = lastPayload("EducatorAssigned");
    assertThat(assigned.get("educatorUserId").asText()).isEqualTo(teacher.toString());
    assertThat(assigned.get("subjectId").asText()).isEqualTo(maths.toString());
    assertThat(assigned.get("classId").asText()).isEqualTo(senior1.toString());
    assertThat(assigned.get("organisationId").asText()).isEqualTo(school.toString());
  }

  @Test
  void educatorsSeeOnlyTheLearnersOfClassesTheyTeach() throws Exception {
    accept(learnerMembership, learnerUser);
    accept(teacherMembership, teacher);
    UUID senior1 = createClass("Senior 1");
    UUID senior2 = createClass("Senior 2");
    enrol(senior1).andExpect(status().isCreated());
    assign(senior2).andExpect(status().isCreated());
    http.perform(get(ROUTE + "/" + school + "/enrolments").with(as(teacher)))
        .andExpect(jsonPath("$.length()").value(0));
    http.perform(get(ROUTE + "/" + school + "/classes").with(as(teacher)))
        .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].name").value("Senior 2"));
    assign(senior1).andExpect(status().isCreated());
    http.perform(get(ROUTE + "/" + school + "/enrolments").with(as(teacher)))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].learnerId").value(learner.toString()));
    http.perform(get(ROUTE + "/" + school + "/enrolments").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(1));
    http.perform(get(ROUTE + "/" + school + "/classes").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].name").value("Senior 1"));
    http.perform(get(ROUTE + "/" + school + "/enrolments").with(as(outsider)))
        .andExpect(status().isNotFound());
    http.perform(get(ROUTE + "/" + school + "/educator-assignments").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].mine").value(false));
    http.perform(get(ROUTE + "/" + school + "/educator-assignments").with(as(teacher)))
        .andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].mine").value(true));
  }

  @Test
  void endingAMembershipEndsTheEnrolmentsAndAssignmentsThatDependOnIt() throws Exception {
    accept(learnerMembership, learnerUser);
    accept(teacherMembership, teacher);
    UUID senior1 = createClass("Senior 1");
    enrol(senior1).andExpect(status().isCreated());
    assign(senior1).andExpect(status().isCreated());
    http.perform(post(ROUTE + "/" + school + "/memberships/" + learnerMembership + "/end")
        .with(as(learnerUser))).andExpect(status().isOk());
    http.perform(post(ROUTE + "/" + school + "/memberships/" + teacherMembership + "/end")
        .with(as(admin))).andExpect(status().isOk());
    assertThat(jdbc.queryForObject("SELECT status FROM enrolments", String.class)).isEqualTo("ENDED");
    assertThat(jdbc.queryForObject("SELECT status FROM educator_assignments", String.class))
        .isEqualTo("ENDED");
    http.perform(get(ROUTE + "/" + school + "/enrolments").with(as(teacher)))
        .andExpect(status().isNotFound());
  }

  @Test
  void everyFactAboutOneOrganisationSharesItsPartitionKeySoOrderIsKept() throws Exception {
    accept(learnerMembership, learnerUser);
    accept(teacherMembership, teacher);
    UUID senior1 = createClass("Senior 1");
    enrol(senior1).andExpect(status().isCreated());
    assign(senior1).andExpect(status().isCreated());
    http.perform(post(ROUTE + "/" + school + "/memberships/" + learnerMembership + "/end")
        .with(as(learnerUser))).andExpect(status().isOk());
    List<String> keys = jdbc.queryForList("SELECT DISTINCT partition_key FROM outbox_events "
        + "WHERE envelope -> 'payload' ->> 'organisationId' = ?", String.class, school.toString());
    assertThat(keys).containsExactly(school.toString());
    assertThat(jdbc.queryForList("SELECT event_type FROM outbox_events WHERE partition_key = ? "
        + "ORDER BY id", String.class, school.toString())).containsSubsequence(
        "LearnerEnrolled", "EducatorAssigned", "MembershipEnded");
  }

  @Test
  void academicYearsAreAdminManagedDatedAndVisibleToMembersOnly() throws Exception {
    accept(learnerMembership, learnerUser);
    send("/academic-years", learnerUser, Map.of("name", "2027", "startDate", "2027-02-01",
        "endDate", "2027-12-01")).andExpect(status().isForbidden());
    send("/academic-years", admin, Map.of("name", "2027", "startDate", "2027-12-01",
        "endDate", "2027-02-01")).andExpect(status().isBadRequest());
    UUID y2027 = year("2027", "2027-02-01", "2027-12-01");
    send("/academic-years", admin, Map.of("name", " 2027 ", "startDate", "2028-02-01",
        "endDate", "2028-12-01")).andExpect(status().isConflict());
    http.perform(get(ROUTE + "/" + school + "/academic-years").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].academicYearId").value(y2027.toString()))
        .andExpect(jsonPath("$[0].startDate").value("2027-02-01"));
    http.perform(get(ROUTE + "/" + school + "/academic-years").with(as(outsider)))
        .andExpect(status().isNotFound());
    // A class may recur by name in another year, but not twice in the same year.
    UUID y2028 = year("2028", "2028-02-01", "2028-12-01");
    classIn("Senior 1", y2027);
    classIn("Senior 1", y2028);
    send("/classes", admin, Map.of("name", "senior 1", "academicYearId", y2027))
        .andExpect(status().isConflict());
    send("/classes", admin, Map.of("name", "Senior 2", "academicYearId", UUID.randomUUID()))
        .andExpect(status().isNotFound());
  }

  @Test
  void enrolmentInAStreamCarriesTheDocumentedYearAndStream() throws Exception {
    accept(learnerMembership, learnerUser);
    UUID y2027 = year("2027", "2027-02-01", "2027-12-01");
    UUID senior3 = classIn("Senior 3", y2027);
    UUID other = classIn("Senior 4", y2027);
    UUID east = UUID.fromString(json(send("/streams", admin, Map.of("classId", senior3,
        "name", "East")).andExpect(status().isCreated())).get("streamId").asText());
    send("/streams", admin, Map.of("classId", senior3, "name", "east"))
        .andExpect(status().isConflict());
    UUID otherStream = UUID.fromString(json(send("/streams", admin, Map.of("classId", other,
        "name", "West")).andExpect(status().isCreated())).get("streamId").asText());
    send("/enrolments", admin, Map.of("classId", senior3, "learnerId", learner,
        "streamId", otherStream)).andExpect(status().isNotFound());
    send("/enrolments", admin, Map.of("classId", senior3, "learnerId", learner,
        "streamId", east)).andExpect(status().isCreated())
        .andExpect(jsonPath("$.academicYearId").value(y2027.toString()))
        .andExpect(jsonPath("$.streamId").value(east.toString()));
    JsonNode enrolled = lastPayload("LearnerEnrolled");
    assertThat(enrolled.get("academicYearId").asText()).isEqualTo(y2027.toString());
    assertThat(enrolled.get("streamId").asText()).isEqualTo(east.toString());
    // The learner sees the streams of their own class only.
    http.perform(get(ROUTE + "/" + school + "/streams").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].name").value("East"));
    http.perform(get(ROUTE + "/" + school + "/streams?classId=" + other).with(as(admin)))
        .andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void anEducatorIsAssignedOnlyASubjectTheSchoolOffersForThatYear() throws Exception {
    accept(teacherMembership, teacher);
    UUID biology = UUID.randomUUID();
    UUID y2027 = year("2027", "2027-02-01", "2027-12-01");
    UUID y2028 = year("2028", "2028-02-01", "2028-12-01");
    offer(Map.of("subjectId", biology, "academicYearId", y2027)).andExpect(status().isCreated());
    offer(Map.of("subjectId", biology, "academicYearId", y2027)).andExpect(status().isConflict());
    offer(Map.of("subjectId", biology, "academicYearId", UUID.randomUUID()))
        .andExpect(status().isNotFound());
    UUID in2027 = classIn("Senior 1", y2027);
    UUID in2028 = classIn("Senior 1", y2028);
    Map<String, Object> teachBiology = Map.of("classId", in2028, "educatorUserId", teacher,
        "subjectId", biology);
    send("/educator-assignments", admin, teachBiology).andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("SUBJECT_NOT_OFFERED"));
    send("/educator-assignments", admin, Map.of("classId", in2027, "educatorUserId", teacher,
        "subjectId", biology)).andExpect(status().isCreated());
    // Mathematics is offered for every year, so it can be taught in either.
    assign(in2028).andExpect(status().isCreated());
    send("/educator-assignments", admin, Map.of("classId", in2027, "educatorUserId", teacher,
        "subjectId", UUID.randomUUID())).andExpect(status().isConflict());
    http.perform(get(ROUTE + "/" + school + "/subject-offerings").with(as(teacher)))
        .andExpect(jsonPath("$.length()").value(2));
    send("/subject-offerings", teacher, Map.of("subjectId", UUID.randomUUID()))
        .andExpect(status().isForbidden());
  }
}
