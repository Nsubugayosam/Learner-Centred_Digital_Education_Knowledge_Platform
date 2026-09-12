# DETAILED SERVICE & MODULE DESIGN

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Detailed Service & Module Design
**Version:** 1.0
**Status:** Architecture Detail Baseline
**Parent Document:** System Architecture Document

---

# 1. Purpose

This document translates the System Architecture into concrete service and module boundaries.

It defines:

* which services exist;
* what each service is responsible for;
* what each service owns;
* what modules belong inside each service;
* what each service must not own;
* how services communicate;
* which information is authoritative;
* which information is derived;
* how Kafka events connect services;
* how the AI service interacts with the platform;
* how the frontend capabilities map to backend services.

The purpose is to prevent two opposite architectural problems:

### Problem A — One giant service

```text
Everything
    ↓
One enormous backend
```

### Problem B — Excessive microservices

```text
Bookmark Service
Note Service
Practice Service
Revision Service
Question Service
Mastery Service
Gap Service
Recommendation Service
...
```

Neither approach is desirable.

The design therefore follows:

> **Strong domain boundaries + cohesive modules + minimum necessary service boundaries.**

---

# 2. Architectural Baseline

The platform uses:

```text
Frontend
    ↓
Next.js
    ↓
API Gateway
    ↓
Spring Boot Services
    ↓
Kafka
    ↓
PostgreSQL
```

AI capabilities use:

```text
Python AI Service
```

Service discovery uses:

```text
Eureka Discovery Service
```

Authentication uses:

```text
Authentication Service
RBAC
```

Database architecture:

```text
One PostgreSQL database
        ↓
Separate schema per service
```

Backend communication:

```text
Kafka
```

The following are prohibited:

```text
Service A
   ↓
REST
   ↓
Service B
```

and:

```text
Service A
   ↓
SQL
   ↓
Service B's schema
```

---

# 3. Target Service Topology

The initial target service topology is:

## Infrastructure

1. `api-gateway`
2. `discovery-service`
3. `authentication-service`

## Core business services

4. `school-service`
5. `curriculum-service`
6. `library-service`
7. `learning-service`
8. `assessment-service`
9. `learner-progress-service`

## Supporting services

10. `ai-service`
11. `notification-service`
12. `analytics-service`
13. `audit-service`

These are **service boundaries**, not a requirement that every capability becomes a separate application.

---

# 4. Service Ownership Model

| Service                  | Primary responsibility                              |
| ------------------------ | --------------------------------------------------- |
| Authentication Service   | Identity, authentication, roles and permissions     |
| School Service           | Educational organisation                            |
| Curriculum Service       | Curriculum and knowledge structure                  |
| Library Service          | Educational resources and reading                   |
| Learning Service         | Learning process, activities, practice and revision |
| Assessment Service       | Questions, assessments and demonstrated performance |
| Learner Progress Service | Evidence, progress, gaps and mastery indicators     |
| AI Service               | AI-assisted learning                                |
| Notification Service     | Notifications and delivery                          |
| Analytics Service        | Analytical views and reporting                      |
| Audit Service            | Important system audit records                      |

---

# 5. General Service Structure

Each Spring Boot business service should follow a consistent internal structure.

A conceptual structure is:

```text
service
│
├── api
│   ├── controller
│   ├── request
│   └── response
│
├── application
│   ├── usecase
│   └── service
│
├── domain
│   ├── model
│   ├── repository
│   └── rule
│
├── infrastructure
│   ├── persistence
│   ├── messaging
│   └── configuration
│
└── shared
```

The exact package structure can be refined during implementation.

The important principle is separation between:

* API;
* application logic;
* domain logic;
* persistence;
* messaging;
* infrastructure.

---

# 6. Authentication Service

## 6.1 Service

```text
authentication-service
```

## 6.2 Purpose

Provides identity and access management for the platform.

## 6.3 Owns

* users;
* credentials;
* roles;
* permissions;
* authentication state;
* account lifecycle;
* authentication-related security information.

---

# 7. Authentication Modules

```text
Authentication Service
│
├── Identity Module
├── Credential Module
├── Role Module
├── Permission Module
├── Authentication Module
├── Session/Token Module
└── Account Lifecycle Module
```

