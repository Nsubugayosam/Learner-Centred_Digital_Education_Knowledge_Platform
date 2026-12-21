package com.nilechainlabs.notification.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.notification.notification.EmailDeliveryService;
import com.nilechainlabs.notification.notification.EmailDeliveryService.Message;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Authentication's email requests on {@code education.notification.events}, in that service's
 * foundation envelope. These records can hold codes, so a malformed one is dropped rather than
 * dead-lettered, and nothing from it is logged. It starts at the latest offset: an old code has
 * expired and an old notice must not be sent again (event design 58).
 */
@Component
public class EmailRequestConsumer {
  private static final Logger LOG = LoggerFactory.getLogger(EmailRequestConsumer.class);
  private final ObjectMapper objectMapper;
  private final EmailDeliveryService email;

  public EmailRequestConsumer(ObjectMapper objectMapper, EmailDeliveryService email) {
    this.objectMapper = objectMapper;
    this.email = email;
  }

  /** Sends what Authentication asked for; always acknowledges, so a code is never retained. */
  @KafkaListener(topics = "education.notification.events",
      groupId = "${spring.kafka.consumer.group-id}", containerFactory = "learningContainerFactory")
  public void onNotificationRequest(ConsumerRecord<String, String> record, Acknowledgment ack) {
    try {
      handle(objectMapper.readTree(record.value()));
    } catch (Exception unusable) {
      LOG.warn("Ignored an unusable notification request: {}", unusable.getClass().getSimpleName());
    }
    ack.acknowledge();
  }

  private void handle(JsonNode envelope) {
    if (!"authentication-service".equals(envelope.path("producer").asText())) {
      throw new IllegalArgumentException("Unexpected producer");
    }
    JsonNode payload = envelope.path("payload");
    String type = payload.path("notificationType").asText();
    Map<String, String> values = new HashMap<>();
    payload.path("templateVariables").properties()
        .forEach(entry -> values.put(entry.getKey(), entry.getValue().asText()));
    Message message = EmailDeliveryService.compose(type, values);
    if (message == null) {
      return;
    }
    List<String> addresses = new ArrayList<>();
    for (JsonNode recipient : payload.path("recipients")) {
      String address = recipient.path("email").asText("");
      if (!address.isBlank()) {
        addresses.add(address);
      }
    }
    if (!addresses.isEmpty()) {
      email.deliver(UUID.fromString(envelope.path("eventId").asText()), type, addresses, message);
    }
  }
}
