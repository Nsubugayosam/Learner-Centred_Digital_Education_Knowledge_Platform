# VIRTUAL LABORATORY

## Experiment & Scientific Simulation Model

**Document:** Experiment & Scientific Simulation Model  
**Document Number:** 07  
**Version:** 1.0  
**Status:** Scientific Simulation Design Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**Owning Domain:** Virtual Laboratory  
**Owning Service:** `laboratory-service`  
**Initial Subject:** Chemistry  
**Future Subjects:** Physics, Biology, Agriculture and other practical disciplines

---

# 1. Purpose

This document defines how scientific experiments should be represented and executed inside the Virtual Laboratory.

It establishes:

- experiment modelling principles;
- scientific-model authority;
- simulation state;
- actions and transitions;
- variables;
- apparatus;
- materials;
- observations;
- measurements;
- safety;
- scientific validation;
- reproducibility;
- versioning;
- testing;
- future extensibility.

The central rule is:

> **The scientific model determines what happens in the experiment.**

---

# 2. Scientific Simulation Objective

The simulation shall answer:

> Given the current experiment state and a learner action, what scientifically valid state follows?

Conceptually:

```text
Experiment Definition
        +
Current State
        +
Learner Action
        ↓
Scientific Model
        ↓
Next State
        +
Observable Effects
        +
Available Measurements
```

---

# 3. Scientific Authority

The authoritative scientific chain shall be:

```text
Learner Action
      ↓
Scientific Model
      ↓
Simulation
      ↓
Scientific Outcome
```

Not:

```text
Learner Action
      ↓
Generative AI
      ↓
Invented Scientific Outcome
```

AI may explain outcomes but shall never determine them.

---

# 4. Experiment-Specific Modelling

The initial Laboratory shall not attempt to build a universal scientific simulator.

Instead, each experiment or closely related experiment family should define the scientific rules it requires.

For example:

```text
Acid-Carbonate Reaction
```

may define:

- reagents;
- quantities;
- concentration;
- reaction conditions;
- expected gas production;
- temperature effects;
- completion conditions.

This approach makes scientific validation manageable.

---

# 5. Why a Universal Simulator Is Not Initial Scope

A universal simulation engine for all scientific behaviour would introduce:

- unnecessary complexity;
- much larger scientific validation burden;
- more difficult debugging;
- increased performance requirements;
- greater risk of scientifically incorrect behaviour.

The initial goal is:

```text
Validated Experiment
      ↓
Known Scientific Model
      ↓
Reliable Learning Experience
```

---

# 6. Core Simulation Model

The fundamental relationship is:

```text
S(n)
 +
Action
 +
Experiment Rules
      ↓
Transition
      ↓
S(n+1)
```

Where:

- `S(n)` is the current experiment state;
- `Action` is the learner's valid requested action;
- `S(n+1)` is the next scientific state.

---

# 7. Simulation State

Simulation state may contain:

```text
ExperimentState
├── apparatusState
├── materialState
├── quantities
├── concentrations
├── temperature
├── pressure
├── connections
├── positions where relevant
├── proceduralState
├── observableEffects
├── measurementState
└── safetyState
```

The exact state depends on the experiment.

---

# 8. State Should Be Minimal

The model should store only scientifically or operationally meaningful state.

Avoid treating rendering details as scientific state.

For example:

```text
beakerPixelX
```

may be frontend state.

While:

```text
beakerContents
```

may be scientific state.

---

# 9. Learner Action Model

Potential actions include:

```text
SELECT
MOVE
PLACE
POUR
TRANSFER
MEASURE
MIX
STIR
HEAT
COOL
FILTER
ADD
CONNECT
DISCONNECT
OBSERVE
```

Different experiments support different subsets.

---

# 10. Action Command

A conceptual action command may contain:

```text
actionType
sourceObject
targetObject
quantity
unit
duration
parameters
```

Only fields relevant to the action should be required.

---

# 11. Action Validation

Before an action changes scientific state, the system should determine:

```text
Is this action supported?
Is the source valid?
Is the target valid?
Is the requested quantity valid?
Is the apparatus compatible?
Is this action allowed in the current state?
Is it permitted by the experiment mode?
```

---

