# SYSTEM ARCHITECTURE DOCUMENT

## Learner-Centred Digital Education and Knowledge Platform

**Document:** System Architecture Document  
**Version:** 2.0  
**Status:** Architecture Baseline  
**Architecture Style:** Domain-oriented, event-driven microservices architecture  
**Primary Backend Technology:** Java / Spring Boot  
**AI Technology:** Python  
**Frontend Technology:** Next.js  
**Primary Database:** PostgreSQL  
**Messaging:** Apache Kafka  
**Service Discovery:** Eureka  
**API Entry Point:** API Gateway  
**Primary Architectural Principle:** Learner-centred rather than institution-centred  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Introduction

## 1.1 Purpose

This document defines the technical architecture for the Learner-Centred Digital Education and Knowledge Platform.

The architecture translates the business domains and capabilities defined in the:

- Comprehensive Problem Statement;
- Business Requirements Document;
- Software Requirements Specification;
- Domain & Business Capability Design Document;

into a technical system capable of supporting:

- individual learners;
- independent learning;
- schools;
- coaching centres;
- tutors and coaches;
- study groups;
- curriculum and knowledge structures;
- digital educational resources;
- digital reading;
- learning activities;
- practice;
- assessment;
- learning evidence;
- learner progress;
- revision;
- personalisation;
- AI-assisted learning;
- subscriptions and feature entitlements;
- notifications;
- analytics;
- governance;
- auditability;
- future practical learning through the Virtual Laboratory.

The architecture is designed around the principle:

> **The learner persists while learning contexts change.**

A learner may study:

```text
Independently
      +
At School
      +
With a Tutor
      +
Through Holiday Coaching
      +
Inside a Study Group
```

without requiring separate learner identities.

---

# 2. Architectural Vision

The platform should provide a continuous learner journey:

```text
                      LEARNER
                         │
                         ▼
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
                  DEMONSTRATION
                  / ASSESSMENT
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

Practical learning will later extend this cycle:

```text
LEARNING
   │
   ├── Practice
   ├── Assessment
   └── Virtual Experiment
             │
             ▼
       Practical Evidence
             │
             ▼
       Learner Progress
```

The architecture must allow information from multiple domains to contribute to the learner's journey without destroying domain ownership.

For example:

- Authentication owns platform identity.
- Learner Service owns learner profile.
- Organisation Service owns educational organisations and memberships.
- Curriculum owns educational knowledge structure.
- Library owns resources.
- Learning owns learning activities.
- Assessment owns formal assessment.
- Laboratory owns experiment and simulation truth.
- Learner Progress interprets evidence.
- AI assists learning.
- Analytics derives analytical views.
- Subscription/Entitlement controls commercial capability access.

No single service owns the complete learner journey.

---

# 3. Fundamental Learner Architecture

The platform must not be architected as:

```text
School
  ↓
Class
  ↓
Learner
```

That model assumes a learner only exists through an institution.

Instead:

```text
                     Platform User
                          │
                          ▼
                       Learner
                          │
       ┌──────────────────┼──────────────────┐
       │                  │                  │
 Organisation         Coaching          Independent
 Membership          Relationship         Learning
       │                  │                  │
       └──────────────────┼──────────────────┘
                          ▼
                    Learning Context
```

A school is therefore an important learning context, but not the root identity of the learner.

---

# 4. Architectural Principles

## 4.1 Learner-Centred Architecture

Technical decisions should support the learner's educational journey rather than mirror one institution's organisational structure.

The platform should be able to answer:

- What is this learner currently learning?
- In what context are they learning?
- Which resources are relevant?
- What have they practised?
- What have they demonstrated?
- Where are they struggling?
- What assistance is available?
- What should they revise?
- What should they do next?

---

## 4.2 Learner Identity Is Independent From Organisation Membership

A learner account may exist without:

- school membership;
- tutoring relationship;
- coaching-centre membership.

Organisations create relationships with learners rather than owning their platform identity.

---

## 4.3 Domain Ownership

Each major business concept has one authoritative owner.

Example:

```text
Learner Service
      │
      └── learner profile

Organisation Service
      │
      └── organisation membership

Curriculum module in Knowledge Service
      │
      └── curriculum / concepts

Library module in Knowledge Service
      │
      └── educational resources

Learning Service
      │
      └── learning activities / practice

Assessment module in Learning Service
      │
      └── assessments / submissions

Laboratory Service
      │
      └── experiments / simulations

Learner Progress Service
      │
      └── evidence interpretation
```

---

## 4.4 No Cross-Schema Database Access

The initial architecture uses one PostgreSQL database with separate schemas owned by services.

Conceptually:

```text
education_platform_db
│
├── identity_schema
├── learner_schema
├── organisation_schema
├── knowledge_schema
├── learning_schema
├── learner_progress_schema
├── subscription_schema
├── notification_schema
├── analytics_schema
├── audit_schema
└── laboratory_schema        # when Laboratory is implemented
```

A service may access only its own schema.

This is prohibited:

```text
learning-service
       │
       X
       │
       └── SELECT ...
           FROM knowledge_schema.resource
```

Cross-domain information must use approved integration mechanisms.

---

## 4.5 No Cross-Service Database Foreign Keys

A service may store an external stable identifier.

For example:

```text
learning_activity
    learner_id
    concept_id
    organisation_id
```

but these identifiers do not create database-level foreign keys into another service's schema.

---

## 4.6 Event-Driven Backend Communication

Backend business services communicate through Kafka.

Baseline:

```text
Service A
   │
   ▼
Kafka
   │
   ▼
Service B
```

Backend REST coupling between business services is not part of the established architecture.

---

## 4.7 Frontend Communication

The browser communicates through the API Gateway:

```text
Next.js
   │
   ▼
API Gateway
   │
   ▼
