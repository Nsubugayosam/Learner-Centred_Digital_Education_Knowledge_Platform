package com.nilechainlabs.organisation.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Publishes committed intent; a crash after broker acknowledgement can cause safe redelivery. */
@Service
public class OutboxPublisher {
  private static final Logger LOG = LoggerFactory.getLogger(OutboxPublisher.class);
  private final JdbcTemplate jdbc;
  private final KafkaTemplate<String, String> kafka;
  private final ObjectMapper mapper;
  private final MeterRegistry meters;

  /** Registers the pending gauge and uses the existing Kafka producer for delivery. */
  public OutboxPublisher(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka,
      ObjectMapper mapper, MeterRegistry meters) {
    this.jdbc = jdbc;
    this.kafka = kafka;
    this.mapper = mapper;
    this.meters = meters;
    meters.gauge("organisation.outbox.pending", jdbc, template -> template.queryForObject(
        "SELECT count(*) FROM outbox_events WHERE status = 'PENDING'", Long.class));
  }

  /** Each call owns one row lock and transaction, allowing multiple service instances. */
  @Transactional
  public boolean publishNext() {
    List<PendingEvent> pending = jdbc.query("""
        SELECT id, event_id, topic, partition_key, event_type, envelope::text,
               traceparent, retry_count
        FROM outbox_events current_event
        WHERE status = 'PENDING' AND next_attempt_at <= CURRENT_TIMESTAMP
          AND NOT EXISTS (
            SELECT 1 FROM outbox_events earlier
            WHERE earlier.status = 'PENDING' AND earlier.id < current_event.id
              AND earlier.topic = current_event.topic
              AND earlier.partition_key = current_event.partition_key
          )
        ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED
        """, (row, index) -> new PendingEvent(row.getLong("id"),
        row.getObject("event_id", UUID.class), row.getString("topic"),
        row.getString("partition_key"), row.getString("event_type"),
        row.getString("envelope"), row.getString("traceparent"), row.getInt("retry_count")));
    if (pending.isEmpty()) {
      return false;
    }
    PendingEvent event = pending.getFirst();
    try {
      ProducerRecord<String, String> record = new ProducerRecord<>(
          event.topic(), event.key(), event.envelope());
      final JsonNode envelope = mapper.readTree(event.envelope());
      header(record, "eventType", event.type());
      header(record, "eventId", event.eventId().toString());
      header(record, "eventVersion", "1");
      header(record, "correlationId", envelope.path("correlationId").asText());
      if (event.traceparent() != null) {
        header(record, "traceparent", event.traceparent());
      }
      kafka.send(record).get(5, TimeUnit.SECONDS);
    } catch (Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      long delaySeconds = Math.min(60, 1L << Math.min(event.retries(), 6));
      jdbc.update("""
          UPDATE outbox_events SET retry_count = retry_count + 1, last_error = ?,
              next_attempt_at = CURRENT_TIMESTAMP + (? * INTERVAL '1 second')
          WHERE id = ?
          """, ex.getClass().getSimpleName(), delaySeconds, event.id());
      meters.counter("organisation.outbox.publication.failures").increment();
      LOG.warn("Outbox publication pending retry: eventId={}, failure={}",
          event.eventId(), ex.getClass().getSimpleName());
      return true;
    }
    // DB failure here leaves PENDING on rollback; stable identity supports safe redelivery.
    jdbc.update("""
        UPDATE outbox_events SET status = 'PUBLISHED', published_at = CURRENT_TIMESTAMP,
            last_error = NULL WHERE id = ?
        """, event.id());
    meters.counter("organisation.outbox.publication.successes").increment();
    return true;
  }

  private static void header(ProducerRecord<String, String> record, String name, String value) {
    record.headers().add(name, value.getBytes(StandardCharsets.UTF_8));
  }

  private record PendingEvent(long id, UUID eventId, String topic, String key, String type,
      String envelope, String traceparent, int retries) {}
}
