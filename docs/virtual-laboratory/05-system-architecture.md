# VIRTUAL LABORATORY

## System Architecture Document

**Document:** System Architecture Document  
**Document Number:** 05  
**Version:** 1.0  
**Status:** Architecture Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**Primary Laboratory Backend:** `laboratory-service`  
**Frontend:** Next.js  
**Backend:** Java Spring Boot  
**Messaging:** Apache Kafka  
**Database:** PostgreSQL  
**Service Discovery:** Eureka  
**API Entry Point:** Existing API Gateway  
**Authentication:** Existing Authentication Service  
**Observability:** OpenTelemetry + Jaeger  
**Initial Rendering Direction:** 2D-first

---

# 1. Purpose

This document defines the technical system architecture for the Virtual Laboratory capability.

It describes:

- how the Laboratory fits into the wider education platform;
- the main runtime components;
- service boundaries;
- frontend/backend interaction;
- simulation authority;
- database ownership;
- Kafka integration;
- platform-service integration;
- AI integration;
- assessment integration;
- learner-progress integration;
- observability;
- security;
- scalability;
- future evolution.

The primary architectural principle is:

> **The Virtual Laboratory shall integrate into the existing learner-centred platform without duplicating shared platform capabilities.**

---

# 2. Architectural Context

The Virtual Laboratory is one capability within the wider platform.

Conceptually:

```text
Learner-Centred Digital Education Platform
│
├── Authentication
├── Learner
├── Organisation
├── Curriculum
├── Library
├── Learning
├── Assessment
├── Learner Progress
├── AI
├── Notification
├── Analytics
├── Audit
└── Virtual Laboratory
```

The Laboratory must preserve these existing domain boundaries.

---

# 3. Existing Platform Foundations

The Laboratory shall reuse existing reusable infrastructure and foundation services.

These include:

```text
API Gateway
Discovery Service
Authentication Service
Infrastructure Baseline
Kafka
PostgreSQL
Observability
CI/CD
```

These components should be adapted where required rather than rebuilt.

---

# 4. Primary Laboratory Service

The initial Laboratory backend shall be:

```text
laboratory-service
```

This service shall contain the Laboratory's cohesive domain modules.

It shall not initially be split into separate services for:

```text
Experiment
Apparatus
Material
Simulation
Measurement
Observation
Scientific Model
```

unless future technical or operational evidence justifies extraction.

---

# 5. High-Level Runtime Architecture

```text
                           USER
                            │
                            ▼
                    Next.js Frontend
                            │
                            ▼
                     API Gateway
                            │
                            ▼
                  laboratory-service
                            │
           ┌────────────────┼────────────────┐
           ▼                ▼                ▼
    PostgreSQL         Object Storage       Kafka
 laboratory_schema       Assets             Events
                            │
                            ▼
                     Other Platform
                         Services
```

---

# 6. Shared Platform Interaction

The Laboratory integrates with existing platform domains.

Conceptually:

```text
Authentication Service
        │
        ▼
Identity / Roles / Permissions

Learner Service
        │
        ▼
Stable Learner Identity

Organisation Service
        │
        ▼
Membership / Teacher / Tutor Scope

Curriculum module in Knowledge Service
        │
        ▼
Concepts / Learning Outcomes

Library module in Knowledge Service
        │
        ▼
Supporting Resources

Learning Service
        │
        ▼
Learning Activities / Assignments

Assessment module in Learning Service
        │
        ▼
Formal Practical Assessment

Learner Progress Service
        │
        ▼
Practical Evidence Interpretation

AI Service
        │
        ▼
Explanation / Guidance
```

---

# 7. Frontend Architecture

The Laboratory shall integrate into the existing Next.js application.

It shall not initially be a separate frontend.

Potential frontend feature structure:

```text
features/
└── laboratory/
    ├── catalogue/
    ├── experiment/
    ├── workspace/
    ├── apparatus/
    ├── materials/
    ├── notebook/
    ├── measurements/
    ├── observations/
    ├── analysis/
    ├── history/
    └── authoring/
```

---

# 8. Frontend Responsibilities

The browser is responsible for:

- displaying experiment state;
- rendering apparatus;
- rendering materials;
- receiving learner interactions;
- presenting observations;
- presenting measurements;
- displaying instructions;
- presenting AI guidance;
- collecting notebook entries;
- presenting feedback.

The browser shall not be the trusted authority for:

- experiment completion;
- scientific outcomes;
- formal practical evidence;
- authoritative assessment state.

---

# 9. 2D-First Rendering Architecture

Initial interaction should prioritise 2D rendering.

