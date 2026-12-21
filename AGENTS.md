# AGENTS.md

## Learner-Centred Digital Education and Knowledge Platform

This file defines mandatory implementation instructions for coding agents and developers working in this repository.

It applies to:

- Codex
- Claude Code
- other AI coding agents
- human developers
- reviewers
- implementation assistants

The purpose of this file is to prevent architectural drift, duplicated platform capabilities, undocumented changes, false completion claims and loss of implementation knowledge.

---

# 1. Core Instruction

Before making significant implementation changes:

> **Read the relevant project documentation first.**

Do not infer architecture from folder names, existing code, previous projects or personal assumptions when the repository documentation already defines the intended design.

The documentation is the primary implementation context.

---

# 2. Repository Documentation

The main platform architecture is located under:

```text
docs/platform/
```

Expected documents include:

```text
01-problem-statement.md
02-business-requirements.md
03-srs.md
04-domain-capability-design.md
05-system-architecture.md
06-service-module-design.md
07-data-architecture.md
08-api-integration-design.md
09-event-driven-architecture.md
10-security-privacy-access-control.md
11-ai-rag-architecture.md
12-frontend-ux-architecture.md
13-subscription-commercial-access.md
14-observability-monitoring-audit.md
15-deployment-infrastructure.md
16-testing-qa-strategy.md
17-implementation-roadmap.md
18-requirements-traceability-matrix.md
```

The Virtual Laboratory architecture is located under:

```text
docs/virtual-laboratory/
```

Expected documents include:

```text
README.md
01-problem-statement.md
02-solution-document.md
03-brd.md
04-srs.md
05-system-architecture.md
06-domain-architecture-design.md
07-experiment-simulation-model.md
08-ai-rag-design.md
09-future-roadmap.md
10-requirements-traceability-matrix.md
```

Project execution records are located under:

```text
docs/project-management/
```

Architecture Decision Records are located under:

```text
docs/adr/
```

---

# 3. Required Reading Before Significant Work

Before implementing a substantial feature, service, architectural change or new integration, review:

```text
Relevant architecture documents
+
17-implementation-roadmap.md
+
18-requirements-traceability-matrix.md
+
docs/project-management/01-implementation-progress-tracker.md
+
active phase notes
+
open risks
+
open blockers
+
relevant ADRs
```

For Virtual Laboratory work, also read the relevant files under:

```text
docs/virtual-laboratory/
```

especially:

```text
05-system-architecture.md
06-domain-architecture-design.md
07-experiment-simulation-model.md
08-ai-rag-design.md
10-requirements-traceability-matrix.md
```

---

# 4. Do Not Rebuild Existing Foundations

The project already has reusable foundation components.

These include:

```text
API Gateway Service
Discovery Service
Authentication Service
Infrastructure Baseline
```

They have already been used in other projects.

The default approach is:

```text
Existing Service
      ↓
Review Against Current Architecture
      ↓
Identify Gaps
      ↓
Modify Where Required
      ↓
Regression Test
      ↓
Adopt Into Education Platform
```

Do not rebuild these components from scratch unless the existing implementation is demonstrably incompatible with the current architecture.

---

# 5. Existing API Gateway

The existing API Gateway should be reviewed for:

```text
/api/v1/** routing
authentication filters
authorization integration
correlation IDs
CORS
rate limiting
error handling
service discovery
OpenTelemetry
trace propagation
```

Modify only what is required.

Do not create a second gateway.

---

# 6. Existing Discovery Service

The existing Eureka-based Discovery Service should be reused where compatible.

Review:

```text
service registration
deregistration
health integration
multiple instances
gateway discovery
service naming
```

Do not introduce another discovery mechanism without an architectural decision.

---

# 7. Existing Authentication Service

The Authentication Service is a mature reusable foundation.

It owns:

```text
User
Account
Credentials
Authentication
Tokens
Roles
Permissions
Account Lifecycle
```

It does not own:

```text
Learner Profile
Organisation Membership
Coaching Relationship
Learning Activity
Mastery
```

Do not create another identity or authentication service.

---

# 8. User Is Not Learner

Preserve this invariant:

```text
User
≠
Learner
```

`User` belongs to Authentication.

`Learner` belongs to Learner Service.

Do not merge the two concepts simply because one person may have both.

---

# 9. Learner Is Independent of Organisation

A learner must be able to exist without:

```text
School
Organisation
Class
Tutor
Coach
```

Valid scenario:

```text
Person
  ↓
Learner Profile
  ↓
Personal Learning
```

Do not require `organisationId` for all learner activity.

---

# 10. Learner Context Model

A learner may simultaneously participate in:

```text
Personal Learning
School
Coaching Relationship
Study Group
Exam Preparation
Educational Programme
```

Do not model one global:

```text
currentSchoolId
```

as the learner's identity context.

---