---

## 7.1 Identity Module

Responsible for:

* user identity;
* basic account information;
* unique user identification.

It should not own educational enrolment.

For example:

```text
User
    ≠
Learner Enrolment
```

A user may exist in the authentication system while their educational membership is managed by the School Service.

---

# 8. Role and Permission Module

The platform uses RBAC.

Permissions should follow a predictable model such as:

```text
RESOURCE:ACTION
```

Examples:

```text
LIBRARY:READ
LIBRARY:MANAGE
ASSESSMENT:CREATE
ASSESSMENT:MARK
LEARNING:PARTICIPATE
CURRICULUM:MANAGE
USER:MANAGE
```

The exact permission catalogue is a later detailed security decision.

---

# 9. School Service

## 9.1 Service

```text
school-service
```

## 9.2 Purpose

Owns the educational organisation.

It answers:

> Where is the learner or teacher situated within the school system?

---

# 10. School Modules

```text
School Service
│
├── School Module
├── Academic Year Module
├── Class Module
├── Stream Module
├── Subject Offering Module
├── Teacher Assignment Module
└── Learner Enrolment Module
```

---

## 10.1 School Module

Owns:

* school;
* school metadata;
* school status;
* school configuration.

---

## 10.2 Academic Year Module

Owns:

* academic year;
* start/end periods;
* active academic year.

---

## 10.3 Class and Stream Modules

Represent the academic organisation.

Example:

```text
School
  │
  └── Academic Year
         │
         └── Class
              │
              ├── Stream A
              ├── Stream B
              └── Stream C
```

---

# 11. Learner Enrolment Module

This module establishes the relationship between:

```text
User
   ↓
Learner
   ↓
School
   ↓
Academic Year
   ↓
Class / Stream
```

The School Service owns this relationship.

The Learner Progress Service does not own school enrolment.

---

# 12. Curriculum Service

## 12.1 Service

```text
curriculum-service
```

## 12.2 Purpose

Owns the structure of educational knowledge.

It answers:

> What should be learned and how is that knowledge structured?

---

# 13. Curriculum Modules

```text
Curriculum Service
│
├── Curriculum Module
├── Subject Module
├── Topic Module
├── Subtopic Module
├── Concept Module
├── Learning Outcome Module
├── Prerequisite Module
└── Knowledge Relationship Module
```

---

# 14. Curriculum Module

Owns curriculum structures.

Example:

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

The curriculum structure should be capable of supporting different curricula and curriculum versions.

---

# 15. Concept Module

A concept represents a meaningful unit of knowledge.

For example:

```text
Subject: Biology

Topic: Cell Biology

Concept:
Cell Membrane
```

Concepts become particularly important because multiple resources and learning activities may relate to the same concept.

---

# 16. Knowledge Relationship Module

Defines relationships such as:

```text
Concept A
   │
   ├── prerequisite → Concept B
   ├── related-to → Concept C
   └── applied-in → Concept D
```

This information can later support:

* AI explanations;
* learning paths;
* recommendations;
* prerequisite detection;
* knowledge maps.

---

# 17. Library Service

## 17.1 Service

```text
library-service
```

## 17.2 Purpose

Owns educational resources and the learner's interaction with those resources.

---

# 18. Library Modules

```text
Library Service
│
├── Catalogue Module
├── Resource Module
├── Book Module
├── Edition Module
├── Author/Publisher Module
├── Resource Access Module
├── Reader Module
├── Reading Progress Module
├── Bookmark Module
├── Highlight Module
├── Annotation Module
└── Resource Search Module
```

---

# 19. Catalogue Module

Responsible for discovering educational resources.

Examples:

```text
Books
Textbooks
Teacher materials
Videos
Audio
Documents
Other approved resources
```

The catalogue should support metadata such as:

* title;
* description;
* subject;
* topic;
* author;
* publisher;
* edition;
* publication information;
* format;
* access status.

---

# 20. Resource Module

The platform should treat educational resources as a generic concept.

For example:

```text
Resource
│
├── Book
├── PDF
├── Video
├── Audio
├── Exercise
└── Other educational material
```

