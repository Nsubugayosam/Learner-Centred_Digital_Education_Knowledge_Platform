package com.nilechainlabs.learning.assessment.question;

import com.nilechainlabs.learning.assessment.web.AssessmentRequestException;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SR-ASM-001: private authoring within learning_schema, separate from Learning practice. */
@Service
public class QuestionService {
  private static final String SELECT = """
      SELECT q.*, v.question_version_id, v.version_number, v.prompt,
        v.expected_answer, v.explanation FROM assessment_questions q
      JOIN assessment_question_versions v ON v.question_id=q.question_id AND v.version_number=1
      """;
  private final JdbcTemplate jdbc;

  public QuestionService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Question and initial version commit together; no partial question is left on failure. */
  @Transactional
  public QuestionModels.Draft create(UUID author, QuestionModels.Create request) {
    String answer = request.expectedAnswer().strip();
    if (!answer.matches("-?[0-9]{1,12}(\\.[0-9]{1,8})?")) {
      throw new AssessmentRequestException(400, "INVALID_ANSWER_KEY", "Invalid numeric answer key");
    }
    UUID questionId = UUID.randomUUID();
    UUID versionId = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO assessment_questions
          (question_id, question_type, concept_id, learning_outcome_id, created_by_user_id, origin)
        VALUES (?, ?, ?, ?, ?, ?)
        """, questionId, request.questionType().name(), request.conceptId(),
        request.learningOutcomeId(), author, request.origin() == null
            ? QuestionModels.Origin.AUTHORED.name() : request.origin().name());
    jdbc.update("""
        INSERT INTO assessment_question_versions
          (question_version_id, question_id, version_number, prompt, expected_answer, explanation)
        VALUES (?, ?, 1, ?, ?, ?)
        """, versionId, questionId, request.prompt().strip(), new BigDecimal(answer),
        request.explanation().strip());
    return jdbc.queryForObject(SELECT + " WHERE q.question_id=? AND q.created_by_user_id=?",
        QuestionService::map, questionId, author);
  }

  /** Explicit author scoping applies even when another user has the same create permission. */
  @Transactional(readOnly = true)
  public List<QuestionModels.Draft> list(UUID author, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new AssessmentRequestException(400, "INVALID_PAGE", "Invalid question page");
    }
    return jdbc.query(SELECT + """
        WHERE q.created_by_user_id=? ORDER BY q.created_at DESC, q.question_id
        LIMIT ? OFFSET ?
        """, QuestionService::map, author, limit, offset);
  }

  private static QuestionModels.Draft map(ResultSet row, int index) throws SQLException {
    return new QuestionModels.Draft(row.getObject("question_id", UUID.class),
        row.getObject("question_version_id", UUID.class), row.getInt("version_number"),
        QuestionModels.Type.valueOf(row.getString("question_type")),
        row.getObject("concept_id", UUID.class), row.getObject("learning_outcome_id", UUID.class),
        row.getString("prompt"),
        row.getBigDecimal("expected_answer").stripTrailingZeros().toPlainString(),
        row.getString("explanation"), row.getString("status"),
        QuestionModels.Origin.valueOf(row.getString("origin")),
        row.getObject("created_by_user_id", UUID.class),
        row.getTimestamp("created_at").toInstant());
  }
}
