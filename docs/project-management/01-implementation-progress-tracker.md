# IMPLEMENTATION PROGRESS TRACKER & DELIVERY DOCUMENTATION GOVERNANCE

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Implementation Progress Tracker & Delivery Documentation Governance  
**Version:** 1.0  
**Status:** Project Execution Baseline  
**Purpose:** Track implementation progress and define mandatory project-execution records  
**Applies To:** Human Developers, AI Coding Agents, Technical Leads, Architects, QA Engineers, DevOps/Infrastructure Engineers  
**Related Documents:** Implementation Roadmap, Requirements Traceability Matrix, Testing & QA Strategy, Architecture Documents 01–18

---

# 1. Purpose

This document defines how implementation progress must be tracked once development of the platform begins.

It also establishes a mandatory rule:

> **Developers and implementation agents must create and maintain project-execution records while implementing the system.**

Implementation must not rely only on:

- chat history;
- developer memory;
- Git commits;
- pull-request descriptions;
- issue comments;
- informal conversations.

Important implementation knowledge must be preserved in structured project documentation.

---

# 2. Why This Document Exists

The architecture defines:

```text
WHAT should be built
WHY it should exist
WHO owns each capability
HOW services interact
```

The Implementation Roadmap defines:

```text
WHEN major capabilities should be built
and
IN WHAT ORDER
```

The Requirements Traceability Matrix defines:

```text
Requirement
   ↓
Domain
   ↓
Service
   ↓
API / Event
   ↓
Test
```

This document answers:

```text
Where are we now?
What has been completed?
What changed?
What remains?
What is blocked?
What risks have appeared?
What decisions were made?
What must the next developer know?
```

---

# 3. Mandatory Developer / Agent Rule

Any developer or AI coding agent working on implementation must review relevant architecture documentation before making significant changes.

During implementation, the responsible developer/agent must also update the appropriate execution documentation.

The expected cycle is:

```text
Read Architecture
      ↓
Read Current Progress
      ↓
Read Phase Notes
      ↓
Review Risks / Blockers
      ↓
Implement
      ↓
Test
      ↓
Record Changes
      ↓
Update Progress
      ↓
Record Decisions / Risks
      ↓
Hand Off Clearly
```

---

# 4. Required Project Execution Documentation

The following project-management documents shall exist during implementation:

```text
docs/project-management/

01-implementation-progress-tracker.md
02-phase-notes/
03-risk-register.md
04-issue-blocker-register.md
05-change-register.md
06-release-readiness-checklists/
```

Architecture decisions shall be maintained separately:

```text
docs/adr/
```

---

# 5. Responsibility for Creating These Documents

These files do not all need to be manually prepared before development starts.

Instead:

> **The developer or implementation agent shall create a required tracking document when the project reaches the point where that document is needed, if it does not already exist.**

For example:

```text
Developer starts Phase 1
      ↓
Phase 1 notes file does not exist
      ↓
Developer creates it
```

Similarly:

```text
New implementation risk discovered
      ↓
Risk Register does not exist
      ↓
Developer creates it
      ↓
Risk recorded
```

---

# 6. Existing Documents Must Be Updated, Not Duplicated

Before creating a project-management document, the developer/agent must check whether it already exists.

If it exists:

```text
Update Existing Document
```

Do not create:

```text
risk-register-new.md
risk-register-v2.md
risk-register-final.md
risk-register-final-final.md
```

The repository should maintain one authoritative register.

---

# 7. Implementation Progress Tracker

The central execution file shall be:

```text
docs/project-management/
01-implementation-progress-tracker.md
```

Its purpose is to provide a current overview of implementation status.

---

# 8. Progress Tracker Responsibilities

The tracker should show:

- current implementation phase;
- overall milestone;
- services involved;
- completed capabilities;
- work in progress;
- planned next work;
- blocked work;
- relevant requirement IDs;
- test status;
- important dependencies;
- current risks;
- associated phase notes.

