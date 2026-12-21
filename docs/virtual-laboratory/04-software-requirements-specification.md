# VIRTUAL LABORATORY

## Software Requirements Specification

**Document:** Software Requirements Specification  
**Document Number:** 04  
**Version:** 2.0  
**Status:** Architecture-Aligned Software Requirements Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**Initial Subject:** Chemistry  
**Future Subjects:** Physics, Biology, Agriculture and other practical disciplines  
**Primary Backend:** Java Spring Boot  
**Frontend:** Next.js  
**Messaging:** Apache Kafka  
**Database:** PostgreSQL  
**AI:** Existing Python AI Service  
**Primary Laboratory Backend:** `laboratory-service`

---

# 1. Document Purpose

This Software Requirements Specification defines the functional and non-functional requirements for the Virtual Laboratory capability.

The Laboratory shall allow learners to:

- discover experiments;
- prepare for experiments;
- interact with virtual apparatus;
- interact with materials;
- perform procedures;
- manipulate variables;
- observe outcomes;
- take measurements;
- record observations;
- analyse experimental data;
- reflect;
- repeat practical activities;
- receive permitted educational assistance;
- contribute practical evidence to broader learner development.

The document defines expected software behaviour without prescribing every implementation detail.

---

# 2. Platform Integration Principle

The Virtual Laboratory is part of the wider education platform.

It shall reuse existing platform capabilities rather than recreating them.

The Laboratory shall integrate with:

```text
API Gateway
Discovery Service
Authentication Service
Learner Service
Organisation Service
Curriculum module in Knowledge Service
Library module in Knowledge Service
Learning Service
Assessment module in Learning Service
Learner Progress Service
AI Service
Notification Service where required
Analytics Service
Audit Service
Kafka
PostgreSQL
Object Storage
Observability Infrastructure
```

---

# 3. Service Boundary

The Laboratory shall initially be implemented as one primary business service:

```text
laboratory-service
```

The system shall not initially create separate services for:

- apparatus;
- materials;
- experiments;
- simulation;
- observations;
- measurements;
- experiment versions.

These shall begin as internal modules.

---

# 4. Authentication Requirement

**LAB-SR-001**

The Laboratory shall use the existing Authentication Service.

The Laboratory shall not maintain a separate username/password identity system.

---

# 5. Learner Identity Requirement

**LAB-SR-002**

Laboratory attempts shall reference the existing platform `learnerId`.

The Laboratory shall not create a duplicate learner identity.

---

# 6. Independent Learner Requirement

**LAB-SR-003**

A learner shall be able to start an eligible experiment without organisation membership where product/access policy permits.

Example valid context:

```text
learnerId = valid
organisationId = null
coachRelationshipId = null
```

---

# 7. Organisation Integration Requirement

**LAB-SR-004**

The Laboratory shall not own:

- organisation memberships;
- classes;
- streams;
- educator assignments;
- coaching relationships.

These relationships remain owned by Organisation Service.

Laboratory may maintain event-fed local projections where required.

---

# 8. Curriculum Integration Requirement

**LAB-SR-005**

Experiments shall reference stable Curriculum identifiers.

Potential relationships include:

```text
subjectId
topicId
conceptId
learningOutcomeId
```

Curriculum definitions shall not be duplicated as authoritative Laboratory records.

---

# 9. Library Integration Requirement

**LAB-SR-006**

Experiments may reference approved Library resources.

Library module in Knowledge Service remains authoritative for resource metadata and access.

---

# 10. Learning Integration Requirement

**LAB-SR-007**

Experiments may participate in broader learning activities and goals.

Laboratory shall not duplicate general learning-plan ownership.

---

# 11. Experiment Catalogue

**LAB-SR-008**

The system shall provide an experiment catalogue.

Experiments should support discovery/filtering by:

- subject;
- topic;
- concept;
- curriculum outcome;
- difficulty;
- mode;
- search term;
- assignment.

---

# 12. Experiment Identity

**LAB-SR-009**

The system shall maintain a stable Experiment identity.

An Experiment represents the enduring identity of a practical activity.

---

