# EVENT-DRIVEN ARCHITECTURE & KAFKA EVENT CONTRACTS

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Event-Driven Architecture & Kafka Event Contracts  
**Version:** 1.0  
**Status:** Architecture Baseline  
**Parent Documents:** System Architecture Document; Detailed Service & Module Design; Data Architecture & Database Design; API & Integration Design  
**Messaging Platform:** Apache Kafka  
**Architecture Style:** Domain-oriented event-driven integration  
**Primary Backend Technologies:** Java / Spring Boot and Python  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines the platform's event-driven architecture and Kafka integration contracts.

It specifies:

- why Kafka is used;
- which communication belongs on Kafka;
- event ownership;
- topic strategy;
- event naming;
- standard event envelope;
- payload design;
- event versioning;
- producer responsibilities;
- consumer responsibilities;
- partitioning;
- ordering;
- retries;
- dead-letter handling;
- idempotency;
- transactional outbox;
- projection building;
- replay considerations;
- observability;
- schema evolution;
- domain event catalogues;
- cross-domain event flows;
- future Virtual Laboratory events.

The objective is to create a predictable integration model in which services remain independently owned while still participating in one coherent learner-centred platform.

---

# 2. Core Event-Driven Principle

The platform follows:

```text
Service owns business state
        ↓
Business change occurs
        ↓
Service publishes domain event
        ↓
Kafka
        ↓
Interested consumers react
```

Kafka is therefore used for:

> **Communicating meaningful business facts between independently owned domains.**

Kafka is not used to make remote database calls.

---

# 3. Why Event-Driven Integration

The platform contains several domains that need information from one another.

For example:

```text
Assessment
    ↓
AssessmentMarked
    ↓
Learner Progress
```

Similarly:

```text
Practice
   ↓
PracticeCompleted
   ↓
Learner Progress
```

And later:

```text
Laboratory
    ↓
ExperimentCompleted
    ↓
Learner Progress
```

Using events allows these domains to cooperate without giving one service control over another service's database or runtime.

---

# 4. Event-Driven Architecture Goals

The architecture aims to provide:

- loose coupling;
- independent service ownership;
- asynchronous processing;
- independent scaling;
- resilient downstream processing;
- extensibility;
- auditability;
- local read projections;
- future domain integration;
- reduced direct service dependencies.

---

# 5. Event-Driven Architecture Does Not Mean Everything Is an Event

Kafka is not appropriate for every interaction.

Use synchronous API communication when:

- the client needs an immediate response;
- the operation belongs entirely to one owning service;
- a user requests a resource;
- a learner asks AI for an explanation;
- a learner opens an assessment;
- an administrator retrieves organisation data.

Use Kafka when:

- a business fact has occurred;
- multiple services may react;
- the producer should not depend on consumers;
- a local projection must be updated;
- analytics or audit needs the event.

---

# 6. Synchronous vs Asynchronous Example

## Synchronous

```text
Learner
   ↓
GET /api/v1/library/resources/{id}
   ↓
Library module in Knowledge Service
   ↓
Resource returned
```

## Asynchronous

```text
Learner completes practice
       ↓
Learning Service
       ↓
PracticeCompleted
       ↓
Kafka
       ├── Learner Progress
       ├── Analytics
       └── Audit
```

---

# 7. Core Kafka Rule

The following pattern is required:

```text
Producer
  ↓
Domain Event
  ↓
Kafka
  ↓
Consumer
```

Avoid:

```text
Producer
  ↓
Kafka message:
"Please query this table for me"
```

Kafka carries facts.

It does not carry disguised database queries.

---

# 8. Event Types

The platform distinguishes several useful event categories.

## 8.1 Domain Events

Represent important business facts.

Examples:

```text
LearnerCreated
MembershipCreated
PracticeCompleted
AssessmentMarked
ExperimentCompleted
```

These are the primary events used across services.

---

## 8.2 Integration Events

A domain event exposed outside its owning bounded context may function as an integration event.

The published form should contain only the information consumers legitimately need.

---

## 8.3 Internal Events

A service may use internal application/domain events without publishing them to Kafka.

Example:

```text
QuestionAddedToAssessment
```

may remain internal if no external consumer needs it.

Do not publish every internal state change.

---

# 9. Event Ownership

The service that owns the authoritative business change owns the corresponding event.

Examples:

| Event | Owner |
|---|---|
| `UserCreated` | Authentication Service |
| `LearnerCreated` | Learner Service |
| `MembershipCreated` | Organisation Service |
| `CoachRelationshipCreated` | Organisation Service |
| `ConceptPublished` | Curriculum module in Knowledge Service |
| `ResourcePublished` | Library module in Knowledge Service |
| `PracticeCompleted` | Learning Service |
| `AssessmentMarked` | Assessment module in Learning Service |
| `LearningEvidenceRecorded` | Learner Progress Service |
| `EntitlementGranted` | Subscription Service |
| `ExperimentCompleted` | Laboratory Service |

---

# 10. Ownership Rule

A consumer must not impersonate another domain's authority.

For example:

```text
Learner Progress
```

may consume:

```text
AssessmentMarked
```

and publish:

```text
LearningEvidenceRecorded
```

but must not publish:

```text
AssessmentMarked
```

on behalf of Assessment.

---

# 11. Topic Strategy

