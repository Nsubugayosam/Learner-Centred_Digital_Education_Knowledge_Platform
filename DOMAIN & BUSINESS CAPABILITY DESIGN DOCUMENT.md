

# DOMAIN & BUSINESS CAPABILITY DESIGN DOCUMENT

## Learner-Centred Digital Education and Knowledge Platform

**Document Type:** Domain & Business Capability Design
**Product Domain:** Digital Education / Learning / Digital Library
**Status:** Foundational Domain Definition
**Purpose:** Define business domains, capability boundaries, ownership and relationships before technical architecture

---

# 1. Purpose

This document translates the requirements defined in the SRS into a coherent **business-domain model**.

Its purpose is to answer:

* What are the major business domains?
* Which capabilities naturally belong together?
* What business information does each domain own?
* Which capabilities should remain together?
* Which capabilities should be separated?
* What relationships exist between domains?
* Which areas are core and which are supporting?
* Which areas are candidates for independent services later?

This document intentionally does **not** prescribe the final microservice implementation.

A business domain may eventually become:

* one service;
* several modules within a service;
* or, where justified, multiple services.

The domain model comes first.

---

# 2. Domain Design Principles

The platform shall follow these principles.

## 2.1 Business Capability First

Capabilities should be grouped according to the business and educational responsibility they represent.

Technical convenience should not determine domain boundaries.

---

## 2.2 Clear Ownership

Every important business concept should have a clear authoritative owner.

For example:

> A learner's identity should have one authoritative owner.

Other domains may reference learner information but should not independently become the authority for identity.

---

## 2.3 Avoid Unnecessary Splitting

The platform should not create a separate service for every noun or feature.

For example:

> Reading Progress

does not automatically need to become its own microservice.

It may naturally belong with the digital library/reading domain.

---

## 2.4 Avoid Unnecessary Coupling

At the same time, unrelated responsibilities should not be forced into one domain simply because they happen to interact.

---

## 2.5 Domain Independence

Each domain should have a clear responsibility and should be able to evolve without unnecessary dependency on the internal implementation of another domain.

---

## 2.6 Business Truth Must Have an Owner

A domain that owns a business concept is responsible for maintaining its authoritative state.

Other domains may consume information about it but should not silently create competing versions of the truth.

---

# 3. High-Level Domain Model

The platform can initially be organised into the following major domains:

### Core Domains

1. **Identity & Access Domain**
2. **School & Academic Organisation Domain**
3. **Knowledge & Curriculum Domain**
4. **Library & Learning Resource Domain**
5. **Learning Domain**
6. **Assessment Domain**
7. **Learner Intelligence & Progress Domain**

### Supporting / Platform Domains

8. **AI Learning Assistance Domain**
9. **Communication & Notification Domain**
10. **Analytics & Reporting Domain**
11. **Content Governance Domain**
12. **Audit Domain**

### Future Domain

13. **Virtual Laboratory Domain**

The Virtual Laboratory remains outside the current core platform.

---

# 4. Domain 1 — Identity & Access

## 4.1 Purpose

Responsible for determining:

> **Who is the user and what are they authorised to do?**

---

## 4.2 Capabilities

Includes:

* user identity;
* authentication;
* roles;
* permissions;
* access control;
* account lifecycle;
* authentication credentials;
* sessions/security-related identity functions.

---

## 4.3 Authoritative Information

This domain owns:

* user identity;
* authentication state;
* roles;
* permissions;
* account status.

It does **not** own:

* learner academic performance;
* learning progress;
* assessment results;
* school curriculum.

---

# 5. Domain 2 — School & Academic Organisation

## 5.1 Purpose

Responsible for the organisational structure within which education takes place.

It answers:

> **Where and within what academic structure is this learner or teacher operating?**

---

## 5.2 Capabilities

Includes:

* schools;
* academic years;
* classes;
* streams;
* subjects offered;
* departments where applicable;
* teacher assignments;
* learner enrolment;
* school membership.

---

## 5.3 Authoritative Information

This domain owns organisational relationships such as:

> Learner X belongs to School A, Academic Year Y, Class Z.

It does not own:

> Learner X has mastered algebra.

That belongs to the learner-learning domain.

---

# 6. Domain 3 — Knowledge & Curriculum

## 6.1 Purpose

This domain defines the **educational knowledge structure**.

It answers:

> **What is being taught and how is knowledge organised?**

---

## 6.2 Capabilities

Includes:

* curriculum;
* subjects;
* topics;
* subtopics;
* concepts;
* learning outcomes;
* prerequisites;
* relationships between concepts.

---

## 6.3 Example

A curriculum structure might look like:

**Mathematics**