Backend Service
```

The frontend must not depend on internal service addresses.

---

## 4.8 Cohesive Services

Not every capability becomes a microservice.

For example:

```text
Library module in Knowledge Service
├── Catalogue
├── Resources
├── Reader
├── Bookmarks
├── Highlights
├── Annotations
└── Reading History
```

not:

```text
bookmark-service
highlight-service
reader-service
reading-history-service
```

unless future operational requirements genuinely justify extraction.

---

## 4.9 AI Is Non-Authoritative

AI assists.

It does not own:

- curriculum;
- books;
- official assessments;
- learner identity;
- learner mastery;
- scientific simulation results.

---

## 4.10 Commercial Access Is Separate From Educational Authority

A subscription determines whether a capability may be accessed commercially.

It does not determine ownership of educational records.

For example:

```text
Subscription
    ↓
VIRTUAL_LAB entitlement
```

does not mean Subscription owns experiment data.

Laboratory still owns experiment data.

---

# 5. Architectural Style

The platform combines:

### Microservices architecture

Major independently owned business domains may become separate services.

### Modular service architecture

Related capabilities remain modules within a service.

### Event-driven architecture

Kafka provides backend asynchronous integration.

### API Gateway architecture

External clients access backend capabilities through one controlled API entry layer.

### Domain-oriented architecture

Service boundaries follow business ownership.

### Schema-per-service data architecture

Each service owns its PostgreSQL schema.

### Progressive architecture

The complete ecosystem is designed now, while implementation is performed in phases.

---

# 6. High-Level Target Architecture

```text
┌────────────────────────────────────────────────────────────┐
│                           USERS                            │
│                                                            │
│ Learners • Teachers • Tutors • Coaches • Parents • Admins │
└────────────────────────────┬───────────────────────────────┘
                             │
                             ▼
                 ┌──────────────────────┐
                 │       Next.js        │
                 │     Web Platform     │
                 └──────────┬───────────┘
                            │
                            ▼
                 ┌──────────────────────┐
                 │     API Gateway      │
                 └──────────┬───────────┘
                            │
       ┌────────────────────┼────────────────────────────┐
       │                    │                            │
       ▼                    ▼                            ▼
 Authentication        Learner Service           Organisation Service
       │                    │                            │
       └────────────────────┼────────────────────────────┘
                            │
        ┌───────────────────┼─────────────────────────┐
        ▼                   ▼                         ▼
   Curriculum           Library                   Learning
    Service             Service                    Service
        │                   │                         │
        └───────────────────┼─────────────────────────┘
                            │
                ┌───────────┴───────────┐
                ▼                       ▼
          Assessment             Laboratory Service
            Service                Future Phase
                │                       │
                └───────────┬───────────┘
                            ▼
                  Learner Progress
                       Service
                            │
                            ▼
                     Apache Kafka
                            │
        ┌───────────────────┼─────────────────────┐
        ▼                   ▼                     ▼
    AI Service        Notification            Analytics
     Python             Service                Service
                            │
                            ▼
                       Audit Service

              Subscription / Entitlement
                       Service/Module
```

All service relationships shown here represent logical participation, not direct SQL access.

---

# 7. Major Architectural Layers

## 7.1 Presentation Layer

Technology:

```text
Next.js
```

Responsibilities include:

- learner experience;
- independent-learning experience;
- teacher interface;
- tutor/coach interface;
- school/organisation administration;
- digital reader;
- learning activities;
- practice;
- assessments;
- progress dashboards;
- AI assistant;
- study groups;
- subscriptions;
- future laboratory interface;
- responsive/mobile-friendly experience.

---

## 7.2 API Access Layer

Technology:

```text
API Gateway
```

Responsibilities include:

- controlled external entry point;
- routing;
- authentication integration;
- request filtering;
- correlation IDs;
- rate limiting;
- API versioning;
- service discovery;
- common security concerns.

The gateway must not contain core business logic.

---

## 7.3 Business Service Layer

Implemented primarily using:

```text
Java
Spring Boot
```

Responsibilities are distributed by business domain.

---

## 7.4 AI Layer

Implemented using:

```text
Python
```

Responsible for:

- RAG;
- explanations;
- tutoring;
- hints;
- contextual reasoning;
- learner explanation analysis;
- AI-generated practice assistance.

---

## 7.5 Event Integration Layer

Technology:

```text
Apache Kafka
```

Used for meaningful backend business events and distributed projections.

---

## 7.6 Persistence Layer

Technology:

```text
PostgreSQL
```

Initial deployment:

```text
one physical database
+
schema per service
```

---

## 7.7 Asset Storage Layer

Large educational assets should use object/file storage.

Examples:

- PDF;
- EPUB;
- images;
- audio;
- video;
- 3D laboratory models;
- simulation assets;
- downloadable packages.

PostgreSQL stores metadata and object references.

---

# 8. Infrastructure Services

## 8.1 API Gateway

Service:

```text
api-gateway
```

Potential route groups:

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
/api/v1/subscriptions/**
/api/v1/notifications/**
/api/v1/analytics/**
/api/v1/laboratory/**      # future
```

---

# 9. Discovery Service

Service:

```text
discovery-service
```

Technology:

```text
Eureka
```

Responsibilities:

- registration;
- discovery;
- service availability;
- reducing hard-coded service locations.

It owns no educational business data.

---

# 10. Authentication Service

Service:

```text
authentication-service
```

Responsibilities:

- user accounts;
- credentials;
- authentication;
- RBAC;
- roles;
- permissions;
- account lifecycle;
- authentication sessions/tokens.

It answers:

> Who is this user and what operations may they perform?

It does **not** answer:

> What educational relationships does this learner have?

That belongs outside Authentication.

---

# 11. Learner Service

Service:

```text
learner-service
```

## 11.1 Purpose

Represents the learner as an educational participant independent of organisations.

It answers:

> Who is learning?

---

