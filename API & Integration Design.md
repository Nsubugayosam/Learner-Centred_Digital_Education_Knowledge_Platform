# API & INTEGRATION DESIGN

## Learner-Centred Digital Education and Knowledge Platform

**Document:** API & Integration Design
**Version:** 1.0
**Status:** Design Baseline
**Parent Documents:** System Architecture Document; Detailed Service & Module Design; Data Architecture & Database Design

---

# 1. Purpose

This document defines how the platform's frontend, backend services, and event-driven components communicate.

It establishes:

* API boundaries;
* API Gateway responsibilities;
* frontend-to-backend communication;
* service API responsibilities;
* URL and versioning conventions;
* authentication and authorisation;
* request and response standards;
* pagination and filtering;
* error handling;
* idempotency;
* Kafka integration;
* event naming;
* event envelopes;
* event ownership;
* local projections;
* asynchronous workflows;
* integration rules;
* AI integration;
* notification integration;
* analytics integration;
* audit integration.

The purpose is to ensure that the platform's APIs and events reflect the domain architecture rather than creating hidden coupling between services.

---

# 2. Core Integration Principle

The platform has two major forms of communication:

```text
Synchronous
Frontend → API Gateway → Backend Service

Asynchronous
Backend Service → Kafka → Backend Service
```

The target architecture is:

```text
                    ┌─────────────────┐
                    │    Next.js      │
                    │    Frontend     │
                    └────────┬────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │   API Gateway   │
                    └────────┬────────┘
                             │
             ┌───────────────┼────────────────┐
             ▼               ▼                ▼
        Authentication     School          Curriculum
             │               │                │
             └───────────────┼────────────────┘
                             │
             ┌───────────────┼────────────────┐
             ▼               ▼                ▼
          Library         Learning        Assessment
             │               │                │
             └───────────────┼────────────────┘
                             ▼
                      Learner Progress
                             │
                             ▼
                           Kafka
                             │
              ┌──────────────┼───────────────┐
              ▼              ▼               ▼
             AI        Notification      Analytics
```

---

# 3. Integration Rules

The following rules are mandatory architectural boundaries.

## Rule 1

The frontend communicates through the API Gateway.

```text
Next.js
   ↓
API Gateway
```

The frontend should not directly call internal service addresses.

---

## Rule 2

Backend services do not use REST to communicate with one another.

Instead:

```text
Service A
   ↓
Kafka
   ↓
Service B
```

---

## Rule 3

Services do not directly query another service's database schema.

For example:

```text
assessment-service
        X
        ↓
curriculum_schema
```

is prohibited.

---

## Rule 4

Each service owns its authoritative data.

---

## Rule 5

Kafka events represent meaningful business events, not database queries.

---

## Rule 6

Consumers may maintain local projections.

---

## Rule 7

AI is not an authoritative source of educational records.

---

# 4. API Gateway

The API Gateway is the public entry point into the backend platform.

Conceptually:

```text
/api/v1/*
```

The gateway is responsible for:

* routing;
* authentication enforcement;
* authorisation checks where appropriate;
* request correlation;
* rate limiting where required;
* security controls;
* service discovery;
* common API concerns.

It should not contain business-domain logic.

---

# 5. Gateway Routing

Conceptually:

```text
/api/v1/auth/**              → authentication-service

/api/v1/schools/**           → school-service

/api/v1/curriculum/**        → curriculum-service

/api/v1/library/**           → library-service

/api/v1/learning/**          → learning-service

/api/v1/assessments/**       → assessment-service

/api/v1/progress/**          → learner-progress-service

/api/v1/notifications/**     → notification-service

/api/v1/analytics/**         → analytics-service

/api/v1/audit/**             → audit-service

/api/v1/ai/**                → ai-service
```

The exact endpoint catalogue will be finalised during API implementation.

---

# 6. API Versioning

The platform should use explicit API versions.

Baseline:

```text
/api/v1/
```

For example:

```text
/api/v1/library/resources
/api/v1/learning/activities
/api/v1/assessments
```

A breaking API change should result in a new version rather than silently changing the meaning of an existing contract.

---

# 7. Resource-Oriented API Design

APIs should represent business resources rather than internal database tables.

For example:

```text
GET /api/v1/library/resources
```

is preferable to exposing implementation-specific tables such as:

```text
GET /api/v1/resource_table
```

The API represents the domain.

---

# 8. Authentication API

