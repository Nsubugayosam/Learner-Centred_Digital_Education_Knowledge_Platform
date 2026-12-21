package com.nilechainlabs.progress.evidence;

import com.nilechainlabs.progress.progress.ConceptProgressService;
import com.nilechainlabs.progress.web.ProgressRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SR-PRG-001: Learner Progress interprets evidence; it never becomes the authoritative source of
 * the underlying fact (roadmap §58-60). Idempotency is enforced by {@code source_event_id}'s
 * unique constraint, not application-level deduplication, so at-least-once Kafka delivery is safe.
 */
@Service
public class LearningEvidenceService {
  private static final String SELECT = "SELECT * FROM learning_evidence";
  private final JdbcTemplate jdbc;
  private final ConceptProgressService conceptProgress;

  public LearningEvidenceService(JdbcTemplate jdbc, ConceptProgressService conceptProgress) {
    this.jdbc = jdbc;
    this.conceptProgress = conceptProgress;
  }

  /** A duplicate delivery of the same source event is a silent no-op, not an error. */
  @Transactional
  public void record(UUID sourceEventId, UUID learnerId, UUID conceptId, String evidenceType,
      UUID sourceAggregateId, Integer score, Integer maximumScore, Instant occurredAt) {
    int inserted = jdbc.update("""
        INSERT INTO learning_evidence
          (evidence_id, learner_id, concept_id, evidence_type, source_event_id,
           source_aggregate_id, score, maximum_score, occurred_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT (source_event_id) DO NOTHING
        """, UUID.randomUUID(), learnerId, conceptId, evidenceType, sourceEventId,
        sourceAggregateId, score, maximumScore, Timestamp.from(occurredAt));
    // Recompute in the same transaction: progress can never observe a half-committed evidence
    // set. A duplicate delivery (inserted == 0) changes nothing, so recomputing would be wasted
    // work, not merely harmless — skip it. Score-less evidence (Revision) has nothing to classify.
    if (inserted > 0 && conceptId != null && score != null) {
      conceptProgress.recompute(learnerId, conceptId);
    }
  }

  /** Owner-scoped, optionally filtered by concept; never another learner's evidence. */
  @Transactional(readOnly = true)
  public List<EvidenceModels.Evidence> forLearner(UUID learnerId, UUID conceptId,
      int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new ProgressRequestException(400, "INVALID_PAGE", "Invalid page");
    }
    return jdbc.query(SELECT
        + " WHERE learner_id=? AND (CAST(? AS uuid) IS NULL OR concept_id=?)"
        + " ORDER BY occurred_at DESC, evidence_id LIMIT ? OFFSET ?",
        LearningEvidenceService::map, learnerId, conceptId, conceptId, limit, offset);
  }

  private static EvidenceModels.Evidence map(ResultSet row, int index) throws SQLException {
    return new EvidenceModels.Evidence(row.getObject("evidence_id", UUID.class),
        row.getObject("concept_id", UUID.class), row.getString("evidence_type"),
        row.getObject("score", Integer.class), row.getObject("maximum_score", Integer.class),
        row.getTimestamp("occurred_at").toInstant());
  }
}
