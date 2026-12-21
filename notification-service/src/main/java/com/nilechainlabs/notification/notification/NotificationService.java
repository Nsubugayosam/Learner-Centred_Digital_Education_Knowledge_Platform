package com.nilechainlabs.notification.notification;

import com.nilechainlabs.notification.web.NotificationRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * In-app notifications (FR-139/140/141). Each notification belongs to exactly one recipient user
 * and is created at most once per source event; a type the recipient switched off is not created.
 * Reads and changes are limited to the caller's own notifications; anything else is a 404.
 */
@Service
public class NotificationService {
  /** The notification types this service creates; all are on unless the user switches one off. */
  public static final List<String> TYPES = List.of("LEARNING_ASSIGNED", "RESULT_PUBLISHED");
  private final JdbcTemplate jdbc;
  private final Clock clock;

  /** Wires the owning-schema database and time source. */
  public NotificationService(JdbcTemplate jdbc, Clock clock) {
    this.jdbc = jdbc;
    this.clock = clock;
  }

  /** A user's notification. */
  public record Notification(UUID id, String type, String title, String body, String link,
      String status, java.time.Instant createdAt, java.time.Instant readAt) {}

  /** One type's in-app setting. */
  public record Preference(String type, boolean enabled) {}

  /** Idempotent per source event; returns false when it already existed or the type is off. */
  @Transactional
  public boolean create(UUID sourceEventId, UUID recipientUserId, String type, String title,
      String body, String link) {
    if (!enabled(recipientUserId, type)) {
      return false;
    }
    return jdbc.update("""
        INSERT INTO notifications (notification_id, recipient_user_id, notification_type, title,
          body, link, source_event_id)
        VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT (source_event_id) DO NOTHING
        """, UUID.randomUUID(), recipientUserId, type, title, body, link, sourceEventId) == 1;
  }

  /** The caller's notifications, newest first; optionally only unread ones. */
  public List<Notification> list(UUID userId, boolean unreadOnly, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new NotificationRequestException(400, "INVALID_PAGE", "Invalid page");
    }
    return jdbc.query("SELECT * FROM notifications WHERE recipient_user_id = ? "
        + (unreadOnly ? "AND status = 'UNREAD' " : "")
        + "ORDER BY created_at DESC, notification_id LIMIT ? OFFSET ?",
        NotificationService::map, userId, limit, offset);
  }

  /** Marks one of the caller's own notifications read; repeating it is harmless. */
  @Transactional
  public Notification markRead(UUID userId, UUID notificationId) {
    jdbc.update("UPDATE notifications SET status = 'READ', read_at = ? WHERE notification_id = ? "
        + "AND recipient_user_id = ? AND status = 'UNREAD'", Timestamp.from(clock.instant()),
        notificationId, userId);
    List<Notification> found = jdbc.query("SELECT * FROM notifications WHERE notification_id = ? "
        + "AND recipient_user_id = ?", NotificationService::map, notificationId, userId);
    if (found.isEmpty()) {
      throw new NotificationRequestException(404, "NOT_FOUND", "Notification not found");
    }
    return found.getFirst();
  }

  /** Every type with the caller's current setting. */
  public List<Preference> preferences(UUID userId) {
    List<Preference> result = new ArrayList<>();
    for (String type : TYPES) {
      result.add(new Preference(type, enabled(userId, type)));
    }
    return result;
  }

  /** Switches types on or off for the caller; unknown types are rejected. */
  @Transactional
  public List<Preference> updatePreferences(UUID userId, Map<String, Boolean> changes) {
    if (changes == null || changes.isEmpty() || !TYPES.containsAll(changes.keySet())
        || changes.values().stream().anyMatch(value -> value == null)) {
      throw new NotificationRequestException(400, "INVALID_PREFERENCES",
          "Give known notification types with true or false");
    }
    changes.forEach((type, enabled) -> jdbc.update("""
        INSERT INTO notification_preferences (user_id, notification_type, enabled) VALUES (?, ?, ?)
        ON CONFLICT (user_id, notification_type)
        DO UPDATE SET enabled = EXCLUDED.enabled, updated_at = CURRENT_TIMESTAMP
        """, userId, type, enabled));
    return preferences(userId);
  }

  private boolean enabled(UUID userId, String type) {
    List<Boolean> setting = jdbc.queryForList("SELECT enabled FROM notification_preferences "
        + "WHERE user_id = ? AND notification_type = ?", Boolean.class, userId, type);
    return setting.isEmpty() || setting.getFirst();
  }

  private static Notification map(ResultSet row, int index) throws SQLException {
    Timestamp readAt = row.getTimestamp("read_at");
    return new Notification(row.getObject("notification_id", UUID.class),
        row.getString("notification_type"), row.getString("title"), row.getString("body"),
        row.getString("link"), row.getString("status"),
        row.getTimestamp("created_at").toInstant(), readAt == null ? null : readAt.toInstant());
  }
}
