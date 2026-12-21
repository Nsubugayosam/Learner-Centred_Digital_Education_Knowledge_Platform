package com.nilechainlabs.learning.revision;

import com.nilechainlabs.learning.kafka.LearningEventWriter;
import com.nilechainlabs.learning.service.CurrentLearner;
import com.nilechainlabs.learning.web.LearningRequestException;
import jakarta.validation.constraints.NotNull;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SR-LNG-009: explicit independent revision, without inferred gaps or automatic reminders. */
@Service
public class RevisionService {
  private final JdbcTemplate jdbc;
  private final CurrentLearner learners;
  private final LearningEventWriter events;

  /** Owns only revision state and its publication intent in Learning. */
  public RevisionService(JdbcTemplate jdbc, CurrentLearner learners, LearningEventWriter events) {
    this.jdbc = jdbc;
    this.learners = learners;
    this.events = events;
  }

  /** A concept reference records the learner's intention; it grants no content access. */
  public record Request(@NotNull UUID conceptId, @NotNull Instant scheduledAt) {}

  /** Completed revision is self-reported participation, not a mastery result. */
  public record Revision(UUID id, UUID learnerId, UUID conceptId, Instant scheduledAt,
      String status, Instant createdAt, Instant completedAt) {}

  /** Learner-selected schedule may already be due; a person can choose to revise immediately. */
  @Transactional
  public Revision schedule(UUID user, Request request) {
    if (request.scheduledAt().isBefore(Instant.parse("0001-01-01T00:00:00Z"))
        || request.scheduledAt().isAfter(Instant.parse("9999-12-31T23:59:59Z"))) {
      throw new LearningRequestException(400, "INVALID_SCHEDULE", "Invalid revision date");
    }
    UUID learner = learners.learnerFor(user);
    Revision revision = jdbc.queryForObject("""
        INSERT INTO revision_activities(revision_activity_id, learner_id, concept_id, scheduled_at)
        VALUES (?, ?, ?, ?) RETURNING *
        """, RevisionService::map, UUID.randomUUID(), learner, request.conceptId(),
        Timestamp.from(request.scheduledAt()));
    events.fact("RevisionScheduled", "RevisionActivity", revision.id(), revision.createdAt(),
        Map.of("revisionActivityId", revision.id(), "learnerId", learner,
            "conceptId", revision.conceptId(), "scheduledAt", revision.scheduledAt().toString()));
    return revision;
  }

  /** Lists only the current learner's revision schedule, in bounded pages. */
  @Transactional(readOnly = true)
  public List<Revision> list(UUID user, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new LearningRequestException(400, "INVALID_PAGE", "Invalid revision page");
    }
    return jdbc.query("""
        SELECT * FROM revision_activities WHERE learner_id=?
        ORDER BY scheduled_at, revision_activity_id LIMIT ? OFFSET ?
        """, RevisionService::map, learners.learnerFor(user), limit, offset);
  }

  /** Locks state and queues a single completion fact, including under repeated concurrent calls. */
  @Transactional
  public Revision complete(UUID user, UUID id) {
    UUID learner = learners.learnerFor(user);
    List<Revision> found = jdbc.query("""
        SELECT * FROM revision_activities WHERE revision_activity_id=? AND learner_id=? FOR UPDATE
        """, RevisionService::map, id, learner);
    if (found.isEmpty()) {
      throw new LearningRequestException(404, "REVISION_NOT_FOUND", "Revision activity not found");
    }
    if (found.getFirst().status().equals("COMPLETED")) {
      return found.getFirst();
    }
    Revision revision = jdbc.queryForObject("""
        UPDATE revision_activities SET status='COMPLETED', completed_at=clock_timestamp()
        WHERE revision_activity_id=? RETURNING *
        """, RevisionService::map, id);
    events.fact("RevisionCompleted", "RevisionActivity", id, revision.completedAt(),
        Map.of("revisionActivityId", id, "learnerId", learner, "conceptId", revision.conceptId(),
            "completedAt", revision.completedAt().toString()));
    return revision;
  }

  private static Revision map(ResultSet row, int index) throws SQLException {
    Timestamp completed = row.getTimestamp("completed_at");
    return new Revision(row.getObject("revision_activity_id", UUID.class),
        row.getObject("learner_id", UUID.class), row.getObject("concept_id", UUID.class),
        row.getTimestamp("scheduled_at").toInstant(), row.getString("status"),
        row.getTimestamp("created_at").toInstant(),
        completed == null ? null : completed.toInstant());
  }
}