# 11. Organisation Does Not Own Learner Identity

Organisation Service owns relationships such as:

```text
Membership
Class
Stream
Programme
Educator Assignment
Coaching Relationship
Relationship Scope
```

It does not own the learner profile itself.

---

# 12. Service Boundaries

Respect documented service and module ownership.

A domain boundary does not automatically require a microservice. Owner-approved CHG-019 / ADR 0002 defines:

```text
learner-service
knowledge-service
  - curriculum module
  - library module
learning-service
  - learning module
  - assessment module
```

Do not create curriculum-service, library-service, or assessment-service without an approved future
architecture change. Keep module authority distinct; use explicit application interfaces and local
transactions where appropriate, without artificial Kafka hops between co-deployed modules.
External integration retains the existing Kafka/outbox conventions.

## Authentication Service

Owns:

```text
User
Credentials
Authentication
Roles
Permissions
Tokens
```

## Learner Service

Owns:

```text
Learner Profile
Learner Status
Preferences
Stable Learner ID
```

## Organisation Service

Owns:

```text
Organisation
Membership
School Structure
Academic Year
Class
Stream
Programme
Educator Assignment
Coaching Relationship
Relationship Scope
```

## Curriculum module in Knowledge Service

Owns:

```text
Curriculum Framework
Level
Subject
Topic
Concept
Learning Outcome
Prerequisite
Concept Relationships
```

## Library module in Knowledge Service

Owns:

```text
Resource
Book
Author
Publisher
Edition
Metadata
Reader State
Reading Position
Bookmark
Highlight
Annotation
```

## Learning Service

Owns:

```text
Learning Activity
Learning Session
Goal
Plan
Practice
Exercise
Feedback
Revision
Pathway
Study Group Learning
Independent Learning
```

## Assessment module in Learning Service

Owns:

```text
Question Bank
Assessment
Submission
Marking
Grade
Official Result
Rubric
Assessment Feedback
```

## Learner Progress Service

Owns:

```text
Evidence Interpretation
Concept Progress
Mastery Indicators
Learning Gaps
Strengths
Development Areas
Recommendations
Revision Intelligence
```

## AI Service

Owns:

```text
Explanation
Simplification
Hints
RAG
Guided Reasoning
Learner Explanation Analysis
Practice Generation Assistance
Recommendation Assistance
```

AI is non-authoritative.

## Laboratory Service

Owns:

```text
Experiment
Experiment Version
Scientific Model
Simulation
Experiment Attempt
Observation
Measurement
Experimental Data
Analysis
Reflection
Practical Evidence
Experiment Governance
```

---

# 13. Reading Does Not Equal Mastery

Preserve:

```text
Resource Access
≠
Understanding
```

and:

```text
Reading
≠
Mastery
```

Do not update learner mastery solely because content was opened or completed.

---

# 14. Activity, Completion, Evidence and Mastery Are Different

Preserve:

```text
Activity
≠
Completion
≠
Evidence
≠
Mastery
```

A completed learning activity may produce evidence.

Learner Progress interprets evidence.

No activity service should silently declare global mastery.

---

# 15. Assessment Authority

Assessment module in Learning Service owns official assessment results.

Do not allow:

```text
Learning/practice module
AI Service
Laboratory Service
```

to silently become the owner of official grades or formal assessment results.

---

# 16. Learner Progress Authority

Learner Progress owns interpretation of learning evidence.

Other services may produce evidence.

They do not own global progress interpretation.

---

# 17. AI Is Non-Authoritative

AI may:

```text
Explain
Guide
Suggest
Generate Draft Practice
Analyse Learner Explanation
Recommend
```

AI must not silently determine:

```text
Official Grade
Mastery
Access Permission
Scientific Simulation Outcome
```

---

# 18. Virtual Laboratory Scientific Authority

For Laboratory work, preserve:

```text
Learner Action
      ↓
Scientific Model
      ↓
Simulation
      ↓
Scientific Outcome
      ↓
AI Explanation
```

Never:

```text
Learner Action
      ↓
AI
      ↓
Scientific Outcome
```

The scientific model is authoritative.

---

# 19. Virtual Laboratory Service Strategy

The Virtual Laboratory should begin as:

```text
laboratory-service
```

Do not immediately create:

```text
experiment-service
apparatus-service
material-service
measurement-service
simulation-service
```

without demonstrated technical need.

A new Laboratory service extraction requires justification such as:

```text
Independent Scaling
Special Runtime
GPU Requirements
Security Isolation
Team Ownership
Independent Deployment
```

---

# 20. Virtual Laboratory Initial Rendering

Initial implementation should be:

```text
2D-first
```

Do not introduce VR, AR or large 3D environments unless a documented educational requirement justifies them.

---

# 21. Virtual Laboratory Initial Experiment Strategy

Start with a small validated experiment catalogue.