This prevents the platform from becoming permanently dependent on books alone.

---

# 21. Book Module

The Book Module manages book-specific information.

For example:

```text
Book
   ↓
Edition
   ↓
Digital Resource
```

This allows multiple editions of a book to exist without treating them as unrelated books.

---

# 22. Reader Module

The reader provides:

* page/chapter navigation;
* reading position;
* search;
* bookmarks;
* highlights;
* annotations;
* resource context.

The reader is a Library capability.

It should not become a separate microservice.

---

# 23. Reading Progress Module

The platform should record meaningful resource interaction.

Examples:

```text
Started reading
Reached chapter
Reached page
Completed resource
Returned to resource
```

However:

> Reading progress is not equivalent to learning mastery.

Reading information becomes one possible source of learning evidence.

---

# 24. Bookmark, Highlight and Annotation Modules

These modules support personal interaction with resources.

Example:

```text
Book
  ↓
Page 54
  ↓
Highlighted passage
  ↓
Learner note
```

These capabilities remain inside the Library Service because they are tightly coupled to resources.

---

# 25. Learning Service

## 25.1 Service

```text
learning-service
```

## 25.2 Purpose

Owns the learner's learning process.

It answers:

> What is the learner doing to learn?

---

# 26. Learning Modules

```text
Learning Service
│
├── Learning Activity Module
├── Learning Session Module
├── Learning Goal Module
├── Learning Plan Module
├── Practice Module
├── Exercise Module
├── Guided Learning Module
├── Revision Module
└── Learning Pathway Module
```

---

# 27. Learning Activity Module

Represents structured learning activities.

Examples:

```text
Read a chapter
Complete an exercise
Watch an approved lesson
Explain a concept
Attempt practice
Review mistakes
```

---

# 28. Learning Session Module

Represents an active learning period.

For example:

```text
Learner
   ↓
Biology
   ↓
Photosynthesis
   ↓
Learning Session
```

The session can provide context to the AI and progress systems.

---

# 29. Practice Module

Practice belongs inside Learning initially.

It manages:

* practice activities;
* attempts;
* responses;
* completion;
* practice feedback.

Practice should not automatically be treated as formal assessment.

---

# 30. Revision Module

Revision also remains inside Learning initially.

It supports:

* revision activities;
* review sessions;
* scheduled revision;
* repeated practice;
* retrieval activities.

Revision recommendations may originate from Learner Progress, while the actual revision activity is owned by Learning.

---

# 31. Learning Pathway Module

Can represent a structured sequence such as:

```text
Concept A
   ↓
Practice A
   ↓
Concept B
   ↓
Assessment
   ↓
Revision
```

This allows the platform to guide learners through connected learning rather than isolated content.

---

# 32. Assessment Service

## 32.1 Service

```text
assessment-service
```

## 32.2 Purpose

Owns formal assessment and demonstrated performance.

It answers:

> What has the learner demonstrated?

---

# 33. Assessment Modules

```text
Assessment Service
│
├── Question Module
├── Question Bank Module
├── Assessment Module
├── Quiz Module
├── Assignment Module
├── Past Paper Module
├── Submission Module
├── Marking Module
├── Rubric Module
├── Grade Module
└── Assessment Feedback Module
```

---

# 34. Question Module

Supports different question types.

Potential examples:

* multiple choice;
* true/false;
* short answer;
* structured response;
* essay;
* matching;
* other supported formats.

The exact supported types should be defined during detailed requirements refinement.

---

# 35. Question Bank Module

Organises questions by:

```text
Subject
Topic
Subtopic
Concept
Difficulty
Question type
Curriculum
```

This enables intelligent retrieval.

For example:

> Give me practice questions about linear equations.

The system can locate appropriate questions without requiring the learner to search manually through complete papers.

---

# 36. Past Paper Module

Past papers remain part of Assessment.

A past paper can contain:

```text
Past Paper
   ├── Question 1
   ├── Question 2
   ├── Question 3
   └── ...
```

Questions may additionally be mapped to:

```text
Curriculum
Subject
Topic
Concept
```

This enables topic-based practice.

---

# 37. Submission and Marking Modules

The Assessment Service owns:

```text
Assessment
    ↓
Submission
    ↓
Marking
    ↓
Result
```

The resulting evidence can be published to Kafka for Learner Progress.

---

# 38. Learner Progress Service

## 38.1 Service

```text
learner-progress-service
```

## 38.2 Purpose

Interprets evidence to understand learner development.

It answers:

> What does the available evidence suggest about the learner's current progress?

---

# 39. Learner Progress Modules

```text
Learner Progress Service
│
├── Learning Evidence Module
├── Concept Progress Module
├── Mastery Indicator Module
├── Learning Gap Module
├── Strength Module
├── Development Area Module
├── Progress History Module
├── Recommendation Module
└── Revision Intelligence Module
```

---

# 40. Learning Evidence Module

This is one of the most important modules.

It can receive evidence from:

* learning activities;
* practice;
* assessments;
* learner explanations;
* resource interaction;
* teacher observations;
* other approved learning signals.

The module should preserve the source of evidence.

Example:

```text
Evidence
├── Source: Assessment
├── Concept: Algebraic Equations
├── Result: ...
└── Timestamp: ...
```

---

# 41. Concept Progress Module

Tracks learner development against concepts.

Example:

```text
Concept
    ↓
Learner Evidence
    ↓
Current Progress Indicator
```

This enables the platform to reason about learning at concept level rather than only subject level.

---

# 42. Mastery Indicator Module

Mastery should be treated as an evidence-based indicator rather than an absolute permanent label.

For example:

```text
Mastery Indicator:
Developing
```

does not mean:

```text
Learner is permanently weak at this topic.
```

New evidence can change the indicator.

---

# 43. Learning Gap Module

A learning gap represents an area where available evidence suggests additional support is useful.

Example:

```text
Concept:
Fractions

Evidence:
- repeated practice errors
- assessment difficulty
- learner explanation missing key idea

Result:
Potential learning gap
```

The system should retain the evidence behind the gap.

---

# 44. Strength and Development Modules

Instead of permanent learner labels, the system maintains contextual patterns.

Example:

```text
Current strengths:
- Algebraic equations
- Data interpretation

Developing:
- Probability
- Geometry proofs
```

These can change over time.

---

# 45. Recommendation Module

Generates or stores recommended next actions.

Examples:

```text
Review concept
Attempt practice
Read another explanation
Ask AI for clarification
Try past-paper questions
Join teacher-created study group
```

Recommendations should be evidence-based.

---

# 46. Revision Intelligence Module

Uses learning evidence to determine when revision may be useful.

Conceptually:

```text
Evidence
   ↓
Concept Progress
   ↓
Revision Need
   ↓
Recommended Revision
```

The actual revision activity remains owned by Learning Service.

---

# 47. AI Service

## 47.1 Service

```text
ai-service
```

## 47.2 Technology

```text
Python
```

## 47.3 Purpose

Provides intelligent learning assistance.

---

# 48. AI Modules

```text
AI Service
│
├── Conversation Module
├── Explanation Module
├── Context Module
├── Retrieval Module
├── Grounding Module
├── Learning Assistance Module
├── Practice Generation Module
├── Learner Explanation Analysis Module
└── Recommendation Assistance Module
```

---

# 49. Conversation Module

Manages learner-AI interactions.

Examples:

```text
"Explain this."
"Give me an example."
"I don't understand this."
"Ask me questions."
"Don't give me the answer."
```

---

# 50. Context Module

The AI should understand relevant context.

Context may include:

```text
Current book
Current chapter
Current passage
Current concept
Current learning activity
Current question
Relevant learner context
```

The AI should not receive unnecessary personal data.

---

# 51. Retrieval Module

Retrieves relevant educational information from approved sources.

Example:

```text
Learner Question
       ↓
Retrieve relevant textbook content
       ↓
Retrieve curriculum context
       ↓
Retrieve approved supporting content
       ↓
AI explanation
```

---

# 52. Grounding Module

The grounding module helps ensure that generated responses are based on retrieved educational material where grounding is required.

The system should be able to provide source references where appropriate.

---

# 53. Learner Explanation Analysis

The learner may be asked:

> "Explain photosynthesis in your own words."

