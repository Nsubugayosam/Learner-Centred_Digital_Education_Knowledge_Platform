# DETAILED SERVICE & MODULE DESIGN

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Detailed Service & Module Design  
**Version:** 2.0  
**Status:** Architecture Detail Baseline  
**Parent Document:** System Architecture Document  
**Architecture Style:** Domain-oriented, event-driven microservices with cohesive internal modules  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document translates the System Architecture into concrete service and module boundaries.

It defines:

- which services exist;
- what each service is responsible for;
- what each service owns;
- what modules belong inside each service;
- what each service must not own;
- how learners remain independent of organisations;
- how organisations, schools and coaching relationships are represented;
- how services communicate;
- which information is authoritative;
- which information is derived;
- how Kafka connects services;
- how AI interacts with the platform;
- how subscriptions and entitlements fit into the platform;
- how the Virtual Laboratory fits into the target architecture;
- how frontend capabilities map to backend services.

The design prevents two opposite architectural problems.

### Problem A — One Giant Service

```text
Everything
   ↓
One enormous backend
```

### Problem B — Excessive Microservices

```text
learner-profile-service
bookmark-service
highlight-service
practice-service
revision-service
coach-service
school-service
study-group-service
mastery-service
gap-service
recommendation-service
experiment-measurement-service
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
Spring Boot Business Services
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
Eureka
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
Apache Kafka
```

The following remain prohibited:

```text
Service A
   ↓
Direct SQL
   ↓
Service B schema
```

and uncontrolled business-service coupling such as:

```text
Service A
   ↓
REST
   ↓
Service B
```

where Kafka-based integration is the established architecture.

---

# 3. Learner-Centred Service Principle

The previous architecture assumed the organisational hierarchy:

```text
School
  ↓
Learner
```

The revised architecture uses:

```text
User
  ↓
Learner
  │
  ├── Organisation Membership
  ├── Coaching Relationship
  ├── Study Group
  └── Independent Learning
```

Therefore:

- Authentication owns the platform user.
- Learner Service owns the learner profile.
- Organisation Service owns educational organisations and memberships.
- Learning Service owns learning activities.
- Learner Progress owns evidence interpretation.

No organisation owns the learner's entire educational existence.

---

# 4. Target Service Topology

## Infrastructure

1. `api-gateway`
2. `discovery-service`
3. `authentication-service`

## Core Business Services

4. `learner-service`
5. `organisation-service`
6. `knowledge-service / curriculum module`
7. `knowledge-service / library module`
8. `learning-service`
9. `learning-service / assessment module`
10. `learner-progress-service`

## Supporting Services

11. `ai-service`
12. `notification-service`
13. `analytics-service`
14. `audit-service`

## Commercial Capability

15. `subscription-service`  
or an initial subscription/entitlement module if early product requirements do not yet justify a separate service.

## Future Core Domain

16. `laboratory-service`

The Virtual Laboratory exists in the target topology but may remain undeployed during early implementation.

---

# 5. Service Ownership Model

| Service | Primary Responsibility |
|---|---|
| Authentication Service | Identity, credentials, authentication, roles and permissions |
| Learner Service | Persistent learner profile |
| Organisation Service | Educational organisations, memberships and coaching relationships |
| Curriculum module in Knowledge Service | Curriculum and knowledge structure |
| Library module in Knowledge Service | Educational resources and reading |
| Learning Service | Learning process, activities, practice and revision |
| Assessment module in Learning Service | Questions, assessments, submissions and formal performance |
| Learner Progress Service | Evidence, progress, gaps and recommendations |
| AI Service | AI-assisted learning |
| Notification Service | Notifications and delivery |
| Analytics Service | Derived analytical views |
| Audit Service | Important audit records |
| Subscription Service | Plans, subscriptions and feature entitlements |
| Laboratory Service | Experiments and simulation, future phase |

---

# 6. General Spring Boot Service Structure

Each Spring Boot business service should use a consistent internal architecture.

Conceptually:

```text
service
│
├── api
│   ├── controller
│   ├── request
│   ├── response
│   └── mapper
│
├── application
│   ├── usecase
│   ├── command
│   ├── query
│   └── service
│
├── domain
│   ├── model
│   ├── valueobject
│   ├── repository
│   ├── rule
│   ├── policy
│   └── event
│
├── infrastructure
│   ├── persistence
│   ├── messaging
│   ├── configuration
│   └── storage
│
└── shared
```

The exact package structure may evolve.

The important principle is separation between:

- API;
- application orchestration;
- domain logic;
- persistence;
- messaging;
- infrastructure.

---

# 7. Authentication Service

## 7.1 Service

```text
authentication-service
```

## 7.2 Purpose

Provides platform identity and access management.

It answers:

> **Who is this user and what operations are they authorised to perform?**

---

# 8. Authentication Service Ownership

Owns:

- users;
- credentials;
- roles;
- permissions;
- authentication state;
- account lifecycle;
- sessions/tokens;
- authentication-related security information.

---

# 9. Authentication Modules

```text
Authentication Service
│
├── Identity Module
├── Credential Module
├── Role Module
├── Permission Module
├── Authentication Module
├── Session / Token Module
└── Account Lifecycle Module
```

---

# 10. Identity Module

Responsible for:

- unique user identity;
- account information;
- identity status.

A user may exist without being a learner.

For example:

```text
User
├── System Administrator
├── Content Manager
├── Teacher
├── Coach
└── Learner
```

---

# 11. Authentication Boundary

Authentication must not own:

- learner educational profile;
- organisation membership;
- school enrolment;
- tutoring relationship;
- learning activities;
- assessment results;
- learner progress.

Therefore:

```text
User Identity
   ≠
Learner Profile
   ≠
Organisation Membership
```

