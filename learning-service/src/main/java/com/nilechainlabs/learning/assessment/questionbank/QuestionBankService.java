package com.nilechainlabs.learning.assessment.questionbank;

import com.nilechainlabs.learning.assessment.question.QuestionModels;
import com.nilechainlabs.learning.assessment.web.AssessmentRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Private author-owned grouping; a bank and the questions it holds never cross authors. */
@Service
public class QuestionBankService {
  private static final String SELECT_QUESTIONS = """
      SELECT q.*, v.question_version_id, v.version_number, v.prompt,
        v.expected_answer, v.explanation FROM assessment_question_bank_items i
      JOIN assessment_questions q ON q.question_id=i.question_id
      JOIN assessment_question_versions v ON v.question_id=q.question_id AND v.version_number=1
      WHERE i.bank_id=? ORDER BY i.added_at DESC, q.question_id LIMIT ? OFFSET ?
      """;
  private final JdbcTemplate jdbc;

  public QuestionBankService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Ownership and timestamp are server-controlled, never accepted from the request body. */
  @Transactional
  public QuestionBankModels.Bank create(UUID author, QuestionBankModels.Create request) {
    UUID bankId = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO assessment_question_banks (bank_id, name, description, created_by_user_id)
        VALUES (?, ?, ?, ?)
        """, bankId, request.name().strip(),
        request.description() == null ? null : request.description().strip(), author);
    return findOwned(author, bankId);
  }

  /** Explicit author scoping applies even when another user has the same create permission. */
  @Transactional(readOnly = true)
  public List<QuestionBankModels.Bank> list(UUID author, int limit, int offset) {
    validatePage(limit, offset);
    return jdbc.query("""
        SELECT * FROM assessment_question_banks
        WHERE created_by_user_id=? ORDER BY created_at DESC, bank_id LIMIT ? OFFSET ?
        """, QuestionBankService::mapBank, author, limit, offset);
  }

  /** Both the bank and the question must already belong to the same author; neither is inferred. */
  @Transactional
  public void addQuestion(UUID author, UUID bankId, QuestionBankModels.AddQuestion request) {
    findOwned(author, bankId);
    Integer ownedQuestion = jdbc.queryForObject("""
        SELECT count(*) FROM assessment_questions WHERE question_id=? AND created_by_user_id=?
        """, Integer.class, request.questionId(), author);
    if (ownedQuestion == null || ownedQuestion == 0) {
      throw new AssessmentRequestException(404, "QUESTION_NOT_FOUND",
          "Question not found for this author");
    }
    try {
      jdbc.update("""
          INSERT INTO assessment_question_bank_items (bank_id, question_id) VALUES (?, ?)
          """, bankId, request.questionId());
    } catch (DuplicateKeyException alreadyLinked) {
      throw new AssessmentRequestException(409, "ALREADY_IN_BANK",
          "Question is already in this bank");
    }
  }

  /** Returns the bank's questions only when the caller owns the bank; otherwise fails closed. */
  @Transactional(readOnly = true)
  public List<QuestionModels.Draft> listQuestions(UUID author, UUID bankId, int limit, int offset) {
    findOwned(author, bankId);
    validatePage(limit, offset);
    return jdbc.query(SELECT_QUESTIONS, QuestionBankService::mapQuestion, bankId, limit, offset);
  }

  private QuestionBankModels.Bank findOwned(UUID author, UUID bankId) {
    try {
      return jdbc.queryForObject("""
          SELECT * FROM assessment_question_banks WHERE bank_id=? AND created_by_user_id=?
          """, QuestionBankService::mapBank, bankId, author);
    } catch (EmptyResultDataAccessException notFound) {
      throw new AssessmentRequestException(404, "BANK_NOT_FOUND", "Question bank not found");
    }
  }

  private void validatePage(int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new AssessmentRequestException(400, "INVALID_PAGE", "Invalid page");
    }
  }

  private static QuestionBankModels.Bank mapBank(ResultSet row, int index) throws SQLException {
    return new QuestionBankModels.Bank(row.getObject("bank_id", UUID.class), row.getString("name"),
        row.getString("description"), row.getObject("created_by_user_id", UUID.class),
        row.getTimestamp("created_at").toInstant());
  }

  private static QuestionModels.Draft mapQuestion(ResultSet row, int index) throws SQLException {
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
