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
import com.nilechainlabs.organisation.coaching.CoachingService;
import com.nilechainlabs.organisation.service.LearnerProjectionService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** SR-ORG-005/006/007 against the real restricted PostgreSQL schema and the real security chain. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false",
    "spring.kafka.listener.auto-startup=false", "management.tracing.enabled=false",
    "organisation.coaching.expiry-interval-ms=3600000",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
class CoachingIntegrationTest {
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

  private static final String ROUTE = "/api/v1/organisations/coach-relationships";
  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  @Autowired CoachingService service;
  private UUID tutor;
  private UUID stranger;
  private UUID learnerUser;
  private UUID learner;
  private final UUID maths = UUID.randomUUID();
  private final UUID biology = UUID.randomUUID();

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM coaching_relationships");
    jdbc.update("DELETE FROM cohort_assignments");
    jdbc.update("DELETE FROM cohort_enrolments");
    jdbc.update("DELETE FROM cohorts");
    jdbc.update("DELETE FROM programmes");
    jdbc.update("DELETE FROM educator_assignments");
    jdbc.update("DELETE FROM enrolments");
    jdbc.update("DELETE FROM streams");
    jdbc.update("DELETE FROM classes");
    jdbc.update("DELETE FROM subject_offerings");
    jdbc.update("DELETE FROM academic_years");
    jdbc.update("DELETE FROM memberships");
    jdbc.update("DELETE FROM organisations");
    jdbc.update("DELETE FROM outbox_events");
    jdbc.update("DELETE FROM learner_projections");
    tutor = UUID.randomUUID();
    stranger = UUID.randomUUID();
    learnerUser = UUID.randomUUID();
    learner = UUID.randomUUID();
    projections.project(learnerUser, learner);
    projections.project(stranger, UUID.randomUUID());
  }

  private RequestPostProcessor as(UUID user, String... authorities) {
    return jwt().jwt(token -> token.claim("userId", user.toString()))
        .authorities(java.util.Arrays.stream(authorities)
            .map(name -> (org.springframework.security.core.GrantedAuthority)
                new SimpleGrantedAuthority(name))
            .toList());
  }

  private RequestPostProcessor tutorToken() {
    return as(tutor, "COACHING:CREATE");
  }

  private String propose(Map<String, Object> body, RequestPostProcessor who) throws Exception {
    return http.perform(post(ROUTE).with(who).contentType("application/json")
        .content(mapper.writeValueAsString(body))).andExpect(status().isCreated())
        .andReturn().getResponse().getContentAsString();
  }

  private UUID proposeMaths() throws Exception {
    JsonNode created = mapper.readTree(propose(
        Map.of("learnerId", learner, "subjectId", maths), tutorToken()));
    return UUID.fromString(created.get("relationshipId").asText());
  }

  private void accept(UUID id) throws Exception {
    http.perform(patch(ROUTE + "/" + id).with(as(learnerUser)).contentType("application/json")
        .content("{\"status\":\"ACTIVE\"}")).andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ACTIVE"));
  }

  private List<String> eventTypes() {
    return jdbc.queryForList(
        "SELECT event_type FROM outbox_events ORDER BY id", String.class);
  }

  @Test
  void tutorWithoutAnOrganisationProposesAndOnlyTheLearnerCanActivate() throws Exception {
    UUID id = proposeMaths();
    http.perform(get(ROUTE + "/" + id).with(tutorToken())).andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("PENDING"))
        .andExpect(jsonPath("$.tutorUserId").value(tutor.toString()))
        .andExpect(jsonPath("$.subjectId").value(maths.toString()));
    assertThat(eventTypes()).as("a proposal authorises nothing, so it publishes nothing").isEmpty();
    // Each party is told their own side, so a tutor without any learner profile still sees theirs.
    http.perform(get(ROUTE + "/" + id).with(tutorToken()))
        .andExpect(jsonPath("$.viewerRole").value("TUTOR"));
    http.perform(get(ROUTE + "/" + id).with(as(learnerUser)))
        .andExpect(jsonPath("$.viewerRole").value("LEARNER"));
    http.perform(get(ROUTE).with(tutorToken())).andExpect(jsonPath("$[0].viewerRole").value("TUTOR"));
    http.perform(get(ROUTE).with(as(learnerUser)))
        .andExpect(jsonPath("$[0].viewerRole").value("LEARNER"));

    http.perform(patch(ROUTE + "/" + id).with(tutorToken()).contentType("application/json")
        .content("{\"status\":\"ACTIVE\"}")).andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("LEARNER_ONLY"));
    assertThat(jdbc.queryForObject("SELECT status FROM coaching_relationships", String.class))
        .isEqualTo("PENDING");

    accept(id);
    accept(id);
    assertThat(eventTypes()).containsExactly("CoachRelationshipCreated");
    JsonNode event = mapper.readTree(jdbc.queryForObject(
        "SELECT envelope::text FROM outbox_events", String.class));
    assertThat(event.get("producer").asText()).isEqualTo("organisation-service");
    assertThat(event.get("eventVersion").asInt()).isEqualTo(1);
    // Field names follow the documented contract in docs/platform/09 (section 67).
    JsonNode created = event.get("payload");
    assertThat(created.get("coachRelationshipId").asText()).isEqualTo(id.toString());
    assertThat(created.get("learnerId").asText()).isEqualTo(learner.toString());
    assertThat(created.get("coachUserId").asText()).isEqualTo(tutor.toString());
    assertThat(created.get("subjectId").asText()).isEqualTo(maths.toString());
    assertThat(created.has("organisationId")).isTrue();
    assertThat(created.get("organisationId").isNull()).isTrue();
    assertThat(created.get("status").asText()).isEqualTo("ACTIVE");
    assertThat(java.time.Instant.parse(created.get("startsAt").asText())).isNotNull();
    assertThat(created.get("endsAt").isNull()).isTrue();
    assertThat(created.has("tutorUserId") || created.has("scope") || created.has("relationshipId"))
        .as("no field outside the documented contract names").isFalse();
    assertThat(jdbc.queryForObject("SELECT topic FROM outbox_events", String.class))
        .isEqualTo("education.organisation.events");
  }

  @Test
  void endingRevokesAndPublishesExactlyOnce() throws Exception {
    UUID id = proposeMaths();
    accept(id);
    for (int i = 0; i < 2; i++) {
      http.perform(post(ROUTE + "/" + id + "/end").with(tutorToken())).andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value("ENDED"))
          .andExpect(jsonPath("$.endedReason").value("TUTOR_ENDED"));
    }
    assertThat(eventTypes()).containsExactly("CoachRelationshipCreated", "CoachRelationshipEnded");
    http.perform(patch(ROUTE + "/" + id).with(as(learnerUser)).contentType("application/json")
        .content("{\"status\":\"ACTIVE\"}")).andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
  }

  @Test
  void learnerCanEndToo() throws Exception {
    UUID id = proposeMaths();
    accept(id);
    http.perform(post(ROUTE + "/" + id + "/end").with(as(learnerUser)))
        .andExpect(jsonPath("$.endedReason").value("LEARNER_ENDED"));
  }

  @Test
  void declineAndWithdrawNeverPublishAnything() throws Exception {
    UUID declined = proposeMaths();
    http.perform(patch(ROUTE + "/" + declined).with(as(learnerUser)).contentType("application/json")
        .content("{\"status\":\"DECLINED\"}")).andExpect(jsonPath("$.status").value("DECLINED"));
    UUID withdrawn = proposeMaths();
    http.perform(post(ROUTE + "/" + withdrawn + "/end").with(tutorToken()))
        .andExpect(jsonPath("$.status").value("ENDED"));
    assertThat(eventTypes()).isEmpty();
  }

  @Test
  void scopeIsAlwaysRequiredAndDistinctSubjectsAreSeparateRelationships() throws Exception {
    http.perform(post(ROUTE).with(tutorToken()).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("learnerId", learner))))
        .andExpect(status().isBadRequest());
    proposeMaths();
    http.perform(post(ROUTE).with(tutorToken()).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("learnerId", learner, "subjectId", maths))))
        .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("RELATIONSHIP_EXISTS"));
    propose(Map.of("learnerId", learner, "subjectId", biology), tutorToken());
    assertThat(jdbc.queryForObject("SELECT count(*) FROM coaching_relationships", Integer.class))
        .isEqualTo(2);
  }

  @Test
  void anAuthorityNeverImpliesAccessToSomeoneElsesRelationship() throws Exception {
    UUID id = proposeMaths();
    RequestPostProcessor otherTutor = as(UUID.randomUUID(), "COACHING:CREATE");
    http.perform(get(ROUTE + "/" + id).with(otherTutor)).andExpect(status().isNotFound());
    http.perform(get(ROUTE + "/" + id).with(as(stranger))).andExpect(status().isNotFound());
    http.perform(patch(ROUTE + "/" + id).with(as(stranger)).contentType("application/json")
        .content("{\"status\":\"ACTIVE\"}")).andExpect(status().isNotFound());
    http.perform(post(ROUTE + "/" + id + "/end").with(otherTutor)).andExpect(status().isNotFound());
    http.perform(get(ROUTE).with(otherTutor)).andExpect(jsonPath("$.length()").value(0));
    http.perform(get(ROUTE + "/" + UUID.randomUUID()).with(tutorToken()))
        .andExpect(status().isNotFound());
    assertThat(jdbc.queryForObject("SELECT status FROM coaching_relationships", String.class))
        .isEqualTo("PENDING");
  }

  @Test
  void proposingRequiresTheCoachingAuthorityAndAuthentication() throws Exception {
    String body = mapper.writeValueAsString(Map.of("learnerId", learner, "subjectId", maths));
    http.perform(post(ROUTE).contentType("application/json").content(body))
        .andExpect(status().isUnauthorized());
    http.perform(post(ROUTE).with(as(tutor)).contentType("application/json").content(body))
        .andExpect(status().isForbidden());
    http.perform(post(ROUTE).with(as(learnerUser)).contentType("application/json").content(body))
        .andExpect(status().isForbidden());
    assertThat(jdbc.queryForObject("SELECT count(*) FROM coaching_relationships", Integer.class))
        .isZero();
  }

  @Test
  void clientCannotSupplyIdentityStatusOrDates() throws Exception {
    for (String field : new String[] {"tutorUserId", "status", "startDate", "createdBy"}) {
      Map<String, Object> body = new java.util.HashMap<>(
          Map.of("learnerId", learner, "subjectId", maths));
      body.put(field, field.endsWith("Date") ? "2030-01-01" : UUID.randomUUID().toString());
      http.perform(post(ROUTE).with(tutorToken()).contentType("application/json")
          .content(mapper.writeValueAsString(body))).andExpect(status().isBadRequest());
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM coaching_relationships", Integer.class))
        .isZero();
  }

  @Test
  void unknownLearnerSelfCoachingAndPastEndDateAreRejected() throws Exception {
    http.perform(post(ROUTE).with(tutorToken()).contentType("application/json")
        .content(mapper.writeValueAsString(
            Map.of("learnerId", UUID.randomUUID(), "subjectId", maths))))
        .andExpect(status().isNotFound());
    http.perform(post(ROUTE).with(as(learnerUser, "COACHING:CREATE"))
        .contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("learnerId", learner, "subjectId", maths))))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("SELF_COACHING"));
    http.perform(post(ROUTE).with(tutorToken()).contentType("application/json")
        .content(mapper.writeValueAsString(Map.of("learnerId", learner, "subjectId", maths,
            "endDate", "2000-01-01")))).andExpect(status().isBadRequest());
  }

  @Test
  void elapsedEndDateEndsAnActiveRelationshipWithAnExplicitFact() throws Exception {
    UUID id = proposeMaths();
    accept(id);
    jdbc.update("UPDATE coaching_relationships SET start_date = current_date - 5, "
        + "end_date = current_date - 1");
    assertThat(service.expireDue()).isEqualTo(1);
    assertThat(service.expireDue()).isZero();
    assertThat(jdbc.queryForObject("SELECT ended_reason FROM coaching_relationships", String.class))
        .isEqualTo("EXPIRED");
    assertThat(eventTypes()).containsExactly("CoachRelationshipCreated", "CoachRelationshipEnded");
    JsonNode ended = mapper.readTree(jdbc.queryForObject(
        "SELECT envelope::text FROM outbox_events WHERE event_type = 'CoachRelationshipEnded'",
        String.class));
    JsonNode endedPayload = ended.get("payload");
    assertThat(endedPayload.get("reason").asText()).isEqualTo("EXPIRED");
    assertThat(endedPayload.get("coachRelationshipId").asText()).isEqualTo(id.toString());
    assertThat(endedPayload.get("coachUserId").asText()).isEqualTo(tutor.toString());
    assertThat(endedPayload.get("subjectId").asText()).isEqualTo(maths.toString());
    assertThat(java.time.Instant.parse(endedPayload.get("endedAt").asText())).isNotNull();
  }

  @Test
  void anExpiredRequestCannotBeAccepted() throws Exception {
    UUID id = proposeMaths();
    jdbc.update("UPDATE coaching_relationships SET end_date = current_date - 1");
    http.perform(patch(ROUTE + "/" + id).with(as(learnerUser)).contentType("application/json")
        .content("{\"status\":\"ACTIVE\"}")).andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("EXPIRED"));
    assertThat(eventTypes()).isEmpty();
  }

  @Test
  void unimplementedRoutesAreDeniedByDefaultAndSchemaIsolated() throws Exception {
    http.perform(get("/api/v1/organisations/" + UUID.randomUUID() + "/departments")
        .with(tutorToken())).andExpect(status().isForbidden());
    org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
        () -> jdbc.queryForList("SELECT * FROM other_domain.private_data"));
  }
}
