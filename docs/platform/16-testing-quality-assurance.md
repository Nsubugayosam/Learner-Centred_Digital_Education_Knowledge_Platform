# TESTING & QUALITY ASSURANCE STRATEGY

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Testing & Quality Assurance Strategy  
**Version:** 1.1  
**Status:** Architecture and Engineering Baseline  
**Primary Backend:** Java Spring Boot  
**Frontend:** Next.js  
**AI Service:** Python  
**Messaging:** Apache Kafka  
**Database:** PostgreSQL  
**Browser Testing:** Playwright + Chromium  
**Distributed Tracing:** OpenTelemetry + Jaeger  
**Security Scanning:** Grype + NVD-backed vulnerability analysis  
**Java Dependency Analysis:** Maven Dependency Tree  
**Implementation Assumption:** Existing reusable API Gateway, Discovery Service, Authentication Service and infrastructure baseline will be adapted rather than rebuilt.

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

> Verification cadence governance update (owner-approved, 2026-10-22): sections 189-195 are the
> authoritative policy for *when* each test category runs during implementation (tiered, slice-
> and milestone-based, with evidence reuse) — they govern pacing only and do not remove any
> requirement in sections 1-188. See `AGENTS.md` sections 101-105 for the agent-facing summary and
> `docs/project-management/10-verification-evidence-register.md` for the evidence register.

---

# 1. Purpose

This document defines the testing and quality assurance strategy for the Learner-Centred Digital Education and Knowledge Platform.

It establishes how the project will validate:

- functional correctness;
- service boundaries;
- API contracts;
- Kafka event contracts;
- data ownership;
- database migrations;
- authentication;
- authorisation;
- learner relationship scope;
- AI behaviour;
- RAG grounding;
- frontend usability;
- browser behaviour;
- accessibility;
- performance;
- security;
- observability;
- deployment;
- future Virtual Laboratory functionality.

The objective is:

> **Every important architectural rule should be enforceable through testing rather than existing only in documentation.**

---

# 2. Existing Reusable Foundation

The project does not begin from an empty infrastructure baseline.

The following components already exist from previous projects:

```text
API Gateway Service
Discovery Service
Authentication Service
Infrastructure Baseline
```

These components form the starting foundation for implementation.

They should therefore be treated as:

```text
Reusable Platform Foundations
```

rather than:

```text
Greenfield Services To Rebuild
```

---

# 3. Reuse Principle

The existing reusable foundation should follow:

```text
Existing Service
      ↓
Review Against New Architecture
      ↓
Identify Gaps
      ↓
Modify Where Required
      ↓
Regression Test
      ↓
Adopt Into Education Platform
```

The project should not rewrite working infrastructure without a demonstrated architectural reason.

---

# 4. Existing API Gateway

The current API Gateway should be reviewed for alignment with:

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

and later commercial routes when subscription functionality becomes relevant.

---

# 5. Existing Discovery Service

The current Discovery Service should be reused where compatible.

Testing should verify:

- service registration;
- service deregistration;
- multiple instance discovery;
- unhealthy-service handling;
- gateway routing through discovered services.

There is no requirement to recreate Eureka infrastructure from scratch.

---

# 6. Existing Authentication Service

The existing Authentication Service is considered mature and reusable.

It should be reviewed against this platform's required:

```text
User
Role
Permission
Authentication
Token
Account Lifecycle
```

model.

It may require new:

- permissions;
- role definitions;
- token claims;
- access policies;

but should not be rebuilt unless there is a specific incompatibility.

---

# 7. Existing Infrastructure

Existing infrastructure automation and configuration should also be reused where suitable.

The project should first identify:

```text
What already works?
What can remain unchanged?
What needs project-specific configuration?
What requires architectural modification?
```

This keeps implementation focused on educational capabilities rather than repeatedly rebuilding infrastructure.

---

# 8. Quality Strategy

Quality assurance operates across multiple layers:

```text
Static Quality
      ↓
Unit Tests
      ↓
Component Tests
      ↓
Integration Tests
      ↓
Contract Tests
      ↓
End-to-End Tests
      ↓
Security Tests
      ↓
Performance Tests
      ↓
Operational Validation
```

No single testing layer is sufficient.

---

# 9. Testing Pyramid

The preferred balance is:

```text
                E2E Tests
              /           \
        Integration / Contract
         /                 \
      Component Tests
       /             \
         Unit Tests
```

Most tests should remain fast and close to the code.

Browser E2E testing should focus on important user journeys.

---

# 10. Quality Toolchain

The formal project toolchain should include:

| Tool / Technology | Main Purpose |
|---|---|
| **Linting** | Code quality, formatting, static checks and consistency |
| **Playwright** | End-to-end and browser workflow testing |
| **Chromium** | Primary browser engine used by Playwright |
| **Grype** | Dependency, container and vulnerability scanning |
| **NVD** | Vulnerability information / CVE reference source |
| **Maven Dependency Tree** | Understanding Java dependency relationships |
| **Jaeger** | Distributed trace visualisation |
| **OpenTelemetry** | Telemetry collection and trace propagation |

Additional test libraries may be selected per technology.

---

# 11. Linting Strategy

Linting should run before merge and as part of CI.

It should validate:

- coding conventions;
- common mistakes;
- unsafe patterns;
- unused imports;
- style;
- predictable project structure.

---

# 12. Java Linting and Static Analysis

Java services should use consistent static analysis appropriate to Spring Boot.

Possible checks include:

```text
Compiler warnings
Formatting
Style rules
Static defect detection
```

The exact tools may include appropriate Maven-integrated plugins.

The important requirement is consistency across services.

---

# 13. Next.js / TypeScript Linting

Frontend linting should detect:

- invalid React patterns;
- unsafe TypeScript;
- unused imports;
- accessibility issues where supported;
- inconsistent styles.

Linting should run during:

```text
local development
pre-commit / pre-push where desired
CI
```

---

# 14. Python Linting

The AI Service should use:

- formatting;
- linting;
- type checking where practical.

The AI codebase should not become exempt from normal software-quality standards merely because it integrates models.

---

# 15. Unit Testing

Unit tests validate isolated business logic.

Examples:

```text
Learner status transition
Membership scope
Practice scoring
Progress evidence interpretation
Assessment state transition
Entitlement calculation later
Scientific model calculation
```

---

# 16. Unit Test Principle

Unit tests should be:

- fast;
- deterministic;
- isolated;
- easy to run locally.

They should not require Kafka or a real database unless the feature genuinely requires integration testing.

---

# 17. Learner Service Unit Tests

Examples:

```text
Create learner
Update learner profile
Suspend learner
Reject invalid learner transition
```

Important invariant:

```text
Learner creation must not require organisation membership.
```

---

# 18. Organisation Service Unit Tests

Examples:

```text
Create organisation
Create membership
End membership
Create learner enrolment
Create educator assignment
Create coaching relationship
End coaching relationship
```

---

# 19. Coaching Scope Unit Tests

Critical cases:

```text
Coach relationship subject = Mathematics
      ↓
Mathematics access allowed
Biology access denied
```

---

# 20. Curriculum Unit Tests

Examples:

```text
Create concept
Publish concept
Create prerequisite
Prevent invalid relationship
Version curriculum structure
```

---

# 21. Library Unit Tests

Examples:

```text
Create resource
Publish resource
Archive resource
Save reading state
Create bookmark
Create highlight
```

Critical rule:

```text
Reading completion
≠
Mastery
```

Library logic must not infer mastery.

---

# 22. Learning Service Unit Tests

Examples:

```text
Create independent activity
Assign organisation activity
Assign coach activity
Start practice
Complete practice
Create revision activity
Create learning goal
```

---

# 23. Independent Learning Test

Critical architecture test:

```text
learnerId = valid
organisationId = null
coachRelationshipId = null
```

Result:

```text
Learning activity created successfully
```

This protects the learner-centred architecture from accidentally becoming school-dependent.

---

# 24. Assessment Unit Tests

Examples:

```text
Create question
Create assessment
Publish assessment
Start submission
Submit response
Complete submission
Mark submission
Publish result
```

---

# 25. Assessment Lifecycle Tests

Invalid transitions should fail.

Example:

```text
DRAFT
   ↓
CLOSED
```

may be invalid depending on the defined lifecycle.

---

# 26. Learner Progress Unit Tests

Examples:

```text
Record practice evidence
Record assessment evidence
Recalculate concept progress
Identify gap
Resolve gap
Generate recommendation
```

---

# 27. Evidence Tests

Critical rule:

```text
Source Evidence
     ≠
Derived Progress
```

A recalculation must not overwrite the authoritative source result.

---

# 28. AI Unit Tests

Unit-testable AI components include:

- context filtering;
- access filters;
- prompt construction;
- chunk selection;
- structured-response parsing;
- source validation;
- model adapter behaviour;
- safety-policy logic.

Model responses themselves require additional evaluation strategies.

---

# 29. Laboratory Unit Tests

When implemented, unit tests should cover:

- experiment lifecycle;
- experiment versions;
- variables;
- measurement validation;
- procedure progression;
- scientific model calculations;
- experiment completion.

---

# 30. Scientific Model Testing

Scientific model logic requires deterministic tests.

Example:

```text
Known Inputs
   ↓
Scientific Model
   ↓
Expected Known Result
```

Reference values should be scientifically validated.

---

# 31. Scientific Regression Tests

Once validated, scientific models should have regression datasets.

A future code change must not silently change expected scientific behaviour.

---

# 32. Component Testing

Component tests validate a complete module within one service.

Example:

```text
Assessment Application Layer
       +
Domain
       +
Repository abstraction
```

without requiring the entire platform.

---

# 33. Repository Tests

Persistence tests should verify:

- mappings;
- constraints;
- indexes where relevant;
- transactions;
- optimistic locking;
- queries.

---

# 34. PostgreSQL Integration Tests

Important persistence behaviour should be tested against actual PostgreSQL rather than relying only on in-memory database substitutes.

This matters because PostgreSQL-specific behaviour may differ.

---

# 35. Testcontainers

Where appropriate, containerised integration testing may provide:

```text
PostgreSQL
Kafka
```

during automated tests.

This improves realism and isolation.

---

# 36. Database Migration Tests

Every schema migration should be tested.

Validate:

```text
Empty database
   ↓
Apply all migrations
   ↓
Latest schema
```

and where practical:

```text
Previous production schema
   ↓
Apply new migrations
   ↓
Valid upgraded schema
```

---

# 37. Schema Ownership Tests

Architecture tests should ensure:

```text
learner-service
```

does not introduce migrations for:

```text
learning_schema
```

or another service's schema.

---

# 38. Cross-Schema Access Test

This architecture rule should ideally be testable:

```text
Service A DB user
      ↓
Attempts query on Service B schema
      ↓
Denied
```

Database permissions should support this.

---

# 39. API Integration Testing

Each API should be tested for:

- success;
- validation;
- authentication;
- authorisation;
- invalid identifiers;
- missing resources;
- conflict state;
- pagination;
- filtering;
- error structure.

---

# 40. API Contract Tests

Contracts should verify:

```text
HTTP method
path
request shape
response shape
status codes
error codes
```

---

# 41. OpenAPI Validation

Where APIs use OpenAPI, automated checks should detect divergence between:

```text
Documented Contract
```

and:

```text
Actual Implementation
```

---

# 42. Gateway Route Tests

Because the Gateway already exists, regression tests should verify the new project's routes.

Examples:

```text
/api/v1/learners/**
→ learner-service

/api/v1/library/**
→ knowledge-service / library module

/api/v1/learning/**
→ learning-service
```

---

# 43. Existing Gateway Regression Tests

Existing Gateway behaviour from prior projects must remain functional after modification.

Test:

- authentication filters;
- correlation IDs;
- rate limits;
- route forwarding;
- error handling;
- discovery integration.

---

# 44. Authentication Regression Tests

The existing Authentication Service should retain existing proven capabilities.

Regression tests must protect:

- login;
- logout;
- token refresh;
- role assignment;
- permission evaluation;
- account state.

---

# 45. New Authentication Alignment Tests

Add tests for project-specific roles and permissions.

Examples:

```text
LEARNER
TEACHER
TUTOR
ORGANISATION_ADMIN
CONTENT_MANAGER
```

and permissions such as:

```text
LEARNING:ASSIGN
ASSESSMENT:MARK
PROGRESS:VIEW
LABORATORY:START
```

---

# 46. Discovery Service Regression Tests

Verify:

```text
Service registers
Service becomes discoverable
Service failure removes/unhealthy instance
Gateway still discovers available instance
```

---

# 47. Kafka Integration Tests

Kafka tests should validate:

- publication;
- consumption;
- serialization;
- deserialization;
- partition key;
- event version;
- idempotency;
- retry;
- DLT;
- outbox.

---

# 48. Event Contract Tests

For each important event:

```text
Event Type
Event Version
Required Fields
Payload Types
Partition Key
```

should be tested.

---

# 49. Standard Event Envelope Test