The learner's response can be analysed.

The AI may identify:

* ideas correctly understood;
* important missing concepts;
* misconceptions;
* areas requiring clarification.

However, this analysis becomes evidence rather than an unquestionable truth.

---

# 54. Practice Generation Module

AI may generate practice questions.

Generated questions should be distinguishable from authoritative questions.

For example:

```text
Official Question
```

versus:

```text
AI-Generated Practice
```

The system should not make generated material appear to be official curriculum or examination content.

---

# 55. Notification Service

## 55.1 Service

```text
notification-service
```

## 55.2 Modules

```text
Notification Service
│
├── Notification Module
├── Preference Module
├── Template Module
└── Delivery Module
```

Responsibilities include:

* creating notifications;
* user notification preferences;
* notification templates;
* delivery.

---

# 56. Analytics Service

## 56.1 Service

```text
analytics-service
```

## 56.2 Modules

```text
Analytics Service
│
├── Learner Analytics
├── Class Analytics
├── School Analytics
├── Assessment Analytics
├── Learning Analytics
├── Resource Analytics
└── Reporting Module
```

Analytics consumes data from authoritative services.

It does not replace them.

---

# 57. Audit Service

## 57.1 Service

```text
audit-service
```

## 57.2 Modules

```text
Audit Service
│
├── Audit Event Module
├── Audit Record Module
└── Audit Query Module
```

It records significant actions such as:

* role changes;
* content approval;
* publication;
* administrative changes;
* important record changes.

---

# 58. Service-to-Service Event Ownership

Events should be published by the service that owns the underlying business event.

Example:

```text
Assessment Service
       │
       │ owns assessment completion
       ▼
AssessmentCompleted
       │
       ▼
Kafka
```

The Learner Progress Service consumes the event.

It does not create the official assessment result.

---

# 59. Core Event Flow

A simplified learning flow is:

```text
Library
   │
   └── ResourceAccessed
             ↓
           Kafka
             ↓
      Learner Progress

Learning
   │
   └── PracticeAttempted
             ↓
           Kafka
             ↓
      Learner Progress

Assessment
   │
   └── AssessmentCompleted
             ↓
           Kafka
             ↓
      Learner Progress
```

The Progress Service combines evidence.

---

# 60. Event Consumers

A single event may have multiple consumers.

For example:

```text
AssessmentCompleted
       │
       ├── Learner Progress
       ├── Analytics
       ├── Notification
       └── Audit
```

This is one of the major benefits of the event-driven architecture.

The Assessment Service does not need to know all downstream consumers.

---

# 61. Example: Learner Completes an Assessment

```text
1. Learner opens assessment
          ↓
2. Assessment Service provides assessment
          ↓
3. Learner submits answers
          ↓
4. Assessment Service records submission
          ↓
5. Assessment is marked
          ↓
6. AssessmentCompleted event
          ↓
7. Kafka
          ↓
8. Progress consumes evidence
          ↓
9. Analytics consumes result
          ↓
10. Notification may notify learner
```

This creates a decoupled flow.

---

# 62. Example: Learner Reads a Book

```text
Learner
   ↓
Next.js
   ↓
API Gateway
   ↓
Library Service
   ↓
Reader
   ↓
Reading activity recorded
   ↓
Relevant event
   ↓
Kafka
   ↓
Progress / Analytics consumers
```

Again:

> Reading is evidence, not mastery.

---

# 63. Example: AI Learning Session

```text
Learner
   ↓
Next.js
   ↓
API Gateway
   ↓
AI Service
   │
   ├── Context
   ├── Retrieval
   ├── Grounding
   └── Generation
   │
   ▼
Response
   ↓
Learner
```

Where information from other domains is needed, the AI architecture should use approved integration mechanisms and locally available projections/context rather than directly querying another service's database.

---

# 64. Service Dependency Model

The target dependency direction should remain controlled.

```text
Authentication
      │
      ▼
API Gateway
      │
      ├── School
      ├── Curriculum
      ├── Library
      ├── Learning
      ├── Assessment
      └── Progress

Kafka
      │
      ├── Progress
      ├── AI
      ├── Analytics
      ├── Notification
      └── Audit
```

