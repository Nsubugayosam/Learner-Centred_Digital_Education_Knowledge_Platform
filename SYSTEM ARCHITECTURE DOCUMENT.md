# SYSTEM ARCHITECTURE DOCUMENT

## Learner-Centred Digital Education and Knowledge Platform

**Document:** System Architecture Document
**Version:** 1.0
**Status:** Architecture Baseline
**Architecture Style:** Domain-oriented, event-driven microservices architecture
**Primary Backend Technology:** Java / Spring Boot
**AI Technology:** Python
**Frontend Technology:** Next.js
**Primary Database:** PostgreSQL
**Messaging:** Apache Kafka
**Service Discovery:** Eureka
**API Entry Point:** API Gateway

---

# 1. Introduction

## 1.1 Purpose

This document defines the technical architecture for the Learner-Centred Digital Education and Knowledge Platform.

The architecture translates the business domains and capabilities defined in the previous documents into a technical system that can support:

* digital educational resources;
* curriculum and knowledge structures;
* digital reading;
* learning activities;
* practice;
* assessment;
* learner progress;
* learning evidence;
* revision;
* personalised learning;
* teacher visibility;
* peer learning;
* AI-assisted learning;
* notifications;
* analytics;
* content governance; and
* future expansion such as the Virtual Laboratory.

The architecture is designed around the principle that the platform should help transform:

**Knowledge → Resources → Learning → Practice → Assessment → Evidence → Progress → Next Learning Action**

The architecture therefore does not treat the digital library as an isolated document-storage system.

The library is one major part of a larger learning ecosystem.

---

# 2. Architectural Vision

The platform should provide a continuous learner journey:

```text
             KNOWLEDGE
                 │
                 ▼
             RESOURCES
                 │
                 ▼
              LEARNING
                 │
                 ▼
              PRACTICE
                 │
                 ▼
             ASSESSMENT
                 │
                 ▼
        LEARNING EVIDENCE
                 │
                 ▼
        LEARNER PROGRESS
                 │
                 ▼
        NEXT LEARNING ACTION
                 │
                 └───────────────┐
                                 │
                                 ▼
                              LEARNING
```

The technical architecture must therefore allow information from different domains to contribute to the learner's learning journey without destroying domain ownership.

For example:

* Library owns the book.
* Curriculum owns the topic.
* Learning owns the learning activity.
* Assessment owns the assessment result.
* Learner Progress interprets evidence from these domains.
* AI uses information from these domains to assist the learner.
* Analytics analyses information from these domains.

No single service should become the owner of everything.

---

# 3. Architectural Principles

## 3.1 Learner-centred architecture

Technical decisions should support the learner journey rather than simply mirror organisational structures.

The system should make it possible to answer questions such as:

* What is this learner currently learning?
* Which resources are relevant?
* What does the learner understand?
* Where is the learner struggling?
* What has the learner practised?
* What has the learner demonstrated?
* What should the learner do next?

---

## 3.2 Domain ownership

Each major business domain has an authoritative owner.

For example:

```text
Curriculum Service
        │
        └── owns curriculum and knowledge structure

Library Service
        │
        └── owns educational resources

Learning Service
        │
        └── owns learning activities

Assessment Service
        │
        └── owns assessments and submissions

Learner Progress Service
        │
        └── owns learner learning evidence/progress interpretation
```

Other services may consume information from these domains, but should not directly modify another service's authoritative data.

---

## 3.3 No cross-schema database access

The platform will use one PostgreSQL database with separate schemas for services.

Conceptually:

```text
PostgreSQL
│
├── identity_schema
├── school_schema
├── curriculum_schema
├── library_schema
├── learning_schema
├── assessment_schema
├── learner_progress_schema
├── notification_schema
├── analytics_schema
└── audit_schema
```

A service may access its own schema.

A service must **not** directly query another service's schema.

For example:

```text
Learning Service
      │
      X
      │
      └── direct SQL → library_schema
```

is prohibited.

Instead, information required across domains is obtained through approved service integration mechanisms, primarily events and locally maintained projections.

---

# 4. Architectural Style

The platform uses a combination of:

### 4.1 Microservices architecture

Major independently owned business domains are implemented as services where there is a genuine architectural reason to separate them.

### 4.2 Event-driven architecture

Kafka is used for backend service-to-service communication.

### 4.3 API Gateway architecture

External clients communicate through the API Gateway rather than directly accessing internal services.

### 4.4 Domain-oriented design

Service boundaries follow business responsibilities rather than individual database tables or UI screens.

### 4.5 Modular design inside services

Not every capability becomes a service.

For example:

```text
Library Service
├── Catalogue
├── Digital Resources
├── Reader
├── Bookmarks
├── Highlights
├── Resource Annotations
└── Reading History
```

There is no reason to create:

```text
bookmark-service
highlight-service
reader-service
reading-history-service
```

unless future scale or independent business requirements justify such separation.

---

