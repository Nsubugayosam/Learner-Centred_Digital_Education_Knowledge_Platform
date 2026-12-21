package com.nilechainlabs.audit.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.audit.web.AuditRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Audit records (FR-156/157; docs/platform/14 sections 83-97). Append-only: this class only ever
 * inserts, once per source event, and the database refuses updates and deletes. Reading needs
 * AUDIT:VIEW, which is enforced by the security configuration.
 */
@Service
public class AuditService {
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;

  /** Wires the owning-schema database and the metadata serialiser. */
  public AuditService(JdbcTemplate jdbc, ObjectMapper mapper) {
    this.jdbc = jdbc;
    this.mapper = mapper;
  }

  /** What one audited fact records; metadata holds a few named, non-personal fields. */
  public record NewRecord(UUID sourceEventId, String eventType, String category, String actorType,
      UUID actorUserId, String targetType, String targetId, UUID organisationId,
      String correlationId, String producer, Instant occurredAt, Map<String, String> metadata) {}

  /** An audit record as read back. */
  public record AuditRecord(UUID auditEventId, String eventType, String category, String actorType,
      UUID actorUserId, String targetType, String targetId, UUID organisationId,
      String correlationId, String producer, Instant occurredAt, Instant recordedAt,
      JsonNode metadata) {}

  /** Idempotent per source event, so a redelivered fact never creates a second record. */
  @Transactional
  public void record(NewRecord entry) {
    String metadata;
    try {
      metadata = mapper.writeValueAsString(entry.metadata());
    } catch (JsonProcessingException failure) {
      throw new IllegalStateException("Cannot serialise audit metadata", failure);
    }
    jdbc.update("""
        INSERT INTO audit_events (audit_event_id, source_event_id, event_type, category, actor_type,
          actor_user_id, target_type, target_id, organisation_id, correlation_id, producer,
          occurred_at, metadata)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb)
        ON CONFLICT (source_event_id) DO NOTHING
        """, UUID.randomUUID(), entry.sourceEventId(), entry.eventType(), entry.category(),
        entry.actorType(), entry.actorUserId(), entry.targetType(), entry.targetId(),
        entry.organisationId(), entry.correlationId(), entry.producer(),
        Timestamp.from(entry.occurredAt()), metadata);
  }

  private static LocalDate date(String value) {
    if (value == null) {
      return null;
    }
    try {
      LocalDate day = LocalDate.parse(value);
      if (day.getYear() >= 1 && day.getYear() <= 9999) {
        return day;
      }
    } catch (DateTimeParseException invalid) {
      // Never echo user input in the error.
    }
    throw new AuditRequestException(400, "INVALID_DATE", "Use a valid YYYY-MM-DD date");
  }

  /** Both calendar dates include the entire UTC day, independent of database timezone. */
  public List<AuditRecord> search(String category, String eventType, String targetId,
      UUID organisationId, String fromDate, String toDate, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new AuditRequestException(400, "INVALID_PAGE", "Invalid page");
    }
    StringBuilder sql = new StringBuilder("SELECT * FROM audit_events WHERE TRUE");
    List<Object> parameters = new ArrayList<>();
    LocalDate start = date(fromDate);
    LocalDate end = date(toDate);
    if (start != null && end != null && start.isAfter(end)) {
      throw new AuditRequestException(400, "INVALID_DATE_RANGE",
          "Start date must precede or equal end date");
    }
    if (start != null) {
      sql.append(" AND occurred_at >= ?");
      parameters.add(Timestamp.from(start.atStartOfDay(ZoneOffset.UTC).toInstant()));
    }
    if (end != null) {
      sql.append(" AND occurred_at < ?");
      parameters.add(Timestamp.from(end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()));
    }
    if (category != null) {
      sql.append(" AND category = ?");
      parameters.add(category);
    }
    if (eventType != null) {
      sql.append(" AND event_type = ?");
      parameters.add(eventType);
    }
    if (targetId != null) {
      sql.append(" AND target_id = ?");
      parameters.add(targetId);
    }
    if (organisationId != null) {
      sql.append(" AND organisation_id = ?");
      parameters.add(organisationId);
    }
    sql.append(" ORDER BY occurred_at DESC, audit_event_id LIMIT ? OFFSET ?");
    parameters.add(limit);
    parameters.add(offset);
    return jdbc.query(sql.toString(), this::map, parameters.toArray());
  }

  /** One record, or a 404. */
  public AuditRecord get(UUID auditEventId) {
    List<AuditRecord> found = jdbc.query("SELECT * FROM audit_events WHERE audit_event_id = ?",
        this::map, auditEventId);
    if (found.isEmpty()) {
      throw new AuditRequestException(404, "NOT_FOUND", "Audit record not found");
    }
    return found.getFirst();
  }

  private AuditRecord map(ResultSet row, int index) throws SQLException {
    JsonNode metadata;
    try {
      metadata = mapper.readTree(row.getString("metadata"));
    } catch (JsonProcessingException failure) {
      throw new IllegalStateException("Stored audit metadata is unreadable", failure);
    }
    return new AuditRecord(row.getObject("audit_event_id", UUID.class),
        row.getString("event_type"), row.getString("category"), row.getString("actor_type"),
        row.getObject("actor_user_id", UUID.class), row.getString("target_type"),
        row.getString("target_id"), row.getObject("organisation_id", UUID.class),
        row.getString("correlation_id"), row.getString("producer"),
        row.getTimestamp("occurred_at").toInstant(), row.getTimestamp("recorded_at").toInstant(),
        metadata);
  }
}