Recommended baseline:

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
education.notification.events
education.analytics.events
education.audit.events
education.laboratory.events
```

---

# 12. Why Domain Topics

Domain-oriented topics provide a balance between:

- too many tiny topics;
- one enormous global topic.

Avoid prematurely creating:

```text
education.learning.practice.completed
education.learning.practice.started
education.learning.practice.failed
education.learning.revision.completed
...
```

as separate physical topics unless scale or operational requirements justify them.

---

# 13. Topic Ownership

Each topic should have one logical owning domain.

Example:

```text
education.assessment.events
```

is published by:

```text
learning-service / assessment module
```

Other services may consume it.

They should not normally publish into that domain's topic.

---

# 14. Topic Naming Rules

Topic names should be:

- lowercase;
- stable;
- business-domain oriented;
- environment-aware through deployment configuration.

Recommended logical name:

```text
education.learning.events
```

A deployment may physically use:

```text
dev.education.learning.events
test.education.learning.events
prod.education.learning.events
```

depending on infrastructure conventions.

Environment strategy should be standardised rather than hardcoded into application code.

---

# 15. Event Naming Convention

Event names should describe completed business facts.

Use past tense.

Good:

```text
LearnerCreated
MembershipActivated
ResourcePublished
PracticeCompleted
AssessmentMarked
EntitlementRevoked
ExperimentPublished
```

Avoid:

```text
CreateLearner
MarkAssessment
UpdateRecord
ProcessThing
```

The event says:

> **Something happened.**

It should not normally say:

> **Please do something.**

---

# 16. Standard Event Envelope

All integration events should use a standard envelope.

Baseline:

```json
{
  "eventId": "01JABC...",
  "eventType": "PracticeCompleted",
  "eventVersion": 1,
  "occurredAt": "2026-09-30T14:15:00Z",
  "producer": "learning-service",
  "correlationId": "01JCORR...",
  "aggregateType": "PracticeAttempt",
  "aggregateId": "PA-123",
  "payload": {}
}
```

---

# 17. Required Envelope Fields

## `eventId`

Globally unique event identifier.

Used for:

- idempotency;
- tracing;
- duplicate detection;
- diagnostics.

---

## `eventType`

Stable logical event name.

Example:

```text
AssessmentMarked
```

---

## `eventVersion`

Schema version for this event contract.

Example:

```text
1
```

---

## `occurredAt`

Time at which the business fact occurred.

Should use an unambiguous timestamp format such as UTC ISO-8601.

---

## `producer`

Logical producer.

Example:

```text
learning-service / assessment module
```

---

## `correlationId`

Identifier linking related operations.

Used across:

- API calls;
- service transactions;
- subsequent events;
- logs;
- traces.

---

## `aggregateType`

Optional but recommended.

Identifies the primary domain aggregate associated with the event.

Example:

```text
AssessmentSubmission
```

---

## `aggregateId`

Optional but recommended.

Identifies the aggregate instance.

---

## `payload`

The event-specific business data.

---

# 18. Optional Metadata

Where needed, events may contain:

```text
causationId
actorUserId
tenant/organisation context
traceId
schemaName
sourceVersion
```

Do not add metadata fields without a real use case.

---

# 19. Correlation vs Causation

`correlationId` groups related work.

Example:

```text
Learner submits assessment
        ↓
SubmissionCompleted
        ↓
AssessmentMarked
        ↓
LearningEvidenceRecorded
```

These may all share the same correlation ID.

`causationId` may identify the event or command that directly caused another event.

Example:

```text
AssessmentMarked
caused by
SubmissionCompleted
```

---

# 20. Event Payload Principle

An event payload should contain enough information for legitimate consumers to react without exposing unnecessary internal state.

Avoid publishing full database entities.

Preferred:

```json
{
  "assessmentId": "ASM-1",
  "submissionId": "SUB-1",
  "learnerId": "L-1",
  "score": 72,
  "maximumScore": 100,
  "conceptIds": ["C1", "C2"]
}
```

Avoid:

```text
entire assessment aggregate
all learner profile data
all database fields
internal JPA metadata
```

---

# 21. Data Minimisation

Events should publish only what consumers legitimately require.

This reduces:

- privacy exposure;
- schema coupling;
- message size;
- accidental dependency on internal fields.

---

# 22. PII in Events

Kafka should not become a broad repository of personally identifiable information.

Prefer:

```text
learnerId
userId
organisationId
```

over repeating:

- full names;
- addresses;
- contact details;
- private profile information;

unless a business use case specifically requires them.

---

# 23. Sensitive Educational Data

Events involving:

- assessment responses;
- AI conversations;
- private notes;
- learner reflections;
- educator observations;

should be designed carefully.

For example, `AssessmentMarked` does not normally need to contain every submitted answer.

It may include:

- learner ID;
- assessment ID;
- result summary;
- evidence mapping.

---

# 24. Event Versioning

Every published event contract must be versioned.

Example:

```json
{
  "eventType": "AssessmentMarked",
  "eventVersion": 2
}
```

Event versioning is independent of API versioning.

---

# 25. Backward-Compatible Event Changes

Usually safe:

- adding optional fields;
- adding metadata consumers may ignore;
- adding enum values where consumers safely handle unknown values.

---

# 26. Breaking Event Changes

Potentially breaking:

- removing a required field;
- changing field meaning;
- changing a field type;
- renaming required fields;
- changing identifier semantics.

Such changes require a new version.

---

# 27. Event Version Strategy

Preferred approach:

```text
same logical eventType
+
eventVersion
```

Example:

```text
AssessmentMarked v1
AssessmentMarked v2
```

Consumers should explicitly support the versions they understand.

---

# 28. Producer Compatibility Rule

Producers must not silently change event meaning without increasing the event version when the change is breaking.

---

# 29. Consumer Compatibility Rule

Consumers must not assume new optional fields are always present unless the contract version guarantees them.

---

# 30. Partitioning

Kafka partitioning should preserve ordering where ordering matters.

Recommended partition key:

> **The identifier of the aggregate whose event sequence must remain ordered.**

Examples:

| Event | Partition Key |
|---|---|
| Learner events | `learnerId` |
| Membership events | `membershipId` |
| Practice events | `practiceAttemptId` |
| Assessment submission events | `submissionId` |
| Subscription events | `subscriptionId` |
| Experiment attempt events | `experimentAttemptId` |

---

# 31. Ordering Guarantee

Kafka only provides ordering within a partition.

The architecture must not assume global ordering such as:

```text
Every event from every learner occurs in exact order
```

That is unnecessary and expensive.

---

# 32. Example Ordering

For one assessment submission:

```text
SubmissionStarted
        ↓
SubmissionCompleted
        ↓
AssessmentMarked
        ↓
ResultPublished
```

events related to that aggregate should preserve meaningful order where required.

---

# 33. Event Delivery Semantics

The platform should assume:

```text
at-least-once delivery
```

for business events.

Therefore consumers must be idempotent.

Do not design business correctness around the assumption:

```text
an event will be delivered exactly once
```

---

# 34. Idempotent Consumers

A consumer must safely process the same event more than once.

Example:

```text
PracticeCompleted
eventId = EVT-123
```

If it is delivered twice, Learner Progress should not create duplicate evidence.

---

# 35. Processed Event Registry

One implementation pattern:

```text
processed_event
```

Fields:

```text
event_id
consumer_name
processed_at
```

Consumer flow:

```text
Receive Event
   ↓
Already processed?
   ├── Yes → Ignore safely
   └── No  → Process + record
```

---

# 36. Domain-Level Idempotency

Sometimes natural domain uniqueness is better.

Example:

```text
unique(source_service, source_reference_id, evidence_type)
```

may prevent duplicate evidence.

A combination of domain and event-level idempotency may be used.

---

# 37. Transactional Outbox Pattern

Services should use an outbox pattern for reliable event publication.

Conceptually:

```text
Application Command
       ↓
