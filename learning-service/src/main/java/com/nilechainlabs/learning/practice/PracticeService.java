package com.nilechainlabs.learning.practice;

import com.nilechainlabs.learning.kafka.LearningEventWriter;
import com.nilechainlabs.learning.service.CurrentLearner;
import com.nilechainlabs.learning.web.LearningRequestException;
import java.math.BigDecimal;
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

/** SR-LNG-006/007/008/011: exploratory practice with server-owned scoring and durable facts. */
@Service
public class PracticeService {
  private static final String SUMMARY = """
      SELECT a.*, s.title, s.concept_id, s.version FROM practice_attempts a
      JOIN practice_sets s ON s.practice_set_id = a.practice_set_id
      """;
  private final JdbcTemplate jdbc;
  private final CurrentLearner learners;
  private final LearningEventWriter events;

  /** Reuses only Learning-owned state, projection and transactional publication. */
  public PracticeService(JdbcTemplate jdbc, CurrentLearner learners, LearningEventWriter events) {
    this.jdbc = jdbc;
    this.learners = learners;
    this.events = events;
  }

  /** Catalogue may be filtered by logical curriculum concept; no answer keys are exposed. */
  @Transactional(readOnly = true)
  public List<PracticeModels.SetView> sets(UUID conceptId, int limit, int offset) {
    page(limit, offset);
    return jdbc.query("""
        SELECT s.*, (SELECT count(*) FROM practice_items i
          WHERE i.practice_set_id=s.practice_set_id) AS item_count
        FROM practice_sets s WHERE status='PUBLISHED'
          AND (CAST(? AS uuid) IS NULL OR concept_id=?)
        ORDER BY title, practice_set_id LIMIT ? OFFSET ?
        """, (row, index) -> new PracticeModels.SetView(
        row.getObject("practice_set_id", UUID.class),
        row.getString("title"), row.getObject("concept_id", UUID.class), row.getInt("version"),
        row.getInt("item_count")), conceptId, conceptId, limit, offset);
  }

