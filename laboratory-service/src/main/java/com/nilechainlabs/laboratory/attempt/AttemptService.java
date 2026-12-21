package com.nilechainlabs.laboratory.attempt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.nilechainlabs.laboratory.ai.ExperimentExplanations;
import com.nilechainlabs.laboratory.ai.ExperimentExplanations.Explanation;
import com.nilechainlabs.laboratory.experiment.ExperimentService;
import com.nilechainlabs.laboratory.experiment.ExperimentService.Runtime;
import com.nilechainlabs.laboratory.experiment.ExperimentService.Version;
import com.nilechainlabs.laboratory.kafka.LaboratoryEventWriter;
import com.nilechainlabs.laboratory.model.ScientificModel;
import com.nilechainlabs.laboratory.model.ScientificModel.Reading;
import com.nilechainlabs.laboratory.model.ScientificModel.RejectedAction;
import com.nilechainlabs.laboratory.service.CurrentLearner;
import com.nilechainlabs.laboratory.web.LaboratoryRequestException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Experiment attempts (simulation model sections 6, 54, 60): learner action, scientific model, new
 * state. The browser only ever asks; every outcome comes from the model version the attempt
 * started with. Completion records participation, not mastery (section 55). A REVIEW attempt lets
 * a reviewer run an unpublished version and never publishes an event or produces evidence.
 */
@Service
public class AttemptService {
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final CurrentLearner learners;
  private final ExperimentService experiments;
  private final LaboratoryEventWriter events;
  private final ExperimentExplanations explanations;
  private final Clock clock;
  private final Map<String, ScientificModel> models = new LinkedHashMap<>();

  /** Wires storage, identity, experiments, the outbox and every registered scientific model. */
  public AttemptService(JdbcTemplate jdbc, ObjectMapper mapper, CurrentLearner learners,
      ExperimentService experiments, LaboratoryEventWriter events,
      ExperimentExplanations explanations, Clock clock, List<ScientificModel> available) {
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.learners = learners;
    this.experiments = experiments;
    this.events = events;
    this.explanations = explanations;
    this.clock = clock;
    available.forEach(model -> models.put(model.key() + "@" + model.version(), model));
  }

  /** A learner's question about what just happened. */
  public record ExplainRequest(String question) {}

  /** A request to act on the apparatus. */
  public record ActionRequest(String actionType, JsonNode parameters) {}

  /** A reading the learner took. */
  public record MeasurementRequest(String quantity, BigDecimal value, String unit) {}

  /** What the learner noticed. */
  public record ObservationRequest(String text) {}

  /** LAB-SR-042/043/044: calculations/analysis and reflection in the practical notebook. */
  public record NotebookRequest(String analysis, String reflection) {}

  /** The learner's conclusion, with optional analysis and reflection. */
  public record CompleteRequest(String conclusion, String analysis, String reflection) {}

  /** A recorded reading. */
  public record Measurement(String quantity, BigDecimal value, String unit) {}

  /** A reading this experiment asks for. */
  public record ReadingView(String quantity, String unit, String label) {}

  /** LAB-SR-049: a learner's own attempt summary in their attempt history. */
  public record AttemptSummary(UUID attemptId, UUID experimentId, UUID versionId, String title,
      String subject, String status, Instant startedAt, Instant completedAt,
      int measurementsRecorded, int observationsRecorded) {}

  /** An attempt as the learner may see it: observable state, never hidden truth. */
  public record Attempt(UUID attemptId, UUID experimentId, UUID versionId, String modelKey,
      String title, String objective, String safetyNote, JsonNode procedure, List<UUID> conceptIds,
      String mode, String status, JsonNode observed, List<ReadingView> readings,
      List<String> remaining, List<Measurement> measurements, List<String> observations,
      String analysis, String reflection, String conclusion) {}

