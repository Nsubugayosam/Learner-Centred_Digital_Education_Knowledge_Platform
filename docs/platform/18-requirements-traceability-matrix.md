# REQUIREMENTS TRACEABILITY MATRIX

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Requirements Traceability Matrix  
**Version:** 1.0  
**Status:** Architecture and Implementation Baseline  
**Document Number:** 18  
**Traceability Scope:** Problem → Business Requirement → Software Requirement → Domain → Service → API/Event → Implementation Phase → Verification/Test  
**Existing Reusable Foundations:** API Gateway, Discovery Service, Authentication Service, Infrastructure Baseline  
**Commercial Access:** Future / Deferred  
**Virtual Laboratory:** Future Major Educational Capability

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This Requirements Traceability Matrix provides end-to-end traceability across the platform architecture.

It connects:

```text
Problem
   ↓
Business Requirement
   ↓
Software Requirement
   ↓
Business Domain
   ↓
Service / Module
   ↓
API / Event
   ↓
Implementation Phase
   ↓
Verification / Test
```

Its purpose is to ensure that:

- every important problem has a corresponding requirement;
- every requirement has an architectural owner;
- every architectural capability exists for a reason;
- implementation can be linked back to educational needs;
- tests verify actual requirements rather than arbitrary code paths;
- requirements are not lost as the project grows;
- unnecessary functionality can be challenged when it cannot be traced back to a real requirement.

The core traceability principle is:

> **Every important implementation decision should be traceable to a learner, educator, organisational, operational or architectural need.**

---

# 2. Why Traceability Matters

Without traceability, a large platform can gradually accumulate:

```text
Features
Services
Tables
Events
APIs
Infrastructure
```

without a clear connection to the problems being solved.

This document creates the reverse path.

For any implementation item, the team should be able to ask:

> **Which requirement does this satisfy?**

Likewise, for any requirement:

> **Where is it implemented and how will we verify it?**

---

# 3. Traceability Hierarchy

The platform uses the following hierarchy.

```text
PS
Problem Statement

BR
Business Requirement

SR
Software Requirement

DOM
Domain / Business Capability

SVC
Service / Technical Owner

API
API Contract

EVT
Domain / Integration Event

DATA
Data Owner

TEST
Verification Method
```

---

# 4. Requirement Identifier Convention

This document introduces stable identifiers for traceability.

These identifiers may later be copied into:

- backlog items;
- source-code documentation;
- API specifications;
- test cases;
- ADRs;
- release plans.

---

# 5. Problem Statement Identifiers

| ID | Problem |
|---|---|
| PS-01 | Learners need continuous access to trusted educational knowledge and resources. |
| PS-02 | Learners need to learn independently without requiring school membership. |
| PS-03 | Learning occurs across schools, tutors, coaches, study groups and personal contexts. |
| PS-04 | Accessing or reading content does not prove understanding. |
| PS-05 | Learners need practice, feedback, assessment and revision as part of the learning process. |
| PS-06 | Learning evidence is fragmented across activities and educational contexts. |
| PS-07 | Learners need meaningful progress information and guidance on what to do next. |
| PS-08 | Teachers and tutors need appropriately scoped insight into the learners they support. |
| PS-09 | Educational organisations need to manage learning relationships without owning learner identity. |
| PS-10 | AI can assist learning but must be grounded, controlled and non-authoritative. |
| PS-11 | Many learners lack sufficient practical experimentation opportunities. |
| PS-12 | The platform must remain secure, private, observable, maintainable and evolvable. |
| PS-13 | The platform must avoid unnecessary technical coupling as capabilities expand. |
| PS-14 | Commercial requirements should not distort the educational architecture before product value is established. |

---

# 6. Core Business Requirement Identifiers

| ID | Business Requirement |
|---|---|
| BR-01 | The platform shall maintain a persistent learner-centred identity independent of organisation membership. |
| BR-02 | A learner shall be able to use the platform independently. |
| BR-03 | The platform shall support multiple simultaneous learning contexts. |
| BR-04 | Learners shall be able to discover trusted curriculum-aligned knowledge and resources. |
| BR-05 | Learners shall be able to read, bookmark, highlight, annotate and resume resources. |
| BR-06 | Learners shall be able to establish goals and participate in learning activities. |
| BR-07 | Learners shall be able to practise concepts and receive feedback. |
| BR-08 | Learners shall be able to revise prior learning. |
| BR-09 | The platform shall support formal and informal assessment. |
| BR-10 | The platform shall preserve authoritative assessment results separately from broader learner progress. |
| BR-11 | The platform shall collect learning evidence from multiple authorised sources. |
| BR-12 | The platform shall derive learner progress from evidence rather than simple activity counts. |
| BR-13 | Learners shall receive contextual recommendations and next actions. |
| BR-14 | Schools and other organisations shall participate through explicit memberships and educational relationships. |
| BR-15 | Tutors and coaches shall be able to support learners without requiring a school. |
| BR-16 | Educator access shall be limited to authorised relationship scope. |
| BR-17 | AI shall support explanation, hints, guided reasoning and learner assistance. |
| BR-18 | AI responses should be grounded in approved educational sources where appropriate. |
| BR-19 | AI shall not become authoritative for grades, mastery, curriculum or scientific simulation. |
| BR-20 | The platform shall support future interactive practical experimentation. |
| BR-21 | Scientific models rather than AI shall determine authoritative virtual experiment outcomes. |
| BR-22 | Security, privacy and access control shall protect learner information across contexts. |
| BR-23 | Backend services shall remain independently owned and loosely coupled. |
| BR-24 | The platform shall support traceable and reliable asynchronous integration. |
| BR-25 | Commercial subscription and entitlement capabilities shall be introduced later without redefining educational domains. |

---

# 7. Software Requirement Categories

Software requirements are grouped into:

```text
Identity & Learner
Organisation
Curriculum
Library
Learning
Assessment
Progress
AI
Security
Integration
Observability
Infrastructure
Laboratory
Commercial — Deferred
```

---

# 8. Learner Identity Traceability

## Requirement

**SR-LRN-001**

The system shall allow a learner profile to exist independently of any school, coaching centre or educational organisation.

### Traceability

| Layer | Mapping |
|---|---|
| Problem | PS-02, PS-09 |
| Business | BR-01, BR-02 |
| Domain | Learner |
| Service | `learner-service` |
| Data | `learner_schema` |
| API | `POST /api/v1/learners` |
| API | `GET /api/v1/learners/{learnerId}` |
| API | `GET /api/v1/learners/me` |
| Event | `LearnerCreated` |
| Implementation | Phase 1 |
| Test | Independent Learner Test |
| E2E | Login → Learner Profile without organisation |

### Acceptance Rule

This must succeed:

```text
Authenticated User
      ↓
Create Learner
      ↓
No organisationId supplied
      ↓
Learner Created
```

---

# 9. User and Learner Separation

**SR-LRN-002**

The system shall maintain authentication identity separately from educational learner identity.

| Layer | Mapping |
|---|---|
| Problem | PS-02, PS-09 |
| Business | BR-01 |
| Domain | Identity + Learner |
| Services | `authentication-service`, `learner-service` |
| Data | `identity_schema`, `learner_schema` |
| APIs | `/api/v1/auth/**`, `/api/v1/learners/**` |
| Implementation | Phase 0 + Phase 1 |
| Test | Architecture Test — User vs Learner |

Invariant:

```text
User
≠
Learner
```

---

# 10. Persistent Learner Identity

**SR-LRN-003**

Changing educational organisation membership shall not create a replacement learner identity or erase personal learning history.

| Layer | Mapping |
|---|---|
| Problem | PS-03, PS-09 |
| Business | BR-01, BR-03, BR-14 |
| Domain | Learner + Organisation |
| Services | Learner, Organisation |
| Data | learner ID referenced logically across domains |
| Event | `MembershipCreated`, `MembershipEnded` |
| Implementation | Phase 6 |
| Test | Multi-Context Learner Test |

---

# 11. Learner Preferences

**SR-LRN-004**

Learners shall be able to maintain appropriate personal learning preferences.

Owner:

```text
learner-service
```

Data:

```text
learner_schema
```

Potential API:

```text
GET   /api/v1/learners/{learnerId}/preferences
PATCH /api/v1/learners/{learnerId}/preferences
```

---

# 12. Multiple Learning Contexts

**SR-CTX-001**

A learner shall be able to participate simultaneously in:

```text
Independent Learning
School
Coaching
Programme
Study Group
```

| Layer | Mapping |
|---|---|
| Problem | PS-03 |
| Business | BR-03 |
| Domains | Learner, Organisation, Learning |
| Services | Learner, Organisation, Learning |
| Implementation | Phase 6 |
| Test | Multi-Context Learner Persona |
| E2E | School + Tutor + Personal learning for same learner |

---

# 13. Organisation Independence

**SR-ORG-001**

Organisation records shall reference learner identities without owning the learner profile.

| Layer | Mapping |
|---|---|
| Problem | PS-09 |
| Business | BR-14 |
| Domain | Educational Organisation & Relationship |
| Service | `organisation-service` |
| Data | `organisation_schema` |
| Event | `LearnerEnrolled` |
| Implementation | Phase 6 |
| Test | Learner persists after membership ends |

---

# 14. Organisation Types

**SR-ORG-002**

The system shall support multiple educational organisation types.

Examples:

```text
SCHOOL
COACHING_CENTRE
ACADEMY
EDUCATIONAL_PROGRAMME
```

This prevents the platform from assuming every educational context is a school.

---

# 15. Organisation Membership

**SR-ORG-003**

The platform shall support explicit organisation memberships.

Owner:

```text
organisation-service
```

APIs:

```text
POST /api/v1/organisations/{organisationId}/memberships
GET  /api/v1/organisations/{organisationId}/memberships
```

Events:

```text
MembershipCreated
MembershipEnded
```

---

# 16. School Structure

**SR-ORG-004**

School organisations may maintain:

```text
Academic Year
Class
Stream
Subject Offering
Learner Enrolment
Educator Assignment
```

These structures are not required for non-school organisations.

---

# 17. Coaching Relationship

**SR-ORG-005**

A learner and tutor/coach shall be able to establish an authorised educational relationship without requiring a school.

| Layer | Mapping |
|---|---|
| Problem | PS-03, PS-08 |
| Business | BR-15 |
| Domain | Organisation & Relationship |
| Service | `organisation-service` |
| Data | CoachingRelationship |
| Event | `CoachRelationshipCreated` |
| Implementation | Phase 6 |
| Test | Tutor without organisation |
| Security Test | Coach relationship required |

---

# 18. Coaching Scope

**SR-ORG-006**

Coaching relationships shall support restricted scope.

Possible dimensions:

```text
Subject
Concept
Programme
Duration
```

Example:

```text
Coach Scope = Mathematics
```

must not imply:

```text
Access to Biology
```

---

# 19. Coaching Termination

**SR-ORG-007**

Ending a coaching relationship shall revoke future access dependent on that relationship.

Event:

```text
CoachRelationshipEnded
```

Consumers may include:

```text
Learning
Learner Progress
Audit
```

Security-sensitive consumer lag must be monitored.

---

# 20. Curriculum Framework

**SR-CUR-001**

The system shall maintain structured curriculum knowledge.

Structure may include:

```text
Curriculum Framework
      ↓
Level
      ↓
Subject
      ↓
Topic
      ↓
Concept
      ↓
Learning Outcome
```

Owner:

```text
knowledge-service / curriculum module
```

---

# 21. Concept Relationships

**SR-CUR-002**

Curriculum shall support concept relationships including prerequisites.

Example:

```text
Fractions
   ↓
Ratios
   ↓
Percentages
```

Consumers may use this for:

- discovery;
- learning pathways;
- learner progress;
- AI grounding.

---

# 22. Curriculum Authority

**SR-CUR-003**

Curriculum module in Knowledge Service shall remain authoritative for approved knowledge structure.

AI must not redefine curriculum relationships as authoritative records.

---

# 23. Resource Catalogue

**SR-LIB-001**

The platform shall provide a searchable educational resource catalogue.

| Layer | Mapping |
|---|---|
| Problem | PS-01 |
| Business | BR-04 |
| Domain | Library & Learning Resource |
| Service | `knowledge-service / library module` |
| API | `GET /api/v1/library/resources` |
| Implementation | Phase 1 |
| E2E | Browse → Search → Resource |

---

# 24. Curriculum Resource Mapping

**SR-LIB-002**

Resources shall be mappable to:

```text
Subject
Topic
Concept
Learning Outcome
```

without Library becoming authoritative for curriculum definitions.

---

# 25. Large Resource Storage

**SR-LIB-003**

Large binary resources shall be stored outside relational database rows.

Architecture:

```text
PostgreSQL
→ Metadata

Object Storage
→ File
```

---

# 26. Reader State

**SR-LIB-004**

The platform shall preserve learner reading position.

Flow:

```text
Open Resource
      ↓
Read
      ↓
Save Position
      ↓
Return Later
      ↓
Resume
```

---

# 27. Bookmarks

**SR-LIB-005**

Learners shall be able to create and remove bookmarks.

Owner:

```text
knowledge-service / library module
```

---

# 28. Highlights

**SR-LIB-006**

Learners shall be able to highlight resource content.

---

# 29. Resource Annotation

**SR-LIB-007**

Learners shall be able to annotate resources where supported.

Personal annotations shall remain appropriately private.

---

# 30. Reading Is Not Mastery

**SR-LIB-008**

The system shall not interpret resource access or reading completion alone as mastery.

Traceability:

| Layer | Mapping |
|---|---|
| Problem | PS-04 |
| Business | BR-11, BR-12 |
| Domains | Library, Learner Progress |
| Test | Architecture regression test |
| Invariant | Reading ≠ Understanding |

---

# 31. Learning Goals

**SR-LNG-001**

Learners shall be able to define actionable learning goals.

Owner:

```text
learning-service
```

not:

```text
learner-service
```

---

# 32. Learning Activities

**SR-LNG-002**

The platform shall support active learning activities.

Examples:

```text
READING
GUIDED_LEARNING
PRACTICE
REVISION
ASSIGNMENT
```

---

# 33. Independent Activity

**SR-LNG-003**

A learning activity shall be valid with no organisation or coaching relationship.

Acceptance:

```text
learnerId = L123
organisationId = null
coachRelationshipId = null
```

must be valid.

---

# 34. Organisation-Assigned Activity

**SR-LNG-004**

Authorised educators shall be able to assign learning within an organisation context.