---

# 9. Progress Status Values

Use consistent status values.

Recommended:

```text
NOT_STARTED
PLANNED
IN_PROGRESS
BLOCKED
IMPLEMENTED
VERIFIED
DEFERRED
```

Meaning:

### NOT_STARTED

No implementation work has begun.

### PLANNED

The capability has been prepared for implementation.

### IN_PROGRESS

Implementation is actively underway.

### BLOCKED

Work cannot continue until a blocker is resolved.

### IMPLEMENTED

Code exists, but complete verification may still be pending.

### VERIFIED

Implementation and required tests have passed.

### DEFERRED

Work has intentionally been postponed.

---

# 10. Main Implementation Phase Tracker

Initial tracker:

| Phase | Capability | Status |
|---|---|---|
| Phase 0 | Existing Foundation Alignment | PLANNED |
| Phase 1 | Learner + Curriculum + Library | NOT_STARTED |
| Phase 2 | Learning + Practice + Revision | NOT_STARTED |
| Phase 3 | Assessment | NOT_STARTED |
| Phase 4 | Learner Progress & Evidence | NOT_STARTED |
| Phase 5 | AI & RAG | NOT_STARTED |
| Phase 6 | Organisation / Teacher / Coaching Maturity | NOT_STARTED |
| Phase 7 | Notifications / Audit / Analytics / Operational Maturity | NOT_STARTED |
| Phase 8 | Virtual Laboratory Foundation | DEFERRED |
| Phase 9 | Virtual Laboratory Expansion | DEFERRED |
| Phase 10 | Commercial Access | DEFERRED |

---

# 11. Phase 0 — Existing Foundation Alignment

## Objective

Reuse and align:

```text
API Gateway
Discovery Service
Authentication Service
Infrastructure Baseline
```

rather than rebuilding them.

### Initial Status

```text
PLANNED
```

---

# 12. Phase 0 Work Items

| Item | Status | Notes |
|---|---|---|
| Review existing API Gateway | PLANNED | Verify platform route model |
| Review Discovery Service | PLANNED | Reuse Eureka |
| Review Authentication Service | PLANNED | Add education-specific roles/permissions |
| Review infrastructure baseline | PLANNED | Reuse compatible infrastructure |
| Validate PostgreSQL strategy | PLANNED | One DB, schema per service |
| Validate Kafka setup | PLANNED | Event-driven integration |
| Configure OpenTelemetry | PLANNED | Distributed telemetry |
| Configure Jaeger | PLANNED | Trace visualisation |
| Configure linting | PLANNED | All codebases |
| Configure Grype scanning | PLANNED | Images/dependencies |
| Define NVD/CVE investigation process | PLANNED | Vulnerability review |
| Verify Maven dependency analysis | PLANNED | Java dependency investigation |
| Establish Playwright | PLANNED | Browser testing |
| Establish Chromium test runtime | PLANNED | Initial Playwright browser |

---

# 13. Phase 0 Completion Criteria

Phase 0 may be marked:

```text
VERIFIED
```

only when:

- existing Gateway has been reviewed and aligned;
- Discovery is working;
- Authentication has required roles/permissions;
- infrastructure baseline works for this project;
- PostgreSQL is available;
- Kafka is available;
- tracing works;
- Jaeger displays traces;
- CI quality checks work;
- dependency/security scanning works;
- at least one service can register, route and communicate successfully.

---

# 14. Phase 1 — Learner + Curriculum + Library

Status initially:

```text
NOT_STARTED
```

Required capabilities:

```text
learner-service
curriculum-service
library-service
```

plus frontend work.

---

# 15. Phase 1 Work Items