# 13. Experiment Version

**LAB-SR-010**

Experiments shall support explicit versions.

A published version shall not be silently modified when a meaningful scientific or educational change occurs.

---

# 14. Version History

**LAB-SR-011**

The system shall retain enough metadata to identify:

```text
Experiment
Experiment Version
Scientific Model Version
```

used during each historical attempt.

---

# 15. Experiment Metadata

**LAB-SR-012**

An experiment version should support relevant metadata such as:

- title;
- description;
- subject;
- objectives;
- learning outcomes;
- prerequisite knowledge;
- available modes;
- estimated duration;
- safety information;
- apparatus;
- materials;
- variables;
- procedure configuration;
- completion criteria.

---

# 16. Experiment Status

**LAB-SR-013**

Experiment versions shall support controlled lifecycle status.

Target states may include:

```text
DRAFT
IN_REVIEW
SCIENTIFICALLY_VALIDATED
EDUCATIONALLY_VALIDATED
APPROVED
PUBLISHED
SUPERSEDED
ARCHIVED
```

---

# 17. Publication Rule

**LAB-SR-014**

Only experiment versions satisfying required governance checks may be published.

---

# 18. Experiment Modes

**LAB-SR-015**

The target system shall support:

```text
GUIDED
PRACTICE
INDEPENDENT
ASSESSMENT
```

Exploration may be added later.

---

# 19. Guided Mode

**LAB-SR-016**

Guided Mode shall provide appropriate procedural guidance.

Guidance may be progressively revealed.

---

# 20. Practice Mode

**LAB-SR-017**

Practice Mode shall permit appropriate repeated attempts without requiring formal grading.

---

# 21. Independent Mode

**LAB-SR-018**

Independent Mode shall allow the learner to make more procedural decisions.

The system may hide step-by-step instructions.

---

# 22. Assessment Mode

**LAB-SR-019**

Assessment Mode shall apply configured restrictions such as:

- time limits;
- attempt limits;
- AI restrictions;
- guidance restrictions;
- submission requirements.

---

# 23. Experiment Start

**LAB-SR-020**

An authorised learner shall be able to start an experiment attempt.

Conceptual API:

```text
POST /api/v1/laboratory/experiments/{experimentId}/attempts
```

The server shall resolve the correct published experiment version.

---

# 24. Experiment Attempt

**LAB-SR-021**

An attempt shall include sufficient information such as:

```text
attemptId
learnerId
experimentId
experimentVersionId
scientificModelVersionId
mode
contextType
contextReferenceId
startedAt
completedAt
status
```

Organisation/context references may be null for personal learning.

---

# 25. Attempt Status

Potential attempt states:

```text
CREATED
IN_PROGRESS
COMPLETED
ABANDONED
FAILED
```

Exact lifecycle may be refined during implementation.

---

# 26. Apparatus Definitions

**LAB-SR-022**

Each experiment version shall define applicable apparatus.

Apparatus properties may include:

- capacity;
- precision;
- state;
- compatibility;
- permitted actions.

---

# 27. Material Definitions

**LAB-SR-023**

Each experiment version shall define relevant materials/substances.

Properties may include:

- name;
- amount;
- concentration;
- state;
- temperature;
- density;
- experiment-specific scientific properties.

Only properties needed by supported scientific models need to be represented.

---

# 28. Experimental Variables

**LAB-SR-024**

The system shall support explicit variables where relevant.

Examples:

```text
quantity
concentration
temperature
time
mass
volume
pressure
surfaceArea
```

Variables shall have appropriate constraints and units.

---

# 29. Procedure Definition

**LAB-SR-025**

An experiment version may define:

- procedural steps;
- dependencies;
- required actions;
- optional actions;
- invalid sequences;
- completion conditions.

The presentation of the procedure may depend on mode.

---

# 30. Laboratory Workspace

**LAB-SR-026**

The frontend shall provide an interactive experiment workspace.

The initial implementation should use a 2D-first interaction model.

---

# 31. Interaction Actions

**LAB-SR-027**

Depending on experiment requirements, supported actions may include:

```text
SELECT
MOVE
PLACE
POUR
TRANSFER
MEASURE
MIX
HEAT
COOL
FILTER
STIR
ADD
CONNECT
DISCONNECT
OBSERVE
```

---

# 32. Interaction Validation

**LAB-SR-028**

Learner actions shall be validated using:

```text
Experiment Version
+
Current Simulation State
+
Mode Policy
+
Scientific Rules
```

---

# 33. Scientific Model

**LAB-SR-029**

Each experiment requiring simulated scientific behaviour shall reference a defined scientific model.

---

# 34. Scientific Authority

**LAB-SR-030**

The scientific model shall determine authoritative experiment state transitions and outcomes.

Generative AI shall not determine scientific outcomes.

---

# 35. Scientific Model Versioning

**LAB-SR-031**

Scientific models shall be version-aware where model changes could affect historical experiment behaviour.

---

# 36. Deterministic Behaviour

**LAB-SR-032**

Where scientific conditions are deterministic, equivalent relevant inputs should produce consistent results.

---

# 37. Controlled Variability

**LAB-SR-033**

If an experiment requires scientifically justified variability, the variability mechanism shall be explicit.

Where reproducibility matters, relevant configuration or seeds should be preservable.

---

# 38. Simulation State

**LAB-SR-034**

The system shall maintain trusted experiment state.

Potential state includes:

- apparatus configuration;
- material state;
- quantities;
- connections;
- temperature;
- variables;
- current procedure stage;
- observable effects;
- safety state.

---

# 39. Simulation Failure

**LAB-SR-035**

If the simulation cannot determine a valid outcome, the system shall produce a controlled simulation error.

It shall not invent a plausible result.

---

# 40. Observable Effects

**LAB-SR-036**

Simulation may expose scientifically relevant effects such as:

- colour change;
- gas production;
- precipitation;
- temperature change;
- state change;
- movement;
- volume change.

Effects depend on the experiment.

---

# 41. Observation Recording

**LAB-SR-037**

Learners shall be able to record observations.

An observation may contain:

```text
observationId
attemptId
stage
content
recordedAt
```

---

# 42. Observation Separation

**LAB-SR-038**

Learner-recorded observations shall remain distinguishable from simulation-generated observable state.

---

# 43. Measurement

**LAB-SR-039**

The system shall support structured measurement records.

Potential structure:

```text
measurementId
attemptId
measurementType
value
unit
instrument
stage
trial
recordedAt
```

---

# 44. Measurement Instruments

**LAB-SR-040**

Where educationally relevant, measurement output should reflect the characteristics of the selected virtual instrument.

---

# 45. Experimental Data

**LAB-SR-041**

Multiple measurements may form an experimental dataset usable for:

- tables;
- calculations;
- graphs;
- analysis.

---

# 46. Practical Notebook

**LAB-SR-042**

The system shall provide practical-record functionality associated with an attempt.

Possible sections include:

- aim;
- apparatus;
- materials;
- observations;
- measurements;
- calculations;
- results;
- analysis;
- conclusion;
- reflection.

---

# 47. Analysis

**LAB-SR-043**

Learners shall be able to submit experimental analysis where required.

---

# 48. Reflection

**LAB-SR-044**

Learners shall be able to submit reflections where configured.

---

# 49. Mistake Handling

**LAB-SR-045**

The system shall support meaningful consequences for appropriate learner mistakes.

Possible outcomes include:

- incorrect scientific result;
- warning;
- failed procedure;
- safety warning;
- requirement to repeat;
- reduced practical assessment evidence.

---

# 50. Safety Simulation

**LAB-SR-046**

Experiment versions shall define relevant safety rules.

The system may simulate safe educational consequences for unsafe actions.

---

# 51. Completion Criteria

**LAB-SR-047**

Experiment completion shall be determined using configured completion criteria.

Possible requirements:

- procedure complete;
- required observations recorded;
- required measurements recorded;
- analysis submitted;
- conclusion submitted;
- reflection completed.

---

# 52. Repeat Attempts

**LAB-SR-048**

The platform shall allow repeated attempts where the mode and policy permit them.

