package com.nilechainlabs.learning.activity;

import com.nilechainlabs.learning.access.EducatorScopeService;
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
  private final EducatorScopeService scope;

  /** Uses only local ownership, local scope projections and the transactional event writer. */
  public ActivityService(JdbcTemplate jdbc, CurrentLearner learners, LearningEventWriter events,
      EducatorScopeService scope) {
    this.jdbc = jdbc;
    this.learners = learners;
    this.events = events;
    this.scope = scope;
  }

  /** Planned state carries no completion event or learning evidence. */
  @Transactional
  public LearningActivity create(UUID userId, CreateActivityRequest request) {
    if (request.assignment() || request.activityType() == CreateActivityRequest.Type.PRACTICE) {
      throw new LearningRequestException(400, "INVALID_ACTIVITY",
          "Personal activities are reading or guided learning without an assignment context");
    }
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

  /**
   * SR-LNG-004/005: the caller (already holding LEARNING:ASSIGN) assigns learning to a learner in
   * exactly one context. The context must authorise this caller for this learner and this
   * concept's subject in Learning's own projections; every failure looks like an unknown learner.
   * The activity belongs to the learner, who starts and completes it as any other activity.
   */
  @Transactional
  public LearningActivity assign(UUID userId, CreateActivityRequest request) {
    if (request.learnerId() == null || request.conceptId() == null
        || (request.organisationId() == null) == (request.coachRelationshipId() == null)) {
      throw new LearningRequestException(400, "INVALID_ASSIGNMENT",
          "learnerId, conceptId and exactly one of organisationId or coachRelationshipId are "
              + "required");
    }
    boolean allowed = request.organisationId() != null
        ? scope.teaches(userId, request.organisationId(), request.learnerId(), request.conceptId())
        : scope.coaches(userId, request.coachRelationshipId(), request.learnerId(),
            request.conceptId());
    if (!allowed) {
      throw new LearningRequestException(404, "LEARNER_NOT_IN_SCOPE",
          "No learner in your scope for that concept");
    }
    UUID id = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO learning_activities
          (learning_activity_id, learner_id, activity_type, concept_id, resource_id,
           organisation_id, coach_relationship_id, assigned_by_user_id)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """, id, request.learnerId(), request.activityType().name(), request.conceptId(),
        request.resourceId(), request.organisationId(), request.coachRelationshipId(), userId);
    // Documented LearningActivityAssigned contract (docs/platform/09).
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("learningActivityId", id);
    payload.put("learnerId", request.learnerId());
    payload.put("activityType", request.activityType().name());
    payload.put("conceptId", request.conceptId());
    payload.put("organisationId", request.organisationId());
    payload.put("coachRelationshipId", request.coachRelationshipId());
    payload.put("assignedByUserId", userId);
    events.activity("LearningActivityAssigned", id, Instant.now(), payload);
    return owned(request.learnerId(), id);
  }

  /** What this educator assigned, only while the context still authorises them for it. */
  @Transactional(readOnly = true)
  public List<LearningActivity> assignedBy(UUID userId, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new LearningRequestException(400, "INVALID_PAGE", "Invalid activity page");
    }
    String school = EducatorScopeService.SCHOOL_SCOPE.formatted("a.organisation_id",
        "a.assigned_by_user_id", "a.learner_id", "cs.subject_id");
    String coach = EducatorScopeService.COACH_SCOPE.formatted("a.coach_relationship_id",
        "a.assigned_by_user_id", "a.learner_id", "cs.subject_id");
    return jdbc.query(SELECT + " JOIN concept_subject_projection cs ON cs.concept_id = a.concept_id"
        + " WHERE a.assigned_by_user_id = ? AND ((a.organisation_id IS NOT NULL AND " + school
        + ") OR (a.coach_relationship_id IS NOT NULL AND " + coach + "))"
        + " ORDER BY a.created_at DESC, a.learning_activity_id DESC LIMIT ? OFFSET ?",
        ActivityService::map, userId, limit, offset);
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
    UUID assigner = row.getObject("assigned_by_user_id", UUID.class);
    return new LearningActivity(row.getObject("learning_activity_id", UUID.class),
        row.getObject("learner_id", UUID.class), row.getString("activity_type"),
        row.getObject("concept_id", UUID.class), row.getObject("resource_id", UUID.class),
        row.getString("status"), instant(row, "started_at"), instant(row, "completed_at"),
        instant(row, "created_at"), session, assigner == null ? null
            : new LearningActivity.Assignment(row.getObject("organisation_id", UUID.class),
                row.getObject("coach_relationship_id", UUID.class), assigner));
  }

  private static Instant instant(ResultSet row, String column) throws SQLException {
    Timestamp value = row.getTimestamp(column);
    return value == null ? null : value.toInstant();
  }
}