| Item | Status |
|---|---|
| Learner Profile | NOT_STARTED |
| Learner Preferences | NOT_STARTED |
| Learner Status | NOT_STARTED |
| Curriculum Framework | NOT_STARTED |
| Subject | NOT_STARTED |
| Topic | NOT_STARTED |
| Concept | NOT_STARTED |
| Learning Outcome | NOT_STARTED |
| Concept Relationships | NOT_STARTED |
| Resource Catalogue | NOT_STARTED |
| Resource Mapping | NOT_STARTED |
| Object Storage Integration | NOT_STARTED |
| Digital Reader | NOT_STARTED |
| Reading Position | NOT_STARTED |
| Bookmarks | NOT_STARTED |
| Highlights | NOT_STARTED |
| Annotations | NOT_STARTED |
| Learner frontend foundation | NOT_STARTED |

---

# 16. Phase 1 Critical Verification

Required Playwright journey:

```text
Login
   ↓
Learner Profile
   ↓
Browse Subject
   ↓
Open Concept
   ↓
Find Resource
   ↓
Read
   ↓
Bookmark
   ↓
Return Later
   ↓
Resume Reading
```

The learner must have:

```text
No School Membership
```

for this test.

---

# 17. Phase 2 — Learning + Practice + Revision

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Learning Goal
Learning Activity
Learning Session
Practice
Feedback
Revision
```

---

# 18. Phase 2 Critical Requirement

The following must work:

```text
Learner
   ↓
Independent Learning Activity
```

with:

```text
organisationId = null
coachRelationshipId = null
```

---

# 19. Phase 3 — Assessment

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Question Bank
Questions
Assessment
Submission
Marking
Results
```

---

# 20. Phase 3 Verification

Required E2E:

```text
Start Assessment
      ↓
Answer
      ↓
Autosave
      ↓
Submit
      ↓
Mark
      ↓
View Result
```

---

# 21. Phase 4 — Learner Progress

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Evidence
Concept Progress
Learning Gaps
Recommendations
Progress History
```

---

# 22. Phase 4 Critical Verification

Verify:

```text
Practice
+
Assessment
+
Revision
      ↓
Evidence
      ↓
Progress
```

while preserving:

```text
Source Evidence
≠
Derived Interpretation
```

---

# 23. Phase 5 — AI & RAG

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Explain
Simplify
Example
Hint
Guided Reasoning
RAG
Learner Explanation Analysis
```

---

# 24. Phase 5 Verification

AI must satisfy:

```text
Trusted Source
      ↓
Authorised Retrieval
      ↓
Grounded Context
      ↓
AI Explanation
```

and:

```text
AI Analysis
≠
Mastery Decision
```

---

# 25. Phase 6 — Organisation / Teacher / Coaching

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Organisation
Membership
Academic Structure
Learner Enrolment
Educator Assignment
Coaching Relationship
Relationship Scope
Study Groups
```

---

# 26. Phase 6 Verification

Create one learner with:

```text
School A
+
Private Mathematics Tutor
+
Personal Learning
```

and verify each context remains appropriately isolated.

---

# 27. Phase 7 — Operational Maturity

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Notifications
Audit
Analytics
Operational Monitoring
```

---

# 28. Phase 8 — Virtual Laboratory Foundation

Initial:

```text
DEFERRED
```

It becomes active after core platform capabilities are sufficiently stable.

Initial capabilities:

```text
Experiment
Experiment Version
Equipment
Materials
Variables
Procedure
Scientific Model
Simulation
Attempt
Observation
Measurement
```

---

# 29. Phase 9 — Laboratory Expansion

Initial:

```text
DEFERRED
```

Possible capabilities:

```text
Guided Mode
Independent Mode
Practice Mode
Assessment Mode
Experiment Governance
Additional Subjects
Authoring Tools
```

---

# 30. Phase 10 — Commercial Access

Initial:

```text
DEFERRED
```

This phase must remain deferred until product value is validated.

Potential future capabilities:

```text
Customer Account
Plan
Subscription
Entitlement
Billing Integration
```

---

# 31. Phase Notes

Each active implementation phase must have its own notes file.

Structure:

```text
docs/project-management/
02-phase-notes/
```

Examples:

```text
phase-00-foundation-alignment.md
phase-01-learner-curriculum-library.md
phase-02-learning-practice-revision.md
phase-03-assessment.md
phase-04-learner-progress.md
phase-05-ai-rag.md
phase-06-organisation-coaching.md
phase-07-operational-maturity.md
phase-08-virtual-laboratory-foundation.md
```

---

# 32. Mandatory Phase Note Creation Rule

When work begins on a phase:

```text
Phase Status
NOT_STARTED
      ↓
IN_PROGRESS
```

the responsible developer/agent must ensure its phase-notes file exists.

If not:

```text
Create It
```

---

# 33. Phase Notes Template

Each phase note should include:

```text
Phase
Started
Current Status
Objective
Requirements
Services
Completed Work
Current Work
Implementation Notes
Architecture Deviations
Problems Encountered
Risks Discovered
Decisions Made
Tests Added
Known Limitations
Next Actions
```

---

# 34. Example Phase Note Header

```markdown
# Phase 1 — Learner, Curriculum & Library

Status: IN_PROGRESS

Started:
2026-XX-XX

Requirements:
SR-LRN-001
SR-CUR-001
SR-LIB-001
...
```

---

# 35. Phase Notes Must Record Reality

Phase notes should describe what actually happened during implementation.

They should not simply copy the architecture document.

Examples worth recording:

```text
Initial model was insufficient because...
Kafka event required an additional field because...
Existing Gateway required modification because...
Database index was added because...
Original assumption proved incorrect because...
```

---

# 36. Risk Register

Required file:

```text
docs/project-management/
03-risk-register.md
```

---

# 37. Developer / Agent Risk Responsibility

Whenever a developer or agent identifies something that could materially threaten:

- scope;
- security;
- performance;
- schedule;
- architecture;
- data integrity;
- educational correctness;
- scientific correctness;
- maintainability;

it must be recorded in the Risk Register.

Do not leave the risk only in comments or chat.

---

# 38. Risk Record Structure

Each risk should contain:

```text
Risk ID
Date Identified
Title
Description
Category
Probability
Impact
Severity
Affected Phase
Affected Requirements
Mitigation
Contingency
Owner
Status
```

---

# 39. Risk IDs

Use:

```text
RISK-001
RISK-002
RISK-003
...
```

---

# 40. Risk Categories

Potential categories:

```text
ARCHITECTURE
SECURITY
PRIVACY
DATA
PERFORMANCE
INFRASTRUCTURE
DEPENDENCY
AI
EDUCATIONAL
SCIENTIFIC
SCHEDULE
SCOPE
COST
```

---

# 41. Risk Status

Use:

```text
OPEN
MITIGATING
ACCEPTED
RESOLVED
MATERIALISED
```

---

# 42. Initial Known Risks

The Risk Register should begin with known risks such as:

| ID | Risk |
|---|---|
| RISK-001 | Platform drifts toward school-centric architecture |
| RISK-002 | Excessive microservice creation increases complexity |
| RISK-003 | Cross-schema database access creates coupling |
| RISK-004 | Backend services introduce synchronous REST chains |
| RISK-005 | AI produces insufficiently grounded educational answers |
| RISK-006 | Learner privacy leaks across educational contexts |
| RISK-007 | Kafka consumer lag causes stale access relationships |
| RISK-008 | Existing reusable infrastructure contains assumptions from prior projects |
| RISK-009 | Virtual Laboratory scientific models contain incorrect behaviour |
| RISK-010 | Commercial work distracts from solving the educational problem |

---

# 43. Issue / Blocker Register

Required:

```text
docs/project-management/
04-issue-blocker-register.md
```

A risk is something that may happen.

A blocker is something that is currently preventing or materially delaying work.

---

# 44. Blocker Record

Use:

```text
BLOCK-001
```

with:

```text
Title
Description
Phase
Affected Component
Date Opened
Owner
Impact
Required Resolution
Status
Resolved Date
Resolution Notes
```

---

# 45. Blocker Status

Use:

```text
OPEN
INVESTIGATING
WAITING
RESOLVED
```

---

# 46. Examples of Blockers

```text
Kafka authentication preventing service startup
```

```text
Existing Gateway filter incompatible with new token claim
```

```text
Curriculum dataset unavailable for current development task
```

```text
Scientific validation missing for experiment model
```

---

# 47. Change Register

Required:

```text
docs/project-management/
05-change-register.md
```

---

# 48. Purpose of Change Register

The Change Register tracks deliberate changes to:

- requirements;
- architecture;
- service boundaries;
- API contracts;
- Kafka events;
- database architecture;
- roadmap;
- scope.

---

# 49. Change Record

Use:

```text
CHG-001
```

with:

```text
Date
Requested Change
Reason
Affected Documents
Affected Requirements
Affected Services
Decision
Approved By / Decision Owner
Implementation Status
```

---

# 50. Change vs ADR

A Change Register answers:

> **What changed?**

An ADR answers:

> **Why was an important architectural decision made?**

A change may therefore reference an ADR.

---

# 51. Architecture Decision Records

Directory:

```text
docs/adr/
```

---

# 52. Developer / Agent ADR Rule

A developer or agent must create an ADR when making a significant architectural decision not already settled by the architecture documents.

Examples:

```text
Changing messaging serialization format
Introducing Redis
Extracting a new microservice
Moving a schema to another database
Introducing a dedicated vector database
Changing authentication/token architecture
Extracting simulation execution from Laboratory
```

---

# 53. Do Not Create ADRs for Trivial Decisions

An ADR is not required for:

```text
Rename local variable
Adjust button spacing
Small refactor
Fix obvious bug
```

Use ADRs for decisions with meaningful architectural consequences.

---

# 54. ADR Naming

Recommended:

```text
ADR-001-kafka-for-backend-integration.md
ADR-002-schema-per-service.md
ADR-003-learner-independent-of-organisation.md
```

---

# 55. ADR Structure

Each ADR should include:

```text
Title
Status
Date
Context
Decision
Alternatives Considered
Consequences
Affected Components
Related Requirements
Related Documents
```

---

# 56. Existing Architecture Decisions

Some decisions already exist and may eventually be formalised as ADRs:

```text
Kafka for normal backend integration
One PostgreSQL database with schema-per-service initially
Learner identity independent of organisation
Organisation Service rather than School Service
AI non-authoritative
Transactional outbox
2D-first Laboratory
Subscription deferred
Reuse existing Gateway/Discovery/Authentication
```

---

# 57. Release Readiness Checklists

Directory:

```text
docs/project-management/
06-release-readiness-checklists/
```

---

# 58. Release Checklist Creation Rule

Before declaring a significant phase or release complete, the responsible developer/agent must create or update the relevant readiness checklist.

Examples:

```text
phase-01-readiness.md
phase-02-readiness.md
pilot-01-readiness.md
laboratory-pilot-readiness.md
```

---

# 59. Generic Release Readiness Criteria

A release checklist should consider:

```text
Required capabilities implemented
Unit tests passing
Integration tests passing
Kafka contracts validated
Database migrations validated
Playwright critical journeys passing
Chromium tests passing
Grype scan reviewed
Critical CVEs addressed
Maven dependency issues reviewed
OpenTelemetry functioning
Jaeger traces visible
No unresolved critical blocker
Known risks reviewed
Documentation updated
```

---

# 60. Phase Completion Rule

A developer/agent must not mark a phase:

```text
VERIFIED
```

merely because implementation code exists.

The phase must satisfy its:

- functional requirements;
- architecture requirements;
- critical tests;
- documentation requirements.

---

# 61. Required End-of-Phase Update

Before closing a phase, update:

```text
Implementation Progress Tracker
Phase Notes
Risk Register
Issue / Blocker Register
Change Register
ADRs where applicable
Release Readiness Checklist
Requirements Traceability Status
```

---

# 62. Developer Handoff Rule

If a developer or agent stops work before a phase is complete, they must leave enough information for another developer to continue.

The handoff must include:

```text
What was completed
What is currently in progress
What remains
What is blocked
Important files changed
Important architectural decisions
Tests currently passing/failing
Known risks
Recommended next action
```

---

# 63. No Hidden Implementation State

This project should avoid the situation:

```text
Only Developer A knows
why something works this way.
```

Important implementation knowledge must live in:

```text
Code
+
Tests
+
Documentation
+
ADR / Phase Notes where appropriate
```

---

# 64. Agent Startup Procedure

When an AI coding agent begins a substantial implementation task, it should first review:

```text
Relevant architecture document
Implementation Roadmap
Requirements Traceability Matrix
Current Progress Tracker
Current Phase Notes
Risk Register
Open Blockers
Relevant ADRs
```

before changing architecture-sensitive code.

---

# 65. Agent Completion Procedure

After completing meaningful implementation work, the agent should:

```text
Run Tests
      ↓
Review Quality Gates
      ↓
Update Progress Tracker
      ↓
Update Phase Notes
      ↓
Record New Risks
      ↓
Record Blockers
      ↓
Record Architecture Decisions
      ↓
Record Changes
      ↓
Provide Handoff / Next Action
```

---

# 66. Agent Must Not Invent Completion

An implementation agent must not mark:

```text
VERIFIED
```

unless required verification actually ran successfully.

If tests were not run:

```text
IMPLEMENTED
```

may be appropriate.

Not:

```text
VERIFIED
```

---

# 67. Agent Must Record Partial Completion

If work is incomplete:

```text
Status = IN_PROGRESS
```

and document exactly what remains.

Do not hide incomplete work by using broad statements such as:

```text
Mostly complete
```

without details.

---

# 68. Agent Must Record Deviations

If implementation differs from architecture:

```text
Architecture says X
Implementation requires Y
```

the developer/agent must not silently implement Y.

Instead:

```text
Record Change
      ↓
Assess Impact
      ↓
Create ADR if architectural
      ↓
Update architecture document if approved
```

---

# 69. Progress Tracker Per-Service Section

The main tracker should also contain a service summary.

Initial structure:

| Service | Type | Status |
|---|---|---|
| API Gateway | Existing reusable | REVIEW_REQUIRED |
| Discovery Service | Existing reusable | REVIEW_REQUIRED |
| Authentication Service | Existing reusable | REVIEW_REQUIRED |
| Learner Service | New | NOT_STARTED |
| Organisation Service | New | NOT_STARTED |
| Curriculum Service | New | NOT_STARTED |
| Library Service | New | NOT_STARTED |
| Learning Service | New | NOT_STARTED |
| Assessment Service | New | NOT_STARTED |
| Learner Progress Service | New | NOT_STARTED |
| AI Service | New | NOT_STARTED |
| Notification Service | New | NOT_STARTED |
| Analytics Service | New | NOT_STARTED |
| Audit Service | New | NOT_STARTED |
| Laboratory Service | Future | DEFERRED |
| Subscription Service | Future | DEFERRED |

---

# 70. Existing Foundation Status

Existing services should use:

```text
REVIEW_REQUIRED
```

before adoption into this project.

They should later become:

```text
ALIGNED
```

or:

```text
MODIFICATION_REQUIRED
```

before final verification.

---

# 71. Existing API Gateway Tracking

Record:

```text
Existing Version
Changes Required
Routes Added
Security Changes
Telemetry Changes
Tests Added
Regression Result
```

---

# 72. Existing Authentication Tracking

Record:

```text
Existing Version
Roles Added
Permissions Added
Token Changes
Security Changes
Tests Added
Regression Result
```

---