# 12. Invalid Action

An invalid action may produce:

```text
REJECTED
```

or an educational consequence.

Example:

```text
Attempt to pour into incompatible apparatus
      ↓
Action rejected or simulated failure
```

depending on experiment design.

---

# 13. Scientific Consequence vs UI Error

The domain should distinguish between:

```text
Scientifically meaningful mistake
```

and:

```text
Invalid software interaction
```

For example:

```text
Adding too much reagent
```

may be a meaningful scientific mistake.

While:

```text
Malformed API request
```

is a software validation error.

---

# 14. Apparatus Definition

Apparatus may include properties such as:

```text
apparatusId
apparatusType
capacity
precision
compatibility
supportedActions
initialState
```

---

# 15. Apparatus Runtime State

Runtime state may include:

```text
contents
currentVolume
temperature
connectedTo
positionState
condition
```

where required.

---

# 16. Material Definition

Material definitions may include:

```text
materialId
name
physicalState
concentration
density
colour
temperature
experimentProperties
```

Only scientifically required properties should be modelled.

---

# 17. Material Quantity

Scientific quantities should use explicit units.

For example:

```text
Quantity
├── value = 25
└── unit = mL
```

Avoid storing scientifically meaningful values only as free-form text.

---

# 18. Unit Handling

The system should represent compatible scientific units explicitly.

Potential categories include:

```text
Volume
Mass
Temperature
Time
Concentration
Pressure
Length
Current
Voltage
```

depending on subject.

---

# 19. Unit Normalisation

Where calculations require normalisation:

```text
25 mL
      ↓
0.025 L
```

may occur internally.

The learner-facing representation may remain appropriate to the experiment.

---

# 20. Variable Model

Variables may be categorised as:

```text
INDEPENDENT
DEPENDENT
CONTROLLED
MEASURED
DERIVED
```

---

# 21. Variable Example

For a reaction experiment:

```text
Independent:
temperature

Controlled:
concentration

Measured:
reaction time

Derived:
reaction rate
```

---

# 22. Variable Constraints

Variables may define:

```text
minimum
maximum
step
allowedValues
unit
precision
```

where applicable.

---

# 23. Procedure Model

An experiment may define:

```text
Procedure
├── steps
├── dependencies
├── optionalSteps
├── invalidSequences
└── completionCriteria
```

---

# 24. Procedure and Learning Mode

The same experiment may expose different levels of procedure detail.

Example:

```text
GUIDED
→ explicit steps

PRACTICE
→ reduced guidance

INDEPENDENT
→ objective + resources

ASSESSMENT
→ controlled instructions only
```

---

# 25. Scientific Rule

A scientific rule may be expressed as:

```text
Condition
      ↓
Transformation
      ↓
Result
```

Example:

```text
If Material A and Material B are combined
under permitted conditions
      ↓
Reaction Rule
      ↓
New Materials + Observable Effects
```

---

# 26. Formula-Based Model

Some experiments may use direct equations.

Example conceptual form:

```text
output = f(input variables)
```

Examples in future subjects could include:

- Ohm's law;
- motion relationships;
- dilution equations;
- energy equations.

---

# 27. State-Machine Model

Some practical activities are better represented through states.

Example:

```text
UNPREPARED
   ↓
APPARATUS_READY
   ↓
MATERIAL_ADDED
   ↓
REACTION_ACTIVE
   ↓
OBSERVATION_READY
   ↓
COMPLETE
```

---

# 28. Hybrid Model

An experiment may combine:

```text
State Machine
+
Scientific Formula
+
Rule-Based Logic
```

There is no requirement that every experiment use exactly one model type.

---

# 29. Scientific Model Abstraction

The architecture may eventually expose a common abstraction such as:

```text
ScientificModel

evaluate(
    currentState,
    action
)
→ SimulationTransition
```

The exact implementation language and class structure should remain flexible.

---

# 30. Simulation Transition

A transition may contain:

```text
previousState
action
newState
observableEffects
measurementChanges
safetyOutcome
procedureOutcome
```

---

# 31. Observable Effect

An observable effect represents what can legitimately be perceived by the learner.

Examples:

```text
COLOUR_CHANGE
GAS_PRODUCTION
PRECIPITATE
TEMPERATURE_CHANGE
STATE_CHANGE
MOVEMENT
LIGHT
```

---

# 32. Observable Effect Is Not Learner Observation

These concepts must remain separate.

```text
Simulation:
colour changed to blue

Learner:
"I observed that the liquid became dark blue."
```

The learner may misunderstand or fail to notice an effect.

That difference may be educationally useful.

---

# 33. Measurement State

Scientific state may expose values that can be measured.

Example:

```text
actualTemperature = 43.2°C
```

A virtual instrument may then display:

```text
43°C
```

depending on precision.

---

# 34. Instrument Precision

Measurement tools may contain:

```text
precision
resolution
minimum
maximum
unit
```

This can support meaningful practical learning.

---

# 35. Measurement Error

Where educationally appropriate, measurements may include controlled instrument limitations.

This must be:

- scientifically justified;
- documented;
- testable.

Avoid arbitrary noise merely to make simulation appear realistic.

---

# 36. Deterministic Behaviour

Where science is deterministic:

```text
Same Relevant Inputs
        ↓
Same Outcome
```

should normally hold.

This is particularly important for:

- assessments;
- debugging;
- scientific validation;
- reproducibility.

---

# 37. Controlled Randomness

Some future experiments may require variability.

If randomness is used, it must be:

- bounded;
- intentional;
- scientifically justified;
- testable.

---

# 38. Seeded Randomness

For formal assessment or reproduction, the simulation may preserve a:

```text
randomSeed
```

or equivalent configuration.

This allows an experiment to be replayed consistently.

---

# 39. Scientific Model Version

Every meaningful scientific behaviour change should create a new model version.

Example:

```text
MODEL-CHEM-001
Version 1
Version 2
```

---

# 40. Experiment-Version Relationship

A published experiment version should point to the model version it uses.

```text
ExperimentVersion 2
      ↓
ScientificModelVersion 3
```

Historical attempts preserve both.

---

# 41. Historical Reproducibility

A historical attempt should allow the platform to determine:

```text
Experiment Version
Scientific Model Version
Relevant Initial Conditions
Relevant Actions
```

needed to interpret that attempt.

---

# 42. Scientific Validation Dataset

Every important model should have validated cases.

Conceptual structure:

```text
Test Case
├── initial conditions
├── learner action
├── expected outcome
├── expected observable effects
├── expected measurements
└── tolerance
```

---

# 43. Reference Cases

Reference cases should be prepared or reviewed by:

- subject experts;
- laboratory educators;
- scientific reviewers.

They should not be generated blindly from the same software implementation being tested.

---

# 44. Boundary Testing

Scientific models should test:

- zero values;
- minimum values;
- maximum values;
- threshold conditions;
- invalid conditions;
- unit boundaries;
- unexpected sequences.

---

# 45. Invalid Scientific State

The system should prevent impossible internal state where possible.

Example:

```text
volume = -25 mL
```

should be invalid.

---

# 46. Conservation and Domain Invariants

Where applicable, scientific models should encode meaningful domain invariants.

Examples may include:

- quantity constraints;
- conservation rules;
- circuit rules;
- physical bounds.

Exact invariants depend on the scientific subject.

---

# 47. Scientific Model Failure

If the model fails unexpectedly:

```text
ScientificModelFailure
```

should occur.

The system must not:

```text
Ask AI to make up a likely result.
```

---

# 48. Failure Response

A learner-facing failure should provide a safe message.

Example:

> The experiment could not continue because the simulation encountered an error.

Operational diagnostics may include correlation ID and trace information.

---

# 49. Safety Model

Safety may be modelled separately from scientific outcome when useful.

Conceptually:

```text
Action
 ↓
Scientific Evaluation
 +
Safety Evaluation
```

---

# 50. Safety Outcome

Possible outcomes:

```text
SAFE
WARNING
UNSAFE_SIMULATED
PROCEDURE_BLOCKED
ATTEMPT_FAILED
```

depending on experiment requirements.

---

# 51. Safety in Guided Mode

Guided Mode may warn before an unsafe action.

---

# 52. Safety in Exploration Mode

Future exploration may allow safe simulation of certain unsafe consequences for educational purposes.