Required checks:

```text
Permission
+
Educator Assignment
+
Learner Scope
```

---

# 35. Coach-Assigned Activity

**SR-LNG-005**

Authorised coaches shall be able to assign learning within their relationship scope.

---

# 36. Practice

**SR-LNG-006**

Learners shall be able to practise curriculum concepts.

Owner:

```text
learning-service
```

Modules:

```text
PracticeSet
PracticeAttempt
PracticeResponse
Feedback
```

---

# 37. Practice Feedback

**SR-LNG-007**

Practice shall provide educational feedback appropriate to the activity.

---

# 38. Practice Event

**SR-LNG-008**

Completing practice shall publish:

```text
PracticeCompleted
```

for authorised consumers such as:

```text
Learner Progress
Analytics
```

---

# 39. Revision

**SR-LNG-009**

The platform shall support explicit revision activities.

Possible event:

```text
RevisionCompleted
```

---

# 40. Study Groups

**SR-LNG-010**

Learners shall be able to participate in study groups where implemented.

Study-group membership must not automatically disclose private learner progress.

---

# 41. Practice vs Assessment

**SR-LNG-011**

Practice and formal assessment shall remain distinct.

```text
Practice
→ exploration + feedback

Assessment
→ controlled demonstration
```

---

# 42. Assessment Authoring

**SR-ASM-001**

Authorised users shall be able to create questions and assessments.

Owner:

```text
learning-service / assessment module
```

---

# 43. Assessment Lifecycle

**SR-ASM-002**

Assessments shall have explicit lifecycle states.

Potential flow:

```text
DRAFT
  ↓
PUBLISHED
  ↓
OPEN
  ↓
CLOSED
  ↓
ARCHIVED
```

Exact states may be refined during implementation.

---

# 44. Assessment Submission

**SR-ASM-003**

Learners shall be able to create and submit assessment responses.

---

# 45. Assessment Autosave

**SR-ASM-004**

Where assessment type supports it, learner responses should be safely saved during completion.

Playwright verification should include temporary network interruption.

---

# 46. Marking

**SR-ASM-005**

The system shall support authorised assessment marking.

Marking may be:

```text
Automatic
Human
AI-Assisted
```

depending on assessment policy.

---

# 47. Authoritative Results

**SR-ASM-006**

Assessment module in Learning Service shall remain authoritative for official assessment results.

Invariant:

```text
Assessment Result
≠
Learner Progress Interpretation
```

---

# 48. Result Event

**SR-ASM-007**

Marked assessment results shall publish appropriate domain events such as:

```text
AssessmentMarked
ResultPublished
```

---

# 49. AI Assessment Policy

**SR-ASM-008**

Assessments shall be able to specify whether AI assistance is permitted.

Potential values:

```text
AI_ALLOWED
AI_HINTS_ONLY
AI_AFTER_SUBMISSION
AI_DISABLED
```

---

# 50. Evidence Collection

**SR-PRG-001**

Learner Progress shall collect evidence from authorised sources.

Potential sources:

```text
Practice
Assessment
Revision
Learner Explanation
Teacher Observation
Coach Feedback
Future Laboratory
```

---

# 51. Evidence Provenance

**SR-PRG-002**

Every evidence record shall preserve its origin.

Example:

```text
source_service
source_reference_id
evidence_type
occurred_at
```

---

# 52. Derived Progress

**SR-PRG-003**

Learner progress shall be derived from evidence rather than replacing source evidence.

Invariant:

```text
Evidence
   ↓
Interpretation
```

not:

```text
Interpretation
   ↓
Rewrite Evidence
```

---

# 53. Concept Progress

**SR-PRG-004**

The platform shall maintain concept-level progress indicators.

The first implementation should use deterministic, explainable rules.

---

# 54. Learning Gaps

**SR-PRG-005**

The platform may identify contextual learning gaps from evidence.

These must not become permanent learner labels.

---

# 55. Demonstrated Strengths

**SR-PRG-006**

The platform may identify areas with strong supporting evidence.

Again:

```text
Contextual Evidence
≠
Permanent Identity Label
```

---

# 56. Recommendation

**SR-PRG-007**

Learner Progress shall generate or own official learning recommendations.

Recommendations may point to:

```text
Resource
Practice
Revision
Prerequisite
Assessment
Experiment
Educator Intervention
```

---

# 57. Progress Explainability

**SR-PRG-008**

Learners and authorised educators should be able to understand why a progress interpretation exists.

Example:

```text
Linear Equations
      ↓
Practice 8/10
Assessment 74%
Revision Completed
      ↓
Current Progress Interpretation
```

---

# 58. Progress History

**SR-PRG-009**

The platform shall preserve historical changes in learner progress where useful.

---

# 59. AI Explanation

**SR-AI-001**

Learners shall be able to request AI explanations of educational concepts.

Owner:

```text
ai-service
```

API:

```text
POST /api/v1/ai/explain
```

---

# 60. AI Hints

**SR-AI-002**

The platform shall support AI hints where the learning/assessment context permits them.

---

# 61. Guided Reasoning

**SR-AI-003**

AI may guide learners through reasoning without always immediately providing the final answer.

---

# 62. RAG Grounding

**SR-AI-004**

AI should use approved educational sources through RAG where appropriate.

Architecture:

```text
Approved Source
      ↓
Indexing
      ↓
Retrieval
      ↓
Prompt
      ↓
Model
```

---

# 63. RAG Source Provenance

**SR-AI-005**

Indexed source chunks shall preserve source provenance and version.

---

# 64. Authorisation-Aware Retrieval

**SR-AI-006**

AI retrieval shall filter resources according to user access before passing content to the model.

Critical test:

```text
Restricted Teacher Source
      ↓
Learner Query
      ↓
Removed by Access Filter
```

---

# 65. Learner Context Minimisation

**SR-AI-007**

AI shall receive only learner context necessary for the current task.

---

# 66. Learner Explanation Analysis

**SR-AI-008**

AI may analyse learner-generated explanations to identify:

```text
Accurate Ideas
Possible Misconceptions
Missing Concepts
```

---

# 67. AI Is Not Mastery Authority

**SR-AI-009**

AI analysis shall not directly establish mastery.

Trace:

```text
AI Analysis
     ↓
Candidate Evidence
     ↓
Learner Progress
     ↓
Interpretation
```

---

# 68. AI-Generated Practice

**SR-AI-010**

AI may generate practice material for learning.

Generated questions shall not automatically become official Assessment question-bank content.

---

# 69. AI Model Abstraction

**SR-AI-011**

AI business logic shall not be tightly coupled to one model provider.

Architecture:

```text
Application
   ↓
Model Adapter
   ↓
Provider
```

---

# 70. AI Failure Isolation

**SR-AI-012**

AI unavailability shall not disable:

```text
Library
Learning
Practice
Assessment
Progress
Future Laboratory Simulation
```

---

# 71. Authentication Reuse

**SR-SEC-001**

The existing Authentication Service shall be reused as the identity-security foundation unless a specific incompatibility is identified.

Implementation:

```text
Review
Align
Regression Test
Extend
```

---

# 72. Existing API Gateway Reuse

**SR-INF-001**

The existing API Gateway shall be reused and modified to support education-platform routes and cross-cutting controls.

---

# 73. Discovery Reuse

**SR-INF-002**

The existing Discovery Service shall be reused.

The project shall not create another service-discovery mechanism without a demonstrated need.

---

# 74. Infrastructure Reuse

**SR-INF-003**

Existing infrastructure automation and baseline components shall be reused where compatible.

---

# 75. Role-Based Access

**SR-SEC-002**

The platform shall use RBAC as a baseline authorisation mechanism.

---

# 76. Relationship-Aware Access

**SR-SEC-003**

RBAC alone shall not grant unrestricted learner access.

Access may require:

```text
Identity
+
Permission
+
Relationship
+
Context
```

---

# 77. Teacher Scope

**SR-SEC-004**

Teachers shall only access learners covered by valid educator relationships.

---

# 78. Coach Scope

**SR-SEC-005**

Coaches shall only access learner information within the scope of their authorised coaching relationship.

---

# 79. Default Deny

**SR-SEC-006**

Where access cannot be established, services shall deny access by default.

---

# 80. Backend Enforcement

**SR-SEC-007**

Frontend visibility rules shall not substitute for backend authorisation.

---

# 81. Organisation Isolation

**SR-SEC-008**

Organisation A shall not access Organisation B records without explicit higher-level authorisation.

---

# 82. Learner Self-Access

**SR-SEC-009**

Authenticated learners shall be able to access appropriate parts of their own educational information.

---

# 83. Private Learning Context

**SR-SEC-010**

Organisation relationships shall not automatically expose unrelated personal learning.

---

# 84. AI Conversation Privacy

**SR-SEC-011**

Private AI conversations shall not automatically become visible to teachers, tutors or organisation administrators.

---

# 85. No Cross-Schema SQL

**SR-DATA-001**

Application services shall only read and write their owned PostgreSQL schemas.

Invariant:

```text
Service A
  ✕
Direct Query
  ✕
Service B Schema
```

---

# 86. No Cross-Service Database Foreign Keys

**SR-DATA-002**

Cross-domain references shall use stable logical identifiers rather than database-level cross-service foreign keys.

---

# 87. Same-Schema Integrity

**SR-DATA-003**

Foreign keys within the same owned schema may be used where valuable.

---

# 88. Authoritative Data Ownership

**SR-DATA-004**

Every authoritative record shall have one domain owner.

Examples:

| Data | Owner |
|---|---|
| User | Authentication |
| Learner Profile | Learner |
| Membership | Organisation |
| Concept | Curriculum |
| Resource | Library |
| Practice Attempt | Learning |
| Assessment Result | Assessment |
| Progress | Learner Progress |
| Experiment | Laboratory |

---

# 89. Local Transactions

**SR-DATA-005**

Each service shall use local ACID transactions for its own authoritative data.

---

# 90. Eventual Cross-Service Consistency

**SR-DATA-006**

Cross-service workflows shall use eventual consistency rather than distributed database transactions.

---

# 91. API Gateway Rule

**SR-API-001**

External frontend requests shall pass through the API Gateway.

---

# 92. Versioned APIs

**SR-API-002**

External application APIs shall use versioned paths.

Baseline:

```text
/api/v1/**
```

---

# 93. Service API Ownership

**SR-API-003**

Each service shall own the API contracts for its domain.

---

# 94. Backend Integration Rule

**SR-INT-001**

Normal backend business integration shall use Kafka rather than direct synchronous REST service chains.

---

# 95. Event Envelope

**SR-INT-002**

Integration events shall include:

```text
eventId
eventType
eventVersion
occurredAt
producer
correlationId
payload
```

Additional aggregate metadata may be used.

---

# 96. Domain Topic Convention

**SR-INT-003**

Kafka topics shall follow domain-oriented conventions.

Example:

```text
education.learning.events
education.assessment.events
```

---

# 97. Event Ownership

**SR-INT-004**

Only the authoritative owner shall publish the authoritative domain event.

Example:

```text
learning-service / assessment module
→ AssessmentMarked
```

---

# 98. At-Least-Once Assumption

**SR-INT-005**

Kafka consumers shall assume events may be delivered more than once.

Consumers must therefore be idempotent.

---

# 99. Transactional Outbox

**SR-INT-006**

Important authoritative state transitions that require external event publication shall use the transactional-outbox pattern.

---

# 100. Retry Handling

**SR-INT-007**

Transient event-consumer failures shall use controlled retry.

---

# 101. Dead-Letter Handling

**SR-INT-008**

Repeatedly failing events shall be isolatable through a dead-letter mechanism.

---

# 102. Local Projections

**SR-INT-009**

Services may maintain event-fed local projections for cross-domain read/security needs.

These projections shall remain non-authoritative.

---

# 103. Event Versioning

**SR-INT-010**

Published event schemas shall be explicitly versioned.

---

# 104. Correlation IDs

**SR-OBS-001**

Requests and subsequent asynchronous work should preserve correlation identifiers where practical.

---

# 105. OpenTelemetry

**SR-OBS-002**

The platform shall use OpenTelemetry-compatible instrumentation for distributed telemetry and trace propagation.

---

# 106. Jaeger

**SR-OBS-003**

Distributed traces shall be viewable through Jaeger in supported development/staging/operational environments.

---

# 107. Structured Logging

**SR-OBS-004**

Services should emit structured logs with standard contextual fields.

---

# 108. Sensitive Telemetry

**SR-OBS-005**

Logs and traces shall not routinely contain:

```text
Passwords
Tokens
Secrets
Full AI Conversations
Private Notes
Assessment Responses
```

---

# 109. Kafka Monitoring

**SR-OBS-006**

The platform shall monitor:

```text
Consumer Lag
Outbox Backlog
Dead-Letter Events
Publish Failures
```

---

# 110. Audit

**SR-AUD-001**

The platform shall maintain append-oriented audit records for significant security, governance and administrative actions.

---

# 111. Audit Examples

Traceable operations include:

```text
Role Assigned
Membership Ended
Coach Relationship Ended
Assessment Published
Assessment Result Overridden
Experiment Published
```

---

# 112. Audit vs Logs

**SR-AUD-002**

Audit records and operational logs shall remain distinct.

---

# 113. Linting

**SR-QA-001**

All major codebases shall use linting/static checks appropriate to their technology.

---

# 114. Unit Testing

**SR-QA-002**

Business-domain logic shall have automated unit tests.

---

# 115. Integration Testing

**SR-QA-003**

Database, Kafka and API integrations shall have automated integration tests.

---

# 116. Playwright

**SR-QA-004**

Critical user journeys shall be tested using Playwright.

Primary initial browser:

```text
Chromium
```

---

# 117. Grype

**SR-QA-005**

Application/container artifacts shall be scanned for known vulnerabilities using Grype according to CI policy.

---

# 118. NVD

**SR-QA-006**

Known vulnerability investigation shall use appropriate vulnerability intelligence including NVD/CVE information.

---

# 119. Maven Dependency Tree

**SR-QA-007**

Java dependency relationships shall be inspected through Maven dependency-tree analysis when resolving:

- vulnerabilities;
- transitive dependencies;
- version conflicts;
- framework upgrades.

---

# 120. Regression Testing Reused Foundations

**SR-QA-008**

Modifications to the existing Gateway, Discovery, Authentication or infrastructure foundations shall preserve existing functionality through regression testing.

---

# 121. Browser Independent Learner Test

**SR-QA-009**

