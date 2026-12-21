package com.nilechainlabs.notification.notification;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Email channel (docs/platform/06 section 104; roadmap 88). Authentication asks for these messages
 * on {@code education.notification.events}; the provider is plain SMTP chosen by configuration, so
 * Mailpit locally and a real provider later need no code change.
 *
 * <p>Delivery is at most once per source event. A delivery record keeps the type and outcome only:
 * never an address, name or code. A failure is recorded and not retried through a dead-letter
 * topic, because that would copy a secret into long-lived storage; the person simply asks for a new
 * code. Nothing here logs an address or a code (AGENTS.md 46, 90).
 */
@Service
public class EmailDeliveryService {
  private static final Logger LOG = LoggerFactory.getLogger(EmailDeliveryService.class);
  private final JavaMailSender mail;
  private final JdbcTemplate jdbc;
  private final Clock clock;
  private final boolean enabled;
  private final String from;

  /** Wires the configured SMTP sender and the delivery record. */
  public EmailDeliveryService(JavaMailSender mail, JdbcTemplate jdbc, Clock clock,
      @Value("${notification.email.enabled:true}") boolean enabled,
      @Value("${notification.email.from:no-reply@openlearning.local}") String from) {
    this.mail = mail;
    this.jdbc = jdbc;
    this.clock = clock;
    this.enabled = enabled;
    this.from = from;
  }

  /** A subject and plain-text body. */
  public record Message(String subject, String body) {}

  /** The text for a known type, or null for a type this service does not email. */
  public static Message compose(String type, Map<String, String> values) {
    String greeting = "Hello " + values.getOrDefault("recipientName", "there") + ",\n\n";
    String minutes = values.getOrDefault("expiryMinutes", "5");
    String ignore = "\n\nIf this was not you, you can ignore this email.";
    return switch (type) {
      case "OtpSentEvent" -> new Message("Your OpenLearning sign-in code", greeting
          + "Your sign-in code is " + values.get("otpCode") + ". It expires in " + minutes
          + " minutes." + ignore);
      case "PasswordResetCodeEvent" -> new Message("Your OpenLearning password reset code", greeting
          + "Your password reset code is " + values.get("resetCode") + ". It expires in " + minutes
          + " minutes." + ignore);
      case "PasswordChangedEvent" -> new Message("Your OpenLearning password was changed", greeting
          + "Your password was just changed. If this was not you, contact your administrator now.");
      case "UserCreatedEvent" -> new Message("Your OpenLearning account", greeting
          + "An account was created for you. Your username is " + values.get("username")
          + ". To choose your password, open the sign-in page, select \"Forgot password\" and enter "
          + "this email address. We will send you a code. No password is ever sent by email.");
      default -> null;
    };
  }

  /** Sends to each address once per source event, and records only the outcome. */
  public void deliver(UUID sourceEventId, String type, List<String> addresses, Message message) {
    if (!enabled) {
      record(sourceEventId, type, "SKIPPED", null);
      return;
    }
    if (alreadyHandled(sourceEventId)) {
      return;
    }
    try {
      for (String address : addresses) {
        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(from);
        email.setTo(address);
        email.setSubject(message.subject());
        email.setText(message.body());
        mail.send(email);
      }
      record(sourceEventId, type, "SENT", null);
    } catch (MailException failure) {
      LOG.warn("Email delivery failed for type {}: {}", type, failure.getClass().getSimpleName());
      record(sourceEventId, type, "FAILED", failure.getClass().getSimpleName());
    }
  }

  private boolean alreadyHandled(UUID sourceEventId) {
    Integer seen = jdbc.queryForObject("SELECT count(*) FROM delivery_attempts "
        + "WHERE source_event_id = ?", Integer.class, sourceEventId);
    return seen != null && seen > 0;
  }

  private void record(UUID sourceEventId, String type, String status, String errorReference) {
    jdbc.update("""
        INSERT INTO delivery_attempts (delivery_attempt_id, source_event_id, notification_type,
          channel, status, attempted_at, error_reference)
        VALUES (?, ?, ?, 'EMAIL', ?, ?, ?) ON CONFLICT (source_event_id) DO NOTHING
        """, UUID.randomUUID(), sourceEventId, type, status, Timestamp.from(clock.instant()),
        errorReference);
  }
}
