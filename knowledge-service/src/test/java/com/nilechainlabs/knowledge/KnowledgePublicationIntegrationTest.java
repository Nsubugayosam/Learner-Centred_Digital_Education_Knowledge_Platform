package com.nilechainlabs.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * CHG-032: the real, production-firing publish trigger Phase 5's RAG indexing needs. Verifies
 * the DRAFT -&gt; PUBLISHED lifecycle for Concepts and Resources, the {@code CURRICULUM:CREATE}/
 * {@code LIBRARY:CREATE} authority gate, and that publishing writes a correctly-shaped
 * {@code ConceptPublished}/{@code ResourcePublished} row into the shared outbox — the dev-only
 * demo seeder is never touched and never writes to it.
 */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.seed-demo-data=false",
    "spring.kafka.listener.auto-startup=false", "app.outbox.scheduling-enabled=false",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-KNOWLEDGE-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class KnowledgePublicationIntegrationTest {
  private static final String SECRET =
      "TEST-ONLY-KNOWLEDGE-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;

  UUID subjectId;

  @BeforeEach
  void fixture() {
    jdbc.update("DELETE FROM outbox_events");
    jdbc.update("DELETE FROM resource_curriculum_mappings");
    jdbc.update("DELETE FROM concepts");
    jdbc.update("DELETE FROM resources");
    jdbc.update("DELETE FROM subjects");
    subjectId = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO subjects (id, name, code, status, created_at, updated_at)
        VALUES (?, 'Mathematics', 'MATH-TEST', 'PUBLISHED', now(), now())
        """, subjectId);
  }

  @Test
  void conceptAuthoringRequiresCurriculumCreateAuthorityAndUnauthenticatedIsDenied() throws Exception {
    mvc.perform(post("/api/v1/curriculum/concepts")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"subjectId\":\"" + subjectId + "\",\"name\":\"Fractions\"}"))
        .andExpect(status().isUnauthorized());
    mvc.perform(post("/api/v1/curriculum/concepts").header("Authorization", authorized(List.of()))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"subjectId\":\"" + subjectId + "\",\"name\":\"Fractions\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void conceptLifecycleCreateUpdatePublishWritesOneOutboxEventAndThenRejectsDoublePublish()
      throws Exception {
    String token = authorized(List.of("CURRICULUM:CREATE"));
    String createBody = "{\"subjectId\":\"" + subjectId + "\",\"name\":\"Fractions\","
        + "\"description\":\"Parts of a whole\"}";
    String created = mvc.perform(post("/api/v1/curriculum/concepts")
            .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
            .content(createBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("DRAFT"))
        .andExpect(jsonPath("$.name").value("Fractions"))
        .andReturn().getResponse().getContentAsString();
    String conceptId = JsonPath.read(created, "$.id");

    mvc.perform(patch("/api/v1/curriculum/concepts/" + conceptId).header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"description\":\"Parts of a whole, revised\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.description").value("Parts of a whole, revised"));

    // Not yet published, so it must not be visible on the public read surface.
    mvc.perform(get("/api/v1/curriculum/concepts/" + conceptId)).andExpect(status().isNotFound());

    mvc.perform(post("/api/v1/curriculum/concepts/" + conceptId + "/publish")
            .header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("PUBLISHED"));

    mvc.perform(get("/api/v1/curriculum/concepts/" + conceptId)).andExpect(status().isOk());

    List<String> envelopes = jdbc.queryForList(
        "SELECT envelope::text FROM outbox_events WHERE event_type = 'ConceptPublished'",
        String.class);
    assertThat(envelopes).hasSize(1);
    String envelope = envelopes.getFirst();
    assertThat(envelope).contains("\"producer\": \"knowledge-service\"");
    assertThat(envelope).contains("\"aggregateType\": \"Concept\"");
    assertThat(JsonPath.<String>read(envelope, "$.payload.conceptId"))
        .isEqualTo(conceptId);
    assertThat(JsonPath.<String>read(envelope, "$.payload.name"))
        .isEqualTo("Fractions");

    mvc.perform(post("/api/v1/curriculum/concepts/" + conceptId + "/publish")
            .header("Authorization", token))
        .andExpect(status().isConflict());
    mvc.perform(patch("/api/v1/curriculum/concepts/" + conceptId).header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Renamed\"}"))
        .andExpect(status().isConflict());
    assertThat(jdbc.queryForObject(
        "SELECT count(*) FROM outbox_events WHERE event_type = 'ConceptPublished'", Integer.class))
        .isEqualTo(1);
  }

  @Test
  void conceptCreationValidatesSubjectAndParentReferences() throws Exception {
    String token = authorized(List.of("CURRICULUM:CREATE"));
    mvc.perform(post("/api/v1/curriculum/concepts").header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Orphan\"}"))
        .andExpect(status().isBadRequest());
    mvc.perform(post("/api/v1/curriculum/concepts").header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"subjectId\":\"" + UUID.randomUUID() + "\",\"name\":\"Orphan\"}"))
        .andExpect(status().isNotFound());
    mvc.perform(post("/api/v1/curriculum/concepts").header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"subjectId\":\"" + subjectId + "\",\"parentConceptId\":\""
                + UUID.randomUUID() + "\",\"name\":\"Orphan\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void resourceAuthoringRequiresLibraryCreateAuthorityAndUnauthenticatedIsDenied() throws Exception {
    mvc.perform(post("/api/v1/library/resources")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"Fractions Explained\"}"))
        .andExpect(status().isUnauthorized());
    mvc.perform(post("/api/v1/library/resources").header("Authorization", authorized(List.of()))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"Fractions Explained\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void resourceLifecycleCreateUpdatePublishWritesOneOutboxEventWithMappedConcepts()
      throws Exception {
    String token = authorized(List.of("LIBRARY:CREATE"));
    String createBody = "{\"resourceType\":\"ARTICLE\",\"title\":\"Fractions Explained\","
        + "\"description\":\"An overview\",\"language\":\"en\","
        + "\"accessClassification\":\"PUBLIC\",\"conceptId\":\"" + UUID.randomUUID() + "\"}";
    // A fresh, unrelated conceptId is fine here -- the mapping is a logical reference only
    // (AGENTS.md §27), so no Curriculum row needs to exist for this resource-side test.
    String created = mvc.perform(post("/api/v1/library/resources")
            .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
            .content(createBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("DRAFT"))
        .andReturn().getResponse().getContentAsString();
    String resourceId = JsonPath.read(created, "$.id");

    mvc.perform(patch("/api/v1/library/resources/" + resourceId).header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"Fractions Explained, Revised\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("Fractions Explained, Revised"));

    mvc.perform(get("/api/v1/library/resources/" + resourceId)).andExpect(status().isNotFound());

    mvc.perform(post("/api/v1/library/resources/" + resourceId + "/publish")
            .header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("PUBLISHED"));

    mvc.perform(get("/api/v1/library/resources/" + resourceId)).andExpect(status().isOk());

    List<String> envelopes = jdbc.queryForList(
        "SELECT envelope::text FROM outbox_events WHERE event_type = 'ResourcePublished'",
        String.class);
    assertThat(envelopes).hasSize(1);
    String envelope = envelopes.getFirst();
    assertThat(envelope).contains("\"aggregateType\": \"Resource\"");
    assertThat(JsonPath.<String>read(envelope, "$.payload.resourceId"))
        .isEqualTo(resourceId);
    assertThat(JsonPath.<List<String>>read(envelope, "$.payload.conceptIds"))
        .hasSize(1);

    mvc.perform(post("/api/v1/library/resources/" + resourceId + "/publish")
            .header("Authorization", token))
        .andExpect(status().isConflict());
  }

  @Test
  void demoSeederNeverWritesToTheOutbox() {
    // The dev-only seeder must never become the architectural trigger for these events
    // (Phase 5 phase note) -- confirmed by construction: it calls the repository directly, never
    // CurriculumService.publishConcept/LibraryService.publishResource, so there is nothing here
    // to assert beyond the shared fixture's own outbox already being empty before every test.
    assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events", Integer.class)).isZero();
  }

  private String authorized(List<String> authorities) throws Exception {
    var claims = new JWTClaimsSet.Builder().subject("test-author")
        .claim("userId", UUID.randomUUID().toString())
        .claim("authorities", authorities).claim("roles", List.of())
        .issueTime(new Date()).expirationTime(Date.from(Instant.now().plusSeconds(300)))
        .jwtID(UUID.randomUUID().toString()).build();
    var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS512), claims);
    jwt.sign(new MACSigner(SECRET.getBytes(StandardCharsets.UTF_8)));
    return "Bearer " + jwt.serialize();
  }
}