# 5. High-Level System Architecture

```text
                         ┌──────────────────────┐
                         │      Learner         │
                         │      Teacher         │
                         │      Admin           │
                         └──────────┬───────────┘
                                    │
                                    ▼
                         ┌──────────────────────┐
                         │      Next.js         │
                         │      Web Application  │
                         └──────────┬───────────┘
                                    │
                                    ▼
                         ┌──────────────────────┐
                         │     API Gateway      │
                         └──────────┬───────────┘
                                    │
                  ┌─────────────────┼─────────────────┐
                  │                 │                 │
                  ▼                 ▼                 ▼
        ┌─────────────────┐ ┌─────────────────┐ ┌─────────────────┐
        │ Authentication  │ │  School Service │ │ Curriculum      │
        │ Service         │ │                 │ │ /Knowledge      │
        └─────────────────┘ └─────────────────┘ │ Service         │
                                                 └─────────────────┘
                  │
                  │
        ┌─────────┴──────────┬─────────────────┬──────────────────┐
        ▼                    ▼                 ▼                  ▼
┌───────────────┐    ┌───────────────┐ ┌───────────────┐ ┌───────────────┐
│ Library       │    │ Learning      │ │ Assessment    │ │ Learner       │
│ Service       │    │ Service       │ │ Service       │ │ Progress      │
│               │    │               │ │               │ │ Service       │
└───────────────┘    └───────────────┘ └───────────────┘ └───────────────┘
        │                    │                 │                  │
        └────────────────────┴────────┬────────┴──────────────────┘
                                      │
                                      ▼
                              ┌──────────────┐
                              │    Kafka     │
                              │ Event Bus    │
                              └──────┬───────┘
                                     │
                    ┌────────────────┼─────────────────┐
                    ▼                ▼                 ▼
             ┌─────────────┐ ┌─────────────┐ ┌──────────────┐
             │ AI Service  │ │Notification │ │  Analytics   │
             │ Python      │ │ Service     │ │  Service     │
             └─────────────┘ └─────────────┘ └──────────────┘

                              ┌──────────────┐
                              │  PostgreSQL  │
                              │ Schema/      │
                              │ Service     │
                              └──────────────┘
```

---

# 6. Major Architectural Layers

The system is divided conceptually into the following layers.

## 6.1 Presentation Layer

Implemented primarily using:

**Next.js**

Responsibilities include:

* learner interface;
* teacher interface;
* administration interface;
* digital reader;
* learning activities;
* assessments;
* dashboards;
* AI learning interface;
* notifications;
* responsive user experience.

The frontend should not communicate directly with internal backend services.

---

## 6.2 API Access Layer

Implemented using:

**API Gateway**

Responsibilities include:

* external API entry point;
* routing;
* authentication integration;
* request filtering;
* security controls;
* API versioning;
* rate limiting where required;
* request correlation;
* controlled exposure of backend services.

The frontend communicates with:

```text
Next.js → API Gateway
```

rather than:

```text
Next.js → individual internal service
```

---

# 7. Infrastructure Services

## 7.1 API Gateway

Service name:

```text
api-gateway
```

The API Gateway is the controlled entry point into the backend.

It routes requests to appropriate services.

Example:

```text
/api/v1/library/**
        ↓
Library Service

/api/v1/learning/**
        ↓
Learning Service

/api/v1/assessment/**
        ↓
Assessment Service
```

The gateway does not own business data.

---

# 7.2 Discovery Service

Service name:

```text
discovery-service
```

Technology:

**Eureka**

Responsibilities:

* service registration;
* service discovery;
* service availability information;
* reducing hardcoded service locations.

The discovery service does not own educational business data.

---

# 7.3 Authentication Service

Service name:

```text
authentication-service
```

Responsibilities:

* user authentication;
* account lifecycle;
* credentials;
* roles;
* permissions;
* access control information;
* authentication-related security operations.

The architecture uses **RBAC — Role-Based Access Control**.

The authentication service does not own:

* books;
* curriculum;
* assessments;
* learning progress;
* school academic records.

Those belong to their respective domains.

---

# 8. Core Business Services

## 8.1 School Service

Service:

```text
school-service
```

Owns:

* schools;
* academic years;
* classes;
* streams;
* departments where applicable;
* subjects offered by a school;
* teacher assignments;
* learner enrolment;
* academic organisation.

It answers:

> "Where does this learner or teacher belong within the educational organisation?"

It does not own:

> "How well does this learner understand mathematics?"

That belongs to learner progress.

---

# 9. Curriculum / Knowledge Service

Candidate service:

```text
curriculum-service
```

or:

```text
knowledge-service
```

The final naming can be confirmed during detailed service design.

It owns:

* curriculum structures;
* subjects;
* topics;
* subtopics;
* concepts;
* learning outcomes;
* prerequisites;
* relationships between concepts;
* curriculum mappings.

Example:

```text
Mathematics
   │
   ├── Algebra
   │     ├── Expressions
   │     ├── Equations
   │     └── Inequalities
   │
   └── Geometry
         ├── Angles
         └── Shapes
```

This service describes **what knowledge exists**.

It does not determine whether a particular learner has mastered that knowledge.

---

# 10. Library Service

Service:

```text
library-service
```

The Library Service is responsible for educational resources.

It owns:

* books;
* textbooks;
* authors;
* publishers;
* editions;
* digital resources;
* resource metadata;
* catalogue information;
* resource access;
* curriculum/resource mappings where appropriate;
* digital reader functionality;
* reading position;
* bookmarks;
* highlights;
* resource-linked annotations;
* reading history.

The service should distinguish:

```text
Resource
```

from:

```text
Knowledge
```

A single concept may have:

```text
Concept
  │
  ├── Textbook Chapter
  ├── Teacher Notes
  ├── Video
  ├── Audio
  ├── Practice Exercise
  └── Past Paper Questions
```

The resource is therefore evidence/material through which knowledge can be accessed.

---

# 11. Digital Resource Storage

Educational files such as:

* EPUB;
* PDF;
* audio;
* video;
* images;
* other approved educational media

should not necessarily be stored directly inside relational database tables.

The architecture should separate:

```text
Resource Metadata
```

from:

```text
Resource File
```

Conceptually:

```text
Library Service
      │
      ├── PostgreSQL
      │     └── resource metadata
      │
      └── Object/File Storage
            └── actual educational files
```

The exact production object-storage technology should be determined during deployment design.

Development environments may use simpler local storage.

---

# 12. Learning Service

Service:

```text
learning-service
```

Owns the learning process.

Capabilities include:

* learning activities;
* learning sessions;
* learning goals;
* guided learning;
* practice;
* exercises;
* learning pathways;
* revision activities;
* learner learning plans where applicable.

Practice belongs initially inside the Learning Service rather than automatically becoming a separate service.

For example:

```text
Learning
├── Activities
├── Practice
├── Exercises
├── Goals
├── Sessions
└── Revision
```

This keeps related learning-process responsibilities together.

---

# 13. Assessment Service

Service:

```text
assessment-service
```

Owns:

* question bank;
* questions;
* assessments;
* quizzes;
* assignments;
* past papers;
* submissions;
* marking;
* grades;
* rubrics;
* assessment feedback.

The distinction between Learning and Assessment is important.

### Learning asks:

> What is the learner doing to learn?

### Assessment asks:

> What has the learner demonstrated?

For example:

```text
Learner studies Algebra
        ↓
Learning Activity
        ↓
Practice
        ↓
Assessment
        ↓
Submission
        ↓
Marking
        ↓
Evidence
```

Assessment therefore produces valuable learning evidence but does not itself own learner mastery.

---

# 14. Learner Progress Service

Service:

```text
learner-progress-service
```

This service interprets learning evidence.

It may own:

* learning history;
* learner learning evidence;
* concept progress;
* mastery indicators;
* learning gaps;
* developing areas;
* strengths;
* progress indicators;
* recommendations;
* revision intelligence.

The service receives evidence from other domains.

For example:

```text
Library
   │
   └── resource interaction
              │
              ▼
Learning
   │
   └── practice activity
              │
              ▼
Assessment
   │
   └── assessment result
              │
              ▼
Learner Progress
```

The Progress Service should not simply declare:

> "The learner is weak."

Instead, it should maintain evidence-based indicators such as:

```text
Concept: Linear Equations

Evidence:
- completed learning activity
- attempted practice
- scored assessment
- learner explanation
- revision history

Current interpretation:
Developing
```

This supports the principle:

**Personalisation without permanent labelling.**

---

# 15. Personal Learning Notebook

The personal notebook should support:

* learner notes;
* saved explanations;
* highlights;
* important passages;
* learner's own explanations;
* AI explanations;
* reflections;
* connections.

Some annotations are tightly connected to a resource.

For example:

```text
Book → Page 42 → Highlight
```

Those can be owned by the Library Service.

Broader learning notes can belong to the learner's learning context.

The detailed ownership boundary should be finalised during detailed service design rather than creating an unnecessary notebook microservice.

---

# 16. AI Learning Service

Service:

```text
ai-service
```

Implementation:

**Python**

The AI Service is an intelligence layer rather than a business-system-of-record service.

It may provide:

* explanations;
* simplified explanations;
* examples;
* guided problem solving;
* hints;
* learner questioning;
* generated practice;
* summarisation;
* concept connections;
* personalised explanations;
* contextual tutoring;
* learning recommendations;
* assistance with learner explanations.

---

# 17. AI Does Not Own Authoritative Truth

The AI Service must not become the owner of:

* curriculum;
* books;
* learner identity;
* assessment results;
* school membership;
* official grades;
* authoritative learner records.

For example:

```text
AI says:

"This learner appears to struggle with fractions."
```

