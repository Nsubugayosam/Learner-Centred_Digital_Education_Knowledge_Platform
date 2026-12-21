# DOMAIN & BUSINESS CAPABILITY DESIGN DOCUMENT

## Learner-Centred Digital Education and Knowledge Platform

**Document Type:** Domain & Business Capability Design  
**Product Domain:** Digital Education / Learning / Digital Library / Practical Learning  
**Status:** Foundational Domain Definition  
**Purpose:** Define business domains, capability boundaries, ownership and relationships before technical architecture  
**Primary Design Principle:** Learner-centred, domain-oriented, capability-first  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document translates the requirements defined in the SRS into a coherent business-domain model.

Its purpose is to answer:

- What are the major business domains?
- Which capabilities naturally belong together?
- What business information does each domain own?
- Which capabilities should remain together?
- Which capabilities should be separated?
- How does the learner exist independently of organisations?
- How are schools, tutors, coaches and study groups represented?
- What relationships exist between domains?
- Which areas are core and which are supporting?
- Which areas may become independent services later?
- How does the future Virtual Laboratory fit into the overall model?

This document intentionally does **not** prescribe the final microservice implementation.

A business domain may eventually become:

- one service;
- several modules within a service;
- or, where justified, multiple services.

The domain model comes first.

---

# 2. Domain Design Principles

## 2.1 Learner-Centred Domain Model

The platform shall be organised around the learner's educational journey.

The learner is not a subordinate entity of a school.

A learner may exist independently and later participate in:

- a school;
- a coaching relationship;
- a study group;
- a coaching centre;
- an educational programme;
- independent learning.

The core model is:

```text id="dom1"
                      Learner
                         │
       ┌─────────────────┼─────────────────┐
       │                 │                 │
   Organisation        Coach            Independent
   Relationship      Relationship          Learning
       │                 │                 │
       └─────────────────┼─────────────────┘
                         ↓
                    Learning Context
```

---

## 2.2 Business Capability First

Capabilities should be grouped according to the business and educational responsibility they represent.

Technical convenience should not determine domain boundaries.

---

## 2.3 Clear Ownership

Every important business concept should have a clear authoritative owner.

For example:

> A learner's authentication identity should have one authoritative owner.

Other domains may reference that learner but should not create competing authoritative identities.

---

## 2.4 Avoid Unnecessary Splitting

The platform should not create a separate service for every noun or feature.

Examples:

- bookmark;
- note;
- practice;
- revision;
- highlight;
- measurement;
- learning gap;

do not automatically require separate services.

They belong inside a broader cohesive domain where appropriate.

---

## 2.5 Avoid Unnecessary Coupling

Unrelated responsibilities should not be forced together simply because they interact.

For example:

- assessment results;
- curriculum;
- books;
- experiment simulation;

should not be owned by the same domain merely because they contribute to learning.

---

## 2.6 Domain Independence

Each domain should have:

- clear responsibility;
- clear authoritative data;
- clear boundaries;
- controlled integration with other domains.

---

## 2.7 Business Truth Must Have an Owner

A domain that owns a business concept is responsible for maintaining its authoritative state.

Other domains may:

- reference it;
- consume events about it;
- maintain projections;

but must not silently become competing sources of truth.

---

## 2.8 Learning Context Is Separate From Identity

The platform must distinguish:

```text id="dom2"
User Identity
      ↓
Learner
      ↓
Learning Context
```

A learning context may be:

- independent;
- organisational;
- coaching;
- study group;
- assessment;
- practical/laboratory.

This prevents the learner from being permanently tied to one institution.

---

# 3. High-Level Domain Model

The platform can be organised into the following major domains.

## Core Domains

1. **Identity & Access Domain**
2. **Learner Domain**
3. **Educational Organisation & Relationship Domain**
4. **Knowledge & Curriculum Domain**
5. **Library & Learning Resource Domain**
6. **Learning Domain**
7. **Assessment Domain**
8. **Learner Intelligence & Progress Domain**

## Supporting / Platform Domains

9. **AI Learning Assistance Domain**
10. **Communication & Notification Domain**
11. **Analytics & Reporting Domain**
12. **Content Governance Domain**
13. **Subscription & Entitlement Domain**
14. **Audit Domain**

