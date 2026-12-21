# IMPLEMENTATION ROADMAP

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Implementation Roadmap
**Version:** 1.0
**Status:** Implementation Planning Baseline
**Implementation Model:** Incremental capability delivery built on reusable platform foundations
**Existing Reusable Foundations:** API Gateway, Discovery Service, Authentication Service, Infrastructure Baseline
**Primary Backend:** Java Spring Boot
**Frontend:** Next.js
**AI Service:** Python
**Messaging:** Apache Kafka
**Database:** PostgreSQL
**Observability:** OpenTelemetry + Jaeger
**Testing:** Linting, Playwright, Chromium, Grype, NVD, Maven Dependency Tree
**Commercial Access:** Deferred
**Virtual Laboratory:** Later major capability after core educational workflows are proven

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines the recommended implementation sequence for the Learner-Centred Digital Education and Knowledge Platform.

It converts the architecture into an executable development path.

The roadmap defines:

- where implementation begins;
- which existing services are reused;
- which services are modified;
- which new services are created first;
- how capabilities are introduced incrementally;
- which vertical slices should be completed before expanding;
- when AI should be introduced;
- when learner-progress intelligence should be introduced;
- when coaching and organisation capabilities should mature;
- when the Virtual Laboratory should begin;
- when commercial-access infrastructure should be considered;
- what quality gates apply throughout implementation.

The core roadmap principle is:

> **Build complete learner-facing value in vertical slices rather than implementing every service horizontally before the platform becomes useful.**

---

# 2. Existing Starting Point

The project does not begin from zero.

The following already exist and are reusable:

```text
API Gateway Service
Discovery Service
Authentication Service
Infrastructure Baseline
```

These have been used in previous projects and should therefore be treated as established engineering assets.

The initial implementation task is:

```text
Reuse
  ↓
Review
  ↓
Align
  ↓
Regression Test
  ↓
Extend
```

not:

```text
Delete
  ↓
Rebuild everything
```

---

# 3. Existing Foundation Strategy

Each existing reusable component should be evaluated against this platform's architecture.

The decision for each capability is:

```text
Already suitable
    ↓
Reuse unchanged

Partially suitable
    ↓
Modify and regression test

Not suitable
    ↓
Replace only the incompatible part
```

This avoids unnecessary foundational work.

---

# 4. Existing API Gateway

The current Gateway becomes the platform's external API entry point.

Review and align it for:

```text
/api/v1/auth/**
/api/v1/learners/**
/api/v1/organisations/**
/api/v1/curriculum/**
/api/v1/library/**
/api/v1/learning/**
/api/v1/assessments/**
/api/v1/progress/**
/api/v1/ai/**
/api/v1/notifications/**
/api/v1/analytics/**
/api/v1/audit/**
```

Future:

```text
/api/v1/laboratory/**
```

Commercial subscription routes remain deferred.

---

# 5. Existing Discovery Service

The existing Discovery Service should continue to provide service registration/discovery.

Required alignment includes:

```text
service naming
health registration
multiple instances
Gateway integration
failure behaviour
```

No new discovery implementation is needed unless there is a demonstrated limitation.

---

# 6. Existing Authentication Service

Authentication is already mature.

Implementation should build around it rather than recreate identity.

Review:

```text
User
Role
Permission
Authentication
Token
Account Lifecycle
```

Add only platform-specific:

- roles;
- permissions;
- policy mappings;
- token claims where genuinely needed.

---

# 7. Existing Infrastructure

Review current infrastructure for:

```text
Docker / container setup
PostgreSQL
Kafka
CI/CD
Secrets
Environment configuration
Logging
OpenTelemetry
Jaeger
Security scanning
```

Preserve reusable components.

---

# 8. Implementation Philosophy

Implementation should optimise for:

```text
Usable Learner Value
      ↓
Feedback
      ↓
Architectural Validation
      ↓
Next Capability
```

rather than:

```text
Build all microservices
      ↓
Wait months
      ↓
Attempt first complete user journey
```

---

# 9. Build Vertical Slices

A vertical slice crosses:

```text
Frontend
   ↓
Gateway
   ↓
Service
   ↓
Database
   ↓
Kafka
   ↓
Supporting consumer where needed
```

and ends in a real user outcome.

Example:

```text
Learner
  ↓
Choose Subject
  ↓
Find Resource
  ↓
Read
  ↓
Save Reading Position
```

This is more valuable than separately implementing:

```text
all database tables
all Kafka topics
all empty services
```

without a usable workflow.

---

# 10. Roadmap Overview

Recommended major phases:

```text
Phase 0
Existing Foundation Alignment

Phase 1
Learner + Curriculum + Library Foundations

Phase 2
Core Learning Experience

Phase 3
Assessment

Phase 4
Learner Progress & Evidence

Phase 5
AI & RAG

Phase 6
Organisation / Teacher / Coaching Maturity

Phase 7
Analytics, Notifications & Operational Maturity

Phase 8
Virtual Laboratory Foundations

Phase 9
Virtual Laboratory Expansion

Phase 10
Commercial Access — only after product value is validated
```

The phases are capability stages, not strict calendar deadlines.

---

# 11. Phase 0 — Foundation Alignment

## Goal

Prepare the reusable platform foundation for this education project.

---

# 12. Phase 0 Components

Existing:

