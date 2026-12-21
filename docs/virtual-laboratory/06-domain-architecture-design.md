# VIRTUAL LABORATORY

## Domain Architecture Design

**Document:** Domain Architecture Design  
**Document Number:** 06  
**Version:** 1.0  
**Status:** Domain Design Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**Owning Service:** `laboratory-service`  
**Owning Database Schema:** `laboratory_schema`

---

# 1. Purpose

This document defines the domain model and internal business boundaries of the Virtual Laboratory.

It establishes:

- key domain concepts;
- aggregates;
- entities;
- value objects;
- lifecycle rules;
- ownership boundaries;
- domain invariants;
- cross-domain references;
- practical-evidence relationships;
- scientific-model boundaries.

The goal is to ensure that the Laboratory's implementation reflects the actual practical-learning domain rather than becoming a collection of unrelated technical classes.

---

# 2. Laboratory Domain Responsibility

The Laboratory domain owns:

> **The definition, execution, observation and evidence of virtual practical experiments.**

The Laboratory does not own the learner as a person.

It does not own curriculum.

It does not own organisation membership.

It does not own global learner progress.

It does not own general assessment.

---

# 3. Domain Boundary

Conceptually:

```text
Virtual Laboratory Domain
│
├── Experiment
├── Experiment Version
├── Apparatus Definition
├── Material Definition
├── Variable Definition
├── Procedure Definition
├── Scientific Model
├── Simulation
├── Experiment Attempt
├── Action Record
├── Observation
├── Measurement
├── Experimental Data
├── Analysis
├── Reflection
├── Practical Evidence
└── Experiment Governance
```

---

# 4. External Domain References

The Laboratory references, but does not own:

```text
Learner
Organisation
Coach Relationship
Curriculum Concept
Learning Activity
Assessment
Resource
```

through stable identifiers.

---

# 5. Core Aggregate Candidates

Primary aggregate candidates include:

```text
Experiment
ExperimentVersion
ExperimentAttempt
ScientificModel
```

Whether some of these become one aggregate or separate aggregates should depend on transaction boundaries during implementation.

---

# 6. Experiment

`Experiment` represents the stable conceptual identity of a practical activity.

Example:

```text
Experiment

ID:
EXP-CHEM-001

Title:
Acid-Carbonate Reaction
```

Its identity persists across versions.

---

# 7. Experiment Responsibilities

Experiment may own or coordinate:

- stable identity;
- subject/domain classification;
- version history;
- current published version;
- lifecycle summary.

It should not contain all runtime attempt data.

---

# 8. Experiment Version

`ExperimentVersion` represents a specific publishable definition.

Example:

```text
Experiment:
Acid-Carbonate Reaction

Version:
2
```

A learner attempt always references a specific version.

---

# 9. Why Versioning Is Required

Without versioning:

```text
Experiment changes
      ↓
Old learner attempt
      ↓
Meaning becomes ambiguous
```

With versioning:

```text
Attempt A
→ Experiment Version 1

Attempt B
→ Experiment Version 2
```

Historical meaning remains preserved.

---

# 10. Experiment Version Immutability

Once published, a version should not be silently modified in ways that alter:

- scientific behaviour;
- procedure;
- expected outcomes;
- assessment;
- objectives.

Corrections requiring meaningful change should create a new version.

---

# 11. Experiment Version Properties

Potential fields/concepts include:

```text
versionId
experimentId
versionNumber
status
title
description
objectives
difficulty
estimatedDuration
safetyInformation
supportedModes
scientificModelVersionId
createdAt
publishedAt
```

---

# 12. Curriculum Mapping

Experiment Version may reference:

```text
subjectId
topicIds
conceptIds
learningOutcomeIds
```

These are external references.

Laboratory does not redefine the curriculum hierarchy.

---

# 13. Prerequisite Knowledge

Experiment Version may reference prerequisite curriculum concepts.

Example:

```text
Titration Experiment
     ↓
Requires:
Acids
Bases
Concentration
Moles
```

---

# 14. Apparatus Definition

`ApparatusDefinition` represents equipment available in a specific experiment version.

Examples:

```text
Beaker
Burette
Pipette
Thermometer
Test Tube
Balance
```

---

# 15. Apparatus vs Apparatus Instance

A useful distinction may be:

```text
ApparatusDefinition
```

describes the configured item.

```text
ApparatusState
```

describes its runtime state inside an attempt.