## Future Integrated Domain

15. **Virtual Laboratory Domain**

---

# 4. High-Level Domain Relationship

```text id="dom3"
                       Identity & Access
                              │
                              ▼
                           Learner
                              │
        ┌─────────────────────┼─────────────────────┐
        │                     │                     │
  Organisation           Coach/Tutor          Independent
  Relationship           Relationship           Learning
        │                     │                     │
        └─────────────────────┼─────────────────────┘
                              ▼
                         Learning Context
                              │
         ┌────────────────────┼────────────────────┐
         ▼                    ▼                    ▼
   Curriculum             Library              Learning
         │                    │                    │
         └────────────────────┼────────────────────┘
                              ▼
                           Practice
                              │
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

Supporting domains operate around this model.

---

# 5. Domain 1 — Identity & Access

## 5.1 Purpose

Responsible for determining:

> **Who is the user and what are they authorised to do?**

---

## 5.2 Capabilities

Includes:

- user identity;
- authentication;
- credentials;
- roles;
- permissions;
- account lifecycle;
- sessions;
- platform-level access rules.

---

## 5.3 Authoritative Information

Owns:

- user identity;
- credentials;
- authentication state;
- roles;
- permissions;
- account status.

---

## 5.4 Does Not Own

Does not own:

- learner progress;
- school enrolment;
- coaching relationship;
- curriculum;
- assessments;
- grades;
- learning activity.

---

# 6. Domain 2 — Learner

## 6.1 Purpose

Responsible for representing the learner as a persistent educational participant.

It answers:

> **Who is learning, independent of where that learning happens?**

---

## 6.2 Capabilities

Includes:

- learner profile;
- learner educational preferences;
- learning goals;
- learner-level settings;
- learner learning identity reference;
- learner-owned learning context references.

---

## 6.3 Core Principle

A learner may exist without:

- a school;
- a teacher;
- a tutor;
- an organisation.

---

## 6.4 Authoritative Information

Owns:

- learner profile;
- learner status;
- learner-level educational preferences where applicable;
- learner-owned learning goals where not better owned by Learning.

---

## 6.5 Does Not Own

Does not own:

- school enrolment;
- coaching membership;
- assessments;
- progress interpretation;
- books;
- curriculum.

---

# 7. Domain 3 — Educational Organisation & Relationship

## 7.1 Purpose

Responsible for educational organisations and authorised relationships around the learner.

It answers:

> **Within what organised educational context is this learner or educator operating?**

---

## 7.2 Organisation Types

May include:

- school;
- coaching centre;
- academy;
- educational programme;
- training organisation;
- other approved educational organisation.

---

## 7.3 Capabilities

Includes:

- organisations;
- organisation type;
- academic years where applicable;
- classes;
- streams;
- programmes;
- cohorts;
- subject offerings;
- educator assignments;
- learner membership;
- organisation roles;
- tutor/coach relationships;
- relationship scope;
- relationship lifecycle.

---

# 8. Why School Is No Longer the Entire Domain

The original model centred this area around schools.

The broader platform requires a more flexible concept.

Instead of:

```text id="dom4"
School
 └── Learner
```

the platform should model:

```text id="dom5"
Educational Organisation
    │
    ├── School
    ├── Coaching Centre
    ├── Academy
    └── Programme
```

and separately:

```text id="dom6"
Learner
   │
   └── Organisation Membership
```

This allows the same learner to participate in multiple contexts.

---

# 9. School Capability

Schools remain first-class organisational entities.

School-specific capabilities may include:

- academic year;
- class;
- stream;
- department;
- subject offering;
- teacher assignment;
- learner enrolment.

These capabilities belong inside the organisation domain rather than defining the learner domain.

---

# 10. Coaching Relationship Capability

A coaching relationship represents scoped educational support between:

```text id="dom7"
Learner
   ↕