Authentication Service owns authentication endpoints.

Conceptual endpoints:

```text
POST /api/v1/auth/login
POST /api/v1/auth/logout
POST /api/v1/auth/refresh
GET  /api/v1/auth/me
```

The exact authentication mechanism is defined separately within the security implementation.

---

# 9. Identity and Authorisation

A successful authentication process establishes the user's identity.

The resulting security context may contain:

```text
user_id
roles
permissions
```

Example:

```text
user_id = U123
roles = [TEACHER]
permissions = [...]
```

The API Gateway and services can use this context to enforce access rules.

---

# 10. School API

School Service exposes APIs for:

* schools;
* academic years;
* classes;
* streams;
* subject offerings;
* teacher assignments;
* learner enrolment.

Conceptually:

```text
GET    /api/v1/schools
GET    /api/v1/schools/{schoolId}

GET    /api/v1/academic-years
GET    /api/v1/classes
GET    /api/v1/streams

GET    /api/v1/enrolments
POST   /api/v1/enrolments
PATCH  /api/v1/enrolments/{id}
```

Exact endpoint names will be standardised during implementation.

---

# 11. Curriculum API

Curriculum Service exposes:

```text
GET /api/v1/curriculum
GET /api/v1/curriculum/{id}

GET /api/v1/subjects
GET /api/v1/subjects/{id}

GET /api/v1/topics
GET /api/v1/topics/{id}

GET /api/v1/concepts
GET /api/v1/concepts/{id}

GET /api/v1/learning-outcomes
```

Curriculum management endpoints will require appropriate permissions.

---

# 12. Curriculum Navigation

The frontend should be able to navigate:

```text
Curriculum
   ↓
Subject
   ↓
Topic
   ↓
Subtopic
   ↓
Concept
```

The API should support retrieving these relationships efficiently.

---

# 13. Library API

Library Service provides APIs for:

* resources;
* books;
* editions;
* authors;
* publishers;
* resource access;
* reading;
* bookmarks;
* highlights;
* annotations;
* reading history.

Conceptually:

```text
GET /api/v1/library/resources
GET /api/v1/library/resources/{resourceId}

GET /api/v1/library/books
GET /api/v1/library/books/{bookId}

GET /api/v1/library/resources/{id}/access
GET /api/v1/library/resources/{id}/reading-position
PUT /api/v1/library/resources/{id}/reading-position
```

---

# 14. Reading API

Reading state is learner-specific.

For example:

```text
GET /api/v1/library/resources/{resourceId}/reading-position
PUT /api/v1/library/resources/{resourceId}/reading-position
```

The service determines the learner from the authenticated security context.

The frontend should not be allowed to arbitrarily specify another learner's identity for ordinary learner operations.

---

# 15. Bookmark API

Conceptually:

```text
POST   /api/v1/library/resources/{resourceId}/bookmarks
GET    /api/v1/library/resources/{resourceId}/bookmarks
DELETE /api/v1/library/bookmarks/{bookmarkId}
```

---

# 16. Highlight API

Conceptually:

```text
POST   /api/v1/library/resources/{resourceId}/highlights
GET    /api/v1/library/resources/{resourceId}/highlights
DELETE /api/v1/library/highlights/{highlightId}
```

---

# 17. Annotation API

Conceptually:

```text
POST   /api/v1/library/resources/{resourceId}/annotations
GET    /api/v1/library/resources/{resourceId}/annotations
PATCH  /api/v1/library/annotations/{annotationId}
DELETE /api/v1/library/annotations/{annotationId}
```

---

# 18. Learning API

Learning Service exposes:

* activities;
* sessions;
* goals;
* plans;
* practice;
* exercises;
* revision;
* pathways;
* learner learning records.

Conceptually:

```text
GET  /api/v1/learning/activities
POST /api/v1/learning/activities

GET  /api/v1/learning/sessions
POST /api/v1/learning/sessions

GET  /api/v1/learning/goals
POST /api/v1/learning/goals
```

---

# 19. Practice API

Practice may use:

```text
GET  /api/v1/learning/practice
POST /api/v1/learning/practice/{id}/attempts
GET  /api/v1/learning/practice/{id}/attempts
```

A practice attempt belongs to the Learning domain.

Its learning significance is later propagated to Learner Progress.

---

# 20. Learner Explanation API

The platform should allow learners to explain something in their own words.

For example:

```text
POST /api/v1/learning/explanations
```