That is an AI-supported interpretation.

It should not automatically overwrite the authoritative learner record.

The underlying evidence must come from the appropriate domain.

---

# 18. AI Grounding Architecture

The platform requires grounded AI rather than unrestricted generation.

Conceptually:

```text
Learner Question
       │
       ▼
AI Service
       │
       ▼
Understand Context
       │
       ├── Current Book
       ├── Current Chapter
       ├── Curriculum Topic
       ├── Learner Context
       └── Learning Activity
       │
       ▼
Retrieve Approved Knowledge
       │
       ▼
Relevant Educational Sources
       │
       ▼
AI Generation
       │
       ▼
Grounded Explanation
       │
       ▼
Source References
```

Where possible, the learner should be able to distinguish:

**From your textbook**

from:

**AI explanation**

and from:

**Additional approved source**

This is important for educational trust.

---

# 19. Retrieval-Augmented Generation

The AI architecture should support Retrieval-Augmented Generation (RAG).

The basic flow is:

```text
Educational Content
       │
       ▼
Ingestion
       │
       ▼
Processing / Chunking
       │
       ▼
Indexing
       │
       ▼
Retrieval
       │
       ▼
Relevant Context
       │
       ▼
AI Model
       │
       ▼
Grounded Response
```

The exact retrieval/index technology is a detailed implementation decision.

The important architectural rule is:

> AI retrieval data is derived from authoritative educational sources; it does not replace those sources.

---

# 20. Kafka Event Architecture

Apache Kafka is the primary backend service-to-service communication mechanism.

The architecture therefore follows:

```text
Service A
    │
    │ publishes event
    ▼
 Kafka
    │
    ├──────────────► Service B
    ├──────────────► Service C
    └──────────────► Service D
```

Backend services should not communicate through direct REST calls.

For example:

```text
Assessment Service
       │
       X
       │
       └── REST → Learner Progress Service
```

is not the preferred architecture.

Instead:

```text
Assessment Service
       │
       ▼
AssessmentCompleted
       │
       ▼
Kafka
       │
       ▼
Learner Progress Service
```

---

# 21. Kafka Is Not a Database Query Mechanism

Kafka must not be treated as:

> "Ask Kafka for the current learner record."

Kafka communicates meaningful changes.

For example:

```text
AssessmentCompleted
```

can communicate:

* an assessment was completed;
* relevant identifiers;
* result information;
* contextual information required by consumers.

A consumer may then maintain its own local projection.

---

# 22. Local Read Projections

Because services cannot directly query each other's schemas, a service may maintain a local read projection of information it legitimately needs.

Example:

```text
School Service
      │
      │ SchoolUpdated
      ▼
    Kafka
      │
      ▼
Learning Service
      │
      └── local projection
```

The Learning Service can then answer its own queries using its own data.

This avoids:

```text
Learning Service
      │
      X
      └── SQL → school_schema
```

and avoids using REST between services.

---

# 23. Eventual Consistency

Because backend communication is event-driven, some information will not necessarily become available everywhere at exactly the same instant.

For example:

```text
Assessment completed
        ↓
Assessment Service saves result
        ↓
Event published
        ↓
Kafka
        ↓
Learner Progress consumes event
        ↓
Progress updated
```

There may be a small period between the assessment being recorded and the progress interpretation being updated.

This is acceptable where the business process does not require immediate transactional consistency across services.

The architecture must explicitly recognise eventual consistency rather than pretending all services share one transaction.

---

# 24. Example Domain Events

Potential meaningful events include:

```text
LearnerEnrolled
ResourcePublished
ResourceAccessed
LearningActivityStarted
LearningActivityCompleted
PracticeAttempted
AssessmentSubmitted
AssessmentCompleted
LearnerExplanationSubmitted
LearningEvidenceRecorded
RevisionRecommended
ContentUpdated
NotificationRequested
```

These are examples of architectural events.

The final event catalogue should be defined during detailed service design.

Events should represent meaningful business changes rather than every minor UI interaction.

---

# 25. Example Learning Flow

Consider a learner studying photosynthesis.

## Step 1 — Curriculum

The Curriculum Service identifies:

```text
Biology
   ↓
Plant Biology
   ↓
Photosynthesis
```

---

## Step 2 — Resource discovery

The Library Service provides:

* textbook chapter;
* teacher-approved explanation;
* video;
* practice resource.

---

## Step 3 — Reading

The learner opens the textbook.

The Library Service records the appropriate reading information.

---

## Step 4 — Learning

The learner starts a learning activity.

The Learning Service owns the activity.

---

## Step 5 — AI assistance

The learner asks:

> "I don't understand why light is important."

The AI Service receives the relevant context and retrieves approved educational material.

It produces an explanation.

---

## Step 6 — Practice

The learner attempts practice questions.

The Learning Service owns the practice process.

---

## Step 7 — Assessment

The learner completes an assessment.

The Assessment Service records:

```text
Assessment
Submission
Marking
Result
```