Tutor / Coach
```

The relationship may define:

- subject;
- topic;
- programme;
- duration;
- permissions;
- learning objectives.

---

## 10.1 Authoritative Ownership

The organisation/relationship domain owns:

- whether the relationship exists;
- relationship scope;
- relationship status;
- start/end dates;
- participant identifiers.

It does not own the learner's learning progress.

---

# 11. Study Group Relationship Capability

Study groups may belong to:

- Learning Domain;
- or Organisation/Relationship Domain;

depending on the final implementation model.

The business distinction is:

> A study group is a learning relationship among participants, not the learner's identity.

The group may contain:

- learners;
- facilitator;
- teacher;
- coach.

---

# 12. Domain 4 — Knowledge & Curriculum

## 12.1 Purpose

Defines the educational knowledge structure.

It answers:

> **What is being learned and how is knowledge organised?**

---

## 12.2 Capabilities

Includes:

- curriculum;
- curriculum framework;
- subjects;
- topics;
- subtopics;
- concepts;
- learning outcomes;
- prerequisites;
- relationships between concepts.

---

## 12.3 Flexible Structure

The domain should not require every curriculum to use exactly:

```text id="dom8"
Class
 → Subject
 → Topic
 → Subtopic
 → Concept
```

The structure must support different educational frameworks.

---

## 12.4 Authoritative Information

Owns:

- curriculum;
- knowledge structure;
- concepts;
- learning outcomes;
- prerequisite relationships.

---

## 12.5 Does Not Own

Does not own:

- learner mastery;
- book content;
- practice attempts;
- experiment state.

---

# 13. Knowledge Graph Capability

The Curriculum domain may support relationships such as:

```text id="dom9"
Concept A
   ↓ prerequisite
Concept B
   ↓ related-to
Concept C
```

This enables:

- prerequisite detection;
- knowledge navigation;
- learning recommendations;
- AI contextualisation.

---

# 14. Domain 5 — Library & Learning Resources

## 14.1 Purpose

Manages educational resources and learner interaction with those resources.

It answers:

> **What educational material is available and how can the learner access and interact with it?**

---

## 14.2 Capabilities

Includes:

- books;
- textbooks;
- authors;
- publishers;
- editions;
- digital resources;
- catalogue;
- metadata;
- resource access rights;
- reader;
- bookmarks;
- highlights;
- annotations;
- reading position;
- reading history.

---

# 15. Why Reader Belongs in Library

The reader exists primarily to consume library resources.

Therefore:

```text id="dom10"
Resource
   ↓
Reader
   ↓
Bookmark
   ↓
Highlight
   ↓
Reading Position
```

naturally belongs inside the same business domain.

No initial reason exists for:

- bookmark-service;
- highlight-service;
- reader-service;
- reading-history-service.

---

# 16. Resource-to-Curriculum Relationship

The Library references curriculum identifiers.

For example:

```text id="dom11"
Resource
   ├── subject_id
   ├── concept_id
   └── learning_outcome_id
```

Curriculum remains the authoritative owner of those concepts.

---

# 17. Resource Access Capability

Access to resources may depend on:

- public access;
- licence;
- subscription;
- organisation entitlement;
- individual entitlement;
- assignment.

Commercial access should not redefine Library ownership.

---

# 18. Domain 6 — Learning

## 18.1 Purpose

Responsible for how the learner actively engages in learning.

It answers:

> **How does the learner actually learn, practise, revise and progress through learning activities?**

---

## 18.2 Capabilities

Includes:

- learning activities;
- learning sessions;
- learning goals;
- learning plans;
- practice;
- exercises;
- guided learning;
- revision;
- learning pathways;
- self-directed learning;
- educator-assigned learning.

---

# 19. Learning Context

A learning activity may exist within different contexts.

```text id="dom12"
Learning Activity
│
├── Independent
├── School
├── Coaching
├── Study Group
└── Programme
```

The activity remains owned by Learning.

The context references another domain.

---

# 20. Learning Activity Capability

A learning activity may represent:

- reading;
- guided lesson;
- practice;
- assignment;
- revision;
- project;
- experiment reference;
- assessment reference.

---

# 21. Learning Session Capability

A session records a learner's active learning period where useful.

It may contain:

- learner reference;
- activity;
- start/end;
- relevant context;
- interactions.

Time spent alone must not equal understanding.

---

# 22. Practice Capability

Practice belongs inside Learning because it is part of the learning cycle.

The model should include:

- exercise;
- practice attempt;
- answer;
- feedback;
- retry;
- mistake pattern.

No independent practice service is initially required.

---

# 23. Revision Capability

Revision belongs inside Learning.

It may be driven by:

- learner request;
- educator assignment;
- learner-progress recommendation.

Revision should not become its own service unless future requirements justify separation.

---

# 24. Independent Learning Capability

Learning shall support learners who initiate their own learning.

Capabilities include:

- self-selected subject;
- learning goal;
- suggested resources;
- practice;
- revision;
- self-assessment.

No organisation is required.

---

# 25. Domain 7 — Assessment

## 25.1 Purpose

Responsible for formal or structured evaluation of demonstrated performance.

It answers:

> **What has the learner demonstrated through an assessment?**

---

## 25.2 Capabilities

Includes:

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
- results;
- assessment feedback.

---

# 26. Assessment Context

Assessments may occur within:

- self-learning;
- coaching;
- school;
- coaching centre;
- programme;
- future laboratory context.

The assessment domain remains the owner of formal assessment truth regardless of context.

---

# 27. Practice vs Assessment

The distinction is important.

```text id="dom13"
Practice
   ↓
