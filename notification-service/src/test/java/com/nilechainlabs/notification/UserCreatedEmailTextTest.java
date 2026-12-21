package com.nilechainlabs.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.nilechainlabs.notification.notification.EmailDeliveryService;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** RISK-026: the account-created email points to the reset-code flow and never carries a password. */
class UserCreatedEmailTextTest {

  @Test
  void accountCreatedEmailCarriesNoPasswordAndPointsToForgotPassword() {
    EmailDeliveryService.Message message = EmailDeliveryService.compose("UserCreatedEvent",
        Map.of("recipientName", "Amina", "username", "amina", "temporaryPassword", "Leaked#Value1"));

    assertThat(message).isNotNull();
    assertThat(message.body()).contains("amina").contains("Forgot password");
    assertThat(message.body()).doesNotContain("Leaked#Value1").doesNotContain("null");
  }
}
