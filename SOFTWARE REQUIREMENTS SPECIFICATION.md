

# SOFTWARE REQUIREMENTS SPECIFICATION (SRS)

## Learner-Centred Digital Education and Knowledge Platform

**Document Type:** Software Requirements Specification
**Product Domain:** Digital Education / Digital Library / Learning
**Status:** Foundational Product Definition
**Primary Users:** Learners, Teachers, School Administrators, Education Administrators, Content Managers
**AI Role:** Learning Assistance and Personalisation
**Current Scope:** Core Education Platform
**Future Extension:** Virtual Laboratory

---

# 1. Introduction

## 1.1 Purpose

This Software Requirements Specification defines the software capabilities and behaviours required for the Learner-Centred Digital Education and Knowledge Platform.

The platform is intended to provide an integrated digital environment where learners can:

* discover educational knowledge;
* access digital learning resources;
* read and study;
* ask questions;
* receive contextual explanations;
* practise concepts;
* complete assessments;
* receive feedback;
* identify learning gaps;
* revise;
* maintain personal learning records;
* demonstrate understanding;
* connect related concepts;
* receive personalised learning support.

The platform shall also provide teachers and authorised school personnel with tools for managing learning activities, monitoring progress and supporting learners.

---

# 2. Product Vision

The system shall provide a learner-centred environment built around the following learning cycle:

**Discover → Learn → Understand → Practise → Receive Feedback → Reflect → Revise → Demonstrate → Progress**

The system should not treat the digital library, learning activities, assessment and AI assistance as isolated features.

They should operate as connected parts of the learner's educational journey.

---

# 3. Scope

## 3.1 In Scope

The initial software scope includes:

1. Identity and access
2. School and academic structure
3. Learner management
4. Teacher management
5. Digital library
6. Digital reading
7. Educational resource discovery
8. Curriculum structure
9. Learning content organisation
10. Learning activities
11. Practice
12. Assessment
13. Feedback
14. Learner notebook
15. Learning progress
16. Learning evidence
17. Learning gaps
18. Revision
19. Personalisation
20. AI learning assistance
21. Knowledge connections
22. Past papers and question banks
23. Teacher dashboards
24. Peer learning
25. Notifications
26. Content governance
27. Educational analytics
28. Auditability

---

# 4. Out of Scope

The following are not part of the initial core implementation:

* Virtual Laboratory;
* physical laboratory equipment integration;
* immersive VR laboratories;
* advanced AR;
* replacement of classroom teaching;
* autonomous AI teaching without human oversight;
* fully automated high-stakes educational decisions.

The Virtual Laboratory remains a future extension.

---

# 5. User Roles

The platform shall support role-based access.

Initial roles may include:

### 5.1 Learner

Uses the platform primarily for learning.

### 5.2 Teacher

Creates, assigns, monitors and supports learning.

### 5.3 School Administrator

Manages school-level users and structures.

### 5.4 Content Manager

Manages educational resources and their lifecycle.

### 5.5 Education Administrator

Manages broader authorised educational structures and resources.

### 5.6 System Administrator

Manages technical and platform-level administration.

The exact permission model will be defined during detailed architecture and security design.

---

# 6. Identity and Access Requirements

## FR-001 — User Authentication

The system shall allow authorised users to authenticate securely.

## FR-002 — Role-Based Access

The system shall restrict functionality according to the user's authorised role.

## FR-003 — Learner Access

Learners shall be able to access the learning capabilities assigned or available to them.

## FR-004 — Teacher Access

Teachers shall be able to access authorised teaching and learner-support functionality.

## FR-005 — School Isolation

Where applicable, users and school data shall be appropriately isolated between schools.

---

# 7. School and Academic Structure

The system shall support the representation of educational organisational structures.

## FR-006 — School

The system shall maintain schools.

## FR-007 — Academic Year

The system shall support academic years.

## FR-008 — Classes

The system shall support classes.

## FR-009 — Streams

Where applicable, the system shall support streams within classes.

## FR-010 — Subjects

The system shall support subjects.

## FR-011 — Teacher Assignment

The system shall allow authorised users to associate teachers with relevant classes and subjects.

## FR-012 — Learner Enrolment

The system shall support learner enrolment into appropriate academic structures.

---

# 8. Learner Profile

