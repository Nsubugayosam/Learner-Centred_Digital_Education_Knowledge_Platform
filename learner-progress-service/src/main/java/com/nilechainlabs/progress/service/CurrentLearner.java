package com.nilechainlabs.progress.service;

import com.nilechainlabs.progress.web.ProgressRequestException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Resolves ownership from this service's own Kafka projection, never another database. */
@Service
public class CurrentLearner {
  private final JdbcTemplate jdbc;

  public CurrentLearner(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Returns a retryable response while the learner creation fact is still in transit. */
  public UUID learnerFor(UUID userId) {
    List<UUID> ids = jdbc.queryForList(
        "SELECT learner_id FROM learner_projections WHERE user_id = ?", UUID.class, userId);
    if (ids.isEmpty()) {
      throw new ProgressRequestException(409, "LEARNER_NOT_PROJECTED",
          "Create your learner profile, then retry shortly");
    }
    return ids.getFirst();
  }
}
