package com.nilechainlabs.laboratory.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.nilechainlabs.laboratory.model.ScientificModel.RejectedAction;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * AGENTS.md 56. These colours come from general school chemistry and guard against regressions.
 * They are not the independent validation a scientific reviewer must still provide.
 */
class FlameTestModelTest {
  private final ObjectMapper mapper = new ObjectMapper();
  private final FlameTestModel model = new FlameTestModel(mapper);

  private ObjectNode start(String... labelAndCation) {
    var samples = mapper.createArrayNode();
    for (int index = 0; index < labelAndCation.length; index += 2) {
      samples.addObject().put("label", labelAndCation[index])
          .put("cation", labelAndCation[index + 1]);
    }
    return model.initialState(mapper.createObjectNode().set("samples", samples));
  }

  private ObjectNode clean(JsonNode state) {
    return model.apply(state, "CLEAN_LOOP", null);
  }

  private ObjectNode test(JsonNode state, String label) {
    return model.apply(state, "TEST_SAMPLE", mapper.valueToTree(Map.of("sample", label)));
  }

  @ParameterizedTest
  @CsvSource({"LITHIUM,CRIMSON", "SODIUM,YELLOW", "POTASSIUM,LILAC", "CALCIUM,ORANGE_RED",
      "COPPER,GREEN"})
  void aCleanLoopShowsEachIonsColour(String cation, String flame) {
    ObjectNode after = test(clean(start("A", cation)), "A");
    assertThat(model.observable(after).path("flame").asText()).isEqualTo(flame);
    assertThat(model.incomplete(after)).isEmpty();
  }

  @Test
  void anUncleanedLoopGivesAMixedFlameThatDoesNotCount() {
    ObjectNode after = test(start("A", "SODIUM"), "A");
    assertThat(model.observable(after).path("flame").asText()).isEqualTo("MIXED");
    assertThat(model.incomplete(after)).containsExactly("Test sample A on a clean loop.");
  }

  @Test
  void theLoopMustBeCleanedAgainBetweenSamples() {
    ObjectNode first = test(clean(start("A", "COPPER", "B", "LITHIUM")), "A");
    assertThat(model.observable(first).path("loopClean").asBoolean()).isFalse();
    assertThat(model.observable(test(first, "B")).path("flame").asText()).isEqualTo("MIXED");
    assertThat(model.observable(test(clean(first), "B")).path("flame").asText())
        .isEqualTo("CRIMSON");
  }

  @Test
  void aLaterDirtyTestDoesNotUndoAnEarlierCleanOne() {
    ObjectNode after = test(test(clean(start("A", "COPPER")), "A"), "A");
    assertThat(model.observable(after).path("flame").asText()).isEqualTo("MIXED");
    assertThat(model.incomplete(after)).isEmpty();
  }

  @Test
  void theObservableViewNeverNamesTheHiddenIon() {
    ObjectNode after = test(clean(start("A", "POTASSIUM", "B", "COPPER")), "A");
    assertThat(model.observable(after).toString()).doesNotContain("POTASSIUM", "COPPER", "cation");
    assertThat(model.observable(after).path("samples").get(1).path("flame").isNull()).isTrue();
  }

  @Test
  void refusedActionsChangeNothing() {
    ObjectNode state = clean(start("A", "SODIUM"));
    assertThatThrownBy(() -> clean(state)).isInstanceOf(RejectedAction.class);
    assertThatThrownBy(() -> test(state, "Z")).isInstanceOf(RejectedAction.class);
    assertThatThrownBy(() -> model.apply(state, "ADD_TITRANT", null))
        .isInstanceOf(RejectedAction.class);
    assertThat(model.observable(state).path("loopClean").asBoolean()).isTrue();
  }

  @Test
  void theSameActionsAlwaysGiveTheSameOutcome() {
    assertThat(test(clean(start("A", "CALCIUM")), "A"))
        .isEqualTo(test(clean(start("A", "CALCIUM")), "A"));
  }

  @Test
  void badSamplesAreRefusedWhenTheVersionIsLoaded() {
    for (List<String> sample : List.of(List.of("A", "GOLD"), List.of(" ", "SODIUM"))) {
      assertThatThrownBy(() -> start(sample.get(0), sample.get(1)))
          .isInstanceOf(IllegalArgumentException.class);
    }
    assertThatThrownBy(() -> start("A", "SODIUM", "A", "COPPER"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> model.initialState(mapper.createObjectNode()))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