## 11.2 Owns

- learner profile;
- learner status;
- learner-level educational settings;
- learner preferences where appropriate;
- personal learner metadata;
- stable learner identifier.

---

## 11.3 Does Not Own

- authentication credentials;
- school enrolment;
- tutor relationship;
- learning activities;
- assessment results;
- learner mastery;
- subscriptions.

---

## 11.4 Why Learner Service Is Justified

The learner is now one of the primary persistent entities of the entire platform.

A learner can exist:

```text
without a school
without a tutor
without a coaching centre
```

and can later establish multiple educational relationships.

This creates a genuine domain boundary rather than a feature-only microservice.

---

# 12. Organisation Service

Service:

```text
organisation-service
```

This replaces the previous architecture's assumption that the corresponding service is only a `school-service`.

---

## 12.1 Purpose

Owns educational organisations and organisational learning relationships.

It answers:

> In which organised educational contexts is this learner or educator participating?

---

## 12.2 Organisation Types

May include:

```text
SCHOOL
COACHING_CENTRE
ACADEMY
EDUCATIONAL_PROGRAMME
```

Additional organisation types may be introduced later.

---

## 12.3 Capabilities

The Organisation Service may contain cohesive modules:

```text
Organisation Service
│
├── Organisation Module
├── Membership Module
├── School Structure Module
├── Academic Year Module
├── Class Module
├── Stream Module
├── Programme/Cohort Module
├── Subject Offering Module
├── Educator Assignment Module
└── Coaching Relationship Module
```

This avoids creating separate services for schools, coaching centres and tutor relationships prematurely.

---

# 13. School Capability Inside Organisation Service

Schools remain fully supported.

School-specific modules may own:

- academic years;
- classes;
- streams;
- departments;
- subject offerings;
- teacher assignments;
- learner enrolments.

Conceptually:

```text
Organisation
     │
     └── type = SCHOOL
               │
               ├── Academic Year
               ├── Class
               ├── Stream
               └── Subject Offering
```

---

# 14. Coaching Capability

A tutor or coach relationship may be represented as:

```text
Learner
   │
   └── Coaching Relationship
             │
             ├── Coach
             ├── Subject
             ├── Scope
             ├── Start
             ├── End
             └── Status
```

A tutor is therefore not required to create a fake school.

---

# 15. Organisation Membership

A learner may hold several memberships simultaneously.

```text
Learner
│
├── School A
├── Holiday Coaching Centre
└── Science Programme
```

Organisation Service owns those relationships.

It does not own the learner's platform identity.

---

# 16. Curriculum module in Knowledge Service

Service:

```text
knowledge-service / curriculum module
```

Owns:

- curriculum framework;
- education levels;
- subjects;
- topics;
- subtopics;
- concepts;
- learning outcomes;
- prerequisites;
- relationships between concepts.

It answers:

> What knowledge exists and how is it organised?

It does not determine whether an individual learner understands that knowledge.

---

# 17. Curriculum Flexibility

The architecture must not require one rigid hierarchy.

It may support:

```text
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

but must allow different educational frameworks to use different structures.

---

# 18. Library module in Knowledge Service

Service:

```text
knowledge-service / library module
```

Owns educational resources and direct resource interaction.

Modules may include:

```text
Library module in Knowledge Service
│
├── Catalogue
├── Resource
├── Book / Edition
├── Author / Publisher
├── Rights & Access Metadata
├── Reader
├── Bookmark
├── Highlight
├── Annotation
└── Reading History
```

---

# 19. Resource vs Knowledge

The architecture distinguishes:

```text
Knowledge
```

from:

```text
Resource
```

A concept may have many resources.

```text
Concept
│
├── Textbook chapter
├── Video
├── Diagram
├── Teacher notes
├── Audio
└── Reference article
```

Curriculum owns the concept.

Library owns the resources.

---

# 20. Learning Service

Service:

```text
learning-service
```

Owns active learning processes.

Modules may include:

```text
Learning Service
│
├── Learning Activity
├── Learning Session
├── Learning Goal
├── Learning Plan
├── Practice
├── Exercise
├── Guided Learning
├── Revision
├── Learning Pathway
└── Study Group Learning
```

---

# 21. Independent Learning

Learning Service must support activities with no institutional context.

For example:

```text
Learner
   ↓
Personal Goal
   ↓
Mathematics
   ↓
Algebra
   ↓
Learning Activity
```

`organisation_id` must therefore be optional where business rules permit.

---

# 22. Organisation-Based Learning

The same service supports organisation-linked activities:

```text
School
  ↓
Teacher
  ↓
Assignment
  ↓
Learner
```

or:

```text
Coach
  ↓
Assigned Practice
  ↓
Learner
```

The context changes.

The learning domain remains the same.

---

# 23. Study Groups

Study-group learning belongs initially within Learning.

A Study Group may reference:

- participants;
- facilitator;
- organisation context where applicable;
- concept;
- learning activities.

There is no initial need for a separate `study-group-service`.

---

# 24. Assessment module in Learning Service

Service:

```text
learning-service / assessment module
```

Owns:

- question bank;
- questions;
- quizzes;
- assignments;
- tests;
- past papers;
- assessments;
- submissions;
- marking;
- rubrics;
- grades;
- assessment feedback.

---

# 25. Assessment Context

Assessment may originate from:

```text
Independent Learning
School
Tutor
Coaching Centre
Learning Programme
Virtual Laboratory
```

Assessment remains the authority for formal assessment records regardless of origin.

---

# 26. Learning vs Assessment

Learning asks:

> What is the learner doing to learn?

Assessment asks:

> What has the learner demonstrated?

This separation remains fundamental.

---

# 27. Learner Progress Service

Service:

```text
learner-progress-service
```

Owns interpretation of learning evidence.

Modules may include:

```text
Learner Progress
│
├── Evidence
├── Concept Progress
├── Mastery Indicator
├── Learning Gap
├── Contextual Strength
├── Development Area
├── Recommendation
└── Revision Intelligence
```

---

# 28. Evidence Architecture

Evidence can originate from multiple domains:

```text
Library Interaction ─────────┐
Practice ────────────────────┤
Assessment ──────────────────┤
Learner Explanation ─────────┤
Teacher Observation ─────────┤
Tutor Feedback ──────────────┼──► Learner Progress
Revision ────────────────────┤
Laboratory Experiment ───────┘
```

The architecture therefore preserves:

```text
Activity
   ≠
