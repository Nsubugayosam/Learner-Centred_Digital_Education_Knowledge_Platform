# DATA ARCHITECTURE & DATABASE DESIGN

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Data Architecture & Database Design  
**Version:** 2.0  
**Status:** Design Baseline  
**Parent Documents:** System Architecture Document; Detailed Service & Module Design  
**Primary Database:** PostgreSQL  
**Data Architecture:** One physical database with schema-per-service ownership  
**Messaging:** Apache Kafka  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines how data is:

- organised;
- owned;
- stored;
- referenced;
- exchanged;
- protected;
- projected;
- versioned;
- retained;

within the Learner-Centred Digital Education and Knowledge Platform.

It translates the service architecture into a database architecture based on:

- PostgreSQL;
- one physical database initially;
- separate schema per service;
- clear authoritative ownership;
- no cross-schema direct SQL;
- no cross-service database foreign keys;
- Kafka-based cross-domain communication;
- local projections;
- stable identifiers;
- authoritative versus derived data;
- learner-centred identity;
- organisation-independent learner records;
- future Virtual Laboratory integration.

The fundamental rule remains:

> **Every important business record has one authoritative owner.**

---

# 2. Core Data Architecture Principles

## 2.1 One PostgreSQL Database Initially

The initial physical database is:

```text
education_platform_db
```

Using one database initially reduces:

- infrastructure complexity;
- operational cost;
- backup complexity;
- deployment complexity;

while preserving logical ownership through schemas.

---

## 2.2 Separate Schema Per Service

The target schema structure is:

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
└── laboratory_schema          # introduced when Laboratory is implemented
```

The exact physical schemas may be introduced progressively as services are implemented.

---

# 3. Schema Ownership

| Schema | Authoritative Owner |
|---|---|
| `identity_schema` | Authentication Service |
| `learner_schema` | Learner Service |
| `organisation_schema` | Organisation Service |
| `knowledge_schema` | Knowledge Service: Curriculum and Library modules |
| `learning_schema` | Learning Service: Learning and Assessment modules |
| `learner_progress_schema` | Learner Progress Service |
| `subscription_schema` | Subscription/Entitlement Service or Module |
| `notification_schema` | Notification Service |
| `analytics_schema` | Analytics Service |
| `audit_schema` | Audit Service |
| `laboratory_schema` | Laboratory Service |

The AI Service may have persistence where required, but its data must not replace authoritative educational records.

---

# 4. Database Access Rule

A service may access:

```text
its own schema
```

A service shall not directly query:

```text
another service's schema
```

Example:

```text
learning-service
      X
      ↓
SELECT *
FROM knowledge_schema.concept
```

is prohibited.

Likewise:

```text
learning-service / assessment module
      X
      ↓
UPDATE learner_progress_schema...
```

is prohibited.

---

# 5. Database Credentials

Where practical, each service should have a database principal restricted to its own schema.

Example:

```text
learning_service_db_user
          ↓
learning_schema
```

The same principal should not have unrestricted access to:

```text
knowledge_schema
learner_progress_schema
```

Architecture should be enforced through database permissions where practical rather than relying only on developer convention.

---

# 6. No Cross-Service Foreign Keys

Database foreign keys must not cross service ownership boundaries.

Example:

`learning_schema.learning_activity` may contain:

```text
learner_id
concept_id
organisation_id
```

but must not define database foreign keys to:

```text
learner_schema
knowledge_schema
organisation_schema
```

Those identifiers are external logical references.

---

# 7. Cross-Service Data Access

When a service repeatedly needs information owned elsewhere, the preferred model is:

```text
Authoritative Service
      ↓
Domain Event
      ↓
Kafka
      ↓
Consumer
      ↓
Local Projection
```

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
local_concept_projection
```

The projection is not authoritative.

---

# 8. Authoritative vs Derived Data

## 8.1 Authoritative Data

Authoritative data is the recognised source of truth.

Examples:

- user account;
- learner profile;
- organisation;
- organisation membership;
- coaching relationship;
- curriculum concept;
- library resource;
- learning activity;
- practice attempt;
- assessment;
- assessment result;
- experiment version;
- subscription entitlement.

---

## 8.2 Derived Data

Derived information is calculated or interpreted from authoritative data.

Examples:

- mastery indicator;
- learning gap;
- recommendation;
- analytics metric;
- AI interpretation;
- topic difficulty estimate;
- progress trend.

Derived data may change as new evidence becomes available.

---

# 9. Stable Identifiers

Major entities should use stable unique identifiers.

Examples:

```text
user_id
learner_id
organisation_id
membership_id
coach_relationship_id
curriculum_id
subject_id
topic_id
concept_id
learning_outcome_id
resource_id
book_id
edition_id
learning_activity_id
learning_session_id
practice_attempt_id
assessment_id
submission_id
evidence_id
progress_id
subscription_id
entitlement_id
experiment_id
experiment_version_id
experiment_attempt_id
```

The exact ID-generation strategy should be standardised during implementation.

Possible choices include:

- UUID;
- UUIDv7;
- ULID;

but the architecture does not mandate one in this document.

---

# 10. Identifier Ownership Rule

An identifier references an entity.

It does not transfer ownership.

Example:

```text
learning_schema.question
    concept_id
```

means:

```text
Assessment references Concept
```

not:

```text
Assessment owns Concept
```

Curriculum remains authoritative.

---

# 11. Identity Schema

Schema:

```text
identity_schema
```

Owner:

```text
authentication-service
```

Purpose:

- platform identity;
- authentication;
- roles;
- permissions;
- credentials;
- account lifecycle.

---

# 12. Core Identity Entities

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
 │      └── Role
 │           └── RolePermission
 │                  └── Permission
 │
 └── Credential / Session
```

---

# 13. User Entity

The User represents platform identity.

Potential conceptual fields:

```text
user_id
login_identifier
display_name
status
created_at
updated_at
```

The User entity should not contain:

- school enrolment;
- learner mastery;
- coaching relationship;
- subscription plan details;
- assessment results.

---

# 14. Role Entity

Potential roles include:

```text
SUPER_ADMIN
PLATFORM_ADMIN
EDUCATION_ADMIN
ORGANISATION_ADMIN
TEACHER
TUTOR
COACH
LEARNER
CONTENT_MANAGER
```

Roles should remain separate from organisation relationships.

For example:

```text
role = TEACHER
```

does not answer:

> Which learners may this teacher access?

That requires relationship/context data.

---

# 15. Permission Entity

Permissions may follow:

```text
RESOURCE:ACTION
```

Examples:

```text
LEARNER:VIEW
ORGANISATION:MANAGE
LIBRARY:READ
ASSESSMENT:CREATE
ASSESSMENT:MARK
PROGRESS:VIEW
LABORATORY:START
LABORATORY:PUBLISH
```

---

# 16. Learner Schema

Schema:

```text
learner_schema
```

Owner:

```text
learner-service
```

This is a new first-class schema introduced by the learner-centred architecture.

---

# 17. Learner Entity

The learner is not the same as the authenticated user.

Conceptually:

```text
User
  ↓