The Learning Service owns the submitted learner explanation as a learning artefact.

AI may subsequently analyse it.

The analysis does not overwrite the learner's original explanation.

---

# 21. Assessment API

Assessment Service provides APIs for:

* questions;
* question banks;
* assessments;
* quizzes;
* assignments;
* past papers;
* submissions;
* marking;
* grades;
* feedback.

Conceptually:

```text
GET  /api/v1/assessments
POST /api/v1/assessments

GET  /api/v1/questions
POST /api/v1/questions

GET  /api/v1/question-banks
GET  /api/v1/past-papers
```

---

# 22. Assessment Submission

A learner may submit an assessment:

```text
POST /api/v1/assessments/{assessmentId}/submissions
```

The Assessment Service creates the submission.

After completion:

```text
AssessmentCompleted
```

is published to Kafka.

---

# 23. Marking API

Depending on the assessment type:

```text
POST /api/v1/submissions/{submissionId}/mark
```

may create or update marking information.

Only authorised users or appropriate automated processes should be allowed to perform marking.

---

# 24. Past Paper API

Past papers belong to Assessment Service.

Conceptually:

```text
GET /api/v1/past-papers
GET /api/v1/past-papers/{id}
GET /api/v1/past-papers/{id}/questions
```

Past-paper questions can be mapped to curriculum concepts.

---

# 25. Learner Progress API

Learner Progress Service provides:

* current progress;
* evidence;
* mastery indicators;
* learning gaps;
* strengths;
* development areas;
* recommendations;
* revision intelligence.

Conceptually:

```text
GET /api/v1/progress/me
GET /api/v1/progress/me/concepts
GET /api/v1/progress/me/gaps
GET /api/v1/progress/me/recommendations
GET /api/v1/progress/me/history
```

---

# 26. Teacher Progress API

Teachers require broader views.

Conceptually:

```text
GET /api/v1/progress/learners/{learnerId}
GET /api/v1/progress/classes/{classId}
GET /api/v1/progress/classes/{classId}/concepts
```

Access must be authorised according to school and teaching relationships.

---

# 27. Progress Must Not Be Manually Faked Through APIs

The progress API should not allow an ordinary client to submit:

```text
mastery = "STRONG"
```

and thereby make it authoritative.

Progress should be derived from evidence and controlled processes.

Where teachers are permitted to provide observations, those should enter the system as explicit teacher evidence.

---

# 28. Notification API

Notification Service may expose:

```text
GET /api/v1/notifications
PATCH /api/v1/notifications/{id}/read

GET /api/v1/notification-preferences
PUT /api/v1/notification-preferences
```

Most notifications should originate from events rather than direct calls from other services.

---

# 29. Analytics API

Analytics provides dashboards and reports.

Examples:

```text
GET /api/v1/analytics/learners/{id}
GET /api/v1/analytics/classes/{id}
GET /api/v1/analytics/schools/{id}
GET /api/v1/analytics/assessments/{id}
```

Analytics endpoints provide derived information.

They do not become the authoritative source of educational records.

---

# 30. AI API

AI Service provides learning assistance.

Possible endpoints:

```text
POST /api/v1/ai/conversations
POST /api/v1/ai/conversations/{id}/messages

POST /api/v1/ai/explain
POST /api/v1/ai/teach
POST /api/v1/ai/example
POST /api/v1/ai/hint

POST /api/v1/ai/practice
POST /api/v1/ai/analyse-explanation
```

The exact API surface should be refined after AI workflow design.

---

# 31. AI Context

AI requests should carry learning context where available.

Conceptually:

```text
{
    "learnerContext": {
        "conceptId": "...",
        "resourceId": "...",
        "sectionId": "..."
    },
    "request": {
        "type": "EXPLAIN",
        "question": "..."
    }
}
```

The AI should not blindly trust client-provided identifiers.

The service should validate context against permitted resources and available data.

---

# 32. AI Grounding

When a learner asks:

> "Explain this section."

the AI flow should conceptually be:

```text
Learner
   ↓
AI API
   ↓
Context Resolution
   ↓
Approved Resource Retrieval
   ↓
Relevant Content
   ↓
AI Generation
   ↓
Grounded Response
```

Where appropriate, the response should identify its source.

For example:

```text
Source:
Biology Textbook
Chapter 4
Section 4.2
```

---

# 33. Authoritative Content vs AI Content

The API response should make the distinction clear.