Database Transaction
       │
       ├── Update Business State
       └── Insert Outbox Record
                ↓
         Commit Transaction
                ↓
        Outbox Publisher
                ↓
              Kafka
```

---

# 38. Why Outbox Is Required

Without outbox:

```text
Save assessment result
       ↓
Database commit succeeds
       ↓
Kafka publish fails
```

The system would have authoritative state but no integration event.

The outbox reduces this inconsistency window.

---

# 39. Outbox Record

Conceptual fields:

```text
outbox_id
event_id
event_type
event_version
aggregate_type
aggregate_id
topic
partition_key
payload
created_at
published_at
status
retry_count
```

---

# 40. Outbox Publisher

The publisher should:

1. read unpublished outbox records;
2. publish them to Kafka;
3. mark them published after successful acknowledgement;
4. retry transient failures;
5. expose publication failures operationally.

---

# 41. Do Not Delete Outbox Immediately

Published records may be retained temporarily for:

- diagnostics;
- audit;
- reconciliation.

A retention/cleanup policy should remove old outbox rows later.

---

# 42. Consumer Processing Transaction

Where possible, event handling should be atomic with local state changes.

Example:

```text
Receive AssessmentMarked
       ↓
Database Transaction
       ├── create evidence
       ├── recalculate progress
       └── mark event processed
       ↓
Commit
```

This avoids partial consumer processing.

---

# 43. Retry Strategy

Transient failures should be retried.

Examples:

- temporary database failure;
- network interruption;
- temporary infrastructure issue.

Retries should use:

- bounded attempts;
- controlled backoff;
- observability.

---

# 44. Non-Retryable Failures

Some failures should not be repeatedly retried.

Examples:

- unsupported event version;
- invalid contract;
- missing mandatory data;
- permanently invalid business state.

These should be routed to controlled error handling.

---

# 45. Dead-Letter Handling

Repeatedly failing events may move to a dead-letter topic.

Naming may follow:

```text
education.<domain>.events.dlt
```

or a platform-standard alternative.

---

# 46. Dead-Letter Record Requirements

DLT records should preserve:

- original topic;
- partition;
- offset;
- event ID;
- event type;
- event version;
- consumer;
- failure reason;
- retry count;
- failed-at timestamp;
- original payload where policy permits.

---

# 47. Dead-Letter Processing

DLT processing should support:

```text
Investigate
   ↓
Correct root cause
   ↓
Replay safely
```

Dead-letter messages should not be silently discarded.

---

# 48. Poison Events

An event that consistently fails due to bad data must not block the whole partition indefinitely.

The consumer should eventually isolate the event according to retry/DLT policy.

---

# 49. Local Projections

Services may maintain local projections from events.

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
concept_projection
```

---

# 50. Projection Rule

The projection must be considered:

```text
derived
non-authoritative
rebuildable where practical
```

Curriculum remains the authority.

---

# 51. Projection Example — Organisation

Learning Service may maintain:

```text
coach_relationship_projection
teacher_assignment_projection
learner_membership_projection
```

to perform local access checks without synchronous Organisation Service calls.

---

# 52. Projection Example — Entitlement

Laboratory may later maintain:

```text
entitlement_projection
```

from:

```text
EntitlementGranted
EntitlementRevoked
```

This enables local feature checks.

---

# 53. Projection Rebuild

Projection rebuilding may use:

- retained Kafka events;
- snapshots;
- controlled bootstrap exports;
- dedicated rebuild process.

The exact approach depends on event retention and operational design.

---

# 54. Event Retention

Kafka retention should reflect event purpose.

Not every topic needs infinite retention.

Retention should consider:

- replay requirements;
- audit requirements;
- storage cost;
- projection rebuilding;
- privacy obligations.

Exact durations belong to deployment/operations design.

---

# 55. Compacted Topics

Kafka log compaction may be useful for state-like projection streams.

However, domain-event topics should not automatically be compacted.

Compaction should be introduced only where event semantics support it.

---

# 56. Event Replay

Replay can be useful for:

- rebuilding projections;
- recalculating analytics;
- recovering consumers.

Replay must not accidentally repeat irreversible external side effects.

---

# 57. Replay-Safe Consumers

Consumers performing actions such as:

- sending notifications;
- charging payments;
- emailing users;

must distinguish:

```text
historical replay
```

from:

```text
live business event
```

where needed.

---

# 58. Notification Replay Rule

Rebuilding a Notification projection must not send every historical notification again.

---

# 59. Analytics Replay

Analytics consumers are typically well suited to replay because derived metrics can be recalculated.

---

# 60. Event Schema Registry

The platform should maintain event contract definitions centrally in source control.

Potential approaches include:

- JSON Schema;
- Avro;
- Protobuf.

The exact serialization technology may be selected during implementation.

---

# 61. Serialization Baseline

If using JSON initially, events must still be formally documented and versioned.

Using JSON does not mean:

> "Anything goes."

A JSON event remains a contract.

---

# 62. Schema Governance

Every integration event should have:

- owning service;
- event type;
- version;
- schema;
- description;
- partition key;
- expected consumers;
- compatibility policy.

---

# 63. Event Catalogue

A central event catalogue should be maintained in documentation or source control.

Conceptual structure:

```text
events/
├── identity/
├── learner/
├── organisation/
├── curriculum/
├── library/
├── learning/
├── assessment/
├── progress/
├── subscription/
└── laboratory/
```

---

# 64. Authentication / Identity Events

Potential events:

## `UserCreated`

Published when a platform user is created.

Payload:

```json
{
  "userId": "U123",
  "status": "ACTIVE"
}
```

Consumers may include:

- Audit;
- Analytics where justified.

---

## `UserActivated`

Payload:

```json
{
  "userId": "U123"
}
```

---

## `UserSuspended`

Payload:

```json
{
  "userId": "U123",
  "reasonCode": "..."
}
```

Sensitive administrative details should not necessarily be broadcast.

---

# 65. Learner Domain Events

## `LearnerCreated`

Published by:

```text
learner-service
```

Partition key:

```text
learnerId
```

Example payload:

```json
{
  "learnerId": "L123",
  "userId": "U123",
  "status": "ACTIVE"
}
```

Potential consumers:

- Analytics;
- Organisation;
- Learning;
- Learner Progress;
- Audit.

---

## `LearnerUpdated`

Should include externally meaningful fields only.

Do not publish every internal profile field if consumers do not need it.

---

## `LearnerStatusChanged`

Example:

```json
{
  "learnerId": "L123",
  "previousStatus": "ACTIVE",
  "newStatus": "SUSPENDED"
}
```

---

# 66. Organisation Domain Events

## `OrganisationCreated`

