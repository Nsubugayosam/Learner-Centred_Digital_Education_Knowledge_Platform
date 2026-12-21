package com.nilechainlabs.learning.assessment.assembly;

import com.nilechainlabs.learning.access.EducatorScopeService;
import com.nilechainlabs.learning.assessment.web.AssessmentRequestException;
import com.nilechainlabs.learning.kafka.LearningEventWriter;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Private author-owned assembly; publication is a one-way status change, never a deletion. */
@Service
public class AssessmentService {
  private final JdbcTemplate jdbc;
  private final LearningEventWriter events;
  private final EducatorScopeService scope;

  /** Uses Learning's own scope projections for organisation-scoped assessments (ADR 0007). */
  public AssessmentService(JdbcTemplate jdbc, LearningEventWriter events,
      EducatorScopeService scope) {
    this.jdbc = jdbc;
    this.events = events;
    this.scope = scope;
  }

  /** Status, timestamps and ownership are server-controlled, never accepted from the request. */
  @Transactional
  public AssessmentModels.Assessment create(UUID author, AssessmentModels.Create request) {
    AssessmentModels.AccessPolicy policy = request.accessPolicy() == null
        ? AssessmentModels.AccessPolicy.OPEN : request.accessPolicy();
    boolean scoped = policy == AssessmentModels.AccessPolicy.ORGANISATION_SCOPED;
    if (scoped != (request.organisationId() != null)) {
      throw new AssessmentRequestException(400, "INVALID_ACCESS_POLICY",
          "organisationId is required for, and only for, ORGANISATION_SCOPED");
    }
    // ADR 0007: the author must teach in that organisation; the permission alone is not enough.
    if (scoped && !scope.teachesIn(author, request.organisationId())) {
      throw new AssessmentRequestException(404, "ORGANISATION_NOT_IN_SCOPE",
          "You do not teach in that organisation");
    }
    UUID assessmentId = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO assessment_assessments
          (assessment_id, title, assessment_type, created_by_user_id, access_policy,
           organisation_id)
        VALUES (?, ?, ?, ?, ?, ?)
        """, assessmentId, request.title().strip(), request.assessmentType().name(), author,
        policy.name(), request.organisationId());
    return findOwned(author, assessmentId);
  }

  /** Explicit author scoping applies even when another user has the same create permission. */
  @Transactional(readOnly = true)
  public List<AssessmentModels.Assessment> list(UUID author, int limit, int offset) {
    validatePage(limit, offset);
    return jdbc.query("""
        SELECT * FROM assessment_assessments
        WHERE created_by_user_id=? ORDER BY created_at DESC, assessment_id LIMIT ? OFFSET ?
        """, AssessmentService::mapAssessment, author, limit, offset);
  }

  @Transactional(readOnly = true)
  public AssessmentModels.Assessment get(UUID author, UUID assessmentId) {
    return findOwned(author, assessmentId);
  }

  /** Only a DRAFT assessment may gain items; the question must already belong to this author. */
  @Transactional
  public void addItem(UUID author, UUID assessmentId, AssessmentModels.AddItem request) {
    AssessmentModels.Assessment assessment = findOwned(author, assessmentId);
    if (!"DRAFT".equals(assessment.status())) {
      throw new AssessmentRequestException(409, "ALREADY_PUBLISHED",
          "Published assessments cannot be changed");
    }
    Integer ownedQuestion = jdbc.queryForObject("""
        SELECT count(*) FROM assessment_questions WHERE question_id=? AND created_by_user_id=?
        """, Integer.class, request.questionId(), author);
    if (ownedQuestion == null || ownedQuestion == 0) {
      throw new AssessmentRequestException(404, "QUESTION_NOT_FOUND",
          "Question not found for this author");
    }
    Integer nextPosition = jdbc.queryForObject("""
        SELECT coalesce(max(item_position), 0) + 1 FROM assessment_assessment_items
        WHERE assessment_id=?
        """, Integer.class, assessmentId);
    try {
      jdbc.update("""
          INSERT INTO assessment_assessment_items (assessment_id, question_id, item_position)
          VALUES (?, ?, ?)
          """, assessmentId, request.questionId(), nextPosition);
    } catch (DuplicateKeyException alreadyLinked) {
      throw new AssessmentRequestException(409, "ALREADY_IN_ASSESSMENT",
          "Question is already in this assessment");
    }
  }

  /** Returns the assessment's items only when the caller owns it; otherwise fails closed. */
  @Transactional(readOnly = true)
  public List<AssessmentModels.Item> listItems(UUID author, UUID assessmentId) {
    findOwned(author, assessmentId);
    return jdbc.query("""
        SELECT question_id, item_position FROM assessment_assessment_items
        WHERE assessment_id=? ORDER BY item_position
        """, (row, index) -> new AssessmentModels.Item(
            row.getObject("question_id", UUID.class), row.getInt("item_position")), assessmentId);
  }

  /** At least one item is required; publication is one-way and makes items immutable. */
  @Transactional
  public AssessmentModels.Assessment publish(UUID author, UUID assessmentId) {
    AssessmentModels.Assessment assessment = findOwned(author, assessmentId);
    if ("PUBLISHED".equals(assessment.status())) {
      throw new AssessmentRequestException(409, "ALREADY_PUBLISHED",
          "Assessment is already published");
    }
    Integer itemCount = jdbc.queryForObject("""
        SELECT count(*) FROM assessment_assessment_items WHERE assessment_id=?
        """, Integer.class, assessmentId);
    if (itemCount == null || itemCount == 0) {
      throw new AssessmentRequestException(409, "NO_ITEMS", "Assessment has no items to publish");
    }
    if (assessment.accessPolicy() == AssessmentModels.AccessPolicy.ORGANISATION_SCOPED
        && !scope.teachesIn(author, assessment.organisationId())) {
      throw new AssessmentRequestException(409, "NO_TEACHING_SCOPE",
          "You no longer teach in that organisation");
    }
    jdbc.update("""
        UPDATE assessment_assessments SET status='PUBLISHED', published_at=CURRENT_TIMESTAMP
        WHERE assessment_id=?
        """, assessmentId);
    events.fact("AssessmentPublished", "Assessment", assessmentId, Instant.now(),
        Map.of("assessmentId", assessmentId, "assessmentType", assessment.assessmentType().name(),
            "itemCount", itemCount));
    return findOwned(author, assessmentId);
  }

  private AssessmentModels.Assessment findOwned(UUID author, UUID assessmentId) {
    try {
      return jdbc.queryForObject("""
          SELECT * FROM assessment_assessments WHERE assessment_id=? AND created_by_user_id=?
          """, AssessmentService::mapAssessment, assessmentId, author);
    } catch (EmptyResultDataAccessException notFound) {
      throw new AssessmentRequestException(404, "ASSESSMENT_NOT_FOUND", "Assessment not found");
    }
  }

  private void validatePage(int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new AssessmentRequestException(400, "INVALID_PAGE", "Invalid page");
    }
  }

  private static AssessmentModels.Assessment mapAssessment(ResultSet row, int index)
      throws SQLException {
    Timestamp publishedAt = row.getTimestamp("published_at");
    return new AssessmentModels.Assessment(row.getObject("assessment_id", UUID.class),
        row.getString("title"), AssessmentModels.Type.valueOf(row.getString("assessment_type")),
        row.getString("status"), row.getObject("created_by_user_id", UUID.class),
        row.getTimestamp("created_at").toInstant(),
        publishedAt == null ? null : publishedAt.toInstant(),
        AssessmentModels.AccessPolicy.valueOf(row.getString("access_policy")),
        row.getObject("organisation_id", UUID.class));
  }
}