For example:

```text
contentType = AUTHORITATIVE
```

versus:

```text
contentType = AI_GENERATED
```

The exact response contract will be finalised during implementation.

---

# 34. AI Must Not Invent Curriculum Facts

AI should use approved curriculum/resource information when answering curriculum-specific questions.

If the system cannot establish a reliable source, it should avoid presenting an unsupported statement as an official curriculum fact.

---

# 35. API Response Structure

A consistent response structure should be adopted.

For successful resource retrieval, conceptually:

```text
{
    "data": {...},
    "meta": {...}
}
```

For collections:

```text
{
    "data": [...],
    "meta": {
        "page": 0,
        "size": 20,
        "totalElements": 120
    }
}
```

The exact envelope should be standardised across services.

---

# 36. Error Response

Errors should use a consistent structure.

Conceptually:

```text
{
    "error": {
        "code": "RESOURCE_NOT_FOUND",
        "message": "The requested resource could not be found.",
        "traceId": "..."
    }
}
```

The API should avoid exposing:

* stack traces;
* SQL errors;
* internal hostnames;
* database structure;
* sensitive implementation details.

---

# 37. HTTP Status Codes

Baseline usage:

```text
200 OK
201 Created
202 Accepted
204 No Content
400 Bad Request
401 Unauthorized
403 Forbidden
404 Not Found
409 Conflict
422 Unprocessable Entity
429 Too Many Requests
500 Internal Server Error
```

The exact usage should be standardised.

---

# 38. Pagination

Large collections should be paginated.

Examples:

```text
GET /api/v1/library/resources?page=0&size=20
```

or an equivalent cursor-based strategy where appropriate.

The API should avoid returning thousands of resources in one ordinary request.

---

# 39. Filtering

APIs should support domain-relevant filters.

For example:

```text
GET /api/v1/library/resources
    ?subjectId=...
    &topicId=...
    &resourceType=BOOK
```

Assessment:

```text
GET /api/v1/questions
    ?subjectId=...
    &conceptId=...
    &difficulty=...
```

The final filter syntax should be consistent.

---

# 40. Sorting

Where appropriate:

```text
?sort=createdAt,desc
```

or equivalent.

Sorting should be backed by appropriate indexes.

---

# 41. Search

Search endpoints should represent the domain.

Example:

```text
GET /api/v1/library/search?q=photosynthesis
```

Search results may combine multiple resource types.

The search implementation itself remains a service concern.

---

# 42. Idempotency

Operations that may be retried must be designed carefully.

For example, if a learner submits an assessment and the request is retried because of a network problem, the system must avoid accidentally creating multiple submissions.

Where appropriate, APIs should support an idempotency key.

Conceptually:

```text
Idempotency-Key: abc123
```

---

# 43. Authentication vs Authorisation

Authentication answers:

> Who are you?

Authorisation answers:

> Are you allowed to perform this operation?

The API architecture must keep these concepts distinct.

---

# 44. Role-Based Access Control

The platform uses RBAC.

For example:

```text
LEARNER
TEACHER
SCHOOL_ADMIN
EDUCATION_ADMIN
SUPER_ADMIN
```

A role grants permissions.

Services should enforce domain-specific permissions rather than trusting the frontend.

---

# 45. Frontend Security Rule

The frontend may hide buttons based on permissions.

However:

> Hiding a button is not authorisation.

The backend must enforce the permission.

---

# 46. Kafka Integration

Kafka is the asynchronous integration backbone.

Conceptually:

```text
Producer
   ↓
Kafka Topic
   ↓
Consumer
```

One event may have multiple consumers.

For example:

```text
AssessmentCompleted
       │
       ▼
Kafka
 ┌─────┼───────────┐
 ▼     ▼           ▼
Progress Analytics Notification
```

---

# 47. Event Ownership

The service that owns the business entity owns the event representing a meaningful change to that entity.

For example:

```text
Assessment Service
       │
       └── publishes AssessmentCompleted
```

Learner Progress does not publish an event pretending that an assessment was completed.

---

# 48. Event Naming

Events should use business language.

Good:

```text
LearnerEnrolled
ResourcePublished
ReadingProgressRecorded
PracticeCompleted
AssessmentSubmitted
AssessmentCompleted
LearnerExplanationSubmitted
LearnerExplanationAnalyzed
ProgressUpdated
RevisionRecommendationCreated
```

