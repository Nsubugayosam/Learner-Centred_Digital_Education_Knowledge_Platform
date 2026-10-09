package com.nilechainlabs.learner.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.learner.events.LearnerCreatedEvent;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** SR-INT-002/006: persists publication intent in the owning domain transaction. */
@Component
public class EventPublisher {
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final ObjectProvider<Tracer> tracers;
  private final String producer;

  /** Uses the owning schema and the current request trace to persist publication intent. */
  public EventPublisher(JdbcTemplate jdbc, ObjectMapper mapper, ObjectProvider<Tracer> tracers,
      @Value("${spring.application.name}") String producer) {
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.tracers = tracers;
    this.producer = producer;
  }

  /** Serialization or persistence errors propagate so the learner transaction rolls back. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void enqueueLearnerCreated(LearnerCreatedEvent payload) {
    enqueue("LearnerCreated", payload.getLearnerId(), payload);
  }

  /** Publishes an update fact without copying private preferences into the event. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void enqueueLearnerUpdated(UUID learnerId, UUID userId) {
    enqueue("LearnerUpdated", learnerId, Map.of("learnerId", learnerId, "userId", userId));
  }

  private void enqueue(String type, UUID learnerId, Object payload) {
    UUID eventId = UUID.randomUUID();
    String correlationId = MDC.get("correlationId");
    if (correlationId == null) {
      correlationId = UUID.randomUUID().toString();
    }
    Map<String, Object> envelope = new LinkedHashMap<>();
    envelope.put("eventId", eventId);
    envelope.put("eventType", type);
    envelope.put("eventVersion", 1);
    envelope.put("occurredAt", Instant.now().toString());
    envelope.put("producer", producer);
    envelope.put("correlationId", correlationId);
    envelope.put("aggregateType", "Learner");
    envelope.put("aggregateId", learnerId);
    envelope.put("payload", payload);
    try {
      jdbc.update("""
          INSERT INTO outbox_events
              (event_id, topic, partition_key, event_type, envelope, traceparent)
          VALUES (?, ?, ?, ?, CAST(? AS jsonb), ?)
          """, eventId, KafkaTopicConstants.LEARNER_EVENTS, learnerId.toString(),
          type, mapper.writeValueAsString(envelope), traceparent());
    } catch (JsonProcessingException ex) {
      throw new IllegalStateException("Cannot serialize learner publication intent", ex);
    }
  }

  private String traceparent() {
    Tracer tracer = tracers.getIfAvailable();
    Span span = tracer == null ? null : tracer.currentSpan();
    if (span == null) {
      return null;
    }
    return "00-" + span.context().traceId() + "-" + span.context().spanId()
        + (Boolean.TRUE.equals(span.context().sampled()) ? "-01" : "-00");
  }
}
