# API & INTEGRATION DESIGN

## Learner-Centred Digital Education and Knowledge Platform

**Document:** API & Integration Design  
**Version:** 2.0  
**Status:** Design Baseline  
**Parent Documents:** System Architecture Document; Detailed Service & Module Design; Data Architecture & Database Design  
**API Style:** Resource-oriented HTTP APIs through API Gateway  
**Backend Integration:** Apache Kafka  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines how the platform's frontend, backend services, event-driven components, AI capabilities, commercial entitlements, and future Virtual Laboratory communicate.

It establishes API boundaries, Gateway responsibilities, frontend-to-backend communication, service API ownership, versioning, authentication and authorisation, relationship-aware access, entitlements, request/response standards, error handling, idempotency, Kafka conventions, event ownership, local projections, and asynchronous workflows.

The objective is to ensure that integration reflects business-domain ownership instead of creating hidden coupling.

---

# 2. Core Integration Model

The platform uses two primary communication styles:

```text
Synchronous
Client → Next.js → API Gateway → Backend Service

Asynchronous
Backend Service → Kafka → Backend Service
```

The established rule is:

> Business services do not depend on direct synchronous REST calls to one another for normal domain integration.

Recurring cross-domain information needs should use Kafka-fed local projections.

---

# 3. Mandatory Integration Rules

1. Frontend traffic goes through the API Gateway.
2. Backend domain integration uses Kafka.
3. Services do not directly query another service's database schema.
4. Each business record has one authoritative owner.
5. Kafka events represent business facts, not remote database queries.
6. Consumers may maintain non-authoritative local projections.
7. AI is not authoritative for curriculum, grades, learner identity, progress truth, or scientific outcomes.
8. Permission and commercial entitlement are separate.
9. Independent learners must not require `schoolId` or `organisationId` on every operation.
10. The future Laboratory is represented in API and event architecture even before deployment.

---

# 4. API Gateway

The API Gateway is the public entry point into the backend.

Baseline:

```text
/api/v1/*
```

Responsibilities include routing, authentication enforcement, request correlation, security controls, rate limiting where required, service discovery, API versioning, and controlled exposure of backend services.

The Gateway must not own core educational business logic.

---

# 5. Gateway Route Groups

```text
/api/v1/auth/**             → authentication-service
/api/v1/learners/**         → learner-service
/api/v1/organisations/**    → organisation-service
/api/v1/curriculum/**       → knowledge-service / curriculum module
/api/v1/library/**          → knowledge-service / library module
/api/v1/learning/**         → learning-service
/api/v1/assessments/**      → learning-service / assessment module
/api/v1/progress/**         → learner-progress-service
/api/v1/ai/**               → ai-service
/api/v1/subscriptions/**    → subscription-service/module
/api/v1/notifications/**    → notification-service
/api/v1/analytics/**        → analytics-service
/api/v1/audit/**            → audit-service
/api/v1/laboratory/**       → laboratory-service   # future
```

---

# 6. API Versioning

External APIs use explicit versions:

```text
/api/v1/
```

Breaking contract changes should introduce a new version rather than silently changing established behaviour.

---

# 7. Resource-Oriented API Design

Preferred:

```text
GET /api/v1/library/resources
```

Avoid exposing persistence details such as:

```text
GET /api/v1/resource_table
```

APIs represent business resources, not database tables.

---

# 8. Authentication API

Conceptual endpoints:

```text
POST /api/v1/auth/login
POST /api/v1/auth/logout
POST /api/v1/auth/refresh
GET  /api/v1/auth/me
```

A successful authentication context may include:

```text
user_id
roles
permissions
```

Role alone does not prove access to a specific learner.

---

# 9. Relationship-Aware Authorisation

Learner-data access may require:

```text
Identity
+
Permission
+
Relationship
+
Context
```

A teacher with `PROGRESS:VIEW` must still have an authorised relationship covering the requested learner.

A generic `TEACHER` role must not grant access to all learners.

---

# 10. Entitlement-Aware Access

Paid/restricted capabilities may additionally require entitlement:

```text
Permission
+
Relationship where required
+
Entitlement
=
Feature Access
```

Example:

```text
LABORATORY:START
+
VIRTUAL_LAB entitlement
+
experiment access
=
Allowed
```

---

# 11. Learner API

Learner Service owns learner profiles.

```text
POST   /api/v1/learners
GET    /api/v1/learners/{learnerId}
PATCH  /api/v1/learners/{learnerId}
GET    /api/v1/learners/{learnerId}/preferences
PATCH  /api/v1/learners/{learnerId}/preferences
GET    /api/v1/learners/me
```

Creating a learner must not require school membership.

---

# 12. Organisation API

```text
GET    /api/v1/organisations
POST   /api/v1/organisations
GET    /api/v1/organisations/{organisationId}
PATCH  /api/v1/organisations/{organisationId}
```

Organisation types may include schools, coaching centres, academies, and educational programmes.

---

# 13. Organisation Membership API

```text
GET   /api/v1/organisations/{organisationId}/memberships
POST  /api/v1/organisations/{organisationId}/memberships
GET   /api/v1/organisations/{organisationId}/memberships/{membershipId}
PATCH /api/v1/organisations/{organisationId}/memberships/{membershipId}
POST  /api/v1/organisations/{organisationId}/memberships/{membershipId}/suspend
POST  /api/v1/organisations/{organisationId}/memberships/{membershipId}/end
GET   /api/v1/organisations/memberships/by-user/{userId}
```

The by-user read is a paged account-administration view owned by Organisation.
It requires the global Authentication `ADMIN` or `SUPER_ADMIN` role together with `USER:VIEW`;
an `ORG_ADMIN` membership alone does not grant it. The response contains organisation identity,
name/type and membership role/status/dates, with no learner profile or private content.
`page` defaults to 0 and `size` defaults to 20 (maximum 100). The response includes `content`,
`totalElements`, `page` and `totalPages`, ordered newest membership first.

---

# 14. School Structure API

School-specific structures remain within Organisation Service:

```text
GET /api/v1/organisations/{organisationId}/academic-years
GET /api/v1/organisations/{organisationId}/classes
GET /api/v1/organisations/{organisationId}/streams
GET /api/v1/organisations/{organisationId}/subject-offerings
POST /api/v1/organisations/{organisationId}/enrolments
GET  /api/v1/organisations/{organisationId}/enrolments
```

Implemented in Phase 6 slice 5 (CHG-046), with additions SR-ORG-004 needs:

```text
POST /api/v1/organisations/{organisationId}/classes
GET  /api/v1/organisations/{organisationId}/educator-assignments
POST /api/v1/organisations/{organisationId}/educator-assignments
```

Academic years, streams and subject offerings followed in Phase 6 slice 7 (CHG-048), each with an
admin-only POST beside the documented GET (`POST /academic-years`, `POST /streams`,
`POST /subject-offerings`); `POST /classes` accepts `academicYearId` and `POST /enrolments`
accepts `streamId`.

---

# 15. Coaching Relationship API

Conceptual endpoints:

```text
POST  /api/v1/organisations/coach-relationships
GET   /api/v1/organisations/coach-relationships/{relationshipId}
PATCH /api/v1/organisations/coach-relationships/{relationshipId}
POST  /api/v1/organisations/coach-relationships/{relationshipId}/end
```

A coaching relationship may exist without an organisation.

---

# 16. Curriculum API

```text
GET /api/v1/curriculum/frameworks
GET /api/v1/curriculum/subjects
GET /api/v1/curriculum/topics
GET /api/v1/curriculum/concepts
GET /api/v1/curriculum/concepts/{conceptId}
GET /api/v1/curriculum/concepts/{conceptId}/relationships
GET /api/v1/curriculum/concepts/{conceptId}/prerequisites
GET /api/v1/curriculum/learning-outcomes
```

---

# 17. Library API

```text
GET    /api/v1/library/resources
POST   /api/v1/library/resources
GET    /api/v1/library/resources/{resourceId}
PATCH  /api/v1/library/resources/{resourceId}
```

Search/filter example:

```text
GET /api/v1/library/resources?subjectId=...&conceptId=...&type=BOOK&page=0&size=20
```

Results must respect permissions, licences, entitlements, and organisational rights.

---

# 18. Reader and Annotation APIs

```text
GET /api/v1/library/resources/{resourceId}/reader
GET /api/v1/library/resources/{resourceId}/reading-state
PUT /api/v1/library/resources/{resourceId}/reading-state

GET  /api/v1/library/resources/{resourceId}/bookmarks
POST /api/v1/library/resources/{resourceId}/bookmarks

GET  /api/v1/library/resources/{resourceId}/highlights
POST /api/v1/library/resources/{resourceId}/highlights

GET  /api/v1/library/resources/{resourceId}/annotations
POST /api/v1/library/resources/{resourceId}/annotations
```

Bookmarks, highlights, annotations, and reading state remain Library-owned.

---

# 19. Learning API

```text
GET    /api/v1/learning/activities
POST   /api/v1/learning/activities
GET    /api/v1/learning/activities/{activityId}
PATCH  /api/v1/learning/activities/{activityId}
```

Independent learning may omit organisation context.

Example:

```json
{
  "learnerId": "L123",
  "activityType": "READING",
  "conceptId": "CONCEPT-ALGEBRA",
  "resourceId": "RES-001"
}
```

---

# 20. Learning Goals, Practice, Revision and Groups

```text
GET  /api/v1/learning/goals
POST /api/v1/learning/goals

GET  /api/v1/learning/practice-sets
POST /api/v1/learning/practice-sets/{practiceSetId}/attempts
GET  /api/v1/learning/practice-attempts
GET  /api/v1/learning/practice-attempts/{attemptId}
POST /api/v1/learning/practice-attempts/{attemptId}/responses
POST /api/v1/learning/practice-attempts/{attemptId}/complete

GET  /api/v1/learning/revision
POST /api/v1/learning/revision
POST /api/v1/learning/revision/{revisionActivityId}/complete

GET  /api/v1/learning/study-groups
POST /api/v1/learning/study-groups
POST /api/v1/learning/study-groups/{groupId}/members
```

Practice, revision, and study groups remain modules in Learning rather than separate services.

CHG-017 refines practice history/resume with owner-only attempt list/detail reads (FR-080).
List reads are bounded and may filter by practice set. Ownership and completion scores are derived
on the server; client identity/context/score fields are not accepted. Practice permits retry and
educational feedback; it does not publish official Assessment results.

---

# 21. Assessment API

```text
GET    /api/v1/assessments
POST   /api/v1/assessments
GET    /api/v1/assessments/{assessmentId}
PATCH  /api/v1/assessments/{assessmentId}

POST /api/v1/assessments/{assessmentId}/publish
POST /api/v1/assessments/{assessmentId}/close

GET  /api/v1/assessments/questions
POST /api/v1/assessments/questions

POST /api/v1/assessments/{assessmentId}/submissions
GET  /api/v1/assessments/submissions/{submissionId}
POST /api/v1/assessments/submissions/{submissionId}/responses
POST /api/v1/assessments/submissions/{submissionId}/submit

POST /api/v1/assessments/submissions/{submissionId}/marking
POST /api/v1/assessments/submissions/{submissionId}/publish-result
```

Assessment owns official assessment records.

---

# 22. Learner Progress API

```text
GET /api/v1/progress/me
GET /api/v1/progress/me/concepts
GET /api/v1/progress/me/recommendations

GET /api/v1/progress/learners/{learnerId}
GET /api/v1/progress/learners/{learnerId}/concepts
GET /api/v1/progress/learners/{learnerId}/evidence
GET /api/v1/progress/learners/{learnerId}/gaps
GET /api/v1/progress/learners/{learnerId}/recommendations
```

Most evidence should enter Learner Progress through domain events rather than arbitrary public writes.

---

# 23. AI API

```text
POST /api/v1/ai/explain
POST /api/v1/ai/hint
POST /api/v1/ai/ask
POST /api/v1/ai/analyse-explanation
POST /api/v1/ai/generate-practice
```

AI receives controlled context and must not directly query another service's schema.

