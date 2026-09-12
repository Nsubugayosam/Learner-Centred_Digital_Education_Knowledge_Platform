# DATA ARCHITECTURE & DATABASE DESIGN

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Data Architecture & Database Design
**Version:** 1.0
**Status:** Design Baseline
**Parent Documents:** System Architecture Document; Detailed Service & Module Design

---

# 1. Purpose

This document defines how data is organised, owned, stored, related, exchanged, and protected within the Learner-Centred Digital Education and Knowledge Platform.

It translates the service and module architecture into a database architecture based on:

* PostgreSQL;
* one database with separate schema per service;
* clear data ownership;
* no cross-schema direct SQL;
* event-driven integration through Kafka;
* local projections where services require information owned elsewhere;
* authoritative versus derived data;
* stable identifiers;
* controlled data lifecycle.

The purpose is to ensure that the platform does not become a collection of services sharing an uncontrolled database.

The fundamental rule is:

> **Every important business record has one authoritative owner.**

---

# 2. Data Architecture Principles

## 2.1 Single PostgreSQL Database, Separate Schemas

The initial architecture uses one PostgreSQL database:

```text
education_platform_db
```

with separate schemas:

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

The exact schema list may evolve as services evolve.

---

# 3. Schema Ownership

Each service owns its schema.

| Schema                    | Owner                    |
| ------------------------- | ------------------------ |
| `identity_schema`         | Authentication Service   |
| `school_schema`           | School Service           |
| `curriculum_schema`       | Curriculum Service       |
| `library_schema`          | Library Service          |
| `learning_schema`         | Learning Service         |
| `assessment_schema`       | Assessment Service       |
| `learner_progress_schema` | Learner Progress Service |
| `notification_schema`     | Notification Service     |
| `analytics_schema`        | Analytics Service        |
| `audit_schema`            | Audit Service            |

The AI Service may require its own persistence depending on implementation, but AI-derived data must not replace authoritative educational records.

---

# 4. Database Access Rule

A service may access:

```text
its own schema
```

A service may not directly access:

```text
another service's schema
```

For example:

```text
learning-service
        │
        X
        │
        └── SELECT ... FROM library_schema.books
```

is prohibited.

Likewise:

```text
assessment-service
        │
        X
        │
        └── UPDATE learner_progress_schema...
```

is prohibited.

---

# 5. Cross-Service Data Access

When a service needs information owned by another service, there are two main architectural mechanisms.

## Mechanism 1 — Event consumption

A service consumes an event and stores the required information locally.

## Mechanism 2 — Service-controlled integration

A service can expose information through an approved external/API boundary where explicitly required by the architecture.

However, the established backend rule for this platform is:

> **Backend services communicate with one another through Kafka rather than REST.**

Therefore local projections should be preferred for recurring cross-domain read requirements.

---

# 6. Authoritative Data vs Derived Data

The database design distinguishes between two categories.

## Authoritative data

The official source of truth.

Examples:

* user account;
* school;
* learner enrolment;
* curriculum concept;
* book;
* assessment;
* official assessment result.

## Derived data

Information calculated from authoritative information.

Examples:

* mastery indicator;
* learning gap;
* recommendation;
* analytics metric;
* AI-generated explanation;
* topic difficulty estimate.

Derived data may change when new evidence arrives.

---

# 7. Stable Identifiers

Major entities should have stable unique identifiers.

Examples:

```text
user_id
school_id
academic_year_id
learner_id
teacher_id
class_id
stream_id
subject_id
topic_id
subtopic_id
concept_id
resource_id
book_id
edition_id
learning_activity_id
learning_session_id
practice_attempt_id
question_id
assessment_id
submission_id
evidence_id
progress_id
```

The exact ID generation strategy should be standardised across services during implementation.

The important rule is:

> An identifier identifies an entity; it does not transfer ownership of that entity.

---

# 8. Cross-Service References

Suppose the Assessment Service stores:

```text
concept_id
```

inside a question record.

That does **not** mean Assessment owns the concept.

It means:

```text
Assessment
    │
    └── references concept_id
```

