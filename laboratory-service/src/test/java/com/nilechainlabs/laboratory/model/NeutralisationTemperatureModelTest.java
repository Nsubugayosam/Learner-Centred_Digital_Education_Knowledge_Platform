package com.nilechainlabs.laboratory.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.nilechainlabs.laboratory.model.ScientificModel.RejectedAction;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * AGENTS.md 56. Expected values were worked out by hand from T = T0 + n * H / (m * c) before the
 * model was written. They guard against regressions, and are not the independent validation a
 * scientific reviewer must still provide.
 */
class NeutralisationTemperatureModelTest {
  private final ObjectMapper mapper = new ObjectMapper();
  private final NeutralisationTemperatureModel model = new NeutralisationTemperatureModel(mapper);

  private ObjectNode start(double acidConcentration) {
    return model.initialState(mapper.valueToTree(Map.of("acidVolumeMl", 25.0, "acidConcentrationM",
        acidConcentration, "baseConcentrationM", 1.0, "startTemperatureC", 21.0, "baseAvailableMl",
        50.0)));
  }

  private ObjectNode add(JsonNode state, Object volume) {
    return model.apply(state, "ADD_BASE", mapper.valueToTree(Map.of("volumeMl", volume)));
  }

  @ParameterizedTest
  @CsvSource({"0,21.0", "5,23.3", "25,27.8", "30,27.2", "50,25.6"})
  void matchesHandCalculatedTemperatures(int baseMl, double expected) {
    assertThat(model.reading(start(1.0), baseMl)).isEqualTo(expected);
  }

  @Test
  void theTemperaturePeaksExactlyAtEquivalence() {
    ObjectNode state = start(0.8);
    int peak = 0;
    for (int volume = 1; volume <= 50; volume++) {
      if (model.reading(state, volume) > model.reading(state, peak)) {
        peak = volume;
      }
    }
    assertThat(peak).isEqualTo(20);
  }

  @Test
  void theLearnerOnlySeesTheThermometerNeverTheAcidConcentration() {
    ObjectNode view = model.observable(add(add(start(1.0), 25), 5));
    assertThat(view.path("thermometerC").asDouble()).isEqualTo(27.2);
    assertThat(view.path("highestTemperatureC").asDouble()).isEqualTo(27.8);
    assertThat(view.path("readings").size()).isEqualTo(3);
    assertThat(view.toString()).doesNotContain("acidConcentration");
  }

  @Test
  void anAssistantSeesTheCurveButNotTheNumbersThatGiveTheConcentration() {
    ObjectNode view = model.explainable(add(start(1.0), 25));
    assertThat(view.path("thermometerC").asDouble()).isEqualTo(27.8);
    assertThat(view.has("readings")).isTrue();
    assertThat(view.toString()).doesNotContain("acidVolumeMl", "baseConcentrationM",
        "acidConcentration");
  }

  @Test
  void theProcedureIsCompleteOnlyOnceTheTemperatureHasFallen() {
    ObjectNode rising = add(start(1.0), 25);
    assertThat(model.incomplete(rising)).hasSize(1);
    assertThat(model.incomplete(add(rising, 5))).isEmpty();
  }

  @Test
  void refusedActionsChangeNothing() {
    ObjectNode state = add(start(1.0), 45);
    assertThatThrownBy(() -> add(state, 6)).isInstanceOf(RejectedAction.class);
    assertThatThrownBy(() -> add(state, 0)).isInstanceOf(RejectedAction.class);
    assertThatThrownBy(() -> add(state, -1)).isInstanceOf(RejectedAction.class);
    assertThatThrownBy(() -> add(state, 1.5)).isInstanceOf(RejectedAction.class);
    assertThatThrownBy(() -> model.apply(state, "CLEAN_LOOP", null))
        .isInstanceOf(RejectedAction.class);
    assertThat(model.observable(state).path("baseAddedMl").asInt()).isEqualTo(45);
  }

  @Test
  void aWholeVolumeWrittenAsADecimalIsAccepted() {
    assertThat(model.observable(add(start(1.0), 5.0)).path("baseAddedMl").asInt()).isEqualTo(5);
  }

  @Test
  void theSameActionsAlwaysGiveTheSameOutcome() {
    assertThat(add(start(1.0), 10)).isEqualTo(add(start(1.0), 10));
  }

  @Test
  void invalidParametersAreRefusedWhenTheVersionIsLoaded() {
    assertThatThrownBy(() -> model.initialState(mapper.createObjectNode()))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