→ **Algebra**

→ **Linear Equations**

→ **Solving Equations**

→ **Learning Outcome**

The actual curriculum structure should remain flexible enough to accommodate different educational frameworks.

---

## 6.4 Authoritative Information

This domain owns:

* curriculum structures;
* concepts;
* learning outcomes;
* educational relationships.

It does not own the actual learner's mastery of those concepts.

---

# 7. Domain 4 — Library & Learning Resources

## 7.1 Purpose

This domain manages educational resources and learner interaction with those resources.

It answers:

> **What educational material is available and how does the learner access it?**

---

## 7.2 Capabilities

Includes:

* books;
* textbooks;
* authors;
* publishers;
* editions;
* digital resources;
* resource catalogue;
* resource metadata;
* access rights;
* digital reader;
* bookmarks;
* highlights;
* reading position;
* resource annotations;
* reading history.

---

## 7.3 Why Reader Belongs Here

The reader exists primarily to consume library resources.

Therefore:

**Book**

→ **Reader**

→ **Reading Position**

→ **Bookmark**

→ **Highlight**

naturally belong to the same business area.

There is no initial reason to create separate services for each.

---

# 8. Domain 5 — Learning

## 8.1 Purpose

This is one of the central domains of the platform.

It answers:

> **How does the learner actually learn and practise knowledge?**

---

## 8.2 Capabilities

Includes:

* learning activities;
* learning sessions;
* learning goals;
* learning plans;
* practice;
* exercises;
* guided learning;
* revision activities;
* learning pathways.

---

## 8.3 Learning Cycle

The domain should support:

**Learn**

→ **Practise**

→ **Receive Feedback**

→ **Retry**

→ **Progress**

---

## 8.4 Why Practice Belongs Here

Practice is part of the learner's learning process.

Therefore, initially:

> Practice should be a capability within the Learning domain rather than automatically becoming a separate service.

---

# 9. Domain 6 — Assessment

## 9.1 Purpose

Responsible for structured evaluation of learner performance.

It answers:

> **What has the learner demonstrated through an assessment or question?**

---

## 9.2 Capabilities

Includes:

* question bank;
* questions;
* assessments;
* quizzes;
* assignments;
* submissions;
* marking;
* grading;
* rubrics;
* assessment feedback;
* past papers.

---

## 9.3 Why Assessment Is Separate From Learning

Learning and assessment are closely related but have different responsibilities.

**Learning domain:**

> "What should the learner practise?"

**Assessment domain:**

> "What did the learner demonstrate through this assessment?"

Keeping the responsibilities distinct allows assessment to support:

* classroom assessments;
* assignments;
* examinations;
* independent practice;
* future assessment systems.

---

# 10. Domain 7 — Learner Intelligence & Progress

## 10.1 Purpose

This domain represents what the platform knows about the learner's learning journey.

It answers:

> **What evidence do we have about this learner's learning?**

---

## 10.2 Capabilities

Includes:

* learning history;
* learning evidence;
* concept progress;
* mastery indicators;
* strengths;
* developing areas;
* learning gaps;
* learner goals;
* learning recommendations;
* revision intelligence.

---

# 11. Why This Domain Is Important

The platform must avoid confusing:

> "The learner opened the textbook."

with:

> "The learner understands the concept."

Learner Intelligence therefore needs to combine evidence from multiple activities.

For example:

**Reading**

*

**Practice**

*

**Assessment**

*

**Learner Explanation**

*

**Revision**

can contribute to an evolving picture of learning.

---

# 12. Mastery Is Not a Simple Score

The platform should not initially define mastery as:

> `mastery = exam_score`

Instead, mastery should be treated as an evolving representation supported by multiple evidence sources.

For example:

**Concept: Fractions**

* Read: Yes
* Practised: 5 times
* Correct attempts: 4/5
* Explanation: Mostly correct
* Recent revision: Yes
* Teacher observation: Strong

This produces richer evidence than a single examination mark.

The exact mastery algorithm should be defined later.

---

# 13. Domain 8 — AI Learning Assistance

## 13.1 Purpose

Responsible for AI-powered educational assistance.

It answers:

> **How can intelligent systems help the learner understand and explore knowledge?**

---

## 13.2 Capabilities

Includes:

* contextual explanations;
* simplified explanations;
* examples;
* hints;
* guided problem solving;
* learner questioning;
* generated practice questions;
* concept connections;
* summarisation;
* personalised assistance;
* AI tutoring interactions.

---

# 14. AI Does Not Own Educational Truth

This is an important architectural principle.

The AI domain should **not become the authoritative owner of**:

* curriculum;
* books;
* learner identity;
* assessment records;
* learner mastery;
* school structure.

Instead:

**Business domains own authoritative data.**

**AI consumes appropriate information and provides assistance.**

---

# 15. AI and Knowledge Retrieval

The AI capability may use authorised educational resources to ground responses.

For example:

**Learner asks question**

↓

**AI determines context**

↓

**Relevant approved material retrieved**

↓

**AI generates explanation**

↓

**Learner sees explanation + appropriate source reference**

This makes AI a learning layer over the educational knowledge base rather than an uncontrolled replacement for it.

---

# 16. Domain 9 — Communication & Notification

## 16.1 Purpose

Responsible for delivering appropriate notifications and communication.

---

## 16.2 Capabilities

Includes:

* learning reminders;
* assignment notifications;
* teacher feedback notifications;
* revision reminders;
* system notifications;
* relevant alerts.

---

## 16.3 Why It Is Supporting

Notifications should not own learning decisions.

They simply deliver information generated by other domains.

---

# 17. Domain 10 — Analytics & Reporting

## 17.1 Purpose

Responsible for analysing platform and educational data for authorised reporting and insight.

---

## 17.2 Capabilities

Includes:

* learner reports;
* class reports;
* school reports;
* learning trends;
* resource usage;
* assessment analytics;
* concept difficulty analysis.

---

## 17.3 Important Boundary

Analytics should not become the authoritative source of business records.

For example:

> Assessment domain owns assessment results.

Analytics may analyse those results.

---

# 18. Domain 11 — Content Governance

## 18.1 Purpose

Responsible for managing the lifecycle and governance of educational content.

---

## 18.2 Capabilities

Includes:

* content submission;
* review;
* approval;
* publishing;
* versioning;
* withdrawal;
* archival;
* content validation.

---

## 18.3 Content Lifecycle

A typical lifecycle may be:

**Draft**

→ **Review**

→ **Approved**

→ **Published**

→ **Updated**

→ **Archived**

---

# 19. Domain 12 — Audit

## 19.1 Purpose

Responsible for maintaining an auditable record of important system actions.

Examples:

* administrative changes;
* permission changes;
* content approval;
* assessment changes;
* significant learner record changes.

Audit should remain separate from normal business ownership.

---

# 20. Cross-Domain Relationship

The major relationship can be represented as:

```text
Identity & Access
        │
        ▼
School & Academic Organisation
        │
        ▼
Knowledge & Curriculum
        │
        ├──────────────► Library & Resources
        │                       │
        │                       ▼
        │                Reading / Resources
        │
        ▼
      Learning
        │
        ├──────────────► Assessment
        │
        ▼
Learner Intelligence & Progress
        ▲
        │
        ├──────── Learning evidence
        ├──────── Practice evidence
        ├──────── Assessment evidence
        └──────── Learner explanations

AI Learning Assistance
        │
        ├──── Knowledge & Curriculum
        ├──── Library & Resources
        ├──── Learning
        └──── Learner context

Communication
        ▲
        │
   Other domains

Analytics
        ▲
        │
   Business domains

Audit
        ▲
        │
   Important system actions
```

---

# 21. Core Domain Relationships

## 21.1 Identity → School

Identity determines **who the user is**.

School domain determines **where the user belongs educationally**.

---

## 21.2 School → Curriculum

A school operates within an educational structure involving subjects and curriculum.

---

## 21.3 Curriculum → Library

Curriculum concepts can be linked to relevant educational resources.

---

## 21.4 Curriculum → Learning

Learning activities can be associated with curriculum concepts and learning outcomes.

---

## 21.5 Curriculum → Assessment

Assessment questions can be associated with concepts and learning objectives.

---

## 21.6 Library → Learning

A learner can use library resources as part of a learning activity.

---

## 21.7 Learning → Assessment

Practice and learning activities may lead into assessment.

---

## 21.8 Assessment → Learner Intelligence

Assessment results contribute evidence about the learner.

---

## 21.9 Learning → Learner Intelligence

Learning activity provides additional evidence.

---

## 21.10 Library → Learner Intelligence

Reading activity may provide evidence of engagement, but should not automatically be treated as mastery.

---

## 21.11 AI → Multiple Domains

AI requires contextual information from multiple domains.

However, it should not become the owner of those domains' data.

---

# 22. The Most Important Business Relationship

The most important relationship in the platform is:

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

This is the core educational loop.

---

# 23. Resource Versus Knowledge

An important distinction must be maintained.

A **resource** is not the same thing as a **concept**.

For example:

### Knowledge

> Photosynthesis

### Resources

* Biology textbook Chapter 5
* teacher notes
* diagram
* video
* practice questions
* article