---

# 12. Role & Permission Module

Permissions may use a predictable format:

```text
RESOURCE:ACTION
```

Examples:

```text
LEARNER:VIEW
LEARNER:EDIT_SELF
ORGANISATION:MANAGE
LIBRARY:READ
LIBRARY:MANAGE
LEARNING:PARTICIPATE
ASSESSMENT:CREATE
ASSESSMENT:MARK
PROGRESS:VIEW
LABORATORY:START
LABORATORY:AUTHOR
```

The exact permission catalogue belongs to detailed security design.

---

# 13. Learner Service

## 13.1 Service

```text
learner-service
```

## 13.2 Purpose

Owns the learner as a persistent educational participant independent of organisations.

It answers:

> **Who is learning?**

---

# 14. Learner Service Modules

```text
Learner Service
│
├── Learner Profile Module
├── Learner Preference Module
├── Learner Goal Reference Module
├── Learner Status Module
└── Learner Context Reference Module
```

The service should remain intentionally focused.

It must not absorb Learning or Learner Progress responsibilities.

---

# 15. Learner Profile Module

Owns:

- learner identifier;
- linked user identifier;
- learner status;
- educational profile metadata;
- relevant learner preferences.

The learner profile exists independently of:

- school;
- coaching relationship;
- study group.

---

# 16. Learner Preference Module

May own user-controlled educational preferences such as:

- preferred interface language;
- learning-assistance preference;
- accessibility-related preferences;
- preferred learning level where applicable.

It should not infer permanent learner ability.

---

# 17. Learner Goal Boundary

Personal learning goals may conceptually appear to belong to the learner.

However, operational learning goals are part of the learning process.

Therefore the recommended ownership is:

```text
Learning Service
   ↓
owns actionable learning goals
```

while Learner Service may hold only lightweight personal profile references if needed.

Avoid duplicate goal ownership.

---

# 18. Learner Service Does Not Own

It does not own:

- learning history;
- practice attempts;
- assessment results;
- progress interpretation;
- school membership;
- tutor relationships;
- subscriptions.

---

# 19. Organisation Service

## 19.1 Service

```text
organisation-service
```

## 19.2 Purpose

Owns educational organisations and authorised relationships involving those organisations or educators.

It replaces the narrower previous concept of a school-only service.

It answers:

> **Within which organised educational relationships is this user or learner participating?**

---

# 20. Organisation Service Modules

```text
Organisation Service
│
├── Organisation Module
├── Organisation Type Module
├── Membership Module
├── School Structure Module
├── Academic Year Module
├── Class Module
├── Stream Module
├── Programme / Cohort Module
├── Subject Offering Module
├── Educator Assignment Module
├── Coaching Relationship Module
└── Relationship Scope Module
```

---

# 21. Organisation Module

Owns:

- organisation;
- name;
- type;
- status;
- organisational metadata;
- configuration.

Possible organisation types:

```text
SCHOOL
COACHING_CENTRE
ACADEMY
EDUCATIONAL_PROGRAMME
```

---

# 22. Membership Module

Represents a user's relationship with an organisation.

Conceptually:

```text
Organisation
   │
   └── Membership
          │
          └── User / Learner
```

A membership may include:

- member ID;
- organisation ID;
- user/learner ID;
- organisational role;
- status;
- start date;
- end date.

---

# 23. School Structure Module

Only applies where the organisation requires school-like academic structures.

May contain:

```text
School
 ├── Academic Year
 ├── Class
 ├── Stream
 ├── Department
 └── Subject Offering
```

A coaching centre may not use all of these structures.

---

# 24. Academic Year Module

Owns:

- academic year;
- period;
- active/inactive state;
- organisation reference.

---

# 25. Class & Stream Modules

Own formal organisational structures such as:

```text
Senior 1
Senior 2
Senior 3
```

and where applicable:

```text
Senior 3
  ├── East
  └── West
```

These structures must not define learner existence.

---

# 26. Programme / Cohort Module

Supports organisations that operate through programmes rather than school classes.

Examples:

- holiday mathematics programme;
- examination preparation group;
- science coaching cohort;
- short educational programme.

This prevents the system from forcing every educational organisation into a school structure.

---

# 27. Subject Offering Module

Represents subjects an organisation provides.

Example:

```text
Organisation A
├── Mathematics
├── Physics
└── Chemistry
```

Curriculum module in Knowledge Service remains the owner of the subject/knowledge definition.

Organisation Service owns only the fact that the organisation offers it.

---

# 28. Educator Assignment Module

Represents relationships such as:

```text
Teacher
   ↓
Class
   ↓
Mathematics
```

or:

```text
Tutor
   ↓
Programme
   ↓
Physics
```

---

# 29. Coaching Relationship Module

Supports a direct educational relationship between:

```text
Learner
   ↕
Coach / Tutor
```

The relationship may contain:

- learner ID;
- tutor ID;
- subject scope;
- concept/topic scope;
- start date;
- end date;
- status;
- relationship permissions.

---

# 30. Coaching Relationship Rules

A coach relationship does not grant unrestricted access.

Example:

```text
Coach relationship:
Subject = Mathematics
```

may permit access to authorised mathematics-related activity while preventing access to unrelated learner information.

---

# 31. Why No `coach-service`

A coach is fundamentally:

- a user;
- with an educational role;
- participating through a relationship.

Therefore a dedicated `coach-service` would initially duplicate:

- identity;
- relationship;
- assignment;
- organisation capabilities.

The Coaching Relationship Module is sufficient initially.

---

# 32. Why No Separate `school-service`

The platform must support:

- schools;
- coaching centres;
- academies;
- programmes.