Services should avoid forming circular synchronous dependencies.

---

# 65. What Each Service Must NOT Own

## Authentication Service must not own:

* learner progress;
* assessment results;
* books;
* curriculum.

## School Service must not own:

* learner mastery;
* book metadata;
* assessment results.

## Curriculum Service must not own:

* learner progress;
* resource reading history.

## Library Service must not own:

* official assessment results;
* learner mastery.

## Learning Service must not own:

* official assessment grades.

## Assessment Service must not own:

* learner mastery interpretation.

## Learner Progress Service must not own:

* official assessment records;
* curriculum definitions;
* book metadata.

## AI Service must not own:

* authoritative business records.

## Analytics Service must not own:

* source-of-truth business records.

---

# 66. Capability-to-Service Mapping

| Capability            | Owning Service   |
| --------------------- | ---------------- |
| User authentication   | Authentication   |
| Roles                 | Authentication   |
| Permissions           | Authentication   |
| Schools               | School           |
| Classes               | School           |
| Learner enrolment     | School           |
| Curriculum            | Curriculum       |
| Subjects              | Curriculum       |
| Topics                | Curriculum       |
| Concepts              | Curriculum       |
| Learning outcomes     | Curriculum       |
| Books                 | Library          |
| Resources             | Library          |
| Digital reader        | Library          |
| Reading history       | Library          |
| Bookmarks             | Library          |
| Highlights            | Library          |
| Resource annotations  | Library          |
| Learning activities   | Learning         |
| Learning sessions     | Learning         |
| Practice              | Learning         |
| Exercises             | Learning         |
| Revision activities   | Learning         |
| Questions             | Assessment       |
| Question bank         | Assessment       |
| Assessments           | Assessment       |
| Past papers           | Assessment       |
| Submissions           | Assessment       |
| Marking               | Assessment       |
| Grades                | Assessment       |
| Learning evidence     | Learner Progress |
| Concept progress      | Learner Progress |
| Mastery indicators    | Learner Progress |
| Learning gaps         | Learner Progress |
| Recommendations       | Learner Progress |
| AI explanations       | AI               |
| AI tutoring           | AI               |
| AI-generated practice | AI               |
| Notifications         | Notification     |
| Analytics             | Analytics        |
| Audit                 | Audit            |

---

# 67. Important Ownership Distinctions

## Resource vs Knowledge

```text
Knowledge
   ↓
Concept

Resource
   ↓
One way of learning that concept
```

One concept may have many resources.

---

## Learning vs Assessment

```text
Learning
   ↓
What the learner does to learn

Assessment
   ↓
What the learner demonstrates
```

---

## Evidence vs Progress

```text
Evidence
   ↓
What happened

Progress
   ↓
What the evidence suggests
```

---

## AI vs Authoritative Data

```text
Authoritative service
   ↓
Official record

AI
   ↓
Assistance / interpretation
```

---

# 68. Database Schema Ownership

The initial schema model is:

```text
education_platform_db
│
├── identity_schema
│
├── school_schema
│
├── curriculum_schema
│
├── library_schema
│
├── learning_schema
│
├── assessment_schema
│
├── learner_progress_schema
│
├── notification_schema
│
├── analytics_schema
│
└── audit_schema
```

The AI Service may require AI-specific persistence depending on the final implementation, but it must not become the authoritative owner of the underlying educational records.

---

# 69. Cross-Service Identifiers

Entities should have stable identifiers that can be referenced in events.

For example:

```text
userId
schoolId
learnerId
curriculumId
subjectId
topicId
conceptId
resourceId
learningActivityId
assessmentId
submissionId
```

A service may store a reference identifier from another service without directly owning the referenced entity.

For example:

```text
Assessment Service
   │
   └── conceptId
```

does not mean Assessment Service owns the concept.

The Curriculum Service remains authoritative.

---

# 70. Local Projections

When a service frequently needs information owned elsewhere, it may maintain a local projection.

Example:

```text
Curriculum Service
       │
       ▼
ConceptUpdated
       │
       ▼
Kafka
       │
       ▼
Assessment Service
       │
       ▼
Local concept projection
```