Avoid database-oriented event names such as:

```text
QuestionTableUpdated
LearnerRowChanged
```

---

# 49. Topic Naming

Kafka topics should follow a consistent domain-oriented convention.

A candidate convention is:

```text
education.<domain>.events
```

Examples:

```text
education.identity.events
education.school.events
education.curriculum.events
education.library.events
education.learning.events
education.assessment.events
education.progress.events
education.notification.events
```

The final topic catalogue should be defined in the Kafka/Event Contract document.

---

# 50. Event Envelope

A standard event envelope should contain:

```text
{
    "eventId": "...",
    "eventType": "AssessmentCompleted",
    "eventVersion": 1,
    "occurredAt": "...",
    "producer": "assessment-service",
    "correlationId": "...",
    "payload": {}
}
```

---

# 51. Event Payload

Example:

```text
{
    "eventId": "E123",
    "eventType": "AssessmentCompleted",
    "eventVersion": 1,
    "occurredAt": "2026-...",
    "producer": "assessment-service",
    "correlationId": "C456",
    "payload": {
        "assessmentId": "A123",
        "submissionId": "S123",
        "learnerId": "L123",
        "result": {
            "score": 78
        }
    }
}
```

This is conceptual and not the final schema.

---

# 52. Event Versioning

Events must be versioned.

A consumer should know which structure it is receiving.

Example:

```text
AssessmentCompleted.v1
AssessmentCompleted.v2
```

Breaking changes should not silently alter an existing event contract.

---

# 53. Event Idempotency

Consumers must assume that an event may be delivered more than once.

Therefore:

```text
event_id
```

should be used for deduplication where appropriate.

A consumer should not create duplicate progress records simply because the same event was processed twice.

---

# 54. Event Ordering

Services should not assume global ordering across all events.

Ordering requirements should be limited to the relevant aggregate/entity where necessary.

For example, events concerning one assessment submission may need controlled ordering.

---

# 55. Event Retry

Failed event processing should support controlled retry.

Conceptually:

```text
Kafka
  ↓
Consumer
  ↓
Failure
  ↓
Retry
  ↓
Success
```

Persistent failures should be routed to an appropriate dead-letter mechanism.

---

# 56. Transactional Event Publishing

A service should avoid this dangerous situation:

```text
Database transaction succeeds
        ↓
Kafka publish fails
```

or:

```text
Kafka publish succeeds
        ↓
Database transaction fails
```

The implementation should use an appropriate transactional/event publication pattern, such as an outbox pattern, where justified.

The exact implementation is an implementation-level decision.

---

# 57. Outbox Pattern

For important domain events, a service may maintain an outbox table inside its own schema:

```text
assessment_schema
   │
   ├── assessment
   ├── submission
   └── outbox_event
```

The event is first committed with the business transaction.

A publisher then publishes the event to Kafka.

This reduces the risk of losing important events.

---

# 58. Learner Enrolment Flow

Example:

```text
School Admin
     ↓
POST /api/v1/enrolments
     ↓
School Service
     ↓
LearnerEnrolled
     ↓
Kafka
     ├── Learning
     ├── Assessment
     ├── Progress
     └── Analytics
```

Consumers can create local projections where needed.

---

# 59. Resource Published Flow

```text
Content Manager
      ↓
Library Service
      ↓
ResourcePublished
      ↓
Kafka
      ├── Search
      ├── AI
      └── Analytics
```

AI can then make approved material available for retrieval.

---

# 60. Reading Flow

```text
Learner
   ↓
Reader
   ↓
Library API
   ↓
Reading Position
   ↓
ReadingProgressRecorded
   ↓
Kafka
   ↓
Learner Progress
```

The Progress Service can interpret reading activity as one evidence source.

It should not automatically interpret reading as mastery.

---

# 61. Practice Flow

```text
Learner
   ↓
Practice API
   ↓
Learning Service
   ↓
PracticeAttempted
   ↓
PracticeCompleted
   ↓
Kafka
   ↓
Learner Progress
```

Progress can combine practice evidence with other evidence.

---

# 62. Assessment Flow

```text
Learner
   ↓
Assessment API
   ↓
Assessment Service
   ↓
Submission
   ↓
Marking
   ↓
AssessmentCompleted
   ↓
Kafka
   ├── Progress
   ├── Analytics
   ├── Notification
   └── Audit
```

---

# 63. Learner Explanation Flow

