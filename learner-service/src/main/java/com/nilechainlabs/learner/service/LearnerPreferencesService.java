package com.nilechainlabs.learner.service;

import com.nilechainlabs.learner.exception.BusinessException;
import com.nilechainlabs.learner.kafka.EventPublisher;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SR-LRN-004: preferences belong to the authenticated learner, never an organisation. */
@Service
public class LearnerPreferencesService {
  private static final Map<String, Set<String>> ALLOWED = Map.of(
      "textSize", Set.of("small", "medium", "large"),
      "theme", Set.of("light", "dark", "system"),
      "assistance", Set.of("guided", "concise"));
  private final JdbcTemplate jdbc;
  private final LearnerService learners;
  private final EventPublisher events;

  public LearnerPreferencesService(JdbcTemplate jdbc, LearnerService learners,
      EventPublisher events) {
    this.jdbc = jdbc;
    this.learners = learners;
    this.events = events;
  }

  /** Resolves the owner from identity and overlays their saved choices on defaults. */
  public Map<String, String> get(UUID userId) {
    UUID learnerId = learners.getByUserId(userId).id();
    Map<String, String> result = new LinkedHashMap<>(Map.of(
        "textSize", "medium", "theme", "system", "assistance", "guided"));
    jdbc.query("SELECT preference_type, preference_value FROM learner_preferences"
        + " WHERE learner_id=?", rs -> {
          result.put(rs.getString(1), rs.getString(2));
        }, learnerId);
    return result;
  }

  /** Validates every choice before an atomic owner-scoped upsert. */
  @Transactional
  public Map<String, String> update(UUID userId, Map<String, String> values) {
    UUID learnerId = learners.getByUserId(userId).id();
    if (values == null || values.entrySet().stream().anyMatch(entry ->
        entry.getValue() == null
            || !ALLOWED.getOrDefault(entry.getKey(), Set.of()).contains(entry.getValue()))) {
      throw new BusinessException("Invalid preference choice.", HttpStatus.BAD_REQUEST,
          "INVALID_PREFERENCE");
    }
    values.forEach((key, value) -> jdbc.update("""
        INSERT INTO learner_preferences (learner_id, preference_type, preference_value)
        VALUES (?, ?, ?) ON CONFLICT (learner_id, preference_type)
        DO UPDATE SET preference_value=excluded.preference_value, updated_at=now()
        """, learnerId, key, value));
    if (!values.isEmpty()) {
      events.enqueueLearnerUpdated(learnerId, userId);
    }
    return get(userId);
  }
}