Maintaining separate organisation services would create duplicated structures.

Therefore:

```text
organisation-service
```

is the broader technical boundary.

---

# 33. Curriculum module in Knowledge Service

## 33.1 Service

```text
knowledge-service / curriculum module
```

## 33.2 Purpose

Owns educational knowledge structure.

It answers:

> **What can be learned and how is that knowledge organised?**

---

# 34. Curriculum Modules

```text
Curriculum module in Knowledge Service
│
├── Curriculum Framework Module
├── Education Level Module
├── Subject Module
├── Topic Module
├── Concept Module
├── Learning Outcome Module
├── Prerequisite Module
├── Knowledge Relationship Module
└── Curriculum Governance Module
```

---

# 35. Curriculum Framework Module

Supports:

- curriculum framework;
- jurisdiction/framework metadata;
- version;
- status.

The system should support more than one framework over time.

---

# 36. Subject Module

Owns educational subjects.

Examples:

- Mathematics;
- Biology;
- Chemistry;
- Physics.

---

# 37. Topic & Concept Modules

Represent increasingly specific knowledge structures.

Example:

```text
Mathematics
   ↓
Algebra
   ↓
Linear Equations
   ↓
Solving Equations
```

The model should not assume all frameworks use the same exact hierarchy.

---

# 38. Learning Outcome Module

Represents expected educational outcomes.

Learning outcomes may be referenced by:

- resources;
- activities;
- assessments;
- experiments.

---

# 39. Knowledge Relationship Module

Supports relationships such as:

```text
prerequisite-of
related-to
builds-on
applied-in
```

These relationships support:

- learning pathways;
- AI context;
- gap analysis;
- resource discovery.

---

# 40. Curriculum Governance Module

May manage:

```text
Draft
  ↓
Review
  ↓
Approved
  ↓
Published
  ↓
Archived
```

There is no initial need for a separate curriculum-governance service.

---

# 41. Library module in Knowledge Service

## 41.1 Service

```text
knowledge-service / library module
```

## 41.2 Purpose

Owns educational resources and the direct learner interaction with those resources.

---

# 42. Library Modules

```text
Library module in Knowledge Service
│
├── Catalogue Module
├── Resource Module
├── Book Module
├── Edition Module
├── Author Module
├── Publisher Module
├── Resource File Module
├── Rights & Access Metadata Module
├── Reader Module
├── Reading Progress Module
├── Bookmark Module
├── Highlight Module
├── Annotation Module
├── Reading History Module
└── Resource Governance Module
```

---

# 43. Catalogue Module

Provides structured resource discovery.

May support:

- type;
- subject;
- topic;
- level;
- author;
- publisher;
- curriculum mapping.

---

# 44. Resource Module

Represents a generic educational resource.

Potential types:

```text
BOOK
ARTICLE
VIDEO
AUDIO
DIAGRAM
WORKSHEET
TEACHER_NOTE
TUTOR_NOTE
REFERENCE
```

---

# 45. Book & Edition Modules

A book and its edition are separate concepts.

```text
Book
 ├── Edition 1
 └── Edition 2
```

Different editions may differ in:

- content;
- pagination;
- publication date;
- file;
- curriculum relevance.

---

# 46. Resource File Module

Owns metadata about stored resource files.

Actual binary files should generally be placed in object/file storage.

Example:

```text
Resource
   ↓
File Metadata
   ↓
Object Storage
```

---

# 47. Reader Module

Responsible for the digital reading experience.

Supports:

- opening resources;
- section navigation;
- page/location movement;
- text search where supported;
- reading state.

---

# 48. Reading Progress Module

Owns:

- current location;
- last opened time;
- reading progress.

Reading progress must not become learner mastery.

---

# 49. Bookmark Module

Owns resource-linked bookmarks.

No separate bookmark microservice is needed.

---

# 50. Highlight Module

Owns learner highlights associated with resource locations.

---

# 51. Annotation Module

Owns resource-linked annotations.

Broader learner reflections may belong to Learning.

---

# 52. Reading History Module

Maintains appropriate learner-resource interaction history.

This can generate activity evidence, but reading alone should not be interpreted as understanding.

---

# 53. Resource Governance Module

Handles:

- review;
- approval;
- publishing;
- version changes;
- archiving.

---

# 54. Learning Service

## 54.1 Service

```text
learning-service
```

## 54.2 Purpose

Owns the active learning process.

It answers:

> **What is the learner doing to learn?**

---

# 55. Learning Modules

```text
Learning Service
│
├── Learning Activity Module
├── Learning Session Module
├── Learning Goal Module
├── Learning Plan Module
├── Guided Learning Module
├── Practice Module
├── Exercise Module
├── Feedback Module
├── Revision Module
├── Learning Pathway Module
├── Independent Learning Module
└── Study Group Module
```

---

# 56. Learning Activity Module

A learning activity may represent:

- reading;
- guided learning;
- practice;
- assignment;
- discussion;
- revision;
- experiment reference;
- assessment preparation.

---

# 57. Learning Context

Activities may reference an optional context.

Conceptually:

```text
LearningActivity
│
├── learner_id
├── concept_id
├── resource_id
├── organisation_id      optional
├── coach_relationship_id optional
└── study_group_id        optional
```

No context besides the learner should be mandatory for independent study.

---

# 58. Learning Session Module

Records a period of active learning where useful.

Possible information:

- learner;
- activity;
- start time;
- end time;
- context;
- status.

Time spent must not automatically become evidence of understanding.

---

# 59. Learning Goal Module

Owns actionable educational goals.

Goals may be:

- learner-created;
- teacher-assigned;
- coach-supported;
- system-recommended.

Examples:

```text
Improve algebra
Complete chapter
Prepare for examination
Revise cell biology
```