Learner
```

Potential fields:

```text
learner_id
user_id
status
education_level_reference
preferred_language
created_at
updated_at
```

`user_id` is an external stable reference to Authentication.

No cross-schema foreign key is used.

---

# 18. Why Learner Data Is Separate

The architecture must distinguish:

```text
User
   ≠
Learner
```

because not every user is a learner.

For example:

- administrator;
- publisher;
- content manager;

may have a user account without a learner profile.

---

# 19. Learner Preference Entity

Possible conceptual data:

```text
learner_preference_id
learner_id
preference_type
preference_value
created_at
updated_at
```

Examples might include:

- interface language;
- accessibility setting;
- preferred learning assistance mode.

Preferences should not encode permanent ability labels.

---

# 20. Learner Profile vs Progress

The learner schema must not store:

```text
mastery_score
learning_gap
concept_strength
```

as authoritative learner-profile fields.

Those belong to Learner Progress.

This prevents the learner profile becoming an uncontrolled dumping ground.

---

# 21. Organisation Schema

Schema:

```text
organisation_schema
```

Owner:

```text
organisation-service
```

This replaces the narrower previous `school_schema`.

It supports multiple educational organisation types.

---

# 22. Organisation Entity

Conceptually:

```text
Organisation
```

Potential fields:

```text
organisation_id
organisation_type
name
status
country
metadata
created_at
updated_at
```

Possible types:

```text
SCHOOL
COACHING_CENTRE
ACADEMY
EDUCATIONAL_PROGRAMME
```

---

# 23. Organisation Membership Entity

Represents membership of a user or learner in an organisation.

Potential fields:

```text
membership_id
organisation_id
user_id
learner_id
membership_role
status
start_date
end_date
created_at
updated_at
```

Not every membership must have a `learner_id`.

For example, an administrator may be an organisation member but not a learner.

---

# 24. Membership Lifecycle

Possible states:

```text
INVITED
PENDING
ACTIVE
SUSPENDED
COMPLETED
ENDED
```

Historical memberships should generally be retained rather than physically deleted where they are needed for audit/history.

---

# 25. School-Specific Entities

For organisations of type `SCHOOL`, the schema may contain:

```text
AcademicYear
Class
Stream
Department
SubjectOffering
LearnerEnrolment
EducatorAssignment
```

---

# 26. Academic Year Entity

Potential fields:

```text
academic_year_id
organisation_id
name
start_date
end_date
status
```

---

# 27. Class Entity

Potential fields:

```text
class_id
organisation_id
academic_year_id
name
education_level_reference
status
```

---

# 28. Stream Entity

Potential fields:

```text
stream_id
class_id
organisation_id
name
status
```

All foreign keys here remain within `organisation_schema`.

---

# 29. Subject Offering Entity

Represents the fact that an organisation offers a curriculum subject.

Potential fields:

```text
subject_offering_id
organisation_id
subject_id
academic_year_id
status
```

`subject_id` is an external logical reference to Curriculum.

No database FK crosses into `knowledge_schema`.

---

# 30. Learner Enrolment Entity

Represents formal organisational enrolment.

Potential fields:

```text
enrolment_id
learner_id
organisation_id
academic_year_id
class_id
stream_id
status
start_date
end_date
```

`learner_id` references the learner logically.

The learner itself remains Learner-owned.

---

# 31. Programme Entity

Supports coaching centres or programmes.

Potential fields:

```text
programme_id
organisation_id
name
description
start_date
end_date
status
```

---

# 32. Cohort Entity

Potential fields:

```text
cohort_id
programme_id
organisation_id
name
status
```

---

# 33. Coaching Relationship Entity

Supports direct learner–tutor relationships.

Potential fields:

```text
coach_relationship_id
learner_id
coach_user_id
organisation_id        nullable
subject_id              nullable
topic_id                nullable
status
start_date
end_date
created_at
updated_at
```

This relationship may exist outside an organisation.

---

# 34. Coaching Scope

A separate scope model may support multiple scoped areas.

Conceptually:

```text
CoachRelationship
   │
   ├── Subject Scope
   ├── Topic Scope
   ├── Programme Scope
   └── Permission Scope
```

Potential entity:

```text
CoachRelationshipScope
```

with:

```text
scope_id
coach_relationship_id
scope_type
scope_reference_id
```

---

# 35. Educator Assignment Entity

Represents organisational educator responsibility.

Potential fields:

```text
educator_assignment_id
organisation_id
educator_user_id
academic_year_id
class_id
stream_id
subject_id
programme_id
status
```

Only relevant fields need to be populated for a particular assignment.

---

# 36. Curriculum Schema

Schema:

```text
knowledge_schema
```

Owner:

```text
knowledge-service / curriculum module
```

---

# 37. Core Curriculum Entities

Conceptually:

```text
CurriculumFramework
EducationLevel
Subject
Topic
Concept
LearningOutcome
ConceptRelationship
CurriculumVersion
```

The exact hierarchy should remain flexible.

---

# 38. Curriculum Framework Entity

Potential fields:

```text
curriculum_id
name
version
authority
status
effective_from
effective_to
```

---

# 39. Subject Entity

Potential fields:

```text
subject_id
curriculum_id
name
code
status
```

---

# 40. Topic / Concept Entities

Conceptually:

```text
Subject
  ↓
Topic
  ↓
