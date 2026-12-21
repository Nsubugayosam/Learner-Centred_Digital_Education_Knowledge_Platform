package com.nilechainlabs.learning.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** SR-INT-006: durable versioned Learning facts in the caller's owning-schema transaction. */
@Component
public class LearningEventWriter {
  public static final String TOPIC = "education.learning.events";
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final ObjectProvider<Tracer> tracers;

  /** Keeps publication intent in Learning's database and carries the active trace. */
  public LearningEventWriter(JdbcTemplate jdbc, ObjectMapper mapper,
      ObjectProvider<Tracer> tracers) {
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.tracers = tracers;
  }

  /** Only validated domain facts call this writer; no private free text belongs in payloads. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void activity(String type, UUID activityId, Instant occurredAt,
      Map<String, Object> payload) {
    fact(type, "LearningActivity", activityId, occurredAt, payload);
  }

  /** Writes a domain-owned aggregate fact; callers supply only predefined event metadata. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void fact(String type, String aggregateType, UUID aggregateId, Instant occurredAt,
      Map<String, Object> payload) {
    UUID eventId = UUID.randomUUID();
    String correlation = MDC.get("correlationId");
    if (correlation == null || !correlation.matches("[A-Za-z0-9._-]{1,128}")) {
      correlation = UUID.randomUUID().toString();
    }
    Map<String, Object> envelope = new LinkedHashMap<>();
    envelope.put("eventId", eventId);
    envelope.put("eventType", type);
    envelope.put("eventVersion", 1);
    envelope.put("occurredAt", occurredAt.toString());
    envelope.put("producer", "learning-service");
    envelope.put("correlationId", correlation);
    envelope.put("aggregateType", aggregateType);
    envelope.put("aggregateId", aggregateId);
    envelope.put("payload", payload);
    Tracer tracer = tracers.getIfAvailable();
    Span span = tracer == null ? null : tracer.currentSpan();
    String traceparent = span == null ? null : "00-" + span.context().traceId() + "-"
        + span.context().spanId() + (Boolean.TRUE.equals(span.context().sampled()) ? "-01" : "-00");
    try {
      jdbc.update("""
          INSERT INTO outbox_events
            (event_id, topic, partition_key, event_type, envelope, traceparent)
          VALUES (?, ?, ?, ?, CAST(? AS jsonb), ?)
          """, eventId, TOPIC, aggregateId.toString(), type,
          mapper.writeValueAsString(envelope), traceparent);
    } catch (JsonProcessingException failure) {
      throw new IllegalStateException("Cannot serialize learning publication intent", failure);
    }
  }
}