---

# 60. Learning Plan Module

May organise several activities toward a goal.

Example:

```text
Goal
  ↓
Read Resource
  ↓
Practice
  ↓
Assessment
  ↓
Revision
```

---

# 61. Guided Learning Module

Supports structured teaching flows.

For example:

```text
Concept explanation
   ↓
Example
   ↓
Question
   ↓
Learner response
   ↓
Feedback
```

AI may assist, but Learning owns the structured educational activity.

---

# 62. Practice Module

Owns:

- practice set;
- practice attempt;
- response;
- retry;
- feedback;
- mistake history.

Practice remains inside Learning.

No `practice-service` is needed initially.

---

# 63. Exercise Module

Represents reusable practice material where appropriate.

Questions used in formal assessments remain owned by Assessment.

Learning exercises may reference question resources without transferring assessment ownership.

---

# 64. Feedback Module

Learning-related feedback may include:

- immediate practice feedback;
- teacher feedback;
- tutor feedback;
- guided-learning feedback.

Formal assessment feedback remains Assessment-owned.

---

# 65. Revision Module

Supports:

- personal revision;
- assigned revision;
- progress-recommended revision;
- spaced review where later implemented.

No `revision-service` is initially required.

---

# 66. Learning Pathway Module

Represents an ordered or adaptive learning route.

Example:

```text
Fractions
   ↓
Ratios
   ↓
Percentages
```

The underlying concept relationships remain Curriculum-owned.

---

# 67. Independent Learning Module

Supports learning without an organisation.

Capabilities may include:

- select subject;
- choose goal;
- discover content;
- create activity;
- practise;
- revise.

---

# 68. Study Group Module

Supports collaborative learning.

May contain:

- group;
- members;
- facilitator;
- topic/concept;
- shared activities.

Study-group private access must remain scoped.

---

# 69. Assessment module in Learning Service

## 69.1 Service

```text
learning-service / assessment module
```

## 69.2 Purpose

Owns structured and formal demonstration of performance.

It answers:

> **What has the learner demonstrated?**

---

# 70. Assessment Modules

```text
Assessment module in Learning Service
│
├── Question Bank Module
├── Question Module
├── Assessment Module
├── Quiz Module
├── Assignment Module
├── Past Paper Module
├── Submission Module
├── Marking Module
├── Rubric Module
├── Result Module
└── Assessment Feedback Module
```

---

# 71. Question Bank Module

Owns reusable authorised assessment questions.

Questions may reference:

- subject;
- topic;
- concept;
- learning outcome;
- difficulty.

---

# 72. Question Module

May support:

- multiple choice;
- numeric;
- short answer;
- structured response;
- long answer;
- practical/laboratory-linked questions.

---

# 73. Assessment Module

Owns:

- assessment metadata;
- assessment structure;
- opening/closing period;
- attempt rules;
- linked learners/contexts.

---

# 74. Assessment Context

An assessment can be associated with:

- learner self-study;
- school;
- coaching centre;
- tutor;
- programme;
- future laboratory.

The context does not change Assessment ownership.

---

# 75. Submission Module

Owns learner submissions.

A submission must reference the appropriate assessment version where versioning is required.

---

# 76. Marking Module

Supports:

- automated marking where valid;
- human marking;
- mixed marking.

AI may assist but should not silently become the authority for high-impact marking.

---

# 77. Rubric Module

Supports structured human or assisted marking.

---

# 78. Result Module

Owns authoritative assessment outcomes.

Learner Progress consumes assessment evidence but does not overwrite Assessment results.

---

# 79. Past Paper Module

Owns structured past examination artefacts.

May support:

- examination body;
- year;
- subject;
- paper;
- question mapping.

---

# 80. Learner Progress Service

## 80.1 Service

```text
learner-progress-service
```

## 80.2 Purpose

Interprets learning evidence.

It answers:

> **What does available evidence currently indicate about the learner's progress?**

---

# 81. Learner Progress Modules

```text
Learner Progress Service
│
├── Learning Evidence Module
├── Evidence Source Module
├── Concept Progress Module
├── Mastery Indicator Module
├── Learning Gap Module
├── Strength Module
├── Development Area Module
├── Recommendation Module
├── Revision Intelligence Module
└── Progress History Module
```

---

# 82. Learning Evidence Module

Owns evidence items relevant to progress interpretation.

Evidence may reference:

- practice;
- assessment;
- explanation;
- observation;
- revision;
- experiment;
- teacher feedback;
- tutor feedback.

---

# 83. Evidence Source Module

Preserves the origin of evidence.

Example:

```text
Evidence
├── source_type = ASSESSMENT
├── source_id
├── concept_id
└── occurred_at
```

The underlying assessment remains Assessment-owned.

---

# 84. Concept Progress Module

Maintains concept-related progress interpretation.

It should use multiple evidence sources where practical.

---

# 85. Mastery Indicator Module

A mastery indicator is derived.

It must not overwrite source evidence.

---

# 86. Learning Gap Module

Represents possible areas requiring support.

Must remain:

- evidence-based;
- contextual;
- reversible.

---

# 87. Strength Module

Represents concept-specific demonstrated strength.

Avoid generic labels such as:

```text
Smart learner
Weak learner
```

---

# 88. Recommendation Module

May recommend:

- resource;
- practice;
- revision;
- prerequisite;
- assessment;
- experiment;
- educator intervention.

---

# 89. Revision Intelligence Module

May help identify:

- forgotten concepts;
- recurring mistakes;
- high-priority revision;
- prerequisite review.

The actual revision activity remains Learning-owned.

---

# 90. AI Service

## 90.1 Service

```text
ai-service
```

## 90.2 Technology