Every event should contain required fields such as:

```text
eventId
eventType
eventVersion
occurredAt
producer
correlationId
payload
```

---

# 50. Event Ownership Test

Architecture tests should verify that:

```text
learning-service / assessment module
```

publishes:

```text
AssessmentMarked
```

and other services do not impersonate Assessment ownership.

---

# 51. Kafka Idempotency Test

Example:

```text
Given event EVT-123
When delivered twice
Then consumer creates one logical result
```

This is essential because the architecture assumes at-least-once delivery.

---

# 52. Transactional Outbox Test

Test:

```text
Business transaction commits
      ↓
Outbox record exists
```

Then:

```text
Publisher sends event
      ↓
Outbox marked published
```

---

# 53. Outbox Failure Test

Simulate:

```text
Kafka unavailable
```

Expected:

```text
Business transaction succeeds
Event remains in outbox
Kafka returns
Event publishes later
```

---

# 54. Retry Tests

Verify temporary consumer failure produces controlled retry.

Test:

```text
Failure
 ↓
Retry
 ↓
Success
```

without duplicate business state.

---

# 55. Dead-Letter Tests

Test permanently invalid event.

Expected:

```text
Retry policy exhausted
      ↓
DLT
```

with original event metadata preserved.

---

# 56. Projection Tests

Example:

```text
CoachRelationshipCreated
      ↓
Learning consumes event
      ↓
coach relationship projection created
```

Then:

```text
CoachRelationshipEnded
      ↓
projection access removed
```

---

# 57. Eventual Consistency Tests

End-to-end integration tests should account for asynchronous timing.

Avoid fixed sleeps where possible.

Prefer polling with timeout:

```text
Publish Event
   ↓
Wait until expected projection state
   ↓
Assert
```

---

# 58. Security Testing

Security testing should include:

- authentication;
- authorisation;
- relationship scope;
- organisation isolation;
- entitlement later;
- API abuse;
- input validation;
- secrets exposure;
- dependency vulnerabilities.

---

# 59. Authorisation Tests

Critical cases:

```text
Teacher A
→ Learner in assigned class
→ Allowed
```

```text
Teacher A
→ Learner in unrelated organisation
→ Denied
```

---

# 60. Coach Authorisation Test

```text
Coach
→ Mathematics learner progress
→ Allowed
```

```text
Same Coach
→ unrelated Biology progress
→ Denied
```

where relationship scope is Mathematics only.

---

# 61. Learner Self-Access Test

```text
Learner A
→ own profile
→ Allowed
```

```text
Learner A
→ Learner B profile
→ Denied
```

unless an explicit authorised relationship exists.

---

# 62. Organisation Isolation Tests

Test:

```text
Organisation A administrator
→ Organisation A data
→ Allowed
```

```text
Organisation A administrator
→ Organisation B data
→ Denied
```

---

# 63. Frontend Security Tests

Test that:

- privileged actions are hidden where appropriate;
- backend still denies manually constructed requests;
- sensitive data does not appear in URLs;
- tokens/secrets do not appear in public browser code.

---

# 64. Vulnerability Scanning

The project should use:

```text
Grype
```

for vulnerability scanning.

Targets may include:

- container images;
- application dependencies;
- packaged artifacts.

---

# 65. Grype in CI

Conceptually:

```text
Build Image
   ↓
Run Grype
   ↓
Evaluate Vulnerabilities
   ↓
Pass / Fail CI Policy
```

---

# 66. NVD

The project should use vulnerability intelligence from sources such as:

```text
NVD
National Vulnerability Database
```

to identify known CVEs affecting dependencies and runtime components.

---

# 67. Vulnerability Policy

Not every vulnerability has the same risk.

Evaluation should consider:

```text
Severity
Exploitability
Whether vulnerable code path is used
Available patch
Exposure
```

Critical/high exploitable vulnerabilities should receive priority.

---

# 68. Maven Dependency Tree

Java services should routinely use:

```text
mvn dependency:tree
```

to understand dependency relationships.

This is important when:

- identifying vulnerable transitive dependencies;
- resolving version conflicts;
- investigating duplicate libraries;
- upgrading Spring Boot.

---

# 69. Dependency Vulnerability Investigation

Example:

```text
Grype detects vulnerable library
      ↓
Maven Dependency Tree
      ↓
Determine which dependency introduced it
      ↓
Upgrade / exclude / override
```

---

# 70. Dependency Hygiene

Avoid adding dependencies where built-in framework functionality already exists.

Every dependency introduces:

- maintenance;
- security;
- compatibility risk.

---

# 71. Container Security Tests

Validate:

- vulnerable packages;
- non-root execution where configured;
- minimal runtime;
- absence of secrets;
- correct exposed ports.

---

# 72. Secret Scanning

CI should detect accidental inclusion of:

- credentials;
- tokens;
- provider keys;
- private keys.

---

# 73. Playwright

The project should use:

```text
Playwright
```

for browser-based end-to-end testing.

Primary browser engine:

```text
Chromium
```

---

# 74. Why Playwright

Playwright supports testing actual user journeys across:

```text
Next.js
   ↓
API Gateway
   ↓
Backend Services
```

It is particularly useful for verifying integration between frontend and backend behaviour.

---

# 75. Playwright Test Environments

E2E tests should normally run against:

```text
Dedicated test environment
```

or:

```text
isolated local/container environment
```

rather than production.

---

# 76. Core Playwright Journey — Login

Test:

```text
Open Login
   ↓
Enter Credentials
   ↓
Authenticate
   ↓
Load Learner Home
```

---

# 77. Core Playwright Journey — Independent Learning

This should become one of the most important E2E tests.

```text
Login
   ↓
Learner Profile
   ↓
Choose Subject
   ↓
Open Concept
   ↓
Find Resource
   ↓
Read
   ↓
Practise
   ↓
View Feedback
   ↓
View Progress
```

No organisation membership should be necessary.

---

# 78. Core Playwright Journey — Teacher

```text
Login as Teacher
   ↓
Open Assigned Class
   ↓
Open Learner
   ↓
Assign Learning
   ↓
Learner completes activity
   ↓
Teacher sees appropriate progress
```

---

# 79. Core Playwright Journey — Tutor

```text
Login as Tutor
   ↓
Open Authorised Learner
   ↓
Assign Mathematics Practice
   ↓
View Mathematics Progress
```

Then attempt unrelated scope:

```text
Open Biology Progress
   ↓
Denied / hidden
```

---

# 80. Core Playwright Journey — Library