Possible implementation approaches may include:

- HTML/CSS;
- SVG;
- Canvas;
- appropriate browser rendering library.

The exact rendering technology may be selected during implementation.

The architecture does not require 3D.

---

# 10. Client Rendering vs Scientific State

A critical distinction is:

```text
Client Rendering State
        ≠
Authoritative Scientific State
```

The browser may animate:

```text
Liquid pouring
Flame appearing
Colour changing
Apparatus movement
```

but the authoritative experiment state must come from trusted simulation logic.

---

# 11. API Gateway

All normal client requests shall pass through the existing API Gateway.

Example:

```text
Browser
   ↓
/api/v1/laboratory/**
   ↓
API Gateway
   ↓
laboratory-service
```

The Gateway remains responsible for cross-cutting concerns such as:

- routing;
- authentication validation;
- rate limiting where applicable;
- correlation IDs;
- common security controls.

---

# 12. Service Discovery

`laboratory-service` shall register with the existing Eureka Discovery Service.

Conceptually:

```text
laboratory-service
      ↓
Eureka
      ↓
API Gateway discovers instance
```

---

# 13. Authentication

The Laboratory shall reuse the existing Authentication Service.

Authentication Service remains authoritative for:

- users;
- credentials;
- roles;
- permissions;
- authentication tokens;
- account lifecycle.

Laboratory shall not store passwords or create another identity model.

---

# 14. Learner Identity Integration

Laboratory stores a logical reference such as:

```text
learnerId
```

The actual learner profile remains owned by Learner Service.

Example:

```text
ExperimentAttempt
├── attemptId
├── learnerId
└── experimentVersionId
```

---

# 15. Organisation Integration

Organisation Service remains authoritative for:

- organisation membership;
- classes;
- streams;
- programmes;
- educator assignments;
- coaching relationships.

Laboratory may maintain local projections needed for:

- teacher assignment checks;
- coach-scope checks;
- organisation-context access.

---

# 16. Independent Learning Context

Organisation data is optional for personal practical learning.

Valid example:

```text
learnerId = L001
contextType = PERSONAL
organisationId = null
```

This must remain a first-class scenario.

---

# 17. Curriculum Integration

Curriculum module in Knowledge Service owns:

- subjects;
- topics;
- concepts;
- learning outcomes;
- prerequisite relationships.

Laboratory references stable identifiers.

Example:

```text
ExperimentVersion
├── subjectId
├── conceptIds
└── learningOutcomeIds
```

No curriculum duplication should become authoritative inside `laboratory_schema`.

---

# 18. Library Integration

Library module in Knowledge Service owns resource metadata and access.

Laboratory may link experiments to:

- preparation reading;
- textbook sections;
- diagrams;
- supporting articles;
- revision content.

These relationships should use logical references.

---

# 19. Learning Service Integration

Learning Service may include Laboratory activities as part of:

- goals;
- plans;
- assigned learning;
- revision;
- recommended learning.

Laboratory still owns the experiment execution itself.

---

# 20. Assessment Integration

Formal practical assessment spans two domains.

Responsibility split:

```text
Assessment module in Learning Service
        ↓
Assessment Definition
Policy
Submission
Official Result

Laboratory Service
        ↓
Practical Attempt
Actions
Observations
Measurements
Practical Evidence
```

This avoids duplicating formal assessment ownership.

---

# 21. Learner Progress Integration

Laboratory may publish practical evidence.

Conceptually:

```text
Experiment Attempt
      ↓
ExperimentCompleted
      ↓
ExperimentEvidenceRecorded
      ↓
Kafka
      ↓
Learner Progress
      ↓
Interpretation
```

Learner Progress remains authoritative for global learner development interpretation.

---

# 22. AI Integration

The Virtual Laboratory shall reuse the existing Python `ai-service`.

Typical flow:

```text
Learner asks:
"Why did the temperature increase?"

        ↓

Laboratory supplies:
Experiment Version
Current Simulation State
Relevant Observation

        ↓

AI Service retrieves:
Curriculum
Approved Resources
Validated Context

        ↓

AI generates explanation
```

---

# 23. Scientific Authority Boundary

The architecture must preserve:

```text
Scientific Model
      ↓
Simulation
      ↓
Experiment State
      ↓
AI Explanation
```

AI never becomes:

```text
Scientific Model
```

---

# 24. Laboratory Service Internal Architecture

Suggested internal modules:

```text
laboratory-service
│
├── api
├── application
├── experiment
├── experiment-version
├── authoring
├── apparatus
├── material
├── variable
├── procedure
├── scientific-model
├── simulation
├── attempt
├── observation
├── measurement
├── experimental-data
├── analysis
├── reflection
├── evidence
├── governance
├── persistence
├── messaging
└── security
```