Learning

Assessment
   ↓
Demonstration
```

A practice attempt should not automatically become a formal assessment.

---

# 28. Domain 8 — Learner Intelligence & Progress

## 28.1 Purpose

Interprets learning evidence and helps determine how the learner is progressing.

It answers:

> **What does the available evidence indicate about this learner's current learning state?**

---

## 28.2 Capabilities

Includes:

- learning evidence;
- concept progress;
- mastery indicators;
- learning gaps;
- contextual strengths;
- development areas;
- revision intelligence;
- recommendations;
- next learning action.

---

# 29. Evidence Sources

Evidence may come from:

```text id="dom14"
Library Interaction
Learning Activity
Practice
Assessment
Learner Explanation
Teacher Observation
Tutor Feedback
Revision
Virtual Laboratory
```

These become evidence inputs.

---

# 30. Evidence Does Not Equal Mastery

The platform must preserve:

```text id="dom15"
Activity
   ≠
Completion
   ≠
Evidence
   ≠
Mastery
```

Mastery is an interpretation based on multiple pieces of evidence.

---

# 31. Concept Progress Capability

Progress should be capable of being associated with:

- concept;
- learning outcome;
- learner;
- evidence;
- time.

Progress should evolve as evidence changes.

---

# 32. Learning Gap Capability

A learning gap represents a possible area requiring additional support.

It must be:

- evidence-based;
- revisable;
- contextual.

It should not become a permanent negative label.

---

# 33. Strength Capability

A demonstrated strength should similarly be:

- concept-specific;
- time-sensitive;
- evidence-based.

For example:

> Recent evidence indicates strong understanding of simultaneous equations.

This is preferable to:

> Strong mathematics learner.

---

# 34. Recommendation Capability

Recommendations may suggest:

- resource;
- practice;
- revision;
- prerequisite;
- assessment;
- experiment;
- educator intervention.

Recommendations remain derived information.

---

# 35. Domain 9 — AI Learning Assistance

## 35.1 Purpose

Provides intelligent assistance to support learning.

It answers:

> **How can AI help the learner understand and continue learning?**

---

## 35.2 Capabilities

Includes:

- explanation;
- simplification;
- examples;
- hints;
- guided reasoning;
- question generation;
- practice generation;
- learner explanation analysis;
- RAG;
- context assembly;
- recommendation assistance.

---

# 36. AI Ownership Boundary

AI does not own:

- curriculum;
- resources;
- assessments;
- learner identity;
- experiment truth;
- learner mastery.

AI uses controlled context from authoritative domains.

---

# 37. RAG Capability

RAG may use:

- approved library resources;
- curriculum information;
- activity context;
- experiment context;
- learner context.

The retrieval index is derived and not authoritative.

---

# 38. Domain 10 — Communication & Notification

## 38.1 Purpose

Responsible for delivering communications triggered by platform activity.

Capabilities include:

- in-app notifications;
- email where supported;
- reminders;
- activity alerts;
- feedback notifications.

---

# 39. Notification Ownership

The domain owns notification delivery state.

It does not own the underlying event.

For example:

```text id="dom16"
Assessment Submitted
       ↓