Concept
```

Potential concept fields:

```text
concept_id
subject_id
parent_concept_id
name
description
status
```

The implementation must support frameworks that do not follow one fixed tree.

---

# 41. Learning Outcome Entity

Potential fields:

```text
learning_outcome_id
concept_id
description
level_reference
status
```

---

# 42. Concept Relationship Entity

Potential fields:

```text
relationship_id
source_concept_id
target_concept_id
relationship_type
```

Potential relationship types:

```text
PREREQUISITE_OF
RELATED_TO
BUILDS_ON
APPLIED_IN
```

All referenced concept IDs remain inside the same schema.

---

# 43. Library Schema

Schema:

```text
knowledge_schema
```

Owner:

```text
knowledge-service / library module
```

---

# 44. Core Library Entities

Conceptually:

```text
Resource
Book
Edition
Author
Publisher
ResourceFile
ResourceCurriculumMapping
ReaderState
Bookmark
Highlight
ResourceAnnotation
ReadingHistory
ResourceAccessRule
```

---

# 45. Resource Entity

Potential fields:

```text
resource_id
resource_type
title
description
status
language
access_classification
created_at
updated_at
```

---

# 46. Book Entity

Potential fields:

```text
book_id
resource_id
title
publisher_reference
status
```

---

# 47. Edition Entity

Potential fields:

```text
edition_id
book_id
edition_number
publication_date
isbn
status
```

---

# 48. Author and Publisher

Within Library, these may be modelled as:

```text
Author
Publisher
ResourceAuthor
```

depending on implementation requirements.

---

# 49. Resource File Entity

Stores metadata, not necessarily binary content.

Potential fields:

```text
resource_file_id
resource_id
storage_key
mime_type
file_size
checksum
version
created_at
```

Actual file contents reside in object/file storage.

---

# 50. Resource Curriculum Mapping

Potential fields:

```text
mapping_id
resource_id
subject_id
topic_id
concept_id
learning_outcome_id
```

These curriculum IDs are external logical references.

No cross-schema FKs.

---

# 51. Reader State

Potential entity:

```text
ReaderState
```

Fields may include:

```text
reader_state_id
learner_id
resource_id
position
percentage_complete
last_opened_at
```

Reading completion does not imply understanding.

---

# 52. Bookmark Entity

Potential fields:

```text
bookmark_id
learner_id
resource_id
location
label
created_at
```

---

# 53. Highlight Entity

Potential fields:

```text
highlight_id
learner_id
resource_id
location_start
location_end
selected_text_reference
created_at
```

Exact representation depends on file format.

---

# 54. Resource Annotation Entity

Potential fields:

```text
annotation_id
learner_id
resource_id
location
content
created_at
updated_at
```

---

# 55. Reading History

Potential fields:

```text
reading_history_id
learner_id
resource_id
opened_at
closed_at
interaction_summary
```

This may generate learning-related events but does not become progress truth by itself.

---

# 56. Learning Schema

Schema:

```text
learning_schema
```

Owner:

```text
learning-service
```

---

# 57. Core Learning Entities

Conceptually:

```text
LearningGoal
LearningPlan
LearningActivity
LearningSession
PracticeSet
PracticeAttempt
Exercise
Feedback
RevisionActivity
LearningPathway
StudyGroup
StudyGroupMember
```

---

# 58. Learning Goal Entity

Potential fields:

```text
learning_goal_id
learner_id
title
description
goal_type
target_date
status
created_by_user_id
created_at
updated_at
```

A goal may be created by:

- learner;
- teacher;
- tutor;
- authorised system process.

---

# 59. Learning Plan Entity

Potential fields:

```text
learning_plan_id
learner_id
learning_goal_id
status
created_at
updated_at
```

---

# 60. Learning Activity Entity

Potential fields:

```text
learning_activity_id
learner_id
activity_type
concept_id
resource_id
organisation_id
coach_relationship_id
study_group_id
source_reference_type
source_reference_id
status
assigned_by_user_id
started_at
completed_at
created_at
```

Most external references are nullable because independent learning must be supported.

For example:

```text
organisation_id = null
coach_relationship_id = null
```

is valid for personal self-study.

---

# 61. Activity Type

Possible values include:

```text
READING
GUIDED_LEARNING
PRACTICE
ASSIGNMENT
REVISION
DISCUSSION
ASSESSMENT_PREPARATION
EXPERIMENT
```

The exact model may use code tables or enums.

---

# 62. Learning Session Entity

Potential fields:

```text
learning_session_id
learner_id
learning_activity_id
started_at
ended_at
status
```

Duration is activity telemetry, not proof of mastery.

---

# 63. Practice Set

Potential fields:

```text
practice_set_id
title
concept_id
source_type
created_by
status
```

---

# 64. Practice Attempt Entity

Potential fields:

```text
practice_attempt_id
practice_set_id
learner_id
attempt_number
started_at
completed_at
score
status
```

The score may contribute evidence but does not become the overall progress record.

---

# 65. Practice Response

Potential fields:

```text
practice_response_id
practice_attempt_id
question_reference
response
correctness
feedback_reference
```

---

# 66. Revision Activity

Potential fields:

```text
revision_activity_id
learner_id
concept_id
source_reason
recommended_by
status
scheduled_at
completed_at
```

---

# 67. Study Group Entity

Potential fields:

```text
study_group_id
name
created_by_user_id
organisation_id
concept_id
status
created_at
```

`organisation_id` may be null for independent learner-created groups.

---

# 68. Study Group Member

Potential fields:

```text
study_group_member_id
study_group_id
learner_id
role
status
joined_at
left_at
```

---

# 69. Assessment Schema

Schema:

```text
learning_schema
```

Owner:

```text
learning-service / assessment module
```

---

# 70. Core Assessment Entities

Conceptually:

```text
QuestionBank
Question
QuestionVersion
Assessment
AssessmentVersion
AssessmentQuestion
Assignment
Quiz
PastPaper
Submission
SubmissionResponse
MarkingRecord
Rubric
RubricCriterion
AssessmentResult
AssessmentFeedback
```

---

# 71. Question Entity

Potential fields:

```text
question_id
question_type
concept_id
learning_outcome_id
difficulty
status
created_at
```

`concept_id` is an external curriculum reference.

---

# 72. Question Versioning

Where published questions may change, historical assessments should retain the exact question version used.

Conceptually:

```text
Question
  ├── Version 1
  └── Version 2
