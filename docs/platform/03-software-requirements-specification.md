# SOFTWARE REQUIREMENTS SPECIFICATION (SRS)

## Learner-Centred Digital Education and Knowledge Platform

**Document Type:** Software Requirements Specification  
**Product Domain:** Digital Education / Digital Library / Learning / Practical Learning  
**Status:** Foundational Product Definition  
**Primary Users:** Learners, Teachers, Tutors/Coaches, Organisation Administrators, Content Managers, Education Administrators, Parents/Guardians where authorised  
**AI Role:** Learning Assistance and Personalisation  
**Current Scope:** Core Education Platform  
**Future Integrated Extension:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Introduction

## 1.1 Purpose

This Software Requirements Specification defines the software capabilities and behaviours required for the Learner-Centred Digital Education and Knowledge Platform.

The platform is intended to provide an integrated digital environment where learners can:

- discover educational knowledge;
- access digital learning resources;
- read and study;
- ask questions;
- receive contextual explanations;
- practise concepts;
- complete assessments;
- receive feedback;
- identify learning gaps;
- revise;
- maintain personal learning records;
- demonstrate understanding;
- connect related concepts;
- receive personalised learning support;
- participate in tutoring or coaching;
- participate in school learning;
- study independently;
- participate in study groups;
- eventually perform virtual practical experiments.

The platform shall also provide authorised educators and organisations with tools for supporting learners while preserving learner-centred ownership and access boundaries.

---

# 2. Product Vision

The system shall provide a learner-centred environment built around the following learning cycle:

**Discover → Learn → Understand → Practise → Receive Feedback → Reflect → Demonstrate → Revise → Connect → Progress**

The system shall not treat the digital library, learning activities, assessment, coaching, AI assistance and future practical learning as isolated features.

They shall operate as connected parts of the learner's educational journey.

---

# 3. Core Architectural Requirement

The learner shall be modelled independently from school membership.

A learner may participate in:

- school-based learning;
- independent learning;
- private tutoring;
- holiday coaching;
- coaching-centre programmes;
- study groups;
- examination preparation;
- other authorised educational contexts.

School membership shall therefore be treated as one educational relationship rather than the definition of learner existence.

---

# 4. Scope

## 4.1 In Scope

The core platform scope includes:

1. Identity and access
2. Learner profile
3. Educational organisations
4. School and academic structure
5. Coaching/tutoring relationships
6. Study groups
7. Digital library
8. Digital reading
9. Educational resource discovery
10. Curriculum and knowledge structure
11. Learning content organisation
12. Learning activities
13. Independent learning
14. Practice
15. Assessment
16. Feedback
17. Learner notebook
18. Learning progress
19. Learning evidence
20. Learning gaps
21. Revision
22. Personalisation
23. AI learning assistance
24. Knowledge connections
25. Past papers and question banks
26. Teacher/tutor dashboards
27. Peer learning
28. Notifications
29. Content governance
30. Educational analytics
31. Auditability
32. Subscription and entitlement support

---

## 4.2 Future Integrated Scope

The target architecture shall support later integration of:

- Virtual Laboratory;
- scientific simulations;
- interactive experiments;
- physical laboratory integration;
- advanced 2D/3D simulation;
- future AR/VR learning experiences.

---

# 5. Out of Initial Implementation Scope

The following may be excluded from the first development phase while remaining represented in the target architecture:

- Virtual Laboratory implementation;
- physical laboratory hardware integration;
- immersive VR laboratories;
- advanced AR;
- highly advanced analytics;
- fully offline experimentation;
- autonomous AI teaching without human oversight;
- fully automated high-stakes educational decisions.

The platform shall be designed so these capabilities can be introduced without redesigning the core learner model.

---

# 6. User Roles

The platform shall support role-based access control.

Potential roles include:

## 6.1 Learner

Uses the platform primarily for learning.

---

## 6.2 Teacher

Supports learners within authorised educational or organisational relationships.

---

## 6.3 Tutor / Coach

Supports learners in authorised tutoring or coaching relationships.

---

## 6.4 Organisation Administrator