```text
Python
```

## 90.3 Purpose

Provides AI-supported educational assistance.

---

# 91. AI Service Modules

```text
AI Service
│
├── Conversation Module
├── Context Module
├── Retrieval Module
├── Grounding Module
├── Explanation Module
├── Hint Module
├── Guided Reasoning Module
├── Learner Explanation Analysis Module
├── Practice Generation Module
├── Experiment Explanation Module
└── Recommendation Assistance Module
```

---

# 92. Conversation Module

Maintains AI interaction context where required.

Conversation should not become the authoritative learner record.

---

# 93. Context Module

Builds the context required for AI requests.

May include:

- learner;
- concept;
- resource;
- activity;
- assessment context;
- experiment state;
- permitted previous evidence.

---

# 94. Retrieval Module

Retrieves approved educational information.

Possible sources:

- curriculum projections;
- indexed library resources;
- experiment content;
- approved educational knowledge.

---

# 95. Grounding Module

Ensures AI receives relevant authoritative or approved information.

The AI must not invent scientific simulation outcomes.

---

# 96. Explanation Module

Supports:

- explain;
- simplify;
- example;
- analogy;
- concept connection.

---

# 97. Hint & Guided Reasoning Modules

Support assistance without always providing final answers.

Example:

```text
Learner asks for help
      ↓
Hint 1
      ↓
Learner tries
      ↓
Hint 2
```

---

# 98. Learner Explanation Analysis Module

Analyses the learner's explanation.

Possible outputs:

- possible misconception;
- partial understanding;
- missing concept;
- relevant feedback.

This remains AI interpretation.

Learner Progress decides how such evidence contributes to progress.

---

# 99. Practice Generation Module

AI may generate draft practice.

AI-generated questions do not automatically become authoritative Assessment question-bank items.

---

# 100. Experiment Explanation Module

Future capability.

Receives:

- experiment;
- version;
- current simulation state;
- measurements;
- learner question.

It explains the result.

It does not calculate the authoritative scientific result.

---

# 101. AI Data Boundary

AI must not directly read:

```text
knowledge_schema
learning_schema
learner_progress_schema
laboratory_schema
```

It should use:

- local projections;
- retrieved indexes;
- context provided through approved platform mechanisms;
- Kafka-derived data.

---

# 102. Notification Service

## 102.1 Service

```text
notification-service
```

## 102.2 Modules

```text
Notification Service
│
├── Notification Module
├── Template Module
├── Preference Module
├── Delivery Module
└── Delivery History Module
```

---

# 103. Notification Module

Represents notifications created from domain events.

---

# 104. Delivery Module

May support channels such as:

- in-app;
- email;
- push;
- other future channels.

---

# 105. Analytics Service

## 105.1 Service

```text
analytics-service
```

## 105.2 Modules

```text
Analytics Service
│
├── Event Consumption Module
├── Learner Analytics Module
├── Organisation Analytics Module
├── Resource Analytics Module
├── Assessment Analytics Module
├── Learning Analytics Module
├── Laboratory Analytics Module
└── Reporting Module
```

All analytics are derived.

---

# 106. Audit Service

## 106.1 Service

```text
audit-service
```

## 106.2 Modules

```text
Audit Service
│
├── Audit Event Module
├── Security Audit Module
├── Administrative Audit Module
├── Content Audit Module
└── Query Module
```

Audit records should be append-oriented and protected against ordinary modification.

---

# 107. Subscription & Entitlement Service

## 107.1 Candidate Service

```text
subscription-service
```

This may initially exist as a module if the commercial model is still being validated.

---

# 108. Subscription Modules

```text
Subscription Service
│
├── Plan Module
├── Subscription Module
├── Entitlement Module
├── Customer Account Module
└── Subscription Lifecycle Module
```

Billing/payment-provider integration may later be added separately.

---

# 109. Plan Module

Represents commercial packaging.

Example capabilities may include:

```text
LIBRARY
AI_TUTOR
PRACTICE
ASSESSMENT
ANALYTICS
VIRTUAL_LAB
```

The exact plans are commercial decisions.

---

# 110. Subscription Module

Represents a customer's active subscription.

Customer types may include:

- learner;
- parent/guardian;
- tutor;
- organisation.

---

# 111. Entitlement Module

Answers:

> **Does this customer currently have access to this feature?**

Entitlement remains different from authorisation.

---

# 112. Entitlement Example

```text
Learner requests Virtual Lab
        ↓
Permission check
        +
Entitlement check
        +
Experiment access check
        ↓
Allowed / denied
```

---

# 113. Virtual Laboratory Service

## 113.1 Service

```text
laboratory-service
```

## 113.2 Status

Future implementation.

Present in target architecture.

---

# 114. Laboratory Purpose

Owns digital practical experimentation.

It answers:

> **What experiment is being performed, what scientifically happens, and what laboratory evidence was produced?**

---

# 115. Laboratory Modules

```text
Laboratory Service
│
├── Experiment Module
├── Experiment Version Module
├── Authoring Module
├── Equipment Module
├── Material Module
├── Variable Module
├── Procedure Module
├── Scientific Model Module
├── Simulation Module
├── Session Module
├── Attempt Module
├── Observation Module
├── Measurement Module
├── Experimental Data Module
├── Analysis Module
├── Reflection Module
├── Evidence Module
└── Governance Module
```

---

# 116. Experiment Module

Owns the stable experiment identity.

May include:

- title;
- description;
- subject reference;
- concept references;
- learning outcome references;
- status;
- published version.

---

# 117. Experiment Version Module

Owns the exact configuration of a specific experiment version.

An attempt must reference an exact version.

---

# 118. Equipment Module

Represents experiment apparatus.