The E2E suite shall verify that an independent learner can complete the core workflow without organisation membership.

---

# 122. Multi-Context Security Test

**SR-QA-010**

The E2E/security suite shall verify isolation across school, coaching and personal contexts.

---

# 123. AI Grounding Test

**SR-QA-011**

The AI evaluation suite shall test whether educational claims remain grounded in relevant trusted sources.

---

# 124. Scientific Validation

**SR-QA-012**

Virtual Laboratory scientific models shall undergo scientific regression testing using validated expected outcomes.

---

# 125. Deployment Environments

**SR-INF-004**

The platform shall support separate:

```text
Development
Testing
Staging
Production
```

environments.

---

# 126. Containerisation

**SR-INF-005**

Deployable backend services shall be containerised.

---

# 127. Private Backend Services

**SR-INF-006**

Business services, Kafka and PostgreSQL should normally remain inaccessible directly from the public internet.

---

# 128. External Configuration

**SR-INF-007**

Runtime configuration shall be externalised from application binaries.

---

# 129. Secret Management

**SR-INF-008**

Secrets shall not be:

- committed to source control;
- embedded in public frontend bundles;
- printed into logs.

---

# 130. Initial PostgreSQL Strategy

**SR-INF-009**

The platform shall initially support one physical PostgreSQL database with schema-per-service isolation.

---

# 131. Future Database Separation

**SR-INF-010**

The architecture shall permit future extraction of schemas into separate databases without cross-domain redesign.

---

# 132. Object Storage

**SR-INF-011**

Large binary educational and future laboratory assets shall be stored in object storage.

---

# 133. AI Independent Scaling

**SR-INF-012**

The Python AI Service shall be independently deployable/scalable from Java business services.

---

# 134. Core Failure Isolation

**SR-INF-013**

Failure of optional/supporting dependencies such as AI shall not unnecessarily make unrelated core platform functionality unavailable.

---

# 135. Virtual Laboratory Requirement Group

The following requirements belong to the future Laboratory capability.

They are part of target architecture but not required before the core learning platform is proven.

---

# 136. Interactive Experiment

**SR-LAB-001**

Learners shall be able to perform interactive simulated experiments.

Traceability:

| Layer | Mapping |
|---|---|
| Problem | PS-11 |
| Business | BR-20 |
| Domain | Virtual Laboratory |
| Service | `laboratory-service` |
| Data | `laboratory_schema` |
| Implementation | Phase 8 |
| Test | Laboratory Playwright E2E |

---

# 137. Experiment Version

**SR-LAB-002**

Experiments shall be versioned.

Historical attempts must reference the exact experiment version used.

---

# 138. Apparatus and Materials

**SR-LAB-003**

Experiments shall define apparatus and materials required for simulation.

---

# 139. Variables

**SR-LAB-004**

Experiments shall support controlled scientific variables.

---

# 140. Procedure

**SR-LAB-005**

Experiments shall support structured procedures and steps where applicable.

---

# 141. Scientific Model

**SR-LAB-006**

Each simulated experiment requiring scientific behaviour shall use a validated scientific model.

---

# 142. Simulation Authority

**SR-LAB-007**

The scientific model/simulation shall determine authoritative experiment state and outcomes.

Invariant:

```text
Scientific Model
      ↓
Simulation
      ↓
Outcome
```

not:

```text
AI
 ↓
Outcome
```

---

# 143. Observation

**SR-LAB-008**

Learners shall be able to record experiment observations.

---

# 144. Measurement

**SR-LAB-009**

Learners shall be able to record structured measurements including:

```text
Variable
Value
Unit
Trial
```

---

# 145. Analysis

**SR-LAB-010**

Learners shall be able to analyse experimental results.

---

# 146. Reflection

**SR-LAB-011**

Learners shall be able to reflect on experiment outcomes and learning.

---

# 147. Laboratory Evidence

**SR-LAB-012**

Experiment completion and relevant practical work shall be capable of contributing evidence to Learner Progress.

Event:

```text
ExperimentCompleted
```

---

# 148. Laboratory Modes

**SR-LAB-013**

The Laboratory may support:

```text
GUIDED
INDEPENDENT
PRACTICE
ASSESSMENT
```

modes.

---

# 149. AI Laboratory Assistance

**SR-LAB-014**

AI may explain apparatus, concepts, observations and analysis but shall not determine scientific outcomes.

---

# 150. 2D First

**SR-LAB-015**

Initial Laboratory implementation should prioritise a performant 2D experience.

3D should be added selectively where educational value justifies it.

---

# 151. Scientific Governance

**SR-LAB-016**

Experiment content shall support a governance lifecycle such as:

```text
Draft
Review
Scientifically Validated
Educationally Validated
Approved
Published
Archived
```

---

# 152. Commercial Capability Traceability

Commercial functionality is architecturally defined but implementation is deferred.

---

# 153. Subscription Deferred

**SR-COM-001**

Subscription infrastructure shall not be required for the first educational implementation.

| Layer | Mapping |
|---|---|
| Problem | PS-14 |
| Business | BR-25 |
| Status | Deferred |
| Implementation | Phase 10 / later |
| Test | Not applicable until implemented |

---

# 154. Permission vs Entitlement

**SR-COM-002**

When commercial access is implemented:

```text
Permission
≠
Entitlement
```

Both may be required for feature access.

---

# 155. Commercial Access Does Not Own Education

**SR-COM-003**

Future Subscription Service shall not own:

```text
Learner
Learning
Assessment
Progress
Laboratory
```

data.

---

# 156. Subscription Expiry

**SR-COM-004**

A future subscription ending shall not automatically delete learner educational history.

---

# 157. Commercial Validation Gate

**SR-COM-005**

Commercial infrastructure should be implemented after sufficient validation of:

```text
Learner Value
Educator Value
Customer Demand
Operational Cost
Product Packaging
```

---

# 158. Implementation Phase Traceability

| Phase | Primary Requirements |
|---|---|
| Phase 0 | SR-INF-001–009, SR-SEC-001–002, SR-OBS-001–005, SR-QA foundation |
| Phase 1 | SR-LRN-001–004, SR-CUR-001–003, SR-LIB-001–008 |
| Phase 2 | SR-LNG-001–011 |
| Phase 3 | SR-ASM-001–008 |
| Phase 4 | SR-PRG-001–009 |
| Phase 5 | SR-AI-001–012 |
| Phase 6 | SR-CTX-001, SR-ORG-001–007, SR-SEC relationship requirements |
| Phase 7 | Notification, Analytics, Audit and operational maturity |
| Phase 8 | SR-LAB-001–012 |
| Phase 9 | SR-LAB-013–016 and advanced Laboratory capabilities |
| Phase 10+ | SR-COM-001–005 if commercially justified |

---

# 159. Existing Foundation Traceability

## API Gateway

```text
Existing Asset
    ↓
SR-INF-001
SR-API-001
SR-API-002
SR-OBS-001
SR-QA-008
```

Action:

```text
Review
Align
Modify where required
Regression Test
Reuse
```

---

# 160. Discovery Service Traceability

```text
Existing Asset
    ↓
SR-INF-002
SR-QA-008
```

Action:

```text
Reuse Eureka
Validate registration
Validate Gateway discovery
Validate failure behaviour
```

---

# 161. Authentication Service Traceability

```text
Existing Asset
    ↓
SR-SEC-001
SR-SEC-002
SR-QA-008
```

Action:

```text
Preserve authentication foundation
Add educational roles/permissions
Regression test existing capabilities
```

Do not move learner business data into Authentication.

---

# 162. Infrastructure Baseline Traceability

```text
Existing Infrastructure
       ↓
SR-INF-003
SR-INF-004+
SR-QA-008
```

Review:

```text
Containers
Kafka
PostgreSQL
CI/CD
OpenTelemetry
Jaeger
Grype
Secrets
```

and modify only where required.

---

# 163. Service-to-Requirement Matrix

| Service | Primary Requirement Groups |
|---|---|
| `api-gateway` | SR-API, SR-SEC, SR-OBS |
| `discovery-service` | SR-INF |
| `authentication-service` | SR-SEC |
| `learner-service` | SR-LRN |
| `organisation-service` | SR-ORG, SR-CTX |
| `knowledge-service / curriculum module` | SR-CUR |
| `knowledge-service / library module` | SR-LIB |
| `learning-service` | SR-LNG |
| `learning-service / assessment module` | SR-ASM |
| `learner-progress-service` | SR-PRG |
| `ai-service` | SR-AI |
| `notification-service` | Supporting event-driven communication |
| `analytics-service` | Derived analytics |
| `audit-service` | SR-AUD |
| `laboratory-service` | SR-LAB |
| future `subscription-service` | SR-COM |

---

# 164. Database Schema Traceability

| Schema | Owner |
|---|---|
| `identity_schema` | Authentication |
| `learner_schema` | Learner |
| `organisation_schema` | Organisation |
| `knowledge_schema` | Knowledge: Curriculum and Library modules |
| `learning_schema` | Learning and Assessment modules |
| `learner_progress_schema` | Learner Progress |
| `notification_schema` | Notification |
| `analytics_schema` | Analytics |
| `audit_schema` | Audit |
| `laboratory_schema` | Laboratory — future |
| `subscription_schema` | Commercial — deferred |

---

# 165. API Traceability Matrix

| API Group | Owner | Requirement |
|---|---|---|
| `/api/v1/auth/**` | Authentication | SR-SEC |
| `/api/v1/learners/**` | Learner | SR-LRN |
| `/api/v1/organisations/**` | Organisation | SR-ORG |
| `/api/v1/curriculum/**` | Curriculum | SR-CUR |
| `/api/v1/library/**` | Library | SR-LIB |
| `/api/v1/learning/**` | Learning | SR-LNG |
| `/api/v1/assessments/**` | Assessment | SR-ASM |
| `/api/v1/progress/**` | Learner Progress | SR-PRG |
| `/api/v1/ai/**` | AI | SR-AI |
| `/api/v1/notifications/**` | Notification | Supporting |
| `/api/v1/analytics/**` | Analytics | Supporting |
| `/api/v1/audit/**` | Audit | SR-AUD |
| `/api/v1/laboratory/**` | Laboratory | SR-LAB |
| `/api/v1/subscriptions/**` | Subscription | SR-COM — deferred |

---

# 166. Major Event Traceability

| Event | Requirement / Purpose |
|---|---|
| `LearnerCreated` | SR-LRN-001 |
| `LearnerStatusChanged` | Learner lifecycle |
| `MembershipCreated` | SR-ORG-003 |
| `MembershipEnded` | SR-ORG-003 |
| `CoachRelationshipCreated` | SR-ORG-005 |
| `CoachRelationshipEnded` | SR-ORG-007 |
| `ConceptPublished` | SR-CUR-001 |
| `ResourcePublished` | SR-LIB-001 |
| `LearningActivityCompleted` | SR-LNG-002 |
| `PracticeCompleted` | SR-LNG-008 |
| `RevisionCompleted` | SR-LNG-009 |
| `SubmissionCompleted` | SR-ASM-003 |
| `AssessmentMarked` | SR-ASM-006 |
| `ResultPublished` | SR-ASM-007 |
| `LearningEvidenceRecorded` | SR-PRG-001 |
| `ConceptProgressUpdated` | SR-PRG-004 |
| `LearningGapIdentified` | SR-PRG-005 |
| `RecommendationCreated` | SR-PRG-007 |
| `LearnerExplanationAnalysed` | SR-AI-008 |
| `ExperimentCompleted` | SR-LAB-012 |
| `EntitlementGranted` | SR-COM — future |
| `EntitlementRevoked` | SR-COM — future |

---

# 167. Core User Journey Traceability

## Journey A — Independent Learner

```text
Authentication
      ↓
Learner Profile
      ↓
Curriculum
      ↓
Library
      ↓
Learning
      ↓
Practice
      ↓
Assessment
      ↓
Evidence
      ↓
Progress
      ↓
Revision
```

Requirements:

```text
SR-LRN
SR-CUR
SR-LIB
SR-LNG
SR-ASM
SR-PRG
```

This is the platform's most important architectural journey.

---

# 168. Journey B — School Learner

```text
Learner
  +
Organisation Membership
  +
Class / Teacher
      ↓
Assigned Learning
      ↓
Assessment
      ↓
Scoped Educator Progress View
```

Requirements:

```text
SR-LRN
SR-ORG
SR-LNG
SR-ASM
SR-PRG
SR-SEC
```

---

# 169. Journey C — Private Tutor

```text
Tutor
   ↓
Coach Relationship
   ↓
Subject Scope
   ↓
Learning Assignment
   ↓
Relevant Progress
```

Requirements:

```text
SR-ORG-005
SR-ORG-006
SR-LNG-005
SR-SEC-005
```

---

# 170. Journey D — AI-Assisted Learning

```text
Learner
   ↓
Concept / Resource
   ↓
Ask AI
   ↓
Authorised RAG Retrieval
   ↓
Grounded Explanation
```

Requirements:

```text
SR-AI-001
SR-AI-004
SR-AI-005
SR-AI-006
SR-SEC-011
```

---

# 171. Journey E — Learner Explanation

```text
Learner explains concept
       ↓
AI Analysis
       ↓
Candidate Evidence
       ↓
Learner Progress
       ↓
Contextual Interpretation
```

Requirements:

```text
SR-AI-008
SR-AI-009
SR-PRG-001
SR-PRG-003
```

---

# 172. Journey F — Future Virtual Laboratory

```text
Discover Experiment
      ↓
Start
      ↓
Scientific Simulation
      ↓
Observe
      ↓
Measure
      ↓
Analyse
      ↓
Reflect
      ↓
Complete
      ↓
Evidence
      ↓
Progress
```

Requirements:

```text
SR-LAB-001–016
SR-PRG-001
```

---

# 173. Testing Traceability Matrix

| Requirement Area | Primary Verification |
|---|---|
| Learner independence | Unit + integration + Playwright |
| User/Learner separation | Architecture + service tests |
| Organisation isolation | Security integration tests |
| Tutor scope | Security + Playwright |
| Curriculum structure | Unit + repository tests |
| Library reader | Integration + Playwright |
| Practice | Unit + API + E2E |
| Assessment | Unit + integration + E2E |
| Evidence | Kafka + Progress integration |
| Progress | Deterministic unit + integration |
| AI RAG | Retrieval + grounding evaluation |
| AI security | Retrieval access tests |
| Kafka | Integration + retry + DLT |
| Outbox | Transactional integration |
| Database isolation | DB-permission tests |
| API routing | Gateway regression |
| Authentication | Existing regression + new roles |
| Observability | OpenTelemetry + Jaeger verification |
| Vulnerabilities | Grype + NVD investigation |
| Java dependencies | Maven Dependency Tree |
| Laboratory | Software + scientific + educational tests |