Manages users, structures and access within an authorised organisation.

Organisation types may include:

- school;
- coaching centre;
- academy;
- educational programme;
- other authorised learning organisation.

---

## 6.5 Content Manager

Manages educational resources and their lifecycle.

---

## 6.6 Education Administrator

Manages broader authorised educational structures and governance.

---

## 6.7 Parent / Guardian

Where policy and authorisation allow, may access selected learner-support capabilities.

---

## 6.8 System Administrator

Manages platform-level technical administration.

---

# 7. Identity and Access Requirements

## FR-001 — User Authentication

The system shall allow authorised users to authenticate securely.

---

## FR-002 — Role-Based Access

The system shall restrict functionality according to authorised roles and permissions.

---

## FR-003 — User Identity

The system shall maintain a stable platform identity for each user.

---

## FR-004 — Learner Identity Independence

A learner shall be able to exist without being enrolled in a school.

---

## FR-005 — Multiple Role Support

A user may hold multiple roles where permitted.

Example:

```text id="srs1"
User
├── Learner
└── Tutor
```

---

## FR-006 — Relationship-Based Access

Access to learner information shall consider not only role but also authorised relationships.

---

## FR-007 — Organisation Isolation

Where applicable, organisation-specific data shall be isolated between organisations.

---

# 8. Learner Profile Requirements

## FR-008 — Learner Profile

The system shall maintain a learner profile.

The profile may include:

- learning goals;
- learning history;
- educational level;
- active learning contexts;
- learning activity;
- demonstrated strengths;
- areas requiring support;
- preferences where appropriate.

---

## FR-009 — Learning History

The system shall maintain an appropriate history of learning activities.

---

## FR-010 — Learning Evidence

The system shall maintain evidence generated through relevant activities.

---

## FR-011 — Cross-Context Continuity

The learner's personal learning history shall not depend exclusively on one school or organisation.

---

## FR-012 — Context Separation

The system shall preserve appropriate access boundaries between unrelated learning contexts.

---

# 9. Educational Organisation Requirements

## FR-013 — Organisation

The system shall support educational organisations.

Potential organisation types include:

- school;
- coaching centre;
- academy;
- programme provider.

---

## FR-014 — Organisation Type

The system shall distinguish organisation types where this affects behaviour.

---

## FR-015 — Membership

The system shall support user membership in educational organisations.

---

## FR-016 — Membership Lifecycle

Membership may support:

- invited;
- pending;
- active;
- suspended;
- completed;
- terminated.

---

## FR-017 — Organisation Roles

Users may have organisation-scoped roles.

---

# 10. School and Academic Structure Requirements

Where the organisation is a school, the system shall support formal academic structures.

## FR-018 — Academic Year

The system shall support academic years.

---

## FR-019 — Class

The system shall support classes or educational levels where applicable.

---

## FR-020 — Stream

Where applicable, the system shall support streams.

---

## FR-021 — Subject Offering

The system shall support subjects offered by an organisation.

---

## FR-022 — Teacher Assignment

The system shall allow authorised users to associate teachers with relevant classes, programmes or subjects.

---

## FR-023 — Learner Enrolment

The system shall support learner enrolment into appropriate academic structures.

---

# 11. Coaching and Tutoring Requirements

## FR-024 — Coach Relationship

The system shall support a relationship between a learner and an authorised tutor or coach.

---

## FR-025 — Coaching Scope

A coaching relationship may be scoped by:

- subject;
- topic;
- programme;
- duration;
- learning goal.

---

## FR-026 — Coaching Permission

A tutor shall only access learner information permitted by the coaching relationship.

---

## FR-027 — Coach Assignment

Authorised tutors shall be able to assign learning activities.

---

## FR-028 — Tutor Feedback

Tutors shall be able to provide feedback within their authorised scope.

---

## FR-029 — Coaching History

The system may preserve coaching-related activity as part of learner learning history.

---

## FR-030 — Coaching Termination

When a coaching relationship ends, tutor access shall be revoked according to policy without deleting learner-owned learning history.

---

# 12. Independent Learning Requirements

## FR-031 — Independent Learning Access