```

---

# 73. Assessment Entity

Potential fields:

```text
assessment_id
title
assessment_type
organisation_id
coach_relationship_id
created_by_user_id
status
opens_at
closes_at
```

`organisation_id` may be null for self-assessment.

---

# 74. Assessment Version

Potential fields:

```text
assessment_version_id
assessment_id
version_number
published_at
status
```

A submission may reference the exact assessment version.

---

# 75. Submission Entity

Potential fields:

```text
submission_id
assessment_id
assessment_version_id
learner_id
attempt_number
status
started_at
submitted_at
```

---

# 76. Submission Response

Potential fields:

```text
submission_response_id
submission_id
question_id
question_version_id
response_data
```

---

# 77. Marking Record

Potential fields:

```text
marking_record_id
submission_id
marker_user_id
marking_type
score
feedback
created_at
```

---

# 78. Assessment Result

Potential fields:

```text
assessment_result_id
submission_id
learner_id
score
maximum_score
grade
status
published_at
```

Assessment owns the authoritative result.

---

# 79. Past Paper Entity

Potential fields:

```text
past_paper_id
exam_body
year
subject_id
paper_code
resource_reference
status
```

Past-paper questions may additionally be mapped to concepts.

---

# 80. Learner Progress Schema

Schema:

```text
learner_progress_schema
```

Owner:

```text
learner-progress-service
```

---

# 81. Core Progress Entities

Conceptually:

```text
LearningEvidence
EvidenceSource
ConceptProgress
MasteryIndicator
LearningGap
DemonstratedStrength
DevelopmentArea
Recommendation
RevisionPriority
ProgressHistory
```

---

# 82. Learning Evidence Entity

Potential fields:

```text
evidence_id
learner_id
concept_id
evidence_type
source_service
source_reference_id
occurred_at
evidence_value
evidence_quality
created_at
```

Evidence types may include:

```text
PRACTICE
ASSESSMENT
LEARNER_EXPLANATION
TEACHER_OBSERVATION
TUTOR_FEEDBACK
REVISION
LABORATORY
```

---

# 83. Evidence Provenance

Every evidence item should preserve provenance.

For example:

```text
source_service = learning-service / assessment module
source_reference_id = assessment_result_id
```

This supports traceability.

---

# 84. Concept Progress Entity

Potential fields:

```text
concept_progress_id
learner_id
concept_id
current_state
confidence_indicator
last_updated_at
```

`current_state` is derived.

It may be recalculated from evidence.

---

# 85. Mastery Indicator

Potential fields:

```text
mastery_indicator_id
learner_id
concept_id
indicator
confidence
calculation_version
updated_at
```

The calculation/version used should be traceable.

---

# 86. Learning Gap Entity

Potential fields:

```text
learning_gap_id
learner_id
concept_id
gap_type
status
confidence
identified_at
resolved_at
```

A gap may later be resolved or revised.

---

# 87. Demonstrated Strength

Potential fields:

```text
strength_id
learner_id
concept_id
evidence_summary
confidence
identified_at
updated_at
```

This remains context-specific.

---

# 88. Recommendation Entity

Potential fields:

```text
recommendation_id
learner_id
recommendation_type
concept_id
target_reference_id
reason
status
created_at
```

Possible recommendation types:

```text
RESOURCE
PRACTICE
REVISION
PREREQUISITE
ASSESSMENT
EXPERIMENT
EDUCATOR_SUPPORT
```

---

# 89. Progress History

Progress changes may be tracked historically.

Potential fields:

```text
progress_history_id
learner_id
concept_id
previous_state
new_state
changed_at
reason_reference
```

---

# 90. Subscription Schema

Schema:

```text
subscription_schema
```

Owner:

```text
subscription-service
```

or an initial entitlement module if not yet separated operationally.

---

# 91. Core Subscription Entities

Conceptually:

```text
CustomerAccount
Plan
PlanEntitlement
Subscription
SubscriptionEntitlement
EntitlementOverride
SubscriptionHistory
```

Payment-provider-specific entities may be added later.

---

# 92. Customer Account

Represents the commercial entity paying or receiving entitlement.

Potential customer types:

```text
LEARNER
PARENT_OR_GUARDIAN
TUTOR
ORGANISATION
```

Potential fields:

```text
customer_account_id
customer_type
customer_reference_id
status
created_at
```

---

# 93. Plan Entity

Potential fields:

```text
plan_id
name
status
billing_period
metadata
```

Pricing may be separated from educational architecture concerns.

---

# 94. Entitlement Definition

Conceptually:

```text
LIBRARY
AI_TUTOR
PRACTICE
ASSESSMENT
ADVANCED_PROGRESS
ANALYTICS
VIRTUAL_LAB
```

Potential entity:

```text
EntitlementDefinition
```

---

# 95. Plan Entitlement

Potential fields:

```text
plan_entitlement_id
plan_id
entitlement_code
limit_value
configuration
```

---

# 96. Subscription Entity

Potential fields:

```text
subscription_id
customer_account_id
plan_id
status
starts_at
ends_at
renewal_state
created_at
updated_at
```

---

# 97. Subscription Entitlement

Potential fields:

```text
subscription_entitlement_id
subscription_id
entitlement_code
status
effective_from
effective_to
```

---

# 98. Permission vs Entitlement Data

Do not combine:

```text
Permission
```

with:

```text
Entitlement
```

Authentication owns permission.

Subscription owns entitlement.

Access decisions may require both.

---

# 99. Notification Schema

Schema:

```text
notification_schema
```

Owner:

```text
notification-service
```

---

# 100. Core Notification Entities

Conceptually:

```text
Notification
NotificationTemplate
DeliveryAttempt
NotificationPreference
```

---

# 101. Notification Entity

Potential fields:

```text
notification_id
recipient_user_id
notification_type
title
body_reference
status
created_at
read_at
```

---

# 102. Delivery Attempt

Potential fields:

```text
delivery_attempt_id
notification_id
channel
status
attempted_at
error_reference
```

---

# 103. Analytics Schema

Schema:

```text
analytics_schema
```

Owner:

```text
analytics-service
```

Analytics data is derived.

Possible entities include:

```text
LearnerActivityFact
ResourceUsageFact
AssessmentMetric
OrganisationMetric
ConceptDifficultyMetric
ExperimentUsageMetric
```

These structures may be dimensional, denormalised or optimised for reporting.

They must not become operational sources of truth.

---

# 104. Audit Schema

Schema:

```text
audit_schema
```

Owner:

```text
audit-service
```

---

# 105. Audit Entity

Potential fields:

```text
audit_event_id
event_type
actor_user_id
target_type
target_id
correlation_id
occurred_at
metadata
```

Audit data should be append-oriented.

Ordinary application workflows should not rewrite historical audit records.

---

# 106. AI Persistence

The AI Service may eventually require:

```text
ai_schema
```

if persistent AI-specific data is needed.

Potential entities:

```text
Conversation
ConversationMessage
RetrievalTrace
GeneratedContentMetadata
AIInteractionFeedback
```

However:

```text
AI schema
```

must not duplicate authoritative records such as:

- curriculum;
- learner progress;
- experiment truth;
- official grades.

---

# 107. RAG Index Data

Vector/search indexes are derived structures.

Conceptually:

```text
Authoritative Resource
      ↓