Recommended:

```text
3–5 high-quality Chemistry experiments
```

Do not attempt hundreds of experiments before the simulation model, validation process and learner experience are proven.

---

# 22. Virtual Laboratory Versioning

Published experiments must be versioned.

Historical attempts must reference the exact experiment version they used.

Where scientific behaviour changes, preserve the relevant scientific-model version as well.

---

# 23. Virtual Laboratory Governance

Experiment publication should follow:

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

Do not publish unvalidated scientific experiments merely because the software works.

---

# 24. Database Architecture

The initial database strategy is:

```text
One Physical PostgreSQL Database
+
Schema Per Service
```

Example:

```text
education_platform_db
├── identity_schema
├── learner_schema
├── organisation_schema
├── knowledge_schema
├── learning_schema
├── learner_progress_schema
├── notification_schema
├── analytics_schema
├── audit_schema
└── laboratory_schema
```

---

# 25. Service Owns Its Schema

Each service reads and writes only its own schema.

Example:

```text
learner-service
→ learner_schema

laboratory-service
→ laboratory_schema
```

---

# 26. No Cross-Schema SQL

This is prohibited:

```text
SELECT ...
FROM laboratory_schema.attempt a
JOIN learner_schema.learner l ...
```

Do not solve integration problems by querying another service's schema.

---

# 27. No Cross-Service Database Foreign Keys

Do not create database foreign keys from one service schema into another service schema.

Use stable logical IDs instead.

Example:

```text
learnerId
conceptId
assessmentId
organisationId
```

---

# 28. Kafka for Normal Backend Business Integration

Apache Kafka is the normal backend integration mechanism for business facts across independently owned domains.

Prefer:

```text
Service A
   ↓
Business Event
   ↓
Kafka
   ↓
Service B
```

instead of synchronous service chains.

---

# 29. Avoid Distributed REST Chains

Avoid designs such as:

```text
Gateway
 ↓
Service A
 ↓ REST
Service B
 ↓ REST
Service C
 ↓ REST
Service D
```

for normal domain coordination.

This creates distributed-monolith behaviour.

---

# 30. Synchronous APIs Are Still Allowed

Synchronous HTTP is appropriate for:

```text
Frontend → Gateway → Service
```

and selected explicit interactions where architecture requires immediate response.

The rule against REST chains applies primarily to backend domain integration.

---

# 31. Kafka Topic Convention

Use:

```text
education.<domain>.events
```

Examples:

```text
education.learner.events
education.learning.events
education.assessment.events
education.laboratory.events
```

---

# 32. Event Names

Use past-tense business facts.

Examples:

```text
LearnerCreated
PracticeCompleted
AssessmentSubmitted
ExperimentCompleted
ExperimentEvidenceRecorded
```

Avoid command-like event names where the event represents something that already happened.

---

# 33. Event Envelope

Use the standard event envelope:

```json
{
  "eventId": "...",
  "eventType": "...",
  "eventVersion": 1,
  "occurredAt": "...",
  "producer": "...",
  "correlationId": "...",
  "aggregateType": "...",
  "aggregateId": "...",
  "payload": {}
}
```

Optional fields may include:

```text
causationId
actorUserId
context
traceId
```

---

# 34. Event Versioning

Events must be versioned.

Do not make breaking event payload changes without version strategy.

---

# 35. Idempotent Consumers

Assume Kafka can deliver messages more than once.

Consumers must safely handle duplicate events.

---

# 36. Transactional Outbox

Important domain events should use a transactional outbox.

Pattern:

```text
Domain State Change
      +
Outbox Record
      ↓
Local Transaction Commit
      ↓
Kafka Publication
```

Do not implement distributed transactions.

---

# 37. Retry and Dead-Letter Handling

Kafka consumers should support:

```text
Retry
Dead-Letter Handling
Operational Visibility
Replay
```

where appropriate.

---

# 38. API Versioning

Public/internal Gateway APIs should use:

```text
/api/v1/...
```

Do not introduce unversioned API conventions without explicit architectural decision.

---

# 39. Frontend Architecture

The primary frontend is:

```text
Next.js
```

Use one coherent learner experience.

Do not create separate unrelated frontends for every domain unless future constraints justify it.

---

# 40. Browser Does Not Use Kafka

Prohibited:

```text
Browser
 ↓
Kafka
```

All browser interaction goes through supported HTTP or future real-time application interfaces.

---

# 41. Frontend API Access

Prefer:

```text
Presentation
   ↓
Feature Module
   ↓
State / Hooks
   ↓
API Client
   ↓
Gateway
```

Avoid scattered raw fetch calls throughout UI components.

---

# 42. Infrastructure Strategy

Do not overbuild infrastructure early.

Use the existing baseline.

Local development may use Docker Compose.

Production orchestration should evolve only when justified.