Examples may include:

- beaker;
- burette;
- voltmeter;
- measuring cylinder;
- thermometer;
- balance.

The architecture must remain subject-neutral.

---

# 119. Material Module

Represents materials used by experiments.

For Chemistry this may include:

- substances;
- solutions;
- samples.

For future Biology, Physics or Agriculture, the same domain can represent relevant experimental materials.

---

# 120. Variable Module

Represents:

- independent variables;
- dependent variables;
- controlled variables;
- environmental variables.

---

# 121. Procedure Module

Owns experiment steps and procedural rules.

---

# 122. Scientific Model Module

Owns or references the validated scientific model configuration.

The model determines scientific behaviour.

---

# 123. Simulation Module

Executes the scientific model.

Initial implementation should remain inside `laboratory-service`.

No separate simulation microservice is initially required.

---

# 124. Future Simulation Extraction

Only if justified by:

- computation;
- independent scaling;
- specialised runtime;
- reliability isolation;

may the platform introduce:

```text
simulation-execution-service
```

---

# 125. Attempt Module

Owns:

- learner;
- experiment version;
- start;
- state;
- completion;
- submission.

---

# 126. Observation Module

Captures qualitative observations.

Example:

> The solution changed colour.

---

# 127. Measurement Module

Captures quantitative results.

Example:

```text
Temperature = 42 °C
```

---

# 128. Experimental Data Module

Supports:

- trials;
- measurements;
- variable sets;
- datasets.

---

# 129. Analysis Module

Stores experiment-specific learner analysis.

Examples:

- calculations;
- trends;
- graphs;
- interpretation.

---

# 130. Reflection Module

Captures learner reasoning after experimentation.

---

# 131. Laboratory Evidence Module

Creates experiment-related evidence.

It does not determine overall learner mastery.

---

# 132. Laboratory Governance Module

Supports:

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
Archived
```

---

# 133. Scientific Model Registry

A future Scientific Model Registry may become a reusable capability within Laboratory.

It may manage:

- model ID;
- model version;
- assumptions;
- validation status;
- supported variables.

It should initially remain a module rather than a service.

---

# 134. Content Governance

Content governance is conceptually cross-cutting but remains implemented within owning domains initially.

Example:

```text
Curriculum module in Knowledge Service
  └── Governance

Library module in Knowledge Service
  └── Governance

Assessment module in Learning Service
  └── Governance

Laboratory Service
  └── Governance
```

Do not introduce a separate governance microservice unless future workflow complexity justifies it.

---

# 135. Event-Driven Service Integration

Backend business services communicate through Kafka events.

Example:

```text
Assessment module in Learning Service
        ↓
AssessmentMarked
        ↓
Kafka
        ↓
Learner Progress
```

---

# 136. Event Publishing Responsibility

The service that owns the business change publishes the event.

Examples:

```text
Organisation Service
   → MembershipCreated

Library module in Knowledge Service
   → ResourcePublished

Learning Service
   → PracticeCompleted

Assessment module in Learning Service
   → AssessmentMarked

Laboratory Service
   → ExperimentCompleted
```

---

# 137. Standard Event Envelope

Events should contain a common envelope such as:

```text
eventId
eventType
eventVersion
occurredAt
producer
correlationId
payload
```

The dedicated Kafka architecture document will define exact contracts.

---

# 138. Local Projection Pattern

A service may maintain a local projection.

Example:

```text
Curriculum
   ↓
ConceptUpdated
   ↓
Kafka
   ↓
Learning Service
   ↓
Local Concept Projection
```

The projection must remain clearly non-authoritative.

---

# 139. Outbox Pattern

Where transactional consistency between database writes and event publication matters, the service should use an outbox pattern.

Conceptually:

```text
Business Transaction
├── Domain Data
└── Outbox Event
        ↓
Publisher
        ↓
Kafka
```

---

# 140. Idempotent Event Consumers

Consumers must be capable of handling duplicate delivery.

A typical mechanism may track:

```text
processed_event_id
```

or use domain-level idempotency rules.

---

# 141. Failure Handling

Event processing should support:

- retries;
- dead-letter handling;
- monitoring;
- replay strategy where appropriate.

---

# 142. Frontend-to-Service Mapping

## Learner Profile

```text
Next.js
  ↓
API Gateway
  ↓
Learner Service
```

## Organisation

```text
Next.js
  ↓
API Gateway
  ↓
Organisation Service
```

## Library

```text
Next.js
  ↓
API Gateway
  ↓
Library module in Knowledge Service
```

## Practice

```text
Next.js
  ↓
API Gateway
  ↓
Learning Service
```

## Assessment

```text
Next.js
  ↓
API Gateway
  ↓
Assessment module in Learning Service
```

## Progress

```text
Next.js
  ↓
API Gateway
  ↓
Learner Progress Service
```

## AI

```text
Next.js
  ↓
API Gateway
  ↓
AI Service
```

## Laboratory

```text
Next.js
  ↓
API Gateway
  ↓
Laboratory Service
```

when implemented.

---

# 143. Frontend Feature Mapping

| Frontend Capability | Primary Backend Owner |
|---|---|
| Login | Authentication |
| Learner Profile | Learner |
| School Membership | Organisation |
| Coaching Relationship | Organisation |
| Curriculum Browser | Curriculum |
| Digital Library | Library |
| Reader | Library |
| Bookmark | Library |
| Learning Plan | Learning |
| Practice | Learning |
| Revision | Learning |
| Assessment | Assessment |
| Progress | Learner Progress |
| AI Tutor | AI |
| Study Group | Learning |
| Notifications | Notification |
| Analytics | Analytics |
| Subscription Access | Subscription |
| Virtual Experiment | Laboratory |

---

# 144. Learner Journey Mapping

Example:

```text
Learner chooses Algebra
       ↓