# 73. Existing Discovery Tracking

Record:

```text
Existing Version
Service Naming Changes
Registration Changes
Health Changes
Tests Added
Regression Result
```

---

# 74. Existing Infrastructure Tracking

Record:

```text
Existing Baseline Version
Kafka Changes
PostgreSQL Changes
Observability Changes
CI/CD Changes
Security Changes
Container Changes
```

---

# 75. Tooling Progress Section

The tracker should contain a quality-tooling section.

Initial:

| Tool | Status |
|---|---|
| Linting | PLANNED |
| Playwright | PLANNED |
| Chromium | PLANNED |
| Grype | PLANNED |
| NVD vulnerability review process | PLANNED |
| Maven Dependency Tree review process | PLANNED |
| OpenTelemetry | PLANNED |
| Jaeger | PLANNED |

---

# 76. Tooling Verification

Tooling should eventually move to:

```text
VERIFIED
```

only when it is actually integrated and working.

Example:

```text
OpenTelemetry
→ traces generated

Jaeger
→ traces visible

Playwright
→ test runs against application

Grype
→ scan runs in CI
```

---

# 77. Current Milestone Field

The top of the Progress Tracker should contain:

```text
Current Phase:
Phase 0

Current Milestone:
Foundation Alignment

Overall Status:
PLANNED

Primary Next Action:
Review reusable platform foundations
```

This should always reflect reality.

---

# 78. Last Updated Field

Every project-management register should contain:

```text
Last Updated
```

so developers know whether the record is current.

---

# 79. Updated By Field

Where useful:

```text
Updated By:
Developer / Agent / Team
```

may be recorded.

Do not rely on this as the sole audit mechanism; Git history also provides change history.

---

# 80. Requirement References

Phase work should reference requirement IDs from the Requirements Traceability Matrix.

Example:

```text
Phase 1

Requirements:
SR-LRN-001
SR-LRN-002
SR-CUR-001
SR-LIB-001
...
```

---

# 81. Progress Must Remain Evidence-Based

Do not estimate phase completion merely by:

```text
number of files created
```

or:

```text
number of endpoints written
```

Completion should reflect working capabilities.

---

# 82. No False Percentage Precision

Avoid statements such as:

```text
Phase is 73.4% complete
```

unless there is an actual defined calculation.

Status and completed work are usually more useful.

---

# 83. Recommended Progress Summary

Prefer:

```text
Phase 1 — IN_PROGRESS

Completed:
- Learner profile
- Subject browsing

In Progress:
- Resource catalogue

Blocked:
- None

Next:
- Digital reader
```

---

# 84. Risk Escalation

If a risk becomes an actual problem:

```text
RISK
  ↓
MATERIALISED
```

and if it blocks progress, create:

```text
BLOCK
```

linked back to the Risk ID.

---

# 85. Change Escalation

If a change impacts core architecture:

```text
Change Register
      ↓
ADR
      ↓
Architecture Documentation Update
```

may all be required.

---

# 86. Traceability Update

If implementation alters requirements or their mapping:

```text
Requirements Traceability Matrix
```

must be updated.

---

# 87. Documentation Is Part of Implementation

For this project:

```text
Implementation
≠
Code Only
```

Implementation means:

```text
Code
+
Tests
+
Operational Configuration
+
Execution Documentation
```

where relevant.

---

# 88. Initial Project Management Structure

The repository should eventually contain:

```text
docs/
│
├── platform/
│   └── architecture documents
│
├── project-management/
│   ├── 01-implementation-progress-tracker.md
│   │
│   ├── 02-phase-notes/
│   │   ├── phase-00-foundation-alignment.md
│   │   ├── phase-01-learner-curriculum-library.md
│   │   ├── phase-02-learning-practice-revision.md
│   │   ├── phase-03-assessment.md
│   │   ├── phase-04-learner-progress.md
│   │   ├── phase-05-ai-rag.md
│   │   ├── phase-06-organisation-coaching.md
│   │   ├── phase-07-operational-maturity.md
│   │   └── phase-08-virtual-laboratory-foundation.md
│   │
│   ├── 03-risk-register.md
│   ├── 04-issue-blocker-register.md
│   ├── 05-change-register.md
│   │
│   └── 06-release-readiness-checklists/
│
└── adr/
    ├── ADR-001-...
    └── ADR-002-...
```