while:

```text
Curriculum Service
    │
    └── owns Concept
```

The relationship is therefore represented by an identifier rather than a cross-schema foreign key.

---

# 9. Authentication Schema

Schema:

```text
identity_schema
```

Owned by:

```text
authentication-service
```

---

# 10. Core Identity Entities

Conceptually:

```text
User
Role
Permission
UserRole
RolePermission
Credential
AuthenticationSession
```

A simplified model:

```text
User
 │
 ├── UserRole
 │       │
 │       └── Role
 │               │
 │               └── RolePermission
 │                         │
 │                         └── Permission
 │
 └── Credential / Authentication data
```

---

# 11. User Entity

The User represents platform identity.

Possible conceptual fields include:

```text
user_id
username / login identifier
display information
status
created_at
updated_at
```

The exact fields are to be determined during entity-level design.

The User entity should not contain school-specific enrolment information.

---

# 12. Role Entity

Represents an RBAC role.

Examples may include:

```text
SUPER_ADMIN
EDUCATION_ADMIN
SCHOOL_ADMIN
TEACHER
LEARNER
CONTENT_MANAGER
```

The final role catalogue must be based on actual platform responsibilities.

---

# 13. Permission Entity

Represents an individual operation permission.

Conceptually:

```text
RESOURCE:ACTION
```

Examples:

```text
LIBRARY:READ
LIBRARY:MANAGE
ASSESSMENT:CREATE
ASSESSMENT:MARK
CURRICULUM:MANAGE
USER:MANAGE
```

---

# 14. School Schema

Schema:

```text
school_schema
```

Owned by:

```text
school-service
```

---

# 15. School Data Model

Major entities:

```text
School
AcademicYear
Class
Stream
SubjectOffering
TeacherAssignment
LearnerEnrollment
```

Relationship:

```text
School
 │
 └── AcademicYear
       │
       └── Class
            │
            └── Stream
```

---

# 16. School Entity

Represents an educational institution.

Conceptually:

```text
school_id
name
status
location/reference information
created_at
updated_at
```

The exact information collected depends on business requirements.

---

# 17. Academic Year

Represents an academic period.

```text
academic_year_id
school_id
name
start_date
end_date
status
```

`school_id` references a School entity owned by the same service.

---

# 18. Class and Stream

A class represents an academic level/group.

A stream represents a subdivision where applicable.

Conceptually:

```text
Class
 │
 ├── Stream A
 ├── Stream B
 └── Stream C
```

These are owned by School Service.

---

# 19. Learner Enrolment

Learner enrolment represents the learner's organisational relationship.

Conceptually:

```text
learner_id
school_id
academic_year_id
class_id
stream_id
status
```

The `learner_id` references identity managed by Authentication Service, but School Service remains the authority for enrolment.

---

# 20. Teacher Assignment

Represents the relationship between teachers and educational organisation.

Examples:

```text
teacher_id
school_id
academic_year_id
class_id
subject_id
```

Where `subject_id` is owned by Curriculum Service, School Service stores the reference rather than owning the subject.

---

# 21. Curriculum Schema

Schema:

```text
curriculum_schema
```

Owned by:

```text
curriculum-service
```

---

# 22. Curriculum Data Model

Major entities:

```text
Curriculum
CurriculumVersion
Subject
Topic
Subtopic
Concept
LearningOutcome
Prerequisite
KnowledgeRelationship
```

Conceptual structure:

```text
Curriculum
   │
   └── Curriculum Version
          │
          └── Subject
                │
                └── Topic
                      │
                      └── Subtopic
                            │
                            └── Concept
```

---

# 23. Curriculum Version

Curricula can change.

Therefore the system should not assume that one curriculum definition exists forever.

Conceptually:

```text
Curriculum
   │
   ├── Version 1
   ├── Version 2
   └── Version 3
```

This allows historical resources and learning records to remain associated with the appropriate curriculum context.

---

# 24. Subject

A Subject belongs to the curriculum domain.

Examples:

```text
Mathematics
Biology
Physics
English
History
```