---

# 25. Experiment Module

Owns stable Experiment identity.

Example:

```text
Experiment
├── experimentId
├── status
└── latestVersion
```

---

# 26. Experiment Version Module

Owns immutable publishable experiment definitions.

Potential responsibilities:

- version metadata;
- objectives;
- curriculum references;
- modes;
- safety;
- apparatus;
- materials;
- variables;
- procedures;
- scientific-model reference.

---

# 27. Scientific Model Module

Owns versioned scientific rules required to execute an experiment.

It may contain:

- calculations;
- conditions;
- constraints;
- transitions;
- observable effects;
- measurement state.

---

# 28. Simulation Module

The simulation module processes:

```text
Current State
+
Learner Action
+
Scientific Model
```

and produces:

```text
New State
+
Observable Effects
+
Measurement State
+
Safety Outcome
```

---

# 29. Attempt Module

Owns learner experiment execution.

Potential attempt fields:

```text
attemptId
learnerId
experimentId
experimentVersionId
scientificModelVersionId
mode
contextType
contextReferenceId
status
startedAt
completedAt
```

---

# 30. Observation Module

Stores learner-authored observations.

It must not silently replace learner observations with simulation-generated descriptions.

---

# 31. Measurement Module

Stores structured measurements associated with attempts.

Potential fields:

```text
measurementId
attemptId
measurementType
value
unit
instrument
trial
stage
recordedAt
```

---

# 32. Experimental Data Module

Supports collections of measurements.

May provide data for:

- tables;
- charts;
- calculations;
- comparisons.

---

# 33. Analysis Module

Stores learner analysis of experimental data.

---

# 34. Reflection Module

Stores learner reflection about:

- procedure;
- mistakes;
- result;
- improvement;
- theory-practice connection.

---

# 35. Evidence Module

Transforms meaningful Laboratory completion into practical-learning evidence suitable for publication to Learner Progress.

It must preserve source provenance.

---

# 36. Governance Module

Supports lifecycle control:

```text
DRAFT
 ↓
REVIEW
 ↓
SCIENTIFICALLY_VALIDATED
 ↓
EDUCATIONALLY_VALIDATED
 ↓
APPROVED
 ↓
PUBLISHED
 ↓
SUPERSEDED / ARCHIVED
```

---

# 37. PostgreSQL Architecture

Laboratory shall use:

```text
education_platform_db
       ↓
laboratory_schema
```

The service shall read/write only its owned schema.

---

# 38. Database Account

Where practical:

```text
laboratory_service_db_user
        ↓
laboratory_schema
```

should be configured with schema-limited privileges.

---

# 39. Cross-Schema Restriction

Laboratory shall not query:

```text
identity_schema
learner_schema
organisation_schema
curriculum_schema
assessment_schema
learner_progress_schema
```

directly.

Cross-domain data is obtained through:

- Kafka;
- local projections;
- controlled request context;
- external API only where explicitly architected.

---

# 40. Candidate Persistence Areas

Potential tables include:

```text
experiments
experiment_versions
experiment_curriculum_mappings

apparatus_definitions
material_definitions
variable_definitions
procedure_definitions

scientific_models
scientific_model_versions

experiment_attempts
attempt_actions
observations
measurements
experimental_data
analyses
reflections

laboratory_evidence

outbox_events
processed_events
```

Exact relational design belongs to data implementation.

---

# 41. Object Storage Architecture

Object storage may hold:

- apparatus images;
- experiment graphics;
- diagrams;
- animations;
- audio;
- future 3D assets;
- scientific reference files.

PostgreSQL should store:

```text
storageKey
assetType
version
checksum
metadata
```

---

# 42. Kafka Architecture

Laboratory owns the domain topic:

```text
education.laboratory.events
```

---

# 43. Candidate Domain Events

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

# 44. Event Envelope

Laboratory events shall follow the platform standard envelope.

Example:

```json
{
  "eventId": "evt-123",
  "eventType": "ExperimentCompleted",
  "eventVersion": 1,
  "occurredAt": "2026-10-01T10:00:00Z",
  "producer": "laboratory-service",
  "correlationId": "corr-456",
  "aggregateType": "ExperimentAttempt",
  "aggregateId": "ATT-001",
  "payload": {}
}
```

---

# 45. Event Granularity

Do not publish low-level browser noise.

Avoid events such as:

```text
MouseMoved
ObjectDraggedPixel
AnimationFrameRendered
```