---

# 174. Playwright Traceability

Initial Playwright suites should map directly to requirements.

## E2E-001 — Authentication

Requirements:

```text
SR-SEC-001
```

---

## E2E-002 — Independent Learner

Requirements:

```text
SR-LRN-001
SR-LIB-001
SR-LNG-003
```

---

## E2E-003 — Reader

Requirements:

```text
SR-LIB-004
SR-LIB-005
SR-LIB-006
SR-LIB-007
```

---

## E2E-004 — Practice

Requirements:

```text
SR-LNG-006
SR-LNG-007
SR-LNG-008
```

---

## E2E-005 — Assessment

Requirements:

```text
SR-ASM-003
SR-ASM-004
SR-ASM-006
```

---

## E2E-006 — Progress

Requirements:

```text
SR-PRG-004
SR-PRG-007
SR-PRG-008
```

---

## E2E-007 — Teacher Scope

Requirements:

```text
SR-SEC-004
```

---

## E2E-008 — Tutor Scope

Requirements:

```text
SR-ORG-006
SR-SEC-005
```

---

## E2E-009 — AI Grounded Explanation

Requirements:

```text
SR-AI-001
SR-AI-004
SR-AI-006
```

---

## E2E-010 — Laboratory

Future:

```text
SR-LAB-001
SR-LAB-008
SR-LAB-009
SR-LAB-012
```

---

# 175. Vulnerability Traceability

Quality/security controls:

```text
Source / Container
      ↓
Grype
      ↓
Detected CVE
      ↓
NVD / Vulnerability Intelligence
      ↓
Maven Dependency Tree where Java
      ↓
Determine Dependency Origin
      ↓
Upgrade / Exclude / Mitigate
```

Requirement mappings:

```text
SR-QA-005
SR-QA-006
SR-QA-007
```

---

# 176. Observability Traceability

```text
Request
   ↓
Correlation ID
   ↓
OpenTelemetry
   ↓
Gateway
   ↓
Service
   ↓
Database / Kafka
   ↓
Jaeger
```

Requirements:

```text
SR-OBS-001
SR-OBS-002
SR-OBS-003
```

---

# 177. Requirement-to-ADR Traceability

Architecture Decision Records should later capture major architecture choices.

Potential ADR mappings:

| ADR | Related Requirements |
|---|---|
| Kafka for backend integration | SR-INT-001 |
| Schema-per-service PostgreSQL | SR-DATA-001, SR-INF-009 |
| Learner independent of organisation | SR-LRN-001 |
| Organisation Service rather than School Service | SR-ORG-001–002 |
| AI non-authoritative | SR-AI-009 |
| RAG access filtering | SR-AI-006 |
| 2D-first Laboratory | SR-LAB-015 |
| Subscription deferred | SR-COM-001 |
| Reuse Gateway/Auth/Discovery | SR-INF-001–003, SR-SEC-001 |

---

# 178. Requirement Status Categories

Each requirement may later carry:

```text
PLANNED
IN_PROGRESS
IMPLEMENTED
VERIFIED
DEFERRED
SUPERSEDED
```

---

# 179. Suggested Traceability Record

A project tracker may eventually represent a requirement as:

```text
Requirement ID:
SR-LNG-006

Requirement:
Learners shall be able to practise concepts.

Owner:
learning-service

Implementation:
Practice module

API:
POST /api/v1/learning/practice-sets/{id}/attempts

Events:
PracticeCompleted

Tests:
UT-LNG-020
IT-LNG-015
E2E-004

Status:
IN_PROGRESS
```

---

# 180. Definition of Implemented

A requirement should not be marked:

```text
IMPLEMENTED
```

simply because a database table exists.

It should mean the required functional capability exists.

---

# 181. Definition of Verified

A requirement may be marked:

```text
VERIFIED
```

when:

```text
Implementation Complete
      +
Required Tests Pass
      +
Acceptance Criteria Satisfied
```

---

# 182. Traceability and Backlog

Development backlog items should preferably reference requirement IDs.

Example:

```text
Story:
Implement independent learning activity creation

Requirements:
SR-LNG-002
SR-LNG-003
```

---

# 183. Traceability and Bugs

Defects should reference affected requirements where possible.

Example:

```text
Bug:
Independent learner cannot create activity without school.

Affected:
SR-LRN-001
SR-LNG-003
```

This immediately shows that the defect violates a core architecture principle.

---

# 184. Traceability and Pull Requests

Important pull requests may reference:

```text
Implements SR-LIB-004
Updates SR-INT-002 contract
```

This is optional but useful for larger changes.

---

# 185. Traceability and Tests

Test names may use requirement references.

Example:

```text
SR_LNG_003_independentLearnerCanCreateActivity()
```

or test metadata may contain the requirement ID.

The exact naming style is up to the implementation team.

---

# 186. Traceability Review

At major milestones, review:

```text
Requirements implemented
Requirements verified
Requirements deferred
Requirements without owner
Services without requirement
Tests without requirement relevance
```

---

# 187. Orphan Requirement Detection

An orphan requirement is:

```text
Requirement
   ↓
No owner
No implementation
No planned test
```

These should be investigated.

---

# 188. Orphan Implementation Detection

An orphan implementation is:

```text
Service / Feature
      ↓
No requirement
```

The team should ask:

> Why are we building this?

It may still be valid, but the rationale should be documented.

---

# 189. Critical Architectural Requirements

The following are considered architecture-defining and should receive especially strong regression protection.

```text
SR-LRN-001
Learner independent of organisation

SR-LRN-002
User ≠ Learner

SR-ORG-001
Organisation does not own learner identity

SR-LNG-003
Independent learning supported

SR-LIB-008
Reading ≠ Mastery

SR-ASM-006
Assessment owns results

SR-PRG-003
Progress is derived

SR-AI-009
AI does not own mastery

SR-DATA-001
No cross-schema SQL

SR-INT-001
Backend integration through Kafka

SR-INT-005
Consumers idempotent

SR-LAB-007
Scientific model owns outcomes

SR-COM-001
Commercial infrastructure deferred
```

---

# 190. Core Invariant Chain

The platform's main conceptual invariants can now be traced as:

```text
User
≠
Learner

Learner
≠
School Membership

Role
≠
Educational Relationship

Permission
≠
Future Commercial Entitlement

Reading
≠
Understanding

Activity
≠
Evidence

Evidence
≠
Mastery

Practice
≠
Formal Assessment

Assessment Result
≠
Progress Interpretation

AI Analysis
≠
Educational Truth

AI Prediction
≠
Scientific Simulation Result
```

---

# 191. First Product Traceability Milestone

The first major end-to-end verified requirement chain should be:

```text
SR-LRN-001
      ↓
SR-CUR-001
      ↓
SR-LIB-001
      ↓
SR-LIB-004
      ↓
SR-LNG-002
      ↓
SR-LNG-006
      ↓
SR-ASM-003
      ↓
SR-PRG-001
      ↓
SR-PRG-004
      ↓
SR-PRG-007
```

Result:

> An independent learner can discover knowledge, learn, practise, demonstrate understanding, accumulate evidence, see progress and receive a meaningful next action.

---

# 192. Second Product Traceability Milestone

```text
SR-ORG-003
      ↓
SR-ORG-006
      ↓
SR-SEC-003
      ↓
SR-LNG-004 / SR-LNG-005
      ↓
SR-PRG-008
```

Result:

> The same learner can receive support from schools and tutors while each educator sees only what their authorised relationship permits.

---

# 193. Third Product Traceability Milestone

```text
SR-AI-004
      ↓
SR-AI-005
      ↓
SR-AI-006
      ↓
SR-AI-001
      ↓
SR-AI-009
```

Result:

> AI provides useful grounded educational assistance without becoming an authoritative educational domain.

---

# 194. Fourth Product Traceability Milestone

Future:

```text
SR-LAB-001
      ↓
SR-LAB-006
      ↓
SR-LAB-007
      ↓
SR-LAB-008
      ↓
SR-LAB-009
      ↓
SR-LAB-010
      ↓
SR-LAB-012
```

Result:

> A learner can perform a scientifically governed virtual experiment and contribute practical learning evidence to their broader progress.

---

# 195. Documentation Traceability

The complete main platform documentation now maps conceptually as follows:

```text
01 Problem Statement
        ↓
02 Business Requirements
        ↓
03 Software Requirements
        ↓
04 Domain & Business Capability Design
        ↓
05 System Architecture
        ↓
06 Detailed Service & Module Design
        ↓
07 Data Architecture
        ↓
08 API & Integration Design
        ↓
09 Event-Driven Architecture & Kafka Contracts
        ↓
10 Security, Privacy & Access Control
        ↓
11 AI & RAG Architecture
        ↓
12 Frontend & UX Architecture
        ↓
13 Subscription & Commercial Access — Future
        ↓
14 Observability, Monitoring & Audit
        ↓
15 Deployment & Infrastructure
        ↓
16 Testing & QA Strategy
        ↓
17 Implementation Roadmap
        ↓
18 Requirements Traceability Matrix
```

---

# 196. Main Documentation Completion Status

The planned main platform architecture set is now:

```text
01 Problem Statement                         COMPLETE
02 Business Requirements                     COMPLETE
03 Software Requirements                     COMPLETE
04 Domain & Capability Design                COMPLETE
05 System Architecture                       COMPLETE
06 Service & Module Design                   COMPLETE
07 Data Architecture                         COMPLETE
08 API & Integration                         COMPLETE
09 Kafka & Event Contracts                   COMPLETE
10 Security & Privacy                        COMPLETE
11 AI & RAG                                  COMPLETE
12 Frontend & UX                             COMPLETE
13 Subscription / Commercial Access          COMPLETE — FUTURE
14 Observability / Monitoring / Audit        COMPLETE
15 Deployment & Infrastructure               COMPLETE
16 Testing & QA Strategy                     COMPLETE
17 Implementation Roadmap                    COMPLETE
18 Requirements Traceability Matrix          COMPLETE
```

---

# 197. What Traceability Does Not Mean

This matrix does not mean every planned capability should be implemented immediately.

Traceability identifies:

```text
Why capability exists
Who owns it
When it belongs
How it will be verified
```

Implementation priority still follows the roadmap.

---

# 198. Deferred Requirements

Requirements may intentionally remain deferred.

Examples:

```text
Commercial subscriptions
Advanced commercial entitlement
Advanced analytics
3D Laboratory
VR / AR
Dedicated simulation-execution service
Advanced offline synchronization
```

Deferred does not mean forgotten.

It means:

> Architecturally understood, intentionally not yet implemented.

---

# 199. Traceability Governance

When requirements change:

```text
Requirement changes
      ↓
Update requirement ID/definition
      ↓
Review domain impact
      ↓
Review service impact
      ↓
Review API/event impact
      ↓
Review tests
      ↓
Update documentation
```

---

# 200. Final Traceability Principle

The platform must preserve a clear chain from educational need to verified implementation.

The desired model is:

```text
Real Problem
    ↓
Requirement
    ↓
Domain Owner
    ↓
Service / Module
    ↓
Data + API + Events
    ↓
Implementation
    ↓
Test
    ↓
Learner / Educator Value
```

This prevents architecture from becoming disconnected from the original problem.

For this project, the most important traceability chain remains:

```text
Learner Needs to Learn
        ↓
Trusted Knowledge
        ↓
Learning Activity
        ↓
Practice
        ↓
Feedback
        ↓
Assessment
        ↓
Evidence
        ↓
Progress
        ↓
Revision / Next Action
```

supported by:

```text
Teachers
Tutors
Organisations
AI
Future Virtual Laboratory
```

without allowing any one context to replace the learner as the centre.

The final rule is:

> **Every major feature should exist because it solves a traceable problem, every authoritative record should have a clear owner, every cross-domain interaction should have an explicit contract, and every critical requirement should have a test proving that the platform still satisfies it.**

---

## Implementation evidence snapshot — 2026-10-06 handover

This snapshot records repository evidence; it does not change requirements or mark an entire phase verified. Earlier phase-note HTTP results are historical evidence. Current validation is distinguished below, and the mandatory Phase 1 browser/content journey remains incomplete.

| Requirement | Current implementation status | Evidence and verification limits |
|---|---|---|
| SR-LRN-001 | VERIFIED for independent self-service profile creation | Existing learner service and schema; fresh two-user HTTP journey creates learner profiles without organisation context. Cross-learner/admin APIs are not implemented. Scoped creation-event reliability is verified below (RISK-015 resolved). |
| SR-LRN-002 | IMPLEMENTED; identity link and schema permissions VERIFIED within current scope | Separate Authentication User and Learner models/schemas with logical user reference; API script checks distinct IDs and the correct authenticated-user link. Subsequent CHG-009 verifies own-schema access and denies cross-schema access for all four active service principals; future domain lifecycle verification remains pending. |
| SR-LRN-003 | NOT_STARTED for membership-change acceptance | Organisation membership lifecycle is a Phase 6 requirement; cannot verify its effect before that implementation. |
| SR-LRN-004 | IN_PROGRESS | Preferred language exists on the profile; the separate learner-preferences capability is absent. |
| SR-CUR-001 | IN_PROGRESS | Subject/concept browsing works (historical tests and fresh HTTP browse); frameworks, levels, learning outcomes, and authoring/governance remain incomplete. |
| SR-CUR-002 | NOT_STARTED | No concept relationship/prerequisite implementation. Parent-child hierarchy alone does not satisfy this requirement. |
| SR-CUR-003 | IMPLEMENTED boundary only | Curriculum owns its schema and browse data; no AI writer exists. Approved-content governance and authority regression verification remain incomplete. |
| SR-LIB-001 | IN_PROGRESS | Published demo metadata is discoverable by concept and resource ID; general catalogue search and learner-facing UI are absent. |
| SR-LIB-002 | IN_PROGRESS | Concept mapping exists through logical external IDs; subject/topic/outcome mapping is absent. The retained manual demo mapping is a verification fixture, not an implemented authoring workflow. |
| SR-LIB-003 | NOT_STARTED | No ResourceFile/object-storage content delivery implementation. |
| SR-LIB-004 | IMPLEMENTED; API behavior VERIFIED | Self-service save/resume API and real Kafka-fed projection were verified with two learners. Actual resource reading and the required browser resume journey are still missing. |
| SR-LIB-005 | IMPLEMENTED; API behavior VERIFIED | Real HTTP/Kafka checks confirm create/list, owner removal, anonymous denial, and denied cross-learner removal with the bookmark retained. Required browser bookmarking remains incomplete. |
| SR-LIB-006 | NOT_STARTED | Highlight implementation absent. |
| SR-LIB-007 | NOT_STARTED | Private resource annotations absent; a bookmark note is not a full annotation capability. |
| SR-LIB-008 | IMPLEMENTED boundary only | ReaderService writes reading state/bookmarks in knowledge_schema and does not update mastery. Full architecture regression/evidence interpretation verification remains pending. |