Completion
   ≠
Evidence
   ≠
Mastery
```

---

# 29. Contextual Progress

Progress should not permanently classify learners.

Instead:

```text
Concept: Linear Equations

Recent evidence:
- practice completed
- assessment result
- learner explanation
- revision

Current interpretation:
Developing / Strong evidence / Requires support
```

The state may change when new evidence arrives.

---

# 30. AI Service

Service:

```text
ai-service
```

Technology:

```text
Python
```

Responsibilities may include:

- contextual explanation;
- simplified explanation;
- examples;
- hints;
- guided reasoning;
- tutoring;
- RAG;
- generated practice;
- learner explanation analysis;
- experiment explanation;
- recommendation assistance.

---

# 31. AI Grounding Architecture

Conceptually:

```text
Learner Question
      │
      ▼
AI Service
      │
      ▼
Context Assembly
      │
      ├── Learner context
      ├── Current resource
      ├── Current concept
      ├── Current activity
      ├── Relevant evidence
      └── Experiment state if applicable
      │
      ▼
Approved Retrieval Sources
      │
      ▼
Grounded Model Response
```

AI receives controlled context.

It does not directly query another service's database schema.

---

# 32. AI and Real-Time Requests

Backend service-to-service business integration remains Kafka-based.

The learner-facing AI capability may be exposed synchronously through:

```text
Next.js
  ↓
API Gateway
  ↓
AI Service
```

where immediate interaction is required.

The AI service should obtain required domain context through:

- permitted event-fed projections;
- controlled context supplied by the frontend/API request where trustworthy;
- platform-approved integration patterns defined in the API & Integration Design.

It must not create hidden direct database coupling.

---

# 33. Subscription & Entitlement Capability

Commercial access needs an architectural owner.

Recommended target boundary:

```text
subscription-service
```

or, during an early implementation phase:

```text
subscription/entitlement module
```

inside an appropriate platform service.

The capability owns:

- plans;
- subscriptions;
- entitlements;
- entitlement lifecycle.

---

# 34. Why Subscription May Begin as a Module

Billing and monetisation requirements may evolve significantly during product validation.

Therefore it is acceptable to begin with a cohesive entitlement module rather than prematurely creating a large billing microservice.

However, the domain boundary should already be explicit.

---

# 35. Permission vs Entitlement

Access may require both.

Example:

```text
User Permission
LABORATORY:START
        +
Feature Entitlement
VIRTUAL_LAB
        ↓
Allowed
```

Permission answers:

> Is this user authorised?

Entitlement answers:

> Does this customer have access to this product capability?

---

# 36. Notification Service

Service:

```text
notification-service
```

Owns:

- notification;
- delivery state;
- user notification preference where appropriate;
- delivery attempts.

It consumes domain events.

Example:

```text
AssessmentMarked
      ↓
Kafka
      ↓
Notification Service
      ↓
Learner receives notification
```

---

# 37. Analytics Service

Service:

```text
analytics-service
```

Owns derived analytical models such as:

- usage trends;
- learning trends;
- assessment trends;
- resource utilisation;
- organisation analytics;
- coaching programme analytics;
- future experiment analytics.

Analytics must not become the source of truth for operational records.

---

# 38. Audit Service

Service:

```text
audit-service
```

Records important platform events and administrative actions.

Examples:

- role changed;
- organisation membership changed;
- tutor relationship changed;
- assessment changed;
- content published;
- subscription entitlement changed;
- experiment published.

---

# 39. Virtual Laboratory Service

Future service:

```text
laboratory-service
```

The service is part of the **target architecture**, but may not be included in the first running deployment.

---

# 40. Laboratory Responsibilities

When implemented, Laboratory Service owns:

- experiment definitions;
- experiment versions;
- authoring;
- equipment;
- materials;
- variables;
- procedures;
- simulation configuration;
- scientific model configuration;
- simulation state;
- experiment sessions;
- attempts;
- observations;
- measurements;
- experimental data;
- analysis;
- reflection;
- laboratory evidence.

---

# 41. Laboratory Internal Architecture

Initial structure:

```text
laboratory-service
│
├── Experiment Module
├── Experiment Version Module
├── Authoring Module
├── Equipment Module
├── Material Module
├── Variable Module
├── Procedure Module
├── Simulation Module
├── Session Module
├── Attempt Module
├── Observation Module
├── Measurement Module
├── Analysis Module
├── Reflection Module
├── Evidence Module
└── Governance Module
```

These remain modules rather than separate microservices initially.

---

# 42. Simulation Engine

Simulation execution should initially be an internal architectural subsystem of Laboratory Service.

Conceptually:

```text
Experiment Version
      ↓
Simulation Configuration
      ↓
Scientific Model
      ↓
Learner Action
      ↓
State Transition
      ↓
Scientific Result
```

---

# 43. Future Simulation Extraction

If justified by:

- computational load;
- specialised runtime;
- independent scaling;
- deployment isolation;

simulation execution may later become:

```text
simulation-execution-service
```

This is not an initial requirement.

---

# 44. Scientific Authority

The authoritative flow is:

```text
Scientific Model
      ↓
Simulation
      ↓
Result
```

AI may then provide:

```text
Result
  ↓
