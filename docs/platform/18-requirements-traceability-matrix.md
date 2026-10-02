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
curriculum-service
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

Curriculum Service shall remain authoritative for approved knowledge structure.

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
| Service | `library-service` |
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
library-service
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
assessment-service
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

Assessment Service shall remain authoritative for official assessment results.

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
assessment-service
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
| `curriculum-service` | SR-CUR |
| `library-service` | SR-LIB |
| `learning-service` | SR-LNG |
| `assessment-service` | SR-ASM |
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
| `curriculum_schema` | Curriculum |
| `library_schema` | Library |
| `learning_schema` | Learning |
| `assessment_schema` | Assessment |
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