AI failure must not disable core reading, practice, assessment, progress, or future simulation.

---

# 24. Subscription & Entitlement API

```text
GET /api/v1/subscriptions/plans
GET /api/v1/subscriptions/me
GET /api/v1/subscriptions/me/entitlements
GET /api/v1/subscriptions/organisations/{organisationId}
GET /api/v1/subscriptions/organisations/{organisationId}/entitlements
```

Conceptual entitlement codes:

```text
LIBRARY
AI_TUTOR
PRACTICE
ASSESSMENT
ADVANCED_PROGRESS
ANALYTICS
VIRTUAL_LAB
```

Entitlements are capabilities, not roles.

---

# 25. Notification, Analytics and Audit APIs

Notifications:

```text
GET   /api/v1/notifications
PATCH /api/v1/notifications/{notificationId}
GET   /api/v1/notifications/preferences
PATCH /api/v1/notifications/preferences
```

Analytics:

```text
GET /api/v1/analytics/learners/{learnerId}
GET /api/v1/analytics/organisations/{organisationId}
GET /api/v1/analytics/resources
GET /api/v1/analytics/assessments
```

Audit:

```text
GET /api/v1/audit/events
GET /api/v1/audit/events/{eventId}
```

Audit access must be highly restricted.

The event list requires `AUDIT:VIEW`. Optional `fromDate` and `toDate` parameters
use YYYY-MM-DD and include the entire UTC calendar day of each boundary.
Either bound can be omitted. Invalid dates or reversed bounds return HTTP 400.
The service applies dates to event occurrence time together with `category`,
`eventType`, `targetId` and `organisationId` before ordering newest first and
applying `limit` (1–100, default 50) and `offset` (default 0).

---

# 26. Future Laboratory API

Reserved route:

```text
/api/v1/laboratory/**
```

Conceptual learner endpoints:

```text
GET  /api/v1/laboratory/experiments
GET  /api/v1/laboratory/experiments/{experimentId}
GET  /api/v1/laboratory/experiments/{experimentId}/versions/{versionId}
POST /api/v1/laboratory/experiments/{experimentId}/attempts
GET  /api/v1/laboratory/attempts/{attemptId}
POST /api/v1/laboratory/attempts/{attemptId}/actions
POST /api/v1/laboratory/attempts/{attemptId}/observations
POST /api/v1/laboratory/attempts/{attemptId}/measurements
POST /api/v1/laboratory/attempts/{attemptId}/analysis
POST /api/v1/laboratory/attempts/{attemptId}/reflection
POST /api/v1/laboratory/attempts/{attemptId}/complete
```

Authoring endpoints may include creation, versioning, review, publication, and archive operations.

---

# 27. Laboratory Security and Scientific Boundary

Potential permissions:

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

The client must not declare authoritative scientific outcomes. Scientific state must be governed by validated simulation/scientific models.

AI may explain results but must not invent them.

---

# 28. HTTP Method Conventions

```text
GET     retrieve
POST    create or execute meaningful command
PUT     idempotent replacement/state update
PATCH   partial update
DELETE  remove only where domain semantics permit
```

Published/historical educational records should normally use archive/end operations rather than destructive deletion.

---

# 29. Common Headers

Relevant headers may include:

```text
Authorization: Bearer <token>
X-Correlation-Id: <id>
Idempotency-Key: <key>
Content-Type: application/json
Accept: application/json
```

---

# 30. Correlation IDs

A correlation ID should be propagated across synchronous and asynchronous flows where appropriate.

```text
Next.js
  ↓
API Gateway
  ↓
Assessment module in Learning Service
  ↓
AssessmentMarked
  ↓
Kafka
  ↓
Learner Progress
```

---

# 31. Idempotency

Retry-sensitive operations should support idempotency where duplicate creation would be harmful.

Examples include assessment submission, payment/provider operations, experiment completion, invitation acceptance, and future offline synchronisation.

---

# 32. Standard Error Response

Conceptually:

```json
{
  "code": "LEARNER_ACCESS_DENIED",
  "message": "You are not authorised to access this learner in the requested context.",
  "correlationId": "corr-123",
  "details": []
}
```