Kubernetes is not automatically required.

---

# 43. Public Network Boundary

Normally only:

```text
Frontend
API Gateway
```

should be public.

Backend services, Kafka and PostgreSQL should remain private/internal.

---

# 44. Observability

Use:

```text
OpenTelemetry
+
Jaeger
```

for distributed tracing.

Also use:

- structured logs;
- metrics;
- correlation IDs;
- health checks.

---

# 45. Trace Propagation

Trace/correlation information should propagate through:

```text
Frontend
→ Gateway
→ Service
→ Kafka
→ Consumer
```

where applicable.

---

# 46. Privacy in Telemetry

Do not place sensitive learner data in logs/traces unnecessarily.

Avoid logging:

```text
Authentication Tokens
Full Private AI Conversations
Full Learner Reflections
Sensitive Assessment Content
```

---

# 47. Testing Philosophy

Quality is part of implementation.

It is not a final phase.

Each significant implementation should include appropriate:

```text
Unit Tests
Integration Tests
Contract Tests
Security Tests
E2E Tests
Performance Tests
Resilience Tests
```

---

# 48. Linting

Run appropriate linting/static checks for:

```text
Java
Next.js / TypeScript
Python
```

Do not leave significant lint failures unresolved.

---

# 49. Playwright and Chromium

Use:

```text
Playwright
+
Chromium
```

for important browser journeys.

Examples:

```text
Independent learner login
Browse curriculum
Open resource
Practice
Assessment
Progress
Virtual Laboratory experiment
```

---

# 50. Grype

Use Grype for vulnerability scanning of:

- dependencies where applicable;
- container images;
- artifacts.

Critical findings must be reviewed.

---

# 51. NVD / CVE Review

Use trusted vulnerability information such as NVD/CVE data to investigate findings.

Do not treat every scanner result as equally severe without review.

---

# 52. Maven Dependency Tree

For Java dependency issues use:

```text
mvn dependency:tree
```

to identify:

- direct dependencies;
- transitive dependencies;
- conflicting versions;
- source of vulnerable libraries.

---

# 53. OpenTelemetry Testing

Tests or environment verification should confirm:

- trace generation;
- trace propagation;
- service spans;
- Kafka correlation where required.

---

# 54. Jaeger Verification

Jaeger should be used to confirm that distributed flows are observable.

Example:

```text
Gateway
 ↓
Learning Service
 ↓
Kafka
 ↓
Learner Progress
```

---

# 55. Virtual Laboratory QA

Laboratory work requires three independent quality dimensions:

```text
Software Correctness
+
Scientific Correctness
+
Educational Correctness
```

Passing software tests alone does not mean an experiment is ready.

---

# 56. Scientific Regression Tests

Scientific models require known-input/expected-output tests.

Example:

```text
Known Conditions
      ↓
Scientific Model
      ↓
Expected Scientific Outcome
```

These tests should be based on independently validated scientific expectations.

---

# 57. Do Not Mark Work Verified Without Tests

Use status carefully.

If code exists but verification was not completed:

```text
IMPLEMENTED
```

not:

```text
VERIFIED
```

Use `VERIFIED` only when required validation actually passed.

---

# 58. Current Implementation Roadmap

Implementation follows capability phases.

Current sequence:

```text
Phase 0
Existing Foundation Alignment

Phase 1
Learner + Curriculum + Library

Phase 2
Learning + Practice + Revision

Phase 3
Assessment

Phase 4
Learner Progress

Phase 5
AI + RAG

Phase 6
Organisation / Teacher / Coaching Maturity

Phase 7
Notifications / Audit / Analytics / Operational Maturity

Phase 8
Virtual Laboratory Foundation

Phase 9
Virtual Laboratory Expansion

Phase 10
Commercial Access
```

---

# 59. Commercial Work Is Deferred

Do not implement full:

```text
Subscription
Billing
Payment
Seat Management
Usage Metering
Commercial Entitlement Infrastructure
```

during early platform phases unless explicitly instructed through an approved requirement/change.

---

# 60. Feature Flags Are Not Entitlements

Temporary feature flags or pilot controls may be used before commercial entitlement infrastructure exists.

Do not treat them as the final subscription model.

---

# 61. First Platform Success Criterion

The first major educational milestone is an independent learner completing:

```text
Discover
 ↓
Read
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

without requiring school membership.

---

# 62. Second Platform Success Criterion

The same learner should later be able to participate simultaneously in:

```text
Personal Learning
+
School
+
Tutor / Coach
```

with correct context isolation.

---

# 63. Implementation Progress Tracking

The central progress tracker is:

```text
docs/project-management/
01-implementation-progress-tracker.md
```

It must be updated after meaningful implementation work.

---

# 64. Phase Notes

When a phase becomes active, ensure its phase note exists.

Example:

```text
docs/project-management/02-phase-notes/
phase-00-foundation-alignment.md
```

Phase notes should record reality, not merely copy architecture.

---

# 65. Risk Register

Use:

```text
docs/project-management/
03-risk-register.md
```

Record newly identified material risks.

Examples:

```text
architecture drift
security issue
scientific-model risk
performance risk
dependency vulnerability
scope risk
privacy risk
```

---

# 66. Issue / Blocker Register

Use:

```text
docs/project-management/
04-issue-blocker-register.md
```

A risk may happen.

A blocker is currently preventing or materially delaying work.

---

# 67. Change Register

Use:

```text
docs/project-management/
05-change-register.md
```

Record meaningful changes to:

- requirements;
- service boundaries;
- APIs;
- Kafka contracts;
- database design;
- scope;
- roadmap.

---

# 68. Architecture Decision Records

Use:

```text
docs/adr/
```

Create an ADR for significant architectural decisions not already settled by existing documentation.

Examples:

```text
introducing Redis
extracting a new service
changing Kafka serialization
changing authentication architecture
adding a vector database
moving to a separate physical database
```

---

# 69. Do Not Create ADRs for Trivial Changes

Do not create ADRs for:

```text
variable renames
small refactors
CSS spacing
obvious bug fixes
```

---

# 70. Release Readiness

Before closing a major phase or release, update the applicable readiness checklist.

Verify applicable:

```text
requirements
tests
security
Kafka
database migrations
Playwright
Grype
OpenTelemetry
Jaeger
documentation
risks
blockers
```

---

# 71. Developer / Agent Startup Procedure

Before beginning significant work:

```text
1. Read this AGENTS.md.
2. Read relevant architecture docs.
3. Read the roadmap.
4. Read the requirements traceability matrix.
5. Read current progress tracker.
6. Read active phase notes.
7. Review open risks.
8. Review open blockers.
9. Review relevant ADRs.
10. Check docs/project-management/10-verification-evidence-register.md for reusable results
    before re-running a previously-passed check (section 104).
11. Inspect existing code before proposing replacement architecture.
```

Starting a new session is not itself a reason to re-run checks whose recorded evidence remains
valid (section 104).

---

# 72. Developer / Agent Work Procedure

During implementation:

```text
Understand
   ↓
Implement
   ↓
Test
   ↓
Review Architecture Invariants
   ↓
Fix
   ↓
Document
```

---

# 73. Developer / Agent Completion Procedure

After meaningful work:

```text
1. Run tests at the tier the change actually warrants (section 102) — not automatically the
   full suite for a Level 1 task, and not skipped at a completed slice/milestone boundary.
2. Run linting for what changed.
3. Run security checks where section 105's trigger conditions apply.
4. Verify tracing where applicable.
5. Update progress tracker.
6. Update active phase notes.
7. Record new risks.
8. Record blockers.
9. Record approved changes.
10. Add ADR if required.
11. Update traceability status where appropriate.
12. Record verification evidence in the register (section 104).
13. Leave clear next actions.
```

"Applicable" in steps 1 and 3 means tier-appropriate per section 102/105, not "run everything."
This never excuses skipping a check a genuine risk (section 101) or an approaching release
(Level 4, section 102) actually requires.

---

# 74. Handoff Requirements

If work stops before completion, record:

```text
What was completed
What is in progress
What remains
Known failing tests
Known blockers
Important files changed
Important decisions
Current risks
Recommended next action
```

Another developer or agent must be able to continue without relying on hidden context.

---

# 75. Do Not Hide Failed Tests

Never claim success while hiding known failing tests.

If a test cannot be run, state that explicitly in phase notes or handoff.

---

# 76. Do Not Invent Completion

Do not mark features complete based solely on:

```text
Files created
Endpoints present
Code compiles
```

A working capability must satisfy the documented requirements and applicable verification.

---

# 77. Do Not Silently Change Architecture

If implementation appears to require a change from documented architecture:

```text
Identify Difference
      ↓
Assess Reason
      ↓
Record Change
      ↓
ADR if Architectural
      ↓
Update Documentation if Approved
      ↓
Implement
```

Do not silently choose a different architecture.

---

# 78. Do Not Create Unnecessary Microservices

Before creating a new service, ask:

```text
Does this capability require independent:
- ownership?
- scaling?
- security?
- deployment?
- runtime?
- availability?
```

If not, prefer an internal module.

---

# 79. Do Not Create Duplicate Platform Capabilities

Before building something new, check whether it belongs to an existing domain.

Examples:

```text
Login
→ Authentication Service

Learner Profile
→ Learner Service

Teacher Relationship
→ Organisation Service

Curriculum Concept
→ Curriculum module in Knowledge Service

Official Grade
→ Assessment module in Learning Service