The actual supported subjects are data rather than hardcoded software structures.

---

# 25. Topic and Subtopic

Topics organise subject knowledge.

Example:

```text
Mathematics
   │
   └── Algebra
        │
        ├── Expressions
        ├── Equations
        └── Inequalities
```

---

# 26. Concept

The Concept is an important entity in the architecture.

A concept represents a meaningful unit of knowledge.

For example:

```text
Subject: Biology
Topic: Plant Biology
Concept: Photosynthesis
```

Concepts can become the common reference point between:

* resources;
* learning activities;
* questions;
* assessments;
* evidence;
* progress;
* AI assistance.

---

# 27. Learning Outcome

A learning outcome defines an expected educational result.

A concept may have one or more learning outcomes.

For example:

```text
Concept
   ↓
Learning Outcome
```

This enables the platform to move beyond merely tracking content consumption.

---

# 28. Knowledge Relationships

Knowledge relationships describe connections.

Examples:

```text
Concept A
   ↓ prerequisite
Concept B

Concept A
   ↓ related-to
Concept C

Concept A
   ↓ applied-in
Concept D
```

These relationships can support future learning-path and AI functionality.

---

# 29. Library Schema

Schema:

```text
library_schema
```

Owned by:

```text
library-service
```

---

# 30. Library Data Model

Major entities:

```text
Resource
Book
Edition
Author
Publisher
ResourceFile
ResourceAccess
ReadingPosition
ReadingHistory
Bookmark
Highlight
Annotation
ResourceMapping
```

---

# 31. Resource Entity

A Resource represents an educational resource.

Conceptually:

```text
resource_id
resource_type
title
description
status
access_level
metadata
created_at
updated_at
```

A resource may represent:

* book;
* document;
* video;
* audio;
* other educational material.

---

# 32. Book and Edition

The architecture separates the conceptual book from its edition.

```text
Book
 │
 └── Edition
       │
       └── Digital Resource
```

This prevents different editions from becoming unrelated resources.

---

# 33. Author and Publisher

Books may reference authors and publishers.

These remain inside the Library domain unless future requirements establish them as independently managed entities.

---

# 34. Resource File

The database should primarily store metadata and references to actual files.

Conceptually:

```text
Resource
   │
   └── ResourceFile
          │
          └── storage reference
```

The actual PDF/EPUB/audio/video file can be stored in object/file storage.

---

# 35. Resource Mapping

Resources can be mapped to curriculum concepts.

Example:

```text
Textbook Chapter
       │
       ├── Subject
       ├── Topic
       └── Concept
```

The mapping should store references to curriculum identifiers.

It should not create cross-schema foreign keys.

---

# 36. Reading Data

Reading-related entities may include:

```text
ReadingPosition
ReadingHistory
Bookmark
Highlight
Annotation
```

These belong to Library because they are tied closely to resource interaction.

---

# 37. Reading Position

Represents where a learner stopped reading.

Conceptually:

```text
user_id
resource_id
position
last_accessed_at
```

The exact representation depends on the resource format.

---

# 38. Reading History

Records resource interaction over time.

Examples:

```text
resource opened
chapter reached
reading session
resource completed
```

Reading history should not be interpreted as proof of mastery.

---

# 39. Bookmark

A bookmark connects a learner to a location within a resource.

```text
user_id
resource_id
location
label
created_at
```

---

# 40. Highlight

A highlight represents a selected passage.

Conceptually:

```text
user_id
resource_id
location
selected_content_reference
created_at
```

The system should be careful about storing duplicated large text blocks where unnecessary.

---

# 41. Annotation

Annotations allow learners to attach their own notes to resource locations.

This is different from general learning notes because the annotation is explicitly anchored to a resource.

---

# 42. Learning Schema

Schema:

```text
learning_schema
```

Owned by:

```text
learning-service
```

---

# 43. Learning Data Model

Major entities:

```text
LearningActivity
LearningSession
LearningGoal
LearningPlan
Practice
PracticeAttempt
Exercise
RevisionActivity
LearningPathway
LearnerNote
```