## FR-013 — Learner Profile

The system shall maintain a learner profile.

The profile may include:

* academic context;
* learning history;
* goals;
* learning activity;
* demonstrated strengths;
* areas requiring support.

## FR-014 — Learning History

The system shall maintain an appropriate history of learner learning activities.

## FR-015 — Learning Evidence

The system shall maintain evidence generated through relevant learning activities.

---

# 9. Digital Library

The digital library is a core system capability.

## FR-016 — Resource Catalogue

The system shall maintain a catalogue of authorised educational resources.

Resources may include:

* books;
* textbooks;
* articles;
* teacher materials;
* notes;
* worksheets;
* diagrams;
* audio;
* video;
* past papers;
* other approved educational materials.

## FR-017 — Resource Metadata

Resources shall support relevant metadata including, where applicable:

* title;
* author;
* publisher;
* subject;
* class;
* topic;
* resource type;
* edition;
* publication information;
* access rights.

---

# 10. Resource Discovery

## FR-018 — Search

Users shall be able to search authorised educational resources.

## FR-019 — Filtering

Users shall be able to filter resources using relevant criteria.

Potential filters include:

* subject;
* class;
* topic;
* resource type;
* curriculum area;
* author;
* publisher.

## FR-020 — Curriculum Discovery

Users shall be able to discover resources through curriculum structures.

---

# 11. Curriculum Structure

The system shall support structured educational knowledge.

A curriculum hierarchy may be represented as:

**Class**

→ **Subject**

→ **Topic**

→ **Subtopic**

→ **Concept**

→ **Learning Outcome**

The system should not assume that every curriculum uses exactly the same hierarchy.

The model should therefore be sufficiently flexible to represent approved educational structures.

---

# 12. Resource-to-Curriculum Mapping

## FR-021 — Resource Mapping

Authorised users shall be able to associate resources with relevant curriculum areas.

## FR-022 — Concept Mapping

Where appropriate, resources shall be associated with concepts.

## FR-023 — Learning Objective Mapping

Resources and activities may be associated with learning objectives.

This enables the system to connect:

**Curriculum → Knowledge → Resources → Learning Activities → Assessment**

---

# 13. Digital Reader

## FR-024 — Resource Reading

Learners shall be able to open supported digital reading resources.

## FR-025 — Resume Reading

The system shall remember the learner's reading position where supported.

## FR-026 — Bookmarks

Learners shall be able to bookmark relevant locations.

## FR-027 — Highlights

Learners shall be able to highlight supported content.

## FR-028 — Personal Notes

Learners shall be able to attach personal notes to supported content.

## FR-029 — Search Within Resource

Learners shall be able to search within supported resources.

---

# 14. Reading and Learning Context

The system shall maintain appropriate context about what the learner is currently studying.

For example:

**Book**

→ **Chapter**

→ **Section**

→ **Paragraph**

→ **Concept**

This context should be available to learning assistance capabilities when appropriate.

---

# 15. Learning Activities

## FR-030 — Learning Activity

The system shall support structured learning activities.

Activities may include:

* reading;
* questions;
* exercises;
* discussions;
* explanations;
* practice;
* reflection;
* revision.

## FR-031 — Activity Assignment

Teachers shall be able to assign appropriate learning activities.

## FR-032 — Activity Completion

The system shall record completion or relevant learner interaction with activities.

---

# 16. Practice

## FR-033 — Practice Questions

The system shall provide practice questions associated with appropriate educational content.

## FR-034 — Topic Practice

Learners shall be able to practise specific topics or concepts.

## FR-035 — Difficulty

Questions may have difficulty classifications.

## FR-036 — Retry

Learners shall be able to retry appropriate activities.

---

# 17. Question Bank

## FR-037 — Question Repository

The system shall maintain an authorised question repository.

## FR-038 — Question Classification

Questions should support classification by:

* subject;
* topic;
* concept;
* learning objective;
* difficulty;
* question type.

## FR-039 — Question Search

Authorised users shall be able to search and retrieve relevant questions.

---

# 18. Past Papers

## FR-040 — Past Paper Repository

The system shall support authorised past examination papers.

## FR-041 — Question Extraction

Where legally and technically appropriate, questions may be associated with relevant topics or concepts.

## FR-042 — Targeted Practice

