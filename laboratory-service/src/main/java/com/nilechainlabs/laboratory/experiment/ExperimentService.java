package com.nilechainlabs.laboratory.experiment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.laboratory.kafka.LaboratoryEventWriter;
import com.nilechainlabs.laboratory.web.LaboratoryRequestException;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Experiments and their governance (AGENTS.md 22-23; LAB-SR series). Learners see only PUBLISHED
 * versions. A version moves one documented step at a time, each step recorded with who decided and
 * why, so software passing tests can never by itself make an experiment public.
 */
@Service
public class ExperimentService {
  private static final List<String> PATH = List.of("DRAFT", "REVIEW", "SCIENTIFICALLY_VALIDATED",
      "EDUCATIONALLY_VALIDATED", "APPROVED", "PUBLISHED");
  private static final String VERSION = """
      SELECT v.*, e.title, e.subject FROM experiment_versions v
      JOIN experiments e ON e.experiment_id = v.experiment_id
      """;
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final LaboratoryEventWriter events;
  private final Clock clock;

  /** Wires the owning-schema database, the outbox writer and the time source. */
  public ExperimentService(JdbcTemplate jdbc, ObjectMapper mapper, LaboratoryEventWriter events,
      Clock clock) {
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.events = events;
    this.clock = clock;
  }

  /** One experiment version. Hidden scientific parameters are never part of this view. */
  public record Version(UUID experimentId, UUID versionId, int versionNumber, String title,
      String subject, String status, String objective, String safetyNote, JsonNode procedure,
      List<UUID> conceptIds) {}

  /** A recorded governance step. */
  public record Decision(String fromStatus, String toStatus, UUID decidedByUserId, String notes,
      Instant decidedAt) {}

  /** What a reviewer sees: the version and its history. */
  public record ReviewVersion(Version version, List<Decision> decisions) {}

  /** A requested governance step. */
  public record TransitionRequest(String toStatus, String notes) {}

  /** The version's stored simulation inputs, for the attempt module only. */
  public record Runtime(UUID experimentId, UUID versionId, String status, String modelKey,
      int modelVersion, JsonNode parameters, List<UUID> conceptIds) {}

  /** What a learner can discover: published versions only. */
  public List<Version> published() {
    return published(null, null, null);
  }

  /**
   * LAB-SR-008: published versions filtered by optional subject, curriculum concept or search
   * term. Draft and review versions are never returned regardless of filter.
   */
  public List<Version> published(String subject, UUID conceptId, String query) {
    StringBuilder sql = new StringBuilder(VERSION).append(" WHERE v.status = 'PUBLISHED'");
    List<Object> params = new ArrayList<>();
    if (subject != null && !subject.isBlank()) {
      sql.append(" AND upper(e.subject) = ?");
      params.add(subject.strip().toUpperCase(Locale.ROOT));
    }
    if (conceptId != null) {
      sql.append(" AND ? = ANY(v.concept_ids)");
      params.add(conceptId);
    }
    if (query != null && !query.isBlank()) {
      String escaped = query.strip().toLowerCase(Locale.ROOT)
          .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
      String pattern = "%" + escaped + "%";
      sql.append(" AND (lower(e.title) LIKE ? ESCAPE '\\'"
          + " OR lower(v.objective) LIKE ? ESCAPE '\\')");
      params.add(pattern);
      params.add(pattern);
    }
    sql.append(" ORDER BY e.title");
    return jdbc.query(sql.toString(), this::version, params.toArray());
  }

  /** A published experiment, or a 404 that does not reveal drafts exist. */
  public Version publishedExperiment(UUID experimentId) {
    List<Version> found = jdbc.query(VERSION
        + " WHERE v.experiment_id = ? AND v.status = 'PUBLISHED'", this::version, experimentId);
    if (found.isEmpty()) {
      throw notFound();
    }
    return found.getFirst();
  }

  /** What the bench shows about a version the caller already has an attempt on. */
  public Version details(UUID versionId) {
    List<Version> found = jdbc.query(VERSION + " WHERE v.version_id = ?", this::version, versionId);
    if (found.isEmpty()) {
      throw notFound();
    }
    return found.getFirst();
  }

  /** Every version with its decisions, for people holding LABORATORY:REVIEW. */
  public List<ReviewVersion> forReview() {
    return jdbc.query(VERSION + " ORDER BY e.title, v.version_number DESC", this::version).stream()
        .map(item -> new ReviewVersion(item, decisions(item.versionId()))).toList();
  }

  /** Simulation inputs of a version. */
  public Runtime runtime(UUID versionId) {
    List<Runtime> found = jdbc.query("SELECT * FROM experiment_versions WHERE version_id = ?",
        (row, index) -> new Runtime(row.getObject("experiment_id", UUID.class), versionId,
            row.getString("status"), row.getString("model_key"), row.getInt("model_version"),
            json(row.getString("parameters")), concepts(row.getArray("concept_ids"))), versionId);
    if (found.isEmpty()) {
      throw notFound();
    }
    return found.getFirst();
  }