```json
{
  "organisationId": "ORG123",
  "organisationType": "SCHOOL",
  "status": "ACTIVE"
}
```

---

## `MembershipCreated`

```json
{
  "membershipId": "MEM123",
  "organisationId": "ORG123",
  "userId": "U123",
  "learnerId": "L123",
  "membershipRole": "LEARNER",
  "status": "ACTIVE"
}
```

---

## `MembershipEnded`

```json
{
  "membershipId": "MEM123",
  "organisationId": "ORG123",
  "learnerId": "L123",
  "endedAt": "..."
}
```

---

## `LearnerEnrolled`

```json
{
  "enrolmentId": "ENR123",
  "learnerId": "L123",
  "organisationId": "ORG123",
  "academicYearId": "AY2026",
  "classId": "CLASS-S3",
  "streamId": "STREAM-EAST"
}
```

---

## `EducatorAssigned`

```json
{
  "assignmentId": "EA123",
  "organisationId": "ORG123",
  "educatorUserId": "U900",
  "subjectId": "SUBJ-MATH",
  "classId": "CLASS-S3"
}
```

---

# 67. Coaching Events

## `CoachRelationshipCreated`

Example:

```json
{
  "coachRelationshipId": "CR123",
  "learnerId": "L123",
  "coachUserId": "U456",
  "organisationId": null,
  "subjectId": "SUBJ-MATH",
  "status": "ACTIVE",
  "startsAt": "...",
  "endsAt": "..."
}
```

Potential consumers:

- Learning;
- Learner Progress;
- Analytics;
- Audit.

---

## `CoachRelationshipEnded`

```json
{
  "coachRelationshipId": "CR123",
  "learnerId": "L123",
  "coachUserId": "U456",
  "endedAt": "..."
}
```

This event is important for removing locally projected access.

---

# 68. Curriculum Events

## `CurriculumPublished`

```json
{
  "curriculumId": "CURR123",
  "version": "2026",
  "status": "PUBLISHED"
}
```

---

## `ConceptPublished`

```json
{
  "conceptId": "CONCEPT123",
  "subjectId": "SUBJ-MATH",
  "name": "Linear Equations",
  "status": "PUBLISHED"
}
```

---

## `ConceptUpdated`

Should publish only externally relevant changes.

Consumers may update projections.

---

## `LearningOutcomePublished`

```json
{
  "learningOutcomeId": "LO123",
  "conceptId": "CONCEPT123",
  "status": "PUBLISHED"
}
```

---

# 69. Library Events

## `ResourcePublished`

```json
{
  "resourceId": "RES123",
  "resourceType": "BOOK",
  "title": "Introduction to Algebra",
  "conceptIds": ["CONCEPT123"],
  "status": "PUBLISHED"
}
```

Potential consumers:

- Search;
- AI indexing;
- Analytics;
- Learning.

---

## `ResourceArchived`

```json
{
  "resourceId": "RES123",
  "archivedAt": "..."
}
```

---

## `ResourceAccessed`

High-volume event.

Example:

```json
{
  "resourceId": "RES123",
  "learnerId": "L123",
  "accessedAt": "..."
}
```

Consumers should be limited.

Potential consumer:

- Analytics.

Do not automatically treat this as evidence of understanding.

---

## `ReadingProgressUpdated`

Potential event:

```json
{
  "learnerId": "L123",
  "resourceId": "RES123",
  "progressPercent": 55,
  "updatedAt": "..."
}
```

Because this may be high-frequency, publication frequency should be controlled.

---

# 70. Learning Events

## `LearningGoalCreated`

```json
{
  "learningGoalId": "LG123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "createdByUserId": "U123"
}
```

---

## `LearningActivityAssigned`

```json
{
  "learningActivityId": "LA123",
  "learnerId": "L123",
  "activityType": "PRACTICE",
  "conceptId": "CONCEPT123",
  "organisationId": "ORG123",
  "coachRelationshipId": null,
  "assignedByUserId": "U900"
}
```

---

## `LearningActivityStarted`

```json
{
  "learningActivityId": "LA123",
  "learnerId": "L123",
  "startedAt": "..."
}
```

---

## `LearningActivityCompleted`

```json
{
  "learningActivityId": "LA123",
  "learnerId": "L123",
  "activityType": "GUIDED_LEARNING",
  "conceptId": "CONCEPT123",
  "completedAt": "..."
}
```

Completion alone does not mean mastery.

---

# 71. Practice Events

## `PracticeAttemptStarted`

```json
{
  "practiceAttemptId": "PA123",
  "practiceSetId": "PS123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123"
}
```

---

## `PracticeCompleted`

This is one of the most important Learning events.

Example:

```json
{
  "practiceAttemptId": "PA123",
  "practiceSetId": "PS123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "score": 7,
  "maximumScore": 10,
  "completedAt": "..."
}
```

Potential consumers:

- Learner Progress;
- Analytics;
- Notification where relevant.

---

# 72. Revision Events

## `RevisionScheduled`

```json
{
  "revisionActivityId": "REV123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "scheduledAt": "..."
}
```

---

## `RevisionCompleted`

```json
{
  "revisionActivityId": "REV123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "completedAt": "..."
}
```

---

# 73. Assessment Events

## `AssessmentPublished`

```json
{
  "assessmentId": "ASM123",
  "assessmentVersionId": "ASMV2",
  "assessmentType": "QUIZ",
  "organisationId": "ORG123",
  "publishedAt": "..."
}
```

---

## `SubmissionStarted`

```json
{
  "submissionId": "SUB123",
  "assessmentId": "ASM123",
  "learnerId": "L123",
  "startedAt": "..."
}
```

---

## `SubmissionCompleted`

```json
{
  "submissionId": "SUB123",
  "assessmentId": "ASM123",
  "learnerId": "L123",
  "submittedAt": "..."
}
```

---

## `AssessmentMarked`

Example:

```json
{
  "assessmentId": "ASM123",
  "submissionId": "SUB123",
  "learnerId": "L123",
  "score": 72,
  "maximumScore": 100,
  "conceptResults": [
    {
      "conceptId": "C1",
      "score": 8,
      "maximumScore": 10
    }
  ],
  "markedAt": "..."
}
```

Potential consumers:

- Learner Progress;
- Analytics;
- Notification;
- Audit.

---

## `ResultPublished`

```json
{
  "assessmentResultId": "AR123",
  "assessmentId": "ASM123",
  "learnerId": "L123",
  "publishedAt": "..."
}
```

---

# 74. Learner Progress Events

## `LearningEvidenceRecorded`

Example:

```json
{
  "evidenceId": "EVD123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "evidenceType": "ASSESSMENT",
  "sourceService": "learning-service",
  "sourceReferenceId": "AR123",
  "recordedAt": "..."
}
```