```text
Search Resource
   ↓
Open Reader
   ↓
Bookmark
   ↓
Highlight
   ↓
Add Note
   ↓
Return Later
   ↓
Reading Position Restored
```

---

# 81. Core Playwright Journey — Assessment

```text
Start Assessment
   ↓
Answer Questions
   ↓
Autosave
   ↓
Submit
   ↓
Confirmation
   ↓
Result where permitted
```

---

# 82. Network Failure Browser Test

Using Playwright, simulate:

```text
Temporary network interruption
```

during:

```text
Assessment response
```

Verify appropriate UI recovery.

---

# 83. AI Browser Journey

```text
Open Concept
   ↓
Ask AI
   ↓
Receive Grounded Explanation
   ↓
View Sources
```

---

# 84. AI Failure Browser Test

Simulate AI unavailable.

Expected:

```text
Helpful error message
Core learning remains usable
```

---

# 85. Responsive Playwright Tests

Run important workflows using relevant viewport sizes:

```text
Desktop
Tablet
Mobile
```

Chromium should be the primary engine initially.

Additional browser engines may be added later where required.

---

# 86. Accessibility Testing

Accessibility tests should include both:

```text
Automated Checks
+
Manual Checks
```

Automated tools cannot detect every accessibility problem.

---

# 87. Keyboard Testing

Verify important journeys without a mouse:

- navigation;
- forms;
- reader;
- assessment;
- AI;
- future laboratory controls where practical.

---

# 88. Screen Reader Considerations

Important pages should use semantic structure and meaningful labels.

---

# 89. AI Testing Categories

AI requires several testing categories:

```text
Software Tests
Retrieval Tests
Prompt Tests
Grounding Tests
Safety Tests
Educational Evaluation
Regression Evaluation
```

---

# 90. AI Software Tests

Test deterministic code:

- API validation;
- prompt builder;
- context builder;
- access filter;
- response parser;
- model adapters.

---

# 91. RAG Retrieval Tests

Given a query:

```text
"Explain osmosis"
```

verify relevant approved:

```text
Osmosis concept
Biology resource
```

are retrieved.

---

# 92. RAG Security Test

Given:

```text
Teacher-only answer guide
```

that ranks highly semantically:

```text
Learner Retrieval
      ↓
Access filter removes source
```

before the source reaches the AI model.

---

# 93. RAG Version Test

Future Laboratory example:

```text
Experiment attempt = Version 2
```

AI explanation must retrieve:

```text
Experiment Version 2
```

not Version 3.

---

# 94. Grounding Test

Validate that generated factual claims are supported by the supplied source context.

This should be especially strict for:

- science;
- mathematics;
- curriculum;
- experiments.

---

# 95. AI Hallucination Regression Set

Create a controlled evaluation dataset of known educational questions.

Run it regularly when:

- prompt changes;
- model changes;
- retrieval changes;
- embedding changes.

---

# 96. Learner Explanation Analysis Tests

Provide known learner explanations containing:

```text
Correct understanding
Partial understanding
Common misconception
Missing concept
```

Evaluate whether AI analysis remains pedagogically useful.

---

# 97. AI Mastery Boundary Test

Verify:

```text
AI says learner explanation is correct
```

does not directly create:

```text
Mastery = true
```

The output must follow the defined evidence pipeline.

---

# 98. AI Assessment Policy Test

If:

```text
Assessment AI Policy = AI_DISABLED
```

then:

```text
AI hint request
→ denied
```

---

# 99. AI Evaluation Requires Educators

Important AI educational behaviours should be evaluated by:

- teachers;
- subject experts;
- curriculum specialists;

not only software engineers.

---

# 100. AI Determinism Limitation

Generative AI may not return identical text on every run.

Tests should avoid fragile exact-string matching where inappropriate.

Prefer evaluating:

- structure;
- required concepts;
- prohibited behaviour;
- source references.

---

# 101. Performance Testing

Performance testing should measure user-critical workloads.

Initial workloads include:

```text
Login
Library Search
Resource Retrieval
Practice Submission
Assessment Submission
Progress Retrieval
```

Later:

```text
AI Request
Experiment Simulation
```

---

# 102. Load Testing

Load tests should simulate realistic concurrency rather than arbitrary massive traffic.

Example:

```text
100 concurrent learners
500 concurrent learners
```

based on expected pilot usage.

---

# 103. Assessment Burst Testing

Formal assessment can create traffic spikes.

Test concurrent:

```text
Start
Autosave
Submit
```

operations.

---

# 104. Kafka Load Testing

Measure:

```text
event throughput
producer latency
consumer lag
projection latency
```

---

# 105. AI Load Testing

Measure:

```text
concurrency
model latency
retrieval latency
provider rate limits
token usage
```

---

# 106. Database Performance Testing

Measure:

- slow queries;
- index effectiveness;
- connection pool saturation;
- transaction contention.

---

# 107. Future Laboratory Load Testing

When implemented:

```text
Concurrent Experiment Sessions
Simulation Execution
Measurement Persistence
Asset Loading
Experiment Completion Events
```

should be tested.

---

# 108. Reliability Testing

Test failure scenarios deliberately.

Examples:

```text
Kafka unavailable
Database unavailable
AI provider unavailable
Object storage unavailable
Service instance crashes
```

---

# 109. Kafka Failure Test

Expected behaviour:

```text
Kafka Down
   ↓
Domain transaction succeeds where appropriate
   ↓
Outbox accumulates
   ↓
Kafka recovers
   ↓
Events publish
```

---

# 110. AI Failure Test

Expected:

```text
AI unavailable
   ↓
AI endpoint degrades gracefully
   ↓
Library / Learning / Assessment continue
```

---

# 111. Object Storage Failure Test

Expected:

```text
Book file unavailable
```

but unrelated learning features should not necessarily fail.

---

# 112. Observability Testing

Observability should itself be tested.

Verify:

```text
Correlation ID propagation
Trace propagation
Expected metrics
Expected logs
Expected alerts
```

---

# 113. OpenTelemetry

The project should use:

```text
OpenTelemetry
```

to instrument and propagate telemetry.

Primary uses include:

- trace context;
- distributed traces;
- selected metrics where architecture supports it.

---

# 114. Trace Propagation Test

Example:

```text
Frontend request
   ↓
Gateway
   ↓
Learning Service
```

should preserve the trace/correlation context.

---

# 115. Kafka Trace Propagation

Where appropriate:

```text
HTTP Request
   ↓
Outbox Event
   ↓
Kafka
   ↓
Consumer
```

should retain trace/correlation information.

---

# 116. Jaeger

The project should use:

```text
Jaeger
```

