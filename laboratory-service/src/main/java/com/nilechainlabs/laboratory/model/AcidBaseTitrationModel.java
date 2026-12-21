package com.nilechainlabs.laboratory.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Strong acid titrated with strong base, phenolphthalein indicator (simulation model section 71).
 *
 * <p><b>Purpose:</b> find an acid's concentration from a titre. <b>Inputs:</b> acid volume and
 * concentration, base concentration, burette capacity. <b>Outputs:</b> burette reading, solution
 * colour, pH meter reading.
 *
 * <p><b>Science:</b> with net strong acid {@code d = (n(H+) - n(OH-)) / V}, charge balance and the
 * water equilibrium give {@code [H+] = (d + sqrt(d^2 + 4 Kw)) / 2}, so pH is continuous through the
 * equivalence point, where it is exactly 7.00 at 25 C.
 *
 * <p><b>Assumptions and simplifications:</b> 25 C, so Kw = 1.0e-14; complete dissociation;
 * concentrations stand in for activities; volumes are additive; mixing is instant; the indicator
 * adds no volume and does not shift the pH. Phenolphthalein is colourless below pH 8.2, pale pink
 * from 8.2 to 10.0 and pink above 10.0; its fading at very high pH is not modelled. <b>Supported
 * range:</b> one burette fill, with no instrument error beyond the reading resolution.
 *
 * <p><b>Validation status:</b> checked against standard textbook values by automated tests, but NOT
 * yet reviewed by a scientific reviewer. It must not be published until it has been.
 */
@Component
public class AcidBaseTitrationModel implements ScientificModel {
  private static final double KW = 1.0e-14;
  private static final int STEP_HUNDREDTHS = 5;
  private final ObjectMapper mapper;

  public AcidBaseTitrationModel(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public String key() {
    return "strong-acid-strong-base-titration";
  }

  @Override
  public int version() {
    return 1;
  }

  @Override
  public ObjectNode initialState(JsonNode parameters) {
    ObjectNode state = mapper.createObjectNode();
    state.put("acidVolumeMl", required(parameters, "acidVolumeMl"));
    state.put("acidConcentrationM", required(parameters, "acidConcentrationM"));
    state.put("baseConcentrationM", required(parameters, "baseConcentrationM"));
    state.put("buretteCapacityMl", required(parameters, "buretteCapacityMl"));
    // Whole hundredths of a millilitre, so repeated additions never accumulate rounding error.
    state.put("baseAddedHundredths", 0);
    state.put("indicatorAdded", false);
    return state;
  }

  @Override
  public ObjectNode apply(JsonNode state, String actionType, JsonNode parameters) {
    ObjectNode next = state.deepCopy();
    switch (actionType) {
      case "ADD_INDICATOR" -> {
        if (state.path("indicatorAdded").asBoolean()) {
          throw new RejectedAction("The indicator is already in the flask.");
        }
        next.put("indicatorAdded", true);
      }
      case "ADD_TITRANT" -> next.put("baseAddedHundredths",
          state.path("baseAddedHundredths").asInt() + volume(state, parameters));
      default -> throw new RejectedAction("This experiment does not support that action.");
    }
    return next;
  }

  private int volume(JsonNode state, JsonNode parameters) {
    JsonNode requested = parameters == null ? null : parameters.get("volumeMl");
    if (requested == null || !requested.isNumber()) {
      throw new RejectedAction("Enter a volume in millilitres.");
    }
    BigDecimal hundredths = new BigDecimal(requested.asText()).movePointRight(2);
    BigDecimal step = BigDecimal.valueOf(STEP_HUNDREDTHS);
    if (hundredths.compareTo(step) < 0 || hundredths.remainder(step).signum() != 0) {
      throw new RejectedAction("This simulation adds base in 0.05 mL steps. "
          + "Enter at least 0.05 mL.");
    }
    int capacity = (int) Math.round(state.path("buretteCapacityMl").asDouble() * 100);
    int remaining = capacity - state.path("baseAddedHundredths").asInt();
    if (hundredths.compareTo(BigDecimal.valueOf(remaining)) > 0) {
      throw new RejectedAction("The burette does not hold that much more solution.");
    }
    return hundredths.intValueExact();
  }

  @Override
  public ObjectNode observable(JsonNode state) {
    double ph = ph(state);
    ObjectNode view = mapper.createObjectNode();
    view.put("buretteReadingMl", state.path("baseAddedHundredths").asInt() / 100.0);
    view.put("buretteCapacityMl", state.path("buretteCapacityMl").asDouble());
    view.put("acidVolumeMl", state.path("acidVolumeMl").asDouble());
    view.put("baseConcentrationM", state.path("baseConcentrationM").asDouble());
    view.put("indicatorAdded", state.path("indicatorAdded").asBoolean());
    view.put("colour", colour(state, ph));
    view.put("phMeterReading", BigDecimal.valueOf(ph).setScale(2, RoundingMode.HALF_UP)
        .doubleValue());
    return view;
  }

  @Override
  public ObjectNode explainable(JsonNode state) {
    // Colour and pH explain what happened; the volumes and concentration would give the answer.
    ObjectNode view = observable(state);
    view.remove(List.of("buretteReadingMl", "buretteCapacityMl", "acidVolumeMl",
        "baseConcentrationM"));
    return view;
  }

  @Override
  public List<String> incomplete(JsonNode state) {
    List<String> missing = new ArrayList<>();
    if (!state.path("indicatorAdded").asBoolean()) {
      missing.add("Add the indicator.");
    } else if ("COLOURLESS".equals(colour(state, ph(state)))) {
      missing.add("Reach the end point: add base until the indicator changes colour.");
    }
    return missing;
  }

  @Override
  public List<Reading> readings() {
    return List.of(new Reading("TITRE", "mL", "Titre", "buretteReadingMl", "Record your titre."));
  }

  /** pH from charge balance; exposed for scientific regression tests. */
  double ph(JsonNode state) {
    double acidLitres = state.path("acidVolumeMl").asDouble() / 1000;
    double baseLitres = state.path("baseAddedHundredths").asInt() / 100.0 / 1000;
    double acidMoles = state.path("acidConcentrationM").asDouble() * acidLitres;
    double baseMoles = state.path("baseConcentrationM").asDouble() * baseLitres;
    double net = (acidMoles - baseMoles) / (acidLitres + baseLitres);
    // The two algebraic forms of the root; each avoids cancellation on its own side of zero.
    double root = Math.sqrt(net * net + 4 * KW);
    double hydrogen = net >= 0 ? (net + root) / 2 : 2 * KW / (root - net);
    return -Math.log10(hydrogen);
  }

  private static String colour(JsonNode state, double ph) {
    if (!state.path("indicatorAdded").asBoolean() || ph < 8.2) {
      return "COLOURLESS";
    }
    return ph < 10.0 ? "PALE_PINK" : "PINK";
  }

  private static double required(JsonNode parameters, String field) {
    JsonNode value = parameters.get(field);
    if (value == null || !value.isNumber() || value.asDouble() <= 0) {
      throw new IllegalArgumentException("Invalid experiment parameter: " + field);
    }
    return value.asDouble();
  }
}
