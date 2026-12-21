package com.nilechainlabs.progress.access;

import com.nilechainlabs.progress.progress.ConceptProgressModels.Progress;
import com.nilechainlabs.progress.web.ProgressRequestException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Relationship-aware access to Concept Progress (SR-ORG-006/007; security doc sections 17-18).
 *
 * <p>A tutor sees a learner's progress only for concepts whose subject is covered by an ACTIVE,
 * unexpired coaching relationship with that learner. The relationship comes from Organisation's
 * events, the concept's subject from Knowledge's events; both are local projections. Role alone
 * never grants access, unknown concepts are denied, and expiry is also checked at read time so a
 * delayed revocation event cannot extend access past an end date.
 */
@Service
public class CoachingAccessService {
  private static final int MAX_LIMIT = 100;
  private final JdbcTemplate jdbc;

  public CoachingAccessService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Idempotent; never resurrects an ended relationship. */
  @Transactional
  public void granted(UUID relationshipId, UUID learnerId, UUID tutorUserId, UUID subjectId,
      LocalDate endDate) {
    jdbc.update("""
        INSERT INTO coaching_access
          (relationship_id, learner_id, tutor_user_id, subject_id, status, end_date)
        VALUES (?, ?, ?, ?, 'ACTIVE', ?) ON CONFLICT (relationship_id) DO NOTHING
        """, relationshipId, learnerId, tutorUserId, subjectId, endDate);
  }

  /** Idempotent and order-tolerant: an Ended that arrives first still blocks a later Created. */
  @Transactional
  public void revoked(UUID relationshipId, UUID learnerId, UUID tutorUserId, UUID subjectId) {
    jdbc.update("""
        INSERT INTO coaching_access
          (relationship_id, learner_id, tutor_user_id, subject_id, status)
        VALUES (?, ?, ?, ?, 'ENDED')
        ON CONFLICT (relationship_id) DO UPDATE SET status = 'ENDED', updated_at = CURRENT_TIMESTAMP
        """, relationshipId, learnerId, tutorUserId, subjectId);
  }

  /** A concept's subject is fixed once published, so a repeat is a no-op. */
  @Transactional
  public void conceptPublished(UUID conceptId, UUID subjectId) {
    jdbc.update("""
        INSERT INTO concept_subjects (concept_id, subject_id) VALUES (?, ?)
        ON CONFLICT (concept_id) DO NOTHING
        """, conceptId, subjectId);
  }

  /** Idempotent; an enrolment ended by a later MembershipEnded is never re-activated. */
  @Transactional
  public void enrolled(UUID enrolmentId, UUID organisationId, UUID classId, UUID learnerId) {
    jdbc.update("""
        INSERT INTO class_enrolments (enrolment_id, organisation_id, class_id, learner_id, status)
        VALUES (?, ?, ?, ?, 'ACTIVE') ON CONFLICT (enrolment_id) DO NOTHING
        """, enrolmentId, organisationId, classId, learnerId);
  }

  /** Idempotent; an assignment ended by a later MembershipEnded is never re-activated. */
  @Transactional
  public void assigned(UUID assignmentId, UUID organisationId, UUID classId, UUID educatorUserId,
      UUID subjectId) {
    jdbc.update("""
        INSERT INTO teaching_assignments
          (assignment_id, organisation_id, class_id, educator_user_id, subject_id, status)
        VALUES (?, ?, ?, ?, ?, 'ACTIVE') ON CONFLICT (assignment_id) DO NOTHING
        """, assignmentId, organisationId, classId, educatorUserId, subjectId);
  }

  /** Leaving an organisation ends the learner's enrolments or the educator's assignments in it. */
  @Transactional
  public void membershipEnded(UUID organisationId, String role, UUID userId, UUID learnerId) {
    if ("LEARNER".equals(role) && learnerId != null) {
      jdbc.update("UPDATE class_enrolments SET status = 'ENDED', updated_at = CURRENT_TIMESTAMP "
          + "WHERE organisation_id = ? AND learner_id = ? AND status = 'ACTIVE'", organisationId,
          learnerId);
    } else if ("EDUCATOR".equals(role) && userId != null) {
      jdbc.update("UPDATE teaching_assignments SET status = 'ENDED', "
          + "updated_at = CURRENT_TIMESTAMP WHERE organisation_id = ? AND educator_user_id = ? "
          + "AND status = 'ACTIVE'", organisationId, userId);
    }
  }

  // The subjects this educator may see for this learner: an ACTIVE, unexpired coaching
  // relationship, or an ACTIVE teaching assignment to a class the learner is ACTIVELY enrolled in.
  private static final String SCOPE = """
      WITH scope AS (
        SELECT ca.subject_id FROM coaching_access ca
        WHERE ca.tutor_user_id = ? AND ca.learner_id = ? AND ca.status = 'ACTIVE'
          AND (ca.end_date IS NULL OR ca.end_date > (CURRENT_TIMESTAMP AT TIME ZONE 'UTC')::date)
        UNION
        SELECT ta.subject_id FROM teaching_assignments ta
        JOIN class_enrolments ce ON ce.class_id = ta.class_id AND ce.status = 'ACTIVE'
        WHERE ta.educator_user_id = ? AND ce.learner_id = ? AND ta.status = 'ACTIVE')
      """;

  /** Progress a tutor or teacher may see; no live relationship looks like an unknown learner. */
  public List<Progress> progressForTutor(UUID tutorUserId, UUID learnerId, int limit, int offset) {
    if (limit < 1 || limit > MAX_LIMIT || offset < 0) {
      throw new ProgressRequestException(400, "INVALID_PAGINATION", "Invalid page request");
    }
    Boolean related = jdbc.queryForObject(SCOPE + "SELECT EXISTS (SELECT 1 FROM scope)",
        Boolean.class, tutorUserId, learnerId, tutorUserId, learnerId);
    if (!Boolean.TRUE.equals(related)) {
      throw new ProgressRequestException(404, "NOT_FOUND", "Learner progress not available");
    }
    return jdbc.query(SCOPE + """
        SELECT cp.concept_id, cp.status, cp.model_version, cp.evidence_count, cp.correct_total,
               cp.possible_total, cp.updated_at
        FROM concept_progress cp
        WHERE cp.learner_id = ? AND EXISTS (
          SELECT 1 FROM concept_subjects cs JOIN scope s ON s.subject_id = cs.subject_id
          WHERE cs.concept_id = cp.concept_id)
        ORDER BY cp.updated_at DESC, cp.concept_id LIMIT ? OFFSET ?
        """, (row, index) -> new Progress(row.getObject("concept_id", UUID.class),
        row.getString("status"), row.getInt("model_version"), row.getInt("evidence_count"),
        row.getInt("correct_total"), row.getInt("possible_total"),
        row.getTimestamp("updated_at").toInstant()), tutorUserId, learnerId, tutorUserId,
        learnerId, learnerId, limit, offset);
  }
}
