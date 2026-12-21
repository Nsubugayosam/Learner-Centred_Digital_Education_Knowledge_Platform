package com.nilechainlabs.learning.access;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Local relationship projections for assigning learning (SR-LNG-004/005; security doc 15-17, 37).
 *
 * <p>Built only from Organisation's and Knowledge's Kafka facts. An educator may act for a learner
 * only through an ACTIVE teaching assignment to a class the learner is ACTIVELY enrolled in, or an
 * ACTIVE, unexpired coaching relationship, and only for a concept whose subject that assignment or
 * relationship covers. Unknown concepts are outside every scope. Handling is idempotent and an
 * ended relationship or enrolment is never reactivated by a redelivered fact.
 */
@Service
public class EducatorScopeService {
  // Every scope check below repeats these two predicates so reads and checks cannot drift apart.
  public static final String SCHOOL_SCOPE = """
      EXISTS (SELECT 1 FROM teacher_assignment_projection ta
              JOIN class_enrolment_projection ce
                ON ce.class_id = ta.class_id AND ce.status = 'ACTIVE'
              WHERE ta.organisation_id = %1$s AND ta.educator_user_id = %2$s
                AND ta.status = 'ACTIVE' AND ce.learner_id = %3$s AND ta.subject_id = %4$s)
      """;
  public static final String COACH_SCOPE = """
      EXISTS (SELECT 1 FROM coach_relationship_projection cr
              WHERE cr.relationship_id = %1$s AND cr.coach_user_id = %2$s AND cr.status = 'ACTIVE'
                AND cr.learner_id = %3$s AND cr.subject_id = %4$s
                AND (cr.end_date IS NULL
                     OR cr.end_date > (CURRENT_TIMESTAMP AT TIME ZONE 'UTC')::date))
      """;
  // A learner placed (ACTIVE) in any class or cohort the educator ACTIVELY teaches in the
  // organisation, in any subject: the audience of an ORGANISATION_SCOPED assessment (ADR 0007).
  public static final String TAUGHT_LEARNER = """
      EXISTS (SELECT 1 FROM teacher_assignment_projection ta
              JOIN class_enrolment_projection ce
                ON ce.class_id = ta.class_id AND ce.status = 'ACTIVE'
              WHERE ta.organisation_id = %1$s AND ta.educator_user_id = %2$s
                AND ta.status = 'ACTIVE' AND ce.learner_id = %3$s)
      """;
  private final JdbcTemplate jdbc;

  public EducatorScopeService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Idempotent; never resurrects an ended relationship. */
  @Transactional
  public void coachRelationshipCreated(UUID relationshipId, UUID learnerId, UUID coachUserId,
      UUID subjectId, LocalDate endDate) {
    jdbc.update("""
        INSERT INTO coach_relationship_projection
          (relationship_id, learner_id, coach_user_id, subject_id, status, end_date)
        VALUES (?, ?, ?, ?, 'ACTIVE', ?) ON CONFLICT (relationship_id) DO NOTHING
        """, relationshipId, learnerId, coachUserId, subjectId, endDate);
  }

  /** Order-tolerant: an Ended that arrives first still blocks a later Created. */
  @Transactional
  public void coachRelationshipEnded(UUID relationshipId, UUID learnerId, UUID coachUserId,
      UUID subjectId) {
    jdbc.update("""
        INSERT INTO coach_relationship_projection
          (relationship_id, learner_id, coach_user_id, subject_id, status)
        VALUES (?, ?, ?, ?, 'ENDED')
        ON CONFLICT (relationship_id) DO UPDATE SET status = 'ENDED', updated_at = CURRENT_TIMESTAMP
        """, relationshipId, learnerId, coachUserId, subjectId);
  }

  /** Idempotent; an enrolment ended by a later MembershipEnded is never re-activated. */
  @Transactional
  public void learnerEnrolled(UUID enrolmentId, UUID organisationId, UUID classId,
      UUID learnerId) {
    jdbc.update("""
        INSERT INTO class_enrolment_projection
          (enrolment_id, organisation_id, class_id, learner_id, status)
        VALUES (?, ?, ?, ?, 'ACTIVE') ON CONFLICT (enrolment_id) DO NOTHING
        """, enrolmentId, organisationId, classId, learnerId);
  }

  /** Idempotent; an assignment ended by a later MembershipEnded is never re-activated. */
  @Transactional
  public void educatorAssigned(UUID assignmentId, UUID organisationId, UUID classId,
      UUID educatorUserId, UUID subjectId) {
    jdbc.update("""
        INSERT INTO teacher_assignment_projection
          (assignment_id, organisation_id, class_id, educator_user_id, subject_id, status)
        VALUES (?, ?, ?, ?, ?, 'ACTIVE') ON CONFLICT (assignment_id) DO NOTHING
        """, assignmentId, organisationId, classId, educatorUserId, subjectId);
  }

  /** Leaving an organisation ends the learner's enrolments or the educator's assignments in it. */
  @Transactional
  public void membershipEnded(UUID organisationId, String role, UUID userId, UUID learnerId) {
    if ("LEARNER".equals(role) && learnerId != null) {
      jdbc.update("UPDATE class_enrolment_projection SET status = 'ENDED', "
          + "updated_at = CURRENT_TIMESTAMP WHERE organisation_id = ? AND learner_id = ? "
          + "AND status = 'ACTIVE'", organisationId, learnerId);
    } else if ("EDUCATOR".equals(role) && userId != null) {
      jdbc.update("UPDATE teacher_assignment_projection SET status = 'ENDED', "
          + "updated_at = CURRENT_TIMESTAMP WHERE organisation_id = ? AND educator_user_id = ? "
          + "AND status = 'ACTIVE'", organisationId, userId);
    }
  }

  /** A concept's subject is fixed once published, so a repeat is a no-op. */
  @Transactional
  public void conceptPublished(UUID conceptId, UUID subjectId) {
    jdbc.update("""
        INSERT INTO concept_subject_projection (concept_id, subject_id) VALUES (?, ?)
        ON CONFLICT (concept_id) DO NOTHING
        """, conceptId, subjectId);
  }

  /** True only when this educator teaches this concept's subject to a class the learner is in. */
  public boolean teaches(UUID educatorUserId, UUID organisationId, UUID learnerId,
      UUID conceptId) {
    return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM "
        + "concept_subject_projection cs WHERE cs.concept_id = ? AND "
        + SCHOOL_SCOPE.formatted("?", "?", "?", "cs.subject_id") + ")", Boolean.class,
        conceptId, organisationId, educatorUserId, learnerId));
  }

  /** True when the educator holds at least one ACTIVE teaching assignment in the organisation. */
  public boolean teachesIn(UUID educatorUserId, UUID organisationId) {
    return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM "
        + "teacher_assignment_projection WHERE organisation_id = ? AND educator_user_id = ? "
        + "AND status = 'ACTIVE')", Boolean.class, organisationId, educatorUserId));
  }

  /** True only for this live relationship's coach, learner and subject. */
  public boolean coaches(UUID coachUserId, UUID relationshipId, UUID learnerId, UUID conceptId) {
    return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM "
        + "concept_subject_projection cs WHERE cs.concept_id = ? AND "
        + COACH_SCOPE.formatted("?", "?", "?", "cs.subject_id") + ")", Boolean.class,
        conceptId, relationshipId, coachUserId, learnerId));
  }
}