---

## Step 8 — Evidence

The Assessment Service publishes an event.

```text
AssessmentCompleted
```

---

## Step 9 — Progress

The Learner Progress Service consumes the event and combines it with other evidence.

For example:

```text
Reading evidence
Practice evidence
Assessment evidence
Learner explanation
Revision history
```

---

## Step 10 — Next action

The system may determine that additional revision would be useful.

The learner may receive:

```text
Recommended revision activity
```

The learning journey continues.

---

# 26. Service Ownership Model

| Service                  | Primary ownership                                  |
| ------------------------ | -------------------------------------------------- |
| Authentication Service   | Identity, roles, permissions                       |
| School Service           | Schools and academic organisation                  |
| Curriculum Service       | Curriculum and knowledge structure                 |
| Library Service          | Educational resources and reading                  |
| Learning Service         | Learning activities, practice and learning process |
| Assessment Service       | Questions, assessments, submissions and marking    |
| Learner Progress Service | Learning evidence interpretation and progress      |
| AI Service               | AI assistance and intelligence                     |
| Notification Service     | Notifications and delivery                         |
| Analytics Service        | Analytical models and reporting                    |
| Audit Service            | Audit records                                      |

Ownership does not mean a service is the only service that can see the information.

It means that service is the authoritative owner.

---

# 27. Supporting Services

## 27.1 Notification Service

Service:

```text
notification-service
```

Consumes events that require communication.

Examples:

```text
AssignmentAvailable
AssessmentFeedbackAvailable
RevisionRecommended
LearningReminder
SystemNotification
```

It may eventually support multiple delivery channels.

The notification service should not own the learning event that caused the notification.

---

# 28. Analytics Service

Candidate service:

```text
analytics-service
```

The Analytics Service analyses data from authoritative domains.

Examples:

* learner progress trends;
* class performance;
* topic difficulty;
* resource usage;
* assessment patterns;
* learning activity patterns;
* intervention trends.

Analytics must not become the authoritative owner of:

* assessment results;
* learner identity;
* curriculum;
* library records.

It produces analytical views of those records.

---

# 29. Audit Service

Candidate service:

```text
audit-service
```

It records important system actions.

Examples:

```text
User role changed
Content approved
Content published
Assessment modified
Important learner record changed
Administrative action performed
```

Audit records should be append-oriented and protected from ordinary business modification.

---

# 30. Content Governance

Content governance does not initially require its own microservice.

Governance can be implemented within the domain that owns the content.

For example:

```text
Library Service
   └── Resource
        ├── Draft
        ├── Review
        ├── Approved
        ├── Published
        ├── Updated
        └── Archived
```

The same principle can apply to curriculum content.

A separate governance service should only be introduced if future requirements justify an independent domain boundary.

---

# 31. PostgreSQL Architecture

The platform uses one PostgreSQL database with schema separation.

Conceptually:

```text
education_platform_db
│
├── identity_schema
├── school_schema
├── curriculum_schema
├── library_schema
├── learning_schema
├── assessment_schema
├── learner_progress_schema
├── notification_schema
├── analytics_schema
└── audit_schema
```

Each service owns its schema.

---

# 32. Database Ownership Rules

### Rule 1

A service may read and write its own schema.

### Rule 2

A service must not directly read another service's schema.

### Rule 3

A service must not directly write another service's schema.

### Rule 4

Foreign keys should not be used to create direct database coupling across service schemas.

### Rule 5

Cross-domain information should be exchanged through defined service contracts/events.

---

# 33. Why Schema-per-Service?

The architecture receives some benefits of service-level ownership while retaining a single PostgreSQL deployment.

It provides:

* logical ownership;
* reduced accidental coupling;
* clearer boundaries;
* easier migration toward separate databases later if required;
* independent schema evolution;
* stronger enforcement of domain ownership.

It also avoids prematurely operating a large number of separate database servers.

---

# 34. Frontend Architecture

The frontend uses:

```text
Next.js
```

The application should be organised around features/domains rather than one enormous component hierarchy.

A conceptual structure could be:

```text
frontend/
│
├── features/
│   ├── authentication/
│   ├── library/
│   ├── reading/
│   ├── curriculum/
│   ├── learning/
│   ├── practice/
│   ├── assessment/
│   ├── progress/
│   ├── ai-learning/
│   ├── teacher-dashboard/
│   └── notifications/
│
├── components/
├── shared/
├── schemas/
└── application/
```

The exact directory structure belongs to the detailed frontend design document.

---

# 35. Frontend API Flow

The standard request path is:

```text
Browser
   │
   ▼
Next.js
   │
   ▼
API Gateway
   │
   ▼
Target Backend Service
```

For example:

```text
Learner
   │
   ▼
Digital Reader
   │
   ▼
Next.js
   │
   ▼
API Gateway
   │
   ▼
Library Service
```

The frontend does not need to know the internal network topology of the backend.