This allows Assessment to classify questions without querying the Curriculum database directly.

---

# 71. Projection Rules

A projection:

* is derived;
* can be rebuilt from events where feasible;
* does not become the authoritative source;
* should contain only the information needed by the consuming service.

This prevents duplication from becoming uncontrolled.

---

# 72. API Boundary

External APIs should be exposed through the API Gateway.

Conceptual API structure:

```text
/api/v1/auth/**
/api/v1/users/**
/api/v1/schools/**
/api/v1/curriculum/**
/api/v1/library/**
/api/v1/learning/**
/api/v1/assessments/**
/api/v1/progress/**
/api/v1/ai/**
/api/v1/notifications/**
/api/v1/analytics/**
```

The exact API contracts are outside this document and belong to the API design phase.

---

# 73. Transaction Boundaries

A transaction belongs to one service's authoritative data.

For example:

```text
Assessment Service
   ├── save submission
   ├── mark assessment
   └── save result
```

can be one local transaction.

After successful persistence:

```text
AssessmentCompleted
```

can be published.

The platform should not attempt to create one distributed database transaction across all services.

---

# 74. Failure Handling

If a consumer fails to process an event:

```text
Kafka
   ↓
Consumer
   ↓
Processing failure
```

the architecture should support:

* retry;
* controlled reprocessing;
* dead-letter handling where required;
* observability;
* idempotent processing.

The exact implementation is part of infrastructure design.

---

# 75. Idempotency

Event consumers should assume duplicate delivery may occur.

For example:

```text
AssessmentCompleted
AssessmentCompleted
```

should not result in two identical progress records being incorrectly created.

Consumers should use appropriate event identifiers or business keys to detect already-processed events.

---

# 76. AI Data Flow

The preferred AI architecture is:

```text
Educational Sources
        │
        ▼
Content Processing
        │
        ▼
Retrieval Index
        │
        ▼
AI Service
        │
        ├── Learner context
        ├── Curriculum context
        └── Current learning context
        │
        ▼
Grounded Generation
        │
        ▼
Learner Response
```

The exact AI model, embedding model, retrieval engine and infrastructure remain implementation decisions.

---

# 77. AI Response Classification

The platform should distinguish at least conceptually between:

### Authoritative content

Material approved by the platform or appropriate educational authority.

### AI-generated explanation

Generated assistance based on available context.

### AI-generated practice

Questions generated for practice.

### Teacher-created content

Material created by teachers.

This distinction is important for trust.

---

# 78. Content Lifecycle

Content-owning services should support lifecycle states such as:

```text
Draft
  ↓
Review
  ↓
Approved
  ↓
Published
  ↓
Updated
  ↓
Archived
```

Only appropriate content should become visible as authoritative educational material.

---

# 79. Teacher-Created Content

Teachers may eventually create:

* learning activities;
* questions;
* assignments;
* explanations;
* study groups;
* revision activities.

Ownership remains with the appropriate domain.

For example:

```text
Teacher creates assignment
        ↓
Assessment Service
```

not:

```text
Teacher creates assignment
        ↓
Teacher Service
```

unless a future teacher-specific domain actually requires it.

---

# 80. Parent Capabilities

Parent functionality is not required to become a separate core service.

If introduced, it can initially consume appropriate progress/reporting information through existing services.

For example:

```text
Parent
  ↓
Next.js
  ↓
API Gateway
  ↓
Progress / Analytics
```

The platform should carefully control what information parents can access.

---

# 81. Future Extensibility

The architecture should allow future domains to integrate without restructuring the entire system.

Potential future capabilities include:

* Virtual Laboratory;
* additional learning modalities;
* richer collaboration;
* advanced educational analytics;
* expanded content providers;
* additional assessment systems.

New functionality should first be analysed as a domain/capability before automatically becoming a service.

---

# 82. Service Creation Decision Rule

A new microservice should be created only when one or more of the following is true:

1. It represents a meaningful business boundary.
2. It has independent ownership.
3. It has materially different scaling requirements.
4. It requires independent deployment.
5. It has substantially different data ownership.
6. It has sufficiently different reliability or security requirements.
7. Keeping it inside another service would create unacceptable coupling.