Mastery
→ Learner Progress Service
```

---

# 80. Avoid Technology-Driven Scope

Do not add technology simply because it is available.

Examples requiring justification:

```text
Redis
Elasticsearch
GraphQL
Kubernetes
gRPC
Vector Database
WebSockets
3D Engine
GPU Runtime
New Message Broker
```

Use only when the requirements justify them.

---

# 81. Prefer Simple Architecture Until Evidence Requires More

The project should evolve approximately:

```text
Simple
   ↓
Observable
   ↓
Reliable
   ↓
Repeatable
   ↓
Scalable
   ↓
Highly Available
```

Do not jump immediately to maximum infrastructure complexity.

---

# 82. Requirements Traceability

When implementing a significant requirement, reference the relevant requirement ID where practical.

Example:

```text
Implements:
LAB-SR-030
LAB-SR-032
```

or:

```text
Implements:
SR-LRN-001
SR-LNG-004
```

This is especially useful in:

- tasks;
- PR descriptions;
- phase notes;
- tests.

---

# 83. Orphan Feature Rule

If implementing a major feature with no documented requirement:

> Stop and determine why it is being built.

It may represent:

- scope drift;
- undocumented requirement;
- valid new need requiring a change record.

---

# 84. Orphan Requirement Rule

If a requirement has:

```text
No Owner
No Implementation Plan
No Verification
```

record it for investigation.

---

# 85. Security Principles

Use:

```text
Default Deny
Least Privilege
Backend Enforcement
Relationship-Aware Access
Context-Aware Access
```

Do not trust frontend visibility as authorization.

---

# 86. Role Is Not Relationship

Preserve:

```text
Role
≠
Relationship
```

A user being a `TEACHER` does not mean they may access every learner.

They must also have appropriate scope.

---

# 87. Permission Is Not Entitlement

Preserve:

```text
Permission
≠
Commercial Entitlement
```

Commercial entitlement is future-phase architecture.

---

# 88. Client Context Is Not Authorization

A browser saying:

```text
organisationId = X
```

does not prove the user is authorised for Organisation X.

Backend access control must validate actual relationships/permissions.

---

# 89. Audit Is Not Logging

Preserve:

```text
Audit
≠
Operational Logs
```

Audit records should capture significant security/business actions.

Logs support operations and debugging.

---

# 90. Sensitive Data

Do not expose sensitive learner information unnecessarily through:

- logs;
- Kafka payloads;
- traces;
- exceptions;
- AI prompts;
- analytics labels.

Use data minimisation.

---

# 91. Commit / Pull Request Guidance

Where the workflow supports it, keep changes bounded.

Prefer:

```text
One coherent capability
+
Tests
+
Documentation updates
```

over massive unrelated changes.

---

# 92. Avoid Whole-Platform Autonomous Rewrite

Do not interpret:

```text
Implement the platform
```

as permission to rewrite the entire repository in one pass.

Work according to the active roadmap phase and bounded milestone.

---

# 93. Phase 0 Instruction

When implementation begins, start with:

```text
Phase 0 — Existing Foundation Alignment
```

Do not begin educational business services before the foundation review unless specifically instructed.

---

# 94. Phase 0 Scope

Review:

```text
API Gateway
Discovery Service
Authentication Service
Infrastructure
PostgreSQL
Kafka
CI/CD
OpenTelemetry
Jaeger
Linting
Grype
Dependency Review
Playwright
Chromium
```

---

# 95. Phase 0 Required Outcome

At the end of Phase 0, the project should know:

```text
What existing foundations are compatible?
What requires modification?
What has been regression tested?
What risks remain?
What is ready for Phase 1?
```

---

# 96. First Phase 1 Goal

The first new business vertical slice should prioritise:

```text
Learner
+
Curriculum
+
Library
```

and demonstrate an independent learner can:

```text
Authenticate
 ↓
Have Learner Profile
 ↓
Browse Subject
 ↓
Open Concept
 ↓
Discover Resource
 ↓
Read
```

without organisation membership.

---

# 97. Definition of Done

A significant task is done only when applicable:

```text
Requirement implemented
Code compiles
Linting passes
Unit tests pass
Integration tests pass
Security checks reviewed
E2E tests pass where required
Architecture invariants preserved
Documentation updated
Progress updated
Risks/blockers updated
```

---

# 98. Final Engineering Principle

The project should preserve:

```text
Architecture
     ↓
Requirements
     ↓
Implementation
     ↓
Testing
     ↓
Evidence
     ↓
Progress Tracking
```

not:

```text
Agent writes code
      ↓
Architecture becomes whatever the code happened to become
```

---

# 99. Final Agent Rule

Before making a major implementation decision, ask:

```text
Does this preserve documented domain ownership?
Does this preserve learner independence?
Does this avoid duplicated capabilities?
Does this preserve schema ownership?
Does this preserve Kafka integration rules?
Does this preserve security boundaries?
Does this remain testable?
Does this need to be documented?
```

If the answer to any of these is unclear, review the relevant architecture documentation before proceeding.

---

# 100. Automatic Phase Progression Rule

The implementation agent must not require manual approval between normal implementation phases when the current phase has been fully completed and verified.

If a phase reaches its documented completion criteria, the agent should:

```text
Complete Current Phase
      ↓