---

## `ConceptProgressUpdated`

```json
{
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "previousState": "DEVELOPING",
  "newState": "STRONG_EVIDENCE",
  "updatedAt": "..."
}
```

This remains a derived interpretation.

---

## `LearningGapIdentified`

```json
{
  "learningGapId": "GAP123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "confidence": 0.82,
  "identifiedAt": "..."
}
```

Do not interpret this as a permanent learner label.

---

## `LearningGapResolved`

```json
{
  "learningGapId": "GAP123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "resolvedAt": "..."
}
```

---

## `RecommendationCreated`

```json
{
  "recommendationId": "REC123",
  "learnerId": "L123",
  "recommendationType": "REVISION",
  "conceptId": "CONCEPT123",
  "targetReferenceId": "REV123"
}
```

---

# 75. Subscription Events

## `SubscriptionActivated`

```json
{
  "subscriptionId": "SUBS123",
  "customerAccountId": "CA123",
  "planId": "PLAN-PRO",
  "startsAt": "..."
}
```

---

## `SubscriptionSuspended`

```json
{
  "subscriptionId": "SUBS123",
  "suspendedAt": "..."
}
```

---

## `SubscriptionCancelled`

```json
{
  "subscriptionId": "SUBS123",
  "cancelledAt": "..."
}
```

---

## `EntitlementGranted`

```json
{
  "customerAccountId": "CA123",
  "entitlementCode": "VIRTUAL_LAB",
  "effectiveFrom": "...",
  "effectiveTo": null
}
```

---

## `EntitlementRevoked`

```json
{
  "customerAccountId": "CA123",
  "entitlementCode": "VIRTUAL_LAB",
  "revokedAt": "..."
}
```

---

# 76. Notification Events

Notification Service primarily consumes events.

It may optionally publish:

```text
NotificationCreated
NotificationDelivered
NotificationFailed
NotificationRead
```

only where another domain legitimately requires that information.

Avoid creating notification-event noise without a use case.

---

# 77. Analytics Events

Analytics primarily consumes events.

It should not normally publish domain-level learner truth.

If it publishes anything, it should clearly be analytical/derived.

Example:

```text
AnalyticsReportGenerated
```

---

# 78. Audit Events

Audit primarily consumes significant events.

It may additionally record platform-level security events such as:

```text
PermissionChanged
RoleChanged
SecurityPolicyChanged
```

depending on ownership.

---

# 79. Future Laboratory Events

The Laboratory domain is architecturally included even before implementation.

Its topic:

```text
education.laboratory.events
```

may remain unused until Laboratory development begins.

---

# 80. `ExperimentCreated`

```json
{
  "experimentId": "EXP123",
  "title": "Acid-Base Titration",
  "subjectId": "CHEMISTRY",
  "createdAt": "..."
}
```

---

# 81. `ExperimentVersionCreated`

```json
{
  "experimentId": "EXP123",
  "experimentVersionId": "EXPV3",
  "versionNumber": 3,
  "createdAt": "..."
}
```

---

# 82. `ExperimentPublished`

```json
{
  "experimentId": "EXP123",
  "experimentVersionId": "EXPV3",
  "publishedAt": "...",
  "conceptIds": ["C-ACID-BASE"]
}
```

Potential consumers:

- Curriculum projections;
- Learning;
- Search;
- AI indexing;
- Analytics.

---

# 83. `ExperimentStarted`

```json
{
  "experimentAttemptId": "EA123",
  "experimentId": "EXP123",
  "experimentVersionId": "EXPV3",
  "learnerId": "L123",
  "startedAt": "..."
}
```

Partition key:

```text
experimentAttemptId
```

---

# 84. `ObservationRecorded`

```json
{
  "observationId": "OBS123",
  "experimentAttemptId": "EA123",
  "learnerId": "L123",
  "recordedAt": "..."
}
```

The full observation text should only be broadcast if a consumer genuinely requires it.

---

# 85. `MeasurementRecorded`

```json
{
  "measurementId": "M123",
  "experimentAttemptId": "EA123",
  "variableId": "VAR-TEMP",
  "value": 42.0,
  "unit": "CELSIUS",
  "recordedAt": "..."
}
```

This event may become high-volume.

Consumers should be selected deliberately.

---

# 86. `ReflectionSubmitted`

```json
{
  "reflectionId": "REF123",
  "experimentAttemptId": "EA123",
  "learnerId": "L123",
  "submittedAt": "..."
}
```

Private reflection content should not automatically be broadcast.

---

# 87. `ExperimentCompleted`

One of the most important Laboratory events.

```json
{
  "experimentAttemptId": "EA123",
  "experimentId": "EXP123",
  "experimentVersionId": "EXPV3",
  "learnerId": "L123",
  "conceptIds": ["C-ACID-BASE"],
  "completedAt": "..."
}
```

Potential consumers:

- Learner Progress;
- Analytics;
- Notification;
- Audit.

---

# 88. `ExperimentAbandoned`

```json
{
  "experimentAttemptId": "EA123",
  "learnerId": "L123",
  "abandonedAt": "..."
}
```

This may be useful for analytics but should not automatically become negative learner evidence.

---

# 89. `ExperimentEvidenceRecorded`

If Laboratory creates laboratory-specific evidence:

```json
{
  "laboratoryEvidenceId": "LABE123",
  "experimentAttemptId": "EA123",
  "learnerId": "L123",
  "conceptId": "C-ACID-BASE",
  "evidenceType": "LAB_ANALYSIS",
  "recordedAt": "..."
}
```

Learner Progress may then interpret it.

---

# 90. Scientific Model Events

Possible future governance events:

```text
ScientificModelCreated
ScientificModelValidated
ScientificModelVersionPublished
ScientificModelRetired
```

These should only exist if scientific-model lifecycle requires cross-domain integration.

---

# 91. Scientific Result Authority

An event such as:

```text
ExperimentCompleted
```

must result from authoritative simulation state.

It must not be produced because:

```text
AI said the experiment should have completed
```

The source is:

```text
Validated Scientific Model
        ↓
Simulation
        ↓
Laboratory State
        ↓
Event
```

---

# 92. Event Flow — Independent Learner Practice

```text
Learner completes practice
        ↓
Learning Service
        ↓
Persist PracticeAttempt
        ↓
Outbox
        ↓
PracticeCompleted
        ↓
Kafka
        ├── Learner Progress
        ├── Analytics
        └── Notification if useful
```

---

# 93. Event Flow — School Assessment