```text
API Gateway
Discovery Service
Authentication Service
Infrastructure
```

New supporting configuration may include:

```text
PostgreSQL schema structure
Kafka topic conventions
OpenTelemetry
Jaeger
CI quality gates
```

---

# 13. Phase 0 Tasks — Gateway

Review:

```text
API versioning
route configuration
authentication filters
correlation IDs
CORS
rate limiting
error handling
service discovery
OpenTelemetry
```

Add the route skeleton for the new domains.

---

# 14. Phase 0 Tasks — Authentication

Define platform roles.

Initial candidates:

```text
PLATFORM_ADMIN
ORGANISATION_ADMIN
TEACHER
TUTOR
LEARNER
CONTENT_MANAGER
```

Potential later:

```text
PARENT_GUARDIAN
LABORATORY_AUTHOR
LABORATORY_REVIEWER
```

---

# 15. Phase 0 Permissions

Define baseline permissions such as:

```text
LEARNER:VIEW_SELF
LEARNER:MANAGE_SELF

CURRICULUM:VIEW
CURRICULUM:MANAGE

LIBRARY:READ
LIBRARY:MANAGE

LEARNING:PARTICIPATE
LEARNING:ASSIGN

ASSESSMENT:TAKE
ASSESSMENT:CREATE
ASSESSMENT:MARK

PROGRESS:VIEW_SELF
PROGRESS:VIEW
```

Laboratory permissions can be added when Laboratory work begins.

---

# 16. Phase 0 — Database Foundation

Create or prepare:

```text
education_platform_db
```

Initial schemas:

```text
identity_schema
learner_schema
organisation_schema
knowledge_schema
learning_schema
learner_progress_schema
notification_schema
analytics_schema
audit_schema
```

`laboratory_schema` is created when Laboratory implementation begins.

---

# 17. Phase 0 — Database Security

Configure per-service database identities where practical.

Example:

```text
learner_service_db_user
      ↓
learner_schema
```

Verify cross-schema access is denied.

---

# 18. Phase 0 — Kafka Foundation

Prepare Kafka conventions:

```text
education.learner.events
education.organisation.events
education.curriculum.events
education.library.events
education.learning.events
education.assessment.events
education.progress.events
```

Only create topics as services actually need them if operationally preferable.

---

# 19. Phase 0 — Standard Event Library

Define shared event-envelope conventions:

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

Do not create a shared business-domain model library that couples services.

Shared infrastructure contracts may be small and stable.

---

# 20. Phase 0 — Observability

Integrate:

```text
OpenTelemetry
   ↓
Jaeger
```

across:

```text
Gateway
Authentication
New Services
```

before service count grows significantly.

---

# 21. Phase 0 — Quality Pipeline

CI should include:

```text
Lint
Build
Unit Tests
Integration Tests
Maven Dependency Analysis
Grype
Container Scan
```

Later staging:

```text
Playwright + Chromium
```

---

# 22. Phase 0 Exit Criteria

Phase 0 is complete when:

```text
Gateway routes new service
Discovery works
Authentication works
New role/permission model works
PostgreSQL schema isolation works
Kafka available
OpenTelemetry traces visible in Jaeger
CI quality gates working
```

---

# 23. Phase 1 — Learner Foundation

## Goal

Create the first true education-specific core domain.

New service:

```text
learner-service
```

This should be one of the first new services implemented.

---

# 24. Learner Service Initial Scope

Implement:

```text
Learner Profile
Learner Status
Learner Preferences
```

Keep the first version small.

Do not add:

```text
School Membership
Progress
Assessment
Subscription
```

to Learner Service.

---

# 25. Learner Database

Initial tables may include:

```text
learners
learner_preferences
learner_status_history
outbox_events
processed_events
```

depending on implementation needs.

---

# 26. Learner API

Initial endpoints:

```text
POST  /api/v1/learners
GET   /api/v1/learners/{learnerId}
GET   /api/v1/learners/me
PATCH /api/v1/learners/{learnerId}
```

---

# 27. Learner Events

Initial:

```text
LearnerCreated
LearnerUpdated
LearnerStatusChanged
```

---

# 28. Critical Learner Test

The first important architecture invariant:

```text
Create Auth User
      ↓
Create Learner
```

without:

```text
organisationId
schoolId
```

must succeed.

---

# 29. Phase 1 — Curriculum module in Knowledge Service

Knowledge deployment, Curriculum module:

```text
knowledge-service / curriculum module
```

Implement enough structure to organise educational knowledge.

---

# 30. Curriculum Initial Scope

Start with:

```text
Curriculum Framework
Subject
Topic
Concept
Learning Outcome
Concept Relationship
```

---

# 31. Curriculum Initial Goal

The system should support:

```text
Subject
  ↓
Topic
  ↓
Concept
```

and concept relationships.

Do not overbuild advanced curriculum governance initially.

---

# 32. Curriculum Initial Data

A small curated dataset should be enough to prove the architecture.

Example:

```text
Mathematics
Biology
Chemistry
```

with selected topics/concepts.

---

# 33. Phase 1 — Library module in Knowledge Service

Extend Knowledge with the Library module:

```text
knowledge-service / library module
```

Implement:

```text
Resource Catalogue
Books
Resource Metadata
Object Storage Reference
Curriculum Mapping
Reading Position
Bookmark
Highlight
Annotation
```

---

# 34. Library Initial Scope