Learners should be able to practise questions associated with specific areas rather than always completing an entire paper.

---

# 19. Assessment

## FR-043 — Assessment Creation

Authorised teachers shall be able to create assessments.

## FR-044 — Assessment Assignment

Teachers shall be able to assign assessments to appropriate learners or groups.

## FR-045 — Assessment Submission

Learners shall be able to submit supported assessment responses.

## FR-046 — Assessment Results

The system shall record assessment results.

---

# 20. Feedback

## FR-047 — Feedback

The system shall provide feedback following applicable learning activities.

Feedback may include:

* correctness;
* explanation;
* hints;
* recommended resources;
* recommended practice.

## FR-048 — Teacher Feedback

Teachers shall be able to provide learner feedback where applicable.

---

# 21. Learner Notebook

## FR-049 — Personal Notebook

Each learner shall have a personal learning notebook.

## FR-050 — Notes

Learners shall be able to create personal notes.

## FR-051 — Saved Content

Learners shall be able to save relevant learning content.

## FR-052 — Highlight Integration

Where supported, highlights may be linked to notebook entries.

## FR-053 — AI Explanation Saving

Learners should be able to save useful AI explanations to their learning notebook, with appropriate indication that the explanation was AI-generated.

---

# 22. Learner Explanation

## FR-054 — Explain in Own Words

The system shall allow learners to submit their own explanations of concepts.

## FR-055 — Explanation Feedback

The system may analyse learner explanations and provide educational feedback.

The feedback should identify:

* correctly represented ideas;
* missing concepts;
* unclear reasoning;
* areas requiring further study.

---

# 23. Learning Progress

## FR-056 — Progress Tracking

The system shall track relevant learning progress.

Progress may include:

* resources accessed;
* topics studied;
* activities completed;
* questions attempted;
* assessments completed;
* concepts demonstrated.

## FR-057 — Progress View

Learners shall be able to view appropriate aspects of their progress.

## FR-058 — Teacher Progress View

Teachers shall be able to view authorised learner progress.

---

# 24. Learning Evidence

The system shall distinguish between different types of evidence.

For example:

**Viewed**

does not necessarily mean:

**Understood.**

The system should therefore record different evidence such as:

* accessed;
* read;
* attempted;
* answered;
* corrected;
* explained;
* demonstrated.

---

# 25. Learning Gaps

## FR-059 — Potential Gap Detection

The system shall identify potential learning gaps using available learning evidence.

## FR-060 — Gap Explanation

Where appropriate, the system should provide an explanation of why a particular area has been identified as requiring support.

## FR-061 — Recommended Support

The system should recommend appropriate next actions, such as:

* review prerequisite concept;
* read explanation;
* practise;
* ask teacher;
* complete targeted activity.

---

# 26. Revision

## FR-062 — Revision Recommendations

The system shall support targeted revision recommendations.

Recommendations may consider:

* previous performance;
* previous mistakes;
* time since learning;
* demonstrated understanding;
* learner goals.

## FR-063 — Revision Activity

Learners shall be able to launch revision activities from recommendations.

---

# 27. Personalised Learning

## FR-064 — Personalised Recommendations

The system shall provide appropriate learning recommendations based on available evidence.

## FR-065 — Adaptive Support

Where supported, the system should adapt:

* explanations;
* practice;
* revision;
* resource recommendations.

Personalisation must remain explainable and should not permanently label learners.

---

# 28. AI Learning Assistant

## FR-066 — AI Learning Assistance

The platform shall provide an AI learning assistant.

## FR-067 — Contextual Questions

The learner shall be able to ask questions about the current learning context.

## FR-068 — Explanation

The AI shall support concept explanations.

## FR-069 — Simplification

The AI shall support simplified explanations.

## FR-070 — Examples

The AI shall support examples.

## FR-071 — Hints

The AI should support hints rather than always revealing answers.

## FR-072 — Step-by-Step Guidance

The AI should support guided problem solving where appropriate.

## FR-073 — Question Generation

The AI may generate appropriate practice questions.

## FR-074 — Learner Testing

The AI may quiz the learner on material being studied.

---

# 29. AI Grounding

## FR-075 — Source-Grounded Responses

Where a learner asks about approved educational material, the AI should use relevant authorised sources where available.

