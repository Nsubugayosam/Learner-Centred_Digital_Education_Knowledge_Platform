package com.nilechainlabs.laboratory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.laboratory.ai.ExperimentExplanations;
import com.nilechainlabs.laboratory.ai.ExperimentExplanations.Explanation;
import com.nilechainlabs.laboratory.kafka.LaboratoryEventWriter;
import com.nilechainlabs.laboratory.kafka.OutboxPublisher;
import com.nilechainlabs.laboratory.service.LearnerProjectionService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * AGENTS.md 18, 22-23. Each test publishes only a throwaway experiment in this disposable database;
 * the seeded titration stays a DRAFT, which is itself asserted.
 */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false",
    "spring.kafka.listener.auto-startup=false", "management.tracing.enabled=false",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@AutoConfigureMockMvc
@EmbeddedKafka(kraft = true, partitions = 3, topics = LaboratoryEventWriter.TOPIC,
    brokerProperties = {"offsets.topic.num.partitions=3"},
    bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@Testcontainers
@DirtiesContext
class LaboratoryIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("laboratory-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url",
        () -> postgres.getJdbcUrl() + "&currentSchema=laboratory_schema");
    registry.add("spring.datasource.username", () -> "laboratory_test");
    registry.add("spring.datasource.password", () -> "test-only-laboratory-password");
  }

  private static final String ROUTE = "/api/v1/laboratory";
  private static final String SEEDED_VERSION = "60000000-0000-0000-0000-000000000101";
  private static final String SEEDED_EXPERIMENT = "60000000-0000-0000-0000-000000000001";
  private static final String FLAME_VERSION = "60000000-0000-0000-0000-000000000102";
  @Autowired MockMvc http;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired LearnerProjectionService projections;
  @Autowired OutboxPublisher publisher;
  @Autowired EmbeddedKafkaBroker broker;
  @MockitoBean ExperimentExplanations explanations;
  private UUID learnerUser;
  private UUID learner;
  private UUID reviewer;
  private UUID experiment;
  private UUID version;

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM outbox_events");
    learnerUser = UUID.randomUUID();
    learner = UUID.randomUUID();
    reviewer = UUID.randomUUID();
    projections.project(learnerUser, learner);
    experiment = UUID.randomUUID();
    version = UUID.randomUUID();
    jdbc.update("INSERT INTO experiments (experiment_id, title, subject) VALUES (?, ?, 'CHEMISTRY')",
        experiment, "Test " + experiment);
    jdbc.update("""
        INSERT INTO experiment_versions (version_id, experiment_id, version_number, model_key,
          model_version, objective, safety_note, procedure, parameters, concept_ids)
        SELECT ?, ?, 1, model_key, model_version, objective, safety_note, procedure, parameters,
          concept_ids
        FROM experiment_versions WHERE version_id = ?::uuid
        """, version, experiment, SEEDED_VERSION);
  }

  private RequestPostProcessor as(UUID user, String... authorities) {
    List<GrantedAuthority> granted = Arrays.stream(authorities)
        .map(name -> (GrantedAuthority) new SimpleGrantedAuthority(name)).toList();
    return jwt().jwt(token -> token.claim("userId", user.toString())).authorities(granted);
  }

  private ResultActions send(String path, RequestPostProcessor who, Object body) throws Exception {
    return http.perform(post(ROUTE + path).with(who).contentType("application/json")
        .content(mapper.writeValueAsString(body)));
  }

  private ResultActions step(String to, String... authorities) throws Exception {
    return send("/governance/versions/" + version + "/transitions", as(reviewer, authorities),
        Map.of("toStatus", to, "notes", "Reviewed for " + to));
  }

  private void publish() throws Exception {
    for (String to : List.of("REVIEW", "SCIENTIFICALLY_VALIDATED", "EDUCATIONALLY_VALIDATED",
        "APPROVED")) {
      step(to, "LABORATORY:REVIEW").andExpect(status().isOk());
    }
    step("PUBLISHED", "LABORATORY:REVIEW", "LABORATORY:PUBLISH").andExpect(status().isOk());
  }

  private String startLearnerAttempt() throws Exception {
    return mapper.readTree(http.perform(post(ROUTE + "/experiments/" + experiment + "/attempts")
        .with(as(learnerUser))).andExpect(status().isCreated()).andReturn().getResponse()
        .getContentAsString()).get("attemptId").asText();
  }

  private ResultActions act(String attempt, Object body) throws Exception {
    return send("/attempts/" + attempt + "/actions", as(learnerUser), body);
  }

  private int events(String type) {
    return jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE event_type = ?",
        Integer.class, type);
  }

  @Test
  void theSeededExperimentIsADraftThatNoLearnerCanReach() throws Exception {
    assertThat(jdbc.queryForObject("SELECT status FROM experiment_versions WHERE version_id = "
        + "?::uuid", String.class, SEEDED_VERSION)).isEqualTo("DRAFT");
    http.perform(get(ROUTE + "/experiments/" + SEEDED_EXPERIMENT).with(as(learnerUser)))
        .andExpect(status().isNotFound());
    http.perform(post(ROUTE + "/experiments/" + SEEDED_EXPERIMENT + "/attempts")
        .with(as(learnerUser))).andExpect(status().isNotFound());
  }

  @Test
  void governanceCannotBeSkippedAndEveryStepIsRecorded() throws Exception {
    step("PUBLISHED", "LABORATORY:REVIEW", "LABORATORY:PUBLISH").andExpect(status().isConflict());
    step("SCIENTIFICALLY_VALIDATED", "LABORATORY:REVIEW").andExpect(status().isConflict());
    step("REVIEW").andExpect(status().isForbidden());
    send("/governance/versions/" + version + "/transitions", as(reviewer, "LABORATORY:REVIEW"),
        Map.of("toStatus", "REVIEW", "notes", " ")).andExpect(status().isBadRequest());
    for (String to : List.of("REVIEW", "SCIENTIFICALLY_VALIDATED", "EDUCATIONALLY_VALIDATED",
        "APPROVED")) {
      step(to, "LABORATORY:REVIEW").andExpect(status().isOk());
    }
    step("PUBLISHED", "LABORATORY:REVIEW").andExpect(status().isForbidden());
    assertThat(events("ExperimentPublished")).isZero();
    step("PUBLISHED", "LABORATORY:REVIEW", "LABORATORY:PUBLISH").andExpect(status().isOk())
        .andExpect(jsonPath("$.decisions.length()").value(5))
        .andExpect(jsonPath("$.decisions[4].decidedByUserId").value(reviewer.toString()));
    assertThat(events("ExperimentPublished")).isEqualTo(1);
    http.perform(get(ROUTE + "/experiments/" + experiment).with(as(learnerUser)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
    step("DRAFT", "LABORATORY:REVIEW", "LABORATORY:PUBLISH").andExpect(status().isConflict());
  }

  @Test
  void aReviewerCanSendAVersionBackToDraft() throws Exception {
    step("REVIEW", "LABORATORY:REVIEW").andExpect(status().isOk());
    step("DRAFT", "LABORATORY:REVIEW").andExpect(status().isOk())
        .andExpect(jsonPath("$.version.status").value("DRAFT"));
  }

  @Test
  void aReviewerRunsAnUnpublishedVersionWithoutAnyLearnerEvent() throws Exception {
    http.perform(post(ROUTE + "/governance/versions/" + version + "/attempts")
        .with(as(learnerUser))).andExpect(status().isForbidden());
    String attempt = mapper.readTree(http.perform(post(ROUTE + "/governance/versions/" + version
        + "/attempts").with(as(reviewer, "LABORATORY:REVIEW"))).andExpect(status().isCreated())
        .andExpect(jsonPath("$.mode").value("REVIEW")).andReturn().getResponse()
        .getContentAsString()).get("attemptId").asText();
    RequestPostProcessor who = as(reviewer, "LABORATORY:REVIEW");
    send("/attempts/" + attempt + "/actions", who, Map.of("actionType", "ADD_INDICATOR"))
        .andExpect(status().isOk());
    send("/attempts/" + attempt + "/actions", who, Map.of("actionType", "ADD_TITRANT",
        "parameters", Map.of("volumeMl", 25.05))).andExpect(status().isOk());
    send("/attempts/" + attempt + "/measurements", who, Map.of("quantity", "TITRE", "value", 25.05,
        "unit", "mL")).andExpect(status().isOk());
    send("/attempts/" + attempt + "/observations", who, Map.of("text", "It turned pale pink."))
        .andExpect(status().isOk());
    send("/attempts/" + attempt + "/complete", who, Map.of("conclusion", "About 0.10 M."))
        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("SELECT count(*) FROM practical_evidence WHERE attempt_id = "
        + "?::uuid", Integer.class, attempt))
        .isZero();
  }

  @Test
  void aLearnerCompletesTheExperimentAndOnlyTheModelDecidesOutcomes() throws Exception {
    publish();
    String attempt = startLearnerAttempt();
    assertThat(startLearnerAttempt()).isEqualTo(attempt);
    assertThat(events("ExperimentStarted")).isEqualTo(1);
    send("/attempts/" + attempt + "/complete", as(learnerUser), Map.of("conclusion", "Too soon"))
        .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_COMPLETE"));
    act(attempt, Map.of("actionType", "ADD_INDICATOR")).andExpect(status().isOk());
    act(attempt, Map.of("actionType", "ADD_TITRANT", "parameters", Map.of("volumeMl", 0.01)))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("ACTION_REJECTED"));
    // A client cannot set the outcome: extra fields never reach the model's state.
    JsonNode after = mapper.readTree(act(attempt, Map.of("actionType", "ADD_TITRANT",
        "parameters", Map.of("volumeMl", 24.00, "colour", "PINK", "phMeterReading", 14)))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    assertThat(after.path("observed").path("colour").asText()).isEqualTo("COLOURLESS");
    assertThat(after.path("observed").path("phMeterReading").asDouble()).isLessThan(7);
    assertThat(after.toString()).doesNotContain("acidConcentration");
    assertThat(after.path("procedure").size()).isEqualTo(5);
    assertThat(after.path("safetyNote").asText()).contains("eye protection");
    act(attempt, Map.of("actionType", "ADD_TITRANT", "parameters", Map.of("volumeMl", 1.05)))
        .andExpect(jsonPath("$.observed.colour").value("PALE_PINK"))
        .andExpect(jsonPath("$.observed.buretteReadingMl").value(25.05));
    // The learner's reading is stored as given, beside what the instrument really showed.
    send("/attempts/" + attempt + "/measurements", as(learnerUser), Map.of("quantity", "TITRE",
        "value", 25.1, "unit", "mL")).andExpect(status().isOk());
    assertThat(jdbc.queryForObject("SELECT instrument_value FROM measurements WHERE attempt_id = "
        + "?::uuid", java.math.BigDecimal.class, attempt)).isEqualByComparingTo("25.05");
    send("/attempts/" + attempt + "/observations", as(learnerUser),
        Map.of("text", "private learner note")).andExpect(status().isOk());
    send("/attempts/" + attempt + "/complete", as(learnerUser),
        Map.of("conclusion", "private learner conclusion")).andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("COMPLETED"));
    act(attempt, Map.of("actionType", "ADD_INDICATOR")).andExpect(status().isConflict());
    String event = jdbc.queryForObject("SELECT envelope::text FROM outbox_events WHERE "
        + "event_type = 'ExperimentCompleted'", String.class);
    assertThat(event).contains(attempt, version.toString(), learner.toString())
        .doesNotContain("private learner");
    // Evidence is written with the completion, keeps its provenance and claims nothing more.
    String evidence = jdbc.queryForObject("SELECT envelope::text FROM outbox_events WHERE "
        + "event_type = 'ExperimentEvidenceRecorded'", String.class);
    assertThat(evidence).contains(attempt, version.toString(), learner.toString(),
        "laboratory-service", "strong-acid-strong-base-titration")
        .doesNotContain("private learner", "25.1", "25.05", "score", "mastery");
    assertThat(jdbc.queryForObject("SELECT count(*) FROM practical_evidence WHERE attempt_id = "
        + "?::uuid AND learner_id = ? AND measurements_recorded = 1 AND observations_recorded = 1",
        Integer.class, attempt, learner)).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM attempt_actions WHERE attempt_id = "
        + "?::uuid", Integer.class, attempt)).isEqualTo(3);
  }

  // A qualitative experiment runs on the same framework, with no reading and no hidden ion leaked.
  @Test
  void theDraftFlameTestRunsOnTheSameFrameworkAndNeverRevealsASample() throws Exception {
    assertThat(jdbc.queryForObject("SELECT status FROM experiment_versions WHERE version_id = "
        + "?::uuid", String.class, FLAME_VERSION)).isEqualTo("DRAFT");
    RequestPostProcessor who = as(reviewer, "LABORATORY:REVIEW");
    String body = http.perform(post(ROUTE + "/governance/versions/" + FLAME_VERSION + "/attempts")
        .with(who)).andExpect(status().isCreated())
        .andExpect(jsonPath("$.title").value("Identify metal ions with a flame test"))
        .andExpect(jsonPath("$.readings.length()").value(0))
        .andExpect(jsonPath("$.procedure.length()").value(5))
        .andReturn().getResponse().getContentAsString();
    String attempt = mapper.readTree(body).get("attemptId").asText();
    send("/attempts/" + attempt + "/measurements", who, Map.of("quantity", "TITRE", "value", 25,
        "unit", "mL")).andExpect(status().isBadRequest());
    for (String sample : List.of("A", "B", "C", "D")) {
      send("/attempts/" + attempt + "/actions", who, Map.of("actionType", "CLEAN_LOOP"))
          .andExpect(status().isOk());
      body = send("/attempts/" + attempt + "/actions", who, Map.of("actionType", "TEST_SAMPLE",
          "parameters", Map.of("sample", sample))).andExpect(status().isOk())
          .andReturn().getResponse().getContentAsString();
      assertThat(body).doesNotContain("POTASSIUM", "COPPER", "SODIUM", "CALCIUM", "cation");
    }
    send("/attempts/" + attempt + "/observations", who, Map.of("text", "Four colours."))
        .andExpect(status().isOk()).andExpect(jsonPath("$.remaining.length()").value(0));
    send("/attempts/" + attempt + "/complete", who, Map.of("conclusion", "A is potassium."))
        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events", Integer.class)).isZero();
  }

    // Every migration leaves every seeded experiment a draft: nothing is ever published by a script.
  @Test
  void noMigrationPublishesAnExperiment() {
    assertThat(jdbc.queryForList("SELECT status FROM experiment_versions WHERE version_id IN ("
        + "?::uuid, ?::uuid, ?::uuid)", String.class, SEEDED_VERSION, FLAME_VERSION,
        "60000000-0000-0000-0000-000000000103")).containsExactly("DRAFT", "DRAFT", "DRAFT");
    assertThat(jdbc.queryForList("SELECT concept_ids[1]::text FROM experiment_versions "
        + "WHERE version_id IN (?::uuid, ?::uuid, ?::uuid) ORDER BY version_id", String.class,
        SEEDED_VERSION, FLAME_VERSION, "60000000-0000-0000-0000-000000000103"))
        .containsExactly("30000000-0000-0000-0000-000000000102",
            "30000000-0000-0000-0000-000000000103",
            "30000000-0000-0000-0000-000000000104");
  }

  // LAB-SR-005, LAB-SR-008, LAB-SR-042/043/044, LAB-SR-048, LAB-SR-049 (CHG-071).
  @Test
  void catalogueFiltersNotebookPrivacyRepeatAttemptsAndAttemptHistoryWork() throws Exception {
    String firstAttempt = attemptReadyToComplete();
    String titrationConcept = "30000000-0000-0000-0000-000000000102";
    http.perform(get(ROUTE + "/experiments").param("subject", "chemistry")
        .param("conceptId", titrationConcept).param("q", experiment.toString())
        .with(as(learnerUser)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].experimentId").value(experiment.toString()))
        .andExpect(jsonPath("$[0].conceptIds[0]").value(titrationConcept));
    http.perform(get(ROUTE + "/experiments").param("subject", "physics").with(as(learnerUser)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    http.perform(get(ROUTE + "/experiments")
        .param("conceptId", "30000000-0000-0000-0000-000000000103").with(as(learnerUser)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

    send("/attempts/" + firstAttempt + "/notebook", as(learnerUser), Map.of("analysis", " ",
        "reflection", " ")).andExpect(status().isBadRequest());
    send("/attempts/" + firstAttempt + "/notebook", as(learnerUser),
        Map.of("analysis", "private notebook calculation 0.100 M",
            "reflection", "private learner reflection on end point"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.analysis").value("private notebook calculation 0.100 M"))
        .andExpect(jsonPath("$.reflection").value("private learner reflection on end point"));

    given(explanations.explain(any(), any(), any()))
        .willReturn(new Explanation("An answer.", "GROUNDED"));
    send("/attempts/" + firstAttempt + "/explain", as(learnerUser),
        Map.of("question", "why did it turn pink?")).andExpect(status().isOk());
    @SuppressWarnings("unchecked")
    ArgumentCaptor<Map<String, Object>> context = ArgumentCaptor.forClass(Map.class);
    verify(explanations).explain(eq("why did it turn pink?"), context.capture(), any());
    assertThat(context.getValue().toString()).doesNotContain("private notebook",
        "private learner reflection");

    send("/attempts/" + firstAttempt + "/complete", as(learnerUser),
        Map.of("conclusion", "About 0.10 M")).andExpect(status().isOk())
        .andExpect(jsonPath("$.analysis").value("private notebook calculation 0.100 M"))
        .andExpect(jsonPath("$.reflection").value("private learner reflection on end point"));
    send("/attempts/" + firstAttempt + "/notebook", as(learnerUser),
        Map.of("analysis", "too late")).andExpect(status().isConflict());

    for (String payload : jdbc.queryForList("SELECT envelope::text FROM outbox_events",
        String.class)) {
      assertThat(payload).doesNotContain("private notebook", "private learner reflection");
    }
    String evidence = jdbc.queryForObject("SELECT envelope::text FROM outbox_events WHERE "
        + "event_type = 'ExperimentEvidenceRecorded'", String.class);
    assertThat(evidence).contains(titrationConcept);

    // LAB-SR-048: once the first attempt is COMPLETED, starting again creates a fresh attempt.
    String secondAttempt = startLearnerAttempt();
    assertThat(secondAttempt).isNotEqualTo(firstAttempt);

    // LAB-SR-049: history lists only the caller's own LEARNER attempts, newest first.
    http.perform(post(ROUTE + "/governance/versions/" + version + "/attempts")
        .with(as(reviewer, "LABORATORY:REVIEW"))).andExpect(status().isCreated());
    http.perform(get(ROUTE + "/attempts").with(as(learnerUser)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].attemptId").value(secondAttempt))
        .andExpect(jsonPath("$[0].status").value("STARTED"))
        .andExpect(jsonPath("$[1].attemptId").value(firstAttempt))
        .andExpect(jsonPath("$[1].status").value("COMPLETED"))
        .andExpect(jsonPath("$[1].measurementsRecorded").value(1))
        .andExpect(jsonPath("$[1].observationsRecorded").value(1));
    http.perform(get(ROUTE + "/attempts").with(as(reviewer, "LABORATORY:REVIEW")))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  }

  // ADR 0008 and LAB-SR-058: the AI explains what the model produced and can change nothing.
  @Test
  void theAiExplainsTheOutcomeAndNeverSeesHiddenScientificTruth() throws Exception {
    String attempt = attemptReadyToComplete();
    given(explanations.explain(any(), any(), any()))
        .willReturn(new Explanation("The acid was used up, so the indicator turned pink.",
            "GROUNDED"));

    send("/attempts/" + attempt + "/explain", as(learnerUser),
        Map.of("question", "why did it turn pink?")).andExpect(status().isOk())
        .andExpect(jsonPath("$.groundingStatus").value("GROUNDED"))
        .andExpect(jsonPath("$.response").value(
            "The acid was used up, so the indicator turned pink."));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<Map<String, Object>> context = ArgumentCaptor.forClass(Map.class);
    verify(explanations).explain(eq("why did it turn pink?"), context.capture(), any());
    String sent = context.getValue().toString();
    assertThat(sent).contains("strong-acid-strong-base-titration", "PALE_PINK", "phMeterReading")
        .doesNotContain("acidConcentration", "baseAddedHundredths");
    // Without these it cannot do the learner's calculation, whatever the prompt says.
    assertThat(sent).doesNotContain("buretteReadingMl", "acidVolumeMl", "baseConcentrationM",
        "TITRE", "25.05");
    // Explaining writes nothing and tells no one.
    assertThat(jdbc.queryForObject("SELECT status FROM experiment_attempts WHERE attempt_id = "
        + "?::uuid", String.class, attempt)).isEqualTo("STARTED");
    assertThat(events("ExperimentCompleted")).isZero();
  }

  // A model call can take tens of seconds; holding a pooled connection across it would let a few
  // concurrent questions stall the whole service.
  @Test
  void noTransactionIsHeldWhileWaitingForTheModel() throws Exception {
    String attempt = attemptReadyToComplete();
    AtomicBoolean inTransaction = new AtomicBoolean(true);
    given(explanations.explain(any(), any(), any())).willAnswer(call -> {
      inTransaction.set(TransactionSynchronizationManager.isActualTransactionActive());
      return new Explanation("An answer.", "GROUNDED");
    });
    send("/attempts/" + attempt + "/explain", as(learnerUser), Map.of("question", "what happened?"))
        .andExpect(status().isOk());
    assertThat(inTransaction).isFalse();
  }

  // LAB-SR-060: an AI outage must not touch simulation, measurement, observation or completion.
  @Test
  void anAiOutageDegradesAndTheExperimentStillFinishes() throws Exception {
    String attempt = attemptReadyToComplete();
    given(explanations.explain(any(), any(), any()))
        .willReturn(new Explanation("An explanation is not available right now. Your experiment, "
            + "readings and notes are unaffected.", "INSUFFICIENT_CONTEXT"));

    send("/attempts/" + attempt + "/explain", as(learnerUser), Map.of("question", "what happened?"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.groundingStatus").value("INSUFFICIENT_CONTEXT"))
        .andExpect(jsonPath("$.response").value(org.hamcrest.Matchers.containsString("unaffected")));
    send("/attempts/" + attempt + "/complete", as(learnerUser), Map.of("conclusion", "About 0.1 M"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
  }

  @Test
  void anotherLearnerCannotAskAboutSomeoneElsesAttemptAndAnEmptyQuestionIsRefused()
      throws Exception {
    String attempt = attemptReadyToComplete();
    send("/attempts/" + attempt + "/explain", as(UUID.randomUUID()),
        Map.of("question", "what happened?")).andExpect(status().isNotFound());
    send("/attempts/" + attempt + "/explain", as(learnerUser), Map.of("question", "  "))
        .andExpect(status().isBadRequest());
    send("/attempts/" + attempt + "/explain", as(learnerUser),
        Map.of("question", "x".repeat(501))).andExpect(status().isBadRequest());
    verify(explanations, never()).explain(any(), any(), any());
  }

  private String attemptReadyToComplete() throws Exception {
    publish();
    String attempt = startLearnerAttempt();
    act(attempt, Map.of("actionType", "ADD_INDICATOR")).andExpect(status().isOk());
    act(attempt, Map.of("actionType", "ADD_TITRANT", "parameters", Map.of("volumeMl", 25.05)))
        .andExpect(status().isOk());
    send("/attempts/" + attempt + "/measurements", as(learnerUser), Map.of("quantity", "TITRE",
        "value", 25.05, "unit", "mL")).andExpect(status().isOk());
    send("/attempts/" + attempt + "/observations", as(learnerUser), Map.of("text", "Pale pink."))
        .andExpect(status().isOk());
    return attempt;
  }

  // AGENTS.md 36 and 101: completion, its events and its evidence are one local transaction.
  @Test
  void aFailedEvidenceWriteUndoesTheWholeCompletion() throws Exception {
    String attempt = attemptReadyToComplete();
    jdbc.update("""
        INSERT INTO practical_evidence (evidence_id, attempt_id, learner_id, experiment_id,
          version_id, model_key, model_version, measurements_recorded, observations_recorded,
          occurred_at)
        VALUES (?, ?::uuid, ?, ?, ?, 'clash', 1, 0, 0, now())
        """, UUID.randomUUID(), attempt, learner, experiment, version);
    send("/attempts/" + attempt + "/complete", as(learnerUser), Map.of("conclusion", "About 0.1 M"))
        .andExpect(status().is5xxServerError());
    assertThat(jdbc.queryForObject("SELECT status FROM experiment_attempts WHERE attempt_id = "
        + "?::uuid", String.class, attempt)).isEqualTo("STARTED");
    assertThat(events("ExperimentCompleted")).isZero();
    assertThat(events("ExperimentEvidenceRecorded")).isZero();
  }

  // The first real delivery of these facts: outbox rows reach a broker, versioned and traceable.
  @Test
  void learnerFactsLeaveTheOutboxForARealBroker() throws Exception {
    String attempt = attemptReadyToComplete();
    send("/attempts/" + attempt + "/complete", as(learnerUser), Map.of("conclusion", "About 0.1 M"))
        .andExpect(status().isOk());
    int expected = 0;
    while (publisher.publishNext()) {
      expected++;
    }
    assertThat(expected).isEqualTo(4);
    assertThat(jdbc.queryForList("SELECT status FROM outbox_events", String.class))
        .containsOnly("PUBLISHED");
    Map<String, Object> props = KafkaTestUtils.consumerProps("lab-" + UUID.randomUUID(), "false",
        broker);
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    try (var consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
        new StringDeserializer()).createConsumer()) {
      broker.consumeFromAnEmbeddedTopic(consumer, LaboratoryEventWriter.TOPIC);
      List<ConsumerRecord<String, String>> own = new ArrayList<>();
      long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
      while (own.size() < expected && System.nanoTime() < deadline) {
        consumer.poll(Duration.ofMillis(500)).forEach(record -> {
          if (record.value().contains(version.toString())) {
            own.add(record);
          }
        });
      }
      assertThat(own.stream().map(record -> new String(record.headers().lastHeader("eventType")
          .value(), StandardCharsets.UTF_8))).containsExactlyInAnyOrder("ExperimentPublished",
          "ExperimentStarted", "ExperimentCompleted", "ExperimentEvidenceRecorded");
      for (ConsumerRecord<String, String> record : own) {
        JsonNode event = mapper.readTree(record.value());
        assertThat(event.path("eventVersion").asInt()).isEqualTo(1);
        assertThat(event.path("producer").asText()).isEqualTo("laboratory-service");
        boolean published = "ExperimentPublished".equals(event.path("eventType").asText());
        assertThat(event.path("actorUserId").asText()).isEqualTo(published ? reviewer.toString()
            : "");
      }
    }
  }

  @Test
  void anAttemptBelongsToItsOwnerAndKeepsItsExactVersions() throws Exception {
    publish();
    String attempt = startLearnerAttempt();
    UUID stranger = UUID.randomUUID();
    http.perform(get(ROUTE + "/attempts/" + attempt).with(as(stranger)))
        .andExpect(status().isNotFound());
    send("/attempts/" + attempt + "/actions", as(stranger), Map.of("actionType", "ADD_INDICATOR"))
        .andExpect(status().isNotFound());
    Map<String, Object> pinned = jdbc.queryForMap("SELECT version_id::text AS version, model_key, "
        + "model_version FROM experiment_attempts WHERE attempt_id = ?::uuid", attempt);
    assertThat(pinned.get("version")).isEqualTo(version.toString());
    assertThat(pinned.get("model_version")).isEqualTo(1);
  }

  @Test
  void theRoutesAreClosedByDefault() throws Exception {
    http.perform(get(ROUTE + "/experiments")).andExpect(status().isUnauthorized());
    http.perform(get(ROUTE + "/governance/versions").with(as(learnerUser)))
        .andExpect(status().isForbidden());
    http.perform(get(ROUTE + "/authoring").with(as(learnerUser))).andExpect(status().isForbidden());
    org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
        () -> jdbc.queryForList("SELECT * FROM other_domain.private_data"));
  }
}