A capability should remain a module when:

* it is tightly related to an existing domain;
* it shares the same lifecycle;
* it shares the same data ownership;
* splitting it would add more communication complexity than value.

---

# 83. Example of Correct Cohesion

### Library

```text
Library
├── Catalogue
├── Books
├── Resources
├── Reader
├── Reading Progress
├── Bookmarks
├── Highlights
└── Annotations
```

### Learning

```text
Learning
├── Activities
├── Sessions
├── Practice
├── Exercises
├── Goals
├── Plans
└── Revision
```

### Assessment

```text
Assessment
├── Questions
├── Question Bank
├── Assessments
├── Assignments
├── Past Papers
├── Submissions
├── Marking
└── Grades
```

### Learner Progress

```text
Progress
├── Evidence
├── Concept Progress
├── Mastery
├── Gaps
├── Strengths
├── Recommendations
└── Revision Intelligence
```

This is the intended level of cohesion.

---

# 84. End-to-End Example

Consider:

> A learner reads a Biology chapter, struggles with a concept, asks AI for help, practises questions, takes an assessment, and receives a revision recommendation.

The architecture becomes:

```text
                    Learner
                       │
                       ▼
                    Next.js
                       │
                       ▼
                  API Gateway
                       │
          ┌────────────┼────────────┐
          │            │            │
          ▼            ▼            ▼
       Library      Learning       AI
          │            │            │
          │            │            │
          │            │       Retrieval/
          │            │       Grounding
          │            │            │
          └────────────┴────────────┘
                       │
                    Practice
                       │
                       ▼
                  Assessment
                       │
                       ▼
                AssessmentCompleted
                       │
                       ▼
                     Kafka
                       │
                       ▼
              Learner Progress
                       │
                       ▼
             Revision Recommendation
                       │
                       ▼
                  Learning
```

This is the core technical expression of the learner-centred model.

---

# 85. Final Service Architecture

The platform therefore consists conceptually of:

```text
INFRASTRUCTURE
────────────────────────────────────
api-gateway
discovery-service
authentication-service


CORE EDUCATION
────────────────────────────────────
school-service
curriculum-service
library-service
learning-service
assessment-service
learner-progress-service


INTELLIGENCE & SUPPORT
────────────────────────────────────
ai-service
notification-service
analytics-service
audit-service
```

---

# 86. Final Architectural Rule

The most important rule of this document is:

> **Capabilities should be grouped according to business ownership and cohesion, not merely because they have different names.**

Therefore:

```text
Capability
    ↓
Determine business owner
    ↓
Determine whether it belongs inside an existing domain
    ↓
Only create a separate service when justified
```

This prevents architectural fragmentation.

---

# 87. Relationship to the Previous Documents

The document sequence now forms:

```text
1. Problem Statement
        ↓
Why the platform is needed

2. BRD
        ↓
What education stakeholders need

3. SRS
        ↓
What the software must do

4. Domain & Business Capability Design
        ↓
What major business areas exist

5. System Architecture
        ↓
How the technical system is structured

6. Detailed Service & Module Design
        ↓
What each service and module actually owns
```

The next stage is no longer about deciding the overall architecture.

The major boundaries have now been established.

The next design work should become increasingly concrete.

---

# 88. Boundary of This Document

This document does **not yet define**:

* complete database tables;
* entity relationships;
* complete API request/response contracts;
* complete Kafka event schemas;
* exact frontend pages;
* exact UI components;
* exact AI model;
* exact vector/retrieval implementation;
* deployment manifests;
* CI/CD pipelines;
* detailed infrastructure configuration.

Those should be defined in the next detailed design documents.

---

# 89. Final Design Principle

The entire architecture can be reduced to this:

```text
                 LEARNER
                    │
                    ▼
              LEARNING PLATFORM
                    │
       ┌────────────┼────────────┐
       ▼            ▼            ▼
   KNOWLEDGE     RESOURCES    LEARNING
       │            │            │
       └────────────┼────────────┘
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
             NEXT ACTION
                    │
                    └──────────────► LEARNING
```

The services exist to support this cycle, not to become the purpose of the platform itself.

**The learner journey remains the centre of the architecture.**
