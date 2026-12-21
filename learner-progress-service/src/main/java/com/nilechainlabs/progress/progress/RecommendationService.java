package com.nilechainlabs.progress.progress;

import com.nilechainlabs.progress.web.ProgressRequestException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SR-PRG-007: derived entirely from this service's own Concept Progress, never persisted
 * separately (same reasoning as Gaps/Strengths, CHG-027) — a {@code NEEDS_REVIEW} concept simply
 * is a recommendation to revisit it. Resource/Prerequisite/Assessment/Experiment/Educator
 * Intervention recommendation types are deliberately not implemented yet: each would need a real
 * cross-domain lookup (Library resources, Curriculum prerequisites, Organisation relationships)
 * that does not exist, not a copy-paste extension of this pattern.
 */
@Service
public class RecommendationService {
  private static final List<String> SUGGESTED_ACTIONS = List.of("PRACTICE", "REVISION");
  private final JdbcTemplate jdbc;

  public RecommendationService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Owner-scoped; recomputed from current status on every call, so it can never go stale. */
  @Transactional(readOnly = true)
  public List<RecommendationModels.Recommendation> forLearner(UUID learnerId, int limit,
      int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new ProgressRequestException(400, "INVALID_PAGE", "Invalid page");
    }
    return jdbc.query("""
        SELECT concept_id, updated_at FROM concept_progress
        WHERE learner_id=? AND status='NEEDS_REVIEW'
        ORDER BY updated_at DESC, concept_id LIMIT ? OFFSET ?
        """, (row, index) -> new RecommendationModels.Recommendation(
            row.getObject("concept_id", UUID.class), "NEEDS_REVIEW", SUGGESTED_ACTIONS,
            row.getTimestamp("updated_at").toInstant()), learnerId, limit, offset);
  }
}
