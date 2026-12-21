package com.nilechainlabs.learning.assessment.attempt;

import com.nilechainlabs.learning.access.EducatorScopeService;
import com.nilechainlabs.learning.assessment.web.AssessmentRequestException;
import com.nilechainlabs.learning.kafka.LearningEventWriter;
import com.nilechainlabs.learning.service.CurrentLearner;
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

/**
 * OPEN attempt-access policy (owner-approved): an authenticated user with a valid learner profile
 * may attempt any PUBLISHED assessment, with no organisation/educator/coaching relationship
 * required. Authoring ownership of the assessment definition is unaffected by this policy —
 * publication changes learner attempt access only, never who may edit or republish it.
 */
@Service
public class AttemptService {
  private static final String SUMMARY = "SELECT * FROM assessment_attempts";
  // ADR 0007: OPEN, or ORGANISATION_SCOPED and this learner is taught by the author there.
  private static final String AUDIENCE = "(a.access_policy = 'OPEN' OR (a.access_policy = "
      + "'ORGANISATION_SCOPED' AND " + EducatorScopeService.TAUGHT_LEARNER.formatted(
          "a.organisation_id", "a.created_by_user_id", "CAST(? AS uuid)") + "))";
  private final JdbcTemplate jdbc;
  private final CurrentLearner learners;
  private final LearningEventWriter events;

  /** Reuses the shared learner projection and outbox; introduces no new infrastructure. */
  public AttemptService(JdbcTemplate jdbc, CurrentLearner learners, LearningEventWriter events) {
    this.jdbc = jdbc;
    this.learners = learners;
    this.events = events;
  }

  /**
   * Safe discovery view only; no author identity and no answer-key fields are ever included.
   * OPEN assessments for everyone; ORGANISATION_SCOPED ones only for a learner the author teaches
   * there (ADR 0007). A user without a learner profile yet sees OPEN ones only.
   */
  @Transactional(readOnly = true)
  public List<AttemptModels.OpenAssessment> openAssessments(UUID user, int limit, int offset) {
    page(limit, offset);
    List<UUID> learner = jdbc.queryForList(
        "SELECT learner_id FROM learner_projections WHERE user_id = ?", UUID.class, user);
    return jdbc.query("""
        SELECT a.assessment_id, a.title, a.assessment_type,
          (SELECT count(*) FROM assessment_assessment_items i WHERE i.assessment_id=a.assessment_id)
            AS item_count
        FROM assessment_assessments a WHERE a.status='PUBLISHED' AND
        """ + AUDIENCE + " ORDER BY a.published_at DESC, a.assessment_id LIMIT ? OFFSET ?",
        (row, index) -> new AttemptModels.OpenAssessment(
            row.getObject("assessment_id", UUID.class), row.getString("title"),
            row.getString("assessment_type"), row.getInt("item_count")),
        learner.isEmpty() ? null : learner.getFirst(), limit, offset);
  }