Indexing Pipeline
      ↓
Retrieval Index
```

The index is not the authoritative copy of the resource.

If the resource changes, the index should be refreshed.

---

# 108. Version-Aware RAG

When content is versioned, retrieval should preserve the version context.

This is particularly important for future experiments.

Example:

```text
Experiment Attempt
      ↓
Experiment Version 2
```

AI explaining the attempt must retrieve Version 2 context, not silently retrieve Version 3.

---

# 109. Laboratory Schema

Future schema:

```text
laboratory_schema
```

Owner:

```text
laboratory-service
```

It is architecturally reserved even before implementation.

---

# 110. Core Laboratory Entities

Conceptually:

```text
Experiment
ExperimentVersion
ExperimentCurriculumMapping
EquipmentDefinition
MaterialDefinition
ExperimentEquipment
ExperimentMaterial
ExperimentVariable
Procedure
ProcedureStep
ScientificModel
ScientificModelVersion
SimulationConfiguration
ExperimentSession
ExperimentAttempt
Observation
Measurement
ExperimentalTrial
ExperimentalDataset
Analysis
Reflection
LaboratoryEvidence
ExperimentGovernanceRecord
```

---

# 111. Experiment Entity

Represents the stable experiment identity.

Potential fields:

```text
experiment_id
title
description
subject_id
status
current_published_version_id
created_at
updated_at
```

---

# 112. Experiment Version

Potential fields:

```text
experiment_version_id
experiment_id
version_number
status
created_at
published_at
```

Historical attempts must reference an exact experiment version.

---

# 113. Curriculum Mapping

Potential fields:

```text
mapping_id
experiment_version_id
concept_id
learning_outcome_id
```

Curriculum IDs remain external references.

---

# 114. Equipment Definition

Potential fields:

```text
equipment_id
name
equipment_type
configuration
status
```

The model should support reusable apparatus where useful.

---

# 115. Material Definition

Potential fields:

```text
material_id
name
material_type
properties
status
```

For Chemistry this may include chemicals and solutions.

For other subjects it may represent appropriate experimental materials.

---

# 116. Experiment Variable

Potential fields:

```text
variable_id
experiment_version_id
name
variable_type
unit
minimum_value
maximum_value
default_value
```

Variable types may include:

```text
INDEPENDENT
DEPENDENT
CONTROLLED
ENVIRONMENTAL
```

---

# 117. Procedure and Procedure Step

Conceptually:

```text
Procedure
  ↓
ProcedureStep
```

Potential fields:

```text
procedure_id
experiment_version_id
```

and:

```text
procedure_step_id
procedure_id
sequence_number
instruction
validation_rule
```

---

# 118. Scientific Model

Potential fields:

```text
scientific_model_id
name
model_type
status
```

---

# 119. Scientific Model Version

Potential fields:

```text
scientific_model_version_id
scientific_model_id
version_number
assumptions
limitations
validation_status
created_at
approved_at
```

The model version should be independently validated where scientific outcomes may change.

---

# 120. Simulation Configuration

Potential fields:

```text
simulation_configuration_id
experiment_version_id
scientific_model_version_id
initial_state
configuration
```

---

# 121. Experiment Session

Potential fields:

```text
experiment_session_id
learner_id
experiment_version_id
learning_activity_id
started_at
ended_at
status
```

---

# 122. Experiment Attempt

Potential fields:

```text
experiment_attempt_id
experiment_session_id
learner_id
experiment_version_id
attempt_number
status
started_at
completed_at
submitted_at
```

---

# 123. Observation

Potential fields:

```text
observation_id
experiment_attempt_id
learner_id
observation_text
recorded_at
```

Observations are distinct from measurements.

---

# 124. Measurement

Potential fields:

```text
measurement_id
experiment_attempt_id
variable_reference
value
unit
trial_number
recorded_at
```

---

# 125. Experimental Trial

Potential fields:

```text
trial_id
experiment_attempt_id
trial_number
started_at
completed_at
```

---

# 126. Experimental Dataset

May represent grouped measurements and derived experimental data.

Potential fields:

```text
dataset_id
experiment_attempt_id
dataset_type
created_at
```

Detailed values may be stored in associated rows or structured JSON depending on modelling requirements.

---

# 127. Analysis

Potential fields:

```text
analysis_id
experiment_attempt_id
learner_id
analysis_content
created_at
updated_at
```

---

# 128. Reflection

Potential fields:

```text
reflection_id
experiment_attempt_id
learner_id
reflection_content
submitted_at
```

---

# 129. Laboratory Evidence

Potential fields:

```text
laboratory_evidence_id
experiment_attempt_id
learner_id
concept_id
evidence_type
evidence_payload
recorded_at
```

Overall progress interpretation remains Learner Progress-owned.

---

# 130. Experiment Governance

Potential records should support lifecycle states such as:

```text
DRAFT
UNDER_REVIEW
SCIENTIFICALLY_VALIDATED
EDUCATIONALLY_VALIDATED
APPROVED
PUBLISHED
SUPERSEDED
ARCHIVED
```

---

# 131. Historical Reproducibility

Where practical, an experiment attempt should preserve enough information to reproduce or explain its result.

This may include:

- experiment version;
- scientific model version;
- initial state;
- variable values;
- significant learner actions;
- controlled randomness seed where applicable.

---

# 132. Object Storage for Laboratory

Large Laboratory assets should live in object storage.

Examples:

```text
3D apparatus
2D sprites
images
audio
video
simulation packages
scientific datasets
```

PostgreSQL stores metadata and references.

---

# 133. Event Outbox Tables

Services that require reliable event publication should include an outbox table in their own schema.

Conceptually:

```text
outbox_event
```

Potential fields:

```text
outbox_id
event_id
event_type
event_version
aggregate_type
aggregate_id
payload
created_at
published_at
status
```

---

# 134. Transactional Outbox Flow

```text
Database transaction
├── update authoritative entity
└── insert outbox event
        ↓
Outbox Publisher
        ↓
