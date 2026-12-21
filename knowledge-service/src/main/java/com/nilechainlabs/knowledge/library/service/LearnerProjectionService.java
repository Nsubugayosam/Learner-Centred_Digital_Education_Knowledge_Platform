package com.nilechainlabs.knowledge.library.service;

import com.nilechainlabs.knowledge.library.exception.InvalidLearnerEventException;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SR-INT-005: domain uniqueness makes replay and concurrent delivery idempotent. */
@Service
public class LearnerProjectionService {
  private final JdbcTemplate jdbc;

  /** Uses only the Library schema to maintain its local identity projection. */
  public LearnerProjectionService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Commit completes before the listener acknowledges; never overwrite an existing identity. */
  @Transactional
  public void project(UUID userId, UUID learnerId) {
    jdbc.update("""
        INSERT INTO learner_projections (id, user_id, learner_id, created_at)
        VALUES (?, ?, ?, CURRENT_TIMESTAMP) ON CONFLICT (user_id) DO NOTHING
        """, UUID.randomUUID(), userId, learnerId);
    UUID projected = jdbc.queryForObject(
        "SELECT learner_id FROM learner_projections WHERE user_id = ?", UUID.class, userId);
    if (!learnerId.equals(projected)) {
      throw new InvalidLearnerEventException("LearnerCreated conflicts with an existing identity");
    }
  }
}