Potential codes include:

```text
VALIDATION_FAILED
RESOURCE_NOT_FOUND
ACCESS_DENIED
RELATIONSHIP_REQUIRED
ENTITLEMENT_REQUIRED
ASSESSMENT_CLOSED
EXPERIMENT_VERSION_UNAVAILABLE
```

---

# 33. Pagination, Sorting and Filtering

Pagination:

```text
?page=0&size=20
```

Sorting:

```text
?sort=createdAt,desc
```

Filtering:

```text
?subjectId=SUBJ-1&type=BOOK
```

Only approved sortable/filterable fields should be accepted.

---

# 34. Validation

Services must validate:

- required fields;
- allowed values;
- identifier format;
- domain state;
- relationship constraints;
- entitlement constraints;
- business invariants.

The Gateway is not the only validation layer.

---

# 35. Kafka Topic Strategy

Suggested convention:

```text
education.<domain>.events
```

Examples:

```text
education.identity.events
education.learner.events
education.organisation.events
education.curriculum.events
education.library.events
education.learning.events
education.assessment.events
education.progress.events
education.subscription.events
education.laboratory.events
```

Exact topic granularity will be finalised in the Event-Driven Architecture document.

---

# 36. Event Naming

Events should use past-tense business facts.

Preferred:

```text
LearnerCreated
MembershipCreated
ResourcePublished
PracticeCompleted
AssessmentMarked
EntitlementGranted
ExperimentCompleted
```

Avoid vague names such as `DataChanged`.

---

# 37. Standard Event Envelope

```json
{
  "eventId": "evt-123",
  "eventType": "AssessmentMarked",
  "eventVersion": 1,
  "occurredAt": "2026-09-30T12:00:00Z",
  "producer": "learning-service",
  "correlationId": "corr-456",
  "payload": {}
}
```

---

# 38. Event Ownership

The authoritative owner publishes the event.

```text
learner-service       → LearnerCreated
organisation-service  → MembershipCreated
learning-service      → PracticeCompleted
learning-service / assessment module    → AssessmentMarked
subscription-service  → EntitlementGranted
laboratory-service    → ExperimentCompleted
```

No service publishes another service's authoritative event on its behalf.

---

# 39. Event Versioning and Ordering

Events must carry a schema version.

Where ordering matters, Kafka partitioning should use an appropriate aggregate key such as:

```text
learner_id
assessment_id
subscription_id
experiment_attempt_id
```

Global ordering across unrelated entities must not be assumed.

---

# 40. Transactional Outbox

Recommended pattern:

```text
Database Transaction
├── Business Update
└── Outbox Event
       ↓
Publisher
       ↓
Kafka
```

This reduces the risk of committing data without publishing its business event.

---

# 41. Idempotent Consumers, Retries and Dead Letters

Consumers must handle duplicate delivery safely.

Transient failures may be retried according to controlled policies.

Repeated failures may move to a dead-letter mechanism preserving the original event ID, topic, consumer, timestamps, and failure reason.

---

# 42. Local Projections

Example:

```text
Organisation Service
      ↓
CoachRelationshipCreated
      ↓
Kafka
      ↓
Learning Service
      ↓
coach_relationship_projection
```

The projection is useful for local authorisation but remains non-authoritative.

---

# 43. Eventual Consistency

Cross-service changes are normally eventually consistent.

Example:

```text
Assessment Result committed
      ↓
AssessmentMarked
      ↓
Kafka
      ↓
Learner Progress consumes
      ↓
Progress recalculated
```

The assessment transaction does not wait for every consumer.

---

# 44. Major Event Examples

Learner:

```text
LearnerCreated
LearnerUpdated
LearnerStatusChanged
```

Organisation:

```text
OrganisationCreated
MembershipCreated
MembershipEnded
LearnerEnrolled
EducatorAssigned
CoachRelationshipCreated
CoachRelationshipEnded
```

Curriculum:

```text
CurriculumPublished
ConceptPublished
ConceptUpdated
LearningOutcomePublished
```

Library:

```text
ResourcePublished
ResourceArchived
ResourceAccessed
ReadingProgressUpdated
```

Learning:

```text
LearningActivityAssigned
LearningActivityCompleted
PracticeCompleted
RevisionCompleted
StudyGroupCreated
```

Assessment:

```text
AssessmentPublished
SubmissionCompleted
AssessmentMarked
ResultPublished
```

Progress:

```text
LearningEvidenceRecorded
ConceptProgressUpdated
LearningGapIdentified
RecommendationCreated
```

Subscription:

```text
SubscriptionActivated
EntitlementGranted
EntitlementRevoked
```

Laboratory:

```text
ExperimentPublished
ExperimentStarted
ObservationRecorded
MeasurementRecorded
ReflectionSubmitted
ExperimentCompleted
ExperimentAbandoned
```

---

# 45. Notification Integration

Domain services should normally trigger notifications through events.

```text
AssessmentMarked
      ↓
Kafka
      ↓
Notification Service
```

Assessment should not depend synchronously on notification delivery.

---

# 46. Analytics Integration

Analytics consumes domain events:

```text
ResourceAccessed
PracticeCompleted
AssessmentMarked
ExperimentCompleted
      ↓
Kafka
      ↓
Analytics
```

Analytics must not directly query operational service schemas.

---

# 47. Audit Integration

Important business/security events may be consumed by Audit Service.

Examples:

```text
MembershipEnded
EntitlementRevoked
AssessmentPublished
ExperimentPublished
```

Audit remains append-oriented and controlled.

---

# 48. AI Integration

Learner-facing AI requests may be synchronous:

```text
Next.js
  ↓
API Gateway
  ↓
AI Service
```

The AI service obtains required domain context through approved retrieval indexes, event-fed projections, or trusted request context.

It must not create hidden direct database coupling.

---

# 49. Version-Aware AI

Historical or version-sensitive context must be respected.

Example:

```text
Experiment Attempt
   ↓
Experiment Version 2
```

AI explaining that attempt must use Version 2 context rather than incompatible later content.

---

# 50. Example Workflow — Independent Learning

```text
Learner
  ↓
POST /learning/activities
  ↓
Learning Service
  ↓
LearningActivityCreated
  ↓
Kafka
```

No organisation call is required.

---

# 51. Example Workflow — School Assignment

```text
Teacher
  ↓
POST /learning/activities
  ↓
Learning Service
  ↓
Validate teacher relationship projection
  ↓
Create assignment
  ↓
LearningActivityAssigned
  ↓
Kafka
  ├── Notification
  ├── Analytics
  └── Audit
```

---

Implemented in Phase 6 slice 6 (CHG-047): the same `POST /api/v1/learning/activities` with
`learnerId`, `conceptId` and exactly one of `organisationId` / `coachRelationshipId`, requiring
`LEARNING:ASSIGN` plus the relationship and subject scope, and an educator-side list:

```text
GET /api/v1/learning/activities/assigned
```

---

# 52. Example Workflow — Coaching Assignment

```text
Coach
  ↓
POST /learning/activities
  ↓
Learning Service
  ↓
Validate coach relationship projection
  ↓
Create activity
```

---

# 53. Example Workflow — Assessment Completion

```text
Learner
  ↓
Submit Assessment
  ↓
Assessment module in Learning Service
  ↓
SubmissionCompleted
  ↓
Kafka
  ├── Learner Progress
  ├── Analytics
  ├── Notification
  └── Audit
```

---

# 54. Example Workflow — Entitlement Granted

```text
Subscription Service
  ↓
EntitlementGranted
  ↓
Kafka
  ├── Library
  ├── AI
  ├── Assessment
  └── Laboratory
```

Consumers may maintain local entitlement projections.

---

# 55. Example Workflow — Future Experiment Completion

```text
Learner
  ↓
POST /laboratory/attempts/{id}/complete
  ↓
Laboratory Service
  ↓
Persist completion
  ↓
ExperimentCompleted
  ↓
Kafka
  ├── Learner Progress
  ├── Analytics
  ├── Notification
  └── Audit
```

---

