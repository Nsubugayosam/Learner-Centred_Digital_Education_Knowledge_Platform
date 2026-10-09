package com.nilechainlabs.learning.goal;

import com.nilechainlabs.learning.service.CurrentLearner;
import com.nilechainlabs.learning.web.LearningRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SR-LNG-001: resolve identity locally and scope every query to the authenticated learner. */
@Service
public class GoalService {
  private final JdbcTemplate jdbc;
  private final CurrentLearner currentLearner;

  public GoalService(JdbcTemplate jdbc, CurrentLearner currentLearner) {
    this.jdbc = jdbc;
    this.currentLearner = currentLearner;
  }

  /** PostgreSQL commits the goal atomically; no unsupported goal event is emitted. */
  @Transactional
  public LearningGoal create(UUID userId, CreateGoalRequest request) {
    UUID learnerId = currentLearner.learnerFor(userId);
    return jdbc.queryForObject("""
        INSERT INTO learning_goals
          (learning_goal_id, learner_id, title, description, target_date, created_by_user_id)
        VALUES (?, ?, ?, ?, ?, ?) RETURNING *
        """, GoalService::map, UUID.randomUUID(), learnerId, request.title().strip(),
        request.description(), request.targetDate(), userId);
  }

  /** Bounded pages prevent unbounded retrieval of private learner data. */
  @Transactional(readOnly = true)
  public List<LearningGoal> list(UUID userId, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new LearningRequestException(400, "INVALID_PAGE", "Invalid goal page");
    }
    return jdbc.query("""
        SELECT * FROM learning_goals WHERE learner_id = ?
        ORDER BY created_at DESC, learning_goal_id DESC LIMIT ? OFFSET ?
        """, GoalService::map, currentLearner.learnerFor(userId), limit, offset);
  }

  private static LearningGoal map(ResultSet row, int index) throws SQLException {
    return new LearningGoal(row.getObject("learning_goal_id", UUID.class),
        row.getObject("learner_id", UUID.class), row.getString("title"),
        row.getString("description"), row.getObject("target_date", LocalDate.class),
        row.getObject("created_by_user_id", UUID.class), row.getTimestamp("created_at").toInstant(),
        row.getTimestamp("updated_at").toInstant());
  }
}