## FR-076 — Source References

The system should provide source references where appropriate.

## FR-077 — Source Versus Explanation

The system should distinguish between:

**original source content**

and

**AI-generated explanation.**

---

# 30. AI Safety and Trust

## FR-078 — Uncertainty

Where appropriate, the AI should communicate uncertainty rather than presenting unsupported claims as facts.

## FR-079 — Educational Authority

The AI shall not override authoritative educational content without appropriate indication and justification.

## FR-080 — Teacher Authority

AI recommendations shall not automatically override teacher judgement.

---

# 31. Knowledge Connections

## FR-081 — Related Concepts

The system should identify relevant relationships between concepts.

## FR-082 — Prerequisites

Where curriculum information supports it, the system should identify prerequisite concepts.

## FR-083 — Related Learning

Learners should be able to discover related resources and concepts.

---

# 32. Teacher Platform

## FR-084 — Teacher Dashboard

Teachers shall have a dashboard appropriate to their role.

## FR-085 — Class Overview

Teachers shall be able to view relevant class learning information.

## FR-086 — Learner Overview

Teachers shall be able to inspect individual learner learning evidence within their authority.

## FR-087 — Topic Insights

Teachers should be able to identify topics or concepts where learners commonly struggle.

---

# 33. Teacher Intervention

## FR-088 — Identify Learners Requiring Support

Teachers shall be able to identify learners who may require additional support.

## FR-089 — Intervention

Teachers shall be able to provide appropriate interventions.

Interventions may include:

* assigning resources;
* assigning practice;
* providing feedback;
* recommending additional study;
* direct teacher support.

---

# 34. Peer Learning

## FR-090 — Peer Learning Groups

The system should support creation of appropriate learning groups.

## FR-091 — Peer Support

Learners may participate in structured peer learning.

## FR-092 — Concept-Based Matching

Where enabled, the system may identify potential peer-support relationships based on demonstrated knowledge.

The system must avoid permanent labels such as "weak learner" or "smart learner."

---

# 35. Curiosity and Exploration

## FR-093 — Exploration

Learners shall be able to explore related educational knowledge beyond assigned activities.

## FR-094 — Related Resources

The system should recommend related resources.

## FR-095 — Advanced Exploration

Where appropriate, learners should be able to explore more advanced material.

---

# 36. Notifications

## FR-096 — Learning Notifications

The system may notify learners about:

* assignments;
* revision;
* learning activities;
* teacher feedback;
* learning recommendations.

## FR-097 — Teacher Notifications

Teachers may receive relevant notifications about:

* assignments;
* submissions;
* learner support needs;
* relevant activity.

Notifications should not become excessive or distracting.

---

# 37. Content Management

## FR-098 — Content Creation

Authorised users shall be able to create appropriate educational content.

## FR-099 — Content Review

The system shall support content review.

## FR-100 — Content Approval

Appropriately authorised users shall be able to approve content.

## FR-101 — Content Publishing

Approved content shall be publishable.

## FR-102 — Content Versioning

The system shall maintain appropriate content versions.

## FR-103 — Content Archiving

Content that is no longer active shall be capable of being archived.

---

# 38. Content Lifecycle

Educational content should support a lifecycle such as:

**Draft**

→ **Under Review**

→ **Approved**

→ **Published**

→ **Updated**

→ **Archived**

The precise workflow may vary according to content type and authority.

---

# 39. Accessibility

## FR-104 — Multiple Formats

The platform shall support multiple resource formats where available.

## FR-105 — Audio

The platform should support audio learning resources and text-to-speech where appropriate.

## FR-106 — Visual Support

The platform should support diagrams, images and other visual educational materials.

## FR-107 — Responsive Access

The learner experience shall support appropriate screen sizes and devices.

---

# 40. Low-Connectivity Support

## FR-108 — Efficient Data Use

The platform shall minimise unnecessary data consumption.

## FR-109 — Resumable Access

Supported downloads or learning resources should be resumable.

## FR-110 — Offline Capabilities

Selected learning capabilities should support offline use where technically and legally feasible.

---

# 41. Analytics

The platform shall collect appropriate learning analytics.

Analytics may include:

* resource usage;
* learning activity;
* practice;
* assessment;
* progress;
* learning gaps;
* resource effectiveness.

