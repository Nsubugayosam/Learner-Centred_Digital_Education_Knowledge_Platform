package com.nilechainlabs.laboratory.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Identifying metal ions from the colour they give a flame (simulation model section 71). Unlike
 * the titration this is qualitative: the result is judged from observation, with no reading.
 *
 * <p><b>Purpose:</b> identify the metal ion in unknown salts. <b>Inputs:</b> labelled samples, each
 * with a hidden metal ion. <b>Outputs:</b> the flame colour seen for each sample.
 *
 * <p><b>Science:</b> heat excites electrons in the metal ion; they emit light of characteristic
 * wavelengths as they fall back. Taken here as lithium crimson, sodium yellow, potassium lilac,
 * calcium orange-red and copper green. A loop not cleaned between samples carries residue, so the
 * flame shows mixed colours: a real consequence of poor technique, not a refused action (section
 * 13). A loop starts unclean, because a used loop always carries something.
 *
 * <p><b>Assumptions and simplifications:</b> one metal ion per sample; no anion effect; each colour
 * is one fixed category, though real shades vary; every residue gives the same MIXED result, though
 * in reality sodium's yellow tends to mask the others. Viewing through cobalt glass is not
 * modelled. <b>Supported range:</b> the five ions listed.
 *
 * <p><b>Validation status:</b> colours are from general school chemistry, and NOT yet reviewed by a
 * scientific reviewer. It must not be published until it has been.
 */
@Component
public class FlameTestModel implements ScientificModel {
  private static final Map<String, String> FLAME = Map.of("LITHIUM", "CRIMSON", "SODIUM", "YELLOW",
      "POTASSIUM", "LILAC", "CALCIUM", "ORANGE_RED", "COPPER", "GREEN");
  private static final String MIXED = "MIXED";
  private final ObjectMapper mapper;

  public FlameTestModel(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public String key() {
    return "metal-ion-flame-test";
  }

  @Override
  public int version() {
    return 1;
  }

  @Override
  public ObjectNode initialState(JsonNode parameters) {
    JsonNode samples = parameters.get("samples");
    if (samples == null || !samples.isArray() || samples.isEmpty()) {
      throw new IllegalArgumentException("Invalid experiment parameter: samples");
    }
    Set<String> labels = new HashSet<>();
    ArrayNode tested = mapper.createArrayNode();
    for (JsonNode sample : samples) {
      String label = sample.path("label").asText("");
      if (label.isBlank() || !labels.add(label)
          || !FLAME.containsKey(sample.path("cation").asText(""))) {
        throw new IllegalArgumentException("Invalid experiment parameter: samples");
      }
      ObjectNode entry = tested.addObject();
      entry.put("label", label);
      entry.put("cation", sample.path("cation").asText());
      entry.putNull("flame");
      entry.put("testedClean", false);
    }
    ObjectNode state = mapper.createObjectNode();
    state.set("samples", tested);
    state.put("loopClean", false);
    state.putNull("flame");
    return state;
  }

  @Override
  public ObjectNode apply(JsonNode state, String actionType, JsonNode parameters) {
    ObjectNode next = state.deepCopy();
    switch (actionType) {
      case "CLEAN_LOOP" -> {
        if (state.path("loopClean").asBoolean()) {
          throw new RejectedAction("The loop is already clean.");
        }
        next.put("loopClean", true);
        next.putNull("flame");
      }
      case "TEST_SAMPLE" -> {
        ObjectNode sample = sample(next, parameters);
        boolean clean = state.path("loopClean").asBoolean();
        String flame = clean ? FLAME.get(sample.path("cation").asText()) : MIXED;
        sample.put("flame", flame);
        sample.put("testedClean", clean || sample.path("testedClean").asBoolean());
        next.put("flame", flame);
        next.put("loopClean", false);
      }
      default -> throw new RejectedAction("This experiment does not support that action.");
    }
    return next;
  }

  private static ObjectNode sample(ObjectNode state, JsonNode parameters) {
    String label = parameters == null ? "" : parameters.path("sample").asText("");
    for (JsonNode sample : state.path("samples")) {
      if (label.equals(sample.path("label").asText())) {
        return (ObjectNode) sample;
      }
    }
    throw new RejectedAction("Choose one of the samples on the bench.");
  }

  @Override
  public ObjectNode observable(JsonNode state) {
    ObjectNode view = mapper.createObjectNode();
    ArrayNode samples = view.putArray("samples");
    for (JsonNode sample : state.path("samples")) {
      ObjectNode entry = samples.addObject();
      entry.put("label", sample.path("label").asText());
      entry.set("flame", sample.path("flame"));
    }
    view.put("loopClean", state.path("loopClean").asBoolean());
    view.set("flame", state.path("flame"));
    return view;
  }

  @Override
  public List<String> incomplete(JsonNode state) {
    List<String> missing = new ArrayList<>();
    for (JsonNode sample : state.path("samples")) {
      if (!sample.path("testedClean").asBoolean()) {
        missing.add("Test sample " + sample.path("label").asText() + " on a clean loop.");
      }
    }
    return missing;
  }
}