Operational gaps and verification caveats: RISK-012 (current security findings, report-only lint, unobserved hosted CI). RISK-016 is resolved for four active database principals below. RISK-017 is resolved for the Authentication validation/malformed-body paths below; RISK-015 is resolved only for the tested LearnerCreated-to-Library integration. BLOCK-003's historical coordination failure is not present in the locally tested stack; do not infer a broker root-cause fix from successful reproduction checks.

### Phase 1 event reliability evidence — 2026-10-06

The following statuses apply only to LearnerCreated publication and Library projection, not
to every platform producer/consumer. Authentication's inherited integration is outside this increment.

| Requirement | Scoped status | Executed evidence and limits |
|---|---|---|
| SR-INT-002 | VERIFIED for this event contract | PostgreSQL contract tests and live Gateway creation verify stable business type, integer version 1 and required aggregate/correlation metadata; consumer rejects invalid metadata. |
| SR-INT-005 | VERIFIED for this projection | LearnerEventReliabilityTest exercises matching duplicate and concurrent delivery with one PostgreSQL projection; identity conflict preserves the existing row and is recovered to DLT. |
| SR-INT-006 | VERIFIED for Learner creation | PostgreSQL tests confirm joint profile/intent commit and rollback, rejected intent insert rollback, worker isolation, concurrent claim locking, retry identity and safe republication after acknowledgement/database rollback. |
| SR-INT-007 | VERIFIED for this listener | Actual Kafka listener retries a transient failure and succeeds; three total failed attempts trigger recovery. Pending outbox retries remain retained with capped delay. |
| SR-INT-008 | VERIFIED for scoped integration recovery | Actual Kafka tests confirm DLT payload/metadata and block source-offset commit on failed DLT publication, then recover when publication succeeds. Live unsupported-version fixture is retained on the explicitly provisioned DLT without projection mutation. |
| SR-INT-010 | VERIFIED for this version strategy | New integer version 1 and retained legacy string version 1.0 are accepted; unsupported new version is dead-lettered, then a corrected fixture replay succeeds. |
| SR-OBS-001 | VERIFIED for this asynchronous flow | HTTP metadata validation/thread cleanup tests pass; live outbox metadata retains the original correlation/traceparent. Jaeger trace 9fac50035bd4481d8b1cbc8b786cfcef includes Gateway, Learner and Library's Kafka receive span after the broker outage. This does not cover every platform flow. |

Full Maven verify: 16 Learner and 28 Library tests, zero failures/errors/skips. Final logs:
`learner-service/target/event-reliability-final-verify.log` and Library's corresponding file.
The live outage/duplicate/DLT/Jaeger and reader API regression script passed; normal authentication
configuration was restored and the stack is healthy. See CHG-007, RISK-015 and the Phase 1 note
for packaging-workaround limits. Subsequent CHG-008 resolves RISK-017, and CHG-009 below resolves
RISK-016 for the four tested active principals.

### Authentication validation/privacy evidence — 2026-10-06

| Requirement / documented rule | Scoped status | Executed evidence and limits |
|---|---|---|
| SR-SEC-001 | VERIFIED for this foundation-maintenance correction | Existing Authentication service retained; valid signup, OTP challenge, default 2FA configuration and anonymous denial regression checks pass. This does not verify every identity capability. |
| SR-API-003; API design §§32/34 | VERIFIED for request-body validation errors | Invalid signup fields return 400 VALIDATION_FAILED with field/code metadata; absent/malformed bodies return 400 INVALID_REQUEST_BODY. Error envelope/path/timestamp and an existing MDC correlation reference are preserved. |
| SRS NFR-014; security §9; QA §§118/121 | VERIFIED for these privacy paths | Captured logs/responses exclude submitted private fixture values with explicit Boot debug mode; deployment YAML guards Spring Web logging. Live Gateway/Authentication logs and the scoped Jaeger trace contain no tested private values. Other logging paths are not exhaustively audited. |
| SR-OBS-001 | VERIFIED for this validation request | Live trace e7736b7c477e427fa34f195252cb1e65 contains Gateway and Authentication; trace contents were inspected privately for the tested secret markers. |

Full Authentication `mvn -B -ntp verify`: 51 tests, zero failures/errors/skips; seven new checks
passed in a subsequent focused verify with debug explicitly enabled. Final lint: 3,067 inherited
warnings, zero in the changed handler. Logs are in Authentication's ignored
`target/auth-validation-final-verify.log`, `target/auth-validation-focused-verify.log`, and
`target/auth-validation-runtime-verification.log`. The repeatable local script is
`scripts/verification/authentication-validation-privacy.ps1`. RISK-017 / ISSUE-001 are resolved
for this bounded correction; subsequent CHG-009 resolves RISK-016 within the scope below.
RISK-012 remains open and Phase 1 remains IN_PROGRESS.

### Database principal isolation evidence — 2026-10-06

| Requirement | Scoped status | Executed evidence and limits |
|---|---|---|
| SR-DATA-001 | VERIFIED for four active database principals | Actual service credentials authenticate over TCP; own-schema CRUD/DDL succeeds and all other owned-schema read/write/DDL is denied with 42501. Database CREATE, PUBLIC access, administrator/cross-service role switching and elevated authority are denied. Actual Flyway migrations run under the documented startup sequence; future service/production provisioning is outside scope. |
| SR-DATA-002 | VERIFIED for present schema references | Catalog cross-schema FK count is zero; external domain references remain logical IDs. This does not verify future domains or every logical reference's lifecycle. |
| SR-DATA-004 | VERIFIED for current PostgreSQL ownership boundary | Four active schemas/tables/sequences have the documented service role owner. Guarded transactional adoption preserved every one of 21 original table row counts, existing sequence positions and Flyway history. No whole-platform authoritative-record completeness claim. |
| SR-LRN-002 | VERIFIED for retained identity separation regression | Separate Authentication and Learner principals/schema ownership plus the actual two-user API journey preserve distinct user/learner IDs and authenticated-user linkage. No organisation membership dependency introduced. |
| SR-OBS-001 | VERIFIED for post-provisioning regression flows | Live Authentication trace b273fbc317d34c02b31ad487171bb7df and Learner/Kafka/Library trace ddc8aab1cdda463097692d6233874f9f passed after adoption. Normal 2FA configuration restored after the existing event script. |

Full four-service Maven verify: Authentication 58 / Learner 16 / Curriculum 5 / Library 28
(107 tests), zero failures/errors/skips; focused Authentication 14 checks passed after lint cleanup.
Six DatabaseIsolationProvisioningTest cases use real PostgreSQL 16 and all four real migration sets
for fresh/retained adoption, permissions, safe credentials, repeatability and guarded failure cases.
Live `scripts/verification/database-schema-isolation.ps1`, Authentication privacy and event/reader
scripts passed against rebuilt images; all four applications are healthy on restricted credentials.
Evidence logs and startup/packaging limits are in the active Phase 1 note, CHG-009 and database
runbook. Final lint remains report-only. Fresh Grype scans of each final image report 17 Critical
findings, initially reviewed under RISK-012 and unresolved. No clean security/release/Phase 1 exit,
future-service isolation or production secret-management verification claim.

### Existing Java maintenance regression evidence — 2026-10-07 (CHG-010)

This scoped evidence follows the approved security/QA maintenance work; it does not change
requirements, create a new service or verify the Phase 1 content/browser journey.

| Requirement | Scoped status | Executed evidence and limits |
|---|---|---|
| SR-INF-001–003; SR-SEC-001 | VERIFIED for existing-foundation upgrade regressions | Reused Gateway/Discovery/Authentication remain in place. All six final Maven verifications passed 152 tests. Gateway deployment binding preserves explicit routes, disabled discovery routes and GET retries. Actual signup, normal OTP without token issuance, authenticated API routing and anonymous denial passed; no full identity lifecycle/commercial access claim. |
| SR-API-003; SRS NFR-014 | VERIFIED for Authentication validation/header/privacy regressions | Live safe 400 responses and 201/200/401 behavior, no-store/no-cache and frame denial, private-value exclusion from logs/traces passed. Seven Authentication HTTP tests include the existing debug guard. Not an exhaustive privacy or security audit. |
| SR-DATA-001/004 | VERIFIED for four-principal upgrade regression | Actual new migration/permission startup jobs exited zero on retained data, all 21 pre-upgrade row counts including Flyway history matched before new fixtures, and authenticated own-schema operations/cross-schema denial passed. Future services and production provisioning remain outside scope. |
| SR-INT-002/005/006/007/008/010 | VERIFIED for existing Learner-to-Library upgrade regression | Full live broker-outage profile/outbox commit and retry, publication recovery, duplicate-safe projection/zero lag, byte-identical version-2 DLT fixture and no invalid projection passed, alongside the existing real PostgreSQL/embedded-Kafka tests. Existing event envelope/topic/version/legacy strategy retained. |
| SR-LIB-004/005 | API regression VERIFIED; full reader remains incomplete | Two-learner save/resume and bookmark ownership checks passed after the dependency upgrade. Actual content delivery and Next.js/Chromium journeys remain absent. |
| SR-OBS-001 | VERIFIED for these upgrade regression flows | Final Netty-patched Gateway: post-cleanup Authentication trace 271f4067f2c04ede9ee66c58fcad99cc and creation/Kafka-fed Library trace 7bc6eb9f607542bca57d3f2abb8b8bb9 passed. Normal 2FA restored, override removed, all eight healthchecked services healthy and Jaeger running. Not all future flows. |

Final runtime JAR checksums match the verified local artifacts, non-root users and pinned OpenSSL
packages were checked. Initial artifact/probe failures and corrections are documented in the
active phase note; RISK-018 remains open for the unknown local integrity/scanner-coverage cause.
Gateway's coherent Netty 4.1.137.Final patch passed a subsequent clean 39-test verify, recursive
archive CRC, all 17 module versions, image/deployed checksums and full live outage/DLT/reader
regressions. Final traces: Authentication 271f4067f2c04ede9ee66c58fcad99cc and creation/Kafka-fed
Library 7bc6eb9f607542bca57d3f2abb8b8bb9. Post-cleanup normal OTP/header/privacy passed again.
Final Grype: four database-service images each 79 matches/1 Critical (previously 244/17),
Discovery 76/1, Gateway 76/0 with no Netty matches. All expected targets, valid databases and Java
findings were checked; an initial incomplete Library scan is excluded from those results.
RISK-012 remains open for MVC/other findings, report-only lint, scanner enforcement and unobserved
hosted CI. CHG-010 is VERIFIED for its bounded scope; Phase 1 remains IN_PROGRESS. No phase transition.

### Jackson/JDBC maintenance regression evidence — 2026-10-07 (CHG-011)

This increment updates existing Jackson/JDBC dependencies and adds three Library MVC binding
regressions. It does not introduce a capability, service, schema, topic or architecture decision.

| Requirement | Scoped status | Executed evidence and limits |
|---|---|---|
| SR-INF-001–003; SR-SEC-001 | Existing-foundation regression VERIFIED | Six clean Maven verifications passed 155 tests, zero failures/errors/skips. Reused foundation services, routing, normal OTP without token issuance and anonymous denial passed. No full identity-lifecycle claim. |
| SR-API-003; SRS NFR-014 | Tested Authentication validation/header/privacy regression VERIFIED | Live safe 400/201/200/401 behavior, cache/frame headers and private-value exclusion from logs/traces passed. Library malformed-body/privacy behavior is a separate unverified follow-up, RISK-019. |
| SR-DATA-001/004 | Existing four-principal regression VERIFIED | All 21 retained table counts, including Flyway history, matched after startup before new fixtures. Live own-schema operations and cross-schema/role-escalation denial passed. Migration jobs were not rerun by this increment; no new schema or production-provisioning claim. |
| SR-INT-002/005/006/007/008/010 | Existing Learner-to-Library regression VERIFIED | Full broker-outage profile/outbox commit, retry/recovery, duplicate-safe projection/zero lag, byte-identical unsupported-version DLT and no invalid projection passed. Existing PostgreSQL/embedded-Kafka tests passed within the Maven suite. |
| SR-LIB-004/005 | API regression VERIFIED; full reader incomplete | Numeric/quoted decimal binding preserves precision and authenticated identity; omitted percentage remains an optional update. Actual two-learner reader-state/bookmark ownership checks passed. Standalone binding tests do not independently verify the security filter chain. Content delivery and Next.js/Chromium journeys remain incomplete. |
| SR-OBS-001 | Tested upgrade flows VERIFIED | Gateway/Learner/Kafka-fed Library trace 4647b3226c2a43f4a075c42edbb36e18 and final normal Authentication/privacy trace ef1c7135b7e14842928e6f3d1bab8f85 passed. Temporary override/file removed; eight healthchecked services healthy and Jaeger running. |

Packaged archive CRC/version inventories and image/deployed JAR checksums passed for all six
services. Jackson annotations remain 2.21 as selected by vendor BOM 2.21.7. JDBC advisory TLS/
certificate conditions were not reproduced locally. Runtime-stage packaging was uncached and
uncompressed; normal cached multi-stage build repair is not claimed. Checkstyle remains
report-only (3067/823/58/202/206/376 for Authentication/Gateway/Discovery/Learner/Curriculum/Library).
All six final image scans passed after preserving the failed checksum evidence, refreshing once
and rerunning remaining scans sequentially. Grype 0.119.0 / valid DB built 2026-10-07T06:31:48Z:
four database-service images 67 matches/1 Critical, Discovery 65/1, Gateway 65/0; no Jackson/JDBC
findings remain. Expected image repository digests/all rootfs layers, default hash/age validation
and Java coverage passed. CHG-011 is VERIFIED for this bounded scope; RISK-012/018/019 remain open.
No clean scan/lint, hosted CI, release or whole-phase claim; Phase 1 remains IN_PROGRESS.