The same concept may therefore be represented across many resources.

This is why **Knowledge/Curriculum** and **Library/Resources** should be separate business responsibilities.

---

# 24. Learning Versus Assessment

Another important distinction:

### Learning

> The learner is practising how to solve quadratic equations.

### Assessment

> The learner completed an assessment containing quadratic-equation questions.

The assessment may generate evidence for the learner's progress, but it should not own the entire learning process.

---

# 25. Learner Intelligence as a Cross-Capability Consumer

Learner Intelligence should consume evidence from:

* Library;
* Learning;
* Assessment;
* potentially teacher observations;
* learner explanations;
* revision activities.

It then builds an evolving representation of learning.

It should not modify the original authoritative records owned by those domains.

---

# 26. AI as an Intelligence Layer

AI should sit across the platform rather than becoming the platform itself.

Conceptually:

```text
             AI LEARNING ASSISTANCE
                     │
       ┌─────────────┼─────────────┐
       ▼             ▼             ▼
   Knowledge      Resources      Learning
       │             │             │
       └─────────────┼─────────────┘
                     ▼
              Learner Context
                     │
                     ▼
              AI Assistance
```

The AI can use information from the domains to provide a better experience.

But the domains remain authoritative.

---

# 27. Capability Grouping

The initial business capability grouping is therefore:

| Domain                         | Major Capabilities                                               |
| ------------------------------ | ---------------------------------------------------------------- |
| Identity & Access              | Users, authentication, roles, permissions                        |
| School & Academic Organisation | Schools, classes, streams, enrolment, academic years             |
| Knowledge & Curriculum         | Subjects, topics, concepts, learning outcomes                    |
| Library & Resources            | Books, resources, reader, bookmarks, highlights, reading         |
| Learning                       | Activities, practice, goals, learning paths, revision activities |
| Assessment                     | Questions, assessments, submissions, marking, past papers        |
| Learner Intelligence           | Progress, evidence, gaps, mastery, recommendations               |
| AI Assistance                  | Explanations, hints, tutoring, RAG, personalised assistance      |
| Communication                  | Notifications and reminders                                      |
| Analytics                      | Reporting and aggregated insight                                 |
| Content Governance             | Review, approval, publication, versioning                        |
| Audit                          | Important system activity records                                |

---

# 28. Candidate Service Boundaries

Only now can we begin identifying **candidate technical services**.

A preliminary candidate model could be:

```text
Infrastructure
├── API Gateway
├── Discovery Service
└── Authentication Service

Core Business
├── School Service
├── Curriculum / Knowledge Service
├── Library Service
├── Learning Service
├── Assessment Service
└── Learner Profile / Progress Service

Supporting
├── AI Service
├── Notification Service
├── Analytics Service
└── Audit Service
```

But these are **candidates**, not final decisions.

For example, we still need to determine whether:

* curriculum and educational content belong together;
* learner profile and progress belong together;
* learning and revision belong together;
* library and reader should remain one service;
* analytics needs to be an independent service initially;
* content governance belongs inside the owning content domain.

That decision belongs to the architecture/design stage.

---

# 29. What Should NOT Become Its Own Service Automatically

The following should initially be treated as capabilities rather than independent services:

* bookmarks;
* highlights;
* notes;
* reading progress;
* practice;
* revision;
* question search;
* learning gaps;
* mastery;
* recommendations.

For example:

> **Bookmark Service**

would probably be unnecessary.

Instead:

```text
Library
 ├── Resources
 ├── Reader
 ├── Bookmarks
 ├── Highlights
 └── Reading Progress
```

Likewise:

```text
Learning
 ├── Learning Activities
 ├── Practice
 ├── Goals
 └── Revision
```

This reduces unnecessary distributed-system complexity.

---

# 30. Domain Ownership Model

A simplified ownership model is:

| Business Information      | Authoritative Domain |
| ------------------------- | -------------------- |
| User identity             | Identity             |
| Roles / permissions       | Identity             |
| School                    | School               |
| Class                     | School               |
| Enrolment                 | School               |
| Subject structure         | Curriculum           |
| Topic                     | Curriculum           |
| Concept                   | Curriculum           |
| Learning outcome          | Curriculum           |
| Book                      | Library              |
| Digital resource          | Library              |
| Bookmark                  | Library              |
| Reading progress          | Library              |
| Learning activity         | Learning             |
| Practice activity         | Learning             |
| Assessment                | Assessment           |
| Question                  | Assessment           |
| Submission                | Assessment           |
| Assessment result         | Assessment           |
| Learner learning evidence | Learner Intelligence |
| Learner progress          | Learner Intelligence |
| Learning gap              | Learner Intelligence |
| AI interaction            | AI                   |
| Notification              | Communication        |
| Aggregated report         | Analytics            |
| Content approval          | Content Governance   |
| Audit event               | Audit                |