  /** A learner starts the published version; one open attempt per experiment is resumed. */
  @Transactional
  public Attempt startForLearner(UUID userId, UUID experimentId) {
    UUID learnerId = learners.learnerFor(userId);
    UUID versionId = experiments.publishedVersionId(experimentId);
    List<UUID> open = jdbc.queryForList("SELECT attempt_id FROM experiment_attempts "
        + "WHERE user_id = ? AND version_id = ? AND status = 'STARTED' AND mode = 'LEARNER'",
        UUID.class, userId, versionId);
    if (!open.isEmpty()) {
      return view(userId, open.getFirst());
    }
    UUID attemptId = start(userId, learnerId, versionId, "LEARNER");
    Instant now = clock.instant();
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("experimentAttemptId", attemptId);
    payload.put("experimentId", experimentId);
    payload.put("experimentVersionId", versionId);
    payload.put("learnerId", learnerId);
    payload.put("startedAt", now.toString());
    events.fact("ExperimentStarted", "ExperimentAttempt", attemptId, now, payload);
    return view(userId, attemptId);
  }

  /** A reviewer runs any version that is not yet retired, without any learner record. */
  @Transactional
  public Attempt startForReview(UUID userId, UUID versionId) {
    return view(userId, start(userId, null, versionId, "REVIEW"));
  }