Curriculum module in Knowledge Service
       ↓
Relevant Resources
       ↓
Library module in Knowledge Service
       ↓
Learning Activity
       ↓
Learning Service
       ↓
Practice
       ↓
Assessment
       ↓
Evidence
       ↓
Learner Progress
```

---

# 145. Coaching Journey Mapping

```text
Tutor
  ↓
Organisation Service
  ↓
Coach Relationship
  ↓
Learning Service
  ↓
Assigned Activity
  ↓
Learner completes work
  ↓
Learner Progress
  ↓
Tutor views authorised evidence
```

---

# 146. School Journey Mapping

```text
School
  ↓
Organisation Service
  ↓
Class / Teacher Assignment
  ↓
Learning Service
  ↓
Assessment
  ↓
Learner Progress
  ↓
Teacher Dashboard
```

---

# 147. Independent Learning Journey

```text
Learner
  ↓
Curriculum
  ↓
Library
  ↓
Learning
  ↓
Practice
  ↓
Progress
```

Organisation Service is not required for ordinary independent learning.

---

# 148. Future Laboratory Journey

```text
Learner
  ↓
Laboratory
  ↓
Experiment
  ↓
Simulation
  ↓
Observation
  ↓
Measurement
  ↓
Analysis
  ↓
Reflection
  ↓
Experiment Evidence
  ↓
Learner Progress
```

---

# 149. Authoritative Data Matrix

| Data | Authority |
|---|---|
| User | Authentication |
| Learner Profile | Learner |
| Organisation | Organisation |
| Organisation Membership | Organisation |
| Coaching Relationship | Organisation |
| Curriculum | Curriculum |
| Concept | Curriculum |
| Resource | Library |
| Reading Position | Library |
| Learning Activity | Learning |
| Practice Attempt | Learning |
| Assessment | Assessment |
| Submission | Assessment |
| Assessment Result | Assessment |
| Evidence Interpretation | Learner Progress |
| Learning Gap | Learner Progress |
| Recommendation | Learner Progress |
| AI Explanation | AI |
| Subscription | Subscription |
| Entitlement | Subscription |
| Notification | Notification |
| Analytics Metric | Analytics |
| Audit Record | Audit |
| Experiment | Laboratory |
| Experiment Version | Laboratory |
| Simulation State | Laboratory |
| Experiment Attempt | Laboratory |

---

# 150. Derived Information Matrix

Derived information may include:

- mastery indicators;
- learning gaps;
- recommendations;
- analytics;
- AI interpretations;
- difficulty estimates.

Derived data may be recalculated when new evidence arrives.

---

# 151. Cross-Service ID Rules

Cross-service references should use stable identifiers.

Examples:

```text
user_id
learner_id
organisation_id
concept_id
resource_id
learning_activity_id
assessment_id
experiment_id
```

A reference does not transfer ownership.

---

# 152. No Cross-Service Foreign Keys

This is prohibited:

```text
learning_schema.activity.concept_id
       ↓
FOREIGN KEY
       ↓
knowledge_schema.concept
```

The reference is logical only.

---

# 153. Security Responsibility

Authentication determines identity.

Business services determine resource-level authorisation.

Example:

```text
Authentication:
User has TEACHER role

Organisation Service:
Teacher is assigned to Class A

Learner Progress:
Requested learner belongs to authorised context
```

Authorisation is therefore not just a role check.

---

# 154. Entitlement Responsibility

Subscription determines commercial capability access.

Example:

```text
User authenticated
      +
Permission granted
      +
VIRTUAL_LAB entitlement active
      ↓
Laboratory feature available
```

---

# 155. Service Discovery

Spring Boot services should register with Eureka where appropriate.

Services should not hardcode internal network locations.

---

# 156. Object Storage

Library files and Laboratory assets should use object storage.

Examples:

```text
Library:
PDF
EPUB
Video
Audio
Image
```

Future Laboratory:

```text
3D model
2D asset
Simulation media
Experiment package
```

---

# 157. Service Scaling

Each service may scale independently where justified.

Examples:

- AI Service may require compute scaling.
- Library may need high read throughput.
- Analytics may require asynchronous processing.
- future simulation execution may require specialised scaling.

Do not split services merely to achieve theoretical scalability.

---

# 158. Deployment Independence

Each deployed service should be capable of independent deployment.

However, independent deployability does not require uncontrolled release incompatibility.

Event and API compatibility must be preserved.

---

# 159. Versioning

Versioning should be considered for:

- external APIs;
- Kafka events;
- published resources where required;
- assessments where history requires it;
- experiments;
- scientific models.

---

# 160. Observability

Each service should provide:

- health endpoint;
- structured logging;
- metrics;
- correlation IDs;
- Kafka consumer monitoring;
- error reporting.

The dedicated observability document will define detailed standards.

---

# 161. Service Boundary Rules

The following rules apply:

1. Authentication owns user identity.
2. Learner owns learner profile.
3. Organisation owns memberships and coaching relationships.
4. Curriculum owns knowledge structure.
5. Library owns resources and reading.
6. Learning owns activities, practice and revision.
7. Assessment owns formal assessment.
8. Learner Progress interprets evidence.
9. AI assists but is not authoritative.
10. Subscription owns commercial entitlements.
11. Laboratory owns experiments and simulation.
12. Analytics is derived.
13. Notifications deliver messages but do not own triggering business facts.
14. Audit records significant actions.
15. No cross-service SQL.
16. No cross-service database foreign keys.
17. Kafka events represent business changes.
18. Local projections are non-authoritative.
19. Do not create microservices for every module.
20. A learner may exist independently of an organisation.

---

# 162. Avoided Microservices

The architecture intentionally avoids creating separate services such as:

```text
bookmark-service
highlight-service
reader-service
reading-history-service
practice-service
revision-service
goal-service
study-group-service
coach-service
teacher-service
question-service
mastery-service
gap-service
recommendation-service
measurement-service
observation-service
experiment-version-service
```

unless genuine future needs justify extraction.

---

# 163. When to Split a Module Into a Service

A module may become a separate service if there is a real reason such as:

- independent ownership team;
- specialised scaling;
- distinct security boundary;
- separate deployment lifecycle;
- specialised runtime;
- major operational isolation requirement;
- clear independent business domain.

A module should **not** become a service merely because:

> "It has its own database table."

---

# 164. Recommended Initial Deployment

The first practical implementation does not need every target service.

A reasonable initial deployment may include:

```text
api-gateway
discovery-service
authentication-service
learner-service
organisation-service
knowledge-service / curriculum module
knowledge-service / library module
learning-service
```

Then progressively add:

```text
learning-service / assessment module
learner-progress-service
ai-service
notification-service
analytics-service
audit-service
subscription capability
```

Laboratory is introduced later.

---

# 165. Architecture-Aware Future Development

Even while Laboratory is not implemented:

- learner identifiers must be reusable by Laboratory;
- curriculum concepts must be referenceable by experiments;
- learning activities must be able to reference experiments;
- progress must accept laboratory evidence;
- assessment must be able to reference practical activities;
- entitlement design must permit `VIRTUAL_LAB`;
- analytics must eventually accept experiment events.

This allows Laboratory to be added without redesigning the rest of the platform.

---

# 166. Recommended First Vertical Slice

The first implementation should prove:

```text
Create User
  ↓