---

# 31. Important Principle About Learner Data

There will be information about a learner in several domains.

For example:

**Identity**

knows:

> This is Learner A.

**School**

knows:

> Learner A belongs to Class X.

**Assessment**

knows:

> Learner A scored Y on Assessment Z.

**Library**

knows:

> Learner A read Resource R.

**Learner Intelligence**

knows:

> These activities provide evidence about Learner A's learning.

This is not duplication of the same business truth.

Each domain owns information according to its responsibility.

---

# 32. Domain Events

The eventual architecture may use domain events to communicate meaningful changes.

Examples could include:

* `LearnerEnrolled`
* `ResourceAccessed`
* `LearningActivityCompleted`
* `PracticeAttempted`
* `AssessmentSubmitted`
* `AssessmentCompleted`
* `LearnerExplanationSubmitted`
* `LearningEvidenceRecorded`
* `ContentPublished`
* `RevisionRecommended`

These are examples only.

The final event model should be designed after domain ownership and workflows are fully defined.

---

# 33. What Events Should Not Do

Events should not become a replacement for querying authoritative data.

For example, if the system needs the authoritative details of a learner's current school enrolment, it should not depend on reconstructing that information from a long chain of historical events.

Events communicate meaningful changes.

The owning domain remains responsible for its authoritative state.

---

# 34. Core Versus Supporting Domains

## Core

The educational value of the platform primarily comes from:

1. Knowledge & Curriculum
2. Library & Resources
3. Learning
4. Assessment
5. Learner Intelligence

## Supporting

These enhance the core:

6. Identity & Access
7. School Organisation
8. AI
9. Communication
10. Analytics
11. Content Governance
12. Audit

This distinction is useful when deciding implementation priorities.

---

# 35. Recommended Initial Implementation Priority

A sensible dependency order is:

### Foundation

1. Identity & Access
2. School & Academic Organisation

### Educational Foundation

3. Knowledge & Curriculum
4. Library & Resources

### Learning

5. Learning
6. Assessment

### Intelligence

7. Learner Intelligence & Progress

### Enhancement

8. AI Learning Assistance
9. Notifications
10. Analytics
11. Peer Learning

This allows the platform to establish authoritative educational data before building advanced intelligence on top of it.

---

# 36. Domain Dependency Principle

The dependency direction should generally follow the business flow:

```text
Identity
   ↓
School
   ↓
Curriculum
   ↓
Resources
   ↓
Learning
   ↓
Assessment
   ↓
Learner Intelligence
   ↓
Personalisation / Recommendations
```

AI can interact across these domains without becoming their owner.

Supporting capabilities such as notifications and analytics consume appropriate information from the core domains.

---

# 37. Future Virtual Laboratory

The future Virtual Laboratory would eventually become another practical-learning capability.

Conceptually:

```text
Core Education Platform
          │
          ├── Library
          ├── Learning
          ├── Assessment
          └── Learner Intelligence
                    │
                    │
             Future Extension
                    ▼
           Virtual Laboratory
```

It should not influence the boundaries of the initial platform prematurely.

---

# 38. Domain Design Conclusion

The platform should therefore be understood as a **connected educational ecosystem**, not a collection of unrelated applications.

Its central structure is:

> **Identity establishes who the learner is.**

> **School establishes the learner's educational context.**

> **Curriculum establishes what knowledge exists and how it is organised.**

> **Library provides access to educational resources.**

> **Learning provides the process through which knowledge is developed.**

> **Assessment provides structured evidence of demonstrated performance.**

> **Learner Intelligence brings learning evidence together to understand progress and support the next step.**

> **AI provides intelligent assistance across the learning journey.**

> **Supporting domains provide communication, analytics, governance and audit.**

---

# 39. Final Domain Definition

> **The Learner-Centred Digital Education Platform shall be organised around a set of clearly defined educational and supporting business domains. Each domain shall have a distinct responsibility and authoritative ownership of the business information within that responsibility.**
>
> **The core educational domains shall represent knowledge and curriculum, educational resources, learning, assessment, and learner progress/intelligence. Supporting domains shall provide identity, school organisation, AI assistance, communication, analytics, governance and audit capabilities.**
>
> **Capabilities shall not automatically become independent technical services. They shall first be grouped according to business responsibility, cohesion and ownership. Technical service boundaries shall subsequently be determined from these business domains while avoiding unnecessary fragmentation and distributed-system complexity.**

---

