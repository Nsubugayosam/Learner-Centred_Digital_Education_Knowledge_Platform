package com.nilechainlabs.laboratory.kafka;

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

/** SR-INT-006: durable versioned Laboratory facts in the caller's owning-schema transaction. */
@Component
public class LaboratoryEventWriter {
  public static final String TOPIC = "education.laboratory.events";
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final ObjectProvider<Tracer> tracers;

  /** Keeps publication intent in the Laboratory database and carries the active trace. */
  public LaboratoryEventWriter(JdbcTemplate jdbc, ObjectMapper mapper,
      ObjectProvider<Tracer> tracers) {
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.tracers = tracers;
  }

  /** Writes a domain-owned aggregate fact; callers supply only predefined event metadata. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void fact(String type, String aggregateType, UUID aggregateId, Instant occurredAt,
      Map<String, Object> payload) {
    fact(type, aggregateType, aggregateId, aggregateId.toString(), occurredAt, payload);
  }

  /**
   * Same, with an explicit partition key.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public void fact(String type, String aggregateType, UUID aggregateId, String partitionKey,
      Instant occurredAt, Map<String, Object> payload) {
    write(null, type, aggregateType, aggregateId, partitionKey, occurredAt, payload);
  }

  /** Same, naming the person who did it, for facts that are audited. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void factBy(UUID actorUserId, String type, String aggregateType, UUID aggregateId,
      Instant occurredAt, Map<String, Object> payload) {
    write(actorUserId, type, aggregateType, aggregateId, aggregateId.toString(), occurredAt,
        payload);
  }

  private void write(UUID actorUserId, String type, String aggregateType, UUID aggregateId,
      String partitionKey, Instant occurredAt, Map<String, Object> payload) {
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
    envelope.put("producer", "laboratory-service");
    envelope.put("correlationId", correlation);
    envelope.put("aggregateType", aggregateType);
    envelope.put("aggregateId", aggregateId);
    if (actorUserId != null) {
      envelope.put("actorUserId", actorUserId);
    }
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
          """, eventId, TOPIC, partitionKey, type,
          mapper.writeValueAsString(envelope), traceparent);
    } catch (JsonProcessingException failure) {
      throw new IllegalStateException("Cannot serialize laboratory publication intent", failure);
    }
  }
}