```text
Learner submits school assessment
        ↓
Assessment module in Learning Service
        ↓
SubmissionCompleted
        ↓
Marking
        ↓
AssessmentMarked
        ↓
Kafka
        ├── Learner Progress
        ├── Analytics
        ├── Notification
        └── Audit
```

---

# 94. Event Flow — Coaching Relationship

```text
Coach relationship created
        ↓
Organisation Service
        ↓
CoachRelationshipCreated
        ↓
Kafka
        ├── Learning updates relationship projection
        ├── Progress updates access projection
        ├── Analytics
        └── Audit
```

---

# 95. Event Flow — Coaching Relationship Ends

```text
Relationship ended
        ↓
Organisation Service
        ↓
CoachRelationshipEnded
        ↓
Kafka
        ↓
Consumers revoke projected access
```

This is a security-sensitive flow.

Consumer lag should be monitored.

---

# 96. Event Flow — Resource Publication

```text
Content manager publishes book
        ↓
Library module in Knowledge Service
        ↓
ResourcePublished
        ↓
Kafka
        ├── AI indexing pipeline
        ├── Search projection
        ├── Learning projection
        └── Analytics
```

---

# 97. Event Flow — Entitlement Granted

```text
Subscription activated
        ↓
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

Consumers update local entitlement projections.

---

# 98. Event Flow — Virtual Laboratory

```text
ExperimentCompleted
        ↓
Kafka
        ├── Learner Progress
        │       ↓
        │ Learning Evidence
        │       ↓
        │ Progress Update
        │
        ├── Analytics
        ├── Notification
        └── Audit
```

---

# 99. Learner Progress Evidence Flow

Learner Progress consumes multiple evidence sources.

```text
PracticeCompleted ───────┐
AssessmentMarked ────────┤
RevisionCompleted ───────┤
LearnerExplanation ──────┤
TeacherObservation ──────┤
TutorFeedback ───────────┼──► Learner Progress
ExperimentCompleted ─────┘
```

This supports:

```text
Activity
  ≠
Evidence
  ≠
Mastery
```

---

# 100. Teacher Observation Event

If authorised educator observations are shared:

```text
EducatorObservationRecorded
```

Example:

```json
{
  "observationId": "EO123",
  "learnerId": "L123",
  "observerUserId": "U900",
  "conceptId": "CONCEPT123",
  "contextType": "SCHOOL",
  "contextId": "ORG123",
  "recordedAt": "..."
}
```

Full private comments should not necessarily be broadcast.

---

# 101. Tutor Feedback Event

Potential:

```text
TutorFeedbackRecorded
```

Example:

```json
{
  "feedbackId": "TF123",
  "learnerId": "L123",
  "coachRelationshipId": "CR123",
  "conceptId": "CONCEPT123",
  "recordedAt": "..."
}
```

---

# 102. AI Events

AI interactions require special care because of:

- privacy;
- high message volume;
- non-authoritative output.

Potential events should remain minimal.

Examples:

```text
LearnerExplanationAnalysed
AIPracticeGenerated
```

Do not publish every chat message to Kafka by default.

---

# 103. Learner Explanation Analysed

Example:

```json
{
  "analysisId": "AIA123",
  "learnerId": "L123",
  "conceptId": "CONCEPT123",
  "analysisType": "LEARNER_EXPLANATION",
  "createdAt": "..."
}
```

The detailed generated text may remain inside AI-owned storage.

---

# 104. Event Security

Kafka access should follow least privilege.

For example:

```text
learning-service / assessment module
```

may publish to:

```text
education.assessment.events
```

and consume only topics it needs.

It should not receive unrestricted access to every platform topic.

---

# 105. Kafka ACL Strategy

Where supported, Kafka ACLs should restrict:

- producer topics;
- consumer topics;
- consumer groups;
- administrative operations.

---

# 106. Encryption

Kafka communication should use transport encryption where deployed across untrusted network boundaries.

Credentials should be managed through secure runtime configuration.

---

# 107. Consumer Groups

Each logical consuming capability should use a stable consumer group.

Example:

```text
learner-progress-assessment-consumer
analytics-assessment-consumer
notification-assessment-consumer
```

Exact naming should follow deployment standards.

---

# 108. Consumer Scaling

Multiple instances of one service may join the same consumer group.

Kafka will distribute partitions among them.

Example:

```text
learner-progress-service instance 1
learner-progress-service instance 2
learner-progress-service instance 3
```

all consume as one group.

---

# 109. Independent Consumers

Learner Progress and Analytics must use different consumer groups.

Otherwise Kafka would distribute events between them rather than give each domain its own copy.

---

# 110. Event Processing Lag

Consumer lag should be monitored.

Important because delayed events can affect:

- learner progress updates;
- entitlement revocation;
- coaching access revocation;
- notifications;
- analytics freshness.

---

# 111. Security-Sensitive Event Lag

Particular attention should be paid to events such as:

```text
MembershipEnded
CoachRelationshipEnded
PermissionRevoked
EntitlementRevoked
```

because stale projections may temporarily preserve access.

Services handling sensitive operations may require safeguards beyond eventual projection state.

Detailed strategy belongs to Security Architecture.

---

# 112. Event Observability

Track at least:

- produced-event count;
- publish failures;
- outbox backlog;
- consumer lag;
- processing failures;
- retry count;
- DLT volume;
- unsupported event versions;
- processing latency.

---

# 113. Event Logging

Logs should include:

```text
eventId
eventType
eventVersion
correlationId
producer
consumer
```

where appropriate.

Avoid logging full sensitive payloads.

---

# 114. Distributed Tracing

Where tracing infrastructure is available:

```text
HTTP request
  ↓
service transaction
  ↓
Kafka event
  ↓
