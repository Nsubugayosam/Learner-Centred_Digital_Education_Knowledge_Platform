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
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** SR-ORG-001/002/003 against the real restricted PostgreSQL schema and the real security chain. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false",
    "spring.kafka.listener.auto-startup=false", "management.tracing.enabled=false",
    "organisation.coaching.expiry-interval-ms=3600000",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@Testcontainers
class OrganisationIntegrationTest {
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
  private UUID educator;
  private UUID outsider;

  @BeforeEach
  void prepare() {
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
    admin = UUID.randomUUID();
    learnerUser = UUID.randomUUID();
    learner = UUID.randomUUID();
    educator = UUID.randomUUID();
    outsider = UUID.randomUUID();
    projections.project(learnerUser, learner);
  }

  private RequestPostProcessor as(UUID user, String... authorities) {
    List<GrantedAuthority> granted = Arrays.stream(authorities)
        .map(name -> (GrantedAuthority) new SimpleGrantedAuthority(name)).toList();
    return jwt().jwt(token -> token.claim("userId", user.toString())).authorities(granted);
  }

  private JsonNode json(org.springframework.test.web.servlet.ResultActions result)
      throws Exception {
    return mapper.readTree(result.andReturn().getResponse().getContentAsString());
  }

  private UUID createSchool() throws Exception {
    JsonNode created = json(http.perform(post(ROUTE).with(as(admin, "ORGANISATION:CREATE"))
        .contentType("application/json")
        .content("{\"name\":\"Hill School\",\"organisationType\":\"SCHOOL\"}"))
        .andExpect(status().isCreated()));
    return UUID.fromString(created.get("organisationId").asText());
  }

