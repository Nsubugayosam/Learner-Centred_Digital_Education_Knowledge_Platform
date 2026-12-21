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

/** Roadmap 79 / FR-022: programmes and cohorts for any organisation type (CHG-052). */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false",
    "spring.kafka.listener.auto-startup=false", "management.tracing.enabled=false",
    "organisation.coaching.expiry-interval-ms=3600000",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
class ProgrammeIntegrationTest {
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
  private UUID tutor;
  private UUID outsider;
  private UUID centre;
  private UUID learnerMembership;
  private UUID tutorMembership;
  private final UUID maths = UUID.randomUUID();

  @BeforeEach
  void prepare() throws Exception {
    for (String table : new String[] {"cohort_assignments", "cohort_enrolments", "cohorts",
        "programmes", "educator_assignments", "enrolments", "streams", "classes",
        "subject_offerings", "academic_years", "memberships", "organisations", "outbox_events",
        "learner_projections"}) {
      jdbc.update("DELETE FROM " + table);
    }
    admin = UUID.randomUUID();
    learnerUser = UUID.randomUUID();
    learner = UUID.randomUUID();
    tutor = UUID.randomUUID();
    outsider = UUID.randomUUID();
    projections.project(learnerUser, learner);
    centre = UUID.fromString(json(http.perform(post(ROUTE).with(as(admin, "ORGANISATION:CREATE"))
        .contentType("application/json").content(mapper.writeValueAsString(Map.of(
            "name", "Centre " + UUID.randomUUID(), "organisationType", "COACHING_CENTRE"))))
        .andExpect(status().isCreated())).get("organisationId").asText());
    learnerMembership = invite(Map.of("membershipRole", "LEARNER", "learnerId", learner));
    tutorMembership = invite(Map.of("membershipRole", "EDUCATOR", "userId", tutor));
  }

  private RequestPostProcessor as(UUID user, String... authorities) {
    List<GrantedAuthority> granted = Arrays.stream(authorities)
        .map(name -> (GrantedAuthority) new SimpleGrantedAuthority(name)).toList();
    return jwt().jwt(token -> token.claim("userId", user.toString())).authorities(granted);
  }

  private JsonNode json(ResultActions result) throws Exception {
    return mapper.readTree(result.andReturn().getResponse().getContentAsString());
  }

  private ResultActions send(String path, UUID who, Object body) throws Exception {
    return http.perform(post(ROUTE + "/" + centre + path).with(as(who))
        .contentType("application/json").content(mapper.writeValueAsString(body)));
  }

  private UUID invite(Map<String, Object> body) throws Exception {
    return UUID.fromString(json(send("/memberships", admin, body).andExpect(status().isCreated()))
        .get("membershipId").asText());
  }

  private void accept(UUID membership, UUID who) throws Exception {
    http.perform(patch(ROUTE + "/" + centre + "/memberships/" + membership).with(as(who))
        .contentType("application/json").content("{\"status\":\"ACTIVE\"}"))
        .andExpect(status().isOk());
  }

  private UUID programme(String name) throws Exception {
    return UUID.fromString(json(send("/programmes", admin, Map.of("name", name,
        "startDate", "2027-07-01", "endDate", "2027-08-15")).andExpect(status().isCreated()))
        .get("programmeId").asText());
  }

  private UUID cohort(UUID programmeId, String name) throws Exception {
    return UUID.fromString(json(send("/cohorts", admin, Map.of("programmeId", programmeId,
        "name", name)).andExpect(status().isCreated())).get("cohortId").asText());
  }

  private JsonNode lastPayload(String type) throws Exception {
    return mapper.readTree(jdbc.queryForObject("SELECT envelope::text FROM outbox_events "
        + "WHERE event_type = ? ORDER BY id DESC LIMIT 1", String.class, type)).get("payload");
  }