Kafka should carry meaningful domain facts.

---

# 46. Transactional Outbox

Important Laboratory events should use:

```text
Local Domain Transaction
        +
Outbox Record
```

before asynchronous Kafka publication.

---

# 47. Consumer Idempotency

All Laboratory Kafka consumers must tolerate duplicate delivery.

---

# 48. Local Projections

Laboratory may consume events such as:

```text
LearnerCreated
LearnerStatusChanged

MembershipCreated
MembershipEnded

CoachRelationshipCreated
CoachRelationshipEnded

ConceptPublished
```

only where local projection is genuinely required.

Do not mirror entire external domains unnecessarily.

---

# 49. API Architecture

Potential API structure:

```text
/api/v1/laboratory/experiments
/api/v1/laboratory/attempts
/api/v1/laboratory/authoring
/api/v1/laboratory/governance
```

---

# 50. Experiment APIs

Examples:

```text
GET /api/v1/laboratory/experiments

GET /api/v1/laboratory/experiments/{experimentId}

GET /api/v1/laboratory/experiments/{experimentId}/versions/{versionId}
```

---

# 51. Attempt APIs

Examples:

```text
POST /api/v1/laboratory/experiments/{experimentId}/attempts

GET /api/v1/laboratory/attempts/{attemptId}

POST /api/v1/laboratory/attempts/{attemptId}/actions

POST /api/v1/laboratory/attempts/{attemptId}/observations

POST /api/v1/laboratory/attempts/{attemptId}/measurements

POST /api/v1/laboratory/attempts/{attemptId}/analysis

POST /api/v1/laboratory/attempts/{attemptId}/complete
```

---

# 52. Security Architecture

Authorization may require:

```text
Identity
   +
Permission
   +
Relationship
   +
Context
   +
Experiment Policy
```

Future:

```text
+
Entitlement
```

Commercial entitlement remains deferred.

---

# 53. Laboratory Permissions

Possible permissions:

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

# 54. Learner Security

Learners shall normally access:

- their own attempts;
- eligible experiments;
- their own observations;
- their own measurements;
- their own notebook/history.

---

# 55. Educator Security

Teachers/coaches may access attempts only where authorised.

Example:

```text
Teacher
+
Valid Class Assignment
+
Learner in Scope
        ↓
Allowed
```

or:

```text
Coach
+
Active Chemistry Relationship
        ↓
Relevant Chemistry Practical Access
```

---

# 56. Assessment Security

Assessment Mode may impose stricter rules around:

- AI;
- hints;
- attempt limit;
- time;
- experiment-state access;
- answer visibility.

---

# 57. Simulation Trust Boundary

The browser is untrusted.

Therefore:

```text
Browser says:
"Experiment completed"
```

must not automatically mean:

```text
Trusted Experiment Completion
```

The backend must validate completion requirements.

---

# 58. Performance Architecture

The Laboratory should:

- lazy-load experiment assets;
- avoid loading Laboratory code on unrelated pages;
- minimise repeated network traffic;
- use efficient state payloads;
- scale backend execution independently.

---

# 59. Simulation State Strategy

The exact state model may evolve.

Potential approaches:

```text
Request / response state transition
```

or later:

```text
Persistent real-time session
```

depending on experiment requirements.

Do not introduce real-time infrastructure until experiments require it.

---

# 60. Future Real-Time Transport

If future experiments require continuous real-time interaction:

```text
WebSocket
or
Server-Sent Events
```

may be considered.

Browser-to-Kafka communication remains prohibited.

---

# 61. Scalability

`laboratory-service` should remain horizontally scalable where possible.

Simulation workload may vary independently from:

- Library;
- Assessment;
- Learning;
- AI.

---

# 62. Session State

If multiple service replicas are introduced, required trusted simulation state should not depend solely on process memory unless session routing and recovery have been deliberately designed.

---

# 63. Future Simulation Execution Service

Potential future architecture:

```text
laboratory-service
      ↓
simulation-execution-service
```

This is allowed only if justified by:

- computational cost;
- specialised language/runtime;
- GPU requirements;
- independent scaling;
- fault isolation.

---

# 64. Availability

AI is an optional supporting dependency.

Therefore:

```text
AI unavailable
```

must not mean:

```text
Laboratory unavailable
```

Core experiment execution should continue.

---

# 65. Scientific Model Failure

If scientific processing fails:

```text
Return controlled simulation failure
```

not:

```text
Generate an approximate result using AI
```

---

# 66. Observability Architecture

Laboratory shall integrate with:

```text
OpenTelemetry
        ↓
Jaeger
```

