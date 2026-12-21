package com.nilechainlabs.laboratory.ai;

import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * The HTTP half of ADR 0008: one synchronous call to {@code ai-service} through Eureka, with a
 * bounded timeout and no retry. Every failure becomes a degraded answer, so an AI outage can never
 * reach the learner as an error or stop the experiment (LAB-SR-060).
 *
 * <p>The learner's own token is relayed, so {@code ai-service} sees the person who asked rather
 * than a service identity. Nothing from the response is stored (CHG-050).
 */
@Component
public class AiServiceExplanations implements ExperimentExplanations {
  private static final Logger log = LoggerFactory.getLogger(AiServiceExplanations.class);
  private static final String DEGRADED =
      "An explanation is not available right now. Your experiment, readings and notes are "
          + "unaffected.";
  private static final String UNAVAILABLE = "INSUFFICIENT_CONTEXT";
  private final RestClient client;
  private final boolean enabled;

  /** Builds a client that resolves {@code AI-SERVICE} through discovery. */
  public AiServiceExplanations(RestClient.Builder builder,
      @Value("${laboratory.ai.base-url:http://AI-SERVICE}") String baseUrl,
      @Value("${laboratory.ai.enabled:true}") boolean enabled,
      @Value("${laboratory.ai.timeout-seconds:105}") long timeoutSeconds) {
    this.enabled = enabled;
    SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
    requests.setConnectTimeout(Duration.ofSeconds(5));
    requests.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
    this.client = builder.baseUrl(baseUrl).requestFactory(requests).build();
  }

  @Override
  public Explanation explain(String question, Map<String, Object> context, String bearerToken) {
    if (!enabled) {
      return new Explanation(DEGRADED, UNAVAILABLE);
    }
    try {
      Response response = client.post()
          .uri("/api/v1/ai/explain-experiment")
          .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
          .body(new Request(question, context))
          .retrieve()
          .body(Response.class);
      if (response == null || response.response() == null || response.response().isBlank()) {
        return new Explanation(DEGRADED, UNAVAILABLE);
      }
      return new Explanation(response.response(),
          response.groundingStatus() == null ? UNAVAILABLE : response.groundingStatus());
    } catch (Exception failure) {
      // Never log the question, the learner's notes or the answer (AGENTS.md 46, 90).
      log.warn("Experiment explanation unavailable: {}", failure.getClass().getSimpleName());
      return new Explanation(DEGRADED, UNAVAILABLE);
    }
  }

  private record Request(String question, Map<String, Object> context) {}

  private record Response(String interactionId, String response, String groundingStatus) {}
}