---

# 16. Apparatus Properties

Potential properties:

- type;
- capacity;
- precision;
- supported actions;
- compatibility;
- initial state.

Only properties required for the experiment need to be modelled.

---

# 17. Material Definition

`MaterialDefinition` represents a configured substance or material.

Examples:

```text
Hydrochloric Acid
Sodium Hydroxide
Calcium Carbonate
Water
```

---

# 18. Material Properties

Potential scientific properties include:

```text
quantity
concentration
temperature
physicalState
density
colour
```

plus experiment-specific properties required by scientific rules.

---

# 19. Avoid Universal Material Modelling

The first Laboratory should not attempt to create a complete scientific database of every possible material.

Model:

> **What the supported experiment actually needs.**

---

# 20. Variable Definition

`VariableDefinition` describes scientific or experimental variables.

Potential categories:

```text
CONTROLLED
INDEPENDENT
DEPENDENT
MEASURED
DERIVED
```

---

# 21. Example Variables

```text
Temperature
Concentration
Volume
Mass
Time
Pressure
Surface Area
```

---

# 22. Variable Constraint

A variable may define:

```text
unit
minimum
maximum
allowedValues
precision
```

where relevant.

---

# 23. Procedure Definition

`ProcedureDefinition` represents experiment actions or sequence rules.

Possible structure:

```text
Procedure
├── Step 1
├── Step 2
├── Step 3
└── Completion Rule
```

---

# 24. Procedure and Mode

Procedure visibility may depend on mode.

Example:

```text
GUIDED
→ full steps

PRACTICE
→ partial guidance

INDEPENDENT
→ objective only

ASSESSMENT
→ assessment-specific instructions
```

The underlying experiment may remain the same.

---

# 25. Scientific Model

`ScientificModel` defines the authoritative scientific behaviour of an experiment.

It answers:

> Given this experiment state and this action, what scientifically valid state follows?

---

# 26. Scientific Model Version

Scientific models should be versioned where behaviour changes.

Possible identity:

```text
scientificModelId
versionNumber
```

---

# 27. Scientific Model Inputs

Potential inputs:

```text
Current State
Action
Material Properties
Variable Values
Procedure State
Environmental Conditions
```

---

# 28. Scientific Model Output

Potential outputs:

```text
New State
Observable Effects
Available Measurements
Safety Consequence
Procedure Consequence
```

---

# 29. Simulation

`Simulation` is the runtime execution of the scientific model.

Conceptually:

```text
Current State
      +
Action
      ↓
Scientific Model
      ↓
Transition
      ↓
New State
```

---

# 30. Simulation State

Potential runtime state includes:

```text
apparatus states
material states
material locations
quantities
temperatures
connections
procedure stage
observable effects
safety state
```

---

# 31. Simulation Is Not AI

This is a domain invariant:

```text
Simulation
≠
Generative AI
```

AI may explain Simulation state.

AI cannot become authoritative Simulation logic.

---

# 32. Experiment Attempt

`ExperimentAttempt` represents one learner's execution of one experiment version.

This is one of the Laboratory's most important domain concepts.

---

# 33. Attempt Identity

Potential properties:

```text
attemptId
learnerId
experimentId
experimentVersionId
scientificModelVersionId
mode
context
status
startedAt
completedAt
```

---

# 34. Attempt Context

The same experiment may occur in different educational contexts.

Potential value:

```text
ExperimentContext
├── type
└── referenceId
```

Possible types:

```text
PERSONAL
ORGANISATION
COACHING
STUDY_GROUP
ASSESSMENT
```

---

# 35. Personal Context

Example:

```text
type = PERSONAL
referenceId = null
```

This must remain valid.

---

# 36. Organisation Context

Example:

```text
type = ORGANISATION
referenceId = organisationId or assignmentId
```

depending on final integration design.

---

# 37. Assessment Context

Example:

```text
type = ASSESSMENT
referenceId = assessmentId
```

This allows Laboratory to know that specific mode/policy restrictions apply.

---

# 38. Attempt Lifecycle

Potential lifecycle:

```text
CREATED
   ↓
IN_PROGRESS
   ↓
COMPLETED
```

Alternative endings:

```text
ABANDONED
FAILED
```

---

# 39. Attempt Completion

Completion should depend on experiment/mode criteria.

Examples:

- required procedure done;
- observation recorded;
- measurement recorded;
- analysis submitted;
- conclusion submitted.