consumer processing
```

should be traceable through propagated correlation/trace context.

---

# 115. Event Contract Documentation

Each event should document:

```text
Event Type
Owner
Topic
Version
Partition Key
Purpose
Trigger
Payload
Consumers
Idempotency expectations
Privacy classification
```

---

# 116. Example Event Contract Definition

## `PracticeCompleted`

**Owner:** Learning Service  
**Topic:** `education.learning.events`  
**Version:** 1  
**Partition Key:** `practiceAttemptId`

**Purpose:**  
Indicates that the learner has completed a practice attempt.

**Trigger:**  
Practice attempt successfully transitions to `COMPLETED`.

**Payload:**

```json
{
  "practiceAttemptId": "PA123",
  "practiceSetId": "PS123",
  "learnerId": "L123",
  "conceptId": "C123",
  "score": 8,
  "maximumScore": 10,
  "completedAt": "..."
}
```

**Expected Consumers:**

- Learner Progress;
- Analytics;
- Notification where configured.

**Idempotency:**

Consumers must process by `eventId` or natural unique source reference.

---

# 117. Example Event Contract — `AssessmentMarked`

**Owner:** Assessment module in Learning Service  
**Topic:** `education.assessment.events`  
**Version:** 1  
**Partition Key:** `submissionId`

**Purpose:**  
Indicates completion of marking for an assessment submission.

**Payload:**

```json
{
  "assessmentId": "ASM123",
  "submissionId": "SUB123",
  "learnerId": "L123",
  "score": 72,
  "maximumScore": 100,
  "conceptResults": [],
  "markedAt": "..."
}
```

**Consumers:**

- Learner Progress;
- Analytics;
- Notification;
- Audit.

---

# 118. Example Event Contract — `CoachRelationshipEnded`

**Owner:** Organisation Service  
**Topic:** `education.organisation.events`  
**Version:** 1  
**Partition Key:** `coachRelationshipId`

**Purpose:**  
Signals that a coach is no longer authorised through the relationship.

**Payload:**

```json
{
  "coachRelationshipId": "CR123",
  "learnerId": "L123",
  "coachUserId": "U456",
  "endedAt": "..."
}
```

**Consumers:**

- Learning;
- Learner Progress;
- Analytics;
- Audit.

Security-sensitive consumers should process this promptly.

---

# 119. Example Event Contract — `EntitlementRevoked`

**Owner:** Subscription Service  
**Topic:** `education.subscription.events`  
**Version:** 1  
**Partition Key:** `customerAccountId`

**Purpose:**  
Signals that a customer can no longer use a capability.

**Payload:**

```json
{
  "customerAccountId": "CA123",
  "entitlementCode": "VIRTUAL_LAB",
  "revokedAt": "..."
}
```

**Consumers:**

- Laboratory;
- Library;
- AI;
- any service enforcing that entitlement.

---

# 120. Example Event Contract — `ExperimentCompleted`

**Owner:** Laboratory Service  
**Topic:** `education.laboratory.events`  
**Version:** 1  
**Partition Key:** `experimentAttemptId`

**Purpose:**  
Signals that a learner has completed a valid experiment attempt.

**Payload:**

```json
{
  "experimentAttemptId": "EA123",
  "experimentId": "EXP123",
  "experimentVersionId": "EXPV3",
  "learnerId": "L123",
  "conceptIds": ["C123"],
  "completedAt": "..."
}
```

**Consumers:**

- Learner Progress;
- Analytics;
- Notification;
- Audit.

---

# 121. Command Messages

The baseline architecture favours events over Kafka-based command choreography.

Avoid building flows like:

```text
Learning Service
   ↓
Kafka command
"Assessment module in Learning Service, please create assessment"
```

unless a genuine asynchronous command pattern is intentionally introduced.

The default is:

> Services react to business facts rather than being orchestrated through command messages.

---

# 122. Choreography vs Orchestration

The platform primarily uses choreography.

Example:

```text
AssessmentMarked
    ↓
Progress reacts
Analytics reacts
Notification reacts
```

No central orchestrator is required.

---

# 123. When Orchestration May Be Needed

A dedicated workflow/orchestration mechanism may eventually be justified for:

- complex long-running workflows;
- compensation;
- many dependent state transitions.

It should not be introduced prematurely.

---

# 124. Saga Considerations

If a future workflow spans multiple domains and requires compensation, a saga pattern may be considered.

Example future case:

```text
Organisation subscription purchase
+
external payment
+
entitlement activation
+
seat allocation
```

The current educational flows generally do not require distributed transactions.

---

# 125. No Distributed Database Transactions

Do not implement cross-service ACID transactions.

Example prohibited concept:

```text
Learning transaction
+
Assessment transaction
+
Progress transaction
=
one distributed DB transaction
```

Instead:

```text
Local transaction
  ↓
Event
  ↓
Other local transactions
```

---

# 126. Eventual Consistency Is Expected

The platform accepts that some cross-domain views may take a short time to update.

Example:

```text
Assessment marked now
Progress dashboard updates moments later
```

The UX should handle this appropriately.

---

# 127. User-Facing Consistency

A user should not be misled.

If processing remains asynchronous, the UI may show:

```text
Assessment submitted
Result processing
```

rather than implying every downstream system has already updated.

---

# 128. Event Timestamp Semantics

`occurredAt` means:

> when the business event occurred

not:

> when Kafka received it.

Additional transport timestamps may exist but should not replace business time.

---

# 129. Clock Handling

Services should use consistent time standards.

Persist and publish timestamps in UTC.

Convert to user-local time at presentation boundaries.

---

# 130. Event IDs

Event IDs should be globally unique.

Suitable strategies include:

- UUID;
- UUIDv7;
- ULID.

The platform should standardise on one implementation approach.

---

# 131. Aggregate IDs

Aggregate identifiers should be stable and generated by the owning domain.

Examples:

```text
learnerId
assessmentId
practiceAttemptId
experimentAttemptId
```

Consumers must not generate replacement identifiers for authoritative external entities.

---

# 132. Event Evolution Example

Version 1:

```json
{
  "learnerId": "L1",
  "score": 8
}
```

Version 2 may add:

```json
{
  "learnerId": "L1",
  "score": 8,
  "maximumScore": 10,
  "conceptResults": []
}
```

If old consumers can safely ignore new fields, this may remain compatible.

If score semantics changed entirely, a new version would be required.

---

# 133. Event Deprecation

Deprecated event versions should have:

- migration plan;
- consumer inventory;
- support period;
- removal plan.

Do not remove an event version while active consumers still require it.

---

# 134. Consumer Inventory

The platform should maintain a simple dependency catalogue.

Example:

```text
AssessmentMarked v1

Consumers:
- learner-progress-service
- analytics-service
- notification-service
- audit-service
```

This makes contract changes safer.

---

# 135. High-Volume Events

Potential high-volume events include:

- ResourceAccessed;
- ReadingProgressUpdated;
- MeasurementRecorded;
- AI interaction telemetry.

High-volume events should be carefully evaluated.

Do not publish every mouse movement, page scroll, or simulation frame.

---

# 136. Event Granularity

Prefer educationally meaningful events.

Bad:

```text
MouseMoved
ScrollChanged
SimulationFrameRendered
```

Better:

```text
ResourceAccessed
ReadingProgressUpdated
MeasurementRecorded
ExperimentCompleted
```

---

# 137. Simulation State Events

Future Laboratory should not publish every simulation state transition globally.

High-frequency real-time state belongs within the simulation runtime.

Kafka should carry meaningful domain events.

---

# 138. Browser and Kafka

The browser does not directly connect to Kafka.

The pattern remains:

```text
Browser
   ↓