Analytics should be used to improve learning rather than merely measure platform activity.

---

# 42. Reporting

## FR-111 — Learner Reports

The system should provide appropriate learner progress information.

## FR-112 — Teacher Reports

Teachers should receive relevant class and learner learning reports.

## FR-113 — School Reports

Authorised school administrators should receive appropriate aggregated information.

---

# 43. Privacy

The system shall protect learner and educational data.

Access to learner information shall be controlled according to user authority.

Sensitive learner information should not be exposed unnecessarily.

---

# 44. Auditability

Important system actions should be auditable.

Examples include:

* content approval;
* content publication;
* assessment changes;
* administrative actions;
* learner record changes.

---

# 45. Security Requirements

The platform shall provide:

* secure authentication;
* authorisation;
* protected communication;
* appropriate data protection;
* access control;
* auditability;
* secure session management.

Detailed security architecture shall be defined separately.

---

# 46. Performance Requirements

The platform should provide responsive interaction for common operations.

Performance targets shall later be defined according to:

* user type;
* operation;
* network conditions;
* device capability;
* expected load.

The system should avoid unnecessary processing during learner interaction.

---

# 47. Scalability Requirements

The system should be capable of supporting growth in:

* learners;
* schools;
* teachers;
* educational resources;
* questions;
* learning activities;
* assessments;
* AI interactions.

Scalability decisions will be addressed in the architecture document.

---

# 48. Reliability

The platform should preserve important learner information reliably.

Examples include:

* learning progress;
* notes;
* assessment submissions;
* bookmarks;
* reading position;
* learning evidence.

Failure of one non-critical capability should not unnecessarily destroy unrelated learner information.

---

# 49. Data Ownership Principles

Each major business capability should have a clearly defined authoritative owner for its data.

The system should avoid multiple components independently claiming authority over the same business record.

Detailed ownership will be defined during domain and architecture design.

---

# 50. Integration Principles

The platform will eventually contain multiple business capabilities.

The detailed architecture shall define how those capabilities communicate.

The current design principles are:

* avoid unnecessary coupling;
* maintain clear ownership;
* use asynchronous communication where appropriate;
* avoid using events as a replacement for authoritative data;
* avoid duplicating business truth unnecessarily.

The exact implementation mechanism belongs to the architecture stage.

---

# 51. Learning Journey Requirements

The complete learner journey should support:

### Stage 1 — Discover

Learner finds a subject, topic, resource or concept.

### Stage 2 — Learn

Learner accesses educational material.

### Stage 3 — Understand

Learner receives explanations and examples where necessary.

### Stage 4 — Practise

Learner attempts questions and activities.

### Stage 5 — Feedback

Learner receives feedback.

### Stage 6 — Reflect

Learner identifies what they understand or struggle with.

### Stage 7 — Revise

Learner revisits areas requiring reinforcement.

### Stage 8 — Demonstrate

Learner demonstrates understanding through appropriate activity.

### Stage 9 — Connect

Learner discovers relationships with other knowledge.

### Stage 10 — Progress

The platform recommends an appropriate next learning step.

---

# 52. Non-Functional Requirements

## NFR-001 — Usability

The platform shall be understandable to its intended users without requiring technical expertise.

## NFR-002 — Accessibility

The platform should support users with different learning and accessibility needs.

## NFR-003 — Responsiveness

Core interactions should provide appropriate response times under expected operating conditions.

## NFR-004 — Reliability

Important learning information should be preserved reliably.

## NFR-005 — Security

The system shall protect user accounts and educational information.

## NFR-006 — Privacy

Learner information shall only be accessible to appropriately authorised users.

## NFR-007 — Scalability

The architecture shall allow the platform to grow.

## NFR-008 — Maintainability

The software should be structured so that individual capabilities can evolve without unnecessary disruption.

## NFR-009 — Observability

Important system operations should be observable for operational and troubleshooting purposes.

## NFR-010 — Auditability

Important administrative and educational actions should be traceable.

## NFR-011 — Interoperability

The platform should be capable of integrating with appropriate educational systems and services where required.

## NFR-012 — Low-Bandwidth Operation

The system should perform reasonably under constrained network conditions.

---

# 53. AI-Specific Non-Functional Requirements

AI capabilities require additional controls.

## NFR-AI-001 — Grounding