### Library request-body/privacy evidence — 2026-10-08 (CHG-012)

| Requirement | Scoped status | Executed evidence and limits |
|---|---|---|
| SR-API-003; SRS NFR-014 | Tested Library body/error and MVC privacy paths VERIFIED | Seven actual MVC/security tests under Boot debug import production logging configuration. Six failed before correction; all passed afterward. Live Gateway/backend malformed JSON, invalid decimal, missing reader body and malformed bookmark input return safe 400 envelopes/headers. Private canaries are absent from logs and Jaeger with actual DEBUG=true. Generic/business exceptions remain outside scope. |
| SR-LIB-004/005; SR-SEC-001 | Existing authenticated API regression VERIFIED | Anonymous malformed requests remain 401; rejected input leaves reader/bookmark data unchanged. Valid private position/decimal save/resume and two-learner ownership passed. No content reader or browser-completion claim. |
| SR-INT-002/005/006/007/008/010 | Existing integration regression VERIFIED | Full Library suite includes PostgreSQL/embedded Kafka. Live publication, duplicate projection/zero lag, byte-identical DLT and no invalid projection passed. No new contract or broker-outage rerun. |
| SR-OBS-001 | Tested request/event flows VERIFIED | Gateway/Library privacy trace aa356308a00f4f0bbf66870ad5919908 includes at least 26 server spans and no private canary. Creation/Kafka-fed Library trace 76820a9dc7504bdba72c933f590bdf55 passed. Final normal Authentication OTP/privacy trace b6387b2eb19d4c15b106cba764726ce8 passed after cleanup. |

Full Library verification: 38 tests, zero failures/errors/skips. Final focused packaging: seven
tests; Checkstyle remains 376 inherited report-only warnings. CRC and image/deployed JAR identity
passed. Fresh Library Grype: 67 findings (1 Critical/14 High), valid DB/hash/age and Java coverage,
matching image repository digest/layers. RISK-019 resolved only for these paths; RISK-012/018
remain open. Normal configurations restored, temporary overrides removed, services healthy.
CHG-012 is VERIFIED for its bounded scope; Phase 1 remains IN_PROGRESS.

### Current Phase 1 closure - CHG-013 (verified 2026-10-08; reconciled 2026-10-09)

This current status supersedes the incomplete Phase 1 statements in the dated evidence above.
Roadmap sections 23-38 are VERIFIED for the local independent learner reading slice. Evidence:
`docs/project-management/07-phase-01-readiness-checklist.md` and the Phase 1 phase note.

| Requirement | Current scoped status | Implementation and executed verification |
|---|---|---|
| SR-LRN-001/002/004 | IMPLEMENTED and VERIFIED for independent profile/preferences | Separate learner ID, ACTIVE initial status, self-service profile and allowed preferences; 17 Learner tests and real OTP/profile browser journeys without organisation membership. |
| SR-LRN-003 | Phase 6 membership continuity remains NOT_IMPLEMENTED | Its individual requirement explicitly schedules Phase 6; the Phase 1 summary range does not require introducing Organisation now. |
| SR-CUR-001/002/003 | IMPLEMENTED and VERIFIED for initial curated catalogue | Framework/level/subject/topic/concept/outcome/relationship model, publication filtering and logical mappings; six Curriculum tests and browser framework/concept/outcome discovery. Full authoring/governance remains beyond the initial roadmap slice. |
| SR-LIB-001/002 | IMPLEMENTED and VERIFIED | Published search by text/type/author and logical subject/topic/concept/outcome mappings, books/editions metadata; integration tests and browser discovery/filter checks. |
| SR-LIB-003 | IMPLEMENTED and VERIFIED for UTF-8 text content | Private S3-backed published content, version/checksum metadata, real pinned-provider repeated upload/read test and browser reading. Additional reader formats are future extensions per roadmap section 34. |
| SR-LIB-004/005/006/007 | IMPLEMENTED and VERIFIED | Position, bookmarks, versioned highlights and private annotation CRUD; actual owner isolation, fresh OTP sign-in and resume in desktop/mobile Chromium. Library full 41-test run plus four focused final tests (three overlap). |
| SR-LIB-008 | VERIFIED for implemented reader | Reading updates personal reader state, never mastery or official assessment results; authority boundaries preserved. |
| SR-SEC-001; SR-API-003 | VERIFIED for tested self-service paths | Backend ownership, two-account denial, anonymous 401, browser origin checks, HttpOnly cookies, stripped token responses and safe invalid-body behavior. Not a whole-platform security certification. |
| SR-DATA-001/004 | VERIFIED for four active service principals | Real migrations, six provisioning tests, retained-stack own-schema operations/cross-schema denial and zero cross-schema foreign keys. Learning provisioning is separate Phase 2 work. |
| SR-INT-002/005/006/007/008/010 | VERIFIED for recorded Learner-to-Library scope | Existing outage/duplicate/DLT evidence retained; private LearnerUpdated outbox regression passed, no preference values in payload. No newly claimed outage rerun. |
| SR-OBS-001 | VERIFIED for browser reader flow | Gateway/Library Jaeger traces 48f0437504c3245bd07139e77b24b9bd and 1fb3403995ad731443fe6258ed9c1e13 checked by browser tests. |
| SR-LNG-001 | VERIFIED for independent goals (CHG-015) | Restricted PostgreSQL/backend checks, actual OTP desktop/mobile save/list/resume, two-learner isolation and HTTP/Kafka Jaeger traces passed; see Phase 2 note. |
| SR-LNG-002/003; FR-074/075/076 | VERIFIED for independent READING/GUIDED_LEARNING activity and session lifecycle (CHG-016) | Actual owner-scoped create/start/complete/resume, concurrent idempotency, atomic outbox rollback, Kafka delivery/trace headers, desktop/mobile OTP and privacy tests passed. Other activity types follow their specific workflows; time/completion do not imply mastery. |
| SR-LNG-004/005/010 | NOT_IMPLEMENTED; later relationship/group scope | Organisation/coach assignment awaits documented relationship checks; study groups may follow in Phase 6 per roadmap section 40. |
| SR-LNG-006/007/008/009/011; FR-077-080/107/109 | VERIFIED for independent Phase 2 scope (CHG-017) | 45 passing backend tests, 16 desktop/mobile browser cases, actual Practice/Revision Kafka facts and HTTP/header traces, preserved V4 migration, five-principal isolation and refreshed-image review. Numeric practice and explicit revision; no official result or mastery. See Phase 2 readiness checklist. |

Frontend ESLint, typecheck, production build and four desktop/mobile Chromium tests passed.
Real Authentication OTP was consumed by a synthetic-account test-only Kafka receiver; actual
email delivery was not verified. Reviewed Grype findings, report-only inherited Java lint and
unobserved hosted CI remain under RISK-012/018/020. No production-readiness claim is made.

### Phase 2 independent goal backend - CHG-014 (2026-10-09)

SR-LNG-001 is IMPLEMENTED in the Learning backend with isolated verification passed: own-schema
goal migration and POST/GET API, authenticated ownership derived from the local learner projection,
strict input, bounded listing and safe retry/error responses. Fifteen tests passed (eight actual
PostgreSQL/HTTP and seven event contract); enforced Checkstyle has zero violations. The scenario
requires no organisation, preserving the independence invariant; it does not implement activities
under SR-LNG-003. No live Learning provisioning, Gateway/frontend integration, real OTP/browser
goal journey, Learning Kafka recovery or Jaeger flow is claimed. Complete that integration before
marking the full goal slice VERIFIED. SR-LNG-002 through 011 remain unimplemented in this increment.

### Phase 3 assessment authoring and learner attempt — 2026-10-21 (CHG-018/020/021/022)

This is the first evidence entry for SR-ASM. Detailed evidence lives in
`docs/project-management/05-change-register.md` (CHG-018/020/021/022) and the Phase 3 note; ADR
0003 records the attempt-access policy decision. This snapshot summarises current status only.

| Requirement | Current scoped status | Implementation and executed verification |
|---|---|---|
| SR-ASM-001 | IMPLEMENTED and VERIFIED for private authoring | Question create/list (CHG-018), Question Bank grouping (CHG-020) and Assessment create/assemble/publish (CHG-021) are all permission-gated to the author via `ASSESSMENT:CREATE`; live-verified through the Gateway. |
| SR-ASM-002 | Simplified; partially implemented | Only DRAFT/PUBLISHED are implemented on the Assessment entity, per the SRS's own "exact states may be refined" allowance. The SRS's potential OPEN/CLOSED/ARCHIVED states are NOT implemented — do not confuse them with the unrelated `AttemptAccessPolicy.OPEN` value from ADR 0003, which governs who may attempt a published assessment, not a time-windowed assessment-level state. |
| SR-ASM-003 | IMPLEMENTED and VERIFIED for the OPEN/NUMERIC case | Learners create an attempt, submit responses and receive an automatic result (CHG-022); live-verified end-to-end through the Gateway with a brand-new independent-learner account holding no `ASSESSMENT:CREATE` authority and no organisation membership. |
| SR-ASM-004 | IMPLEMENTED and VERIFIED through a real browser (CHG-024, 2026-10-22); interruption case later verified 2026-12-18 | Autosave (upsert-latest-answer-per-item) exercised end-to-end via `/assessments/[id]` and `tests/phase-03-assessment.spec.ts` on desktop and mobile Chromium. The later CHG-080 interruption case passed desktop/mobile in the isolated stack; see current completion programme row. |
| SR-ASM-005 | IMPLEMENTED for automatic NUMERIC marking only | `submit()` deterministically grades the only currently supported question type. Human and AI-assisted marking are not implemented; no manually-graded question type exists yet for a pending-marking state to apply to. |
| SR-ASM-006 | IMPLEMENTED boundary only | Results are computed and stored exclusively inside Learning's assessment module (`assessment_attempts.score`); no other module writes or derives official results. Learner Progress now consumes `AssessmentMarked` as evidence (CHG-026) but does not yet interpret or re-derive a result, so the full invariant is not yet exercised against a second authoritative source. |
| SR-ASM-007 | IMPLEMENTED and VERIFIED (CHG-023, 2026-10-22) | `AssessmentPublished`/`SubmissionStarted`/`SubmissionCompleted`/`AssessmentMarked`/`ResultPublished` publish through the existing Learning transactional outbox; confirmed live on the real `education.learning.events` Kafka topic with no answer-key content in any payload. No external consumer exists for these facts yet — publication is verified, not downstream consumption. |
| SR-ASM-008 | NOT_STARTED | No AI assistance policy field or AI integration exists on Assessment; out of scope for this slice. |

**Update 2026-10-22 (CHG-024):** a learner-facing frontend and Playwright journey now exists for
the OPEN/NUMERIC/auto-marked attempt flow — `/assessments`, `/assessments/[id]`, and
`tests/phase-03-assessment.spec.ts` (20/20 full-suite pass, desktop + mobile Chromium). No
authoring UI exists or is currently planned; authoring remains API-only by design, not a gap.
`AttemptAccessPolicy` values `ASSIGNMENT_REQUIRED`/`ORGANISATION_SCOPED`/`COACHING_SCOPED` remain
reserved names only, with no code path — they must not be read as implemented capability.

### Phase 4 Learning Evidence capture — 2026-10-22 (CHG-026)

This is the first evidence entry for SR-PRG. Full detail is in the change register (CHG-026) and
`docs/project-management/02-phase-notes/phase-04-learner-progress.md`.

| Requirement | Current scoped status | Implementation and executed verification |
|---|---|---|
| SR-PRG-001 | IMPLEMENTED and VERIFIED for Practice/Assessment/Revision | `LearningEvidenceConsumer` recognises `PracticeCompleted`/`AssessmentMarked`/`RevisionCompleted`; live-verified with a real practice completion consumed end-to-end. Learner Explanation, Teacher Observation, Coach Feedback and Laboratory sources do not exist yet — not applicable until those capabilities exist. |
| SR-PRG-002 | IMPLEMENTED boundary only | `evidence_type`, `source_event_id`, `source_aggregate_id` and `occurred_at` are all preserved per row. There is no explicit `source_service` column — every current row's producer is always `learning-service` (the consumer rejects any other producer), so this is implicit rather than a stored, extensible field; revisit if a second producer of evidence is ever added. |
| SR-PRG-003 | Trivially satisfied; not yet meaningfully exercised | No interpretation exists yet to risk rewriting evidence — the invariant holds because there is nothing on the other side of it yet, not because it has been tested under real interpretation logic. |
| SR-PRG-004 | IMPLEMENTED and VERIFIED (CHG-027, 2026-10-23) | `ConceptProgressModel` (deterministic, explainable, versioned per roadmap §61 — not an ML model) recomputed from full evidence history; `GET /api/v1/progress/concepts[/{id}]`. Live-verified: a real second practice attempt moved a real concept from SECURE to DEVELOPING at the exact documented 50% boundary. |
| SR-PRG-005 | Substantively covered by SR-PRG-004, not a separate capability | A `NEEDS_REVIEW` concept *is* the contextual gap; no separate table or label exists, and the status is recomputed from evidence every time, so it is structurally never a permanent label. |
| SR-PRG-006 | Substantively covered by SR-PRG-004, not a separate capability | A `SECURE` concept *is* the demonstrated strength, for the same reason as SR-PRG-005. |
| SR-PRG-007 | IMPLEMENTED and VERIFIED (CHG-028, 2026-10-23) | `RecommendationService` returns `NEEDS_REVIEW` concepts from Concept Progress directly, as a logical `conceptId` + suggested-action pointer (`PRACTICE`/`REVISION`), never a resolved resource link (AGENTS.md §28-29 — no synchronous cross-service call into Knowledge/Learning). `GET /api/v1/progress/recommendations`. Live-verified: a real third practice attempt (all wrong) moved a real concept's aggregate to NEEDS_REVIEW, and it then correctly appeared in the recommendations response through the Gateway. Resource/Prerequisite/Assessment/Experiment/Educator-Intervention recommendation types remain unimplemented. |
| SR-PRG-008 | IMPLEMENTED boundary only | The explanatory *data* exists (`evidenceCount`/`correctTotal`/`possibleTotal`/`modelVersion` are all returned alongside the status) — a learner or caller can verify the classification themselves. No narrative "why" prose or UI exists yet. |
| SR-PRG-009 | IMPLEMENTED and VERIFIED (CHG-029, 2026-10-23) | New `concept_progress_history` table; `ConceptProgressService.recompute` inserts a history row only when status actually transitions (never on every recompute). `GET /api/v1/progress/concepts/{id}/history` returns entries most-recent-first, each a snapshot of the evidence that caused that specific transition. Live-verified: three real practice attempts drove three real transitions (SECURE→DEVELOPING→NEEDS_REVIEW), all three correctly returned through the Gateway. A live-verification pass caught and fixed a real defect: the first implementation 404'd whenever the history table (not the progress itself) was empty — fixed to check existence via the current `concept_progress` row instead. |