The exact notebook boundary should be refined during implementation.

---

# 44. Learning Activity

Represents a structured learning action.

Conceptually:

```text
learning_activity_id
learner_id
activity_type
concept_id
resource_id
status
started_at
completed_at
```

References to concepts and resources are identifiers owned by other services.

---

# 45. Learning Session

Represents a period or context of learning.

A session may contain multiple activities.

```text
LearningSession
   │
   ├── Activity
   ├── Activity
   └── Activity
```

---

# 46. Learning Goal

Represents a learner's learning objective.

Examples:

```text
Understand quadratic equations
Complete Biology revision
Prepare for an assessment
```

Goals should not automatically become permanent learner attributes.

---

# 47. Learning Plan

A learning plan can organise multiple activities.

Example:

```text
Goal
  ↓
Learning Plan
  ├── Read
  ├── Practice
  ├── Review
  └── Assessment
```

---

# 48. Practice Data

Practice should maintain attempts and outcomes.

Conceptually:

```text
Practice
   │
   └── PracticeAttempt
          │
          └── response / outcome
```

Practice evidence can later be published to Learner Progress.

---

# 49. Revision Activity

Revision activities are learning activities designed to revisit knowledge.

Examples:

```text
Review concept
Retrieve from memory
Redo questions
Explain in own words
```

The Learning Service owns the activity.

The Learner Progress Service may recommend it.

---

# 50. Assessment Schema

Schema:

```text
assessment_schema
```

Owned by:

```text
assessment-service
```

---

# 51. Assessment Data Model

Major entities:

```text
Question
QuestionOption
QuestionBank
Assessment
AssessmentQuestion
Assignment
Quiz
PastPaper
Submission
SubmissionAnswer
Mark
Rubric
Feedback
Grade
```

---

# 52. Question

A Question is an assessable item.

Conceptually:

```text
question_id
question_type
question_text
subject_id
topic_id
concept_id
difficulty
status
```

The curriculum identifiers are references.

The Curriculum Service remains the authority for the underlying concepts.

---

# 53. Question Bank

A Question Bank groups questions.

It may support:

* subject;
* topic;
* concept;
* curriculum;
* question type;
* difficulty;
* status.

---

# 54. Assessment

Represents a formal assessment instance.

```text
Assessment
   │
   └── AssessmentQuestion
```

An assessment can contain multiple questions.

---

# 55. Submission

Represents a learner's attempt at an assessment.

```text
Assessment
    ↓
Submission
    ↓
SubmissionAnswer
```

The Assessment Service owns the submission.

---

# 56. Mark and Grade

Marks and grades produced by official assessment processes belong to Assessment Service.

This is important because:

```text
Assessment result
```

must remain distinct from:

```text
AI interpretation
```

or:

```text
Progress indicator
```

---

# 57. Feedback

Assessment feedback belongs to the assessment process.

However, AI may later assist in generating explanations of mistakes.

The authoritative assessment feedback remains distinguishable from AI-generated assistance.

---

# 58. Learner Progress Schema

Schema:

```text
learner_progress_schema
```

Owned by:

```text
learner-progress-service
```

---

# 59. Progress Data Model

Major entities:

```text
LearningEvidence
ConceptProgress
MasteryIndicator
LearningGap
LearnerStrength
DevelopmentArea
ProgressSnapshot
Recommendation
RevisionRecommendation
```

---

# 60. Learning Evidence

Evidence is central to the Progress domain.

Possible evidence sources:

```text
RESOURCE_INTERACTION
LEARNING_ACTIVITY
PRACTICE
ASSESSMENT
LEARNER_EXPLANATION
TEACHER_OBSERVATION
```

Conceptually:

```text
evidence_id
learner_id
concept_id
source_type
source_id
evidence_value
recorded_at
```

The exact evidence model must remain flexible enough to accommodate different evidence types.

---

# 61. Source Traceability

Every important piece of learning evidence should retain its origin.

For example:

```text
Evidence
   │
   ├── source_type = ASSESSMENT
   └── source_id = assessment/submission identifier
```

