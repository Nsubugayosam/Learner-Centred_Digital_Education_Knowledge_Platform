package com.nilechainlabs.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.notification.kafka.EmailRequestConsumer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** CHG-060: Authentication's email requests, with no address or code ever stored or logged. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "management.tracing.enabled=false",
    "spring.kafka.listener.auto-startup=false",
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class EmailDeliveryIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withInitScript("notification-test-init.sql");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url",
        () -> postgres.getJdbcUrl() + "&currentSchema=notification_schema");
    registry.add("spring.datasource.username", () -> "notification_test");
    registry.add("spring.datasource.password", () -> "test-only-notification-password");
  }

  private static final String ADDRESS = "person@example.test";
  private static final String CODE = "482913";
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired EmailRequestConsumer consumer;
  @MockitoBean JavaMailSender mail;
  private final Acknowledgment ack = mock(Acknowledgment.class);

  @BeforeEach
  void prepare() {
    jdbc.update("DELETE FROM delivery_attempts");
    reset(mail);
  }

  private ConsumerRecord<String, String> request(UUID eventId, String producer, String type)
      throws Exception {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("notificationType", type);
    payload.put("recipients", List.of(Map.of("email", ADDRESS, "name", "Person"),
        Map.of("name", "System Admin", "role", "admin")));
    payload.put("templateVariables", Map.of("recipientName", "Person", "recipientEmail", ADDRESS,
        "otpCode", CODE, "expiryMinutes", "5"));
    Map<String, Object> envelope = new LinkedHashMap<>();
    envelope.put("eventId", eventId);
    envelope.put("eventType", "NotificationRequestedEvent");
    envelope.put("eventVersion", "1.0");
    envelope.put("producer", producer);
    envelope.put("payload", payload);
    return new ConsumerRecord<>("education.notification.events", 0, 0, "k",
        mapper.writeValueAsString(envelope));
  }

  @Test
  void aSignInCodeIsEmailedOnceAndNeitherStoredNorLogged(CapturedOutput output) throws Exception {
    UUID eventId = UUID.randomUUID();
    consumer.onNotificationRequest(request(eventId, "authentication-service", "OtpSentEvent"), ack);
    consumer.onNotificationRequest(request(eventId, "authentication-service", "OtpSentEvent"), ack);
    ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
    verify(mail, times(1)).send(sent.capture());
    assertThat(sent.getValue().getTo()).containsExactly(ADDRESS);
    assertThat(sent.getValue().getSubject()).isEqualTo("Your OpenLearning sign-in code");
    assertThat(sent.getValue().getText()).contains(CODE, "expires in 5 minutes");
    assertThat(jdbc.queryForList("SELECT row_to_json(d)::text FROM delivery_attempts d",
        String.class)).hasSize(1).allSatisfy(row -> assertThat(row)
            .contains("SENT").doesNotContain(CODE, ADDRESS));
    assertThat(output.getAll()).doesNotContain(CODE, ADDRESS);
  }

  @Test
  void aFailedEmailIsRecordedAndNeverEscapesAsARetryWithTheCode(CapturedOutput output)
      throws Exception {
    doThrow(new MailSendException("smtp down " + CODE)).when(mail)
        .send(any(SimpleMailMessage.class));
    consumer.onNotificationRequest(request(UUID.randomUUID(), "authentication-service",
        "OtpSentEvent"), ack);
    assertThat(jdbc.queryForObject("SELECT status FROM delivery_attempts", String.class))
        .isEqualTo("FAILED");
    assertThat(output.getAll()).doesNotContain(CODE);
    verify(ack).acknowledge();
  }

  @Test
  void untrustedMalformedOrUnknownRequestsSendNothing() throws Exception {
    consumer.onNotificationRequest(request(UUID.randomUUID(), "learning-service", "OtpSentEvent"),
        ack);
    consumer.onNotificationRequest(request(UUID.randomUUID(), "authentication-service",
        "SomethingElse"), ack);
    consumer.onNotificationRequest(new ConsumerRecord<>("t", 0, 0, "k", "not json"), ack);
    verify(mail, never()).send(any(SimpleMailMessage.class));
    verify(ack, times(3)).acknowledge();
  }
}