### Phase 4 Progress UI — 2026-10-23 (CHG-030)

Roadmap §62 (Concept Progress, Evidence, Areas to Revisit, Recommendations) and §63 (Progress
Transparency — "why is this concept marked Needs Review?" with supporting evidence) are now
IMPLEMENTED and VERIFIED. `frontend/src/features/learner/Progress.tsx` (`ProgressOverview` at
`/progress`, `ConceptProgressDetail` at `/progress/[id]`) presents the existing
learner-progress-service API — no new backend capability was introduced. "Areas to Revisit" and
"Recommendations" are both rendered from existing data (the Concept Progress list filtered to
`NEEDS_REVIEW`, and the Recommendations endpoint respectively) — the same documented
simplification as CHG-027/028, not a new orphan capability. Progress Transparency is answered by
the detail page's explainable breakdown plus the CHG-029 History list.

Verified by `npm run typecheck`/`lint`/`build` (clean; an unrelated pre-existing Next.js
security-advisory nudge surfaced during build — RISK-021, not a defect in this work) and a new
desktop+mobile Chromium Playwright journey (`tests/phase-04-progress.spec.ts`) driving three real
practice attempts through the actual UI to produce all three status transitions, then exercising
every UI section, cross-learner isolation, and sign-out/sign-in persistence (4/4 passing). The
full existing Playwright suite (12/12, Phases 1-4) was rerun once on chromium since the shared
proxy route file changed — no regression.

This closes every item on Phase 4's originally-scoped list — Evidence, Concept Progress, Learning
Gaps/Strengths, Recommendation, Progress History, Progress UI, Progress Transparency — implemented
and live-verified end-to-end for an independent learner. Roadmap §65's Phase 4 exit criteria
(discover/learn/practise/assess/collect evidence/interpret progress/recommend next action) are
fully met. Phase 4 is VERIFIED and CLOSED.

### Phase 5 opened — 2026-10-23 (CHG-031)

SR-AI-001 through SR-AI-012 are **NOT_STARTED**; no `ai-service` code exists yet. Two
prerequisite architectural decisions were made (ADR 0004: OpenAI behind a provider-neutral
adapter; ADR 0005: PostgreSQL + pgvector in a new `ai_schema`), and a sequencing blocker was
found and recorded rather than routed around: the documented event-driven RAG indexing trigger
(`ResourcePublished`/`ConceptPublished` → Kafka) has no production source, since Knowledge
Service has no authoring/publish API yet — see
`docs/project-management/02-phase-notes/phase-05-ai-rag.md` for the three sequencing options
under consideration. Per AGENTS.md §57/§76, this status reflects decisions and findings only,
not implementation.

### Phase 5 blocker resolved — 2026-10-23 (CHG-032)

The project owner directed the minimal real fix: a genuine Knowledge Service publication
workflow, not a synchronous pull and not the dev-only seeder. **SR-CUR-001** and **SR-LIB-002**
move from IN_PROGRESS to **IMPLEMENTED and VERIFIED for a minimal DRAFT → PUBLISHED authoring
lifecycle** — `POST /api/v1/curriculum/concepts` (create), `PATCH .../concepts/{id}` (edit while
DRAFT), `POST .../concepts/{id}/publish` (DRAFT → PUBLISHED, writes `ConceptPublished` through
the transactional outbox); the parallel `POST/PATCH/POST .../library/resources[...]` surface for
Resources, including an optional Curriculum concept mapping captured at creation and carried
into `ResourcePublished`'s `conceptIds`. Both gated by a new authority each
(`CURRICULUM:CREATE`/`LIBRARY:CREATE`), granted through the Authentication admin API exactly like
`ASSESSMENT:CREATE` was for CHG-018 — no new identity/authorization mechanism. General curriculum
authoring (frameworks, levels, learning outcomes, prerequisite relationships, full governance)
remains out of scope by design — this is deliberately the smallest real capability that removes
the architectural gap, not a CMS.

**Verified:** 57/57 knowledge-service tests (6 new), report-only Checkstyle unchanged in
severity. **Live end-to-end** against the real deployed stack: a real `CURRICULUM:CREATE`/
`LIBRARY:CREATE` role was provisioned through the Authentication admin API (mirroring CHG-018's
established pattern) and granted to a fresh test author; a real concept and a real resource were
each created, edited while DRAFT, confirmed invisible on the public read surface, published, and
confirmed visible afterward; double-publish and edit-after-publish both correctly returned 409;
the resulting `ConceptPublished`/`ResourcePublished` outbox rows were confirmed `PUBLISHED` and
their exact envelopes were independently read back off the real `education.knowledge.events`
Kafka topic. The dev-only demo seeder was not touched and was confirmed to write nothing to the
outbox.