---

# 40. Action Record

`ActionRecord` may capture meaningful learner actions.

Examples:

```text
Selected Apparatus
Added Material
Measured Volume
Heated Mixture
Connected Equipment
```

---

# 41. Avoid Excessive Action Storage

Do not turn every graphical event into domain history.

For example, avoid recording:

```text
mouse moved 2px
object moved 1px
```

unless such information has actual educational or simulation meaning.

---

# 42. Observation

`Observation` represents what the learner records seeing.

Examples:

```text
"Gas bubbles formed."

"The solution turned pink."

"A white precipitate formed."
```

---

# 43. Observation Ownership

Observation belongs to:

```text
ExperimentAttempt
```

and references:

```text
Learner
```

logically.

---

# 44. Learner Observation vs Simulation Effect

These must remain separate.

```text
Simulation Effect:
colour = pink

Learner Observation:
"The solution became dark pink."
```

The difference may itself be educationally meaningful.

---

# 45. Measurement

`Measurement` represents a learner-recorded or instrument-derived quantitative value.

Example:

```text
temperature = 42 °C
```

---

# 46. Measurement Value Object

Potential structure:

```text
MeasurementValue
├── value
├── unit
└── precision
```

---

# 47. Measurement Instrument

Measurement may record:

```text
instrumentId
```

or an experiment-specific instrument reference.

This helps preserve practical context.

---

# 48. Trial

Measurements may belong to a specific trial.

Example:

```text
Trial 1
Trial 2
Trial 3
```

---

# 49. Experimental Data

`ExperimentalData` represents structured collections of recorded values.

Possible uses:

- tables;
- graphs;
- trend analysis;
- comparison.

---

# 50. Analysis

`Analysis` represents learner interpretation.

Examples:

- pattern interpretation;
- calculations;
- explanation;
- data comparison;
- discussion of error.

---

# 51. Conclusion

Conclusion may be represented as part of Analysis or as a separate structured value depending on experiment design.

Avoid unnecessary domain fragmentation.

---

# 52. Reflection

`Reflection` represents learner consideration of:

- what they learned;
- what went wrong;
- what they would change;
- how theory relates to outcome.

---

# 53. Practical Notebook

The practical notebook is best viewed initially as:

> **A composed learner experience over Attempt-owned domain records**

rather than a separate microservice or separate authoritative domain.

It may combine:

```text
Attempt
Observation
Measurement
Analysis
Reflection
```

---

# 54. Practical Evidence

`PracticalEvidence` represents meaningful evidence produced by an attempt for wider learner-progress interpretation.

Examples:

```text
Experiment completed
Required measurements recorded
Procedure demonstrated
Analysis submitted
Formal practical result available
```

---

# 55. Evidence Provenance

Evidence should preserve:

```text
sourceService = laboratory-service
sourceType
sourceAttemptId
experimentId
experimentVersionId
occurredAt
```

where applicable.

---

# 56. Evidence Is Not Mastery

Domain invariant:

```text
Practical Evidence
      ≠
Global Mastery
```

Learner Progress interprets evidence.

---

# 57. Experiment Assignment

General assignment ownership should remain with the appropriate broader domain.

Depending on design:

```text
Learning Service
```

may own learning assignment,

while:

```text
Assessment module in Learning Service
```

owns formal assessment assignment.

Laboratory executes the referenced practical.

---

# 58. Teacher Relationship

Laboratory shall not own teacher-to-learner relationships.

It consumes or projects required Organisation domain facts.

---

# 59. Coaching Relationship

Likewise:

```text
CoachRelationship
```

belongs to Organisation Service.

Laboratory only uses it for access/context where appropriate.

---

# 60. Experiment Governance

Experiment governance ensures content cannot move directly from author creation to learner publication without required validation.

---

# 61. Experiment Author

An authorised user may create:

```text
DRAFT
```

experiment content.

The author does not automatically gain publication authority.

---

# 62. Scientific Review

Scientific Reviewer validates:

- model;
- procedure;
- units;
- outcomes;
- assumptions;
- safety.

---

# 63. Educational Review

Educational Reviewer validates:

- learner appropriateness;
- curriculum;
- learning objectives;
- terminology;
- instructional design.

---

# 64. Publication Authority

Publication requires appropriate permission and completed validation.

---

# 65. Governance Separation of Duties

Where practical:

```text
Author
≠
Scientific Validator
```