Notification
```

Assessment owns the submission.

Notification owns the delivery.

---

# 40. Domain 11 — Analytics & Reporting

## 40.1 Purpose

Provides derived analytical views.

Capabilities may include:

- learner activity analytics;
- resource analytics;
- organisation analytics;
- assessment trends;
- concept difficulty trends;
- laboratory usage analytics.

---

# 41. Analytics Ownership

Analytics owns:

- derived metrics;
- analytical projections;
- reports.

It does not own operational truth.

---

# 42. Domain 12 — Content Governance

## 42.1 Purpose

Provides governance rules for educational content.

Capabilities include:

- review;
- approval;
- publishing;
- archiving;
- versioning.

---

# 43. Governance Placement

Governance may initially live inside the domains that own the content.

For example:

```text id="dom17"
Library
 └── Resource Governance

Assessment
 └── Question Governance

Curriculum
 └── Curriculum Governance

Laboratory
 └── Experiment Governance
```

A separate governance service is not initially required.

The domain exists conceptually even if implemented through distributed modules.

---

# 44. Domain 13 — Subscription & Entitlement

## 44.1 Purpose

Responsible for determining which paid or restricted platform capabilities a customer may access.

It answers:

> **What capabilities is this individual or organisation entitled to use?**

---

## 44.2 Capabilities

Includes:

- plans;
- subscriptions;
- feature entitlements;
- organisation entitlements;
- individual entitlements;
- entitlement lifecycle;
- access state.

---

# 45. Subscription vs Authorisation

These concepts must remain separate.

```text id="dom18"
Permission:
May this user perform this operation?

Entitlement:
Has this customer purchased or been granted this capability?
```

Both may need to be true.

Example:

```text id="dom19"
Role permits LABORATORY:START
        +
Organisation has VIRTUAL_LAB entitlement
        ↓
Experiment access allowed
```

---

# 46. Customer Scope

Subscriptions may belong to:

- learner;
- parent/guardian;
- tutor;
- organisation.

Commercial ownership must not redefine educational data ownership.

---

# 47. Domain 14 — Audit

## 47.1 Purpose

Maintains important immutable or append-oriented records of significant platform actions.

Capabilities include:

- security audit;
- administrative audit;
- content governance audit;
- relationship-change audit;
- entitlement-change audit.

---

# 48. Future Domain 15 — Virtual Laboratory

## 48.1 Purpose

Provides interactive digital practical learning.

It answers:

> **How can the learner perform, observe, measure and reason about an experiment digitally?**

---

## 48.2 Capabilities

Includes:

- experiments;
- experiment versions;
- authoring;
- equipment;
- materials;
- variables;
- procedure;
- scientific model;
- simulation;
- sessions;
- attempts;
- observations;
- measurements;
- data;
- analysis;
- reflection;
- experiment evidence;
- governance.

---

# 49. Virtual Laboratory Ownership

The Virtual Laboratory owns:

- experiment definition;
- experiment version;
- scientific configuration;
- simulation state;
- experiment attempts;
- observations;
- measurements;
- laboratory-specific evidence.

---

# 50. Virtual Laboratory Does Not Own

It does not own:

- curriculum;
- overall learner mastery;
- authentication;
- official general assessment;
- library resources;
- AI.

---

# 51. Laboratory Integration

```text id="dom20"
Curriculum
     ↓
Laboratory
     ↓
Experiment Evidence
     ↓
Learner Progress
```

Additional relationships:

```text id="dom21"
Library ─────→ Laboratory
Learning ────→ Laboratory
Assessment ──→ Laboratory
AI ──────────→ Laboratory Context
```

---

# 52. Scientific Authority

Scientific outcomes shall be determined by:

```text id="dom22"
Scientific Model
       ↓
Simulation
       ↓
Result
```

not:

```text id="dom23"
AI
 ↓