  /** Serialises attempt numbering per learner and retains the immutable set version. */
  @Transactional
  public PracticeModels.Attempt start(UUID user, UUID setId) {
    UUID learner = learners.learnerFor(user);
    jdbc.queryForObject("SELECT learner_id FROM learner_projections WHERE learner_id=? FOR UPDATE",
        UUID.class, learner);
    List<UUID> concepts = jdbc.queryForList("""
        SELECT concept_id FROM practice_sets WHERE practice_set_id=? AND status='PUBLISHED'
        """, UUID.class, setId);
    if (concepts.isEmpty()) {
      throw error(404, "PRACTICE_SET_NOT_FOUND", "Practice set not found");
    }
    int maximum = jdbc.queryForObject(
        "SELECT count(*) FROM practice_items WHERE practice_set_id=?", Integer.class, setId);
    if (maximum < 1 || maximum > 100) {
      throw error(409, "PRACTICE_SET_UNAVAILABLE", "Practice set is not ready for attempts");
    }
    int number = jdbc.queryForObject("""
        SELECT coalesce(max(attempt_number),0)+1 FROM practice_attempts
        WHERE learner_id=? AND practice_set_id=?
        """, Integer.class, learner, setId);
    UUID id = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO practice_attempts
          (practice_attempt_id, practice_set_id, learner_id, attempt_number, maximum_score)
        VALUES (?, ?, ?, ?, ?)
        """, id, setId, learner, number, maximum);
    PracticeModels.Summary summary = owned(learner, id, false);
    events.fact("PracticeAttemptStarted", "PracticeAttempt", id, summary.startedAt(),
        payload(summary));
    return detail(summary);
  }

  /** History remains private and bounded, including archived content versions already attempted. */
  @Transactional(readOnly = true)
  public List<PracticeModels.Summary> history(UUID user, UUID setId, int limit, int offset) {
    page(limit, offset);
    return jdbc.query(SUMMARY + """
        WHERE a.learner_id=? AND (CAST(? AS uuid) IS NULL OR a.practice_set_id=?)
        ORDER BY a.started_at DESC, a.practice_attempt_id DESC LIMIT ? OFFSET ?
        """, PracticeService::summary, learners.learnerFor(user), setId, setId, limit, offset);
  }

  @Transactional(readOnly = true)
  public PracticeModels.Attempt get(UUID user, UUID id) {
    return detail(owned(learners.learnerFor(user), id, false));
  }

  /** Retries append feedback history while the attempt is active; answers never enter Kafka. */
  @Transactional
  public PracticeModels.Answer respond(UUID user, UUID id, PracticeModels.ResponseRequest request) {
    PracticeModels.Summary attempt = owned(learners.learnerFor(user), id, true);
    if (!attempt.status().equals("ACTIVE")) {
      throw error(409, "PRACTICE_CLOSED", "Start another attempt to practise again");
    }
    String answer = request.answer().strip();
    if (!answer.matches("-?[0-9]{1,12}(\\.[0-9]{1,8})?")) {
      throw error(400, "INVALID_ANSWER", "Enter a number with at most eight decimal places");
    }
    List<ItemKey> keys = jdbc.query("""
        SELECT expected_answer, explanation FROM practice_items
        WHERE practice_item_id=? AND practice_set_id=?
        """, (row, index) -> new ItemKey(row.getBigDecimal("expected_answer"),
        row.getString("explanation")), request.itemId(), attempt.practiceSetId());
    if (keys.isEmpty()) {
      throw error(404, "PRACTICE_ITEM_NOT_FOUND", "Practice item not found in this attempt");
    }
    boolean correct = keys.getFirst().expected().compareTo(new BigDecimal(answer)) == 0;
    String feedback = (correct ? "Correct. " : "Not yet. ") + keys.getFirst().explanation();
    return jdbc.queryForObject("""
        INSERT INTO practice_responses
          (practice_response_id, practice_attempt_id, practice_item_id, answer, correct, feedback)
        VALUES (?, ?, ?, ?, ?, ?) RETURNING *
        """, PracticeService::answer, UUID.randomUUID(), id, request.itemId(), answer,
        correct, feedback);
  }

  /** A complete set of responses is required; correctness is feedback, not a completion gate. */
  @Transactional
  public PracticeModels.Attempt complete(UUID user, UUID id) {
    UUID learner = learners.learnerFor(user);
    PracticeModels.Summary attempt = owned(learner, id, true);
    if (attempt.status().equals("COMPLETED")) {
      return detail(attempt);
    }
    List<Boolean> latest = jdbc.queryForList("""
        SELECT DISTINCT ON (practice_item_id) correct FROM practice_responses
        WHERE practice_attempt_id=? ORDER BY practice_item_id, sequence DESC
        """, Boolean.class, id);
    if (latest.size() != attempt.maximumScore()) {
      throw error(409, "PRACTICE_INCOMPLETE", "Answer each question before completing practice");
    }
    int score = (int) latest.stream().filter(Boolean::booleanValue).count();
    Instant now = Instant.now();
    jdbc.update("""
        UPDATE practice_attempts SET status='COMPLETED', completed_at=?, score=?
        WHERE practice_attempt_id=?
        """, Timestamp.from(now), score, id);
    Map<String, Object> payload = payload(attempt);
    payload.put("score", score);
    payload.put("maximumScore", attempt.maximumScore());
    payload.put("completedAt", now.toString());
    events.fact("PracticeCompleted", "PracticeAttempt", id, now, payload);
    return detail(owned(learner, id, false));
  }

  private PracticeModels.Summary owned(UUID learner, UUID id, boolean lock) {
    var result = jdbc.query(SUMMARY + " WHERE a.learner_id=? AND a.practice_attempt_id=?"
        + (lock ? " FOR UPDATE OF a" : ""), PracticeService::summary, learner, id);
    if (result.isEmpty()) {
      throw error(404, "PRACTICE_ATTEMPT_NOT_FOUND", "Practice attempt not found");
    }
    return result.getFirst();
  }

  private PracticeModels.Attempt detail(PracticeModels.Summary attempt) {
    List<PracticeModels.Item> items = jdbc.query("""
        SELECT * FROM practice_items WHERE practice_set_id=? ORDER BY position
        """, (row, index) -> {
          UUID item = row.getObject("practice_item_id", UUID.class);
          List<PracticeModels.Answer> latest = jdbc.query("""
              SELECT * FROM practice_responses WHERE practice_attempt_id=? AND practice_item_id=?
              ORDER BY sequence DESC LIMIT 1
              """, PracticeService::answer, attempt.id(), item);
          return new PracticeModels.Item(item, row.getInt("position"), row.getString("prompt"),
              row.getString("hint"), latest.isEmpty() ? null : latest.getFirst());
        }, attempt.practiceSetId());
    List<PracticeModels.Answer> responses = jdbc.query("""
        SELECT * FROM practice_responses WHERE practice_attempt_id=?
        ORDER BY sequence DESC LIMIT 100
        """, PracticeService::answer, attempt.id());
    return new PracticeModels.Attempt(attempt, items, responses);
  }

  private static PracticeModels.Summary summary(ResultSet row, int index) throws SQLException {
    Timestamp completed = row.getTimestamp("completed_at");
    return new PracticeModels.Summary(row.getObject("practice_attempt_id", UUID.class),
        row.getObject("learner_id", UUID.class), row.getObject("practice_set_id", UUID.class),
        row.getString("title"), row.getObject("concept_id", UUID.class), row.getInt("version"),
        row.getInt("attempt_number"), row.getString("status"),
        row.getTimestamp("started_at").toInstant(),
        completed == null ? null : completed.toInstant(), row.getObject("score", Integer.class),
        row.getInt("maximum_score"));
  }

  private static PracticeModels.Answer answer(ResultSet row, int index) throws SQLException {
    return new PracticeModels.Answer(row.getObject("practice_response_id", UUID.class),
        row.getObject("practice_item_id", UUID.class), row.getString("answer"),
        row.getBoolean("correct"),
        row.getString("feedback"), row.getTimestamp("responded_at").toInstant());
  }

  private static Map<String, Object> payload(PracticeModels.Summary attempt) {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("practiceAttemptId", attempt.id());
    result.put("practiceSetId", attempt.practiceSetId());
    result.put("learnerId", attempt.learnerId());
    result.put("conceptId", attempt.conceptId());
    return result;
  }

  private static void page(int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw error(400, "INVALID_PAGE", "Invalid practice page");
    }
  }

  private static LearningRequestException error(int status, String code, String message) {
    return new LearningRequestException(status, code, message);
  }

  private record ItemKey(BigDecimal expected, String explanation) {}
}