  private UUID start(UUID userId, UUID learnerId, UUID versionId, String mode) {
    Runtime runtime = experiments.runtime(versionId);
    ScientificModel model = model(runtime.modelKey(), runtime.modelVersion());
    UUID attemptId = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO experiment_attempts (attempt_id, version_id, model_key, model_version, user_id,
          learner_id, mode, state)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb)
        """, attemptId, versionId, model.key(), model.version(), userId, learnerId, mode,
        write(model.initialState(runtime.parameters())));
    return attemptId;
  }

  /** LAB-SR-049: the caller's own learner attempts, newest first. */
  @Transactional(readOnly = true)
  public List<AttemptSummary> history(UUID userId) {
    return jdbc.query("""
        SELECT a.attempt_id, v.experiment_id, a.version_id, e.title, e.subject, a.status,
          a.started_at, a.completed_at,
          (SELECT count(*) FROM measurements m WHERE m.attempt_id = a.attempt_id) AS measurements,
          (SELECT count(*) FROM observations o WHERE o.attempt_id = a.attempt_id) AS observations
        FROM experiment_attempts a
        JOIN experiment_versions v ON v.version_id = a.version_id
        JOIN experiments e ON e.experiment_id = v.experiment_id
        WHERE a.user_id = ? AND a.mode = 'LEARNER'
        ORDER BY a.started_at DESC, a.attempt_id
        """, (row, index) -> new AttemptSummary(row.getObject("attempt_id", UUID.class),
        row.getObject("experiment_id", UUID.class), row.getObject("version_id", UUID.class),
        row.getString("title"), row.getString("subject"), row.getString("status"),
        row.getTimestamp("started_at").toInstant(),
        row.getTimestamp("completed_at") == null ? null
            : row.getTimestamp("completed_at").toInstant(),
        row.getInt("measurements"), row.getInt("observations")), userId);
  }

  /** The caller's own attempt; anyone else's looks like an unknown one. */
  @Transactional(readOnly = true)
  public Attempt view(UUID userId, UUID attemptId) {
    Row row = owned(userId, attemptId);
    ScientificModel model = model(row.modelKey(), row.modelVersion());
    List<Measurement> measurements = jdbc.query("""
        SELECT quantity, recorded_value, unit FROM measurements WHERE attempt_id = ?
        ORDER BY recorded_at, measurement_id
        """, (result, index) -> new Measurement(result.getString("quantity"),
        result.getBigDecimal("recorded_value"), result.getString("unit")), attemptId);
    List<String> observations = jdbc.queryForList("SELECT observation_text FROM observations "
        + "WHERE attempt_id = ? ORDER BY recorded_at, observation_id", String.class, attemptId);
    Version version = experiments.details(row.versionId());
    return new Attempt(attemptId, version.experimentId(), row.versionId(), row.modelKey(),
        version.title(), version.objective(), version.safetyNote(), version.procedure(),
        version.conceptIds(), row.mode(), row.status(), model.observable(row.state()),
        model.readings().stream()
            .map(item -> new ReadingView(item.quantity(), item.unit(), item.label())).toList(),
        remaining(model, row.state(), measurements, observations), measurements, observations,
        row.analysis(), row.reflection(), row.conclusion());
  }

  /** The row lock serialises actions, so concurrent clicks cannot lose or reorder a step. */
  @Transactional
  public Attempt act(UUID userId, UUID attemptId, ActionRequest request) {
    if (request == null || request.actionType() == null) {
      throw new LaboratoryRequestException(400, "INVALID_ACTION", "An action type is required");
    }
    Row row = open(userId, attemptId);
    ScientificModel model = model(row.modelKey(), row.modelVersion());
    ObjectNode next;
    try {
      next = model.apply(row.state(), request.actionType(), request.parameters());
    } catch (RejectedAction rejected) {
      throw new LaboratoryRequestException(422, "ACTION_REJECTED", rejected.getMessage());
    }
    Integer sequence = jdbc.queryForObject("SELECT count(*) + 1 FROM attempt_actions "
        + "WHERE attempt_id = ?", Integer.class, attemptId);
    jdbc.update("""
        INSERT INTO attempt_actions (attempt_id, sequence, action_type, parameters)
        VALUES (?, ?, ?, ?::jsonb)
        """, attemptId, sequence, request.actionType(),
        request.parameters() == null ? "{}" : write(request.parameters()));
    jdbc.update("UPDATE experiment_attempts SET state = ?::jsonb WHERE attempt_id = ?",
        write(next), attemptId);
    return view(userId, attemptId);
  }

  /** Stores the learner's own reading beside what the instrument showed at that moment. */
  @Transactional
  public Attempt measure(UUID userId, UUID attemptId, MeasurementRequest request) {
    if (request == null || request.value() == null) {
      throw new LaboratoryRequestException(400, "INVALID_MEASUREMENT", "Enter a reading");
    }
    Row row = open(userId, attemptId);
    ScientificModel model = model(row.modelKey(), row.modelVersion());
    Reading reading = model.readings().stream()
        .filter(item -> item.quantity().equals(request.quantity())
            && item.unit().equals(request.unit())).findFirst()
        .orElseThrow(() -> new LaboratoryRequestException(400, "INVALID_MEASUREMENT",
            "This experiment does not record that reading"));
    JsonNode observed = model.observable(row.state());
    jdbc.update("""
        INSERT INTO measurements (measurement_id, attempt_id, quantity, recorded_value, unit,
          instrument_value)
        VALUES (?, ?, ?, ?, ?, ?)
        """, UUID.randomUUID(), attemptId, request.quantity(), request.value(), request.unit(),
        observed.path(reading.instrumentField()).decimalValue());
    return view(userId, attemptId);
  }

  /** Stores what the learner noticed, in their own words; it is never put in an event. */
  @Transactional
  public Attempt observe(UUID userId, UUID attemptId, ObservationRequest request) {
    if (request == null || request.text() == null || request.text().isBlank()
        || request.text().length() > 1000) {
      throw new LaboratoryRequestException(400, "INVALID_OBSERVATION",
          "Write what you observed (up to 1000 characters)");
    }
    open(userId, attemptId);
    jdbc.update("INSERT INTO observations (observation_id, attempt_id, observation_text) "
        + "VALUES (?, ?, ?)", UUID.randomUUID(), attemptId, request.text().strip());
    return view(userId, attemptId);
  }

  /**
   * LAB-SR-042/043/044: saves calculations/analysis and reflection in the practical notebook;
   * private learner text never enters logs, events or AI prompts (AGENTS.md 46).
   */
  @Transactional
  public Attempt notebook(UUID userId, UUID attemptId, NotebookRequest request) {
    if (request == null) {
      throw new LaboratoryRequestException(400, "INVALID_NOTEBOOK",
          "Write your analysis or reflection (up to 2000 characters)");
    }
    String analysis = cleanOptional(request.analysis(), "INVALID_NOTEBOOK",
        "Analysis may be up to 2000 characters");
    String reflection = cleanOptional(request.reflection(), "INVALID_NOTEBOOK",
        "Reflection may be up to 2000 characters");
    if (analysis == null && reflection == null) {
      throw new LaboratoryRequestException(400, "INVALID_NOTEBOOK",
          "Write your analysis or reflection (up to 2000 characters)");
    }
    Row row = open(userId, attemptId);
    jdbc.update("""
        UPDATE experiment_attempts SET analysis = ?, reflection = ? WHERE attempt_id = ?
        """, analysis != null ? analysis : row.analysis(),
        reflection != null ? reflection : row.reflection(), attemptId);
    return view(userId, attemptId);
  }

  /** Completes only when the procedure, a reading, an observation and a conclusion all exist. */
  @Transactional
  public Attempt complete(UUID userId, UUID attemptId, CompleteRequest request) {
    if (request == null || request.conclusion() == null || request.conclusion().isBlank()
        || request.conclusion().length() > 2000) {
      throw new LaboratoryRequestException(400, "INVALID_CONCLUSION", "Write your conclusion");
    }
    String analysis = cleanOptional(request.analysis(), "INVALID_NOTEBOOK",
        "Analysis may be up to 2000 characters");
    String reflection = cleanOptional(request.reflection(), "INVALID_NOTEBOOK",
        "Reflection may be up to 2000 characters");
    Row row = open(userId, attemptId);
    Attempt current = view(userId, attemptId);
    if (!current.remaining().isEmpty()) {
      throw new LaboratoryRequestException(409, "NOT_COMPLETE", current.remaining().getFirst());
    }
    Instant now = clock.instant();
    jdbc.update("""
        UPDATE experiment_attempts
        SET status = 'COMPLETED', completed_at = ?, conclusion = ?, analysis = ?, reflection = ?
        WHERE attempt_id = ?
        """, Timestamp.from(now), request.conclusion().strip(),
        analysis != null ? analysis : row.analysis(),
        reflection != null ? reflection : row.reflection(), attemptId);
    if ("LEARNER".equals(row.mode())) {
      Runtime runtime = experiments.runtime(row.versionId());
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("experimentAttemptId", attemptId);
      payload.put("experimentId", runtime.experimentId());
      payload.put("experimentVersionId", row.versionId());
      payload.put("learnerId", row.learnerId());
      payload.put("conceptIds", runtime.conceptIds());
      payload.put("completedAt", now.toString());
      events.fact("ExperimentCompleted", "ExperimentAttempt", attemptId, now, payload);
      recordEvidence(attemptId, row, runtime, current, now);
    }
    return view(userId, attemptId);
  }

  // Domain model section 54: evidence that the work happened, with its provenance. It carries no
  // score, reading or learner text; Learner Progress decides what it means (section 56).
  private void recordEvidence(UUID attemptId, Row row, Runtime runtime, Attempt attempt,
      Instant now) {
    UUID evidenceId = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO practical_evidence (evidence_id, attempt_id, learner_id, experiment_id,
          version_id, model_key, model_version, measurements_recorded, observations_recorded,
          occurred_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """, evidenceId, attemptId, row.learnerId(), runtime.experimentId(), row.versionId(),
        row.modelKey(), row.modelVersion(), attempt.measurements().size(),
        attempt.observations().size(), Timestamp.from(now));
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("evidenceId", evidenceId);
    payload.put("sourceService", "laboratory-service");
    payload.put("sourceType", "EXPERIMENT_ATTEMPT");
    payload.put("experimentAttemptId", attemptId);
    payload.put("experimentId", runtime.experimentId());
    payload.put("experimentVersionId", row.versionId());
    payload.put("modelKey", row.modelKey());
    payload.put("modelVersion", row.modelVersion());
    payload.put("learnerId", row.learnerId());
    payload.put("conceptIds", runtime.conceptIds());
    payload.put("measurementsRecorded", attempt.measurements().size());
    payload.put("observationsRecorded", attempt.observations().size());
    events.fact("ExperimentEvidenceRecorded", "PracticalEvidence", evidenceId, now, payload);
  }

  /**
   * Explains an outcome the model has already produced (ADR 0008). Read-only: it writes nothing,
   * emits nothing and, if the AI is unavailable, returns a plain message so the attempt continues.
   * Only the model's explainable view leaves this service, never the stored state, so a hidden
   * parameter such as the acid concentration can never reach the AI.
   *
   * <p>Deliberately not transactional: the model call can take tens of seconds, and holding a
   * pooled connection across it would let a handful of concurrent questions exhaust the pool and
   * stall the whole service. The reads below each take and return their own connection, and the
   * HTTP call happens with none held. An explanation needs no consistent snapshot.
   */
  public Explanation explain(UUID userId, UUID attemptId, ExplainRequest request,
      String bearerToken) {
    if (request == null || request.question() == null || request.question().isBlank()
        || request.question().length() > 500) {
      throw new LaboratoryRequestException(400, "INVALID_QUESTION",
          "Ask a question of up to 500 characters");
    }
    Attempt attempt = view(userId, attemptId);
    Row row = owned(userId, attemptId);
    Map<String, Object> context = new LinkedHashMap<>();
    context.put("title", attempt.title());
    context.put("objective", attempt.objective());
    context.put("procedure", attempt.procedure());
    context.put("modelKey", attempt.modelKey());
    context.put("modelVersion", row.modelVersion());
    // Narrower than what the learner sees, and no recorded readings: see explainable().
    context.put("observed", model(row.modelKey(), row.modelVersion()).explainable(row.state()));
    context.put("observations", attempt.observations());
    return explanations.explain(request.question().strip(), context, bearerToken);
  }

  private static List<String> remaining(ScientificModel model, JsonNode state,
      List<Measurement> measurements, List<String> observations) {
    List<String> missing = new ArrayList<>(model.incomplete(state));
    for (Reading reading : model.readings()) {
      if (measurements.stream().noneMatch(item -> item.quantity().equals(reading.quantity()))) {
        missing.add(reading.reminder());
      }
    }
    if (observations.isEmpty()) {
      missing.add("Write what you observed.");
    }
    return missing;
  }

  private static String cleanOptional(String value, String code, String message) {
    if (value == null || value.isBlank()) {
      return null;
    }
    if (value.length() > 2000) {
      throw new LaboratoryRequestException(400, code, message);
    }
    return value.strip();
  }

  private record Row(UUID versionId, String modelKey, int modelVersion, UUID learnerId,
      String mode, String status, JsonNode state, String analysis, String reflection,
      String conclusion) {}

  private Row open(UUID userId, UUID attemptId) {
    Row row = load(userId, attemptId, " FOR UPDATE");
    if (!"STARTED".equals(row.status())) {
      throw new LaboratoryRequestException(409, "ATTEMPT_CLOSED", "This attempt is finished");
    }
    return row;
  }

  private Row owned(UUID userId, UUID attemptId) {
    return load(userId, attemptId, "");
  }

  private Row load(UUID userId, UUID attemptId, String lock) {
    List<Row> found = jdbc.query("SELECT * FROM experiment_attempts WHERE attempt_id = ? "
        + "AND user_id = ?" + lock, (row, index) -> new Row(row.getObject("version_id", UUID.class),
        row.getString("model_key"), row.getInt("model_version"),
        row.getObject("learner_id", UUID.class), row.getString("mode"), row.getString("status"),
        read(row.getString("state")), row.getString("analysis"), row.getString("reflection"),
        row.getString("conclusion")), attemptId, userId);
    if (found.isEmpty()) {
      throw new LaboratoryRequestException(404, "ATTEMPT_NOT_FOUND", "Attempt not found");
    }
    return found.getFirst();
  }

  // An attempt always runs on the exact model version it began with (AGENTS.md 22).
  private ScientificModel model(String key, int version) {
    ScientificModel model = models.get(key + "@" + version);
    if (model == null) {
      throw new LaboratoryRequestException(503, "MODEL_UNAVAILABLE",
          "This experiment cannot run right now");
    }
    return model;
  }

  private String write(JsonNode value) {
    try {
      return mapper.writeValueAsString(value);
    } catch (JsonProcessingException failure) {
      throw new IllegalStateException("Cannot store simulation state", failure);
    }
  }

  private JsonNode read(String value) {
    try {
      return mapper.readTree(value);
    } catch (JsonProcessingException failure) {
      throw new IllegalStateException("Stored simulation state is unreadable", failure);
    }
  }
}