AI Explanation
```

AI must never replace the scientific model.

---

# 45. Laboratory Versioning

Every attempt must reference a specific experiment version.

```text
Experiment
├── Version 1
├── Version 2
└── Version 3

Attempt
  ↓
Version 2
```

Historical attempts remain tied to the version used.

---

# 46. Laboratory Content Lifecycle

Conceptual lifecycle:

```text
Draft
  ↓
Review
  ↓
Scientific Validation
  ↓
Educational Validation
  ↓
Approved
  ↓
Published
  ↓
Superseded / Archived
```

---

# 47. Virtual Laboratory Integration

```text
Curriculum
    │
    ▼
Laboratory
    │
    ├── Experiment
    ├── Simulation
    └── Evidence
             │
             ▼
      Learner Progress
```

It can also interact with:

- Library for supporting resources;
- Learning for activity context;
- Assessment for formal practical assessment;
- AI for explanations;
- Analytics;
- Notification;
- Audit.

---

# 48. Laboratory Is Architecturally Present Before Implementation

The architecture documentation shall include Laboratory from the beginning.

The first deployment may look like:

```text
laboratory-service
      │
      └── NOT DEPLOYED YET
```

This is different from pretending the domain does not exist.

Other domains should therefore avoid design decisions that would make laboratory evidence impossible to integrate later.

---

# 49. Example Future Laboratory Event

```text
ExperimentCompleted
      │
      ▼
Kafka
      │
      ├── Learner Progress
      ├── Analytics
      ├── Notification
      └── Audit
```

---

# 50. Kafka Architecture

Kafka provides backend service integration.

Suggested topic convention:

```text
education.<domain>.events
```

Examples:

```text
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

Final topic design belongs to the Event-Driven Architecture document.

---

# 51. Standard Event Envelope

Events should follow a consistent envelope:

```text
eventId
eventType
eventVersion
occurredAt
producer
correlationId
payload
```

Additional metadata may be added where justified.

---

# 52. Event Reliability

The event architecture must support:

- event versioning;
- idempotent consumers;
- retries;
- dead-letter handling;
- correlation;
- duplicate detection;
- transactional publication reliability.

The transactional outbox pattern is recommended where appropriate.

---

# 53. Example Learner Event Flow

```text
Learner Profile Created
        ↓
learner-service commits
        ↓
LearnerCreated
        ↓
Kafka
        ↓
Interested consumers create local projections
```

---

# 54. Example Organisation Membership Flow

```text
Organisation
     ↓
Learner joins
     ↓
Organisation Service
     ↓
MembershipCreated
     ↓
Kafka
     ├── Learning
     ├── Analytics
     └── Audit
```

---

# 55. Local Projections

A service may maintain non-authoritative local information consumed from events.

Example:

```text
Curriculum module in Knowledge Service
      ↓
ConceptPublished
      ↓
Kafka
      ↓
Learning Service
      ↓
Local Concept Projection
```

The local copy is a projection.

Curriculum remains authoritative.

---

# 56. Eventual Consistency

Cross-service state will generally be eventually consistent.

Example:

```text
Assessment marked
       ↓
Assessment transaction committed
       ↓
AssessmentMarked published
       ↓
Learner Progress consumes
       ↓
Progress updated
```

Assessment need not wait for Progress, Analytics or Notification before completing its own transaction.

---

# 57. PostgreSQL Architecture

Initial physical database:

```text
education_platform_db
```

Logical service ownership:

```text
education_platform_db
│
├── identity_schema
├── learner_schema
├── organisation_schema
├── knowledge_schema
├── learning_schema
├── learner_progress_schema
├── subscription_schema
├── notification_schema
├── analytics_schema
├── audit_schema
└── laboratory_schema
```

`laboratory_schema` may remain absent until Laboratory development begins, but it is reserved conceptually.

---

# 58. Database Security Boundary

Ideally each service database principal should only have permission to its own schema.

For example:

```text
learning_service_db_user
       ↓
learning_schema
```

and not:

```text
knowledge_schema
learning_schema
```

This helps enforce architecture rather than relying only on developer discipline.

---

# 59. Object Storage Architecture

Educational files should be separated from relational metadata.

```text
Library module in Knowledge Service
│
├── PostgreSQL
│     └── resource metadata
│
└── Object Storage
      └── PDFs / EPUB / Audio / Video / Images
```

Future Laboratory:

```text
Laboratory Service
│
├── PostgreSQL
│     └── experiment / asset metadata
│
└── Object Storage
      └── 2D/3D assets / media / experiment packages
```

---

# 60. Frontend Architecture

The Next.js application should be organised around user and feature journeys rather than database tables.

Potential feature areas:

```text
app/
│
├── learn/
├── library/
├── reader/
├── practice/
├── assessments/
├── progress/
├── groups/
├── coaching/
├── organisations/
├── ai/
├── subscriptions/
└── laboratory/       # future
```

The exact frontend architecture belongs to the Frontend & UX Architecture document.

---

# 61. Learner Experience

Learner-facing navigation should reflect educational goals.

Example:

```text
Home
Learn
Library
Practice
Assessments
Progress
Notes
Groups
AI Assistant
Laboratory        # when entitled/available
```

The learner should not be required to understand service boundaries.

---

# 62. Teacher Experience

Teacher-facing capabilities may include:

- class/course learning;
- activity creation;
- assignment;
- assessment;
- learner evidence;
- concept difficulty;
- intervention;
- study groups;
- progress views.

Access remains tied to appropriate organisational relationships.

---

# 63. Tutor / Coach Experience

Tutor capabilities may include:

- assigned learners;
- authorised subjects/topics;
- learning activities;
- practice assignments;
- learner evidence within scope;
- feedback;
- revision planning.

A tutor must not automatically see unrelated learner data.

---

# 64. Organisation Administrator Experience

Administrators may manage:

- organisation profile;
- users;
- memberships;
- educators;
- academic structure;
- programmes;
- licences/subscriptions;
- authorised institutional settings.

---

# 65. Individual Learner Experience

A user should be able to:

```text
Create account
    ↓
Create learner profile
    ↓
Select learning goal
    ↓
Discover resources
    ↓
Study
    ↓
Practise
    ↓
Receive assistance
    ↓
Assess understanding
    ↓
Revise
```

without joining an organisation.

---

# 66. API Versioning

Baseline:

```text
/api/v1/
```

Breaking contract changes should introduce an appropriate new version rather than silently altering established behaviour.

---

# 67. Security Architecture

Security should operate through multiple dimensions:

```text
Identity
   +
Role
   +
Permission
   +
Relationship
   +
Organisation Context
   +
Entitlement
```

depending on the operation.

---

# 68. Example Authorisation

A teacher requests learner progress.

The system should validate:

```text
Is the teacher authenticated?
        +
Does the teacher have progress permission?
        +
Does an authorised relationship exist?
        +
Is the requested learner within that scope?
```

A generic `TEACHER` role must not mean:

> Access every learner.

---

# 69. Tutor Authorisation

Example:

```text
Tutor
   ↓
Coach Relationship
   ↓
Subject = Mathematics
```

The tutor may be allowed to view authorised mathematics-related evidence.

That relationship does not automatically grant access to unrelated private information.

---

# 70. Entitlement Enforcement

Feature access should also be enforced on the backend.

Frontend hiding is not sufficient.

For example:

```text
Request:
Start Virtual Experiment

Checks:
1. authenticated?
2. LABORATORY:START permission?
3. experiment accessible?
4. VIRTUAL_LAB entitlement?
5. learner permitted to use experiment?
```

---

# 71. Content Governance Architecture

Initially, governance remains inside the owning domain.

Examples:

```text
Library
  └── Resource Governance

Curriculum
  └── Curriculum Governance

Assessment
  └── Assessment Governance

Laboratory
  └── Experiment Governance
```

No central `content-governance-service` is initially required.

---

# 72. Observability

All major services should support:

- structured logging;
- metrics;
- traces;
- correlation IDs;
- health checks;
- event-processing monitoring.

Important signals include:

- API failures;
- authentication failures;
- Kafka consumer lag;
- event publication failures;
- database failures;
- AI failures;
- resource loading failures;
- simulation failures when Laboratory is introduced.

---

# 73. Correlation IDs

A request should be traceable across components.

Example:

```text
Next.js
   ↓
API Gateway
   ↓
Assessment module in Learning Service
   ↓
Kafka
   ↓
Learner Progress
```

The same correlation context should be propagated where appropriate.

---

# 74. Failure Isolation

Optional systems should not unnecessarily disable core learning.

Examples:

### AI unavailable

Learner should still be able to:

- read;
- practise;
- submit assessment;
- use existing learning content.

### Analytics unavailable

Core transactions should continue.

### Notification unavailable

Assessment submission should still succeed.

### Future AI unavailable during experiment

Scientific simulation should continue.

---

# 75. Transaction Boundaries

A service transaction should update authoritative data belonging to that service.

Cross-service distributed transactions should not be the normal pattern.

Example:

```text
Assessment module in Learning Service transaction
├── save submission
├── save result where applicable
└── save outbox event
```

Then:

```text
Kafka
   ↓
Progress / Analytics / Notification
```

---

# 76. Idempotency

Important retryable operations should be idempotent where appropriate.

Examples:

- subscription webhook/event handling;
- assessment submission;
- event consumers;
- future offline synchronisation;
- laboratory completion events.

---

# 77. Deployment Model

Services should be independently deployable where their architecture requires it.

Potential deployment units:

```text
api-gateway
discovery-service
authentication-service
learner-service
organisation-service
knowledge-service / curriculum module
knowledge-service / library module
learning-service
learning-service / assessment module
learner-progress-service
ai-service
notification-service
analytics-service
audit-service
subscription-service/module
laboratory-service       # later
```

Containerisation is recommended.

No specific cloud provider is mandated by this architecture.

---

# 78. Environment Separation

At minimum:

```text
Development
    ↓
Testing
    ↓
Staging
    ↓
Production
```

Production learner information and credentials must not be casually copied into development environments.

---

# 79. Service Communication Rules

The following are architectural constraints.

### Rule 1

Frontend → API Gateway.

### Rule 2

API Gateway → Backend service.

### Rule 3

Backend business service communication uses Kafka according to defined integration contracts.

### Rule 4

No uncontrolled direct REST coupling between business services.

### Rule 5

No cross-schema SQL.

### Rule 6

No cross-service database foreign keys.

### Rule 7

Kafka events describe meaningful business changes.

### Rule 8

Kafka is not a database-query mechanism.

### Rule 9

Each service owns its authoritative data.

### Rule 10

Local projections are non-authoritative.

### Rule 11

AI is non-authoritative.

### Rule 12

Entitlement is distinct from permission.

### Rule 13

The learner may exist independently of organisations.

### Rule 14

Do not create a microservice only because a capability has a name.

### Rule 15

Laboratory remains architecturally recognised even before implementation.

---

# 80. Preferred Architecture Example

Avoid:

```text
learning-service
   │
   ├── SQL → knowledge_schema
   ├── REST → knowledge-service / library module
   ├── REST → learning-service / assessment module
   └── SQL → learner_progress_schema
```

Prefer:

```text
Authoritative Domain
      ↓
Business Event
      ↓
Kafka
      ↓
Consumer
      ↓
Local Projection / Business Action
```

---

# 81. Domain-to-Service Mapping