Initial resource types may begin with:

```text
BOOK
PDF
ARTICLE
```

Do not attempt every possible media type immediately.

---

# 35. Library Object Storage

Integrate existing/new object storage for:

```text
PDF
book file
image
```

with metadata in PostgreSQL.

---

# 36. Phase 1 Frontend

Implement learner-facing:

```text
Login
Learner Profile
Subject Browse
Concept Browse
Library Search
Resource View
Reader
Bookmark
Highlight
Reading Position
```

---

# 37. First Major Vertical Slice

The first highly useful end-to-end slice should be:

```text
Create / Login User
      ↓
Learner Profile
      ↓
Choose Subject
      ↓
Choose Concept
      ↓
Discover Resource
      ↓
Open Resource
      ↓
Read
      ↓
Bookmark / Highlight
      ↓
Resume Later
```

This validates:

- Authentication;
- Learner;
- Curriculum;
- Library;
- Gateway;
- PostgreSQL;
- object storage;
- frontend;
- observability.

---

# 38. Phase 1 Exit Criteria

A learner with no school must be able to:

```text
Login
Browse knowledge
Find resources
Read
Save reading state
```

successfully.

---

# 39. Phase 2 — Learning Service

New service:

```text
learning-service
```

The platform now moves from:

```text
Content Access
```

to:

```text
Active Learning
```

---

# 40. Learning Initial Modules

Implement:

```text
Learning Goal
Learning Activity
Learning Session
Practice
Feedback
Revision
```

Study Groups may be added later in this phase or Phase 6.

---

# 41. Learning Goal

Learner should be able to:

```text
Create Learning Goal
```

Example:

```text
Improve Algebra
Prepare for Biology Test
Understand Acids and Bases
```

---

# 42. Learning Activity

Support:

```text
Independent Activity
```

first.

Then organisation/coach-linked activity later.

---

# 43. Practice

Practice should be part of Learning Service.

Implement:

```text
Practice Set
Practice Attempt
Practice Response
Feedback
```

---

# 44. Practice Initial Experience

Learner flow:

```text
Choose Concept
      ↓
Start Practice
      ↓
Answer
      ↓
Receive Feedback
      ↓
Complete
```

---

# 45. Revision

Implement basic revision:

```text
Revision Activity
Scheduled Revision
Completed Revision
```

Advanced spaced-repetition logic can come later.

---

# 46. Learning Events

Initial:

```text
LearningActivityStarted
LearningActivityCompleted
PracticeAttemptStarted
PracticeCompleted
RevisionCompleted
```

---

# 47. Phase 2 Vertical Slice

```text
Learner reads resource
      ↓
Starts practice
      ↓
Answers questions
      ↓
Receives feedback
      ↓
Completes practice
```

This becomes the first:

```text
Learn → Practise
```

workflow.

---

# 48. Phase 2 Exit Criteria

Independent learner can:

```text
Set Goal
Learn
Practise
Receive Feedback
Revise
```

without an organisation.

---

# 49. Phase 3 — Assessment module in Learning Service

Extend the existing Learning deployment with an Assessment module:

```text
learning-service / assessment module
```

Assessment remains distinct from Practice.

---

# 50. Assessment Initial Modules

Implement:

```text
Question Bank
Question
Assessment
Assessment Item
Submission
Response
Marking
Result
```

---

# 51. Assessment Initial Types

Start with simple types:

```text
QUIZ
TEST
ASSIGNMENT
```

Past papers may follow once baseline workflows are stable.

---

# 52. Assessment Authoring

Initial authorised educator/admin flow:

```text
Create Questions
      ↓
Create Assessment
      ↓
Publish
```

---

# 53. Learner Assessment Flow

```text
Open Assessment
      ↓
Start
      ↓
Answer
      ↓
Autosave
      ↓
Submit
      ↓
Mark
      ↓
Result
```

---

# 54. Assessment Events

Implement:

```text
AssessmentPublished
SubmissionStarted
SubmissionCompleted
AssessmentMarked
ResultPublished
```

---

# 55. Assessment Playwright Tests

Automate:

```text
Start
Answer
Autosave
Submit
View Result
```

with Chromium.

---

# 56. Phase 3 Exit Criteria

Learner can complete a real assessment and receive a valid authoritative result.

---

# 57. Phase 4 — Learner Progress Service

New service:

```text
learner-progress-service
```

This phase introduces evidence-based learner intelligence.

---

# 58. Progress Initial Inputs

Start with only reliable evidence:

```text
PracticeCompleted
AssessmentMarked
RevisionCompleted
```

Avoid trying to interpret every activity immediately.

---

# 59. Progress Initial Modules

Implement:

```text
Learning Evidence
Concept Progress
Learning Gap
Recommendation
Progress History
```

---

# 60. Evidence Pipeline

```text
PracticeCompleted
AssessmentMarked
RevisionCompleted
      ↓
Kafka
      ↓
Learner Progress
      ↓
Evidence
      ↓
Concept Progress
```

---

# 61. First Progress Model

Start with simple, explainable rules.

Avoid immediately creating opaque ML-based mastery models.

The first model should be:

- deterministic;
- understandable;
- testable;
- versioned.

---

# 62. Progress UI

Implement:

```text
Concept Progress
Evidence
Areas to Revisit
Recommendations
```

---

# 63. Progress Transparency