A learner shall be able to study without belonging to an organisation.

---

## FR-032 — Self-Selected Learning Goal

Learners shall be able to select subjects, topics, concepts or goals they wish to study.

---

## FR-033 — Learning Guidance

The system should help learners identify appropriate resources and next learning steps.

---

## FR-034 — Independent Practice

Learners shall be able to undertake practice without teacher assignment.

---

## FR-035 — Self-Assessment

Learners shall be able to use appropriate self-assessment features.

---

# 13. Study Group Requirements

## FR-036 — Study Group

The system shall support study groups.

---

## FR-037 — Group Membership

Learners may join authorised study groups.

---

## FR-038 — Group Learning Activity

Study groups may participate in shared learning activities.

---

## FR-039 — Group Resource Sharing

Authorised resources may be shared within study groups.

---

## FR-040 — Group Privacy

Study group membership shall not automatically expose private learner information.

---

# 14. Digital Library Requirements

The digital library is a core platform capability.

## FR-041 — Resource Catalogue

The system shall maintain a catalogue of authorised educational resources.

Resources may include:

- books;
- textbooks;
- articles;
- teacher materials;
- tutor materials;
- notes;
- worksheets;
- diagrams;
- audio;
- video;
- past papers;
- experiment resources;
- other approved educational materials.

---

## FR-042 — Resource Metadata

Resources shall support relevant metadata including, where applicable:

- title;
- author;
- publisher;
- subject;
- level/class;
- topic;
- resource type;
- edition;
- publication information;
- access rights.

---

## FR-043 — Resource Ownership

The system shall maintain clear ownership and governance information for educational resources.

---

## FR-044 — Resource Access Control

Access may depend on:

- user role;
- organisation rights;
- subscription;
- entitlement;
- content licence;
- assignment.

---

# 15. Resource Discovery Requirements

## FR-045 — Search

Users shall be able to search authorised educational resources.

---

## FR-046 — Filtering

Users shall be able to filter resources using relevant criteria.

Potential filters include:

- subject;
- level;
- topic;
- concept;
- resource type;
- curriculum;
- author;
- publisher.

---

## FR-047 — Curriculum Discovery

Users shall be able to discover resources through curriculum structures.

---

## FR-048 — Concept-Based Discovery

Users should be able to discover resources associated with a specific concept.

---

# 16. Curriculum Structure Requirements

The system shall support structured educational knowledge.

A curriculum hierarchy may include:

**Level/Class**

→ **Subject**

→ **Topic**

→ **Subtopic**

→ **Concept**

→ **Learning Outcome**

The system shall not assume that every curriculum uses exactly the same hierarchy.

---

## FR-049 — Curriculum

The system shall support one or more curriculum frameworks where authorised.

---

## FR-050 — Subject

The system shall represent subjects.

---

## FR-051 — Topic

The system shall represent topics.

---

## FR-052 — Concept

The system shall represent concepts.

---

## FR-053 — Learning Outcome

The system shall represent learning outcomes.

---

## FR-054 — Concept Relationships

The system shall support relationships such as:

- prerequisite;
- related-to;
- applies-to;
- builds-on.

---

# 17. Resource-to-Curriculum Mapping

## FR-055 — Resource Mapping

Authorised users shall be able to associate resources with curriculum areas.

---

## FR-056 — Concept Mapping

Resources may be associated with concepts.

---

## FR-057 — Learning Outcome Mapping

Resources may be associated with learning outcomes.

This enables:

```text id="srs2"
Curriculum
   ↓
Knowledge
   ↓
Resources
   ↓
Learning
   ↓
Assessment
```

---

# 18. Digital Reader Requirements

## FR-058 — Open Resource

Learners shall be able to open authorised digital resources.

---

## FR-059 — Reading Position

The system shall maintain a learner's reading position where supported.

---

## FR-060 — Bookmark

Learners shall be able to create bookmarks.

---

## FR-061 — Highlight

Learners shall be able to highlight authorised content.

---

## FR-062 — Annotation

Learners shall be able to annotate resources.

---

## FR-063 — Search Within Resource