  private UUID invite(UUID org, Map<String, Object> body) throws Exception {
    JsonNode invited = json(http.perform(post(ROUTE + "/" + org + "/memberships").with(as(admin))
        .contentType("application/json").content(mapper.writeValueAsString(body)))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("INVITED")));
    return UUID.fromString(invited.get("membershipId").asText());
  }

  private void respond(UUID org, UUID membership, UUID who, String status) throws Exception {
    http.perform(patch(ROUTE + "/" + org + "/memberships/" + membership).with(as(who))
        .contentType("application/json").content("{\"status\":\"" + status + "\"}"))
        .andExpect(status().isOk());
  }

  private List<String> eventTypes() {
    return jdbc.queryForList("SELECT event_type FROM outbox_events ORDER BY id", String.class);
  }

  private JsonNode lastPayload(String type) throws Exception {
    return mapper.readTree(jdbc.queryForObject("SELECT envelope::text FROM outbox_events "
        + "WHERE event_type = ? ORDER BY id DESC LIMIT 1", String.class, type)).get("payload");
  }

  @Test
  void creatingNeedsTheAuthorityAndTheCreatorBecomesTheFirstAdmin() throws Exception {
    String body = "{\"name\":\"Hill School\",\"organisationType\":\"SCHOOL\"}";
    http.perform(post(ROUTE).contentType("application/json").content(body))
        .andExpect(status().isUnauthorized());
    http.perform(post(ROUTE).with(as(admin)).contentType("application/json").content(body))
        .andExpect(status().isForbidden());
    UUID org = createSchool();
    http.perform(get(ROUTE + "/" + org).with(as(admin)))
        .andExpect(jsonPath("$.organisationType").value("SCHOOL"))
        .andExpect(jsonPath("$.myMemberships[0].membershipRole").value("ORG_ADMIN"))
        .andExpect(jsonPath("$.myMemberships[0].status").value("ACTIVE"));
    assertThat(eventTypes()).containsExactly("OrganisationCreated", "MembershipCreated");
    JsonNode organisation = lastPayload("OrganisationCreated");
    assertThat(organisation.get("organisationId").asText()).isEqualTo(org.toString());
    assertThat(organisation.get("organisationType").asText()).isEqualTo("SCHOOL");
    assertThat(organisation.get("status").asText()).isEqualTo("ACTIVE");
    JsonNode membership = lastPayload("MembershipCreated");
    assertThat(membership.get("membershipRole").asText()).isEqualTo("ORG_ADMIN");
    assertThat(membership.get("userId").asText()).isEqualTo(admin.toString());
    assertThat(membership.get("learnerId").isNull()).isTrue();
  }

  @Test
  void invalidTypesAndNamesAreRejected() throws Exception {
    for (String body : new String[] {"{\"name\":\"X\",\"organisationType\":\"FACTORY\"}",
        "{\"name\":\" \",\"organisationType\":\"SCHOOL\"}", "{\"organisationType\":\"SCHOOL\"}",
        "{\"name\":\"X\",\"organisationType\":\"SCHOOL\",\"createdBy\":\"x\"}"}) {
      http.perform(post(ROUTE).with(as(admin, "ORGANISATION:CREATE"))
          .contentType("application/json").content(body)).andExpect(status().isBadRequest());
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM organisations", Integer.class)).isZero();
  }

  @Test
  void everyTypeIsSupportedNotJustSchools() throws Exception {
    for (String type : new String[] {"COACHING_CENTRE", "ACADEMY", "EDUCATIONAL_PROGRAMME"}) {
      http.perform(post(ROUTE).with(as(admin, "ORGANISATION:CREATE")).contentType("application/json")
          .content("{\"name\":\"Org\",\"organisationType\":\"" + type + "\"}"))
          .andExpect(status().isCreated()).andExpect(jsonPath("$.organisationType").value(type));
    }
  }

  @Test
  void nonMembersSeeNothingAndCannotActEvenWithTheCreationAuthority() throws Exception {
    UUID org = createSchool();
    RequestPostProcessor creator = as(outsider, "ORGANISATION:CREATE");
    http.perform(get(ROUTE + "/" + org).with(creator)).andExpect(status().isNotFound());
    http.perform(get(ROUTE).with(creator)).andExpect(jsonPath("$.length()").value(0));
    http.perform(get(ROUTE + "/" + org + "/memberships").with(creator))
        .andExpect(status().isNotFound());
    http.perform(post(ROUTE + "/" + org + "/memberships").with(creator)
        .contentType("application/json")
        .content("{\"membershipRole\":\"LEARNER\",\"learnerId\":\"" + learner + "\"}"))
        .andExpect(status().isNotFound());
    http.perform(get(ROUTE + "/" + UUID.randomUUID()).with(as(admin)))
        .andExpect(status().isNotFound());
  }

  @Test
  void aLearnerJoinsOnlyByAcceptingAndSeesOnlyTheirOwnMembership() throws Exception {
    UUID org = createSchool();
    UUID membership = invite(org, Map.of("membershipRole", "LEARNER", "learnerId", learner));
    assertThat(eventTypes()).containsExactly("OrganisationCreated", "MembershipCreated");
    http.perform(get(ROUTE).with(as(learnerUser)))
        .andExpect(jsonPath("$[0].myMemberships[0].status").value("INVITED"));

    http.perform(patch(ROUTE + "/" + org + "/memberships/" + membership).with(as(admin))
        .contentType("application/json").content("{\"status\":\"ACTIVE\"}"))
        .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("INVITEE_ONLY"));

    respond(org, membership, learnerUser, "ACTIVE");
    assertThat(eventTypes()).containsExactly("OrganisationCreated", "MembershipCreated",
        "MembershipCreated");
    JsonNode created = lastPayload("MembershipCreated");
    assertThat(created.get("learnerId").asText()).isEqualTo(learner.toString());
    assertThat(created.get("userId").asText()).isEqualTo(learnerUser.toString());
    assertThat(created.get("membershipRole").asText()).isEqualTo("LEARNER");
    assertThat(created.get("status").asText()).isEqualTo("ACTIVE");

    http.perform(get(ROUTE + "/" + org + "/memberships").with(as(learnerUser)))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].learnerId").value(learner.toString()));
    http.perform(get(ROUTE + "/" + org + "/memberships").with(as(admin)))
        .andExpect(jsonPath("$.length()").value(2));
  }

  @Test
  void onlyActiveAdminsCanInvite() throws Exception {
    UUID org = createSchool();
    UUID membership = invite(org, Map.of("membershipRole", "LEARNER", "learnerId", learner));
    respond(org, membership, learnerUser, "ACTIVE");
    http.perform(post(ROUTE + "/" + org + "/memberships").with(as(learnerUser))
        .contentType("application/json")
        .content("{\"membershipRole\":\"EDUCATOR\",\"userId\":\"" + educator + "\"}"))
        .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ADMIN_ONLY"));
  }

  @Test
  void invitationsAreValidatedAndNotDuplicated() throws Exception {
    UUID org = createSchool();
    http.perform(post(ROUTE + "/" + org + "/memberships").with(as(admin))
        .contentType("application/json")
        .content("{\"membershipRole\":\"LEARNER\",\"learnerId\":\"" + UUID.randomUUID() + "\"}"))
        .andExpect(status().isNotFound());
    for (String body : new String[] {
        "{\"membershipRole\":\"LEARNER\",\"userId\":\"" + learnerUser + "\"}",
        "{\"membershipRole\":\"EDUCATOR\",\"learnerId\":\"" + learner + "\"}",
        "{\"membershipRole\":\"PRINCIPAL\",\"userId\":\"" + educator + "\"}",
        "{\"membershipRole\":\"EDUCATOR\",\"userId\":\"" + educator + "\",\"status\":\"ACTIVE\"}"}) {
      http.perform(post(ROUTE + "/" + org + "/memberships").with(as(admin))
          .contentType("application/json").content(body)).andExpect(status().isBadRequest());
    }
    invite(org, Map.of("membershipRole", "EDUCATOR", "userId", educator));
    http.perform(post(ROUTE + "/" + org + "/memberships").with(as(admin))
        .contentType("application/json")
        .content("{\"membershipRole\":\"EDUCATOR\",\"userId\":\"" + educator + "\"}"))
        .andExpect(status().isConflict());
  }

  @Test
  void decliningEndsTheInvitationWithoutAMembershipFact() throws Exception {
    UUID org = createSchool();
    UUID membership = invite(org, Map.of("membershipRole", "LEARNER", "learnerId", learner));
    respond(org, membership, learnerUser, "DECLINED");
    assertThat(jdbc.queryForObject("SELECT status || ':' || ended_reason FROM memberships "
        + "WHERE membership_id = ?", String.class, membership)).isEqualTo("ENDED:DECLINED");
    assertThat(eventTypes()).containsExactly("OrganisationCreated", "MembershipCreated");
    http.perform(get(ROUTE + "/" + org).with(as(learnerUser))).andExpect(status().isNotFound());
  }

  @Test
  void leavingKeepsTheLearnerAndPublishesTheEndedFact() throws Exception {
    UUID org = createSchool();
    UUID membership = invite(org, Map.of("membershipRole", "LEARNER", "learnerId", learner));
    respond(org, membership, learnerUser, "ACTIVE");
    http.perform(post(ROUTE + "/" + org + "/memberships/" + membership + "/end")
        .with(as(learnerUser))).andExpect(jsonPath("$.status").value("ENDED"))
        .andExpect(jsonPath("$.endedReason").value("MEMBER_LEFT"));
    JsonNode ended = lastPayload("MembershipEnded");
    assertThat(ended.get("membershipId").asText()).isEqualTo(membership.toString());
    assertThat(ended.get("organisationId").asText()).isEqualTo(org.toString());
    assertThat(ended.get("learnerId").asText()).isEqualTo(learner.toString());
    assertThat(ended.get("endedAt").asText()).isNotBlank();
    // SR-ORG-001: the learner still exists after the membership ends.
    assertThat(jdbc.queryForObject("SELECT count(*) FROM learner_projections WHERE learner_id = ?",
        Integer.class, learner)).isEqualTo(1);
    http.perform(get(ROUTE + "/" + org).with(as(learnerUser))).andExpect(status().isNotFound());
  }

  @Test
  void anAdminRemovesOthersButNonAdminsCannot() throws Exception {
    UUID org = createSchool();
    UUID teacher = invite(org, Map.of("membershipRole", "EDUCATOR", "userId", educator));
    respond(org, teacher, educator, "ACTIVE");
    UUID pupil = invite(org, Map.of("membershipRole", "LEARNER", "learnerId", learner));
    respond(org, pupil, learnerUser, "ACTIVE");
    http.perform(post(ROUTE + "/" + org + "/memberships/" + pupil + "/end").with(as(educator)))
        .andExpect(status().isNotFound());
    http.perform(post(ROUTE + "/" + org + "/memberships/" + teacher + "/end").with(as(admin)))
        .andExpect(jsonPath("$.endedReason").value("REMOVED"));
  }

  @Test
  void theLastActiveAdminCannotLeaveUntilAnotherAdminAccepts() throws Exception {
    UUID org = createSchool();
    UUID own = jdbc.queryForObject("SELECT membership_id FROM memberships WHERE user_id = ?",
        UUID.class, admin);
    http.perform(post(ROUTE + "/" + org + "/memberships/" + own + "/end").with(as(admin)))
        .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_ADMIN"));
    UUID second = invite(org, new HashMap<>(Map.of("membershipRole", "ORG_ADMIN",
        "userId", educator)));
    respond(org, second, educator, "ACTIVE");
    http.perform(post(ROUTE + "/" + org + "/memberships/" + own + "/end").with(as(admin)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.endedReason").value("MEMBER_LEFT"));
  }

  @Test
  void platformAccountMembershipLookupRequiresGlobalAdminAndUserView() throws Exception {
    UUID school = createSchool();
    UUID membership = invite(school, Map.of("membershipRole", "EDUCATOR", "userId", educator));
    UUID secondSchool = createSchool();
    UUID secondMembership = invite(secondSchool,
        Map.of("membershipRole", "EDUCATOR", "userId", educator));
    String route = ROUTE + "/memberships/by-user/" + educator;
    http.perform(get(route + "?page=1&size=1").with(as(outsider, "ROLE_SUPER_ADMIN", "USER:VIEW")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].membershipId").value(membership.toString()))
        .andExpect(jsonPath("$.content[0].organisationName").value("Hill School"))
        .andExpect(jsonPath("$.content[0].membershipRole").value("EDUCATOR"))
        .andExpect(jsonPath("$.content[0].status").value("INVITED"))
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.totalPages").value(2));
    http.perform(get(route + "?page=0&size=1").with(as(outsider, "ROLE_ADMIN", "USER:VIEW")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].membershipId").value(secondMembership.toString()));
    http.perform(get(route).with(as(outsider, "ROLE_ADMIN", "USER:VIEW")))
        .andExpect(status().isOk());
    http.perform(get(route + "?page=-1").with(as(outsider, "ROLE_ADMIN", "USER:VIEW")))
        .andExpect(status().isBadRequest());
    http.perform(get(route + "?size=101").with(as(outsider, "ROLE_ADMIN", "USER:VIEW")))
        .andExpect(status().isBadRequest());
    http.perform(get(route).with(as(admin))).andExpect(status().isForbidden());
    http.perform(get(route).with(as(outsider, "USER:VIEW")))
        .andExpect(status().isForbidden());
    http.perform(get(route).with(as(outsider, "ROLE_SUPER_ADMIN")))
        .andExpect(status().isForbidden());

    String secret = "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL";
    NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(
        new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512")));
    String token = encoder.encode(JwtEncoderParameters.from(
        JwsHeader.with(MacAlgorithm.HS512).build(),
        JwtClaimsSet.builder().subject("platform-admin@example.test")
            .claim("userId", outsider.toString())
            .claim("authorities", List.of("USER:VIEW"))
            .claim("roles", List.of("SUPER_ADMIN"))
            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build()))
        .getTokenValue();
    http.perform(get(route).header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(2));
    String scopedOnlyToken = encoder.encode(JwtEncoderParameters.from(
        JwsHeader.with(MacAlgorithm.HS512).build(),
        JwtClaimsSet.builder().subject("school-admin@example.test")
            .claim("userId", admin.toString())
            .claim("authorities", List.of("USER:VIEW"))
            .claim("roles", List.of("ORG_ADMIN"))
            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build()))
        .getTokenValue();
    http.perform(get(route).header("Authorization", "Bearer " + scopedOnlyToken))
        .andExpect(status().isForbidden());
    http.perform(get(route)).andExpect(status().isUnauthorized());
  }
}