Kafka
```

This reduces the risk of:

```text
database committed
but event never published
```

---

# 135. Consumer Idempotency

A consumer may maintain:

```text
processed_event
```

Potential fields:

```text
event_id
consumer_name
processed_at
```

or implement equivalent domain-level idempotency.

---

# 136. Eventual Consistency

Cross-service projections will normally be eventually consistent.

Example:

```text
Assessment result committed
       ↓
AssessmentMarked event
       ↓
Kafka
       ↓
Learner Progress consumes
       ↓
Evidence created
       ↓
Progress recalculated
```

The Assessment transaction does not wait for Progress to complete.

---

# 137. Local Projection Naming

Projection tables should be clearly identifiable as derived.

Examples:

```text
concept_projection
learner_projection
organisation_projection
resource_projection
entitlement_projection
```

Avoid names that imply they are the authoritative master records.

---

# 138. Projection Refresh

A service should be capable of recovering a projection where practical by:

- replaying events;
- rebuilding from controlled snapshots;
- consuming corrective events.

Exact recovery mechanisms depend on event retention and implementation strategy.

---

# 139. Data Versioning

Versioning should be considered for data whose historical interpretation matters.

Examples:

- curriculum releases;
- resources;
- assessment versions;
- question versions;
- experiment versions;
- scientific model versions;
- event schemas.

---

# 140. Soft Deletion vs Archiving

Authoritative educational records should not automatically be physically deleted when they become inactive.

Where historical traceability matters, use:

- inactive status;
- end date;
- archived state;
- superseded state.

Examples include:

- organisation membership;
- assessment version;
- published experiment;
- curriculum version.

---

# 141. Timestamps

Important records should generally include timestamps such as:

```text
created_at
updated_at
published_at
archived_at
started_at
completed_at
```

depending on the entity.

Time should be stored consistently, preferably in UTC at persistence level.

Display conversion belongs to presentation concerns.

---

# 142. Audit Fields

Where justified, records may include:

```text
created_by
updated_by
version
```

The precise audit approach should not duplicate the dedicated Audit Service unnecessarily.

---

# 143. Optimistic Concurrency

For records that may be edited concurrently, version fields may be used.

Example:

```text
version_number
```

or ORM-supported optimistic locking.

This is particularly useful for:

- content authoring;
- experiment configuration;
- curriculum editing.

---

# 144. Data Classification

Data should be classified according to sensitivity.

Possible categories:

```text
PUBLIC
INTERNAL
PERSONAL
SENSITIVE
SECURITY_SENSITIVE
```

Examples:

- published curriculum: public/controlled;
- learner profile: personal;
- credentials: security-sensitive;
- assessment result: personal;
- audit security event: sensitive.

Detailed classification belongs to the Security & Privacy document.

---

# 145. Learner Data Isolation

A learner's data may belong to different contexts.

Example:

```text
Learner
├── Personal Study
├── School A
├── Tutor X
└── Coaching Centre Y
```

The database model must preserve enough context to enforce visibility.

Relevant records should therefore contain or be traceable to:

- learner;
- organisation context;
- relationship context;
- source context.

---

# 146. Organisation Data Isolation

Organisation-level records should include `organisation_id` where appropriate.

Queries must enforce organisation scoping through application/business rules.

A user belonging to Organisation A must not automatically gain access to Organisation B.

---

# 147. Coaching Privacy

Coaching records should preserve relationship scope.

Example:

```text
coach_relationship_id
subject_id = Mathematics
```

The existence of this relationship should not expose unrelated Biology information.

---

# 148. Personal Learning Context

Independent learning records should not require:

```text
organisation_id
```

Example:

```text
learning_activity
learner_id = L123
organisation_id = NULL
```

This is valid and intentional.

---

# 149. Subscription Context

Individual and organisational entitlements must both be supported.

Example:

```text
Learner Individual Subscription
```

and:

```text
School Organisation Subscription
```

may independently grant capabilities.

Access-resolution rules belong to the Subscription/Entitlement design.

---

# 150. Entitlement Projection

Services requiring fast entitlement checks may maintain a local projection from entitlement events.

Example:

```text
Subscription Service
     ↓
EntitlementGranted
     ↓
Kafka
     ↓
Laboratory Service
     ↓
local_entitlement_projection
```

This avoids synchronous cross-service REST.

---

# 151. Search Architecture

Searchable data may require specialised indexing.

Possible search targets:

- library resources;
- curriculum;
- questions;
- experiments.

The relational database remains authoritative.

Search indexes are derived.

The exact search technology is not mandated by this document.

---

# 152. Full-Text Search

PostgreSQL full-text search may be sufficient initially for some capabilities.

Dedicated search infrastructure may be introduced when justified by:

- scale;
- advanced ranking;
- multilingual search;
- semantic search;
- complex faceting.

---

# 153. RAG Vector Storage

The AI architecture may use vector indexes.

These indexes are:

```text
derived retrieval structures
```

not authoritative copies of source content.

Each indexed chunk should preserve provenance such as:

```text
source_type
source_id
source_version
content_location
```

---

# 154. Data Retention

Retention policies should be established for:

- learner records;
- conversations;
- activity history;
- assessment submissions;
- audit records;
- notification delivery;
- AI interaction logs;
- laboratory attempts.

Retention requirements should be defined according to:

- product needs;
- privacy requirements;
- education policy;
- legal obligations.

---

# 155. Backup

The platform should support database backups covering all production schemas.

Backup strategy should account for:

- full database recovery;
- point-in-time recovery where appropriate;
- object-storage assets;
- configuration;
- event/outbox state.

---

# 156. Recovery

Recovery should preserve consistency between:

- PostgreSQL;
- object storage;
- event processing;

where practical.

Detailed disaster recovery targets belong to deployment/infrastructure documentation.

---

# 157. Database Migration Strategy

Each service should own migrations for its schema.

Conceptually:

```text
learner-service
  └── migrations for learner_schema

learning-service
  └── migrations for learning_schema
```

One service must not own migrations for another service's schema.

---

# 158. Migration Tools

The exact tool may include:

- Flyway;
- Liquibase;

or another agreed migration mechanism.

The tool choice should be standardised across Spring Boot services where practical.

---

# 159. Schema Evolution

Schema changes should:

- remain backward-compatible during rolling transitions where required;
- coordinate with event/API version changes;
- preserve historical data;
- avoid destructive changes without migration planning.

---

# 160. Event Schema Evolution

Event contracts should support versioning.

Example:

```text
eventType = AssessmentMarked
eventVersion = 2
```

Consumers should handle supported versions safely.

Detailed event rules belong to the Event-Driven Architecture document.

---

# 161. Data Integrity Within a Service

Foreign keys, uniqueness rules and constraints should be used freely within the same service schema where useful.

Example:

```text
learning_schema
Assessment
   ↓ FK