---

# 36. Authentication and Authorisation Flow

Conceptually:

```text
User
  │
  ▼
Next.js
  │
  ▼
API Gateway
  │
  ▼
Authentication Service
  │
  ▼
Authenticated Session / Token
  │
  ▼
Protected API Access
```

RBAC determines whether a user has permission to perform an operation.

Roles should be designed around actual platform responsibilities rather than creating large numbers of specialised roles.

---

# 37. Security Architecture

Security must be applied at multiple levels.

## 37.1 Identity security

* authentication;
* secure credential handling;
* session/token security;
* account lifecycle.

## 37.2 Authorisation

RBAC controls:

* learner operations;
* teacher operations;
* school administration;
* content administration;
* platform administration.

## 37.3 API security

The Gateway provides the controlled external boundary.

## 37.4 Data security

Sensitive information should be protected through:

* access control;
* encryption where appropriate;
* secure credentials;
* database permissions;
* controlled service access.

## 37.5 Auditability

Important administrative and data-changing actions should be auditable.

---

# 38. AI Security and Privacy

AI requests may contain learner-specific information.

Therefore the AI architecture must prevent uncontrolled exposure of learner data.

The AI Service should receive only the context required for the task.

For example:

```text
Learner asks:
"Explain this paragraph."

AI does not need the learner's entire account history.
```

The architecture should follow data minimisation.

---

# 39. Offline and Low-Connectivity Architecture

The platform is intended for environments where connectivity may not always be reliable.

Therefore the frontend should be designed with offline/low-connectivity considerations.

Potential capabilities include:

* cached educational resources where licensing permits;
* local reading state;
* queued learning interactions;
* synchronisation when connectivity returns;
* lightweight pages;
* efficient API payloads;
* resumable resource access.

A conceptual model:

```text
Online
  │
  ▼
Sync with platform

Offline
  │
  ▼
Local learner activity
  │
  ▼
Pending operations
  │
  ▼
Connection restored
  │
  ▼
Synchronisation
```

The detailed offline conflict-resolution strategy must be defined separately.

---

# 40. Observability

The architecture should provide:

* application logs;
* structured logging;
* correlation IDs;
* service health monitoring;
* Kafka monitoring;
* database monitoring;
* API performance monitoring;
* error tracking;
* audit records.

A request should be traceable across relevant components.

For example:

```text
Browser
   ↓
API Gateway
   ↓
Learning Service
   ↓
Kafka
   ↓
Learner Progress Service
```

A correlation identifier should make it possible to investigate the complete flow.

---

# 41. Reliability

Important reliability principles include:

### Idempotent event processing

A consumer should safely handle duplicate event delivery where applicable.

### Retry mechanisms

Temporary failures should not automatically cause permanent data loss.

### Dead-letter handling

Events that repeatedly fail processing should be isolated for investigation.

### Transactional boundaries

Each service should commit its own authoritative data within its own transaction.

Cross-service transactions should not be assumed.

---

# 42. Scalability

The architecture allows services to scale independently where necessary.

For example:

```text
Library Service
      │
      ├── many learners reading
      └── scale independently

AI Service
      │
      └── potentially heavy model workload

Assessment Service
      │
      └── scale during examination periods
```

This is one reason not to put all platform capabilities into one monolithic backend.

However, scalability should not be used as an excuse to create unnecessary services.

---

# 43. Deployment Architecture

A conceptual production topology is:

```text
                    Internet
                       │
                       ▼
                ┌─────────────┐
                │ Load / Edge │
                └──────┬──────┘
                       │
                       ▼
                ┌─────────────┐
                │ API Gateway │
                └──────┬──────┘
                       │
       ┌───────────────┼────────────────┐
       ▼               ▼                ▼
   Services        Services         Services
       │               │                │
       └───────────────┼────────────────┘
                       │
              ┌────────┴────────┐
              ▼                 ▼
           Kafka            PostgreSQL
              │
       ┌──────┼──────┐
       ▼      ▼      ▼
      AI   Notify Analytics
```

The exact infrastructure platform is intentionally not fixed in this architecture document.

---

# 44. Environment Separation

At minimum, the system should support separate environments such as:

```text
Development
     ↓
Testing
     ↓
Staging
     ↓
Production
```

Development data should not be treated as production data.

Production credentials, secrets and learner data must not be casually reused in development.

---

# 45. Service Communication Rules

The following rules are architectural constraints.

## Rule 1

Frontend → API Gateway.

## Rule 2

API Gateway → Backend Services.

## Rule 3

Backend Service → Backend Service uses Kafka-based communication.

## Rule 4

No direct REST calls between business services.

## Rule 5

No direct cross-schema SQL.

## Rule 6

Kafka events represent meaningful business changes.

## Rule 7

Kafka is not a replacement for a database.

## Rule 8

Each service owns its authoritative data.

## Rule 9

AI does not become the authoritative owner of business data.

## Rule 10