Learner should be able to see:

```text
Why is this concept marked Needs Review?
```

with supporting evidence.

---

# 64. Phase 4 Vertical Slice

```text
Read Resource
      ↓
Practice
      ↓
Assessment
      ↓
Evidence
      ↓
Progress
      ↓
Revision Recommendation
```

This is the first complete educational loop.

---

# 65. Phase 4 Exit Criteria

The platform now supports:

```text
Discover
Learn
Practise
Assess
Collect Evidence
Interpret Progress
Recommend Next Action
```

for an independent learner.

This is a major milestone.

---

# 66. Phase 5 — AI Service

New service:

```text
ai-service
```

Implementation:

```text
Python
```

AI should be introduced after enough trusted content and learning context exists.

---

# 67. Why AI Is Not Phase 1

Without:

```text
Curriculum
Library
Learning Context
Progress Evidence
```

AI would largely become:

```text
Generic Chatbot
```

rather than a learner-centred assistant.

---

# 68. AI Initial Capabilities

Start with:

```text
Explain
Simplify
Give Example
Hint
Ask About Resource
```

---

# 69. RAG Initial Sources

Index:

```text
Published Curriculum
Approved Library Resources
```

Do not immediately index every user-generated note or private record.

---

# 70. AI Initial Architecture

```text
Resource Published
      ↓
Kafka
      ↓
AI Indexing
      ↓
Chunk
      ↓
Embedding
      ↓
Retrieval Index
```

---

# 71. AI Initial Learner Flow

```text
Open Resource
      ↓
Select Text
      ↓
Explain
      ↓
Retrieve Approved Source
      ↓
Grounded Explanation
```

---

# 72. AI Phase 2 Capability

After basic RAG is reliable:

```text
Learner Explanation Analysis
```

may be added.

---

# 73. AI Evidence Integration

Potential:

```text
Learner Explanation
      ↓
AI Analysis
      ↓
Candidate Evidence Event
      ↓
Learner Progress
```

AI must not directly update mastery.

---

# 74. AI Evaluation Gate

AI expansion should require:

```text
Grounding tests
Educator review
RAG security tests
Hallucination regression set
Privacy tests
```

---

# 75. Phase 5 Exit Criteria

AI can provide grounded educational assistance without being required for core learning.

---

# 76. Phase 6 — Organisation Service Maturity

The Organisation Service may exist earlier in basic form, but this phase expands its educational capabilities.

Service:

```text
organisation-service
```

---

# 77. Organisation Initial Scope

Implement:

```text
Organisation
Membership
```

early if schools are part of pilots.

But more complex educational structure can wait until the learner core is stable.

---

# 78. School Modules

Add:

```text
Academic Year
Class
Stream
Subject Offering
Learner Enrolment
Educator Assignment
```

---

# 79. Coaching Modules

Add:

```text
Coaching Relationship
Relationship Scope
Programme
Cohort
```

---

# 80. Organisation Principle

Never modify learner architecture into:

```text
School
   ↓
Student
```

The model remains:

```text
Learner
   ↓
Organisation Membership
```

---

# 81. Teacher Workflow

Implement:

```text
Teacher Login
      ↓
Assigned Class
      ↓
View Learners
      ↓
Assign Learning
      ↓
Create Assessment
      ↓
View Scoped Progress
```

---

# 82. Coaching Workflow

Implement:

```text
Tutor
   ↓
Create / Accept Relationship
   ↓
Learner
   ↓
Mathematics Scope
   ↓
Assign Learning
   ↓
View Relevant Progress
```

---

# 83. Access Projection

Learning and Progress should consume:

```text
EducatorAssigned
CoachRelationshipCreated
CoachRelationshipEnded
```

to maintain local security projections.

---

# 84. Multi-Context Learner Test

One learner should be able to have:

```text
School
+
Tutor
+
Independent Learning
```

simultaneously.

This must become a core E2E test.

---

# 85. Phase 6 Exit Criteria

The same learner can learn:

```text
Independently
With Teacher
With Tutor
```

without duplicate learner profiles.

---

# 86. Phase 7 — Notifications

New service:

```text
notification-service
```

Implement only after enough meaningful domain events exist.

---

# 87. Notification Initial Events

Examples:

```text
LearningActivityAssigned
ResultPublished
CoachFeedbackRecorded
RevisionScheduled
```

---

# 88. Notification Channels

Start with:

```text
In-App Notifications
```

Add email (we can use mailpit but it can be changed through ui configurations to any em but from the ui configurations ail provider with out code change ) later if needed.

SMS/push should be driven by validated need.

---

# 89. Phase 7 — Audit

Implement or mature:

```text
audit-service
```

Consume important:

```text
RoleChanged
MembershipEnded
AssessmentPublished
CoachRelationshipEnded
```

events.

---

# 90. Phase 7 — Analytics

Implement:

```text
analytics-service
```

only after enough event history exists to make analytics useful.

---

# 91. Analytics Initial Scope

Start with:

```text
Resource Usage
Practice Activity
Assessment Activity
Organisation Activity
```

Avoid building enormous BI infrastructure too early.

---

# 92. Operational Maturity

At this phase, observability should be fully standardised.

Every production service should have:

```text
OpenTelemetry
Jaeger traces
Health checks
Metrics
Structured logs
Kafka monitoring
```

---

# 93. Quality Tooling Maturity