| Domain | Technical Boundary |
|---|---|
| Identity & Access | Authentication Service |
| Learner | Learner Service |
| Educational Organisation & Relationships | Organisation Service |
| Knowledge & Curriculum | Curriculum module in Knowledge Service |
| Library & Learning Resources | Library module in Knowledge Service |
| Learning | Learning Service |
| Assessment | Assessment module in Learning Service |
| Learner Intelligence & Progress | Learner Progress Service |
| AI Learning Assistance | AI Service |
| Communication & Notification | Notification Service |
| Analytics & Reporting | Analytics Service |
| Content Governance | Modules in owning services |
| Subscription & Entitlement | Subscription Service or initial entitlement module |
| Audit | Audit Service |
| Virtual Laboratory | Laboratory Service, future deployment |

---

# 82. Why Replace `school-service` With `organisation-service`

The original architecture used:

```text
school-service
```

That was appropriate while the system was assumed to be school-centred.

The expanded platform must support:

- schools;
- coaching centres;
- programmes;
- potentially other educational organisations.

Creating:

```text
school-service
coaching-centre-service
academy-service
```

would unnecessarily duplicate organisational capabilities.

The revised recommendation is therefore:

```text
organisation-service
```

with school-specific modules inside it.

---

# 83. Why Introduce `learner-service`

The learner has become an independent first-class domain.

Without a Learner Service, learner profile ownership risks being spread between:

- Authentication;
- Organisation;
- Learning;
- Progress.

That would make the architecture ambiguous.

Therefore:

```text
authentication-service
        ↓
owns user account

learner-service
        ↓
owns learner profile

organisation-service
        ↓
owns learner relationships/memberships

learner-progress-service
        ↓
owns learning evidence interpretation
```

This separation is intentional.

---

# 84. Learner vs User

Not every user must necessarily be a learner.

For example:

```text
User
├── Administrator
├── Content Manager
├── Teacher
└── Learner
```

Authentication owns `User`.

Learner Service owns a learner profile linked through stable `user_id`.

---

# 85. Teacher and Tutor Representation

Teachers and tutors are primarily identities, roles and educational relationships.

There is no requirement for:

```text
teacher-service
tutor-service
```

simply because these people exist.

Their educational relationships are handled within Organisation / relationship capabilities.

---

# 86. Authoritative vs Derived Data

### Authoritative examples

```text
User account
Learner profile
Organisation membership
Curriculum concept
Resource metadata
Learning activity
Assessment result
Experiment version
Subscription entitlement
```

### Derived examples

```text
Mastery indicator
Learning gap
Recommendation
Analytics trend
AI interpretation
Topic difficulty estimate
```

Derived information can change as evidence changes.

---

# 87. Example Learning Gap Architecture

Not:

```text
AI says learner is weak
      ↓
Mastery changed
```

Instead:

```text
Practice Evidence
       +
Assessment Evidence
       +
Learner Explanation
       +
Teacher/Tutor Evidence
       +
Revision Evidence
       +
Laboratory Evidence
       ↓
Learner Progress Service
       ↓
Evidence-Based Interpretation
```

---

# 88. Teacher Architecture

```text
Teacher
   ↓
Next.js
   ↓
API Gateway
   │
   ├── Organisation
   ├── Learning
   ├── Assessment
   ├── Learner Progress
   └── Analytics
```

Authorisation determines which learners and contexts the teacher may access.

---

# 89. Coach Architecture

```text
Coach
   ↓
Next.js
   ↓
API Gateway
   │
   ├── Organisation / Relationship
   ├── Learning
   ├── Assessment
   └── Learner Progress
```

The relationship determines scope.

---

# 90. Independent Learner Architecture

```text
Learner
   ↓
Next.js
   ↓
API Gateway
   │
   ├── Learner
   ├── Curriculum
   ├── Library
   ├── Learning
   ├── Assessment
   ├── Learner Progress
   └── AI
```

No Organisation Service relationship is required for ordinary independent learning.

---

# 91. Knowledge Connections

Curriculum module in Knowledge Service may define:

```text
Concept A
   ├── prerequisite-of → Concept B
   ├── related-to → Concept C
   └── applied-in → Concept D
```

Other services may use these projections for:

- learning pathways;
- AI explanations;
- gap analysis;
- resource discovery.

Curriculum remains authoritative.

---

# 92. Past Paper Architecture

Past papers belong to Assessment.

They may be associated with:

```text
Exam
  ↓
Subject
  ↓
Topic
  ↓
Concept
```

Library may contain resource representations where appropriate, but Assessment owns their use as structured assessment artefacts.

---

# 93. AI and Assessment Boundary

AI may:

- explain;
- hint;
- generate practice;
- identify possible misconceptions.

AI must not silently alter official assessment results.

```text
AI feedback
   ≠
Official grade
```

---

# 94. Future Offline Architecture

The target architecture should permit later support for:

- downloaded resources;
- cached learning activities;
- queued learner actions;
- offline experiment packages;
- synchronisation after connectivity returns.

Offline functionality should use:

- stable IDs;
- versioning;
- conflict handling;
- duplicate handling;
- server-side validation.

It does not need to be implemented in the initial release.

---

# 95. Scalability Strategy

Independent service scaling should be based on actual workload.

Examples:

### Library

May scale due to resource access.

### AI

May scale separately due to model workloads.

### Laboratory Simulation

May eventually require independent simulation execution scaling.

### Analytics

May scale for reporting workloads.

Service separation should follow justified technical or domain requirements rather than anticipated fashion.

---

# 96. Development Phasing

The architecture describes the complete target platform.

Implementation may proceed in phases.

A plausible early sequence is:

```text
Phase 1
├── API Gateway
├── Discovery
├── Authentication
├── Learner
├── Organisation foundations
├── Curriculum
├── Library
└── Core Learning
```

Then:

```text
Phase 2
├── Practice expansion
├── Assessment
├── Learner Progress
├── AI/RAG
├── Notifications
└── Coaching workflows
```

Then:

```text
Phase 3+
├── Analytics
├── Advanced subscriptions
├── Advanced personalisation
└── Virtual Laboratory
```

The final implementation roadmap will define exact sequencing.

---

# 97. Architecture Does Not Require All Services to Start Together

A service that exists in the target architecture may remain undeployed.

For example:

```text
Target Architecture:
laboratory-service ✓ defined

Initial Deployment:
laboratory-service ✗ not running
```

This preserves architectural foresight without increasing initial operational complexity.

---

# 98. MVP Vertical Slice

The first useful vertical slice should prove the learner-centred model end-to-end.

For example:

```text
Create User
   ↓
Create Learner Profile
   ↓
Choose Subject
   ↓
Discover Resource
   ↓
Read
   ↓
Create Note / Highlight
   ↓
Request Explanation
   ↓
Practice
   ↓
Record Evidence
   ↓
View Progress
```

This demonstrates the platform's actual educational loop rather than only authentication and CRUD functionality.

---

# 99. Future Laboratory Vertical Slice

When Laboratory implementation begins, the first vertical slice should prove:

```text
Login
  ↓
Discover Experiment
  ↓
Load Exact Version
  ↓
Manipulate Variables/Apparatus
  ↓
Simulation Executes Scientific Model
  ↓
Observe
  ↓
Measure
  ↓
Record Data
  ↓
Analyse
  ↓
Reflect
  ↓
Complete
  ↓
Publish Evidence
  ↓
Learner Progress Receives Evidence
```

---

# 100. Architecture Decision Summary

## Frontend

```text
Next.js
```

## API Entry

```text
API Gateway
```

## Discovery

```text
Eureka
```

## Authentication

```text
Authentication Service + RBAC
```

## Business Backend

```text
Java / Spring Boot
```

## AI

```text
Python
```

## Backend Messaging

```text
Apache Kafka
```

## Database

```text
PostgreSQL
```

## Database Organisation

```text
One database
Schema per service
```

## Storage

```text
Object/File Storage for large assets
```

## Learner Architecture

```text
Learner independent of organisation
```

## Organisation Architecture

```text
School / Coaching Centre / Programme
represented through Organisation Service
```

## Backend Integration

```text
Event-driven
No cross-schema SQL
No uncontrolled inter-service REST
```

## AI Authority

```text
AI assists
AI does not own educational truth
```

## Laboratory

```text
Architecturally included
Implemented later
```

## Service Philosophy

```text
Domain-first
Cohesive services
Minimum necessary microservices
```

---

# 101. Final Target Architecture

```text
                           USERS
          Learners / Teachers / Coaches / Admins
                             │
                             ▼
                       Next.js Platform
                             │
                             ▼
                         API Gateway
                             │
      ┌──────────────────────┼───────────────────────┐
      ▼                      ▼                       ▼
Authentication          Learner                Organisation
   Service              Service                  Service
      │                      │                       │
      └──────────────────────┼───────────────────────┘
                             │
       ┌─────────────────────┼─────────────────────┐
       ▼                     ▼                     ▼
 Curriculum              Library               Learning
  Service                Service                Service
       │                     │                     │
       └─────────────────────┼─────────────────────┘
                             │
                  ┌──────────┴──────────┐
                  ▼                     ▼
            Assessment             Laboratory
              Service             Future Service
                  │                     │
                  └──────────┬──────────┘
                             ▼
                     Learner Progress
                          Service
                             │
                             ▼
                          Kafka
                             │
        ┌────────────────────┼────────────────────┐
        ▼                    ▼                    ▼
       AI              Notification           Analytics
    Service              Service               Service
        │                                         │
        └────────────────────┬────────────────────┘
                             ▼
                          Audit

              Subscription / Entitlement
                    Capability / Service

                ┌────────────────────────┐
                │       PostgreSQL       │
                │ Schema per service     │
                └────────────────────────┘

                ┌────────────────────────┐
                │     Object Storage     │
                │ Books / Media / Assets │
                └────────────────────────┘
```

---

# 102. Final Architectural Principle

The platform must not be designed as:

> **School software with additional features attached.**

Nor should it become:

> **A collection of unrelated applications.**

It should be:

> **One learner-centred education ecosystem composed of clearly owned domains that cooperate through controlled APIs, events and data boundaries.**

The fundamental architecture is:

```text
                       LEARNER
                          │
       ┌──────────────────┼──────────────────┐
       │                  │                  │
Independent           Coaching            School /
Learning              / Tutoring        Organisation
       │                  │                  │
       └──────────────────┼──────────────────┘
                          ▼
                       LEARNING
                          │
       ┌──────────────────┼──────────────────┐
       ▼                  ▼                  ▼
    Library            Practice         Laboratory
                                           Future
       │                  │                  │
       └──────────────────┼──────────────────┘
                          ▼
                      Assessment
                          │
                          ▼
                  Learning Evidence
                          │
                          ▼
                  Learner Progress
                          │
                          ▼
                 Next Learning Action
```

The architecture must preserve:

- learner independence;
- educational continuity;
- institutional participation;
- scoped coaching relationships;
- clear domain ownership;
- trustworthy educational content;
- responsible AI;
- scientifically governed experimentation;
- evidence-based progress;
- secure access;
- event-driven integration;
- independent service evolution;
- low-connectivity awareness;
- commercial flexibility;
- and future growth without unnecessary fragmentation.

---

# 103. Boundary of This Document

This System Architecture Document defines system structure and architectural rules.

It does not fully define:

- database tables;
- entity-level schemas;
- complete REST contracts;
- complete Kafka contracts;
- detailed security policies;
- subscription pricing;
- exact UI designs;
- RAG implementation;
- AI model selection;
- deployment scripts;
- CI/CD;
- detailed Kubernetes/cloud configuration;
- complete Laboratory implementation;
- exact simulation technologies.

Those concerns belong to the subsequent detailed design documents.