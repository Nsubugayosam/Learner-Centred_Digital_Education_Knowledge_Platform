package com.nilechainlabs.knowledge.kafka;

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

/**
 * Durable, versioned Knowledge publication facts, written in the caller's owning-schema
 * transaction (same transactional-outbox convention as every other service's event writer).
 * Shared by both the Curriculum and Library modules, since both publish into the same
 * {@code education.knowledge.events} topic from this one deployment.
 */
@Component
public class KnowledgeEventWriter {
  public static final String TOPIC = "education.knowledge.events";
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final ObjectProvider<Tracer> tracers;

  public KnowledgeEventWriter(JdbcTemplate jdbc, ObjectMapper mapper,
      ObjectProvider<Tracer> tracers) {
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.tracers = tracers;
  }

  /** Only validated publication facts call this writer; no private/unpublished content here. */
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
    envelope.put("producer", "knowledge-service");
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
      throw new IllegalStateException("Cannot serialize knowledge publication intent", failure);
    }
  }
}