This makes progress interpretable.

Instead of:

> "The system thinks the learner is struggling."

the platform can explain:

> "Recent practice and assessment evidence indicate that this concept may require further revision."

---

# 62. Concept Progress

Represents the learner's current development against a concept.

Conceptually:

```text
learner_id
concept_id
progress_state
evidence_count
last_evaluated_at
```

The exact progress algorithm is outside this document.

---

# 63. Mastery Indicator

A mastery indicator represents the current interpretation of evidence.

Possible states might eventually include:

```text
NOT_STARTED
EXPLORING
DEVELOPING
PROFICIENT
STRONG
```

The final terminology must be decided with educational stakeholders.

The key principle is that mastery is dynamic.

---

# 64. Learning Gap

Represents an identified area requiring additional support.

It should retain:

* concept;
* learner;
* evidence basis;
* detection date;
* current state;
* resolution/update history.

A gap should not be treated as a permanent learner label.

---

# 65. Recommendation

A recommendation identifies a possible next action.

Examples:

```text
Review concept
Read another resource
Attempt practice
Ask for explanation
Complete revision activity
```

Recommendations are derived information.

They are not equivalent to authoritative learner records.

---

# 66. Notification Schema

Schema:

```text
notification_schema
```

Owned by:

```text
notification-service
```

---

# 67. Notification Data Model

Possible entities:

```text
Notification
NotificationPreference
NotificationTemplate
DeliveryAttempt
```

Example:

```text
Notification
   │
   ├── recipient
   ├── type
   ├── content
   └── status
```

---

# 68. Analytics Schema

Schema:

```text
analytics_schema
```

Owned by:

```text
analytics-service
```

Analytics data is derived.

Examples:

```text
LearnerMetrics
ClassMetrics
SchoolMetrics
AssessmentMetrics
ResourceMetrics
LearningMetrics
```

Analytics should be rebuildable or refreshable from authoritative data where practical.

---

# 69. Audit Schema

Schema:

```text
audit_schema
```

Owned by:

```text
audit-service
```

Possible entity:

```text
AuditRecord
```

Conceptually:

```text
audit_id
actor_user_id
action
resource_type
resource_id
timestamp
result
metadata
```

Audit records should preserve enough context to investigate significant system actions.

---

# 70. AI Data

AI may require persistence for:

* conversations;
* conversation messages;
* retrieval metadata;
* AI-generated artefacts;
* embeddings/index metadata;
* AI interaction history.

However, these records are not substitutes for authoritative educational records.

For example:

```text
AI explanation
```

does not replace:

```text
Curriculum concept
```

and:

```text
AI interpretation of learner performance
```

does not replace:

```text
Official assessment result
```

---

# 71. Cross-Domain Relationship Model

The central data relationship is:

```text
Curriculum
   │
   ▼
Concept
   │
   ├──────────────┐
   │              │
   ▼              ▼
Resource       Learning Activity
   │              │
   │              ▼
   │           Practice
   │              │
   │              ▼
   │          Assessment
   │              │
   │              ▼
   └────────► Learning Evidence
                     │
                     ▼
              Concept Progress
                     │
                     ▼
              Recommendation
```

This is the most important cross-domain data relationship in the platform.

---

# 72. Example: One Concept Across the Platform

Suppose:

```text
concept_id = C123
```

represents:

> Linear Equations

That identifier may appear as a reference in:

```text
Library
    resource → C123

Learning
    activity → C123

Assessment
    question → C123

Progress
    evidence → C123
    progress → C123

AI
    context → C123
```

But ownership remains:

```text
Curriculum Service
       ↓
C123
```

---

# 73. No Cross-Schema Foreign Keys

A database relationship such as:

```text
assessment_schema.question
       ↓
FOREIGN KEY
       ↓
curriculum_schema.concept
```

should not be used.

Instead:

```text
question.concept_id
```

is stored as a reference identifier.

The application enforces the relationship through domain integration.

---

# 74. Why This Matters

Without this rule, the services would appear separate but would actually remain tightly coupled through the database.