  @Test
  void anyOrganisationTypeRunsProgrammesButOnlyItsAdminManagesThem() throws Exception {
    accept(learnerMembership, learnerUser);
    send("/programmes", learnerUser, Map.of("name", "Holiday maths"))
        .andExpect(status().isForbidden());
    send("/programmes", outsider, Map.of("name", "Holiday maths"))
        .andExpect(status().isNotFound());
    send("/programmes", admin, Map.of("name", "Holiday maths", "startDate", "2027-08-15",
        "endDate", "2027-07-01")).andExpect(status().isBadRequest());
    UUID holiday = programme("Holiday maths");
    send("/programmes", admin, Map.of("name", "holiday MATHS")).andExpect(status().isConflict());
    UUID groupA = cohort(holiday, "Group A");
    send("/cohorts", admin, Map.of("programmeId", holiday, "name", "group a"))
        .andExpect(status().isConflict());
    send("/cohorts", admin, Map.of("programmeId", UUID.randomUUID(), "name", "Group B"))
        .andExpect(status().isNotFound());
    http.perform(get(ROUTE + "/" + centre + "/programmes").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].startDate").value("2027-07-01"));
    // A member sees only cohorts they are placed in or teach.
    http.perform(get(ROUTE + "/" + centre + "/cohorts").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(0));
    send("/cohort-enrolments", admin, Map.of("cohortId", groupA, "learnerId", learner))
        .andExpect(status().isCreated());
    http.perform(get(ROUTE + "/" + centre + "/cohorts").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void placementAndAssignmentNeedAcceptedMembershipsAndPublishTheCohort() throws Exception {
    UUID holiday = programme("Holiday maths");
    UUID groupA = cohort(holiday, "Group A");
    Map<String, Object> place = Map.of("cohortId", groupA, "learnerId", learner);
    Map<String, Object> teach = Map.of("cohortId", groupA, "educatorUserId", tutor,
        "subjectId", maths);
    send("/cohort-enrolments", admin, place).andExpect(status().isConflict());
    send("/cohort-assignments", admin, teach).andExpect(status().isConflict());
    accept(learnerMembership, learnerUser);
    accept(tutorMembership, tutor);
    send("/cohort-enrolments", admin, place).andExpect(status().isCreated());
    send("/cohort-enrolments", admin, place).andExpect(status().isConflict());
    send("/cohort-assignments", admin, teach).andExpect(status().isCreated())
        .andExpect(jsonPath("$.mine").value(false));
    JsonNode enrolled = lastPayload("LearnerEnrolled");
    assertThat(enrolled.get("cohortId").asText()).isEqualTo(groupA.toString());
    assertThat(enrolled.get("programmeId").asText()).isEqualTo(holiday.toString());
    assertThat(enrolled.get("classId").isNull()).isTrue();
    assertThat(enrolled.get("learnerId").asText()).isEqualTo(learner.toString());
    JsonNode assigned = lastPayload("EducatorAssigned");
    assertThat(assigned.get("cohortId").asText()).isEqualTo(groupA.toString());
    assertThat(assigned.get("subjectId").asText()).isEqualTo(maths.toString());
    assertThat(assigned.get("classId").isNull()).isTrue();
    assertThat(jdbc.queryForList("SELECT DISTINCT partition_key FROM outbox_events WHERE "
        + "event_type IN ('LearnerEnrolled', 'EducatorAssigned')", String.class))
        .containsExactly(centre.toString());
    // The tutor sees the learners of their cohort and their own assignment; an outsider nothing.
    http.perform(get(ROUTE + "/" + centre + "/cohort-enrolments").with(as(tutor)))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].learnerId").value(learner.toString()));
    http.perform(get(ROUTE + "/" + centre + "/cohort-assignments").with(as(tutor)))
        .andExpect(jsonPath("$[0].mine").value(true));
    http.perform(get(ROUTE + "/" + centre + "/cohort-enrolments").with(as(outsider)))
        .andExpect(status().isNotFound());
  }

  @Test
  void leavingTheOrganisationEndsCohortPlacesAndAssignments() throws Exception {
    accept(learnerMembership, learnerUser);
    accept(tutorMembership, tutor);
    UUID groupA = cohort(programme("Holiday maths"), "Group A");
    send("/cohort-enrolments", admin, Map.of("cohortId", groupA, "learnerId", learner))
        .andExpect(status().isCreated());
    send("/cohort-assignments", admin, Map.of("cohortId", groupA, "educatorUserId", tutor,
        "subjectId", maths)).andExpect(status().isCreated());
    http.perform(post(ROUTE + "/" + centre + "/memberships/" + learnerMembership + "/end")
        .with(as(learnerUser))).andExpect(status().isOk());
    http.perform(post(ROUTE + "/" + centre + "/memberships/" + tutorMembership + "/end")
        .with(as(admin))).andExpect(status().isOk());
    assertThat(jdbc.queryForObject("SELECT status FROM cohort_enrolments", String.class))
        .isEqualTo("ENDED");
    assertThat(jdbc.queryForObject("SELECT status FROM cohort_assignments", String.class))
        .isEqualTo("ENDED");
  }
}