AssessmentVersion
```

This restriction applies only to cross-service relationships.

---

# 162. Unique Constraints

Examples:

```text
unique user login identifier
unique organisation code where applicable
unique experiment version per experiment
unique subscription identifier
```

Exact constraints will be defined in entity-level implementation.

---

# 163. Check Constraints

Where useful, the database may enforce:

- non-negative values;
- valid status;
- sensible dates;
- unique version numbers.

Business rules requiring richer context should remain in domain logic.

---

# 164. JSON Usage

JSON/JSONB may be appropriate for:

- flexible metadata;
- simulation configuration;
- scientific-model parameters;
- structured AI metadata;
- external provider payloads.

It should not be used as an excuse to avoid modelling important relational business concepts.

---

# 165. Binary Data

Large binary data should not normally be stored directly in relational tables.

Use object storage for:

- books;
- PDFs;
- videos;
- audio;
- images;
- experiment assets.

PostgreSQL stores:

- metadata;
- ownership;
- version;
- storage reference;
- checksum.

---

# 166. Data Ownership Matrix

| Data | Authoritative Schema |
|---|---|
| User | `identity_schema` |
| Credentials | `identity_schema` |
| Roles / Permissions | `identity_schema` |
| Learner Profile | `learner_schema` |
| Organisation | `organisation_schema` |
| Organisation Membership | `organisation_schema` |
| School Enrolment | `organisation_schema` |
| Coaching Relationship | `organisation_schema` |
| Curriculum | `knowledge_schema` |
| Subject | `knowledge_schema` |
| Concept | `knowledge_schema` |
| Learning Outcome | `knowledge_schema` |
| Resource | `knowledge_schema` |
| Reading Position | `knowledge_schema` |
| Bookmark | `knowledge_schema` |
| Learning Goal | `learning_schema` |
| Learning Activity | `learning_schema` |
| Practice Attempt | `learning_schema` |
| Revision Activity | `learning_schema` |
| Assessment | `learning_schema` |
| Submission | `learning_schema` |
| Assessment Result | `learning_schema` |
| Learning Evidence | `learner_progress_schema` |
| Progress Interpretation | `learner_progress_schema` |
| Learning Gap | `learner_progress_schema` |
| Recommendation | `learner_progress_schema` |
| Subscription | `subscription_schema` |
| Entitlement | `subscription_schema` |
| Notification | `notification_schema` |
| Analytics Metric | `analytics_schema` |
| Audit Record | `audit_schema` |
| Experiment | `laboratory_schema` |
| Experiment Version | `laboratory_schema` |
| Simulation Configuration | `laboratory_schema` |
| Experiment Attempt | `laboratory_schema` |
| Observation | `laboratory_schema` |
| Measurement | `laboratory_schema` |

---

# 167. Data Flow Example — Independent Learning

```text
Learner Profile
   ↓ learner_id
Learning Activity
   ↓
Practice Attempt
   ↓
PracticeCompleted Event
   ↓
Learner Progress
   ↓
Learning Evidence
   ↓
Concept Progress
```

No school membership is required.

---

# 168. Data Flow Example — School Learning

```text
Learner
   ↓
Organisation Membership
   ↓
School Enrolment
   ↓
Teacher Assignment
   ↓
Learning Activity
   ↓
Assessment
   ↓
Evidence
   ↓
Learner Progress
```

---

# 169. Data Flow Example — Coaching

```text
Learner
   ↓
Coach Relationship
   ↓
Assigned Learning Activity
   ↓
Practice
   ↓
Evidence
   ↓
Tutor Feedback
   ↓
Learner Progress
```

---

# 170. Data Flow Example — Future Laboratory

```text
Learner
   ↓
Experiment Version
   ↓
Experiment Attempt
   ↓
Observation / Measurement
   ↓
Analysis / Reflection
   ↓
ExperimentCompleted
   ↓
Learner Progress
```

---

# 171. Prohibited Data Patterns

The following must be avoided.

## Pattern A — Learner Embedded Inside School Only

```text
School
  ↓
Student
```

without an independent learner identity.

---

## Pattern B — Cross-Schema Joins

```sql
SELECT *
FROM learning_schema.activity a
JOIN knowledge_schema.concept c
  ON ...
```

from application code.

---

## Pattern C — Shared Master Tables

Example:

```text
global_shared_table
```

written by multiple services.

---

## Pattern D — Cross-Service Foreign Keys

```text
learning_schema
    FK
      ↓
knowledge_schema
```

---

## Pattern E — AI as Source of Truth

```text
AI response
   ↓
directly updates mastery
```

without authoritative evidence processing.

---

## Pattern F — Analytics as Operational Truth

```text
analytics table
   ↓
used as official assessment result
```

---

# 172. Data Quality Requirements

Important data should support:

- validation;
- uniqueness;
- referential integrity within schema;
- status consistency;
- event traceability;
- version traceability;
- provenance.

---

# 173. Provenance

Where a derived record exists, its inputs should be traceable.

Example:

```text
Recommendation
  ↓