AI educational responses should use trusted sources where grounding is required.

## NFR-AI-002 — Transparency

AI-generated content should be distinguishable from original educational content.

## NFR-AI-003 — Reliability

The platform should minimise unsupported educational claims.

## NFR-AI-004 — Context Awareness

AI assistance should use relevant learner context where authorised.

## NFR-AI-005 — Privacy

Learner information sent to AI components must be appropriately protected.

## NFR-AI-006 — Explainability

Where an AI recommendation materially affects the learner experience, the platform should provide an understandable reason where feasible.

---

# 54. Key Business Rules

### BRULE-001

Accessing educational content shall not automatically be treated as evidence of mastery.

### BRULE-002

Assessment performance shall be treated as one source of learning evidence rather than the entire learner profile.

### BRULE-003

AI-generated information shall not automatically be treated as authoritative educational content.

### BRULE-004

Authoritative educational content shall remain distinguishable from generated explanations.

### BRULE-005

Learners shall not be permanently classified as "weak" or "strong" based on limited evidence.

### BRULE-006

Teacher judgement shall remain important in educational intervention.

### BRULE-007

Learning recommendations shall be based on available evidence rather than arbitrary assumptions.

### BRULE-008

Educational resources shall only be made available according to their applicable access rights.

### BRULE-009

Learning evidence shall be associated with the appropriate learner and learning context.

### BRULE-010

The platform shall prioritise learning outcomes over raw platform engagement.

---

# 55. Requirements Traceability

The relationship between the documents is:

**Problem Statement**

> Defines the problem.

↓

**BRD**

> Defines what the educational/business environment needs.

↓

**SRS**

> Defines what the software must provide.

↓

**Domain & Business Capability Design**

> Defines how the business capabilities should be grouped.

↓

**System Architecture**

> Defines how the software will technically implement them.

↓

**Detailed Technical Design**

> Defines the internal implementation.

↓

**Development**

> Builds the system.

This separation is important because we should **not decide the microservices first and then try to force the educational problem into those services**.

---

# 56. Initial Capability Areas Identified

The SRS establishes the following major software capability areas:

1. **Identity & Access**
2. **School & Academic Structure**
3. **Learner Management**
4. **Teacher Management**
5. **Digital Library**
6. **Digital Reading**
7. **Curriculum**
8. **Educational Content**
9. **Learning Activities**
10. **Practice**
11. **Assessment**
12. **Question Bank**
13. **Past Papers**
14. **Learning Progress**
15. **Learning Evidence**
16. **Learning Gaps**
17. **Revision**
18. **Personal Learning Notebook**
19. **Personalisation**
20. **AI Learning Assistance**
21. **Knowledge Connections**
22. **Peer Learning**
23. **Notifications**
24. **Analytics**
25. **Content Governance**
26. **Audit**

**Important:** these are **capability areas, not yet microservices**.

We should deliberately avoid saying, for example, "every item above must become a service." The next domain-design stage will determine which capabilities naturally belong together.

---

# 57. Acceptance-Level Definition

At a high level, the platform should be considered functionally viable when a learner can complete the following journey:

> **Log in → find a subject → find a topic → open an educational resource → read/study → identify something they don't understand → request an explanation → practise the concept → receive feedback → record a personal note → demonstrate understanding → receive a revision recommendation → continue learning.**

At the same time, a teacher should be able to:

> **Log in → view their class → assign learning → monitor learner activity/evidence → identify difficult concepts → inspect individual learner progress → provide intervention or feedback.**

This represents the minimum expression of the platform's central idea.

---

# 58. Final Software Definition

> **The Learner-Centred Digital Education and Knowledge Platform shall provide an integrated software environment connecting educational resources, curriculum structures, digital reading, learning activities, practice, assessment, feedback, learner records, progress intelligence, revision, teacher support, peer learning and responsible AI assistance.**
>
> **The software shall be designed around the learner's complete learning journey rather than around isolated educational tools.**
>
> **The system shall distinguish access to information from demonstrated learning, use evidence to support personalised learning, maintain appropriate teacher involvement, and preserve a clear distinction between trusted educational content and AI-generated assistance.**
>
> **The architecture and implementation shall be defined in subsequent documents without allowing technical structure to dictate the underlying educational model.**