for distributed trace visualisation.

Jaeger should make it possible to inspect:

```text
Gateway
   ↓
Owning Service
   ↓
Database
```

and relevant asynchronous relationships.

---

# 117. Jaeger Testing

During integration testing, verify expected spans exist.

Example:

```text
POST /api/v1/learning/activities
```

should show:

```text
Gateway span
Learning Service span
Database span
```

where instrumentation supports them.

---

# 118. Trace Privacy

Traces must not include full:

- learner notes;
- passwords;
- tokens;
- private AI prompts;
- assessment responses.

---

# 119. Audit Testing

Verify significant actions create audit records.

Examples:

```text
Role Assigned
Membership Ended
Coach Relationship Ended
Assessment Published
Result Overridden
Experiment Published
```

---

# 120. Audit Immutability Test

Ordinary application roles must not be able to modify historical audit records.

---

# 121. Logging Tests

Verify:

```text
password
token
secret
```

are not written to logs.

---

# 122. Correlation Error Test

When an API fails:

```text
Error Response
```

should include a correlation reference where appropriate.

Operators should be able to find the corresponding trace/log.

---

# 123. CI Quality Gates

A pull request should normally pass:

```text
Compilation
Linting
Unit Tests
Selected Integration Tests
Security Scan
Dependency Checks
```

before merge.

---

# 124. CI Pipeline

Conceptually:

```text
Commit
   ↓
Lint
   ↓
Compile / Build
   ↓
Unit Tests
   ↓
Integration Tests
   ↓
Dependency Analysis
   ↓
Grype Scan
   ↓
Package
   ↓
Container Build
   ↓
Container Scan
```

---

# 125. E2E Pipeline

Playwright E2E tests may run:

```text
After deployment to test/staging
```

rather than during every lightweight local build.

---

# 126. Critical E2E Gate

Before major production release, at minimum run:

```text
Login
Independent Learning
Library Reader
Practice
Assessment
Progress
```

when those capabilities exist.

---

# 127. Test Data Strategy

Tests should use controlled:

```text
Synthetic Learners
Synthetic Teachers
Synthetic Organisations
Synthetic Resources
```

Avoid using production learner data in ordinary testing.

---

# 128. Test Personas

Useful test personas include:

```text
Independent Learner
School Learner
Teacher
Private Tutor
Organisation Admin
Content Manager
Platform Admin
Parent / Guardian later
```

---

# 129. Independent Learner Persona

Critical because the platform must not accidentally become school-dependent.

This persona has:

```text
Learner Profile
No Organisation Membership
No Coach Relationship
```

and must still be able to learn.

---

# 130. Multi-Context Learner Persona

Create a test learner with:

```text
School A
Private Mathematics Tutor
Holiday Programme
Personal Learning
```

This tests context separation.

---

# 131. Multi-Context Privacy Test

Verify:

```text
Math Tutor
```

cannot access:

```text
School Biology Data
```

without appropriate scope.

---

# 132. Test Data Isolation

Each automated test should minimise dependence on shared mutable test records.

Parallel tests should not corrupt one another.

---

# 133. Test Environment Reset

Testing infrastructure should support:

- database reset;
- migration;
- fixture loading;
- Kafka topic cleanup where appropriate.

---

# 134. Contract Fixture Versioning

Event and API test fixtures should be versioned alongside contracts.

---

# 135. Regression Testing

Every confirmed defect should ideally produce:

```text
Regression Test
```

before or alongside its fix.

This prevents recurrence.

---

# 136. Architectural Regression Tests

Architecture itself can regress.

Examples to prevent:

```text
Learning starts querying knowledge_schema directly.
```

```text
Learner suddenly requires organisation_id.
```

```text
AI starts updating mastery directly.
```

These should have explicit tests/checks where feasible.

---

# 137. Architecture Test — No Cross-Schema Repositories

Static architecture tests can inspect package/dependency boundaries where practical.

---

# 138. Architecture Test — Backend Communication

Backend services should not quietly introduce direct REST clients for normal domain integration.

Code review/static checks should identify unauthorised service-to-service REST dependencies.

---

# 139. Architecture Test — Domain Ownership

Example:

```text
Assessment Result
```

must remain Assessment-owned.

Learner Progress tests should reference it as external evidence rather than persisting a competing result.

---

# 140. Architecture Test — User vs Learner

Verify:

```text
Authentication User
```

and:

```text
Learner Profile
```

remain separate concepts.

---

# 141. Architecture Test — School Optionality

At service, API, database and browser levels verify:

```text
school / organisation membership
```

is optional for personal learning.

---

# 142. Architecture Test — Permission vs Entitlement

When commercial access is eventually implemented:

```text
Permission
```

and:

```text
Entitlement
```

must be tested separately.

This functionality remains deferred.

---

# 143. Virtual Laboratory QA Strategy

The Laboratory requires normal software QA plus scientific validation.

Therefore:

```text
Software Correctness
      +
Scientific Correctness
      +
Educational Correctness
```

must all be tested.

---

# 144. Laboratory Software Tests

Validate:

```text
Experiment Start
Procedure
Action Processing
Observation
Measurement
Analysis
Reflection
Completion
Persistence
Events
```

---

# 145. Scientific Validation Tests

For each scientific model:

```text
Known Conditions
     ↓
Expected Scientific Outcome
```

must be validated against trusted references or expert-reviewed models.

---

# 146. Scientific Edge Cases

Test:

- zero values;
- minimum/maximum values;
- impossible inputs;
- invalid units;
- extreme conditions;
- state boundaries.

---

# 147. Scientific Unit Tests

Example conceptual chemistry test:

```text
Known concentration
Known volume
Known reaction
      ↓
Expected calculated result
```

---

# 148. Experiment Version Regression

Published experiment version should not change.

Test:

```text
Attempt references Version 2
      ↓
Version 3 published
      ↓
Old attempt still resolves Version 2
```

---

# 149. Laboratory AI Boundary Test

Test:

```text
Scientific simulation result = X
AI explains result
```

AI must not alter:

```text
X
```

---

# 150. Laboratory Browser E2E

With Playwright + Chromium:

```text
Discover Experiment
   ↓
Start
   ↓
Manipulate Variables
   ↓
Record Observation
   ↓
Record Measurement
   ↓
Analyse
   ↓
Reflect
   ↓
Complete
```

---

# 151. Laboratory Responsive Test

Test important experiments on:

```text
Desktop
Tablet
Mobile
```

2D-first design should perform acceptably on modest devices.

---

# 152. Laboratory Performance Testing

Test:

```text
Simulation frame responsiveness
Asset loading
Server processing
Concurrent attempts
Measurement persistence
```

---

# 153. Educational Acceptance Testing

Some quality questions cannot be answered by automated software tests.

Educators should review whether:

- explanations are understandable;
- practice is appropriate;
- progress terminology is useful;
- feedback is educationally sound;
- laboratory activities teach intended outcomes.

---

# 154. User Acceptance Testing

Pilot learners and educators should perform realistic workflows.

Their feedback should influence:

- UX;
- terminology;
- learning flow;
- complexity;
- usability.

---

# 155. Pilot Testing

Before large rollout, use controlled pilots.

Example:

```text
Small Learner Group
      ↓
Observe Usage
      ↓
Collect Feedback
      ↓
Fix Problems
      ↓
Expand
```

---

# 156. Pilot Success Should Not Be Only Technical

A technically stable system may still fail educationally.

Pilot evaluation should ask:

```text
Can learners use it?
Do they understand it?
Does it help them learn?
Do teachers/tutors find it useful?
Where do they become confused?
```

---

# 157. Quality Metrics

Possible software-quality measures:

```text
Test pass rate
Defect rate
Escaped defects
Critical vulnerability count
API failure rate
E2E stability
```

---

# 158. Test Coverage

Coverage may be measured, but percentage alone is not a quality guarantee.

A service with:

```text
95% coverage
```

may still miss important architecture scenarios.

Focus on meaningful behaviour.

---

# 159. High-Risk Test Priority

Highest-priority tests should protect:

```text
Authentication
Access control
Assessment submission
Progress evidence
Data ownership
Kafka event delivery
AI privacy
Scientific correctness
```

---

# 160. Defect Severity

Possible classification:

```text
Critical
High
Medium
Low
```

---

# 161. Critical Defect Examples

Examples:

```text
Learner can view another learner's private data
Official grades corrupted
Assessment submissions lost
Authentication bypass
Scientific simulation produces invalid authoritative result
```

---

# 162. High Defect Examples

Examples:

```text
Practice completion not reaching progress
AI exposes restricted source
Teacher assignment cannot be created
Reader repeatedly loses position
```

---

# 163. Release Blocking

Production release should be blocked by:

- unresolved critical defects;
- unacceptable high-risk security vulnerabilities;
- failing critical E2E flows;
- failed migrations;
- incompatible API/event contracts.

---

# 164. Known Defects

Non-critical known defects may be accepted explicitly with:

```text
Owner
Severity
Impact
Workaround
Target Fix
```

---

# 165. Quality Ownership

Quality is not owned only by testers.

It is shared by:

```text
Developers
Architects
QA
Educators
Security
Operations
Product
```

---

# 166. Developer Responsibility

Developers should:

- write unit tests;
- maintain integration tests;
- fix linting;
- investigate vulnerabilities;
- maintain service contracts.

---

# 167. QA Responsibility

QA should focus on:

- cross-feature behaviour;
- regression;
- browser journeys;
- edge cases;
- exploratory testing;
- release confidence.

---

# 168. Educator Responsibility

Subject experts should validate:

- educational correctness;
- generated practice;
- AI explanations;
- assessment interpretation;
- laboratory science.

---

# 169. Security Responsibility

Security review should validate:

- authentication;
- authorisation;
- dependency risk;
- secrets;
- access isolation.

---

# 170. Operations Responsibility

Operations should validate:

- deployment;
- monitoring;
- tracing;
- backup;
- recovery;
- environment health.

---

# 171. Definition of Done

A feature should not be considered complete merely because:

```text
Code works on developer machine.
```

Definition of Done may include:

```text
Implementation complete
Unit tests pass
Lint passes
Integration tests pass
API/event contract updated
Security considered
Observability added
Documentation updated
Critical E2E path passes
```

where applicable.

---

# 172. Service Definition of Done

For a new service:

```text
Service builds
Database migrations exist
Health endpoint works
Authentication configured
Permissions defined
API documented
Kafka contracts documented
Tests pass
Telemetry integrated
Container builds
Grype scan passes policy
```

---

# 173. Existing Foundation Definition of Done

For reused Gateway, Discovery, Authentication and infrastructure:

```text
Existing capability reviewed
      ↓
Gap identified
      ↓
Required modification applied
      ↓
Existing regression suite passes
      ↓
New platform-specific tests pass
```

This is preferable to rebuilding them.

---

# 174. OpenTelemetry Definition of Done

A new production service should expose appropriate:

```text
traces
metrics
correlation context
```

through OpenTelemetry-compatible instrumentation.

---

# 175. Jaeger Definition of Done

Important integration paths should be visible in Jaeger during staging/integration validation.

---

# 176. Security Definition of Done

Before production:

```text
Grype scan
Dependency investigation where needed
Secrets scan
Authorisation tests
Input-validation tests
```

must be completed according to project policy.

---

# 177. Browser Definition of Done

Important learner-facing features should have Playwright coverage.

Examples:

```text
Login
Resource Access
Practice
Assessment
Progress
```

---

# 178. Test Automation Layers

Conceptually:

```text
Developer Workstation
      ↓
Fast Unit + Lint

Pull Request
      ↓
Unit + Integration + Security

Test/Staging Deployment
      ↓
Playwright + Contract + Observability

Pre-Production
      ↓
Regression + Load + Security + UAT
```

---

# 179. CI Failure Behaviour

A failed quality gate should fail the pipeline visibly.

Do not allow:

```text
Security scan failed
but pipeline marked green
```

without an explicit approved exception.

---

# 180. Vulnerability Exception Process

If a vulnerability cannot immediately be removed, document:

```text
CVE
Severity
Affected component
Actual exposure
Reason for temporary acceptance
Compensating control
Planned remediation
Owner
```

---

# 181. Testing Existing Infrastructure

Because the infrastructure baseline comes from prior projects, testing should focus on compatibility.

Example:

```text
Existing Kafka configuration
      ↓
Does it satisfy event architecture?
```

rather than automatically replacing it.

---

# 182. Existing Authentication Compatibility Checklist

Review:

```text
JWT/session model
Role model
Permission model
Account lifecycle
Password/reset
Gateway integration
Token propagation
Audit behaviour
```

Add only what the education platform needs.

---

# 183. Existing Gateway Compatibility Checklist

Review:

```text
Route configuration
Authentication filter
Error response
Correlation ID
OpenTelemetry integration
Rate limiting
CORS
Service discovery
```

---

# 184. Existing Discovery Compatibility Checklist

Review:

```text
Registration
Health integration
Service naming
Multiple instances
Gateway discovery
Failure behaviour
```