Where the resource format allows, learners shall be able to search within a resource.

---

## FR-064 — Reader Context

The reader shall expose appropriate context for related learning assistance.

---

# 19. Learner Notebook Requirements

## FR-065 — Personal Note

Learners shall be able to create personal learning notes.

---

## FR-066 — Note Organisation

Notes may be organised by:

- subject;
- topic;
- concept;
- resource;
- activity.

---

## FR-067 — Personal Reflection

Learners may record reflections.

---

## FR-068 — Learner Content Distinction

Learner-created notes shall remain distinguishable from authoritative educational content.

---

# 20. Learning Activity Requirements

## FR-069 — Learning Activity

The system shall support structured learning activities.

---

## FR-070 — Activity Type

Activity types may include:

- reading;
- practice;
- guided learning;
- assignment;
- revision;
- assessment;
- discussion;
- experiment.

---

## FR-071 — Activity Assignment

Activities may be created or assigned by:

- learner;
- teacher;
- tutor;
- organisation;
- platform learning logic.

---

## FR-072 — Activity Context

An activity may be associated with:

- learner;
- organisation;
- coach relationship;
- curriculum concept;
- resource;
- learning outcome.

---

## FR-073 — Activity Status

Activities shall support appropriate lifecycle states.

Potential states include:

- planned;
- active;
- completed;
- abandoned;
- overdue where relevant.

---

# 21. Learning Session Requirements

## FR-074 — Learning Session

The system should be able to represent a period of learning activity where useful.

---

## FR-075 — Session Context

A session may record:

- learner;
- activity;
- resource;
- concept;
- start time;
- end time;
- interaction evidence.

---

## FR-076 — Session Does Not Equal Learning

Session duration alone shall not be treated as proof of understanding.

---

# 22. Practice Requirements

## FR-077 — Practice Activity

The system shall support concept-related practice.

---

## FR-078 — Practice Attempt

Learners shall be able to attempt practice multiple times.

---

## FR-079 — Practice Feedback

The system shall provide relevant feedback.

---

## FR-080 — Practice History

The system shall maintain appropriate practice history.

---

## FR-081 — Misconception Evidence

Repeated incorrect patterns may contribute to possible misconception evidence.

---

# 23. Question Bank Requirements

## FR-082 — Question

The system shall support reusable questions.

---

## FR-083 — Question Type

Possible question types may include:

- multiple choice;
- short answer;
- long answer;
- numeric;
- structured;
- practical;
- other supported forms.

---

## FR-084 — Question Mapping

Questions may be associated with:

- subject;
- topic;
- concept;
- learning outcome;
- difficulty;
- assessment context.

---

# 24. Assessment Requirements

## FR-085 — Assessment

The system shall support assessments.

---

## FR-086 — Assessment Context

An assessment may be:

- self-assessment;
- tutor assessment;
- school assessment;
- coaching-centre assessment;
- formal institutional assessment.

---

## FR-087 — Submission

Learners shall be able to submit assessment responses.

---

## FR-088 — Marking

The system shall support appropriate automated and/or human marking.

---

## FR-089 — Rubrics

The system should support rubrics where required.

---

## FR-090 — Assessment Feedback

Learners shall receive feedback where assessment policy allows.

---

## FR-091 — Assessment Results

Assessment results shall remain authoritative within the Assessment domain.

---

# 25. Past Paper Requirements

## FR-092 — Past Papers

The platform shall support authorised past examination papers.

---

## FR-093 — Past Paper Metadata

Past papers may be classified by:

- examination body;
- year;
- subject;
- paper;
- curriculum;
- education level.

---

## FR-094 — Past Paper Practice

Learners may use authorised past papers for practice.

---

# 26. Learning Evidence Requirements

## FR-095 — Evidence Record

The system shall maintain learning evidence.

---

## FR-096 — Evidence Source

Evidence may originate from:

- practice;
- assessment;
- learner explanation;
- educator observation;
- tutor feedback;
- revision;
- reading interaction;
- future laboratory activity;
- reflection.

---

## FR-097 — Evidence Context

An evidence record shall preserve relevant context including:

- learner;
- concept;
- source type;
- source identifier;
- timestamp;
- learning context.

---

## FR-098 — Evidence Quality

The system may distinguish between different forms or strengths of evidence.

---

## FR-099 — Evidence Is Not Automatic Mastery

A single evidence item shall not automatically establish mastery.

---

# 27. Learner Progress Requirements

## FR-100 — Learner Progress

The system shall maintain an evolving interpretation of learner progress.

---

## FR-101 — Concept Progress

Progress should be representable at concept level where appropriate.

---

## FR-102 — Learning Gap

The system shall support identification of potential learning gaps.

---

## FR-103 — Demonstrated Strength

The system may identify concepts for which recent evidence indicates stronger understanding.

---

## FR-104 — Evidence-Based Interpretation

Progress interpretation shall use relevant learning evidence.

---

## FR-105 — No Permanent Labels

The system shall avoid permanent learner labels such as "smart" or "weak."

---

## FR-106 — Next Learning Action

The system should support recommendations for appropriate next actions.

---

# 28. Revision Requirements

## FR-107 — Revision

The system shall support learner revision.

---

## FR-108 — Revision Recommendation

Revision may be recommended based on:

- learning gaps;
- previous mistakes;
- time since practice;
- assessment evidence;
- learner goals.

---

## FR-109 — Independent Revision

Learners shall be able to initiate revision themselves.

---

## FR-110 — Assigned Revision

Educators may assign revision where authorised.

---

# 29. AI Learning Assistance Requirements

## FR-111 — AI Explanation

Learners shall be able to request explanations.

---

## FR-112 — Simplification

Learners shall be able to request simpler explanations.

---

## FR-113 — Example

Learners shall be able to request examples.

---

## FR-114 — Hint

Learners shall be able to request hints.

---

## FR-115 — Guided Learning

AI should support guided reasoning rather than always supplying final answers.

---

## FR-116 — Contextual AI

AI should receive appropriate context about:

- resource;
- concept;
- activity;
- learner request;
- permitted learning evidence.

---

## FR-117 — RAG

AI should use retrieval-augmented generation where approved educational sources are available.

---

## FR-118 — Grounding

AI responses should be grounded in authoritative or approved sources where practical.

---

## FR-119 — Source Reference

The platform should expose supporting source references where appropriate.

---

## FR-120 — AI Non-Authority

AI shall not become the authoritative owner of:

- curriculum;
- grades;
- assessment results;
- scientific outcomes;
- learner progress truth.

---

# 30. Learner Explanation Requirements

## FR-121 — Explain in Own Words

Learners should be able to explain concepts in their own words.

---

## FR-122 — Explanation Analysis

The platform may analyse learner explanations for indicators of understanding.

---

## FR-123 — Preserve Learner Response

The learner's original explanation shall remain preserved where recorded.

---

## FR-124 — AI Analysis as Evidence

AI-generated analysis may contribute to evidence but shall not automatically establish mastery.

---

# 31. Teacher and Tutor Requirements

## FR-125 — Learner Dashboard

Authorised educators should be able to view relevant learner information.

---

## FR-126 — Concept Difficulty View

Educators should be able to identify concepts where learners may require support.

---

## FR-127 — Activity Assignment

Educators shall be able to assign authorised activities.

---

## FR-128 — Feedback

Educators shall be able to provide feedback.

---

## FR-129 — Group Support

Educators may create or manage learning groups where authorised.

---

## FR-130 — Scope Enforcement

Teacher or tutor access shall remain limited to authorised relationships.

---

# 32. Peer Learning Requirements

## FR-131 — Peer Learning

The system should support peer learning activities.

---

## FR-132 — Peer Support Matching

The platform may identify potential peer-support opportunities based on concept-specific evidence.

---

## FR-133 — No Permanent Peer Labels

Peer support shall not permanently classify learners as strong or weak.

---

# 33. Personalisation Requirements

## FR-134 — Personalised Recommendations

The platform may provide recommendations based on learning evidence.

---

## FR-135 — Personalised Resources

The platform may recommend relevant learning resources.