For example:

```text
Curriculum changes database structure
        ↓
Assessment database breaks
        ↓
Learning database breaks
```

Schema ownership prevents this kind of hidden coupling.

---

# 75. Kafka Event Data

Events should contain enough information for consumers to process the event without querying another service.

For example:

```text
AssessmentCompleted
```

may conceptually contain:

```text
event_id
event_type
occurred_at
assessment_id
submission_id
learner_id
result information
relevant concept references
```

The exact event schema belongs to the event contract design.

---

# 76. Event Envelope

A standard event envelope can conceptually contain:

```text
event_id
event_type
event_version
occurred_at
producer
correlation_id
payload
```

This should be standardised across services.

---

# 77. Event Versioning

Events may evolve.

Therefore events should have versions.

Example:

```text
AssessmentCompleted.v1
AssessmentCompleted.v2
```

Consumers should be protected from uncontrolled breaking changes.

---

# 78. Local Projection Example

Suppose Assessment needs curriculum concept names for displaying questions.

The flow can be:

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
assessment_schema.concept_projection
```

Assessment then reads:

```text
assessment_schema.concept_projection
```

rather than:

```text
curriculum_schema.concept
```

---

# 79. Projection Is Not Ownership

The projection:

```text
assessment_schema.concept_projection
```

does not become the authoritative concept.

It is merely:

> A local representation of information needed by Assessment.

The Curriculum Service remains authoritative.

---

# 80. Data Consistency Model

The architecture intentionally uses different consistency levels.

## Strong local consistency

Within one service's own transaction.

Example:

```text
Assessment
Submission
Mark
Grade
```

can be updated transactionally within Assessment Service.

## Eventual consistency

Between services.

Example:

```text
Assessment Result
       ↓
Kafka
       ↓
Progress
```

Progress may update shortly after the assessment result is committed.

---

# 81. Data Lifecycle

Important records should have clear lifecycle states.

Examples:

```text
Content:
Draft → Review → Approved → Published → Archived

Assessment:
Draft → Published → Open → Closed → Archived

Learning Activity:
Planned → Available → Started → Completed

Recommendation:
Generated → Available → Accepted/Dismissed/Expired
```

Exact state models belong to each service's detailed design.

---

# 82. Soft Deletion and Archiving

Not all records should simply be physically deleted.

Where historical integrity matters, the platform should support:

* status changes;
* archival;
* retention policies;
* audit history.

For example, a published textbook should not necessarily disappear from historical learning records simply because it is no longer available for new learners.

---

# 83. Historical Learning Records

Learning evidence and assessment history should preserve historical context.

For example, if curriculum version 1 changes to version 2:

```text
Old Assessment
    ↓
Curriculum Version 1
```

should remain interpretable.

Historical records should not be silently rewritten to appear as though they occurred under a later curriculum.

---

# 84. Data Privacy

Learner information must be handled carefully.

The architecture should apply:

* least-privilege access;
* role-based access;
* data minimisation;
* controlled data exposure;
* appropriate retention;
* auditability.

AI should receive only information necessary for the requested learning task.

---

# 85. Data Security

Database access should follow service ownership.

Conceptually:

```text
Library Service
      │
      ▼
library_schema
```

and:

```text
Assessment Service
      │
      ▼
assessment_schema
```

Database credentials and privileges should prevent ordinary services from modifying other schemas.

---

# 86. Backup and Recovery

The PostgreSQL database requires:

* regular backups;
* recovery procedures;
* backup validation;
* retention policies;
* disaster recovery planning.

The actual backup infrastructure belongs to the deployment/operations design.

---

# 87. Data Migration

Schema changes should be managed through controlled database migration tooling.

Changes should be:

* versioned;
* repeatable;
* reviewable;
* tested.

Services should not depend on manually modifying production tables.

---

# 88. Search Data

Search can operate over:

* books;
* resources;
* curriculum concepts;
* questions;
* learning materials.

Search indexes should be treated as derived data.

The authoritative source remains the owning service.

For example:

```text
Library Database
       ↓
