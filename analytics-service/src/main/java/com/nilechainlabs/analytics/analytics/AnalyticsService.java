package com.nilechainlabs.analytics.analytics;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nilechainlabs.analytics.web.AnalyticsRequestException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Derived analytics (FR-142 to FR-145). A learner sees only their own summary; an organisation's
 * admins see aggregates of its learners; platform views need ANALYTICS:VIEW. Every aggregate over
 * fewer learners than the configured minimum is suppressed, so a small group cannot be read as
 * individuals (docs/platform/10 sections 116-117). Nothing here is authoritative: progress, marks
 * and memberships stay with their owners.
 */
@Service
public class AnalyticsService {
  private static final String WINDOW = "occurred_at >= CURRENT_TIMESTAMP - INTERVAL '30 days'";
  private final JdbcTemplate jdbc;
  private final int minimumGroup;

  /** Wires the owning-schema database and the small-group threshold. */
  public AnalyticsService(JdbcTemplate jdbc,
      @Value("${analytics.minimum-group-size:5}") int minimumGroup) {
    this.jdbc = jdbc;
    this.minimumGroup = minimumGroup;
  }

  /** A learner's own last 30 days. */
  public record LearnerSummary(int practiceCompleted, int revisionCompleted,
      int activitiesCompleted, int assessmentsMarked, int resourcesOpened, int activeDays) {}

  /** An organisation's last 30 days; counts are absent when suppressed. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record OrganisationSummary(int learnerCount, boolean suppressed, Integer activeLearners,
      Integer practiceCompleted, Integer assessmentsMarked, Integer resourcesOpened) {}

  /** One assessment across its learners. */
  public record AssessmentMetric(UUID assessmentId, int learners, int averagePercent) {}

  /** One resource across its learners. */
  public record ResourceMetric(UUID resourceId, int learners) {}

  /** Idempotent per source event, so replay and redelivery never double-count. */
  @Transactional
  public void recordActivity(UUID sourceEventId, UUID learnerId, String activity, UUID referenceId,
      Integer score, Integer maximumScore, Instant occurredAt) {
    jdbc.update("""
        INSERT INTO activity_facts (source_event_id, learner_id, activity, reference_id, score,
          maximum_score, occurred_at)
        VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT (source_event_id) DO NOTHING
        """, sourceEventId, learnerId, activity, referenceId, score, maximumScore,
        Timestamp.from(occurredAt));
  }

  /** Idempotent; a membership already ended stays ended. */
  @Transactional
  public void membershipCreated(UUID membershipId, UUID organisationId, String role, UUID userId,
      UUID learnerId) {
    jdbc.update("""
        INSERT INTO organisation_memberships
          (membership_id, organisation_id, membership_role, user_id, learner_id)
        VALUES (?, ?, ?, ?, ?) ON CONFLICT (membership_id) DO NOTHING
        """, membershipId, organisationId, role, userId, learnerId);
  }

  /** Order-tolerant: an Ended that arrives first still blocks a later Created. */
  @Transactional
  public void membershipEnded(UUID membershipId, UUID organisationId, String role, UUID userId,
      UUID learnerId) {
    jdbc.update("""
        INSERT INTO organisation_memberships
          (membership_id, organisation_id, membership_role, user_id, learner_id, ended)
        VALUES (?, ?, ?, ?, ?, TRUE)
        ON CONFLICT (membership_id) DO UPDATE SET ended = TRUE
        """, membershipId, organisationId, role, userId, learnerId);
  }