---

## FR-136 — Personalised Practice

The platform may recommend practice.

---

## FR-137 — Personalised Revision

The platform may recommend revision.

---

## FR-138 — Recommendation Transparency

Where appropriate, recommendations should indicate the evidence or reason supporting them.

---

# 34. Notification Requirements

## FR-139 — Notification

The system shall support notifications.

---

## FR-140 — Notification Types

Notifications may include:

- learning assignments;
- coaching activity;
- educator feedback;
- assessment deadlines;
- revision reminders;
- study-group updates;
- future experiment assignments.

---

## FR-141 — Notification Preference

Users should be able to manage relevant notification preferences where appropriate.

---

# 35. Analytics Requirements

## FR-142 — Educational Analytics

The system shall support derived educational analytics.

---

## FR-143 — Organisation Analytics

Authorised organisations may access aggregated analytics relevant to their scope.

---

## FR-144 — Learner Analytics

Learners may view appropriate summaries of their own activity and progress.

---

## FR-145 — Analytics Non-Authority

Analytics shall not replace authoritative operational records.

---

# 36. Content Governance Requirements

## FR-146 — Content Lifecycle

Educational content shall support appropriate lifecycle states.

Possible states:

```text id="srs3"
DRAFT
REVIEW
APPROVED
PUBLISHED
ARCHIVED
```

---

## FR-147 — Content Approval

Only authorised users shall approve content requiring approval.

---

## FR-148 — Versioning

Content requiring historical traceability shall support versioning where appropriate.

---

## FR-149 — AI-Generated Content

AI-generated reusable educational content shall remain identifiable and shall undergo governance where it becomes authoritative content.

---

# 37. Subscription and Entitlement Requirements

## FR-150 — Subscription

The platform shall support subscriptions where commercial requirements require them.

---

## FR-151 — Customer Type

Subscriptions may belong to:

- learner;
- parent/guardian;
- tutor;
- educational organisation.

---

## FR-152 — Feature Entitlement

The system shall support feature entitlements.

Potential entitlements include:

```text id="srs4"
LIBRARY
AI_TUTOR
PRACTICE
ASSESSMENT
ADVANCED_PROGRESS
ANALYTICS
VIRTUAL_LAB
```

---

## FR-153 — Organisation Entitlement

Organisations may provide entitled features to authorised members.

---

## FR-154 — Individual Entitlement

Learners may hold individual entitlements independently of organisation membership.

---

## FR-155 — Entitlement Enforcement

Backend services shall enforce relevant feature access.

---

# 38. Audit Requirements

## FR-156 — Audit Recording

The system shall record important administrative and security-relevant actions.

---

## FR-157 — Audit Examples

Auditable actions may include:

- account changes;
- permission changes;
- organisation membership changes;
- tutor relationship changes;
- resource publication;
- assessment changes;
- content approval;
- entitlement changes.

---

# 39. Search Requirements

## FR-158 — Unified Discovery

The platform should allow discovery across relevant educational domains while respecting ownership boundaries.

---

## FR-159 — Search Access

Search results shall respect access permissions and entitlements.

---

# 40. Low-Connectivity Requirements

## NFR-001 — Bandwidth Efficiency

The system should minimise unnecessary bandwidth consumption.

---

## NFR-002 — Progressive Loading

Large resources should support efficient loading where practical.

---

## NFR-003 — Resumability

Appropriate downloads and operations should support recovery from interruption.

---

## NFR-004 — Offline Future Support

The architecture should support future offline capabilities without making offline mode mandatory in the first implementation phase.

---

# 41. Performance Requirements

## NFR-005 — API Responsiveness

Normal interactive APIs should provide acceptable response times under expected load.

Exact performance targets shall be established during capacity planning.

---

## NFR-006 — Search Performance

Search should remain responsive across authorised content collections.

---

## NFR-007 — AI Latency Isolation

Slow AI responses should not block unrelated platform operations.

---

# 42. Scalability Requirements

## NFR-008 — Independent Service Scaling

Major services should be capable of independent scaling where justified.

---

## NFR-009 — Avoid Premature Service Fragmentation

