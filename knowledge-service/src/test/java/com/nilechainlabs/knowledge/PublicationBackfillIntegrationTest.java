package com.nilechainlabs.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** The explicit recovery path that gives already-published concepts their publication fact. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.seed-demo-data=false",
    "spring.kafka.listener.auto-startup=false", "app.outbox.scheduling-enabled=false",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-KNOWLEDGE-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class PublicationBackfillIntegrationTest {
  private static final String SECRET =
      "TEST-ONLY-KNOWLEDGE-SECRET-NEVER-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKLMNOP";
  private static final String ROUTE = "/api/v1/curriculum/admin/backfill-publication-facts";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  private UUID subjectId;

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

  private UUID concept(String name, String status) {
    UUID id = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO concepts (id, subject_id, name, description, status, created_at, updated_at)
        VALUES (?, ?, ?, 'seeded', ?, now(), now())
        """, id, subjectId, name, status);
    return id;
  }

  private int emitted(String token) throws Exception {
    return mvc.perform(post(ROUTE).header("Authorization", token)).andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString().transform(body -> {
          try {
            return mapper.readTree(body).get("emitted").asInt();
          } catch (Exception failure) {
            throw new IllegalStateException(failure);
          }
        });
  }

  @Test
  void onlyAnExplicitBackfillAuthorityMayRunIt() throws Exception {
    mvc.perform(post(ROUTE)).andExpect(status().isUnauthorized());
    for (String authority : List.of("CURRICULUM:CREATE", "LIBRARY:CREATE", "SYSTEM_CONFIG:VIEW")) {
      mvc.perform(post(ROUTE).header("Authorization", token(List.of(authority))))
          .andExpect(status().isForbidden());
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events", Integer.class)).isZero();
  }

  @Test
  void publishedConceptsWithoutAFactGetExactlyOneAndDraftsGetNone() throws Exception {
    UUID seeded = concept("Linear equations", "PUBLISHED");
    UUID draft = concept("Work in progress", "DRAFT");
    String token = token(List.of("CURRICULUM:BACKFILL"));

    assertThat(emitted(token)).isEqualTo(1);

    assertThat(jdbc.queryForList(
        "SELECT partition_key FROM outbox_events WHERE event_type = 'ConceptPublished'",
        String.class)).containsExactly(seeded.toString());
    JsonNode envelope = mapper.readTree(jdbc.queryForObject(
        "SELECT envelope::text FROM outbox_events", String.class));
    assertThat(envelope.get("producer").asText()).isEqualTo("knowledge-service");
    assertThat(envelope.get("aggregateId").asText()).isEqualTo(seeded.toString());
    assertThat(envelope.get("payload").get("subjectId").asText()).isEqualTo(subjectId.toString());
    assertThat(envelope.get("payload").get("version").asInt()).isEqualTo(1);
    assertThat(envelope.get("payload").get("status").asText()).isEqualTo("PUBLISHED");
    assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE partition_key = ?",
        Integer.class, draft.toString())).isZero();
  }

  @Test
  void runningItAgainEmitsNothingAndAConceptPublishedNormallyIsNeverDuplicated() throws Exception {
    String author = token(List.of("CURRICULUM:CREATE"));
    String created = mvc.perform(post("/api/v1/curriculum/concepts").header("Authorization", author)
        .contentType("application/json")
        .content("{\"subjectId\":\"" + subjectId + "\",\"name\":\"Fractions\"}"))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT"))
        .andReturn().getResponse().getContentAsString();
    String normal = mapper.readTree(created).get("id").asText();
    mvc.perform(post("/api/v1/curriculum/concepts/" + normal + "/publish")
        .header("Authorization", author)).andExpect(status().isOk());
    concept("Seeded one", "PUBLISHED");
    concept("Seeded two", "PUBLISHED");
    String backfill = token(List.of("CURRICULUM:BACKFILL"));

    assertThat(emitted(backfill)).isEqualTo(2);
    assertThat(emitted(backfill)).isZero();
    assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE event_type = "
        + "'ConceptPublished'", Integer.class)).isEqualTo(3);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE partition_key = ?",
        Integer.class, normal)).isEqualTo(1);
  }

  private String token(List<String> authorities) throws Exception {
    var claims = new JWTClaimsSet.Builder().subject("test-operator")
        .claim("userId", UUID.randomUUID().toString())
        .claim("authorities", authorities).claim("roles", List.of())
        .issueTime(new Date()).expirationTime(Date.from(Instant.now().plusSeconds(300)))
        .jwtID(UUID.randomUUID().toString()).build();
    var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS512), claims);
    jwt.sign(new MACSigner(SECRET.getBytes(StandardCharsets.UTF_8)));
    return "Bearer " + jwt.serialize();
  }
}