  /** The caller's own summary; anyone else's looks like an unknown learner. */
  public LearnerSummary learner(UUID userId, UUID learnerId) {
    Integer own = jdbc.queryForObject("SELECT count(*) FROM learner_projections "
        + "WHERE user_id = ? AND learner_id = ?", Integer.class, userId, learnerId);
    if (own == null || own == 0) {
      throw new AnalyticsRequestException(404, "NOT_FOUND", "Learner summary not available");
    }
    return jdbc.queryForObject("""
        SELECT count(*) FILTER (WHERE activity = 'PRACTICE') AS practice,
          count(*) FILTER (WHERE activity = 'REVISION') AS revision,
          count(*) FILTER (WHERE activity = 'ACTIVITY') AS activities,
          count(*) FILTER (WHERE activity = 'ASSESSMENT') AS assessments,
          count(*) FILTER (WHERE activity = 'RESOURCE_OPENED') AS resources,
          count(DISTINCT (occurred_at AT TIME ZONE 'UTC')::date) AS days
        FROM activity_facts WHERE learner_id = ? AND
        """ + WINDOW, (row, index) -> new LearnerSummary(row.getInt("practice"),
        row.getInt("revision"), row.getInt("activities"), row.getInt("assessments"),
        row.getInt("resources"), row.getInt("days")), learnerId);
  }

  /** For an ACTIVE admin of the organisation only; others get the same 404 as an unknown one. */
  public OrganisationSummary organisation(UUID userId, UUID organisationId) {
    Integer admin = jdbc.queryForObject("SELECT count(*) FROM organisation_memberships WHERE "
        + "organisation_id = ? AND user_id = ? AND membership_role = 'ORG_ADMIN' AND NOT ended",
        Integer.class, organisationId, userId);
    if (admin == null || admin == 0) {
      throw new AnalyticsRequestException(404, "NOT_FOUND", "Organisation not available");
    }
    Integer learners = jdbc.queryForObject("SELECT count(DISTINCT learner_id) FROM "
        + "organisation_memberships WHERE organisation_id = ? AND membership_role = 'LEARNER' "
        + "AND NOT ended", Integer.class, organisationId);
    int learnerCount = learners == null ? 0 : learners;
    if (learnerCount < minimumGroup) {
      return new OrganisationSummary(learnerCount, true, null, null, null, null);
    }
    return jdbc.queryForObject("""
        SELECT count(DISTINCT f.learner_id) AS active,
          count(*) FILTER (WHERE f.activity = 'PRACTICE') AS practice,
          count(*) FILTER (WHERE f.activity = 'ASSESSMENT') AS assessments,
          count(*) FILTER (WHERE f.activity = 'RESOURCE_OPENED') AS resources
        FROM activity_facts f
        WHERE f.learner_id IN (SELECT learner_id FROM organisation_memberships
            WHERE organisation_id = ? AND membership_role = 'LEARNER' AND NOT ended)
          AND f.
        """ + WINDOW, (row, index) -> new OrganisationSummary(learnerCount, false,
        row.getInt("active"), row.getInt("practice"), row.getInt("assessments"),
        row.getInt("resources")), organisationId);
  }

  /** Platform view: assessments with enough learners to report on. */
  public List<AssessmentMetric> assessments() {
    return jdbc.query("""
        SELECT reference_id, count(DISTINCT learner_id) AS learners,
          round(100.0 * sum(score) / NULLIF(sum(maximum_score), 0))::int AS average_percent
        FROM activity_facts WHERE activity = 'ASSESSMENT' AND reference_id IS NOT NULL
        GROUP BY reference_id HAVING count(DISTINCT learner_id) >= ?
        ORDER BY learners DESC, reference_id LIMIT 100
        """, (row, index) -> new AssessmentMetric(row.getObject("reference_id", UUID.class),
        row.getInt("learners"), row.getInt("average_percent")), minimumGroup);
  }

  /** Platform view: resources with enough learners to report on. */
  public List<ResourceMetric> resources() {
    return jdbc.query("""
        SELECT reference_id, count(DISTINCT learner_id) AS learners
        FROM activity_facts WHERE activity = 'RESOURCE_OPENED' AND reference_id IS NOT NULL
        GROUP BY reference_id HAVING count(DISTINCT learner_id) >= ?
        ORDER BY learners DESC, reference_id LIMIT 100
        """, (row, index) -> new ResourceMetric(row.getObject("reference_id", UUID.class),
        row.getInt("learners")), minimumGroup);
  }
}