Create Learner Profile
  ↓
Choose Subject
  ↓
Browse Curriculum
  ↓
Discover Resource
  ↓
Read Resource
  ↓
Bookmark / Highlight / Note
  ↓
Create Learning Activity
  ↓
Attempt Practice
  ↓
Record Evidence
```

AI may be added once the core data/context boundaries are reliable.

---

# 167. Future Laboratory Vertical Slice

When Laboratory development begins:

```text
Learner logs in
  ↓
Discovers experiment
  ↓
Loads published experiment version
  ↓
Manipulates apparatus / variables
  ↓
Scientific simulation executes
  ↓
Learner observes
  ↓
Learner measures
  ↓
Learner analyses
  ↓
Learner reflects
  ↓
Attempt completes
  ↓
ExperimentCompleted event
  ↓
Learner Progress consumes evidence
```

---

# 168. Final Service Topology

```text
                         USERS
                           │
                           ▼
                        Next.js
                           │
                           ▼
                      API Gateway
                           │
       ┌───────────────────┼────────────────────┐
       ▼                   ▼                    ▼
 Authentication         Learner            Organisation
     Service            Service              Service
       │                   │                    │
       └───────────────────┼────────────────────┘
                           │
        ┌──────────────────┼──────────────────┐
        ▼                  ▼                  ▼
   Curriculum           Library           Learning
     Service            Service            Service
        │                  │                  │
        └──────────────────┼──────────────────┘
                           │
              ┌────────────┴────────────┐
              ▼                         ▼
        Assessment                  Laboratory
          Service                Future Service
              │                         │
              └────────────┬────────────┘
                           ▼
                   Learner Progress
                        Service
                           │
                           ▼
                         Kafka
                           │
          ┌────────────────┼─────────────────┐
          ▼                ▼                 ▼
         AI          Notification        Analytics
      Service          Service            Service
                           │
                           ▼
                       Audit Service

              Subscription / Entitlement
                     Service/Module
```

---

# 169. Final Design Principle

The architecture should preserve the following distinctions:

```text
User
  ≠
Learner

Learner
  ≠
School Membership

Role
  ≠
Relationship

Permission
  ≠
Entitlement

Reading
  ≠
Understanding

Practice
  ≠
Assessment

Activity
  ≠
Evidence

Evidence
  ≠
Mastery

AI Explanation
  ≠
Educational Truth

Simulation Result
  ≠
AI-Generated Result
```

The service design must therefore support one coherent educational ecosystem without merging responsibilities that should remain separate.

The final principle is:

> **Authentication knows who the user is.  
> Learner Service knows who is learning.  
> Organisation Service knows who is connected educationally.  
> Curriculum knows what can be learned.  
> Library knows what resources exist.  
> Learning knows what the learner is doing to learn.  
> Assessment knows what the learner formally demonstrated.  
> Learner Progress interprets evidence.  
> AI provides intelligent assistance.  
> Subscription determines commercial access.  
> Laboratory provides practical experimentation.  
> Analytics derives insight.  
> Notification communicates.  
> Audit preserves accountability.**

These services together form one learner-centred platform while maintaining clear ownership, modularity and future extensibility.
## Current deployment and module map (CHG-019)

```text
learner-service
knowledge-service
  curriculum (published structure and relationships)
  library (resources, content, reader state and private notes)
learning-service
  learning (goals, activities, practice, feedback and revision)
  assessment (question versions, formal lifecycle and authoritative results)
```

The existing layered packages remain within each module. Shared deployment infrastructure may
provide authentication, persistence transactions and telemetry; it does not transfer domain authority.
Modules communicate through explicit application interfaces when required. They do not import
another module's repositories or write its tables. Local ACID transactions are preferred to artificial
internal Kafka hops. External domain events retain outbox, envelope and idempotency guarantees.
Future extraction is conditional on independent scale, security, ownership, availability or deployment
needs and requires approval. Learner, Authentication and future domains are not consolidated here.