CI should consistently use:

```text
Linting
Unit Tests
Integration Tests
Playwright
Chromium
Grype
NVD vulnerability review
Maven Dependency Tree
OpenTelemetry validation
Jaeger
```

---

# 94. Phase 7 Exit Criteria

The platform is operationally mature enough for wider pilots.

---

# 95. Phase 8 — Virtual Laboratory Foundation

The Virtual Laboratory should begin only after core learner architecture is stable enough that Laboratory can integrate into it instead of forcing redesign.

---

# 96. Laboratory Service

Create:

```text
laboratory-service
```

Initial implementation remains one service with internal modules.

---

# 97. Laboratory Initial Modules

Start with:

```text
Experiment
Experiment Version
Equipment
Material
Variable
Procedure
Scientific Model
Simulation
Experiment Session
Attempt
Observation
Measurement
```

---

# 98. Laboratory Subject Scope

Recommended first subject:

```text
Chemistry
```

because many useful laboratory activities map naturally to:

- apparatus;
- substances;
- measurements;
- visible outcomes.

But implementation should remain subject-neutral.

---

# 99. Laboratory Experiment Strategy

Do not begin by creating a huge catalogue.

Build a small number of high-quality experiments.

Example initial target:

```text
3–5 experiments
```

with:

- validated scientific behaviour;
- good learner UX;
- curriculum mapping;
- measurements;
- observations.

---

# 100. Laboratory First Experiment Criteria

Choose experiments that:

- teach important concepts;
- have manageable simulation complexity;
- benefit from digital interaction;
- are safe to model;
- demonstrate the architecture.

---

# 101. Laboratory First Vertical Slice

```text
Discover Experiment
      ↓
Read Objective
      ↓
Start Experiment
      ↓
Manipulate Variable
      ↓
Observe Result
      ↓
Record Measurement
      ↓
Write Observation
      ↓
Complete Experiment
```

---

# 102. Scientific Validation

Every experiment requires:

```text
Scientific Model
      ↓
Scientific Review
      ↓
Validated Expected Behaviour
```

before publication.

---

# 103. Laboratory AI

Do not make AI necessary for simulation.

Add later:

```text
Explain Apparatus
Explain Observation
Give Hint
Help Analyse Data
```

AI reads simulation outcome.

It does not determine outcome.

---

# 104. Laboratory Evidence

Once experiment completion is reliable:

```text
ExperimentCompleted
      ↓
Kafka
      ↓
Learner Progress
```

Laboratory becomes another source of evidence.

---

# 105. Laboratory Playwright Tests

Automate:

```text
Discover
Start
Interact
Measure
Observe
Analyse
Complete
```

using:

```text
Playwright + Chromium
```

---

# 106. Laboratory Scientific Regression

Every scientific model requires deterministic regression tests.

---

# 107. Phase 8 Exit Criteria

Learner can perform at least one scientifically validated virtual experiment end-to-end.

---

# 108. Phase 9 — Laboratory Expansion

After the first experiments are successful, expand gradually.

---

# 109. Additional Chemistry Experiments

Add based on:

- curriculum importance;
- learner feedback;
- teacher feedback;
- simulation feasibility.

---

# 110. Laboratory Modes

Add:

```text
GUIDED
INDEPENDENT
PRACTICE
ASSESSMENT
```

incrementally.

---

# 111. Laboratory Assessment Integration

Once Laboratory itself is stable:

```text
Assessment
    ↓
Practical Assessment Context
    ↓
Laboratory
```

can be introduced.

---

# 112. Laboratory Authoring Tools

Only after the runtime is stable should rich authoring be developed.

Start with controlled/internal experiment authoring.

Later:

```text
Experiment Builder UI
```

---

# 113. Laboratory Governance

Add:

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

# 114. Additional Subjects

Possible later subjects:

```text
Physics
Biology
Agriculture
```

Do not introduce them until the core Laboratory engine is proven.

---

# 115. 3D

Add 3D only where:

```text
Educational value
>
Complexity + performance cost
```

2D remains the default.

---

# 116. VR / AR

Remain future roadmap items.

Do not allow them to distract from core laboratory value.

---

# 117. Phase 9 Exit Criteria

Laboratory becomes a mature practical-learning capability rather than a demonstration.

---

# 118. Phase 10 — Commercial Access

This phase is deliberately deferred.

Do not implement commercial architecture merely because the roadmap reaches Phase 10.

Before beginning, validate:

```text
Product Value
Learner Usage
Teacher Value
Organisation Demand
AI Cost
Lab Cost
Customer Type
Willingness to Pay
```

---

# 119. Subscription Service

Only then consider:

```text
subscription-service
```

---

# 120. Commercial First Step

Prefer:

```text
Manual Entitlements
```

before:

```text
Full Billing Platform
```

---

# 121. Future Commercial Sequence

Potential:

```text
Manual Entitlements
      ↓
Customer Accounts
      ↓
Plans
      ↓
Subscriptions
      ↓
Payment Integration
      ↓
Usage Metering if needed
```

---

# 122. Commercial Phase Is Not Required for Educational Completion

The platform can be:

```text
Educationally functional
Scientifically useful
Pilot-ready
```

before subscription infrastructure exists.

---

# 123. Recommended First Development Order

At a practical code level:

```text
1. Review Existing Gateway
2. Review Existing Discovery
3. Review Existing Authentication
4. Review Existing Infrastructure

5. learner-service

6. knowledge-service / curriculum module

7. knowledge-service / library module

8. Next.js learner/library vertical slice

9. learning-service

10. practice + revision

11. learning-service / assessment module

12. learner-progress-service

13. AI service + RAG

14. organisation-service maturity

15. teacher/tutor workflows

16. notification-service

17. audit-service

18. analytics-service

19. laboratory-service

20. commercial access later
```

---

# 124. Organisation Service Timing

`organisation-service` may need to be created earlier than Step 14 if early pilot users are schools.

In that case, start with only:

```text
Organisation
Membership
```

and add:

```text
Class
Stream
Educator Assignment
Coaching
```

later.

---

# 125. Avoid Premature Service Explosion

Do not create separate services for:

```text
Bookmarks
Highlights
Practice
Revision
Study Groups
Coach
Teacher
Questions
Recommendations
Measurements
Observations
```

These remain modules within their owning services.

---

# 126. Repository Strategy

Documentation:

```text
docs/platform/
```

Services may use a structure appropriate to the existing development workflow.

A possible monorepo:

```text
platform/
├── frontend/
├── services/
│   ├── api-gateway/
│   ├── discovery-service/
│   ├── authentication-service/
│   ├── learner-service/
│   ├── organisation-service/
│   ├── knowledge-service/  # curriculum and library modules
│   ├── learning-service/
│   ├── learner-progress-service/
│   └── ai-service/
├── infrastructure/
└── docs/
```

This is optional.

---

# 127. Existing Services Should Not Be Forked Casually

Because Gateway, Discovery, Authentication and infrastructure are reused across projects, decide whether they should remain:

```text
Shared reusable repositories
```

or:

```text
Project copies with controlled upstream changes
```

The team should avoid uncontrolled divergence.

---

# 128. Reusable Foundation Versioning

A reusable foundation may have releases such as:

```text
authentication-service 3.x
api-gateway 2.x
```

The education platform should pin known-compatible versions.

---

# 129. Shared Foundation Changes

If the education project discovers a reusable improvement:

```text
Improvement
   ↓
Generic?
   ├── Yes → feed back into reusable foundation
   └── No  → keep project-specific
```

This prevents the reusable services becoming polluted with education-specific business logic.

---

# 130. Authentication Boundary

Do not add:

```text
learner profile
school class
progress
```

into Authentication simply because Authentication already exists.

Keep reusable foundation generic.

---

# 131. Gateway Boundary

Do not put:

```text
learner business logic
assessment rules
progress logic
```

inside Gateway.

The Gateway remains infrastructure.

---

# 132. Discovery Boundary

Discovery remains:

```text
Service Registration / Discovery
```

not a business-domain component.

---

# 133. Infrastructure Boundary

Shared infrastructure may provide:

```text
Kafka
PostgreSQL
Tracing
CI/CD
Secrets
```

but must not own educational business rules.

---

# 134. Implementation Standards

Every new Spring Boot service should follow a consistent structure.

Example:

```text
api/
application/
domain/
infrastructure/
shared/
```

---

# 135. Database Standard

Every service owns:

```text
its schema
its migrations
its DB principal
```

---

# 136. Kafka Standard

Every producer should use:

```text
Transactional Outbox
```

for significant business events.

---

# 137. Consumer Standard

Consumers should be:

```text
idempotent
version-aware
retry-aware
DLT-aware
observable
```

---

# 138. API Standard

External APIs:

```text
/api/v1/**
```

through Gateway.

---

# 139. Observability Standard

Every service should support:

```text
OpenTelemetry
Correlation ID
Structured Logs
Health Checks
Jaeger Trace Visibility
```

---

# 140. Security Standard

Every service should enforce:

```text
Authentication
Permission
Relationship / Context
```

where applicable.

Commercial entitlement is added only later.

---

# 141. Quality Standard

Before merge:

```text
Lint
Unit Tests
Relevant Integration Tests
```

Before release:

```text
Security Scan
Contract Tests
Playwright Critical Flows
```

---

# 142. Grype Standard

Container images should be scanned with:

```text
Grype
```

according to CI policy.

---

# 143. Vulnerability Review

Use:

```text
NVD
```

and related vulnerability intelligence to assess CVEs.

---

# 144. Maven Dependency Review

Use:

```text
mvn dependency:tree
```

when:

- investigating vulnerabilities;
- resolving dependency conflicts;
- upgrading frameworks.

---

# 145. Playwright Standard

Playwright + Chromium should cover critical user journeys.

Do not attempt to test every tiny UI interaction through E2E.

---

# 146. First E2E Suite

Recommended initial tests:

```text
Login
Learner Profile
Browse Curriculum
Open Resource
Bookmark
Resume Reading
```

---

# 147. Second E2E Suite

Add:

```text
Practice
Revision
```

---

# 148. Third E2E Suite

Add:

```text
Assessment
Progress
```

---

# 149. AI E2E Suite

Add:

```text
Ask AI
Grounded Answer
Sources
AI Failure
Assessment AI restriction
```

---

# 150. Organisation E2E Suite

Add:

```text
Teacher assigned learner
Teacher sees scoped progress
Unrelated teacher denied
Coach scope enforced
```

---

# 151. Laboratory E2E Suite

Later:

```text
Discover Experiment
Start
Measure
Observe
Complete
Progress Evidence
```

---

# 152. Development Milestones

Recommended milestone structure:

## Milestone A — Foundation Ready

```text
Gateway aligned
Discovery aligned
Authentication aligned
Infrastructure aligned
Telemetry working
```

## Milestone B — Digital Knowledge Platform

```text
Learner
Curriculum
Library
Reader
```

## Milestone C — Active Learning Platform

```text
Goals
Learning Activities
Practice
Revision
```

## Milestone D — Assessment Platform

```text
Questions
Assessments
Submissions
Results
```

## Milestone E — Learner Intelligence

```text
Evidence
Progress
Gaps
Recommendations
```

## Milestone F — AI-Assisted Learning

```text
RAG
Explanations
Hints
Explanation Analysis
```

## Milestone G — Multi-Context Education

```text
School
Teacher
Tutor
Coaching
Study Groups
```

## Milestone H — Operational Maturity

```text
Notifications
Analytics
Audit
Monitoring
```

## Milestone I — Virtual Laboratory

```text
Experiments
Simulation
Observations
Measurements
Evidence
```

---

# 153. What Not to Build First

Do not begin with:

```text
Subscription Billing
Advanced Analytics
VR Laboratory
Large Recommendation ML
Complex Gamification
Massive Content Marketplace
```

before the core learning loop works.

---

# 154. What to Validate Early

Validate:

```text
Can learners find useful material?
Can they understand it?
Can they practise?
Does feedback help?
Can progress be explained?
Do learners return?
Do teachers/tutors find learner evidence useful?
```

These questions matter more than service count.

---

# 155. Content Strategy During Implementation

Do not wait for a huge content library.

Use:

```text
Small
High-quality
Curriculum-mapped
```

content set for initial development.

---

# 156. Curriculum Scope During Pilot

Choose a manageable initial scope.

Example:

```text
Selected Mathematics topics
Selected Biology topics
Selected Chemistry topics
```

rather than every curriculum subject at once.

---

# 157. Why Narrow Content Helps

It enables deeper validation of:

```text
Resource Mapping
Practice
Assessment
Progress
AI
```

without content quantity hiding architectural problems.

---

# 158. AI Should Follow Trusted Content

Do not prioritise AI before the platform has enough trusted source content.

RAG quality depends on source quality.

---

# 159. Progress Should Follow Evidence

Do not implement sophisticated mastery prediction before:

```text
Practice
Assessment
Revision
```

generate reliable evidence.

---

# 160. Analytics Should Follow Usage

Do not build advanced dashboards before users generate meaningful activity.

---

# 161. Laboratory Should Follow Core Architecture

Do not use Laboratory to compensate for unfinished learner, curriculum or progress architecture.

Laboratory should plug into stable foundations.

---

# 162. Commercialisation Should Follow Value

Do not allow:

```text
Pricing
Billing
Entitlements
```

to become a development distraction before the educational product works.

---

# 163. Pilot Strategy

Once Milestones B–E are functional, begin controlled learner pilots.

---

# 164. Pilot 1

Possible:

```text
Small Independent Learner Group
```

Focus:

```text
Library
Learning
Practice
Assessment
Progress
```

---

# 165. Pilot 2

Add:

```text
Teacher / School Context
```

Focus:

```text
Assignments
Assessment
Teacher Progress View
```

---

# 166. Pilot 3

Add:

```text
Private Tutors / Coaches
```

Focus:

```text
Coaching Relationships
Scoped Progress
Assigned Practice
```

---

# 167. AI Pilot

Introduce AI to a subset of learners.

Evaluate:

- correctness;
- usefulness;
- cost;
- source grounding;
- learner behaviour.

---

# 168. Laboratory Pilot

Later:

```text
Small Chemistry Experiment Set
```

with:

- learners;
- science teachers;
- curriculum experts.

---

# 169. Feedback Loop

Each pilot should follow:

```text
Deploy
  ↓
Observe
  ↓
Interview
  ↓
Measure
  ↓
Identify Problems
  ↓
Improve
```

---

# 170. Architecture Review Checkpoints

After each major milestone, review whether assumptions remain valid.

Examples:

```text
Does Organisation still belong in one service?
Is Learning becoming too broad?
Is Progress evidence model working?
Is AI context architecture sufficient?
Does Laboratory need separate simulation runtime?
```

Do not split services automatically.

---

# 171. Criteria for Service Extraction

Extract a module into a new service only when there is a real need such as:

```text
Independent scaling
Independent team ownership
Security isolation
Special runtime
Independent deployment
Operational isolation
```

---

# 172. Criteria for Database Separation

Move a schema to a separate physical database only when justified by:

```text
Scale
Security
Availability
Ownership
Operations
```

---

# 173. Criteria for Dedicated Search Infrastructure

Introduce when:

```text
PostgreSQL search
```

no longer satisfies:

- ranking;
- multilingual;
- semantic;
- performance.

---

# 174. Criteria for Dedicated Vector Store

Introduce when:

```text
Current vector/index solution
```

is insufficient for:

- scale;
- retrieval performance;
- filtering;
- operational needs.

---

# 175. Criteria for Dedicated Simulation Service

Introduce only when:

```text
laboratory-service simulation module
```

cannot meet:

- compute;
- scaling;
- reliability;
- runtime;

requirements.

---

