package com.nilechainlabs.laboratory.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Temperature change as a strong base is added to a strong acid in an insulated cup (simulation
 * model section 71): the temperature peaks at the equivalence point, then falls as excess solution
 * at the starting temperature dilutes the mixture.
 *
 * <p><b>Purpose:</b> find an acid's concentration from where the temperature peaks. <b>Inputs:</b>
 * acid volume and concentration, base concentration, starting temperature, base available.
 * <b>Outputs:</b> a thermometer reading after each addition.
 *
 * <p><b>Science:</b> {@code T = T0 + n * H / (m * c)}, where {@code n} is the moles of water formed
 * (the smaller of acid and base), {@code H} = 57,100 J/mol, {@code m} the total solution mass in
 * grams and {@code c} = 4.18 J/g/K.
 *
 * <p><b>Assumptions and simplifications:</b> a perfectly insulated cup, so no heat is lost and the
 * cup absorbs none; both solutions start at the same temperature; density 1.00 g/mL and the
 * specific heat capacity of water for every solution; additive volumes; instant mixing; a real
 * thermometer's lag is not modelled. Real results peak lower and show a rounded top. <b>Supported
 * range:</b> whole millilitres of base, read to 0.1 degrees.
 *
 * <p><b>Validation status:</b> checked against hand calculations by automated tests, but NOT yet
 * reviewed by a scientific reviewer, including the value of {@code H}, which sources quote
 * slightly differently. It must not be published until it has been.
 */
@Component
public class NeutralisationTemperatureModel implements ScientificModel {
  private static final double HEAT_JOULES_PER_MOLE = 57100;
  private static final double SPECIFIC_HEAT = 4.18;
  private final ObjectMapper mapper;

  public NeutralisationTemperatureModel(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public String key() {
    return "neutralisation-temperature-change";
  }

  @Override
  public int version() {
    return 1;
  }

  @Override
  public ObjectNode initialState(JsonNode parameters) {
    ObjectNode state = mapper.createObjectNode();
    for (String field : List.of("acidVolumeMl", "acidConcentrationM", "baseConcentrationM",
        "startTemperatureC", "baseAvailableMl")) {
      JsonNode value = parameters.get(field);
      if (value == null || !value.isNumber() || value.asDouble() <= 0) {
        throw new IllegalArgumentException("Invalid experiment parameter: " + field);
      }
      state.put(field, value.asDouble());
    }
    state.put("baseAddedMl", 0);
    state.putArray("volumesRead");
    return state;
  }

  @Override
  public ObjectNode apply(JsonNode state, String actionType, JsonNode parameters) {
    if (!"ADD_BASE".equals(actionType)) {
      throw new RejectedAction("This experiment does not support that action.");
    }
    JsonNode requested = parameters == null ? null : parameters.get("volumeMl");
    if (requested == null || !requested.isNumber()) {
      throw new RejectedAction("Enter a volume in millilitres.");
    }
    BigDecimal volume = new BigDecimal(requested.asText());
    if (volume.signum() <= 0 || volume.stripTrailingZeros().scale() > 0) {
      throw new RejectedAction("Add a whole number of millilitres, at least 1 mL.");
    }
    int added = state.path("baseAddedMl").asInt();
    double left = state.path("baseAvailableMl").asDouble() - added;
    if (volume.compareTo(BigDecimal.valueOf(left)) > 0) {
      throw new RejectedAction("There is not that much base left.");
    }
    ObjectNode next = state.deepCopy();
    int total = added + volume.intValue();
    next.put("baseAddedMl", total);
    ((ArrayNode) next.path("volumesRead")).add(total);
    return next;
  }

  @Override
  public ObjectNode observable(JsonNode state) {
    double start = reading(state, 0);
    double highest = start;
    ObjectNode view = mapper.createObjectNode();
    ArrayNode table = view.putArray("readings");
    table.addObject().put("baseAddedMl", 0).put("temperatureC", start);
    for (JsonNode volume : state.path("volumesRead")) {
      double temperature = reading(state, volume.asInt());
      highest = Math.max(highest, temperature);
      table.addObject().put("baseAddedMl", volume.asInt()).put("temperatureC", temperature);
    }
    view.put("acidVolumeMl", state.path("acidVolumeMl").asDouble());
    view.put("baseConcentrationM", state.path("baseConcentrationM").asDouble());
    view.put("baseAddedMl", state.path("baseAddedMl").asInt());
    view.put("baseAvailableMl", state.path("baseAvailableMl").asDouble());
    view.put("thermometerC", reading(state, state.path("baseAddedMl").asInt()));
    view.put("highestTemperatureC", highest);
    return view;
  }

  @Override
  public ObjectNode explainable(JsonNode state) {
    // The temperature curve explains what happened; these would give the concentration.
    ObjectNode view = observable(state);
    view.remove(List.of("acidVolumeMl", "baseConcentrationM", "baseAvailableMl"));
    return view;
  }

  @Override
  public List<String> incomplete(JsonNode state) {
    ObjectNode view = observable(state);
    boolean pastPeak = view.path("thermometerC").asDouble()
        < view.path("highestTemperatureC").asDouble();
    return pastPeak ? List.of()
        : List.of("Keep adding base until the temperature has started to fall.");
  }

  @Override
  public List<Reading> readings() {
    return List.of(new Reading("HIGHEST_TEMPERATURE", "°C", "Highest temperature",
        "highestTemperatureC", "Record the highest temperature."));
  }

  /** The thermometer after this much base, to 0.1 degrees; exposed for regression tests. */
  double reading(JsonNode state, int baseMl) {
    double acidMl = state.path("acidVolumeMl").asDouble();
    double acidMoles = state.path("acidConcentrationM").asDouble() * acidMl / 1000;
    double baseMoles = state.path("baseConcentrationM").asDouble() * baseMl / 1000;
    double rise = Math.min(acidMoles, baseMoles) * HEAT_JOULES_PER_MOLE
        / ((acidMl + baseMl) * SPECIFIC_HEAT);
    return BigDecimal.valueOf(state.path("startTemperatureC").asDouble() + rise)
        .setScale(1, RoundingMode.HALF_UP).doubleValue();
  }
}