and the wider metrics/logging environment.

---

# 67. Trace Flow

Example:

```text
Browser
  ↓
API Gateway
  ↓
laboratory-service
  ↓
Scientific Model
  ↓
PostgreSQL
```

should preserve trace/correlation information.

---

# 68. Kafka Trace Correlation

Where meaningful:

```text
Experiment Completion Request
      ↓
Outbox
      ↓
Kafka
      ↓
Learner Progress Consumer
```

should preserve correlation metadata.

---

# 69. Key Metrics

Possible metrics:

```text
experiment_start_total
experiment_completion_total

simulation_execution_duration
simulation_failure_total

measurement_record_total
measurement_persistence_failure_total

outbox_pending_total
kafka_publish_failure_total
```

Avoid learner IDs as high-cardinality metric labels.

---

# 70. Audit Architecture

Audit-worthy Laboratory operations include:

- experiment publication;
- archival;
- scientific-model publication/change;
- governance approval;
- high-impact assessment override.

Normal experiment actions remain domain data rather than audit records.

---

# 71. Deployment Architecture

Laboratory Service should be containerised like other backend services.

Conceptually:

```text
Container Image
     ↓
Existing Platform Runtime
```

It should reuse:

- configuration patterns;
- secrets;
- health checks;
- CI/CD;
- tracing;
- vulnerability scanning.

---

# 72. Security Scanning

Laboratory deployment participates in:

```text
Linting
Unit Tests
Integration Tests
Grype
NVD/CVE Review
Maven Dependency Tree
```

where applicable.

---

# 73. Laboratory Testing Architecture

Required quality layers:

```text
Unit Tests
Scientific Model Tests
Repository Tests
PostgreSQL Integration Tests
Kafka Tests
API Tests
Playwright + Chromium
Security Tests
Performance Tests
Scientific Review
Educational Review
```

---

# 74. Scientific Regression

Each model should include:

```text
Known Input
      ↓
Expected Scientific State
```

Regression tests must prevent accidental scientific behaviour changes.

---

# 75. Historical Reproducibility

An old attempt should retain enough references to determine:

```text
Which experiment version?
Which scientific-model version?
Which mode?
Which relevant input?
```

---

# 76. Initial Deployment Scope

Initial Laboratory architecture should include:

```text
Next.js Laboratory UI
API Gateway
laboratory-service
laboratory_schema
Object Storage
Kafka Integration
OpenTelemetry
Jaeger
```

No dedicated simulation service is required.

---

# 77. Initial Functional Scope

Initial runtime should support:

```text
Experiment Catalogue
Experiment Version
2D Workspace
Experiment Attempt
Apparatus / Material Interaction
Scientific Simulation
Observation
Measurement
Basic Analysis
Completion
Practical Evidence
```

---

# 78. Initial Experiment Target

Recommended:

```text
3–5 Chemistry experiments
```

that exercise different aspects of the architecture.

---

# 79. Architectural Non-Goals

The initial architecture does not require:

- Kubernetes-specific design;
- separate DB per Laboratory module;
- universal chemistry engine;
- VR;
- AR;
- dedicated GPU cluster;
- dedicated simulation service;
- massive event streaming of every UI interaction.

---

# 80. Architecture Invariants

The following rules must remain true:

1. Laboratory is part of the wider education platform.
2. Existing Authentication is reused.
3. Existing Gateway is reused.
4. Existing Discovery is reused.
5. Learner identity is not duplicated.
6. School membership is optional for personal Laboratory learning.
7. Organisation relationships remain Organisation-owned.
8. Curriculum remains Curriculum-owned.
9. Library remains resource owner.
10. Assessment owns official formal results.
11. Progress owns global learning interpretation.
12. AI assists but does not control science.
13. Laboratory owns practical experiment truth.
14. Published experiment versions are immutable.
15. Historical attempts reference exact versions.
16. Laboratory reads/writes only its schema.
17. No cross-service DB foreign keys.
18. Kafka carries meaningful domain events.
19. Browser is not authoritative.
20. One Laboratory Service is sufficient initially.

---

# 81. Final Architecture Principle

The Virtual Laboratory architecture shall preserve the following relationship:

```text
Existing Learning Platform
        +
Validated Experiment Definition
        +
Learner Action
        ↓
Laboratory Service
        ↓
Scientific Model
        ↓
Trusted Experiment State
        ↓
Observation / Measurement / Evidence
        ↓
Assessment / Progress / AI Assistance
```

> **The Laboratory should introduce practical experimentation into the platform without introducing a second identity model, a second curriculum model, a second assessment model, or a second learner-progress system.**