Result
```

AI may explain scientific outcomes but must not invent them.

---

# 53. Domain Interaction Model

The complete business interaction can be represented as:

```text id="dom24"
                         Learner
                            │
             ┌──────────────┼──────────────┐
             │              │              │
      Organisation       Coaching      Independent
             │              │              │
             └──────────────┼──────────────┘
                            ▼
                       Learning Context
                            │
      ┌─────────────────────┼─────────────────────┐
      ▼                     ▼                     ▼
 Curriculum              Library              Learning
      │                     │                     │
      └─────────────────────┼─────────────────────┘
                            ▼
                         Practice
                            │
                  ┌─────────┴─────────┐
                  ▼                   ▼
             Assessment         Laboratory
                  │                   │
                  └─────────┬─────────┘
                            ▼
                     Learning Evidence
                            │
                            ▼
                    Learner Progress
                            │
                            ▼
                   Next Learning Action
```

AI supports the flow without owning its authoritative records.

---

# 54. Business Capability Layers

The platform can be considered in five capability layers.

## Layer 1 — Identity and Relationships

```text id="dom25"
Identity
Learner
Organisation
Membership
Tutor Relationship
Study Group
```

## Layer 2 — Knowledge and Resources

```text id="dom26"
Curriculum
Concepts
Library
Resources
```

## Layer 3 — Learning

```text id="dom27"
Activities
Practice
Revision
Guided Learning
Independent Learning
```

## Layer 4 — Demonstration and Evidence

```text id="dom28"
Assessment
Laboratory
Learner Explanation
Teacher/Tutor Observation
```

## Layer 5 — Intelligence

```text id="dom29"
Learner Progress
Recommendations
AI
Analytics
```

---

# 55. Core Ownership Matrix

| Business Concept | Authoritative Domain |
|---|---|
| User identity | Identity & Access |
| Learner profile | Learner |
| School | Educational Organisation |
| Coaching centre | Educational Organisation |
| Organisation membership | Educational Organisation |
| Tutor relationship | Educational Organisation / Relationship |
| Curriculum | Knowledge & Curriculum |
| Concept | Knowledge & Curriculum |
| Resource | Library |
| Book | Library |
| Bookmark | Library |
| Learning activity | Learning |
| Practice attempt | Learning |
| Revision activity | Learning |
| Assessment | Assessment |
| Submission | Assessment |
| Assessment result | Assessment |
| Learning evidence | Learner Progress |
| Progress interpretation | Learner Progress |
| AI explanation | AI |
| Notification | Notification |
| Analytical metric | Analytics |
| Subscription | Subscription & Entitlement |
| Feature entitlement | Subscription & Entitlement |
| Audit record | Audit |
| Experiment | Virtual Laboratory |
| Simulation state | Virtual Laboratory |
| Experiment attempt | Virtual Laboratory |

---

# 56. Learner Relationship Model

The learner may have several simultaneous relationships.

```text id="dom30"
Learner
│
├── School A membership
├── Mathematics Coach
├── Holiday Coaching Centre
├── Biology Study Group
└── Independent Physics Study
```

No one relationship owns the entire learner.

---

# 57. Relationship Scoping

A relationship may define:

- participant;
- organisation;
- role;
- subject scope;
- programme;
- permission scope;
- start date;
- end date;
- status.

This allows limited access.

Example:

```text id="dom31"
Mathematics Coach
      ↓
Can access:
Algebra learning evidence

Cannot access:
Unrelated Biology assessment
```

---

# 58. Contextual Data Sharing

Data visibility should follow:

```text id="dom32"
Authority
   +
Relationship
   +
Permission
   +
Context
   +
Entitlement where applicable
```

not merely role.

A `TEACHER` role by itself should not grant access to every learner.

---

# 59. Domain Events

Domains should publish meaningful business events.

Examples:

### Identity

- UserCreated
- UserActivated

### Learner

- LearnerProfileCreated

### Organisation

- OrganisationCreated
- LearnerMembershipCreated
- LearnerMembershipEnded
- CoachRelationshipCreated
- CoachRelationshipEnded

### Curriculum

- ConceptPublished
- CurriculumUpdated

### Library

- ResourcePublished
- ResourceAccessed
- ReadingProgressUpdated

### Learning

- LearningActivityCreated
- LearningActivityStarted
- PracticeCompleted
- RevisionCompleted

### Assessment

- AssessmentPublished
- SubmissionCompleted
- AssessmentMarked

### Learner Progress

- LearningEvidenceRecorded
- LearningGapIdentified
- ProgressUpdated

### Subscription

- SubscriptionActivated
- EntitlementGranted
- EntitlementRevoked

### Laboratory

- ExperimentPublished
- ExperimentStarted
- MeasurementRecorded
- ExperimentCompleted

---

# 60. Event Ownership

The domain that owns the business change publishes the event.

Example:

```text id="dom33"
Assessment
   ↓