Each attempt shall remain independently identifiable.

---

# 53. Attempt History

**LAB-SR-049**

Learners shall be able to access appropriate historical experiment attempts.

---

# 54. Formal Assessment Integration

**LAB-SR-050**

When a Virtual Laboratory activity is used in formal assessment:

```text
Laboratory Service
→ owns practical experiment attempt and evidence
```

while:

```text
Assessment module in Learning Service
→ owns formal assessment submission/result
```

---

# 55. Practical Evidence

**LAB-SR-051**

The Laboratory shall be able to produce practical-learning evidence.

Potential evidence includes:

- completed experiment;
- procedure;
- measurement;
- observation;
- analysis;
- safety performance;
- formal practical result.

---

# 56. Learner Progress Integration

**LAB-SR-052**

Meaningful Laboratory evidence shall be publishable to Learner Progress through platform integration.

Learner Progress remains authoritative for global progress interpretation.

---

# 57. Teacher Assignment

**LAB-SR-053**

Authorised teachers shall be able to assign available experiments within their relationship/context scope.

---

# 58. Coach Assignment

**LAB-SR-054**

Authorised tutors/coaches may assign experiments within the scope of their coaching relationship.

---

# 59. Educator Review

**LAB-SR-055**

Authorised educators may review practical records relevant to their relationship.

The system shall not automatically expose unrelated personal practical activity.

---

# 60. AI Integration

**LAB-SR-056**

The Laboratory shall use the platform's existing AI Service rather than create an independent AI subsystem.

---

# 61. AI Capabilities

AI may support:

- experiment explanation;
- apparatus explanation;
- procedure explanation;
- hint generation;
- observation explanation;
- measurement explanation;
- guided reasoning;
- analysis assistance;
- reflection prompts.

---

# 62. AI Grounding

**LAB-SR-057**

AI context should use appropriate trusted information including:

```text
Experiment Version
Scientific Model Metadata
Current Simulation State
Curriculum Concepts
Approved Library Resources
```

---

# 63. AI Scientific Restriction

**LAB-SR-058**

AI shall never independently change:

- experiment state;
- scientific outcome;
- measurement truth;
- authoritative simulation result.

---

# 64. AI Assessment Policy

**LAB-SR-059**

AI availability shall respect assessment policy.

Potential policy values:

```text
AI_ALLOWED
AI_HINTS_ONLY
AI_EXPLANATION_AFTER_SUBMISSION
AI_DISABLED
```

---

# 65. AI Failure Isolation

**LAB-SR-060**

Failure of AI functionality shall not prevent core:

- simulation;
- observation;
- measurement;
- attempt completion;

from functioning.

---

# 66. API Gateway

**LAB-SR-061**

All normal frontend requests to Laboratory APIs shall pass through the existing API Gateway.

---

# 67. API Versioning

Laboratory APIs shall use:

```text
/api/v1/laboratory/**
```

---

# 68. Candidate API Groups

Potential endpoints include:

```text
GET  /api/v1/laboratory/experiments
GET  /api/v1/laboratory/experiments/{experimentId}

POST /api/v1/laboratory/experiments/{experimentId}/attempts

GET  /api/v1/laboratory/attempts/{attemptId}
POST /api/v1/laboratory/attempts/{attemptId}/actions
POST /api/v1/laboratory/attempts/{attemptId}/observations
POST /api/v1/laboratory/attempts/{attemptId}/measurements
POST /api/v1/laboratory/attempts/{attemptId}/analysis
POST /api/v1/laboratory/attempts/{attemptId}/complete
```

Exact contracts belong to detailed API design.

---

# 69. Permissions

Potential platform permissions include:

```text
LABORATORY:VIEW
LABORATORY:START
LABORATORY:SUBMIT

LABORATORY:AUTHOR
LABORATORY:EDIT
LABORATORY:REVIEW
LABORATORY:PUBLISH
LABORATORY:ARCHIVE
```

---

# 70. Access Decision

Laboratory access may require:

```text
Authentication
+
Permission
+
Relationship / Context
+
Experiment Policy
```