# 176. Implementation Risks

Major risks include:

```text
Over-engineering
Building too many services
Too much content before validation
Generic AI chatbot instead of grounded tutor
School-centric modelling
Premature commercialisation
Weak scientific validation
Insufficient testing
```

---

# 177. Risk — School-Centric Drift

Warning signs:

```text
learner requires school_id
every API requires organisation context
school becomes identity owner
```

Architecture tests should prevent this.

---

# 178. Risk — Distributed Monolith

Warning signs:

```text
Service A requires REST Service B
which requires REST Service C
for every request
```

Use events/projections.

---

# 179. Risk — AI Overreach

Warning signs:

```text
AI determines grades
AI determines mastery
AI creates official questions automatically
AI determines laboratory outcome
```

These violate architecture.

---

# 180. Risk — Infrastructure Distraction

Warning signs:

```text
Weeks spent on cluster sophistication
before first learner can read a book
```

Infrastructure should enable the product, not become the product.

---

# 181. Risk — Testing Too Late

Testing should not begin after the platform is "finished."

Quality gates start in Phase 0.

---

# 182. Risk — Rebuilding Existing Foundations

Avoid spending time rebuilding:

```text
Gateway
Discovery
Authentication
Infrastructure
```

unless they genuinely cannot support this architecture.

---

# 183. Reusable Foundation Improvement Strategy

If the education platform needs a generic enhancement, improve the reusable foundation.

Example:

```text
Gateway lacks correlation ID support
```

If useful across projects:

```text
Add to reusable Gateway foundation
```

rather than creating education-only duplication.

---

# 184. Documentation During Implementation

Architecture documents must be updated when implementation decisions change.

Do not let documentation become historical fiction.

---

# 185. Architecture Decision Records

During implementation, create ADRs for important decisions.

Examples:

```text
ADR-001 Kafka for backend service integration
ADR-002 Schema-per-service in one PostgreSQL database
ADR-003 Learner identity independent of organisation
ADR-004 Organisation replaces School Service
ADR-005 AI non-authoritative
ADR-006 2D-first Virtual Laboratory
```

---

# 186. Definition of Implementation Success

Success is not:

```text
All planned services exist.
```

Success is:

```text
Learner can learn effectively
      +
Educator can support learner
      +
Evidence is meaningful
      +
Architecture remains maintainable
```

---

# 187. First Major Product Success Point

The first major success milestone is:

```text
Independent Learner
      ↓
Discover Concept
      ↓
Read Resource
      ↓
Practise
      ↓
Assessment
      ↓
Evidence
      ↓
Progress
      ↓
Revision
```

This proves the learner-centred foundation.

---

# 188. Second Major Product Success Point

```text
Same Learner
   ↓
School Teacher
+
Private Tutor
+
Personal Learning
```

with correct access boundaries.

This proves multi-context education.

---

# 189. Third Major Product Success Point

```text
Grounded AI
      ↓
Learner Context
      ↓
Trusted Educational Assistance
```

without replacing educational authority.

---

# 190. Fourth Major Product Success Point

```text
Virtual Experiment
      ↓
Scientific Simulation
      ↓
Observation
      ↓
Measurement
      ↓
Analysis
      ↓
Evidence
      ↓
Progress
```

This proves practical learning integration.

---

# 191. Final Roadmap

```text
EXISTING FOUNDATION
│
├── API Gateway
├── Discovery
├── Authentication
└── Infrastructure
        │
        ▼
ALIGN + TEST
        │
        ▼
LEARNER
        │
        ▼
CURRICULUM
        │
        ▼
LIBRARY
        │
        ▼
LEARNING / PRACTICE
        │
        ▼
ASSESSMENT
        │
        ▼
LEARNER PROGRESS
        │
        ▼
AI + RAG
        │
        ▼
ORGANISATION / TEACHER / COACH
        │
        ▼
NOTIFICATIONS / ANALYTICS / AUDIT
        │
        ▼
VIRTUAL LABORATORY
        │
        ▼
VALIDATE PRODUCT VALUE
        │
        ▼
COMMERCIAL ACCESS LATER
```

---

# 192. Final Implementation Principle

The project should begin with what is already strong:

```text
Gateway
Discovery
Authentication
Infrastructure
```

Then build what makes this project unique:

```text
Learner
Knowledge
Resources
Learning
Practice
Assessment
Progress
AI
Educational Relationships
Practical Experimentation
```

The implementation philosophy is:

> **Reuse infrastructure. Build domain value. Deliver complete learner journeys. Validate each layer before expanding.**

And the long-term sequence remains:

```text
Foundation
   ↓
Knowledge Access
   ↓
Learning
   ↓
Evidence
   ↓
Progress
   ↓
Intelligence
   ↓
Human Support
   ↓
Practical Experimentation
   ↓
Commercialisation
```

The final rule is:

> **Do not rebuild mature foundations, do not implement all services at once, do not monetise before value is proven, and do not move to the next major capability until the current vertical slice works end-to-end for a real learner.**

## Consolidated implementation sequence

Phase 1 capabilities live in Learner and the Curriculum/Library modules of Knowledge. Phase 2
extends Learning. Phase 3 extends its Assessment module; it does not introduce a deployment.
The educational phase exit criteria above remain unchanged. Module extraction requires an approved
change supported by operational evidence, not the arrival of a roadmap phase.
