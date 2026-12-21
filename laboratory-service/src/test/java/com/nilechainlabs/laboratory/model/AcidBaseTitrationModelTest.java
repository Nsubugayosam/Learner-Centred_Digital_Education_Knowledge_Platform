package com.nilechainlabs.laboratory.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.nilechainlabs.laboratory.model.ScientificModel.RejectedAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * AGENTS.md 56: known input, expected scientific outcome. The expected pH values are the standard
 * worked results for 25.00 mL of 0.100 M HCl titrated with 0.100 M NaOH at 25 C. They still need
 * confirming by a scientific reviewer before this model can be published.
 */
class AcidBaseTitrationModelTest {
  private final ObjectMapper mapper = new ObjectMapper();
  private final AcidBaseTitrationModel model = new AcidBaseTitrationModel(mapper);

  private ObjectNode start() {
    return model.initialState(mapper.createObjectNode().put("acidVolumeMl", 25.00)
        .put("acidConcentrationM", 0.100).put("baseConcentrationM", 0.100)
        .put("buretteCapacityMl", 50.00));
  }

  private ObjectNode add(JsonNode state, double volumeMl) {
    return model.apply(state, "ADD_TITRANT", mapper.createObjectNode().put("volumeMl", volumeMl));
  }

  @ParameterizedTest
  @CsvSource({"0.05, 1.00", "12.50, 1.48", "20.00, 1.95", "24.90, 3.70", "24.95, 4.00",
      "25.00, 7.00", "25.05, 10.00", "25.10, 10.30", "30.00, 11.96", "50.00, 12.52"})
  void pHMatchesTheStandardWorkedValues(double baseMl, double expectedPh) {
    assertThat(model.ph(add(start(), baseMl))).isCloseTo(expectedPh, within(0.01));
  }

  @Test
  void beforeAnyBaseThePhIsThatOfTheAcid() {
    assertThat(model.ph(start())).isCloseTo(1.00, within(0.001));
  }

  @Test
  void pHNeverFallsAsBaseIsAddedAndStaysFiniteThroughEquivalence() {
    JsonNode state = start();
    double previous = model.ph(state);
    for (int step = 0; step < 1000; step++) {
      state = add(state, 0.05);
      double current = model.ph(state);
      assertThat(current).isFinite().isGreaterThanOrEqualTo(previous);
      previous = current;
    }
  }

  @Test
  void theIndicatorTurnsJustPastEquivalenceAndOnlyOnceAdded() {
    JsonNode noIndicator = add(start(), 30.00);
    assertThat(model.observable(noIndicator).path("colour").asText()).isEqualTo("COLOURLESS");
    JsonNode state = model.apply(start(), "ADD_INDICATOR", null);
    assertThat(model.observable(add(state, 24.95)).path("colour").asText()).isEqualTo("COLOURLESS");
    assertThat(model.observable(add(state, 25.00)).path("colour").asText()).isEqualTo("COLOURLESS");
    assertThat(model.observable(add(state, 25.05)).path("colour").asText()).isEqualTo("PALE_PINK");
    assertThat(model.observable(add(state, 25.10)).path("colour").asText()).isEqualTo("PINK");
  }

  @Test
  void aDifferentAcidConcentrationMovesTheEquivalencePoint() {
    ObjectNode state = model.initialState(mapper.createObjectNode().put("acidVolumeMl", 25.00)
        .put("acidConcentrationM", 0.080).put("baseConcentrationM", 0.100)
        .put("buretteCapacityMl", 50.00));
    assertThat(model.ph(add(state, 20.00))).isCloseTo(7.00, within(0.01));
  }

  @Test
  void repeatedSmallAdditionsEqualOneLargeAddition() {
    JsonNode state = start();
    for (int step = 0; step < 500; step++) {
      state = add(state, 0.05);
    }
    assertThat(state.path("baseAddedHundredths").asInt()).isEqualTo(2500);
    assertThat(model.ph(state)).isEqualTo(model.ph(add(start(), 25.00)));
  }

  @Test
  void theSameActionsAlwaysGiveTheSameState() {
    assertThat(add(start(), 12.35)).isEqualTo(add(start(), 12.35));
  }

  @Test
  void impossibleActionsAreRefusedAndChangeNothing() {
    ObjectNode state = start();
    String before = state.toString();
    for (double volume : new double[] {0, -1, 0.01, 0.049, 0.051, 0.07, 50.05}) {
      assertThatThrownBy(() -> add(state, volume)).isInstanceOf(RejectedAction.class);
    }
    assertThatThrownBy(() -> add(add(state, 40.00), 10.05)).isInstanceOf(RejectedAction.class);
    assertThatThrownBy(() -> model.apply(state, "ADD_TITRANT", mapper.createObjectNode()))
        .isInstanceOf(RejectedAction.class);
    assertThatThrownBy(() -> model.apply(state, "HEAT", null)).isInstanceOf(RejectedAction.class);
    JsonNode withIndicator = model.apply(state, "ADD_INDICATOR", null);
    assertThatThrownBy(() -> model.apply(withIndicator, "ADD_INDICATOR", null))
        .isInstanceOf(RejectedAction.class);
    assertThat(state.toString()).isEqualTo(before);
  }

  @Test
  void theLearnerNeverSeesTheConcentrationBeingMeasured() {
    assertThat(model.observable(start()).has("acidConcentrationM")).isFalse();
    assertThat(model.observable(start()).toString()).doesNotContain("acidConcentration");
  }

  @Test
  void completionNeedsTheIndicatorAndTheEndPoint() {
    assertThat(model.incomplete(start())).containsExactly("Add the indicator.");
    JsonNode indicated = model.apply(start(), "ADD_INDICATOR", null);
    assertThat(model.incomplete(indicated)).hasSize(1);
    assertThat(model.incomplete(add(indicated, 25.05))).isEmpty();
  }
}
