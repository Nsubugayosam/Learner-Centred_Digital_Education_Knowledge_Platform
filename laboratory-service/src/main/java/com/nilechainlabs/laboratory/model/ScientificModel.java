package com.nilechainlabs.laboratory.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;

/**
 * The scientific authority for one kind of experiment (AGENTS.md 18; simulation model sections 3,
 * 6, 80): state plus a learner action gives the next state, deterministically. Nothing else decides
 * an outcome: not the browser, and not AI. A model is experiment-specific by design (section 5).
 */
public interface ScientificModel {
  /** Stable key stored on each experiment version. */
  String key();

  /** Scientific behaviour version, stored on each attempt so it can be reproduced (section 39). */
  int version();

  /** The starting state from a version's parameters. */
  ObjectNode initialState(JsonNode parameters);

  /** Applies one action, or rejects it without changing anything (section 12). */
  ObjectNode apply(JsonNode state, String actionType, JsonNode parameters);

  /** Only what the learner's instruments and eyes can observe; never hidden truth. */
  ObjectNode observable(JsonNode state);

  /**
   * What an AI assistant may be told (ADR 0008). A prompt cannot be relied on to stop a model doing
   * the learner's calculation, as live testing showed, so a model whose result is a calculated
   * quantity leaves out the numbers that calculation needs. Defaults to the observable view.
   */
  default ObjectNode explainable(JsonNode state) {
    return observable(state);
  }

  /** Readable reasons the procedure is not complete yet; empty when it is. */
  List<String> incomplete(JsonNode state);

  /** Readings the learner must record; empty when a result is judged by observation alone. */
  default List<Reading> readings() {
    return List.of();
  }

  /**
   * A reading the learner takes: the instrument field it is stored beside, and the reminder shown
   * until it has been recorded.
   */
  record Reading(String quantity, String unit, String label, String instrumentField,
      String reminder) {}

  /** A refused action: a learner-facing reason, with no state change. */
  class RejectedAction extends RuntimeException {
    public RejectedAction(String reason) {
      super(reason);
    }
  }
}
