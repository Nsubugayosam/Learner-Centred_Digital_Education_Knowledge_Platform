package com.nilechainlabs.learning.activity;

import com.nilechainlabs.learning.kafka.LearningEventWriter;
import com.nilechainlabs.learning.service.CurrentLearner;
import com.nilechainlabs.learning.web.LearningRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SR-LNG-002/003: independent state changes never grant relationships or declare understanding. */
@Service
public class ActivityService {
  private static final String SELECT = """
      SELECT a.*, s.learning_session_id, s.started_at AS session_start,
             s.ended_at AS session_end, s.status AS session_status
      FROM learning_activities a LEFT JOIN learning_sessions s
        ON s.learning_activity_id = a.learning_activity_id
      """;
  private final JdbcTemplate jdbc;
  private final CurrentLearner learners;
  private final LearningEventWriter events;

  /** Uses only local ownership and the transactional event writer. */
  public ActivityService(JdbcTemplate jdbc, CurrentLearner learners, LearningEventWriter events) {
    this.jdbc = jdbc;
    this.learners = learners;
    this.events = events;
  }

  /** Planned state carries no completion event or learning evidence. */
  @Transactional
  public LearningActivity create(UUID userId, CreateActivityRequest request) {
    UUID learnerId = learners.learnerFor(userId);
    UUID id = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO learning_activities
          (learning_activity_id, learner_id, activity_type, concept_id, resource_id)
        VALUES (?, ?, ?, ?, ?)
        """, id, learnerId, request.activityType().name(),
        request.conceptId(), request.resourceId());
    return owned(learnerId, id);
  }

  /** Lists bounded pages belonging to the authenticated learner. */
  @Transactional(readOnly = true)
  public List<LearningActivity> list(UUID userId, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new LearningRequestException(400, "INVALID_PAGE", "Invalid activity page");
    }
    return jdbc.query(SELECT + """
        WHERE a.learner_id = ? ORDER BY a.created_at DESC, a.learning_activity_id DESC
        LIMIT ? OFFSET ?
        """, ActivityService::map, learners.learnerFor(userId), limit, offset);
  }

  @Transactional(readOnly = true)
  public LearningActivity get(UUID userId, UUID activityId) {
    return owned(learners.learnerFor(userId), activityId);
  }

  /** A row lock serialises commands; state, session and outbox commit together. */
  @Transactional
  public LearningActivity transition(UUID userId, UUID activityId,
      ActivityStatusRequest.Status next) {
    UUID learnerId = learners.learnerFor(userId);
    List<String> states = jdbc.queryForList("""
        SELECT status FROM learning_activities
        WHERE learning_activity_id = ? AND learner_id = ? FOR UPDATE
        """, String.class, activityId, learnerId);
    if (states.isEmpty()) {
      throw missing();
    }
    String previous = states.getFirst();
    if (previous.equals(next.name())) {
      return owned(learnerId, activityId);
    }
    boolean starting = previous.equals("PLANNED")
        && next == ActivityStatusRequest.Status.ACTIVE;
    boolean completing = previous.equals("ACTIVE")
        && next == ActivityStatusRequest.Status.COMPLETED;
    if (!starting && !completing) {
      throw new LearningRequestException(409, "INVALID_ACTIVITY_TRANSITION",
          "Start a planned activity before completing it; completed activities cannot restart");
    }
    Instant now = Instant.now();
    Timestamp time = Timestamp.from(now);
    if (starting) {
      jdbc.update("""
          UPDATE learning_activities SET status = 'ACTIVE', started_at = ?
          WHERE learning_activity_id = ?
          """, time, activityId);
      jdbc.update("""
          INSERT INTO learning_sessions
            (learning_session_id, learner_id, learning_activity_id, started_at, status)
          VALUES (?, ?, ?, ?, 'ACTIVE')
          """, UUID.randomUUID(), learnerId, activityId, time);
    } else {
      jdbc.update("""
          UPDATE learning_activities SET status = 'COMPLETED', completed_at = ?
          WHERE learning_activity_id = ?
          """, time, activityId);
      int updated = jdbc.update("""
          UPDATE learning_sessions SET status = 'COMPLETED', ended_at = ?
          WHERE learning_activity_id = ? AND learner_id = ? AND status = 'ACTIVE'
          """, time, activityId, learnerId);
      if (updated != 1) {
        throw new IllegalStateException("Active learning session is missing");
      }
    }
    LearningActivity activity = owned(learnerId, activityId);
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("learningActivityId", activityId);
    payload.put("learnerId", learnerId);
    payload.put(starting ? "startedAt" : "completedAt", now.toString());
    if (completing) {
      payload.put("activityType", activity.activityType());
      payload.put("conceptId", activity.conceptId());
    }
    events.activity(starting ? "LearningActivityStarted" : "LearningActivityCompleted",
        activityId, now, payload);
    return activity;
  }

  private LearningActivity owned(UUID learnerId, UUID activityId) {
    List<LearningActivity> found = jdbc.query(SELECT
        + " WHERE a.learning_activity_id = ? AND a.learner_id = ?",
        ActivityService::map, activityId, learnerId);
    if (found.isEmpty()) {
      throw missing();
    }
    return found.getFirst();
  }

  private static LearningRequestException missing() {
    return new LearningRequestException(404, "ACTIVITY_NOT_FOUND", "Learning activity not found");
  }

  private static LearningActivity map(ResultSet row, int index) throws SQLException {
    UUID sessionId = row.getObject("learning_session_id", UUID.class);
    LearningActivity.Session session = sessionId == null ? null : new LearningActivity.Session(
        sessionId, instant(row, "session_start"), instant(row, "session_end"),
        row.getString("session_status"));
    return new LearningActivity(row.getObject("learning_activity_id", UUID.class),
        row.getObject("learner_id", UUID.class), row.getString("activity_type"),
        row.getObject("concept_id", UUID.class), row.getObject("resource_id", UUID.class),
        row.getString("status"), instant(row, "started_at"), instant(row, "completed_at"),
        instant(row, "created_at"), session);
  }

  private static Instant instant(ResultSet row, String column) throws SQLException {
    Timestamp value = row.getTimestamp(column);
    return value == null ? null : value.toInstant();
  }
}