  /** The published version of an experiment, for starting a learner attempt. */
  public UUID publishedVersionId(UUID experimentId) {
    return publishedExperiment(experimentId).versionId();
  }

  /**
   * One step along the governance path, or back to DRAFT from any review stage. Notes are required
   * because a decision without a reason is not a review. PUBLISHED additionally needs
   * LABORATORY:PUBLISH; the previously published version becomes SUPERSEDED.
   */
  @Transactional
  public ReviewVersion transition(UUID userId, boolean mayPublish, UUID versionId,
      TransitionRequest request) {
    if (request == null || request.toStatus() == null || request.notes() == null
        || request.notes().isBlank() || request.notes().length() > 2000) {
      throw new LaboratoryRequestException(400, "INVALID_DECISION",
          "A decision needs a target status and notes explaining it");
    }
    List<String> statuses = jdbc.queryForList("SELECT status FROM experiment_versions "
        + "WHERE version_id = ? FOR UPDATE", String.class, versionId);
    if (statuses.isEmpty()) {
      throw notFound();
    }
    String from = statuses.getFirst();
    int position = PATH.indexOf(from);
    String to = request.toStatus();
    boolean next = position >= 0 && position + 1 < PATH.size() && PATH.get(position + 1).equals(to);
    boolean returned = "DRAFT".equals(to) && position > 0 && position < PATH.indexOf("PUBLISHED");
    if (!next && !returned) {
      throw new LaboratoryRequestException(409, "INVALID_TRANSITION",
          "A version moves one governance step at a time");
    }
    if ("PUBLISHED".equals(to) && !mayPublish) {
      throw new LaboratoryRequestException(403, "PUBLISH_PERMISSION_REQUIRED",
          "Publishing needs LABORATORY:PUBLISH");
    }
    Instant now = clock.instant();
    UUID experimentId = jdbc.queryForObject("SELECT experiment_id FROM experiment_versions "
        + "WHERE version_id = ?", UUID.class, versionId);
    if ("PUBLISHED".equals(to)) {
      jdbc.update("UPDATE experiment_versions SET status = 'SUPERSEDED' "
          + "WHERE experiment_id = ? AND status = 'PUBLISHED'", experimentId);
      jdbc.update("UPDATE experiment_versions SET published_at = ? WHERE version_id = ?",
          Timestamp.from(now), versionId);
    }
    jdbc.update("UPDATE experiment_versions SET status = ? WHERE version_id = ?", to, versionId);
    jdbc.update("""
        INSERT INTO governance_decisions (decision_id, version_id, from_status, to_status,
          decided_by_user_id, notes, decided_at)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        """, UUID.randomUUID(), versionId, from, to, userId, request.notes().strip(),
        Timestamp.from(now));
    if ("PUBLISHED".equals(to)) {
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("experimentId", experimentId);
      payload.put("experimentVersionId", versionId);
      payload.put("publishedAt", now.toString());
      events.factBy(userId, "ExperimentPublished", "Experiment", experimentId, now, payload);
    }
    return forReview().stream().filter(item -> item.version().versionId().equals(versionId))
        .findFirst().orElseThrow();
  }

  private List<Decision> decisions(UUID versionId) {
    return jdbc.query("""
        SELECT from_status, to_status, decided_by_user_id, notes, decided_at
        FROM governance_decisions WHERE version_id = ? ORDER BY decided_at, decision_id
        """, (row, index) -> new Decision(row.getString("from_status"), row.getString("to_status"),
        row.getObject("decided_by_user_id", UUID.class), row.getString("notes"),
        row.getTimestamp("decided_at").toInstant()), versionId);
  }

  private Version version(ResultSet row, int index) throws SQLException {
    return new Version(row.getObject("experiment_id", UUID.class),
        row.getObject("version_id", UUID.class), row.getInt("version_number"),
        row.getString("title"), row.getString("subject"), row.getString("status"),
        row.getString("objective"), row.getString("safety_note"), json(row.getString("procedure")),
        concepts(row.getArray("concept_ids")));
  }

  private static List<UUID> concepts(Array values) throws SQLException {
    return values == null ? List.of() : Arrays.asList((UUID[]) values.getArray());
  }

  private JsonNode json(String value) {
    try {
      return mapper.readTree(value);
    } catch (JsonProcessingException failure) {
      throw new IllegalStateException("Stored experiment definition is unreadable", failure);
    }
  }

  private static LaboratoryRequestException notFound() {
    return new LaboratoryRequestException(404, "EXPERIMENT_NOT_FOUND", "Experiment not found");
  }
}
