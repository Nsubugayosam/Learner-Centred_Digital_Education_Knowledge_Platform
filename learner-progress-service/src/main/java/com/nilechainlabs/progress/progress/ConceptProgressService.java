package com.nilechainlabs.progress.progress;

import com.nilechainlabs.progress.web.ProgressRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SR-PRG-003/004: progress is derived from evidence, never replaces it. {@link #recompute}
 * always re-aggregates the full evidence history for the pair rather than incrementing a running
 * total, so a bug in one update can never compound — every call is independently correct from the
 * source of truth.
 */
@Service
public class ConceptProgressService {
  private final JdbcTemplate jdbc;

  public ConceptProgressService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Call only within the same transaction as the evidence row that triggered it. */
  @Transactional
  public void recompute(UUID learnerId, UUID conceptId) {
    int[] totals = jdbc.queryForObject("""
        SELECT count(*), coalesce(sum(score), 0), coalesce(sum(maximum_score), 0)
        FROM learning_evidence WHERE learner_id=? AND concept_id=? AND score IS NOT NULL
        """, (row, index) -> new int[] {row.getInt(1), row.getInt(2), row.getInt(3)},
        learnerId, conceptId);
    int evidenceCount = totals[0];
    int correctTotal = totals[1];
    int possibleTotal = totals[2];
    if (possibleTotal <= 0) {
      return;
    }
    String status = ConceptProgressModel.classify(correctTotal, possibleTotal).name();
    List<String> previous = jdbc.query("""
        SELECT status FROM concept_progress WHERE learner_id=? AND concept_id=?
        """, (row, index) -> row.getString("status"), learnerId, conceptId);
    jdbc.update("""
        INSERT INTO concept_progress
          (learner_id, concept_id, model_version, status, evidence_count, correct_total,
           possible_total, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
        ON CONFLICT (learner_id, concept_id) DO UPDATE SET
          model_version=EXCLUDED.model_version, status=EXCLUDED.status,
          evidence_count=EXCLUDED.evidence_count, correct_total=EXCLUDED.correct_total,
          possible_total=EXCLUDED.possible_total, updated_at=CURRENT_TIMESTAMP
        """, learnerId, conceptId, ConceptProgressModel.VERSION, status, evidenceCount,
        correctTotal, possibleTotal);
    if (previous.isEmpty() || !previous.getFirst().equals(status)) {
      jdbc.update("""
          INSERT INTO concept_progress_history
            (learner_id, concept_id, model_version, status, evidence_count, correct_total,
             possible_total, changed_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
          """, learnerId, conceptId, ConceptProgressModel.VERSION, status, evidenceCount,
          correctTotal, possibleTotal);
    }
  }

  /** Owner-scoped; never another learner's progress. */
  @Transactional(readOnly = true)
  public List<ConceptProgressModels.Progress> forLearner(UUID learnerId, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new ProgressRequestException(400, "INVALID_PAGE", "Invalid page");
    }
    return jdbc.query("""
        SELECT * FROM concept_progress WHERE learner_id=?
        ORDER BY updated_at DESC, concept_id LIMIT ? OFFSET ?
        """, ConceptProgressService::map, learnerId, limit, offset);
  }

  /** 404s rather than leaking whether another learner has progress for this concept. */
  @Transactional(readOnly = true)
  public ConceptProgressModels.Progress get(UUID learnerId, UUID conceptId) {
    List<ConceptProgressModels.Progress> found = jdbc.query("""
        SELECT * FROM concept_progress WHERE learner_id=? AND concept_id=?
        """, ConceptProgressService::map, learnerId, conceptId);
    if (found.isEmpty()) {
      throw new ProgressRequestException(404, "CONCEPT_PROGRESS_NOT_FOUND",
          "No progress recorded for this concept yet");
    }
    return found.getFirst();
  }

  /**
   * Owner-scoped; 404s rather than leaking whether another learner has progress here. The 404
   * check is existence of the current {@code concept_progress} row, never emptiness of the
   * history list — a concept can legitimately have progress but no recorded transition yet
   * (e.g. its only classification happened before this capability existed).
   */
  @Transactional(readOnly = true)
  public List<ConceptProgressModels.HistoryEntry> history(UUID learnerId, UUID conceptId,
      int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new ProgressRequestException(400, "INVALID_PAGE", "Invalid page");
    }
    get(learnerId, conceptId);
    return jdbc.query("""
        SELECT status, model_version, evidence_count, correct_total, possible_total, changed_at
        FROM concept_progress_history WHERE learner_id=? AND concept_id=?
        ORDER BY changed_at DESC, history_id DESC LIMIT ? OFFSET ?
        """, (row, index) -> new ConceptProgressModels.HistoryEntry(row.getString("status"),
            row.getInt("model_version"), row.getInt("evidence_count"),
            row.getInt("correct_total"), row.getInt("possible_total"),
            row.getTimestamp("changed_at").toInstant()), learnerId, conceptId, limit, offset);
  }

  private static ConceptProgressModels.Progress map(ResultSet row, int index) throws SQLException {
    return new ConceptProgressModels.Progress(row.getObject("concept_id", UUID.class),
        row.getString("status"), row.getInt("model_version"), row.getInt("evidence_count"),
        row.getInt("correct_total"), row.getInt("possible_total"),
        row.getTimestamp("updated_at").toInstant());
  }
}