---

# 89. Initial Creation Strategy

Do not necessarily create dozens of empty files immediately.

At project start, create:

```text
01-implementation-progress-tracker.md
03-risk-register.md
04-issue-blocker-register.md
05-change-register.md
```

Then create:

```text
phase notes
release checklists
ADRs
```

as implementation reaches them.

---

# 90. Progress Tracker Is Always Required

Unlike phase-specific files, the central:

```text
01-implementation-progress-tracker.md
```

should exist from the beginning of implementation.

It is the primary project execution overview.

---

# 91. Initial Progress Tracker State

At the start of implementation:

```text
Current Phase:
Phase 0

Current Milestone:
Foundation Alignment

Status:
PLANNED
```

Existing foundations:

```text
API Gateway               REVIEW_REQUIRED
Discovery Service         REVIEW_REQUIRED
Authentication Service    REVIEW_REQUIRED
Infrastructure Baseline   REVIEW_REQUIRED
```

---

# 92. Initial Next Actions

The initial tracker should list:

```text
1. Review existing API Gateway.
2. Review existing Discovery Service.
3. Review existing Authentication Service.
4. Review existing infrastructure.
5. Compare against current platform architecture.
6. Record required modifications.
7. Create Phase 0 notes.
8. Begin foundation alignment.
```

---

# 93. Repository Instruction for Future Agents

A repository-level instruction should tell implementation agents:

> Before performing significant implementation work, read the architecture documents relevant to the task, the Implementation Roadmap, the Requirements Traceability Matrix, the current Implementation Progress Tracker, current Phase Notes, open Risks, open Blockers and relevant ADRs.

And:

> After significant implementation work, update the applicable project-execution records before considering the task complete.

---

# 94. Prohibited Agent Behaviour

Implementation agents should not:

- silently change architecture;
- create duplicate project registers;
- mark untested functionality as verified;
- ignore open blockers;
- hide failed tests;
- delete unresolved risks because they are inconvenient;
- implement deferred commercial functionality without requirement change;
- rebuild reusable infrastructure without justification;
- create new microservices without architectural reasoning.

---

# 95. Required Agent Behaviour

Implementation agents should:

- preserve architectural boundaries;
- document meaningful changes;
- create regression tests;
- update progress;
- record risks;
- record blockers;
- write ADRs when necessary;
- maintain requirement traceability;
- leave clear implementation handoffs.

---

# 96. Final Delivery Governance Model

The complete execution loop is:

```text
Architecture
     ↓
Requirements
     ↓
Roadmap
     ↓
Progress Tracker
     ↓
Implementation
     ↓
Testing
     ↓
Phase Notes
     ↓
Risks / Blockers
     ↓
Changes / ADRs
     ↓
Readiness Check
     ↓
Verified Milestone
     ↓
Next Phase
```

---

# 97. Final Principle

The project should never reach a state where:

> **The software exists, but nobody can clearly explain what has been completed, what changed, what remains, what is risky, or why important decisions were made.**

Developers and implementation agents therefore share responsibility not only for writing code but also for preserving the implementation history.

The operating rule is:

```text
Before Work
   ↓
Understand Current State

During Work
   ↓
Implement + Test + Record

After Work
   ↓
Update Progress + Risks + Decisions + Handoff
```

The final requirement is:

> **Every significant implementation phase must leave behind enough structured documentation that another competent developer or agent can understand the current state of the system, identify completed and outstanding work, understand known risks and decisions, and continue implementation without relying on undocumented knowledge.**