Do not create a microservice merely because a capability has its own name.

---

# 46. Example of a Prohibited Architecture

The following should be avoided:

```text
Learning Service
     │
     ├── REST → Library Service
     │
     ├── SQL → assessment_schema
     │
     └── REST → AI Service
```

This creates tightly coupled services.

It also makes service boundaries largely meaningless.

---

# 47. Preferred Architecture

Instead:

```text
Learning Service
       │
       ▼
Kafka Events
       │
       ├────────► Library-related consumer
       ├────────► Assessment-related consumer
       ├────────► Progress consumer
       └────────► AI-related processing
```

Where a service requires data for its own operations, it maintains the necessary local representation.

---

# 48. Domain-to-Service Mapping

| Domain                          | Proposed Technical Boundary                        |
| ------------------------------- | -------------------------------------------------- |
| Identity & Access               | Authentication Service                             |
| School & Academic Organisation  | School Service                                     |
| Knowledge & Curriculum          | Curriculum/Knowledge Service                       |
| Library & Learning Resources    | Library Service                                    |
| Learning                        | Learning Service                                   |
| Assessment                      | Assessment Service                                 |
| Learner Intelligence & Progress | Learner Progress Service                           |
| AI Learning Assistance          | AI Service                                         |
| Communication & Notification    | Notification Service                               |
| Analytics & Reporting           | Analytics Service                                  |
| Content Governance              | Capability within owning content domains initially |
| Audit                           | Audit Service                                      |

This is the target architecture direction, not a claim that every boundary can never change.

---

# 49. Why Not Create a Service for Every Capability?

The SRS contains many capabilities:

* bookmarks;
* notes;
* practice;
* revision;
* learning gaps;
* mastery;
* question bank;
* past papers;
* recommendations;
* analytics;
* notifications.

It would be a mistake to automatically create one service for each.

For example:

```text
revision-service
mastery-service
learning-gap-service
recommendation-service
practice-service
question-service
bookmark-service
```

could produce unnecessary network and event complexity.

Instead:

```text
Learning Service
├── Practice
├── Learning Activities
└── Revision

Assessment Service
├── Questions
├── Assessments
└── Past Papers

Learner Progress Service
├── Evidence
├── Progress
├── Gaps
├── Mastery Indicators
└── Recommendations
```

This gives stronger cohesion.

---

# 50. Authoritative Data vs Derived Data

A critical architectural distinction is:

### Authoritative data

The source of truth.

Examples:

```text
Assessment result
Curriculum topic
Book metadata
Learner enrolment
User role
```

### Derived data

Information calculated from authoritative data.

Examples:

```text
Mastery indicator
Learning recommendation
Analytics trend
Topic difficulty estimate
AI-generated summary
```

Derived information can change when new evidence arrives.

The system should never confuse derived interpretation with original authoritative records.

---

# 51. Example: Learning Gap Detection

A learner's learning gap should not be created simply because:

```text
AI says the learner is weak.
```

Instead:

```text
Assessment Evidence
       +
Practice Evidence
       +
Learner Explanation
       +
Learning History
       +
Teacher Observation
       ↓
Learner Progress Service
       ↓
Evidence-based Gap Indicator
```

AI can contribute evidence or interpretation, but the architecture preserves the distinction between evidence and generated opinion.

---

# 52. Teacher Architecture

Teachers should interact with the same underlying platform but through teacher-oriented capabilities.

Example:

```text
Teacher
   │
   ▼
Next.js Teacher Interface
   │
   ▼
API Gateway
   │
   ├── School Service
   ├── Learning Service
   ├── Assessment Service
   ├── Learner Progress Service
   └── Analytics Service
```

The teacher can see:

* class progress;
* topic performance;
* areas of difficulty;
* assessment results;
* learner activity;
* intervention opportunities.

The system should support teacher judgement rather than attempt to replace it.

---

# 53. Peer Learning Architecture

Peer learning can use information from Learner Progress.

For example:

```text
Concept
   ↓
Evidence of learner strength
   ↓
Eligible peer support candidates
   ↓
Teacher-controlled study group
```

The platform should avoid permanently labelling learners as:

```text
"weak learner"
"smart learner"
```

Instead, strengths should remain contextual:

```text
Strong evidence in:
Algebraic equations

Developing:
Probability
```

This allows learners to be strong in one area and still need support in another.

---

# 54. Knowledge Connection Architecture

The Curriculum/Knowledge Service defines relationships such as:

```text
Concept A
   │
   ├── prerequisite of → Concept B
   ├── related to → Concept C
   └── applied in → Concept D
```

Other services can use those relationships.

For example:

```text
AI Service
     ↓
explains connection

Learning Service
     ↓
creates learning path

Learner Progress
     ↓
understands prerequisite gaps
```

The knowledge structure remains owned by the Knowledge domain.

---

# 55. Past Paper Architecture

Past papers belong to Assessment.

They can be associated with:

```text
Subject
   ↓
Topic
   ↓
Concept
```

This allows the platform to support:

```text
"Show me past questions on this topic."
```

rather than treating past papers only as complete static documents.

---

# 56. AI and Assessment Boundaries

The AI Service may help:

* explain a question;
* provide hints;
* generate practice;
* explain mistakes;
* guide reasoning.

However, official assessment results must remain controlled by the Assessment domain.

For example:

```text
AI explanation
      ≠
Official examination grade
```

The architecture must preserve this distinction.

---

# 57. Future Virtual Laboratory

The Virtual Laboratory is intentionally outside the current core implementation scope.

When introduced, it should integrate with the platform through defined domain boundaries rather than being embedded directly into unrelated services.

A future architecture could look conceptually like:

```text
Core Education Platform
          │
          │ events / controlled integration
          ▼
   Virtual Laboratory
          │
          ├── Experiments
          ├── Simulations
          ├── Practical Activities
          └── Practical Evidence
```

The Virtual Laboratory should remain a future domain until its requirements are formally brought into scope.

---

# 58. Architecture Decision Summary

The architecture establishes the following baseline:

### Frontend

```text
Next.js
```

### API entry

```text
API Gateway
```

### Discovery

```text
Eureka Discovery Service
```

### Authentication

```text
Authentication Service
RBAC
```

### Business backend

```text
Java / Spring Boot
```

### AI

```text
Python AI Service
```

### Backend communication

```text
Kafka
```

### Database

```text
PostgreSQL
```

### Database organisation

```text
Schema per service
```

### Backend communication rule

```text
No REST inter-service communication
```

### Database rule

```text
No cross-schema direct SQL
```

### Business ownership

```text
Each domain owns its authoritative records
```

### AI ownership

```text
AI assists; it does not own authoritative business truth
```

### Architectural philosophy

```text
Domain-first
Cohesive services
Avoid unnecessary microservices
Event-driven integration
```

---

# 59. Target Architecture

The resulting target architecture can be summarised as:

```text
                         ┌─────────────────────┐
                         │       USERS         │
                         │ Learners / Teachers  │
                         │ Admins               │
                         └──────────┬──────────┘
                                    │
                                    ▼
                         ┌─────────────────────┐
                         │      Next.js        │
                         │    Web Platform     │
                         └──────────┬──────────┘
                                    │
                                    ▼
                         ┌─────────────────────┐
                         │    API Gateway      │
                         └──────────┬──────────┘
                                    │
              ┌─────────────────────┼──────────────────────┐
              │                     │                      │
              ▼                     ▼                      ▼
       Authentication         School Service       Curriculum/
          Service                                  Knowledge Service
              │                     │                      │
              └─────────────────────┼──────────────────────┘
                                    │
             ┌──────────────────────┼────────────────────────┐
             │                      │                        │
             ▼                      ▼                        ▼
       Library Service       Learning Service        Assessment Service
             │                      │                        │
             └──────────────────────┼────────────────────────┘
                                    │
                                    ▼
                             ┌─────────────┐
                             │    Kafka    │
                             │ Event Bus   │
                             └──────┬──────┘
                                    │
                 ┌──────────────────┼───────────────────┐
                 │                  │                   │
                 ▼                  ▼                   ▼
        Learner Progress      Notification          Analytics
             Service             Service              Service
                 │
                 │
                 ▼
             ┌───────────┐
             │ AI Service│
             │  Python   │
             └───────────┘

                 ┌─────────────────────────┐
                 │       PostgreSQL        │
                 │                         │
                 │ Schema per service      │
                 └─────────────────────────┘
```

---

# 60. Final Architectural Principle

The platform should not be designed as:

> **Many applications connected together.**

It should be designed as:

> **One coherent learning ecosystem whose technical components have clear ownership boundaries.**

The architecture exists to support the educational model.

The most important relationship remains:

```text
CURRICULUM
     ↓
KNOWLEDGE
     ↓
RESOURCES
     ↓
LEARNING
     ↓
PRACTICE
     ↓
ASSESSMENT
     ↓
LEARNING EVIDENCE
     ↓
LEARNER PROGRESS
     ↓
NEXT LEARNING ACTION
```

The software architecture should make this cycle possible while preserving:

* clear domain ownership;
* trustworthy educational content;
* responsible AI;
* teacher involvement;
* learner autonomy;
* scalable services;
* controlled communication;
* strong data boundaries; and
* the ability to evolve the platform without unnecessary technical fragmentation.

---

# 61. Boundary of This Document

This System Architecture Document defines the **architectural structure and rules**.

It does not yet fully define:

* individual database tables;
* complete API specifications;
* Kafka event schemas;
* detailed class structures;
* exact UI designs;
* exact AI model selection;
* complete RAG implementation;
* deployment scripts;
* CI/CD pipelines;
* detailed security configuration;
* detailed frontend component design.

Those belong to subsequent detailed design and implementation documents.