Run Required Verification
      ↓
Update Progress Tracker
      ↓
Update Phase Notes
      ↓
Update Risks / Blockers / Changes
      ↓
Mark Phase VERIFIED where justified
      ↓
Create Next Phase Notes
      ↓
Mark Next Phase IN_PROGRESS
      ↓
Continue Implementation
```

without waiting for the project owner to explicitly say "next".

## Continue automatically when

The agent should proceed to the next documented phase when all of the following are true:

1. current phase requirements are implemented;
2. required tests have actually run and passed;
3. required architecture invariants remain satisfied;
4. no unresolved blocker prevents the next phase;
5. no unresolved architectural decision requires owner input;
6. no destructive or irreversible action requires explicit approval;
7. the next phase is already defined in the approved implementation roadmap;
8. no explicit instruction says to stop.

## Do not stop merely because

Do not stop only because:

```text
A phase ended
A milestone was reached
A new service needs to be created in the next approved phase
The next roadmap phase begins
Project-management documents need updating
A new phase-note file must be created
```

These are normal implementation activities.

## Stop and request owner input only when

Pause and request a decision if there is a genuine decision point such as:

```text
Architecture conflict
Requirement contradiction
Destructive migration
Data-loss risk
Security-policy ambiguity
Major service-boundary change
New infrastructure not covered by architecture
New external dependency with significant impact
Commercial/product decision not already documented
Scientific-validation decision requiring a subject expert
Unresolved blocker that prevents safe continuation
```

Do not manufacture decision points unnecessarily.

## Phase transition rule

When a phase is verified:

```text
Current Phase = VERIFIED
```

Then automatically:

```text
Next Phase = IN_PROGRESS
```

and create/update the relevant phase note.

## Implementation roadmap authority

The approved implementation roadmap determines the normal sequence.

For the current project:

```text
Phase 0
Existing Foundation Alignment

        ↓

Phase 1
Learner + Curriculum + Library

        ↓

Phase 2
Learning + Practice + Revision

        ↓

Phase 3
Assessment

        ↓

Phase 4
Learner Progress

        ↓

Phase 5
AI + RAG

        ↓

Phase 6
Organisation / Teacher / Coaching Maturity

        ↓

Phase 7
Notifications / Audit / Analytics / Operational Maturity

        ↓

Phase 8
Virtual Laboratory Foundation

        ↓

Phase 9
Virtual Laboratory Expansion

        ↓

Phase 10
Commercial Access
```

The agent may move from one phase to the next automatically when the documented completion criteria are satisfied.

## Commit behavior

Phase progression does not automatically grant permission to create Git commits unless the repository instructions already permit agent-created commits.

If commits are permitted, the agent must still follow the Git attribution rule and must never add itself as author/co-author.

If commits are not explicitly permitted, continue implementation while leaving changes unstaged/uncommitted as required by the current repository rules.

## No false verification

Automatic progression must never be achieved by weakening verification.

Do not mark a phase VERIFIED because:

```text
code exists
the service compiles
files were created
tests were planned
```

Verification must reflect checks that actually ran.

## Final principle of this section

> **The agent should operate continuously through the approved roadmap, stopping only for real decisions or blockers—not for routine phase boundaries.**

---

# 101. High-Risk Verification Triggers

Regardless of tier (section 102), a change touching any of the following requires timely,
focused verification before moving on — never deferred purely to preserve implementation speed:

```text
Transaction atomicity
Data integrity
Idempotency
Concurrency safety
Authorization and access control
Relationship/organisation isolation
Database migration correctness
Security-sensitive functionality
Kafka event delivery/outbox correctness
Audit integrity
Mandatory compliance requirements
Scientific-model correctness (Virtual Laboratory)
```

This is a narrow, named exception, not a loophole. Do not use it to justify re-running the entire
suite after every change — only the specific, targeted check the risk actually requires. Sections
57, 75 and 76 remain in force: a genuine check must actually run before the affected capability is
called done.

---

# 102. Verification Tiers and Testing Cadence

Testing effort must match the size of the change and the risk it carries. Do not run the same broad checks uniformly after every edit.

```text
Level 1: Individual Task
Level 2: Completed Functional Slice
Level 3: Major Milestone
Level 4: Release / Deployment
```

Full detail, including Grype/Playwright-specific cadence, is authoritative in
`docs/platform/16-testing-quality-assurance.md` sections 189-195. This section summarises it.

## Level 1 — Individual implementation task

Example: one DTO, one repository method, one small UI component, one validation rule.

```text
Continue implementing toward the functional slice
Do not run the full test suite
Do not run Grype merely because code changed
Do not run the full Playwright suite
Avoid repeated full application builds unless technically necessary
```

Focused early checks remain required whenever section 101's high-risk categories apply
(authorization, data integrity, concurrency, migrations, security-sensitive logic).

## Level 2 — Completed functional slice

A functional slice (section 103) is the normal unit of work. On completing one:

```text
Run the relevant unit tests
Run the affected integration tests
Run the affected API tests
Run the affected Playwright journeys where a browser-facing change exists
Verify the slice's acceptance criteria
Record verification evidence (section 104)
Continue to the next planned slice
```

Do not run unrelated comprehensive suites merely because a slice finished.

## Level 3 — Major milestone

Example: a completed phase, a full business module, several integrated slices.

Run broader testing proportionate to the risk and scope of what changed across the milestone.

## Level 4 — Release / deployment

Run every mandatory release, regression, security, migration, performance and acceptance check
already required elsewhere in this document and in the testing strategy. CI already runs this
tier on every push/pull request (`.github/workflows/ci.yml`); an interactive agent session
completing ordinary implementation work does not need to duplicate that pipeline locally.

Never weaken this tier, and never skip it before an actual release, to gain implementation speed.

A new agent session starting is not, by itself, a reason to re-run any tier. Section 57's "Do Not
Mark Work Verified Without Tests," section 75's "Do Not Hide Failed Tests" and section 76's
"Do Not Invent Completion" remain fully in force at every tier — this section changes *when*
and *how much* testing runs, never whether a genuine result is required before claiming success.

---

# 103. Functional Slice Is the Normal Unit of Work

The normal unit of implementation is a coherent, demonstrable functional slice, not an isolated
small edit considered on its own.

```text
Identify the next approved functional slice
      ↓