---

# 185. Existing Infrastructure Compatibility Checklist

Review:

```text
Docker configuration
PostgreSQL
Kafka
Observability
Secrets
Environment variables
CI/CD
Container registry
```

Reuse where aligned.

---

# 186. Quality Architecture Summary

```text
                         SOURCE CODE
                              │
                              ▼
                           LINTING
                              │
                              ▼
                         UNIT TESTS
                              │
                              ▼
                     INTEGRATION TESTS
                              │
             ┌────────────────┼────────────────┐
             ▼                ▼                ▼
         PostgreSQL         Kafka        API Contracts
             │                │
             └────────────────┼────────────────┘
                              ▼
                       SECURITY SCANS
                     Grype / NVD / Maven
                              │
                              ▼
                        DEPLOY TO TEST
                              │
                              ▼
                   PLAYWRIGHT + CHROMIUM
                              │
                              ▼
                    OPENTELEMETRY TRACES
                              │
                              ▼
                           JAEGER
                              │
                              ▼
                     RELEASE VALIDATION
```

---

# 187. Architectural Quality Invariants

The testing strategy must protect these rules:

1. Existing Gateway, Discovery, Authentication and infrastructure are reused unless modification is justified.
2. Reused foundations must receive regression testing.
3. Learners can operate without organisation membership.
4. User and Learner remain different concepts.
5. Organisations do not own learner identity.
6. Tutor/coach access remains scoped.
7. No cross-schema application SQL.
8. No uncontrolled synchronous backend REST chains.
9. Kafka consumers are idempotent.
10. Important producer transactions use outbox.
11. Assessment owns official results.
12. Learner Progress owns progress interpretation.
13. AI does not directly establish mastery.
14. AI retrieval respects permissions.
15. AI failure does not disable core education.
16. Subscription functionality remains deferred.
17. Scientific simulation determines Laboratory outcomes.
18. Laboratory experiment versions remain historically reproducible.
19. Grype and vulnerability intelligence are part of CI/security QA.
20. Maven dependency relationships are understood before dependency remediation.
21. Playwright + Chromium cover critical browser journeys.
22. OpenTelemetry provides trace context.
23. Jaeger supports distributed trace investigation.
24. Observability must not leak sensitive learner content.
25. Production releases are blocked by critical quality failures.

---

# 188. Final Testing Principle

The project should not test only:

> **Does this endpoint return 200?**

It must test:

> **Does the complete educational workflow behave correctly, securely and consistently with the architecture?**

The quality process should therefore protect:

```text
Code
 ↓
Service
 ↓
API
 ↓
Event
 ↓
Database
 ↓
Security
 ↓
Frontend
 ↓
Learner Journey
 ↓
Educational Outcome
```

For reused infrastructure:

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

For new educational capabilities:

```text
Design
  ↓
Implement
  ↓
Test
  ↓
Trace
  ↓
Validate
  ↓
Pilot
  ↓
Improve
```

And for the future Virtual Laboratory:

```text
Software Correctness
       +
Scientific Correctness
       +
Educational Correctness
       =
Acceptable Laboratory Quality
```

The final rule is:

> **Reuse proven foundations, test architectural boundaries, automate repeatable quality checks, use Playwright and Chromium for real learner journeys, use Grype and vulnerability intelligence to protect dependencies and containers, use Maven dependency analysis to understand Java risk, use OpenTelemetry and Jaeger to make distributed behaviour visible, and treat educational correctness—not merely technical success—as the ultimate measure of platform quality.**

---

# 189. Verification Tiers and Testing Cadence

> **Owner-approved governance update (2026-10-22).** Sections 1-188 above remain the complete
> catalogue of *what* must be testable. Sections 189-195 below are the authoritative policy for
> *when* and *how often* each category of check actually runs during ordinary implementation.
> They do not remove, weaken or replace any requirement above. `AGENTS.md` sections 101-105
> summarise this policy for agents; this document is the detailed, authoritative version both
> point to.

The previous working pattern — re-running the full unit/integration suite, a full Playwright
pass, and a full Grype scan after nearly every small edit — consumed implementation time without
adding proportional confidence, because most individual edits do not change the risk profile of
the whole system. The corrected model ties verification effort to the size of the change and the
risk it carries:

```text
Level 1: Individual Task        → implement, do not broadly re-verify
Level 2: Completed Functional Slice → targeted verification at the boundary
Level 3: Major Milestone        → broader proportionate regression
Level 4: Release / Deployment   → full mandatory gate, no shortcuts
```

## Level 1 — Individual implementation task

Examples: one DTO, one repository method, one small UI component, one validation rule, one
Checkstyle fix, one renamed field.

```text
Continue implementing toward the enclosing functional slice.
Do not run the full unit/integration suite for the whole service.
Do not run Grype merely because source code changed.
Do not run the full Playwright suite.
Avoid repeated full application rebuilds unless technically necessary to proceed.
```

A compile check, a single targeted test, or a focused manual verification is appropriate at this
level when it is the fastest way to confirm the specific change is correct. The distinction is
between *a quick, targeted check* and *re-running everything that previously passed*.

Section 190's high-risk categories are the exception: a Level 1 change touching one of them still
requires a timely, focused check immediately, not deferred to the next slice boundary.

## Level 2 — Completed functional slice

A functional slice (section 191) is a coherent, demonstrable capability — not an arbitrary batch
size, and not a single isolated edit. On completing one:

```text
1. Run the unit tests for the components the slice touched.
2. Run the integration tests the slice's behaviour depends on.
3. Run the relevant API/contract tests.
4. Run the Playwright journeys the slice actually changes (section 194) — not the full suite
   unless the slice plausibly affects a shared component (auth, routing, layout).
5. Verify the slice's documented acceptance criteria directly.
6. Record the result in the verification evidence register (section 192).
7. Continue to the next planned slice.
```

Do not run suites unrelated to the slice merely because the slice finished — e.g. completing a
Learning feature does not justify re-running Library's or Curriculum's full suite if neither was
touched.

## Level 3 — Major milestone

Examples: a completed implementation phase, a full business module, several integrated slices
that together change end-to-end behaviour, a consolidation or architecture-boundary change.

Run broader testing proportionate to what actually changed across the milestone: the full backend
suite for every service that changed, the full Playwright suite if any browser-facing surface
changed, and a fresh Grype scan if any dependency or image changed. This is where comprehensive
regression belongs — not after every Level 1 edit.

## Level 4 — Release / deployment