for high-impact published content.

Exact policy may evolve with team size.

---

# 66. Experiment Lifecycle

Suggested:

```text
DRAFT
 ↓
IN_REVIEW
 ↓
SCIENTIFICALLY_VALIDATED
 ↓
EDUCATIONALLY_VALIDATED
 ↓
APPROVED
 ↓
PUBLISHED
```

Later:

```text
SUPERSEDED
ARCHIVED
```

---

# 67. Rejected Review

A version may return to:

```text
DRAFT
```

with review feedback.

---

# 68. Published Version Rule

Once published:

```text
Meaningful Change
      ↓
New Version
```

rather than directly modifying published behaviour.

---

# 69. Domain Event — ExperimentPublished

Published when a valid version becomes available.

Possible consumers:

```text
AI indexing
Analytics
Notification
```

where appropriate.

---

# 70. Domain Event — ExperimentStarted

Represents meaningful attempt creation/start.

Do not publish merely because catalogue page was viewed.

---

# 71. Domain Event — ObservationRecorded

May be useful where another domain requires it.

Whether every observation becomes an integration event should be evaluated carefully.

Internal domain events may be enough for some records.

---

# 72. Domain Event — MeasurementRecorded

Likewise, publication should depend on real integration need.

Avoid unnecessary Kafka volume.

---

# 73. Domain Event — ExperimentCompleted

Important event.

Potential consumers:

```text
Learner Progress
Analytics
Notification
Learning
Assessment
```

depending on context.

---

# 74. Domain Event — ExperimentEvidenceRecorded

May communicate normalized practical evidence to Learner Progress.

---

# 75. Aggregate Transaction Rule

Operations inside one Laboratory aggregate may use local ACID transactions.

Cross-domain effects happen asynchronously.

---

# 76. Cross-Domain Transaction Example

```text
Laboratory:
Complete Attempt
      ↓
Commit locally
      ↓
Outbox
      ↓
ExperimentCompleted
      ↓
Kafka
      ↓
Learner Progress reacts
```

No distributed transaction is required.

---

# 77. Domain Validation

The domain layer should validate business/scientific rules.

Avoid placing important domain rules only in frontend code.

---

# 78. Domain Errors

Potential errors:

```text
ExperimentNotPublished
AttemptAlreadyCompleted
ActionNotAllowed
InvalidMeasurement
ScientificModelFailure
AssessmentModeRestriction
ExperimentVersionMismatch
```

These may map to API errors.

---

# 79. Scientific Validation Error

If a model cannot safely determine the outcome:

```text
ScientificModelFailure
```

should be raised.

The domain shall not fall back to AI-generated science.

---

# 80. Mode Policy

An `ExperimentModePolicy` value/object may define behaviour such as:

```text
showProcedure
allowHints
allowAI
allowRepeat
timeLimit
attemptLimit
```

This avoids scattering mode checks everywhere.

---

# 81. Safety Rule

Safety rules may be experiment-specific.

A safety action may result in:

```text
WARNING
SIMULATED_CONSEQUENCE
ATTEMPT_FAILURE
ASSESSMENT_PENALTY
```

depending on mode and experiment.

---

# 82. Scientific Tolerance

Measurements/calculations may require tolerance ranges.

A value object may represent:

```text
ExpectedValue
Tolerance
Unit
```

where educationally appropriate.

---

# 83. Unit Handling

Scientific units should be modelled explicitly where measurements matter.

Avoid treating:

```text
"50 mL"
```

as arbitrary unvalidated text in core calculation paths.

---

# 84. Future Unit Conversion

A future scientific utility may normalise compatible units.

This does not require a separate microservice.

---

# 85. Scientific Model Extensibility

The internal scientific-model abstraction should allow different model types.

Conceptually:

```text
ScientificModel
│
├── RuleBasedModel
├── FormulaModel
├── StateMachineModel
└── Future Specialist Model
```

Exact class structure should emerge from actual experiment needs.

---

# 86. Avoid Framework Before Experiments

Do not design a large generic simulation framework without testing it against real experiments.

Recommended approach:

```text
Experiment 1
      ↓
Identify Shared Model Concepts
      ↓
Experiment 2
      ↓
Refine
      ↓
Experiment 3
      ↓
Extract Stable Abstractions
```

---

# 87. Chemistry Domain Extension

Chemistry may require concepts such as:

- concentration;
- reaction;
- stoichiometric relationships;
- temperature;
- pH;
- colour;
- gas production.

These should remain Laboratory scientific-model concepts rather than separate services.

---

# 88. Future Physics Extension

Physics may introduce:

- force;
- velocity;
- voltage;
- current;
- resistance;
- waves;
- optics.

The Experiment/Attempt/Evidence foundation should remain reusable.

---

# 89. Future Biology Extension

Biology may rely more heavily on:

- observations;
- images;
- classification;
- microscopy;
- specimen state.

Not every Laboratory subject requires identical simulation behaviour.

---

# 90. Future Agriculture Extension

Agriculture practicals may require:

- soil measurements;
- plant observations;
- growth data;
- agricultural procedures.

Domain architecture should extend without forcing chemistry assumptions onto every subject.

---

# 91. Domain Service Extraction Rule

Do not create a new microservice simply because a new domain class exists.

Separate service extraction requires evidence of:

- independent ownership;
- scaling;
- runtime;
- security;
- deployment needs.

---

# 92. Simulation Extraction Rule

Possible future:

```text
laboratory-service
      ↓
simulation-execution-service
```

only if technical requirements justify it.

---

# 93. Domain Ownership Matrix

| Concept | Owner |
|---|---|
| User | Authentication Service |
| Learner | Learner Service |
| Organisation Membership | Organisation Service |
| Coaching Relationship | Organisation Service |
| Curriculum Concept | Curriculum module in Knowledge Service |
| Resource | Library module in Knowledge Service |
| Learning Goal | Learning Service |
| Assessment Result | Assessment module in Learning Service |
| Global Progress | Learner Progress Service |
| Experiment | Laboratory Service |
| Experiment Version | Laboratory Service |
| Scientific Model | Laboratory Service |
| Experiment Attempt | Laboratory Service |
| Observation | Laboratory Service |
| Measurement | Laboratory Service |
| Practical Evidence | Laboratory Service |
| AI Explanation | AI Service |

---

# 94. Domain Invariants

The following must always hold:

1. `learnerId` does not imply organisation membership.
2. Experiment Attempt references an exact Experiment Version.
3. Published Experiment Version is immutable.
4. Scientific outcome originates from the scientific model.
5. AI does not mutate authoritative experiment state.
6. Learner observation is distinct from simulated observable state.
7. Laboratory evidence is distinct from global mastery.
8. Formal result authority remains with Assessment module in Learning Service.
9. External domains are referenced through stable IDs.
10. Laboratory does not directly query external service schemas.
11. Personal Laboratory context is valid.
12. Practical history survives organisation-context changes.

---

# 95. Conceptual Domain Model

```text
Experiment
  │
  └── ExperimentVersion
       │
       ├── CurriculumReferences
       ├── ApparatusDefinitions
       ├── MaterialDefinitions
       ├── VariableDefinitions
       ├── ProcedureDefinition
       ├── ModePolicy
       └── ScientificModelVersion
                  │
                  ▼
              Simulation

Learner (external)
     │
     ▼
ExperimentAttempt
     │
     ├── ActionRecords
     ├── Observations
     ├── Measurements
     ├── ExperimentalData
     ├── Analysis
     ├── Reflection
     └── PracticalEvidence
```

---

# 96. Core Runtime Domain Flow

```text
Learner selects experiment
        ↓
Published Experiment Version resolved
        ↓
Experiment Attempt created
        ↓
Initial Simulation State created
        ↓
Learner performs Action
        ↓
Action validated
        ↓
Scientific Model evaluates
        ↓
Simulation state changes
        ↓
Learner observes / measures
        ↓
Learner records data
        ↓
Completion criteria evaluated
        ↓
Attempt completed
        ↓
Evidence recorded
        ↓
Event published
```

---

# 97. Final Domain Principle

The Laboratory domain should model:

> **What the learner actually does during a practical experiment and what scientifically occurs as a consequence.**

It should not absorb unrelated platform responsibilities.

The final boundary is:

```text
Laboratory
→ Experiment Definition
→ Scientific Execution
→ Practical Attempt
→ Observation
→ Measurement
→ Practical Evidence
```

while:

```text
Learner
Curriculum
Organisation
Learning
Assessment
Progress
AI
```

remain separate authoritative domains.

> **The domain architecture should remain scientifically explicit, educationally meaningful, and small enough to understand before it grows into more advanced simulation capabilities.**