Search Index
```

If an index is lost, it should be possible to rebuild it from authoritative data.

---

# 89. AI Retrieval Data

The same principle applies to AI retrieval indexes.

```text
Approved Educational Content
       ↓
Processing
       ↓
Retrieval Index
```

The index is derived.

The approved educational content remains authoritative.

---

# 90. Data Flow Example

A complete example:

```text
Learner
   │
   ▼
Reads textbook
   │
   ▼
Library Service
   │
   ▼
Reading evidence
   │
   ▼
Kafka
   │
   ▼
Learner Progress
```

Then:

```text
Learner
   │
   ▼
Practice
   │
   ▼
Learning Service
   │
   ▼
Practice evidence
   │
   ▼
Kafka
   │
   ▼
Learner Progress
```

Then:

```text
Learner
   │
   ▼
Assessment
   │
   ▼
Assessment Service
   │
   ▼
AssessmentCompleted
   │
   ▼
Kafka
   │
   ▼
Learner Progress
```

Finally:

```text
Multiple evidence sources
          │
          ▼
Learner Progress
          │
          ▼
Concept interpretation
          │
          ▼
Revision recommendation
```

---

# 91. Core Data Ownership Table

| Data               | Authoritative Owner | Consumers                         |
| ------------------ | ------------------- | --------------------------------- |
| User               | Authentication      | Most services                     |
| Role               | Authentication      | Gateway/services                  |
| Permission         | Authentication      | Gateway/services                  |
| School             | School              | Multiple services                 |
| Learner enrolment  | School              | Learning, Assessment, Progress    |
| Curriculum         | Curriculum          | Learning, Library, Assessment, AI |
| Subject            | Curriculum          | Multiple services                 |
| Topic              | Curriculum          | Multiple services                 |
| Concept            | Curriculum          | Multiple services                 |
| Resource           | Library             | Learning, AI, Analytics           |
| Book               | Library             | Learning, AI, Analytics           |
| Reading history    | Library             | Progress, Analytics               |
| Learning activity  | Learning            | Progress, Analytics               |
| Practice attempt   | Learning            | Progress, Analytics               |
| Assessment         | Assessment          | Progress, Analytics               |
| Submission         | Assessment          | Progress, Analytics               |
| Official result    | Assessment          | Progress, Analytics               |
| Learning evidence  | Progress            | Analytics, AI where appropriate   |
| Progress indicator | Progress            | Learner/Teacher interfaces        |
| Recommendation     | Progress            | Learning, Notification            |
| Notification       | Notification        | Users                             |
| Analytics          | Analytics           | Dashboards                        |
| Audit record       | Audit               | Administrators/Auditors           |

---

# 92. Database Design Rule for the Learner Journey

The database architecture must preserve this relationship:

```text
KNOWLEDGE
    ↓
RESOURCE
    ↓
LEARNING
    ↓
PRACTICE
    ↓
ASSESSMENT
    ↓
EVIDENCE
    ↓
PROGRESS
```

Each step has a clear owner.

This prevents one service from becoming a dumping ground for the entire learner history.

---

# 93. What Should Not Be Stored Together

The following should not be placed into one generic learner table:

```text
learner
├── books_read
├── assessment_scores
├── curriculum
├── mastery
├── AI_chats
├── school
├── practice
├── notifications
└── everything else
```

That would create an enormous, tightly coupled record.

Instead, learner-related information is distributed according to ownership.

---

# 94. Learner Identity vs Learner Profile vs Learner Progress

These concepts must remain distinct.

### Identity

> Who is this person?

Owned by:

```text Authentication Service
```

### Educational membership

> Where does this learner belong?

Owned by:

```text School Service
```

### Learning progress

> What does the available evidence indicate about this learner's development?

Owned by:

```text Learner Progress Service
```

This separation is fundamental.

---

# 95. Resource vs Learning Record

A book is not a learner record.

```text
Book
   ↓