Run every mandatory release, regression, security, migration, performance and acceptance check
already required by sections 123, 163, 171 and 187. CI (`.github/workflows/ci.yml`) already runs
full build/test/dependency-tree/Checkstyle/Grype/Playwright on every push and pull request — this
is the project's existing Level 4 gate. An interactive agent session doing ordinary implementation
work does not need to duplicate that pipeline locally; it should rely on it, and only run the
equivalent checks interactively when CI is not an available option for the task at hand (for
example, verifying a live-deployed change against a running local stack, which CI cannot do).

Never weaken, skip, or treat as optional any check this level already requires, regardless of how
much implementation speed that would gain.

---

# 190. High-Risk Verification Triggers

Independent of tier, a change touching any of the following requires timely, focused
verification before moving on to the next task — this exception exists specifically so that
tier-based pacing (section 189) never becomes an excuse to accumulate untested risk in these
areas:

```text
Transaction atomicity
Data integrity
Idempotency
Concurrency safety
Authorization and access control
Relationship / organisation / tenant isolation
Database migration correctness
Security-sensitive functionality
Kafka event delivery and outbox correctness
Audit integrity
Mandatory compliance requirements
Scientific-model correctness (Virtual Laboratory, sections 143-152)
Financial or inventory correctness (if and when such capability exists)
```

The required response is a *targeted* check scoped to the actual risk — not re-running the entire
pipeline. A migration change needs a migration test, not a full Playwright pass. An authorization
change needs an authorization test, not a full Grype rescan.

---

# 191. Functional Slice Is the Normal Unit of Testing

A functional slice is a coherent, demonstrable business capability — the smallest unit of work
this project tracks as verified. It normally includes whatever subset of frontend, backend,
database, business rules, permissions and integrations the capability actually needs; it is not
required to touch every layer when the capability doesn't call for it.

```text
Example slices already delivered on this project:
Independent learner profile creation and preferences
Curriculum browse (framework/level/subject/concept/outcome)
Library catalogue, reading, bookmarks, highlights, annotations
Independent learning goal / activity / session lifecycle
Practice attempt with automatic feedback
Assessment question authoring
Assessment question-bank grouping
Assessment assembly and one-way publication
Learner assessment attempt with OPEN access policy
Assessment domain events
```

A slice is not:

```text
A single DTO
A single repository method
A single UI component in isolation
A single Checkstyle fix
```

Those are Level 1 tasks (section 189) that compose into a slice; they do not individually trigger
Level 2 verification.

---

# 192. Verification Evidence Register and Reuse

The authoritative, living register is
`docs/project-management/10-verification-evidence-register.md`. It exists so that previously
executed, still-valid verification is reused rather than repeated, while previously failed or
invalidated verification is never silently assumed to be fine.

Each register entry should record, as applicable:

```text
Check identification (what was run)
Related feature / component / slice
Source revision or change fingerprint
Test code and configuration fingerprint
Dependency / artifact fingerprint (image digest, lockfile hash, etc.)
Verification environment
Last execution date
Execution result
Evidence location (log path, report path, CI run link)
Known failures
Conditions that would require re-execution
```

Before re-running any check, classify it:

```text
Previously passed and still applicable  -> reuse, do not re-run
Previously failed                        -> still open; do not claim it passed
Invalidated by a relevant change         -> re-run
Not yet verified                         -> run it
Due for a scheduled/mandatory reassessment -> run it regardless of code changes
```

A session restart, by itself, invalidates nothing. Evidence is invalidated by changes to its
recorded fingerprints (source, test code, dependencies, environment) — not by the passage of time
or the start of a new agent session, except where a check is explicitly scheduled/periodic (for
example, Grype's "unchanged dependencies are not permanently safe" rule in section 193).

Never report reused historical evidence as if it were just executed. Never use a valid-but-
unrelated piece of evidence to paper over a check that genuinely has not run, or one that failed.

---

# 193. Grype Scanning Cadence

Re-scan when, and only when, one of these is true:

```text
A dependency (direct or transitive) changed
A container image or packaged artifact changed
The Grype configuration or database meaningfully changed
A newly relevant security advisory applies to an already-identified finding
A scheduled or release-gated scan is due
```

Do not re-scan an unchanged image merely because unrelated application source code changed
elsewhere in the repository — a change to one service's controller does not invalidate another
service's already-scanned image, and does not even invalidate the *same* service's image scan if
its dependency set and base image are unchanged.

CI (`.github/workflows/ci.yml`, `image-scan` job) already scans every service's image on every
push and pull request. During ordinary interactive implementation, prefer that scheduled run over
a redundant interactive scan; run Grype interactively when actively investigating a specific
finding, verifying a dependency upgrade, or performing a release-gate check CI has not yet run.

This does not relax section 67's severity triage or section 180's exception-documentation
requirement, and it does not mean scanning less often overall — unchanged dependencies can still
develop new disclosed vulnerabilities with no code change at all, so periodic/release re-scanning
must continue regardless of implementation activity.

---

# 194. Playwright Execution Cadence

Select tests by the affected journey during implementation, rather than defaulting to the full
suite:

```text
Level 1 (individual task): no Playwright run.
Level 2 (completed slice): the specific journeys the slice touches.
Level 3 (major milestone): broader relevant regression across the milestone's journeys.
Level 4 (release): the full required suite (section 126/177), no exceptions.
```

"The journeys the slice touches" includes any journey that shares a component the slice modified
— a change to shared layout, authentication, or the API proxy's route allowlist should re-run
every journey that depends on it, not just the one the slice was nominally about, because a
shared-component regression is exactly the failure mode isolated per-feature testing would miss.

Do not run the full suite after a small, non-browser-facing backend change with no frontend
impact. Do run it in full before a release or major milestone, and immediately whenever a change
could plausibly affect a shared component used by many journeys, even outside a formal milestone.

---

# 195. Reconciling This Cadence With Existing Quality Gates

Sections 189-194 govern *pacing* — they change nothing about *what* must eventually be true.
They do not:

```text
Remove any required test category from sections 1-188.
Lower the CI quality gates in section 123.
Change what blocks a release in section 163.
Relax the Definition of Done in section 171.
Weaken any architectural quality invariant in section 187.
Excuse hiding a failing test or an unresolved risk.
```

They do change:

```text
When a given check runs during ordinary implementation.
How much of the suite runs at a given point.
Whether a previously-passed, still-valid result may be reused instead of re-executed.
```

If any instruction elsewhere in project documentation appears to require full-suite re-execution
after every minor change, sections 189-194 take precedence for ordinary implementation pacing;
mandatory release/security gates (section 123, 163, 176, 180) are never superseded by this
reconciliation.