Future commercial entitlement may later be added.

---

# 71. Database Ownership

**LAB-SR-062**

Laboratory Service shall own:

```text
laboratory_schema
```

---

# 72. Cross-Schema Restriction

**LAB-SR-063**

Laboratory Service shall not directly query:

- learner_schema;
- organisation_schema;
- curriculum_schema;
- assessment_schema;
- learner_progress_schema;

or any other service-owned schema.

---

# 73. Logical External References

External identifiers shall be stored as logical references.

Examples:

```text
learnerId
conceptId
organisationId
assessmentId
```

No cross-service database foreign keys.

---

# 74. Candidate Domain Persistence

Potential Laboratory persistence includes:

```text
Experiment
ExperimentVersion
ApparatusDefinition
MaterialDefinition
VariableDefinition
ProcedureDefinition
ScientificModelVersion
ExperimentAttempt
ActionRecord
Observation
Measurement
ExperimentalData
Analysis
Reflection
OutboxEvent
ProcessedEvent
```

Exact schema design belongs to subsequent architecture.

---

# 75. Object Storage

**LAB-SR-064**

Large Laboratory assets shall be stored in object storage where appropriate.

Examples:

- diagrams;
- images;
- 2D assets;
- media;
- future 3D models;
- large reference datasets.

---

# 76. Kafka Integration

**LAB-SR-065**

Laboratory shall integrate through the platform's Kafka architecture.

Domain topic:

```text
education.laboratory.events
```

---

# 77. Event Envelope

Published events shall use the standard platform envelope including:

```text
eventId
eventType
eventVersion
occurredAt
producer
correlationId
aggregateType
aggregateId
payload
```

---

# 78. Candidate Events

Potential events include:

```text
ExperimentPublished
ExperimentArchived
ExperimentStarted
ObservationRecorded
MeasurementRecorded
ExperimentCompleted
ExperimentEvidenceRecorded
```

---

# 79. Low-Level Interaction Events

The system shall not publish every mouse movement or graphical interaction through Kafka.

Only meaningful domain events should be published.

---

# 80. Outbox

**LAB-SR-066**

Important authoritative events shall use the platform's transactional-outbox pattern.

---

# 81. Event Consumer Idempotency

**LAB-SR-067**

Laboratory event consumers shall handle duplicate delivery safely.

---

# 82. Frontend Integration

**LAB-SR-068**

The Laboratory UI shall integrate with the existing Next.js application.

The initial design should not require a separate user-facing application.

---

# 83. 2D-First Rendering

**LAB-SR-069**

Initial experiments shall prioritise 2D interaction.

---

# 84. Responsive Behaviour

**LAB-SR-070**

The Laboratory should support appropriate layouts on:

- desktop;
- tablet;
- suitable mobile devices.

---

# 85. Accessibility

**LAB-SR-071**

Where practical:

- keyboard alternatives should exist;
- interaction should not depend only on drag;
- controls should have meaningful labels;
- contrast and focus should remain accessible.

---

# 86. Performance

**LAB-SR-072**

Laboratory assets should be progressively loaded.

Laboratory code/assets should not unnecessarily increase the initial load cost of unrelated platform pages.

---

# 87. Low Connectivity

**LAB-SR-073**

The implementation should minimise unnecessary network traffic and support recovery from temporary connection interruption where practical.

---

# 88. Offline Future

**LAB-SR-074**

Offline experiment packages are a future capability and are not required in the initial implementation.

---

# 89. Observability

**LAB-SR-075**

Laboratory Service shall participate in the platform observability architecture.

This includes:

- correlation IDs;
- structured logs;
- OpenTelemetry;
- Jaeger traces;
- health checks;
- metrics.

---

# 90. Laboratory Metrics

Potential operational metrics include:

```text
experiment_start_total
experiment_completion_total
simulation_initialisation_failure_total
scientific_model_failure_total
measurement_persistence_failure_total
event_publication_failure_total
```

---

# 91. Trace Privacy

Laboratory telemetry shall not unnecessarily include:

- full learner notebook text;
- sensitive reflections;
- authentication tokens;
- private AI conversations.