```text
Learner
   ↓
Learning API
   ↓
Learner Explanation
   ↓
Learning Service
   ↓
LearnerExplanationSubmitted
   ↓
Kafka
   ↓
AI Service
   ↓
Analysis
   ↓
LearnerExplanationAnalyzed
   ↓
Kafka
   ↓
Learner Progress
```

The original learner explanation remains intact.

The AI analysis is derived information.

---

# 64. AI Retrieval Flow

```text
Learner
   ↓
AI API
   ↓
Context Resolution
   ↓
Retrieval
   ↓
Approved Content
   ↓
Prompt Construction
   ↓
Model
   ↓
Grounded Response
```

The AI should retain source references where the response depends on educational material.

---

# 65. AI and Curriculum

AI may receive:

```text
concept_id
subject_id
topic_id
resource_id
```

as context.

However, the AI Service does not own these entities.

It resolves or consumes information originating from authoritative services.

---

# 66. AI and Progress

AI may assist with:

* explaining a learner's gap;
* suggesting a study approach;
* generating practice;
* interpreting learner explanations;
* adapting explanations.

But it should not directly execute:

```text
UPDATE learner_progress
```

or otherwise become the authoritative progress owner.

Instead:

```text
AI
 ↓
derived analysis/recommendation
 ↓
Kafka or controlled application workflow
 ↓
Learner Progress
```

---

# 67. Notification Event Flow

For example:

```text
RevisionRecommendationCreated
          ↓
        Kafka
          ↓
Notification Service
          ↓
Notification
```

Notification Service should not need to directly query Progress Service.

---

# 68. Analytics Event Flow

Analytics can consume events:

```text
AssessmentCompleted
PracticeCompleted
ResourcePublished
ReadingProgressRecorded
LearnerEnrolled
```

and update analytical models.

Analytics remains derived.

---

# 69. Audit Event Flow

Important actions can produce audit events.

Example:

```text
AssessmentMarked
      ↓
Kafka
      ↓
Audit Service
      ↓
Audit Record
```

Audit data should preserve the actor, action, entity and time.

---

# 70. Correlation IDs

A request should receive a correlation ID.

Example:

```text
Frontend Request
      ↓
API Gateway
      ↓
Correlation ID
      ↓
Service
      ↓
Kafka Event
      ↓
Consumer
```

This allows a single learner action to be traced across multiple services.

---

# 71. Traceability

For example, one assessment submission could be traced:

```text
HTTP Request
     ↓
Assessment Submission
     ↓
AssessmentCompleted Event
     ↓
Progress Update
     ↓
Notification
     ↓
Analytics
```

The correlation ID provides a common trace.

---

# 72. API and Event Boundary

An important distinction:

### API

Used when a client needs an immediate response.

```text
Frontend → API
```

### Event

Used when another service needs to react to a business occurrence.

```text
Service → Event → Consumers
```

---

# 73. Do Not Use Kafka as a Query API

Kafka should not be used like:

```text
"Give me all learners in Class S4."
```

That is a query.

Kafka is appropriate for:

```text
"Learner enrolled."
```

That is an event.

---

# 74. Do Not Use Events as a Replacement for Ownership

If Assessment needs current assessment data, it should maintain its own authoritative assessment data.

It should not expect another service to provide every piece of information through an event every time.

Events propagate changes.

They do not replace domain ownership.

---

# 75. API Gateway Does Not Own Business Data

The Gateway should not store:

```text
books
assessments
curriculum
learner progress
```

It is an integration boundary.

Business data belongs to business services.

---

# 76. Service Discovery

Backend services use the Discovery Service for service location.

Conceptually:

```text
API Gateway
      ↓
Discovery Service
      ↓
Target Service
```

The exact service registration mechanism belongs to the infrastructure implementation.

---

# 77. External Storage Integration

Large educational files should not be transported through Kafka.

For example:

```text
PDF
Video
Audio
EPUB
```

should use file/object storage.

The database stores metadata/reference information.

---

# 78. File Upload Flow

Conceptually:

```text
Content Manager
      ↓
Library API
      ↓
File Storage
      ↓
Resource Metadata
      ↓
ResourcePublished
```

The binary file itself should not be embedded in a normal Kafka event.

---

# 79. API Validation

Every service should validate:

* required fields;
* allowed values;
* identifier format;
* ownership;
* permissions;
* business rules.

Validation should occur server-side even when the frontend performs validation.

---