Capabilities shall not be separated into independent services merely for technical fashion.

---

## NFR-010 — Event Scalability

Kafka event handling should support increasing platform activity.

---

# 43. Security Requirements

## NFR-011 — Authentication Security

Authentication shall follow secure implementation practices.

---

## NFR-012 — Authorisation

Backend services shall enforce authorisation.

---

## NFR-013 — Data Access Isolation

Users shall only access data within authorised scope.

---

## NFR-014 — Sensitive Information

Sensitive information shall receive appropriate protection.

---

## NFR-015 — Relationship-Based Security

Relationships such as tutor-to-learner access shall be enforced server-side.

---

# 44. Privacy Requirements

## NFR-016 — Data Minimisation

The platform should collect only information required for legitimate platform functions.

---

## NFR-017 — Context Privacy

Learning performed in one context shall not automatically become available in another context.

---

## NFR-018 — Learner Information Protection

Learner data shall be protected according to applicable policy and legal requirements.

---

# 45. Reliability Requirements

## NFR-019 — Core Learning Availability

Failure of optional capabilities such as AI shall not make core learning functionality unavailable.

---

## NFR-020 — Data Integrity

Authoritative educational records shall maintain integrity.

---

## NFR-021 — Event Reliability

Event-based integration shall account for retries, duplicate events and idempotency.

---

# 46. Maintainability Requirements

## NFR-022 — Domain Boundaries

Code shall follow defined domain and service boundaries.

---

## NFR-023 — Modular Services

Capabilities that naturally belong together should remain cohesive modules.

---

## NFR-024 — No Cross-Service Database Access

A service shall not directly query another service's database schema.

---

# 47. Integration Requirements

## NFR-025 — Frontend Integration

External frontend access shall occur through the API Gateway.

---

## NFR-026 — Backend Integration

Backend services shall use Kafka for established service-to-service communication.

---

## NFR-027 — Stable Identifiers

Cross-service relationships shall use stable identifiers.

---

## NFR-028 — Event Versioning

Published integration events shall support versioning.

---

# 48. Database Requirements

The initial architecture shall use one PostgreSQL database with separate service-owned schemas.

Conceptually:

```text id="srs5"
education_platform_db
│
├── identity_schema
├── organisation_schema / school-related schema
├── knowledge_schema
├── learning_schema
├── learner_progress_schema
├── notification_schema
├── analytics_schema
└── audit_schema
```

The final organisation/relationship schema allocation shall be defined during the revised Data Architecture document.

---

# 49. Data Ownership Requirements

## NFR-029 — Single Authority

Every important business record shall have one authoritative owner.

---

## NFR-030 — No Cross-Service Foreign Keys

Database foreign keys shall not cross service ownership boundaries.

---

## NFR-031 — Local Projection

Services may maintain local projections of externally owned information where required.

---

# 50. Virtual Laboratory Future Requirements

The target architecture shall include a future Virtual Laboratory domain.

When implemented, the platform shall support:

## FR-LAB-001 — Experiment Catalogue

Learners shall be able to discover authorised experiments.

---

## FR-LAB-002 — Experiment Version

Experiments shall support versioning.

---

## FR-LAB-003 — Simulation

Learners shall be able to interact with scientifically governed simulations.

---

## FR-LAB-004 — Apparatus and Materials

Experiments may contain interactive apparatus, materials and variables.

---

## FR-LAB-005 — Observation

Learners shall be able to record observations.

---

## FR-LAB-006 — Measurement

Learners shall be able to record measurements.

---

## FR-LAB-007 — Analysis

Learners shall be able to analyse experimental results.

---

## FR-LAB-008 — Reflection

Learners shall be able to reflect on experiments.

---

## FR-LAB-009 — Laboratory Evidence

Experiment activity shall be capable of contributing learning evidence.

---

## FR-LAB-010 — Scientific Authority

Simulation results shall be produced by validated scientific models rather than generated by an AI language model.

---

# 51. Virtual Laboratory Integration Requirements

The Virtual Laboratory shall integrate with:

- Curriculum;
- Learning;
- Assessment;
- Learner Progress;
- AI;
- Analytics;
- Notification;
- Audit.

The Laboratory shall remain the authoritative owner of experiment and simulation state.

---

# 52. Learning Context Model

Every learning activity should be capable of being interpreted within an appropriate context.

Conceptually:

```text id="srs6"
Learning Context
│
├── Learner
├── Subject / Concept
├── Activity
├── Resource
├── Organisation Context (optional)
├── Coach Context (optional)
├── Study Group Context (optional)
└── Independent Context (optional)
```

No single optional context should be mandatory for all learning.

---

# 53. Core System Invariants

The following requirements are fundamental system invariants:

1. A learner may exist without belonging to a school.
2. Learner identity and organisation membership are different concepts.
3. A learner may participate in multiple learning contexts.
4. Organisation access shall be scoped.
5. Tutor/coach access shall be scoped.
6. Learner activity shall not automatically equal understanding.
7. Completion shall not automatically equal mastery.
8. Progress shall be evidence-based.
9. AI shall not own authoritative educational truth.
10. Scientific simulation shall not depend on AI-generated outcomes.
11. Every authoritative record shall have one owner.
12. Services shall not directly access other service schemas.
13. Backend service integration shall follow the platform's event-driven rules.
14. Commercial entitlements shall not redefine domain ownership.
15. The Virtual Laboratory shall remain visible in target architecture even before implementation.

---

# 54. Major User Journey — Independent Learner

```text id="srs7"
Create Account
    ↓
Create Learner Profile
    ↓
Select Learning Goal
    ↓
Discover Subject / Topic
    ↓
Access Resource
    ↓
Learn
    ↓
Ask for Assistance
    ↓
Practise
    ↓
Receive Feedback
    ↓
Assess Understanding
    ↓
Revise
    ↓
Progress
```

---

# 55. Major User Journey — School Learner

```text id="srs8"
Learner
   ↓
School Membership
   ↓
Class / Subject
   ↓
Teacher Activity
   ↓
Learning
   ↓
Practice / Assessment
   ↓
Evidence
   ↓
Progress
```

---

# 56. Major User Journey — Coaching

```text id="srs9"
Learner
   ↓
Authorised Coach Relationship
   ↓
Learning Goal
   ↓
Coach Assignment
   ↓
Learning / Practice
   ↓
Evidence
   ↓
Coach Feedback
   ↓
Revision / Next Activity
```

---

# 57. Major User Journey — Future Laboratory

```text id="srs10"
Discover Experiment
   ↓
Load Experiment Version
   ↓
Prepare
   ↓
Predict
   ↓
Interact
   ↓
Observe
   ↓
Measure
   ↓
Analyse
   ↓
Reflect
   ↓
Complete
   ↓
Evidence
   ↓
Progress
```

---

# 58. Acceptance Direction

The platform shall be considered aligned with this SRS when it can support the learner as a persistent participant independent of any one institution while allowing authorised schools, tutors, coaches and organisations to participate through controlled relationships.

The technical architecture shall preserve:

- domain ownership;
- modularity;
- event-driven integration;
- learner privacy;
- extensibility;
- future Laboratory integration.

---

# 59. Final System Definition

The system defined by this SRS is:

> **A learner-centred digital education platform that enables an individual to discover knowledge, access resources, learn, practise, receive contextual assistance, demonstrate understanding, revise and progressively build evidence of learning across independent, coaching, group and institutional contexts.**

The system must therefore be designed around:

```text id="srs11"
                      LEARNER
                         │
       ┌─────────────────┼─────────────────┐
       │                 │                 │
Independent Study    Coach/Tutor       Organisation
       │                 │                 │
       └─────────────────┼─────────────────┘
                         ↓
                       Learning
                         ↓
               Learning Evidence
                         ↓
                 Learner Progress
                         ↓
                Next Learning Action
```

The Digital Library remains foundational.

AI remains an assistance layer.

Educators remain important human participants.

Schools remain major institutional participants.

The Virtual Laboratory remains a planned integrated practical-learning domain.

The learner remains the centre of the system.