  /** Idempotent resume while STARTED; one attempt per learner per assessment (unresolved rule). */
  @Transactional
  public AttemptModels.Detail start(UUID user, UUID assessmentId) {
    UUID learner = learners.learnerFor(user);
    List<Integer> itemCounts = jdbc.queryForList("""
        SELECT (SELECT count(*) FROM assessment_assessment_items i
          WHERE i.assessment_id=a.assessment_id)
        FROM assessment_assessments a WHERE a.assessment_id=? AND a.status='PUBLISHED' AND
        """ + AUDIENCE, Integer.class, assessmentId, learner);
    if (itemCounts.isEmpty()) {
      throw error(404, "ASSESSMENT_NOT_FOUND", "Assessment not found");
    }
    List<UUID> existing = jdbc.queryForList("""
        SELECT attempt_id FROM assessment_attempts WHERE learner_id=? AND assessment_id=?
        """, UUID.class, learner, assessmentId);
    if (!existing.isEmpty()) {
      AttemptModels.Attempt attempt = owned(learner, existing.getFirst());
      if (!"STARTED".equals(attempt.status())) {
        throw error(409, "ATTEMPT_ALREADY_SUBMITTED",
            "This assessment has already been attempted");
      }
      return detail(attempt);
    }
    UUID attemptId = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO assessment_attempts (attempt_id, assessment_id, learner_id, maximum_score)
        VALUES (?, ?, ?, ?)
        """, attemptId, assessmentId, learner, itemCounts.getFirst());
    events.fact("SubmissionStarted", "AssessmentAttempt", attemptId, Instant.now(),
        Map.of("attemptId", attemptId, "assessmentId", assessmentId, "learnerId", learner));
    return detail(owned(learner, attemptId));
  }

  @Transactional(readOnly = true)
  public AttemptModels.Detail get(UUID user, UUID attemptId) {
    return detail(owned(learners.learnerFor(user), attemptId));
  }

  /** The learner's own attempts across every assessment, most recent first. */
  @Transactional(readOnly = true)
  public List<AttemptModels.Attempt> history(UUID user, int limit, int offset) {
    page(limit, offset);
    return jdbc.query(SUMMARY
        + " WHERE learner_id=? ORDER BY started_at DESC, attempt_id LIMIT ? OFFSET ?",
        AttemptService::summary, learners.learnerFor(user), limit, offset);
  }

  /** Autosave: the latest answer per item replaces any earlier one while the attempt is open. */
  @Transactional
  public void answer(UUID user, UUID attemptId, AttemptModels.AnswerRequest request) {
    AttemptModels.Attempt attempt = owned(learners.learnerFor(user), attemptId);
    if (!"STARTED".equals(attempt.status())) {
      throw error(409, "ATTEMPT_CLOSED", "This attempt can no longer be changed");
    }
    List<UUID> inAssessment = jdbc.queryForList("""
        SELECT question_id FROM assessment_assessment_items
        WHERE assessment_id=? AND question_id=?
        """, UUID.class, attempt.assessmentId(), request.questionId());
    if (inAssessment.isEmpty()) {
      throw error(404, "ITEM_NOT_FOUND", "Item not found in this assessment");
    }
    String answer = request.answer().strip();
    if (!answer.matches("-?[0-9]{1,12}(\\.[0-9]{1,8})?")) {
      throw error(400, "INVALID_ANSWER", "Enter a number with at most eight decimal places");
    }
    jdbc.update("""
        INSERT INTO assessment_attempt_responses (attempt_id, question_id, answer)
        VALUES (?, ?, ?)
        ON CONFLICT (attempt_id, question_id) DO UPDATE
          SET answer=EXCLUDED.answer, answered_at=CURRENT_TIMESTAMP
        """, attemptId, request.questionId(), answer);
  }

  /** Every item must be answered; grading is automatic for this slice's numeric-only questions. */
  @Transactional
  public AttemptModels.Detail submit(UUID user, UUID attemptId) {
    UUID learner = learners.learnerFor(user);
    AttemptModels.Attempt attempt = owned(learner, attemptId);
    if (!"STARTED".equals(attempt.status())) {
      throw error(409, "ATTEMPT_CLOSED", "This attempt can no longer be changed");
    }
    int answered = jdbc.queryForObject(
        "SELECT count(*) FROM assessment_attempt_responses WHERE attempt_id=?",
        Integer.class, attemptId);
    if (answered != attempt.maximumScore()) {
      throw error(409, "ATTEMPT_INCOMPLETE", "Answer every question before submitting");
    }
    Instant now = Instant.now();
    jdbc.update("""
        UPDATE assessment_attempts SET status='SUBMITTED', submitted_at=? WHERE attempt_id=?
        """, Timestamp.from(now), attemptId);
    events.fact("SubmissionCompleted", "AssessmentAttempt", attemptId, now, Map.of(
        "attemptId", attemptId, "assessmentId", attempt.assessmentId(), "learnerId", learner));
    int score = grade(attemptId);
    jdbc.update("""
        UPDATE assessment_attempts SET status='GRADED', graded_at=?, score=? WHERE attempt_id=?
        """, Timestamp.from(now), score, attemptId);
    Map<String, Object> outcome = new LinkedHashMap<>();
    outcome.put("attemptId", attemptId);
    outcome.put("assessmentId", attempt.assessmentId());
    outcome.put("learnerId", learner);
    outcome.put("score", score);
    outcome.put("maximumScore", attempt.maximumScore());
    // CHG-049 (RISK-023), additive to version 1: the same marks broken down by each question's
    // concept, so Learner Progress can interpret them per concept. It sums to score/maximumScore.
    outcome.put("conceptResults", conceptResults(attemptId));
    events.fact("AssessmentMarked", "AssessmentAttempt", attemptId, now, outcome);
    // Result release is immediate/automatic in this phase (ADR 0003); a future policy may
    // separate "marked" from "released", at which point this fact moves to that later point.
    events.fact("ResultPublished", "AssessmentAttempt", attemptId, now, outcome);
    return detail(owned(learner, attemptId));
  }

  /** Compares each response against its question's single version; never exposes the key itself. */
  private int grade(UUID attemptId) {
    jdbc.update("""
        UPDATE assessment_attempt_responses r SET correct = (r.answer::numeric = v.expected_answer)
        FROM assessment_question_versions v
        WHERE v.question_id = r.question_id AND v.version_number = 1 AND r.attempt_id = ?
        """, attemptId);
    return jdbc.queryForObject("""
        SELECT count(*) FROM assessment_attempt_responses WHERE attempt_id=? AND correct
        """, Integer.class, attemptId);
  }

  /** One mark per item, grouped by the concept each question assesses (stable order). */
  private List<Map<String, Object>> conceptResults(UUID attemptId) {
    return jdbc.query("""
        SELECT q.concept_id, count(*) FILTER (WHERE r.correct) AS score, count(*) AS maximum_score
        FROM assessment_attempt_responses r
        JOIN assessment_questions q ON q.question_id = r.question_id
        WHERE r.attempt_id = ? GROUP BY q.concept_id ORDER BY q.concept_id
        """, (row, index) -> {
          Map<String, Object> result = new LinkedHashMap<>();
          result.put("conceptId", row.getObject("concept_id", UUID.class));
          result.put("score", row.getInt("score"));
          result.put("maximumScore", row.getInt("maximum_score"));
          return result;
        }, attemptId);
  }

  private AttemptModels.Attempt owned(UUID learner, UUID attemptId) {
    List<AttemptModels.Attempt> found = jdbc.query(
        SUMMARY + " WHERE attempt_id=? AND learner_id=?", AttemptService::summary,
        attemptId, learner);
    if (found.isEmpty()) {
      throw error(404, "ATTEMPT_NOT_FOUND", "Attempt not found");
    }
    return found.getFirst();
  }

  private AttemptModels.Detail detail(AttemptModels.Attempt attempt) {
    boolean graded = "GRADED".equals(attempt.status());
    List<AttemptModels.Item> items = jdbc.query("""
        SELECT i.question_id, i.item_position, v.prompt, r.answer, r.correct
        FROM assessment_assessment_items i
        JOIN assessment_question_versions v ON v.question_id=i.question_id AND v.version_number=1
        LEFT JOIN assessment_attempt_responses r
          ON r.attempt_id=? AND r.question_id=i.question_id
        WHERE i.assessment_id=? ORDER BY i.item_position
        """, (row, index) -> new AttemptModels.Item(row.getObject("question_id", UUID.class),
            row.getInt("item_position"), row.getString("prompt"), row.getString("answer"),
            graded ? row.getObject("correct", Boolean.class) : null),
        attempt.id(), attempt.assessmentId());
    return new AttemptModels.Detail(attempt, items);
  }

  private static AttemptModels.Attempt summary(ResultSet row, int index) throws SQLException {
    Timestamp submitted = row.getTimestamp("submitted_at");
    Timestamp graded = row.getTimestamp("graded_at");
    return new AttemptModels.Attempt(row.getObject("attempt_id", UUID.class),
        row.getObject("assessment_id", UUID.class), row.getString("status"),
        row.getTimestamp("started_at").toInstant(),
        submitted == null ? null : submitted.toInstant(),
        graded == null ? null : graded.toInstant(), row.getObject("score", Integer.class),
        row.getInt("maximum_score"));
  }

  private static void page(int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw error(400, "INVALID_PAGE", "Invalid page");
    }
  }

  private static AssessmentRequestException error(int status, String code, String message) {
    return new AssessmentRequestException(status, code, message);
  }
}