This removes the blocker CHG-031 recorded. Phase 5 may now proceed automatically to the RAG
indexing pipeline (`ai-service`'s Kafka consumer for `education.knowledge.events`) per AGENTS.md
§100 and the project owner's explicit instruction to continue once this path was verified.

### Phase 5 ai-service foundation — 2026-10-23 (CHG-033)

SR-AI-001 through SR-AI-012 remain **NOT_STARTED** at this point — this slice is infrastructure
only, the platform's first non-JVM service: health, independent JWT validation, Eureka
registration, OpenTelemetry export, and one authenticated diagnostic route (`GET
/api/v1/ai/status`, reports only whether generation is configured, never the key). No RAG,
retrieval, model adapter, or pgvector schema exists yet, so no SR-AI requirement is implemented
by this slice — it exists solely to prove the service can run, authenticate, register, and be
reached through the Gateway before any AI-specific capability is built on top of it.

Verified by 9/9 pytest tests (run inside a disposable container, since this host has no Python)
and live end-to-end against the real deployed stack: confirmed real Eureka registration
(`status: "UP"`) and a real Gateway round trip (401 unauthenticated; correct diagnostic body for
a real token, with `generationConfigured: false` confirming ADR 0004's graceful-degradation
behaviour with no `OPENAI_API_KEY` set).

### Phase 5 RAG indexing, OpenAI adapter, Explain — 2026-10-23 (CHG-034)

| Requirement | Current implementation status | Evidence and verification limits |
|---|---|---|
| SR-AI-001 | IMPLEMENTED and VERIFIED | `POST /api/v1/ai/explain` matches this requirement's own documented API exactly. Extended (CHG-035) with `mode` support (`SIMPLIFY`/`EXAMPLE`, unrecognised values falling back to `EXPLAIN`) and "Ask About Resource" (the same endpoint scoped by the already-accepted `resourceId` instead of `conceptId`). Live-verified through the real Gateway and real "Ask AI to explain" panels on both the Concept page and the Reader page, including mode switching (Playwright, desktop + mobile). |
| SR-AI-002 | IMPLEMENTED and VERIFIED (CHG-036) | `POST /api/v1/ai/hint` with server-tracked per-interactionId progression (ACTIVE/COMPLETED/EXPIRED, configured maximum, no client-supplied level, owner-only access). Verified by 11 integration tests, route tests, and live Gateway/Playwright checks including cross-learner denial. Hint wording from a real model is unverified (no key; RISK-022). "Where the learning/assessment context permits" is not yet enforced: no practice/assessment integration decides when hints are allowed, and `attemptId` is stored but not acted on. |
| SR-AI-003 | IMPLEMENTED and VERIFIED (CHG-038) | `POST /api/v1/ai/guided-reasoning`: stateless, one grounded guiding step per call, final answer and grading forbidden in the prompt, attempt delimited as untrusted and never stored. Real-model quality unverified (RISK-022). |
| SR-AI-004 | IMPLEMENTED and VERIFIED | The exact documented architecture (Approved Source → Indexing → Retrieval → Prompt → Model) is what `app/indexing.py`/`app/retrieval.py`/`app/explain.py` implement. No approved source retrieved → no model call at all (honest `INSUFFICIENT_CONTEXT`), never an ungrounded guess. |
| SR-AI-005 | IMPLEMENTED and VERIFIED | `chunks` carries `source_type`/`source_id`/`source_version`/`concept_id`/`resource_id`/`title`/`access_classification`/`embedding_model`/`embedding_version` — the full provenance set `docs/platform/11-ai-rag-architecture.md` §14 names. `source_version` is carried through from the publish event but is always `1` today (CHG-032 does not yet support republish-with-version-bump). |
| SR-AI-006 | IMPLEMENTED boundary only | Retrieval filters to `access_classification IN ('PUBLIC', 'AUTHENTICATED')` and only `EMBEDDED` rows; every indexed row already came from a genuine publish event, so no unpublished/draft content is ever reachable. The requirement's own named critical test ("Restricted Teacher Source removed by access filter") cannot yet be exercised — no teacher-only or organisation-scoped content classification exists anywhere on the platform yet (Phase 6 territory); nothing has been assumed equivalent. |
| SR-AI-007 | IMPLEMENTED boundary only | Explain sends only the learner's question plus retrieved chunk content plus an optional `conceptId`/`resourceId` scope — never a learner profile, history, or any other context. Not exercised as a dedicated minimisation test beyond this by-construction scope. |
| SR-AI-008 | IMPLEMENTED and VERIFIED (CHG-037), evidence event deferred | `POST /api/v1/ai/analyse-explanation`, grounded, strict output, learner text separate and unstored; no Kafka evidence publication yet. |
| SR-AI-009 | Trivially satisfied; not yet meaningfully exercised | `ai-service` has no code path that writes to `learner_progress_schema` or calls Learner Progress at all — the invariant holds because there is nothing on the other side of it yet, same reasoning already recorded for SR-PRG-003. |
| SR-AI-010 | IMPLEMENTED for temporary drafts (CHG-039); governance/promotion NOT built | `POST /api/v1/ai/generate-practice`: grounded, labelled AI_GENERATED_DRAFT, strict parsing, no answer key, not stored or marked. §54-55 promotion into the Assessment question bank (review/approve/publish) is deliberately not built. Real-model quality unverified (RISK-022). |
| SR-AI-011 | IMPLEMENTED and VERIFIED | `app/providers/base.py`'s `ModelProvider` ABC plus `OpenAIProvider` is exactly the documented `Application → Model Adapter → Provider` architecture. `test_providers.py` proves the adapter never returns an SDK-specific type; `default_provider()` makes the provider itself swappable without touching `indexing`/`retrieval`/`explain`. |
| SR-AI-012 | IMPLEMENTED and VERIFIED | `ai-service` is a separate deployment with no other service calling into it synchronously, so its unavailability cannot affect Library/Learning/Practice/Assessment/Progress by construction. Within its own routes, every failure mode (no key, retrieval failure, generation failure, Kafka/DB unavailability at startup) degrades to a clear response rather than crashing — live-verified with no `OPENAI_API_KEY` configured. |

**What remains genuinely unverified:** an actual outbound call to the real OpenAI API (embeddings
or chat completion) — no key is configured in this environment, correctly, per ADR 0004; none
was fabricated or requested out of scope. `OpenAIProvider` is unit-tested against a mocked SDK
client; every consumer of a provider is integration-tested against a real, deterministic fake
exercising the identical code paths a real provider would use. No learner-facing Playwright
journey existed for AI before this slice; `tests/phase-05-explain.spec.ts` is the first one, and
it necessarily exercises the degraded path live, since that is this environment's honest current
behaviour.

### Phase 5 Explain modes and Ask About Resource — 2026-10-23 (CHG-035)

SR-AI-001's row above already reflects this slice's addition: `mode` support
(`SIMPLIFY`/`EXAMPLE`, unrecognised values falling back to `EXPLAIN`) and "Ask About Resource"
(the same `/api/v1/ai/explain` endpoint scoped by `resourceId`, which the endpoint had already
accepted since CHG-034 — no new backend capability for that half of this slice, only a
previously-missing frontend surface). No other SR-AI requirement's status changes: Hint
(SR-AI-002) and Guided Reasoning (SR-AI-003) remain NOT_STARTED — Hint is deliberately deferred
since it requires a genuinely different staged/multi-turn interaction model, not the
single-request/response reuse this slice covers.

Verified by 50/50 ai-service pytest tests (4 new) and live end-to-end against the real
redeployed stack: `mode: "SIMPLIFY"`, `"EXAMPLE"`, and an unrecognised `"BOGUS"` value each
correctly echoed through the real Gateway in the honest degraded response. Playwright (desktop +
mobile Chromium) added two new tests to `tests/phase-05-explain.spec.ts`: mode switching in the
real browser UI, and a real `/reader/{resourceId}` page confirming the panel renders there,
scoped by `resourceId` with no `conceptId` in the outgoing request. 8/8 passing.

### Phase 5 Hint mode, 2026-10-26 (CHG-036)

SR-AI-002's row above is updated. The design was owner-directed: progression is keyed by a
server-issued interactionId (one learner, one question), never by learner+concept. SR-AI-003
(Guided Reasoning) remains NOT_STARTED. Verified by ai-service 65/65, live Gateway checks and
Playwright 12/12 desktop+mobile for the Explain/Hint spec.

### Phase 5 Learner Explanation Analysis, 2026-10-26 (CHG-037)

SR-AI-008: IMPLEMENTED and VERIFIED for the analysis capability (endpoint, grounding, strict
output, separation of learner text from AI interpretation, no storage). NOT implemented: the
optional `LearnerExplanationAnalysed` evidence event (§51) and any Learner Progress consumption;
real-model quality unverified (no key; RISK-022). SR-AI-009 still holds (no progress writes).

### Phase 6 slice 1: Coaching relationships, 2026-10-26 (CHG-040)

| Requirement | Current implementation status | Evidence and limits |
|---|---|---|
| SR-ORG-005 | IMPLEMENTED and VERIFIED for establishing a relationship | A tutor with no organisation proposes; only the learner can activate (security test: tutor self-activation 403, stranger 404). Playwright desktop+mobile, 12 integration tests. Activation policy is an owner-confirmation item (CHG-040). |
| SR-ORG-006 | PARTIAL: subject scope is mandatory and stored; NOT enforced anywhere | No consumer applies the scope yet, so "Mathematics must not imply Biology" is not demonstrated end to end (slice 2). Concept, programme and permission scope are not built. |
| SR-ORG-007 | PARTIAL: ending and expiry publish `CoachRelationshipEnded` | Verified: explicit end by either party, expiry via scheduler, exactly-once event. NOT verified: any consumer revoking access (Learning / Learner Progress do not consume it yet), and the "security-sensitive consumer lag monitored" clause. |
| SR-ORG-001 | PARTIAL | The service references learners by id through a LearnerCreated projection and owns no learner profile; organisations and memberships (the requirement's subject) are not built. |
| SR-ORG-002/003/004 | NOT_STARTED | Organisation types, memberships and school structure are later slices. |

### Phase 6 slice 2: access projection and scoped tutor progress, 2026-10-26 (CHG-041)

| Requirement | Updated status | Evidence and limits |
|---|---|---|
| SR-ORG-006 | IMPLEMENTED and VERIFIED for the Concept Progress read path | Subject scope is enforced in Learner Progress from event-built projections; Mathematics-only relationship shows no concept from another subject (integration tests and real-stack Playwright). Not covered: concept/programme scope, any other data type, and concepts without a published event. |
| SR-ORG-007 | IMPLEMENTED and VERIFIED for revocation of that read path | Ending and expiry remove access (event-driven, plus a read-time expiry check), duplicates and reordering cannot restore it. Lag monitoring and alerting are not built. |
| SR-ORG-005 | VERIFIED | Unchanged from slice 1; now also exercised end to end with a downstream effect. |

### Phase 6 slice 4: organisations and memberships, 2026-10-30 (CHG-044)

| Requirement | Updated status | Evidence and limits |
|---|---|---|
| SR-ORG-001 | IMPLEMENTED and VERIFIED | Memberships reference learners by id and never own the profile; after a learner leaves, the learner projection and the real learner profile (`GET /learners/me`) are unchanged (integration test and real-stack Playwright). |
| SR-ORG-002 | IMPLEMENTED and VERIFIED | SCHOOL, COACHING_CENTRE, ACADEMY and EDUCATIONAL_PROGRAMME are all creatable; unknown types rejected. |
| SR-ORG-003 | IMPLEMENTED and VERIFIED for invite / accept / decline / leave / remove | Documented routes and `MembershipCreated` / `MembershipEnded` events (verified on the real topic). Not built: suspend, rename (`PATCH /{id}`), SUSPENDED / COMPLETED states. No consumer applies organisation scope yet. |
| SR-ORG-004 | NOT_STARTED | School structure and educator assignment are the next slice. |

### Phase 6 slice 5: school structure and teacher-scoped progress, 2026-10-30 (CHG-046)

| Requirement | Updated status | Evidence and limits |
|---|---|---|
| SR-ORG-004 | IMPLEMENTED and VERIFIED for classes, learner enrolment and educator assignment | Admin-only creation, consent-based preconditions, documented `LearnerEnrolled` / `EducatorAssigned` events (live, keyed by organisation); integration tests and real-stack Playwright. Not built: academic years, streams, subject offerings, unenrol / unassign. |
| SR-ORG-006 | IMPLEMENTED and VERIFIED, extended to teachers | A teacher sees a learner's progress only in the subject taught to a class the learner is actively enrolled in (union with coaching scope); other classes and unrelated teachers get 404. Only Learner Progress applies teaching scope. |
| SR-ORG-007 | IMPLEMENTED and VERIFIED for teaching scope | A learner or teacher leaving the school revokes access through `MembershipEnded`; redelivery cannot reactivate it. |

### Phase 6 slice 6 and exit test: assigned learning, educator permissions, multi-context learner, 2026-10-31 (CHG-047)

| Requirement | Updated status | Evidence and limits |
|---|---|---|
| SR-LNG-004 | IMPLEMENTED and VERIFIED | `LEARNING:ASSIGN` + active teaching assignment to the learner's class + the concept's subject, checked in Learning's own projections; documented `LearningActivityAssigned` (live). Not built: class-wide assignment, due dates, withdrawal. |
| SR-LNG-005 | IMPLEMENTED and VERIFIED | Same with a live, unexpired coaching relationship and its subject; ending it stops new assignments and hides the tutor's list. |
| SR-LNG-003 | VERIFIED (unchanged) | Independent activities still carry no context; the database now enforces it. |
| SR-ORG-006 | VERIFIED, now with the documented permission | Scoped progress additionally requires `PROGRESS:VIEW` (security doc 156); a live relationship without it gets 403. |
| Roadmap 84-85 | VERIFIED | `phase-06-multi-context`: one learner, one profile, independent + school teacher + tutor at once, isolated in progress and in assignments; ending one context leaves the others. |

### Phase 6 slice 7 and delegated decisions, 2026-11-03 (CHG-048, CHG-049, CHG-050)

| Requirement | Updated status | Evidence and limits |
|---|---|---|
| SR-ORG-004 | IMPLEMENTED and VERIFIED in full scope (academic year, class, stream, subject offering, enrolment, educator assignment) | Admin-only, consent-preserving; enrolment carries year and stream; assignment requires an offered subject. Not built: archiving years, withdrawing offerings, departments. |
| FR-018 / FR-020 / FR-021 | IMPLEMENTED and VERIFIED | As above. |
| SR-PRG-001 / SR-PRG-003 (assessment evidence now feeds concept progress) | IMPLEMENTED (CHG-049) | Documented `conceptResults` now published and consumed; older events stay attempt-level. RISK-023 closing. |

### Phase 5 AI with real models, 2026-10-30 (CHG-045, ADR 0006)

SR-AI-001/002/003/004/008/010/011/012 are now verified against real models, not only fakes:
Gemini (`gemini-3.5-flash-lite`) and local Ollama (`qwen3:1.7b`) both passed the live capability
check, and the AI browser spec passed 18/18 with real answers. SR-AI-011 (replaceable provider) is
demonstrated by switching providers by configuration with automatic re-embedding. Quality limits
of the small local model (feedback judgement, generic guidance) are recorded in CHG-045.

### Authentication reuse follow-up while Laboratory is paused, 2026-11-19 (CHG-077)

| Requirement | Updated status | Evidence and limits |
|---|---|---|
| SR-SEC-001; roadmap 88 | VERIFIED for local admin-created account setup | Existing Authentication reset-code APIs are now reachable through the same-origin Next.js auth proxy and login page. Disposable self-service reset and admin-created welcome-email -> reset -> sign-in journeys each passed in desktop/mobile Chromium, including uppercase reset email and a foreign-origin `403`. A combined run had one mobile self-signup status timeout; isolated reruns passed, and the test now checks the signup API response. This does not verify a real email provider or remove short-lived codes from Kafka (RISK-026). |

### Assessment interruption coverage while Laboratory is paused, 2026-11-19 (CHG-080)

| Requirement | Updated status | Evidence and limits |
|---|---|---|
| SR-ASM-004 | VERIFIED for interrupted save and recovery on desktop/mobile Chromium, 2026-12-18 | The real-stack Playwright case aborts a save request, checks unsaved server state and retained input, then retries through reload and submission. It passed 2/2 in the isolated `education-impl` stack; frontend lint/typecheck also passed. |

### Completion programme Phase A, 2026-12-18 (CHG-082)

| Requirement / finding | Updated status | Evidence and remaining limit |
|---|---|---|
| SR-AI-002; AUD-01 | IMPLEMENTED; focused-tested for question/context binding, expiry and atomic level advancement; live question-mismatch browser-tested | The AI service compares the original question digest and concept/resource/attempt context before hint generation. Mismatch returns 409 without spending a hint; legacy sessions expire on additive migration. Focused tests: 34 route/integration tests passed, plus one separately run concurrent-advance integration test passed against disposable PostgreSQL. A live independent learner BFF/Gateway/AI journey passed create 200, changed question 409, original resume 200. Live expiry and real-model hint quality remain unverified. |
| AUD-02 | IN_PROGRESS | Isolated `education-impl` Compose stack reached selected-service readiness on non-conflicting ports. Frontend and Gateway HTTP probes passed; admin desktop/mobile checks passed 6/6, independent learner Phase 1 4/4, Assessment interrupted save 2/2, Progress 4/4, and live AI hint mismatch 1/1. Reader Gateway/Knowledge and Practice Gateway/Learning/Progress/Notification traces appeared in Jaeger. Read-only per-schema probes matched published PracticeCompleted events to Progress evidence and published ConceptPublished events to AI embedded chunks. Kafka coordinator stalled despite a green basic health check, then recovered after an isolated broker restart. Organisation outcome and wider operational recovery checks remain. See the [Phase A note](../project-management/02-phase-notes/phase-a-runtime-and-integrity.md). |
| PRG-ADM-001 read-only slice | PARTIAL, BROWSER-TESTED | `/admin` displays Authentication-sourced account counts, searchable users, role grants and effective permissions. Authenticated admin browser journey and anonymous/proxy denial passed on desktop/mobile Chromium (6/6). Operational health/issue links and direct underprivileged-user denial remain. |
| SR-AI-002; AUD-01 continuation | BOUNDED LIVE CHECKS PASSED; requirement remains IN_PROGRESS | Separate live Chromium tests passed expiry 1/1 and context/ownership/maximum level 1/1 on disposable learner interactions. Earlier database concurrency passed 1/1. Model output quality and broader AI retrieval authorization are open. |
| AUD-02 Organisation and operations continuation | BOUNDED CHECKS PASSED; Phase A remains IN_PROGRESS | School scope/revocation passed 1/1 desktop Chromium; Organisation outbox, Learning/Progress projections and Jaeger trace matched. Isolated ops check found two lagged `ResourceAccessed` facts; restarting only Progress cleared the lag. Automatic recovery and cause remain open under RISK-031. |
| PRG-ADM-002 user creation slice | PARTIAL, BROWSER-TESTED | Real admin create/welcome/reset/OTP account setup passed focused desktop Chromium; full admin spec passed 6/6 desktop/mobile. Direct ordinary ADMIN privilege boundary passed 1/1; Auth focused tests passed 12/12 after bulk-import prevalidation. Status and role management UI remain open. |
| PRG-ADM-002 lifecycle continuation | PARTIAL, BROWSER-TESTED | The existing Auth status endpoint is now connected to `/admin` with reason and confirmation. A disposable user completed setup and was changed INACTIVE then ACTIVE, with directory state confirmed on desktop/mobile Chromium 6/6. Role management, history and remaining lifecycle UI are open. |
| AUD-02 controlled broker recovery | BOUNDED RECOVERY VERIFIED; Phase A remains IN_PROGRESS | Only `education-impl-kafka` was stopped/restarted. Progress rebalanced and cleared temporary Knowledge lag without a consumer restart; AI/Notification reassigned, OTP/welcome delivery passed in the admin journey, and the ops checker found zero lag, DLT, stale outbox and failed delivery/indexing counts. The earlier coordinator-only stall remains unexplained under RISK-031. |
| PRG-ADM-002 selected account detail/history | PARTIAL, BROWSER-TESTED | `/admin` reads Auth account detail and paged history, displaying only status changes. Disposable create/setup/INACTIVE/ACTIVE journey passed desktop/mobile Chromium 2/2; IP and user-agent are omitted. Full actor-attributed audit history, account edits, membership view and role operations remain open. |
| PRG-ADM-003 / PRG-SCH-001 | PARTIAL, BROWSER-TESTED | Phase B active sessions (2026-12-21) — A disposable account stayed signed in through a grant, Audit permission removal and restoration, role deactivation and reactivation, and grant revocation. Gateway rejected stale cookies with 401 for Auth statistics and Audit events. The browser refreshed without exposing tokens and retried with current permissions. Removing only AUDIT:VIEW retained user statistics. School administrators and learners received 403 for role creation, assignment and revocation, then 200 for their own access. Desktop and mobile Chromium passed 4/4. This covers requests and navigation, not automatic erasure of already rendered data on an idle tab. |
| PRG-ADM-003 custom-role creation | PARTIAL, BROWSER-TESTED | Auth protects foundational roles and uses authenticated actor attribution. A standing super-admin can create, edit, deactivate, and delete an inactive unassigned custom role through `/admin`; assignment/revocation is available on selected accounts. Focused guarded-deletion Auth tests passed 16/16 and Audit integration 6/6. Isolated desktop/mobile deletion journeys passed 1/1 each, and Audit persisted actor-attributed RoleDeletedEvent rows. Broader session effects, scope denials, and full Phase B acceptance remain open. |
| PRG-ADM-002 Organisation membership visibility | PARTIAL, BROWSER-TESTED | The selected `/admin` account panel reads bounded Organisation-owned membership contexts separately from Auth roles. Global `ADMIN`/`SUPER_ADMIN` plus `USER:VIEW` is required; Organisation integration 12/12 includes direct denials and a signed JWT, and isolated desktop/mobile browser journeys passed 1/1 each. Wider membership pagination/history and school-admin workflows remain open. |
| PRG-ADM-002 Organisation membership pagination | PARTIAL, BROWSER-TESTED | The by-user response carries bounded page content and total counts, and `/admin` exposes page controls. Organisation integration 12/12 covered two real pages, bounds and signed JWT; desktop/mobile saw the live page-one response, the deployed production frontend passed a page-one journey 1/1, and fixture-driven Next/Previous controls passed 1/1. Real browser pagination across >20 persisted relationships and wider B-02 acceptance remain open. |
| PRG-OPS-001 / FR-156/157 | PARTIAL, BROWSER-TESTED | CHG-096 (2026-12-21) added inclusive UTC occurrence dates to the admin Audit explorer and restricted search API. Either date works alone. PostgreSQL tests covered midnight boundaries, pagination, invalid input and permission denial. Both desktop and mobile tested the real deletion event, reversed range feedback, exclusion, same-day inclusion and reset. Operational views remain open. |
| PRG-ADM-002 / PRG-OPS-001 CHG-095 | PARTIAL, BROWSER-TESTED | Admin Audit filters by category, type, target and organisation. School administrators and learners received 403 for account statistics, global audit and by-user membership reads. CHG-094 paging covered 21 real memberships and return to page one. |
| PRG-SCH-001/002/003 CHG-095 | PARTIAL, BROWSER-TESTED | Active school switch, membership filters and consent, last administrator protection, year, offering, class, stream, enrolment and stranger isolation. Directory paging, transfers and broader reports remain. |
