package com.nilechainlabs.laboratory.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.nilechainlabs.laboratory.ai.ExperimentExplanations.Explanation;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** LAB-SR-060: nothing about the assistant may ever surface as a failure of the experiment. */
class AiServiceExplanationsTest {
  // Port 1 refuses connections, so a call that were made would fail rather than be answered.
  private static final String NOWHERE = "http://127.0.0.1:1";

  private AiServiceExplanations explanations(boolean enabled) {
    return new AiServiceExplanations(RestClient.builder(), NOWHERE, enabled, 1);
  }

  @Test
  void turnedOffItAnswersPlainlyWithoutCallingAnything() {
    Explanation answer = explanations(false).explain("why?", Map.of(), "token");
    assertThat(answer.groundingStatus()).isEqualTo("INSUFFICIENT_CONTEXT");
    assertThat(answer.response()).contains("unaffected");
  }

  @Test
  void anUnreachableAiServiceDegradesInsteadOfThrowing() {
    Explanation answer = explanations(true).explain("why?", Map.of(), "token");
    assertThat(answer.groundingStatus()).isEqualTo("INSUFFICIENT_CONTEXT");
    assertThat(answer.response()).contains("unaffected");
  }
}