Library
```

The fact that:

```text
Learner A
```

read:

```text
Book B
```

creates a learner-resource interaction record.

It does not modify the Book entity itself.

---

# 96. Assessment Result vs Mastery

An assessment result is authoritative assessment data.

For example:

```text
Assessment:
80%
```

belongs to Assessment Service.

The interpretation:

```text
Concept appears proficient
```

belongs to Learner Progress.

The two must remain separate.

---

# 97. AI Conversation vs Learning Evidence

An AI conversation may sometimes provide useful learning evidence.

However:

```text
AI conversation
```

is not automatically:

```text
Learning evidence
```

Evidence should only be recorded when the platform intentionally identifies an interaction as meaningful evidence.

This prevents every AI chat message from becoming a learner performance record.

---

# 98. Teacher Observation

Teacher observations may eventually become a formal evidence source.

Conceptually:

```text
Teacher Observation
       ↓
Learning Evidence
       ↓
Learner Progress
```

The original teacher observation should remain traceable.

---

# 99. Data Retention

Different data types may require different retention periods.

For example:

* authentication data;
* assessment history;
* learning evidence;
* audit records;
* notifications;
* temporary AI interaction data.

Retention policies should be defined according to educational, operational, privacy and legal requirements.

This is a policy decision rather than something to hardcode at architecture stage.

---

# 100. Data Architecture Summary

The final data architecture is:

```text
                         PostgreSQL
                              │
          ┌───────────────────┼────────────────────┐
          │                   │                    │
          ▼                   ▼                    ▼
   identity_schema       school_schema      curriculum_schema
          │                   │                    │
          └───────────────────┼────────────────────┘
                              │
          ┌───────────────────┼────────────────────┐
          │                   │                    │
          ▼                   ▼                    ▼
   library_schema       learning_schema    assessment_schema
          │                   │                    │
          └───────────────────┼────────────────────┘
                              │
                              ▼
                   learner_progress_schema
                              │
          ┌───────────────────┼────────────────────┐
          ▼                   ▼                    ▼
 notification_schema   analytics_schema     audit_schema
```

All cross-service communication is controlled through domain boundaries and Kafka events.

---

# 101. Final Data Ownership Principle

The most important database rule is:

> **One authoritative owner per business entity.**

The platform may replicate information for performance, reporting, search or integration.

But replication does not transfer ownership.

Therefore:

```text
Concept
   ↓
Curriculum owns it

Book
   ↓
Library owns it

Assessment Result
   ↓
Assessment owns it

Learning Evidence
   ↓
Progress owns it
```

---

# 102. Final Data Architecture

The complete conceptual model is:

```text
                 AUTHENTICATION
                       │
                       ▼
                    LEARNER
                       │
             ┌─────────┴─────────┐
             ▼                   ▼
           SCHOOL            CURRICULUM
             │                   │
             │                   ▼
             │                CONCEPT
             │                   │
             │          ┌────────┴─────────┐
             │          ▼                  ▼
             │       RESOURCE          LEARNING
             │          │                  │
             │          │                  ▼
             │          │               PRACTICE
             │          │                  │
             │          └────────┬─────────┘
             │                   ▼
             │              ASSESSMENT
             │                   │
             │                   ▼
             │          LEARNING EVIDENCE
             │                   │
             └───────────────────┤
                                 ▼
                         LEARNER PROGRESS
                                 │
                  ┌──────────────┼──────────────┐
                  ▼              ▼              ▼
             GAPS/MASTERY   RECOMMENDATIONS   REVISION
                                 │
                                 ▼
                              LEARNING
```

This data model supports the platform's central objective:

**The system should not merely store educational content and learner activity. It should connect knowledge, resources, learning activity, assessment evidence and learner progress into one coherent learning journey.**

---

# 103. Boundary of This Document

This document establishes the data architecture and major entity model.

It does not yet define:

* every table column;
* exact SQL;
* indexes;
* complete entity relationship diagrams;
* complete API schemas;
* complete Kafka payload schemas;
* migration scripts;
* database performance tuning;
* production backup configuration.

Those belong to implementation-level design.

---

# 104. Document Sequence

The architecture documentation now progresses as follows:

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
```