API Gateway
   ↓
Backend Service
   ↓
Kafka
```

Kafka remains internal infrastructure.

---

# 139. WebSocket / Real-Time UI Consideration

Future features may require real-time UI updates.

Examples:

- long-running AI task;
- collaborative study;
- simulation result;
- notification updates.

WebSockets or Server-Sent Events may be introduced separately.

They do not replace Kafka's backend integration role.

---

# 140. Event Testing

Tests should include:

- producer contract tests;
- consumer contract tests;
- serialization tests;
- version compatibility tests;
- idempotency tests;
- retry tests;
- DLT tests;
- partition-key tests;
- outbox tests.

---

# 141. Producer Contract Test

A producer test should confirm:

```text
Given business state transition
When transaction succeeds
Then correct event type/version/payload is generated
```

---

# 142. Consumer Idempotency Test

Example:

```text
Given PracticeCompleted EVT-123
When received twice
Then only one evidence record exists
```

---

# 143. Replay Test

Projection consumers should be tested with historical replay where replay is an intended capability.

---

# 144. Failure Test

Example:

```text
Consumer database unavailable
       ↓
event retries
       ↓
no duplicate business side effect
       ↓
event eventually succeeds / moves to DLT
```

---

# 145. Outbox Test

Test:

```text
Business transaction succeeds
       ↓
outbox row exists
```

and:

```text
publish succeeds
       ↓
outbox marked published
```

---

# 146. Observability Dashboard

Operations should eventually expose:

```text
Topic throughput
Consumer lag
DLT count
Outbox backlog
Publish failure rate
Consumer failure rate
Processing latency
```

---

# 147. Alerting

Potential alerts:

- outbox backlog exceeds threshold;
- consumer lag exceeds threshold;
- DLT volume increases;
- event publication fails repeatedly;
- unsupported event version encountered;
- entitlement consumer delayed;
- coaching-access revocation consumer delayed.

---

# 148. Governance Rule — New Event

Before introducing a new event, answer:

1. What business fact occurred?
2. Who owns that fact?
3. Which consumers need it?
4. Why is an existing event insufficient?
5. What is the partition key?
6. Does it contain personal data?
7. Does it need long retention?
8. Is it high volume?
9. What is its versioning strategy?

---

# 149. Governance Rule — New Consumer

Before consuming an event, answer:

1. What business capability requires it?
2. Is a local projection required?
3. Does the consumer need every event?
4. What happens during replay?
5. Is processing idempotent?
6. What happens on failure?
7. What data is stored locally?
8. Is local data authoritative or derived?

---

# 150. Governance Rule — Do Not Couple to Unneeded Fields

A consumer should depend only on fields it genuinely needs.

Do not write consumer logic around unrelated payload properties simply because they happen to exist.

---

# 151. Governance Rule — Events Are Contracts

Once published and consumed, an event becomes an integration contract.

Changing it requires the same care as changing a public API.

---

# 152. Development Environment

Developers should be able to run Kafka locally or through containerised infrastructure.

Recommended development tooling may include:

- Docker Compose;
- local Kafka;
- Kafka UI/inspection tools;
- test containers.

Exact tooling belongs to development/deployment documentation.

---

# 153. Integration Test Environment

Integration environments should include Kafka so event-based behaviour is tested realistically.

Mocking Kafka alone is insufficient for all integration scenarios.

---

# 154. Production Considerations

Production Kafka architecture should consider:

- broker availability;
- replication;
- partition count;
- retention;
- storage;
- ACLs;
- encryption;
- monitoring;
- backup/recovery assumptions.

Detailed infrastructure configuration belongs to Deployment & Infrastructure Architecture.

---

# 155. Service Startup Behaviour

Services should tolerate temporary Kafka unavailability according to their role.

For example:

- read APIs may continue where possible;
- new outbox events may accumulate;
- consumers reconnect when Kafka returns.

Services should avoid losing domain events.

---

# 156. Kafka Failure Example

```text
Kafka unavailable
   ↓
Learning Service
   ↓
Practice transaction succeeds
   ↓
PracticeCompleted stored in outbox
   ↓
Kafka restored
   ↓
Outbox publisher sends event
```

This is an important reason for the outbox.

---

# 157. Consumer Failure Example

```text
Kafka working
   ↓
Learner Progress database unavailable
   ↓
AssessmentMarked received
   ↓
processing fails
   ↓
retry
   ↓
event retained
   ↓
processing succeeds later
```

Assessment remains unaffected.

---

# 158. Core Architectural Invariants

The event-driven architecture must preserve the following:

1. Events represent business facts.
2. The authoritative owner publishes the event.
3. Consumers do not overwrite another domain's authority.
4. Event delivery is assumed at least once.
5. Consumers are idempotent.
6. Important producer transactions use transactional outbox.
7. Events are versioned.
8. Ordering is only guaranteed within appropriate partitions.
9. Local projections remain non-authoritative.
10. Kafka does not replace PostgreSQL.
11. Kafka does not replace client-facing APIs.
12. Sensitive data is minimised.
13. AI outputs remain non-authoritative.
14. Laboratory simulation remains scientifically authoritative for experiment results.
15. Virtual Laboratory uses the same event architecture when introduced.

---

# 159. Target Event Architecture

```text
                         DOMAIN SERVICES
                               │
                               │
                    Local Business Transaction
                               │
                               ▼
                            OUTBOX
                               │
                               ▼
                          KAFKA BUS
                               │
         ┌─────────────────────┼─────────────────────┐
         │                     │                     │
         ▼                     ▼                     ▼
     Projections          Derived Logic        Supporting Services
         │                     │                     │
         ▼                     ▼                     ▼
   Local Read Models    Learner Progress      Notification
                         Analytics             Audit
                         Recommendations       AI Indexing
```

Future:

```text
Laboratory Service
       ↓
ExperimentCompleted
       ↓
Kafka
       ↓
Learner Progress
```

---

# 160. Final Event-Driven Principle

The platform should not integrate services as:

> **A chain of synchronous services calling one another.**

It should integrate them as:

> **Independent domain owners publishing business facts that other domains may react to.**

The preferred mental model is:

```text
Something happened
      ↓
Owning service records it
      ↓
Owning service publishes it
      ↓
Interested services react independently
```

This creates a platform that can grow from:

- independent learning;
- library;
- practice;
- assessment;

into:

- coaching;
- organisational learning;
- subscriptions;
- advanced learner intelligence;
- Virtual Laboratory;

without turning backend services into a tightly coupled distributed monolith.

The final rule is:

> **Own locally. Publish facts. React independently. Preserve authority.**