Based on:
Evidence A
Evidence B
Evidence C
```

This is especially important for:

- progress;
- recommendations;
- AI-assisted interpretations.

---

# 174. Learner Progress Explainability

A progress state should ideally be explainable through associated evidence.

Avoid storing only:

```text
mastery = 0.72
```

without supporting provenance.

Instead preserve:

```text
concept
evidence references
calculation/version
current interpretation
```

---

# 175. Model Versioning for Derived Data

Derived calculations may change over time.

Potential fields may include:

```text
calculation_version
model_version
rule_version
```

This is particularly useful for:

- mastery indicators;
- recommendations;
- AI analysis metadata.

---

# 176. Data Portability

The architecture should not unnecessarily lock learner data into one organisation.

A learner's appropriate personal educational history should remain associated with the learner.

Organisation-owned records remain tied to their organisation.

The exact export/portability requirements belong to privacy/product policy.

---

# 177. Organisation-Owned vs Learner-Owned Data

The architecture should distinguish:

### Learner-centred records

Examples:

- learner profile;
- personal notes;
- independent learning activity;
- personal progress.

### Organisation-context records

Examples:

- enrolment;
- organisation assignment;
- institutional assessment;
- school class membership.

The same learner may participate in both.

---

# 178. Context References

Where useful, records may carry optional contextual references such as:

```text
organisation_id
coach_relationship_id
study_group_id
programme_id
```

This improves:

- access control;
- auditability;
- analytics;
- provenance.

---

# 179. Future Multi-Tenancy

The platform is not purely tenant-owned because learners may exist independently of tenants.

Therefore multi-tenancy should not be implemented as:

```text
every record must have school_id
```

Instead:

- organisation-owned records contain `organisation_id`;
- learner-owned personal records need not;
- relationship/context records connect the two.

This is a key architectural distinction.

---

# 180. Database Scaling

The initial one-database design does not prevent future separation.

A future service may move to its own physical database if justified by:

- load;
- isolation;
- security;
- operational ownership.

Because services already own their schemas and avoid cross-schema SQL, migration is easier.

---

# 181. Future Physical Database Separation

Conceptually:

```text
Today
education_platform_db
├── knowledge_schema
├── learning_schema
└── learning_schema
```

could later become:

```text
library_db
learning_db
assessment_db
```

without changing domain ownership.

This is one reason cross-schema joins are prohibited from the beginning.

---

# 182. Laboratory Database Scaling

Simulation execution may eventually produce large volumes of state or telemetry.

Not all transient simulation state necessarily belongs in long-term PostgreSQL storage.

The final Laboratory implementation may distinguish:

```text
Authoritative attempt state
       ↓
PostgreSQL

High-frequency transient simulation state
       ↓
appropriate runtime/cache/state mechanism
```

The exact mechanism will be chosen based on actual simulation requirements.

---

# 183. Analytics Data Volume

Analytics may eventually require:

- dedicated analytical storage;
- warehouse;
- column-oriented database;
- lakehouse;

if scale justifies it.

Initially, PostgreSQL may be sufficient.

The operational schemas must remain authoritative regardless of analytical infrastructure.

---

# 184. Data Lifecycle Summary

Every major record should have a defined lifecycle.

Examples:

```text
User:
Created → Active → Suspended → Closed
```

```text
Membership:
Invited → Active → Ended
```

```text
Resource:
Draft → Reviewed → Published → Archived
```

```text
Assessment:
Draft → Published → Closed → Archived
```

```text
Experiment:
Draft → Validated → Published → Superseded → Archived
```

---

# 185. Core Data Architecture Rules

The following rules are mandatory.

1. One authoritative owner per business record.
2. One schema per service.
3. No cross-schema application SQL.
4. No cross-service database foreign keys.
5. Stable identifiers for external references.
6. Kafka for backend domain-event integration.
7. Local projections may be used for recurring external reads.
8. Projections are non-authoritative.
9. Derived data must remain distinguishable from source data.
10. Learner identity is independent of organisation membership.
11. Organisation context is optional for independent learning.
12. Coaching relationships are explicit records.
13. Permissions and entitlements remain separate.
14. AI data does not replace authoritative education data.
15. Search and vector indexes are derived.
16. Published/version-sensitive content retains historical version context.
17. Laboratory attempts reference exact experiment versions.
18. Scientific model versions must be traceable where they affect outcomes.
19. Large files belong in object storage.
20. Each service owns its database migrations.

---

# 186. Target Data Architecture

```text
                       PostgreSQL
                  education_platform_db
                           │
     ┌─────────────────────┼──────────────────────┐
     │                     │                      │
 identity_schema      learner_schema      organisation_schema
     │                     │                      │
     └─────────────────────┼──────────────────────┘
                           │
         ┌─────────────────┼──────────────────┐
         │                 │                  │
 knowledge_schema   knowledge_schema     learning_schema
         │                 │                  │
         └─────────────────┼──────────────────┘
                           │
              ┌────────────┴─────────────┐
              │                          │
      learning_schema         laboratory_schema
                                      Future
              │                          │
              └────────────┬─────────────┘
                           ▼
               learner_progress_schema
                           │
        ┌──────────────────┼──────────────────┐
        │                  │                  │
 subscription_schema notification_schema analytics_schema
                                               │
                                               ▼
                                          audit_schema
```

Logical relationships cross schemas through IDs and events, not direct SQL coupling.

---

# 187. Learner-Centred Data Model Summary

The central data model is:

```text
User
  ↓
Learner
  │
  ├── Organisation Membership
  │       └── School / Coaching Centre / Programme
  │
  ├── Coaching Relationship
  │       └── Tutor / Coach
  │
  ├── Study Group Membership
  │
  └── Independent Learning
          │
          ▼
     Learning Activity
          │
          ▼
       Evidence
          │
          ▼
        Progress
```

This model prevents the database from assuming:

```text
No school = no learner
```

---

# 188. Final Data Architecture Principle

The platform's database architecture should make the following statements true:

> **A user can exist without being a learner.**

> **A learner can exist without belonging to a school.**

> **A learner can belong to multiple educational contexts without being duplicated.**

> **A school owns its organisational records but does not own the learner's entire educational identity.**

> **A tutor can support a learner without becoming a school.**

> **Learning can happen independently of an organisation.**

> **Assessment remains authoritative for assessment records.**

> **Learner Progress interprets evidence without rewriting its sources.**

> **AI consumes context without becoming the source of educational truth.**

> **Virtual Laboratory will own experiment and simulation data when implemented.**

> **Every service can evolve independently because database ownership boundaries are already enforced.**

The final architectural rule is therefore:

```text
Identity identifies the user.
Learner represents who is learning.
Organisation represents where organised learning occurs.
Relationships define who may support the learner.
Curriculum defines knowledge.
Library stores resources.
Learning records learning activity.
Assessment records demonstrated performance.
Laboratory records practical experimentation.
Learner Progress interprets evidence.
Subscription controls commercial entitlement.
Analytics derives insight.
Audit preserves accountability.
```

The database structure exists to preserve those boundaries.
## CHG-019 migration discipline

Knowledge uses one datasource and one schema with separate `flyway_curriculum_history` and
`flyway_library_history` tables. Original migration files/checksums are retained. Fresh shared-schema
installation uses a version-zero baseline for the second history, then executes every V1+ migration.
Existing histories are moved intact, never repaired or replaced by a baseline. Empty legacy schemas
are retained for rollback evidence but contain no active tables. Assessment tables use the
`assessment_` prefix inside learning_schema, starting at V5; Learning V1-V4 remain unchanged.
Module boundaries forbid direct access to another module's persistence even within the shared schema.