---

# 92. Audit

**LAB-SR-076**

Important governance actions should be auditable.

Examples:

```text
ExperimentPublished
ExperimentArchived
ScientificModelVersionChanged
ValidationApproved
```

Normal low-level learner interactions do not all need to become audit records.

---

# 93. Scientific Testing

**LAB-SR-077**

Scientific models shall have deterministic or bounded scientific regression tests.

Tests should define:

```text
Known Input
      ↓
Expected Scientific Result
```

---

# 94. Experiment Version Regression

**LAB-SR-078**

Publishing Version 2 shall not change the reproducibility or interpretation of historical Version 1 attempts.

---

# 95. Playwright

**LAB-SR-079**

Important Laboratory user journeys shall be covered by:

```text
Playwright + Chromium
```

---

# 96. Laboratory E2E Journey

Target automated journey:

```text
Discover Experiment
      ↓
Start
      ↓
Perform Actions
      ↓
Record Observation
      ↓
Take Measurement
      ↓
Analyse
      ↓
Complete
```

---

# 97. Security Scanning

Laboratory implementation shall participate in the wider project security process including:

- Grype;
- NVD/CVE review;
- Maven dependency analysis where Java is used;
- secrets scanning.

---

# 98. Scientific Review Requirement

Software tests alone are insufficient.

Experiment publication shall require appropriate scientific review.

---

# 99. Educational Review Requirement

The product shall also require appropriate educational review.

A scientifically correct experiment may still be unsuitable for the intended learner level.

---

# 100. Initial Implementation Scope

The first Laboratory implementation should contain:

```text
laboratory-service
laboratory_schema
experiment catalogue
experiment versioning
2D workspace
apparatus/material definitions
scientific-model execution
experiment attempt
observation
measurement
analysis/reflection basics
Kafka integration
progress evidence integration
```

with approximately:

```text
3–5 validated Chemistry experiments
```

---

# 101. Initial Non-Functional Priorities

The first implementation should prioritise:

1. scientific correctness;
2. educational usefulness;
3. learner interaction;
4. security;
5. accessibility;
6. maintainability;
7. testability;
8. reasonable performance;
9. observability.

---

# 102. Initial Non-Goals

The first implementation shall not require:

- separate simulation microservice;
- VR;
- AR;
- massive 3D environment;
- universal scientific engine;
- full offline Laboratory;
- commercial billing;
- hundreds of experiments.

---

# 103. Future Simulation Service

A separate:

```text
simulation-execution-service
```

may only be considered if future evidence demonstrates a need such as:

- specialised runtime;
- high computation;
- independent scaling;
- GPU acceleration;
- operational isolation.

---

# 104. Core Software Invariants

The following must remain true:

1. Laboratory uses existing Authentication.
2. Laboratory uses existing learner identity.
3. Independent learners do not require a school.
4. Organisation relationships remain Organisation-owned.
5. Curriculum remains Curriculum-owned.
6. Laboratory owns experiment execution.
7. Published experiment versions are preserved.
8. Scientific models determine outcomes.
9. AI only explains or assists.
10. AI failure does not disable simulation.
11. Assessment module in Learning Service owns official formal results.
12. Learner Progress owns global progress interpretation.
13. Laboratory owns only `laboratory_schema`.
14. No cross-schema application SQL.
15. Kafka communicates meaningful domain events.
16. Browser does not communicate directly with Kafka.
17. Laboratory begins as one cohesive service.
18. 2D is preferred initially.
19. scientific validation is required.
20. educational validation is required.

---

# 105. Final Software Requirement

The implementation must preserve the distinction:

```text
Laboratory
→ Practical Experiment Truth
```

```text
Assessment
→ Formal Assessment Truth
```

```text
Learner Progress
→ Learning Interpretation
```

```text
AI
→ Explanation and Guidance
```

The final software principle is:

> **The Virtual Laboratory shall provide scientifically governed practical experimentation while reusing the learner, security, curriculum, assessment, progress, AI and infrastructure foundations of the wider education platform instead of duplicating them.**