Review its dependencies and acceptance criteria
      ↓
Plan the implementation sequence
      ↓
Implement the necessary components
      ↓
Perform early focused checks only when section 101 risk applies
      ↓
Complete internal integration
      ↓
Run Level 2 verification at the slice boundary (section 102)
      ↓
Update progress/evidence records (section 104, section 63)
      ↓
Continue to the next authorized slice
```

Do not require a full testing cycle after every minor task inside a slice.

Do not expand an approved work package merely to assemble a larger implementation batch.

When completing a slice would require authorization beyond the currently approved scope, stop at
that boundary and record what remains, per section 74.

---

# 104. Verification Evidence Reuse

Maintain reusable verification evidence in
`docs/project-management/10-verification-evidence-register.md`.

Before re-running a check, determine whether existing evidence still applies:

```text
Previously passed and still applicable
Previously failed
Invalidated by a relevant change
Not yet verified
Due for a scheduled or mandatory reassessment
```

Evidence remains valid only while its recorded inputs are unchanged:

```text
Source revision / change fingerprint
Test code and configuration fingerprint
Dependency / artifact fingerprint
Verification environment
```

A new agent session, by itself, is not a trigger to re-run a check whose evidence remains valid.

Never present reused historical evidence as a fresh execution. Never hide a previously failed
check or an outstanding risk by citing unrelated evidence as if it covered the gap.

When change impact on existing evidence cannot be determined reliably, choose the conservative
option and re-verify rather than assume validity.

---

# 105. Grype and Playwright Execution Discipline

These two tools are the most commonly over-run during ordinary implementation. Apply section 102's
tiers explicitly to each.

**Grype** — re-scan only when:

```text
A dependency changed
A container image or build artifact changed
The scanner configuration changed
A newly relevant advisory applies to an existing finding
A scheduled or release-gated scan is due
```

Do not re-scan an unchanged image merely because unrelated source code changed elsewhere in the
repository. CI already scans every push/pull request; prefer that scheduled run over a redundant
interactive one during ordinary implementation. Unchanged dependencies are not permanently safe —
preserve the existing periodic/release re-scan regardless of code activity (section 50 is unchanged).

**Playwright** — select tests by the affected journey, not the whole suite, during implementation:

```text
Level 1: no Playwright run
Level 2: the journeys the completed slice actually touches
Level 3: broader relevant regression across the milestone
Level 4: the full required suite
```

Do not run the full suite after a small, non-browser-facing change. Run it in full before a
release or major milestone, and whenever a change could plausibly affect a shared component
(routing, auth, layout) used across many journeys. Section 49 is unchanged: important browser
journeys still require Playwright + Chromium coverage — this section governs *when* the suite
runs during implementation, not whether the coverage exists.

---

# 106. Final Principle

> **Implement the documented platform incrementally, preserve domain authority, reuse existing foundations, test what you build at the right tier, record meaningful changes, and leave the repository in a state that another competent developer or agent can understand and continue.**