# 56. API and Event Contracts Are Different

External APIs are client-facing contracts.

Kafka events are domain integration contracts.

They should not be forced to use identical payloads.

Persistence entities should not be exposed directly as API or event contracts.

---

# 57. Sensitive Data

APIs and events should minimise unnecessary personal data.

Kafka must not become an uncontrolled store of full learner profiles or private AI conversations.

Logs must not routinely contain passwords, tokens, private learner responses, or full sensitive submissions.

---

# 58. API Documentation and Contract Testing

Externally exposed APIs should be documented with OpenAPI where practical.

Contract testing should cover:

- required fields;
- validation;
- errors;
- backward compatibility;
- event versions;
- consumer compatibility.

---

# 59. Rate Limiting and Timeouts

Rate limiting may apply to:

- authentication;
- AI requests;
- search;
- downloads;
- experiment starts.

Learner-facing synchronous requests should use explicit timeouts.

AI latency should not block unrelated core platform operations.

---

# 60. File and Object Storage Integration

Library and future Laboratory assets may use object storage.

Database records store metadata and storage references.

File access must respect licence, permission, entitlement, and organisation rules.

---

# 61. Offline and Synchronisation Future

Future offline support may require:

- client-generated stable IDs;
- idempotency keys;
- version numbers;
- conflict handling;
- duplicate detection;
- sync timestamps.

This is not required in the first implementation.

---

# 62. Tenant Context

The platform must not require a universal:

```text
X-School-Id
```

header because learners may be independent and may belong to multiple contexts.

Organisation identifiers should be explicit only when an operation belongs to an organisation.

---

# 63. Multi-Context Learners

A learner may simultaneously have:

```text
School A
Mathematics Coach
Holiday Programme
Independent Physics Study
```

APIs must therefore use explicit organisation or relationship identifiers whenever context matters.

---

# 64. Prohibited Integration Patterns

Prohibited:

```text
Learning Service → SQL → knowledge_schema
```

Prohibited:

```text
Learning → REST → Library → REST → Curriculum → REST → Progress
```

Prohibited:

```text
Browser determines official assessment result
```

Prohibited:

```text
LLM invents scientific experiment outcome
```

Prohibited:

```text
role = TEACHER ⇒ access every learner
```

Prohibited:

```text
feature hidden in UI ⇒ assumed secure
```

---

# 65. Preferred Integration Pattern

```text
Client
  ↓
Gateway
  ↓
Owning Service
  ↓
Local Transaction
  ↓
Outbox
  ↓
Kafka
  ↓
Consumers
  ↓
Local Projection / Derived Action
```

---

# 66. Domain Ownership Summary

| Domain | API Owner | Event Examples |
|---|---|---|
| Identity | Authentication | UserCreated |
| Learner | Learner | LearnerCreated |
| Organisation | Organisation | MembershipCreated, CoachRelationshipCreated |
| Curriculum | Curriculum | ConceptPublished |
| Library | Library | ResourcePublished |
| Learning | Learning | PracticeCompleted |
| Assessment | Assessment | AssessmentMarked |
| Progress | Learner Progress | LearningGapIdentified |
| Subscription | Subscription | EntitlementGranted |
| Laboratory | Laboratory | ExperimentCompleted |
| Notification | Notification | NotificationDelivered where useful |
| Analytics | Analytics | Derived only |
| Audit | Audit | Primarily consumer |

---

# 67. Final Integration Principle

The integration architecture must make the following statements true:

> A learner can use the platform without belonging to a school.

> A school, coaching centre, or tutor participates through explicit relationships rather than owning learner identity.

> Frontend clients use one controlled API Gateway.

> Each service owns its business API and authoritative data.

> Backend services exchange meaningful business facts through Kafka.

> Cross-domain reads use projections rather than hidden database joins.

> Permissions, educational relationships, and commercial entitlements are enforced independently.

> AI receives controlled educational context without becoming authoritative.

> The future Virtual Laboratory can integrate through the same API, event, security, and evidence patterns without redesigning the platform.

The API and integration model therefore supports one coherent learner-centred ecosystem while preserving strong domain boundaries.
