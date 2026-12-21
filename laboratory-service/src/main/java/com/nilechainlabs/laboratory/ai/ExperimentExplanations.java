package com.nilechainlabs.laboratory.ai;

import java.util.Map;

/**
 * Asks for an explanation of an outcome the scientific model has already decided (ADR 0008).
 *
 * <p>An implementation must never be able to change an attempt, and must degrade rather than fail:
 * LAB-SR-060 requires that an AI outage leave simulation, observation, measurement and completion
 * working.
 */
public interface ExperimentExplanations {
  /** An answer, with whether it was grounded in the trusted state. */
  record Explanation(String response, String groundingStatus) {}

  /** Explains {@code context}, which the caller has already stripped of hidden state. */
  Explanation explain(String question, Map<String, Object> context, String bearerToken);
}