AssessmentMarked
```

Learner Progress may consume it.

Learner Progress must not publish `AssessmentMarked` on behalf of Assessment.

---

# 61. Derived Information

Derived information includes:

- progress indicators;
- recommendations;
- analytics;
- AI interpretations;
- predicted difficulty.

Derived information must not silently replace authoritative records.

---

# 62. Cross-Domain References

Domains should reference external concepts using stable identifiers.

Example:

```text id="dom34"
PracticeAttempt
    concept_id
```

The Learning domain stores `concept_id`.

Curriculum owns the actual concept.

---

# 63. Local Projections

Domains may maintain local projections where cross-domain information is repeatedly required.

Example:

```text id="dom35"
Learning Service
   ↓ consumes
ConceptPublished
   ↓
Local Concept Projection
```

The projection remains non-authoritative.

---

# 64. No Cross-Domain Database Ownership

A domain should never directly modify another domain's records.

For example:

```text id="dom36"
Assessment
      X
      ↓
Learner Progress database
```

is prohibited.

Instead:

```text id="dom37"
AssessmentMarked
      ↓
Kafka
      ↓
Learner Progress
```

---

# 65. Content Governance Boundaries

Each authoritative content domain manages its own lifecycle.

Examples:

```text id="dom38"
Curriculum
Draft → Approved → Published
```

```text id="dom39"
Library
Draft → Reviewed → Published
```

```text id="dom40"
Laboratory
Draft → Scientific Validation → Educational Validation → Published
```

---

# 66. Learner-Centred Domain Invariants

The following business rules are fundamental.

1. A learner can exist without a school.
2. A learner can participate in multiple learning contexts.
3. Organisation membership does not transfer ownership of learner identity.
4. Educator access is relationship-scoped.
5. Entitlement is separate from permission.
6. Curriculum owns knowledge structure.
7. Library owns educational resources.
8. Learning owns learning activities and practice.
9. Assessment owns formal assessment truth.
10. Learner Progress interprets evidence.
11. AI provides assistance, not authoritative educational truth.
12. Analytics remains derived.
13. Virtual Laboratory owns experiment and simulation truth.
14. Scientific models determine simulation outcomes.
15. Commercial subscription status must not redefine educational data ownership.

---

# 67. Domain Boundaries and Microservices

The existence of a business domain does not automatically require a separate microservice.

For example:

```text id="dom41"
Educational Organisation Domain
├── School Module
├── Membership Module
├── Academic Structure Module
└── Coaching Relationship Module
```

could initially be implemented cohesively inside one service.

Likewise:

```text id="dom42"
Learning Domain
├── Activities
├── Sessions
├── Practice
├── Goals
└── Revision
```

should remain one service unless future evidence justifies splitting.

---

# 68. Candidate Technical Service Mapping

A likely initial mapping is:

```text id="dom43"
Identity & Access
        ↓
authentication-service

Learner Profile
        ↓
learner-service

Organisation Relationships
        ↓
organisation-service (later roadmap phase)

Curriculum
        ↓
knowledge-service / curriculum module

Library
        ↓
knowledge-service / library module

Learning
        ↓
learning-service

Assessment
        ↓
learning-service / assessment module

Learner Progress
        ↓
learner-progress-service

AI
        ↓
ai-service

Notification
        ↓
notification-service

Analytics
        ↓
analytics-service

Audit
        ↓
audit-service

Subscription & Entitlement
        ↓
initial module or dedicated service depending implementation

Virtual Laboratory
        ↓