# 80. Optimistic Concurrency

Where records may be edited by multiple actors, the service should consider optimistic concurrency.

A conceptual version field:

```text
version
```

can prevent one update from silently overwriting another.

This is particularly relevant to:

* curriculum content;
* assessments;
* resources;
* teacher-managed learning activities.

---

# 81. Immutable Published Content

Once an important educational resource or assessment is published, modification should be controlled.

Where necessary:

```text
Draft
   ↓
Published Version 1
   ↓
Published Version 2
```

Historical learner interactions should remain associated with the version they actually used.

---

# 82. Assessment Version Integration

A submission should identify the exact assessment version.

Conceptually:

```text
Assessment
   │
   ├── Version 1
   └── Version 2
```

A submission should reference the version presented to the learner.

This protects historical correctness when assessments are later changed.

---

# 83. API Documentation

Every public API should eventually be documented using a standard API description format such as OpenAPI.

Documentation should include:

* endpoint;
* method;
* authentication;
* permissions;
* request;
* response;
* errors;
* examples;
* pagination;
* filtering;
* versioning.

The actual OpenAPI specification belongs to implementation.

---

# 84. Integration Testing

Integration tests should verify:

### API

```text
Frontend request
      ↓
Gateway
      ↓
Service
      ↓
Database
```

### Event

```text
Producer
      ↓
Kafka
      ↓
Consumer
      ↓
Consumer database
```

### End-to-end

```text
Learner action
      ↓
Business record
      ↓
Event
      ↓
Progress
      ↓
Notification/Analytics
```

---

# 85. Contract Testing

Because services communicate through defined contracts, contract testing should be considered for:

* API contracts;
* Kafka event contracts;
* authentication claims;
* AI request/response contracts.

This helps prevent one service from changing a contract and silently breaking consumers.

---

# 86. API Performance

APIs should be designed around realistic learner interactions.

Examples requiring low latency:

* opening a library page;
* loading a reader;
* retrieving progress;
* submitting an answer.

Operations that may legitimately be asynchronous:

* large analytics generation;
* document processing;
* AI content indexing;
* large resource processing.

These may return:

```text
202 Accepted
```

where appropriate.

---

# 87. Long-Running Operations

For long-running operations:

```text
POST /operation
      ↓
202 Accepted
      ↓
operation_id
```

The client may later retrieve status.

This prevents the frontend from holding a request open unnecessarily.

---

# 88. Integration Security

All API access should be authenticated and authorised according to the operation.

Sensitive operations require stronger controls.

Examples:

* changing roles;
* publishing curriculum;
* publishing educational content;
* changing assessment results;
* accessing other learners' progress.

---

# 89. Data Exposure Rule

An API should return only the information necessary for the requesting client.

For example, a learner retrieving their progress should not receive another learner's:

* personal information;
* assessment records;
* teacher notes;
* progress evidence.

---

# 90. API Responsibilities by Service

| Service          | Main API Responsibility                         |
| ---------------- | ----------------------------------------------- |
| Authentication   | Identity, login, roles, permissions             |
| School           | Schools, classes, enrolment, teacher assignment |
| Curriculum       | Subjects, topics, concepts, outcomes            |
| Library          | Books, resources, reading                       |
| Learning         | Activities, practice, sessions, goals           |
| Assessment       | Questions, assessments, submissions, marking    |
| Learner Progress | Evidence, progress, gaps, recommendations       |
| AI               | Learning assistance                             |
| Notification     | Notifications/preferences                       |
| Analytics        | Reports and analytics                           |
| Audit            | Audit queries                                   |

---

# 91. What the Frontend Should Not Know

The Next.js frontend should not need to know:

* internal database schemas;
* Kafka topics;
* internal service hostnames;
* service-to-service authentication details;
* internal database identifiers beyond required public identifiers;
* internal event-processing mechanics.

The frontend interacts with the platform through stable API contracts.

---

# 92. What Services Should Not Know

A service should not become dependent on another service's internal implementation.

For example:

```text
Assessment Service
```

should depend on:

```text
Concept ID
Concept event contract
```

rather than:

```text
Curriculum database table structure
```

---

# 93. Integration Architecture

The resulting integration model is:

```text
                         ┌──────────────┐
                         │   Next.js    │
                         └──────┬───────┘
                                │
                                ▼
                         ┌──────────────┐
                         │ API Gateway  │
                         └──────┬───────┘
                                │
         ┌──────────────────────┼─────────────────────┐
         │                      │                     │
         ▼                      ▼                     ▼
 Authentication             School              Curriculum
         │                      │                     │
         └──────────────────────┼─────────────────────┘
                                │
         ┌──────────────────────┼─────────────────────┐
         │                      │                     │
         ▼                      ▼                     ▼
      Library               Learning             Assessment
         │                      │                     │
         └──────────────────────┼─────────────────────┘
                                │
                                ▼
                       Learner Progress
                                │
                                ▼
                              Kafka
                                │
              ┌─────────────────┼─────────────────┐
              ▼                 ▼                 ▼
             AI            Notification       Analytics
                                │
                                ▼
                              Audit
```

---

# 94. Central Integration Flow

The platform's integration architecture supports:

```text
DISCOVER
   ↓
ACCESS RESOURCE
   ↓
LEARN
   ↓
PRACTISE
   ↓
ASSESS
   ↓
CAPTURE EVIDENCE
   ↓
UPDATE PROGRESS
   ↓
RECOMMEND NEXT ACTION
   ↓
NOTIFY / GUIDE
   ↓
CONTINUE LEARNING
```

The API layer supports immediate user interactions.

The event layer connects the resulting business changes.

---

# 95. Explicitly Prohibited Integration Patterns

The following are prohibited.

## 95.1 Cross-schema SQL

```text
service A
   ↓
SELECT
   ↓
service B schema
```

---

## 95.2 Cross-service foreign keys

```text
assessment_schema
      ↓
FK
      ↓
curriculum_schema
```

---

## 95.3 Backend REST chains

Avoid:

```text
Assessment
   ↓ REST
Curriculum
   ↓ REST
Library
   ↓ REST
Progress
```

This creates synchronous service coupling.

---

## 95.4 AI as source of truth

AI must not become the authority for:

* grades;
* curriculum;
* official resources;
* enrolment;
* identity;
* official assessment results.

---

## 95.5 Analytics as source of truth

Analytics may calculate:

```text
average score
completion rate
topic difficulty
```

but these calculations do not replace the authoritative records.

---

## 95.6 Kafka as database query mechanism

Do not publish events such as:

```text
GiveMeLearnerById
GetAllBooks
FindAssessment
```

as a substitute for proper domain access.

---

# 96. Final API Architecture Rules

The platform follows these rules:

```text
1. Frontend → API Gateway
2. Gateway → Backend Services
3. Backend → Kafka for service-to-service events
4. No cross-schema SQL
5. No cross-service foreign keys
6. One authoritative owner per business entity
7. Events represent business occurrences
8. Consumers may maintain projections
9. AI remains an assistance layer
10. Analytics remains a derived layer
11. APIs are versioned
12. Important operations are traceable
13. Published content is version-aware
14. Historical learner evidence is preserved
15. Backend authorisation is mandatory
```

---

# 97. Final Architecture Summary

The API and integration architecture connects the platform without destroying service boundaries.

The resulting model is:

```text
                    USER
                     │
                     ▼
                  Next.js
                     │
                     ▼
                API Gateway
                     │
          ┌──────────┼──────────┐
          ▼          ▼          ▼
       Service    Service    Service
          │          │          │
          └──────────┼──────────┘
                     │
                   Kafka
                     │
          ┌──────────┼──────────┐
          ▼          ▼          ▼
        Progress    AI      Analytics
          │
          ▼
    Recommendations
          │
          ▼
       Learning
```

The key principle is:

> **APIs provide controlled access to business capabilities; Kafka communicates meaningful business events; databases remain owned by their services.**

---

# 98. Boundary of This Document

This document defines the API and integration architecture.

It does not yet provide:

* complete OpenAPI specifications;
* every endpoint;
* final request/response DTOs;
* final Kafka JSON schemas;
* complete topic catalogue;
* authentication token implementation;
* exact gateway configuration;
* complete AI prompt contracts;
* deployment configuration.

Those belong to subsequent implementation-level documents.

---

# 99. Document Sequence

The architecture documentation now progresses as:

```text
1. Problem Statement
        ↓
2. Business Requirements Document
        ↓
3. Software Requirements Specification
        ↓
4. Domain & Business Capability Design
        ↓
5. System Architecture Document
        ↓
6. Detailed Service & Module Design
        ↓
7. Data Architecture & Database Design
        ↓
8. API & Integration Design
```