---

# 53. Safety in Assessment Mode

Safety behaviour may contribute to formal practical evidence.

---

# 54. Completion Model

An experiment may define completion criteria.

Example:

```text
Required Procedure Complete
+
Required Observation Recorded
+
Required Measurement Recorded
+
Conclusion Submitted
        ↓
COMPLETED
```

---

# 55. Completion Is Not Mastery

This invariant remains:

```text
Experiment Completed
        ≠
Concept Mastered
```

Completion produces evidence.

Learner Progress interprets evidence.

---

# 56. Attempt Failure

An attempt may end unsuccessfully while still producing useful evidence.

Example:

```text
Experiment Failed
      ↓
Observation + Mistake Evidence
      ↓
Learner Reflection
```

Failure may still contribute to learning.

---

# 57. Client Rendering

The frontend may use simulation outputs to animate:

- colour;
- movement;
- filling;
- heating;
- bubbling;
- precipitation.

Rendering is a presentation layer.

---

# 58. Client Must Not Invent Scientific Outcome

If backend scientific state says:

```text
no precipitate
```

the frontend must not display:

```text
precipitate formed
```

because an animation expected it.

---

# 59. Optimistic Interaction

The frontend may optimistically animate low-risk interactions such as moving apparatus.

But authoritative scientific outcomes must reconcile with trusted simulation state.

---

# 60. Initial Runtime Model

The first implementation should favour a straightforward flow:

```text
Learner Action
      ↓
API Request
      ↓
Laboratory Service
      ↓
Scientific Model
      ↓
Updated State
      ↓
Response
      ↓
Frontend Renders
```

---

# 61. Real-Time Future

Only introduce more complex real-time interaction when experiments require it.

Possible future technologies:

```text
WebSocket
Server-Sent Events
```

The browser must never connect directly to Kafka.

---

# 62. Simulation Persistence

Not every frame of state needs database persistence.

Persist meaningful state required for:

- recovery;
- evidence;
- assessment;
- history;
- reproducibility.

---

# 63. Action History

High-value actions may be stored.

Examples:

```text
Added reagent
Recorded measurement
Changed temperature
Connected apparatus
```

Avoid excessive event storage with no educational value.

---

# 64. State Snapshot

The implementation may use snapshots where useful for:

- session recovery;
- long-running experiments;
- assessment evidence.

This should be introduced only if needed.

---

# 65. Simulation Event vs Kafka Event

Internal simulation transitions are not automatically Kafka events.

Kafka should carry cross-domain business events.

Example:

```text
ExperimentCompleted
```

not every internal state change.

---

# 66. Scientific Model Testing

Required testing includes:

```text
Unit Tests
Scientific Regression Tests
Boundary Tests
Invalid Input Tests
Version Regression
```

---

# 67. Integration Testing

Integration tests should verify:

```text
Experiment Version
      ↓
Scientific Model
      ↓
Attempt Action
      ↓
Stored State
```

works correctly.

---

# 68. Playwright Validation

Browser tests should confirm that:

```text
Learner Action
      ↓
Simulation Response
      ↓
Correct Rendering
```

is represented properly.

---

# 69. Scientific Review

Automated tests are not enough.

Before publication, a competent scientific reviewer should validate:

- model assumptions;
- expected outcomes;
- ranges;
- units;
- edge cases;
- safety behaviour.

---

# 70. Educational Review

A scientifically correct model can still be educationally poor.

Educational review should assess:

- whether complexity matches learner level;
- whether observations are understandable;
- whether feedback supports learning;
- whether variables reinforce intended concepts.

---

# 71. Model Documentation

Each important scientific model should document:

```text
Purpose
Inputs
Outputs
Assumptions
Supported Range
Known Simplifications
Validation References
Version
```

---

# 72. Simplification Transparency

Educational simulations may simplify reality.

A simplification is acceptable if:

- scientifically defensible for the target level;
- documented;
- does not create a major misconception.

---

# 73. Example Simplification

A beginner experiment may omit minor environmental effects where they are not educationally important.

The simplification should not produce fundamentally incorrect science.

---

# 74. Model Complexity Principle

Use:

```text
Simplest Model
that is scientifically valid
for the learning objective
```

rather than maximum realism.

---

# 75. Future Physics Models

Physics may introduce:

```text
kinematics
force
circuits
waves
optics
heat
```

The model framework should accommodate these without forcing chemistry-specific assumptions.

---

# 76. Future Biology Models

Biology practicals may be less calculation-heavy and more observation/state-oriented.

The architecture should support this.

---

# 77. Future Agriculture Models

Agricultural practicals may include:

- plant measurements;
- soil testing;
- growth conditions;
- process simulations.

---

# 78. Model Plugin Direction

A future internal pattern may allow:

```text
ExperimentDefinition
      ↓
ScientificModelHandler
```

per experiment/model family.

This remains an internal architecture detail.

---

# 79. Avoid Premature Abstraction

Do not build an elaborate plugin platform before implementing real experiments.

Preferred evolution:

```text
Experiment 1
 ↓
Experiment 2
 ↓
Identify Common Concepts
 ↓
Experiment 3
 ↓
Refine Abstraction
```

---

# 80. Initial Scientific Framework

A useful minimal abstraction may consist of:

```text
State
Action
Rule
Transition
ObservableEffect
MeasurementProvider
SafetyRule
```

This is a starting direction, not a rigid implementation requirement.

---

# 81. Initial Chemistry Experiment Selection

Initial experiments should collectively test different capabilities.

Possible characteristics:

- volume measurement;
- colour change;
- reaction;
- gas formation;
- heating;
- titration;
- data recording.

Exact experiments require scientific and curriculum review.

---

# 82. Initial Experiment Quantity

Recommended:

```text
3–5 experiments
```

before expanding.

---

# 83. Expansion Criteria

Add more experiments only when:

- runtime architecture is stable;
- scientific validation process works;
- learners can use existing experiments;
- feedback demonstrates educational value.

---

# 84. Simulation Extraction

A future dedicated execution service may be justified if:

```text
Simulation workload
      ↓
Requires independent scaling / runtime
```

Until then, simulation remains within `laboratory-service`.

---

# 85. Scientific Data Security

Scientific-model configuration should only be editable by authorised roles.

Published model definitions must be protected from casual modification.

---

# 86. Assessment Integrity

In Assessment Mode:

- client state cannot determine final result;
- scientific state must be trusted;
- model/version references must be preserved;
- relevant attempt evidence must be persisted.

---

# 87. Observability

Simulation execution should produce technical telemetry such as:

```text
modelVersion
experimentVersion
simulationDuration
failureType
```

where appropriate.

Avoid placing private learner notebook content into telemetry.

---

# 88. OpenTelemetry

Simulation execution should participate in OpenTelemetry traces.

Example:

```text
POST attempt action
      ↓
simulation span
      ↓
database span
```

---

# 89. Jaeger

Jaeger should make it possible to investigate simulation failures across:

```text
Gateway
 ↓
Laboratory Service
 ↓
Scientific Model
 ↓
Persistence
```

---

# 90. Scientific Error Monitoring

Repeated scientific-model failures should generate operational alerts.

Scientific errors should never be silently treated as valid outcomes.

---

# 91. Architecture Invariants

The following must remain true:

1. scientific outcomes are model-derived;
2. AI does not determine outcomes;
3. experiment versions are explicit;
4. scientific-model versions are explicit where required;
5. historical attempts retain version references;
6. observations are learner records;
7. simulated effects remain separate from learner observations;
8. units are explicit where measurements matter;
9. scientific-model failures do not generate invented results;
10. client rendering does not become scientific authority;
11. completion does not equal mastery;
12. complexity grows from validated experiments rather than speculative abstraction.

---

# 92. Final Scientific Simulation Principle

The Virtual Laboratory should not ask:

> **How can we make this animation look like a laboratory?**

It should ask:

> **What scientific state exists, what action did the learner perform, and what scientifically valid consequence follows?**

The final model is:

```text
Validated Scientific Rules
        +
Trusted Experiment State
        +
Learner Action
        ↓
Scientifically Valid Transition
        ↓
Observable Practical Experience
```

> **Scientific correctness is the foundation; visual representation exists to help the learner understand and interact with that scientific truth.**