laboratory-service
```

The exact technical service mapping is defined in the System Architecture and Detailed Service & Module Design documents.

---

# 69. School-Service Naming Decision

The existing architecture currently uses:

```text id="dom44"
school-service
```

The broader learner-centred domain creates a naming question.

Possible approaches include:

### Option A

Keep `school-service` and add separate learner/relationship capabilities elsewhere.

### Option B

Broaden `school-service` into an organisation-oriented service.

### Option C

Introduce a dedicated learner-domain boundary and keep school organisational capabilities separate.

The final technical choice should prioritise:

- clear ownership;
- minimal unnecessary services;
- learner independence;
- future coaching-centre support.

This document establishes the business model but does not force the service naming decision prematurely.

---

# 70. Recommended Business Boundary

At domain level, the recommended conceptual separation is:

```text id="dom45"
Identity
    │
    ↓
Learner
    │
    ├──────── Organisation Relationships
    ├──────── Coaching Relationships
    └──────── Learning Context
```

This ensures future technical design does not model the learner solely as a school enrolment.

---

# 71. Subscription Domain Boundary

Subscription should initially remain narrow.

It should own:

- subscription;
- plan;
- entitlement.

It should not own:

- user permissions;
- learner progress;
- resource licensing metadata;
- learning activity.

Other domains ask:

> Does the relevant customer have entitlement to this capability?

---

# 72. Example Entitlement Flow

```text id="dom46"
Learner
   ↓
Requests Virtual Laboratory
   ↓
Authentication confirms identity
   ↓
Authorisation confirms permission
   ↓
Entitlement confirms access
   ↓
Laboratory allows experiment
```

Each responsibility remains distinct.

---

# 73. Future Expansion

The domain architecture should support future expansion into:

- additional curriculum systems;
- lifelong learning;
- professional training;
- examination preparation;
- advanced practical simulations;
- physical laboratory integration;
- learning marketplaces;
- broader content providers;
- collaborative learning.

These extensions should build on the learner-centred model rather than introduce separate learner identities.

---

# 74. Domain Model Summary

```text id="dom47"
                       PLATFORM
                          │
                       LEARNER
                          │
      ┌───────────────────┼───────────────────┐
      │                   │                   │
Organisation         Coaching             Independent
Relationship         Relationship          Learning
      │                   │                   │
      └───────────────────┼───────────────────┘
                          ▼
                    Learning Context
                          │
       ┌──────────────────┼──────────────────┐
       ▼                  ▼                  ▼
   Curriculum          Library           Learning
       │                  │                  │
       └──────────────────┼──────────────────┘
                          ▼
                      Practice
                          │
          ┌───────────────┴───────────────┐
          ▼                               ▼
     Assessment                       Laboratory
          │                               │
          └───────────────┬───────────────┘
                          ▼
                  Learning Evidence
                          │
                          ▼
                  Learner Progress
                          │
                          ▼
                  Next Learning Action
```

Supporting the whole system:

```text id="dom48"
AI
Notifications
Analytics
Subscription / Entitlements
Content Governance
Audit
```

---

# 75. Final Domain Definition

The platform is not fundamentally a school-management system.

It is not simply a digital library.

It is not only an LMS.

It is not an AI tutor.

It is not only an assessment platform.

It is a **learner-centred education ecosystem** consisting of coordinated but independently owned domains.

The central relationship is:

> **The learner persists. Learning contexts change.**

A learner may move between:

- self-study;
- tutoring;
- coaching;
- school;
- study groups;
- practical experimentation;

while the platform maintains appropriate continuity of learning.

The final domain principle is therefore:

> **Identity establishes who the person is.  
> The Learner domain establishes who is learning.  
> Educational relationships establish who is supporting or organising that learning.  
> Curriculum establishes what can be learned.  
> Library provides knowledge resources.  
> Learning manages active learning and practice.  
> Assessment records demonstrated performance.  
> Virtual Laboratory provides practical experimentation.  
> Learner Progress interprets evidence.  
> AI assists understanding.  
> Subscription determines commercial feature access.  
> Analytics observes derived trends.  
> Audit preserves accountability.**

All of these domains support the learner without any single school, teacher, tutor, service or AI system becoming the owner of the learner's entire educational journey.
