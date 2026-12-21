package com.nilechainlabs.notification.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.notification.exception.InvalidLearningEventException;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.RetryListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.util.backoff.FixedBackOff;

/** SR-INT-007/008: bounded retry and confirmed dead-letter publication before offset commit. */
@Configuration
public class LearningEventRecovery {
  public static final String DEAD_LETTER_TOPIC = "education.learning.events.dlt";

  /** Binds explicit recovery to the existing producer and records payload-free metrics. */
  @Bean
  public DefaultErrorHandler learningErrorHandler(KafkaTemplate<String, String> kafka,
      ObjectMapper mapper, MeterRegistry meters) {
    DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafka,
        (record, exception) -> new TopicPartition(DEAD_LETTER_TOPIC, record.partition()));
    recoverer.setFailIfSendResultIsError(true);
    recoverer.setWaitForSendResultTimeout(Duration.ofSeconds(5));
    // Avoid default exception messages/stack traces that may contain private invalid input.
    recoverer.setExceptionHeadersCreator((headers, exception, key, names) -> {
      Throwable reason = exception;
      while (reason.getCause() != null && reason.getCause() != reason) {
        reason = reason.getCause();
      }
      add(headers, "failureReason", reason.getClass().getSimpleName());
      add(headers, "failedAt", Instant.now().toString());
      add(headers, "consumer", "notification-service");
    });
    recoverer.addHeadersFunction((record, exception) -> {
      Headers headers = new org.apache.kafka.common.header.internals.RecordHeaders();
      Header attempt = record.headers().lastHeader(KafkaHeaders.DELIVERY_ATTEMPT);
      int attempts = attempt != null && attempt.value().length == Integer.BYTES
          ? ByteBuffer.wrap(attempt.value()).getInt() : 1;
      add(headers, "retryCount", Integer.toString(Math.max(0, attempts - 1)));
      try {
        JsonNode envelope = mapper.readTree(record.value().toString());
        for (String name : new String[] {"eventId", "eventType", "eventVersion"}) {
          JsonNode value = envelope == null ? null : envelope.get(name);
          if (value != null && value.isValueNode() && value.asText().length() <= 128) {
            add(headers, name, value.asText());
          }
        }
      } catch (Exception ignored) {
        // Malformed original data remains on the DLT for controlled investigation/replay.
      }
      return headers;
    });
    DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000, 2));
    handler.addNotRetryableExceptions(InvalidLearningEventException.class);
    handler.setCommitRecovered(true);
    handler.setRetryListeners(new RetryListener() {
      @Override
      public void failedDelivery(ConsumerRecord<?, ?> record, Exception exception, int attempt) {
        meters.counter("notification.learning.events.delivery.failures").increment();
      }

      @Override
      public void recovered(ConsumerRecord<?, ?> record, Exception exception) {
        meters.counter("notification.learning.events.dead.letter.recoveries").increment();
      }

      @Override
      public void recoveryFailed(ConsumerRecord<?, ?> record,
          Exception original, Exception failure) {
        meters.counter("notification.learning.events.dead.letter.failures").increment();
      }
    });
    return handler;
  }

  private static void add(Headers headers, String name, String value) {
    headers.add(name, value.getBytes(StandardCharsets.UTF_8));
  }
}
