# FRONTEND & USER EXPERIENCE ARCHITECTURE

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Frontend & User Experience Architecture  
**Version:** 1.0  
**Status:** Architecture Baseline  
**Primary Frontend Technology:** Next.js  
**Primary Interaction Model:** Learner-centred, responsive web platform  
**Primary API Entry:** API Gateway  
**Future Integrated Domain:** Virtual Laboratory  
**Design Principle:** The user experiences one coherent education platform, not a collection of backend services.

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines the frontend architecture and user-experience model for the Learner-Centred Digital Education and Knowledge Platform.

It establishes:

- frontend architectural structure;
- application routing;
- user experience principles;
- learner navigation;
- educator navigation;
- organisation administration;
- coaching workflows;
- library and digital reader experience;
- learning workflows;
- assessment experience;
- learner progress experience;
- AI interaction patterns;
- subscription and entitlement-aware interfaces;
- responsive design;
- accessibility;
- low-bandwidth behaviour;
- client-side state management;
- API integration;
- error handling;
- real-time interaction;
- frontend security;
- frontend observability;
- future offline capabilities;
- future Virtual Laboratory user experience.

The central principle is:

> **The frontend should present one continuous learning journey even though the backend is composed of multiple independently owned domains.**

---

# 2. Frontend Vision

The platform should not feel like:

```text
Library App
+
Assessment App
+
AI Chat App
+
School App
+
Lab App
```

It should feel like:

```text
One Learning Environment
```

where the learner can move naturally through:

```text
Discover
   ↓
Learn
   ↓
Understand
   ↓
Practise
   ↓
Receive Feedback
   ↓
Demonstrate
   ↓
Revise
   ↓
Progress
   ↓
Continue Learning
```

---

# 3. Learner-Centred UX Principle

The frontend must not assume:

```text
Learner → School → Learning
```

Instead:

```text
                    Learner
                       │
      ┌────────────────┼────────────────┐
      │                │                │
 Independent       Coaching         Organisation
 Learning          / Tutoring          Learning
      │                │                │
      └────────────────┼────────────────┘
                       ▼
                 Learning Journey
```

A learner should be able to use the platform even when they do not belong to any school or organisation.

---

# 4. Frontend Technology

Primary framework:

```text
Next.js
```

The frontend should use modern React architecture while preserving maintainability and predictable data flow.

Potential supporting technologies may include:

- TypeScript;
- React;
- server components where appropriate;
- client components where interaction requires them;
- modern CSS strategy;
- component library/design system;
- form validation;
- API client abstraction;
- automated testing.

Exact supporting libraries may evolve.

---

# 5. Frontend Architectural Goals

The frontend should be:

- learner-centred;
- responsive;
- accessible;
- modular;
- maintainable;
- domain-aware;
- low-bandwidth conscious;
- secure;
- resilient;
- entitlement-aware;
- role-aware;
- context-aware;
- ready for future offline support;
- ready for future Laboratory integration.

---

# 6. Frontend Layer Model

Conceptually:

```text
Presentation
     ↓
Feature Modules
     ↓
Application State / Hooks
     ↓
API Client Layer
     ↓
API Gateway
```

The frontend must not embed backend service-discovery logic.

---

# 7. High-Level Frontend Structure

A possible project structure:

```text
src/
│
├── app/
│
├── features/
│   ├── auth/
│   ├── learner/
│   ├── organisations/
│   ├── coaching/
│   ├── curriculum/
│   ├── library/
│   ├── reader/
│   ├── learning/
│   ├── practice/
│   ├── revision/
│   ├── assessments/
│   ├── progress/
│   ├── groups/
│   ├── ai/
│   ├── subscriptions/
│   ├── notifications/
│   ├── analytics/
│   └── laboratory/
│
├── components/
│   ├── ui/
│   ├── layout/
│   └── shared/
│
├── lib/
│   ├── api/
│   ├── auth/
│   ├── permissions/
│   ├── entitlements/
│   ├── validation/
│   └── utilities/
│
├── hooks/
├── types/
└── styles/
```

This is conceptual rather than mandatory.

---

# 8. Feature-Oriented Frontend

The frontend should be organised around features rather than backend database tables.

Preferred:

```text
features/library
features/learning
features/progress
```

Avoid:

```text
components/resource_table
components/assessment_result_entity
components/database_record_editor
```

The frontend should model user tasks.

---

# 9. Frontend Domain Boundaries

Frontend feature boundaries should roughly align with business capabilities.

However, the UI may combine several backend domains into one screen.

Example:

```text
Learner Dashboard
   ↓
Learning
Progress
Library
Assessment
Recommendations
```

This is acceptable because UI composition is different from backend data ownership.

---

# 10. User Types

Primary frontend experiences include:

1. Learner
2. Teacher
3. Tutor / Coach
4. Organisation Administrator
5. Parent / Guardian where authorised
6. Content Manager
7. Education Administrator
8. Platform Administrator

The same account may hold multiple roles.

---

# 11. Role Switching

Where a user has multiple roles, the frontend may support context switching.

Example:

```text
User
├── Learner
└── Tutor
```

Potential UI:

```text
Current Mode:
Learner ▼
```

Options:

```text
Learner
Tutor
```

Role switching affects presentation.

It must not replace backend authorisation.

---

# 12. Context Switching

A learner may belong to multiple contexts.

Example:

```text
Personal Learning
School A
Holiday Coaching Programme
Mathematics Coach
```

The frontend may provide a context switcher when context matters.

However, personal learning should remain available without selecting an organisation.

---

# 13. Context Switcher Principle

Avoid forcing:

```text
Select school before continuing
```

Instead:

```text
Current Context:
Personal Learning ▼
```

Possible alternatives:

```text
School A
Holiday Programme
Coach: Mathematics
```

---

# 14. Context Should Not Fragment the Product

Switching context should not create separate learner identities.

For example:

```text
Same Learner
   ↓
School Context
```

and:

```text
Same Learner
   ↓
Personal Context
```

should share the same underlying platform identity where appropriate.

---

# 15. Learner Main Navigation

A possible learner navigation model:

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
Laboratory
```

`Laboratory` appears only when:

- implemented;
- permitted;
- entitled.

---

# 16. Learner Home

The learner home should answer:

> **What should I do next?**

Rather than functioning as a generic dashboard of statistics.

Potential sections:

```text
Continue Learning
Recommended Next Step
Revision Due
Recent Progress
Assignments
Current Goals
Saved Resources
```

---

# 17. Home Prioritisation

Home content should prioritise:

1. urgent assigned work;
2. unfinished learning;
3. revision recommendations;
4. learner goals;
5. recent resources;
6. discovery opportunities.

Avoid overwhelming the learner with too many metrics.

---

# 18. First-Time Learner Experience

An independent learner may begin with:

```text
Create Account
   ↓
Create Learner Profile
   ↓
Choose Learning Goal
   ↓
Choose Subject
   ↓
Discover Resources
   ↓
Begin Learning
```

A school is not required.

---

# 19. Organisation-Onboarded Learner

A learner joining through a school may begin with:

```text
Invitation / Enrolment
   ↓
Authentication
   ↓
Learner Profile
   ↓
Organisation Membership
   ↓
Assigned Subjects / Activities
```

The learner should still retain access to personal learning.

---

# 20. Curriculum Discovery Experience

Learners should be able to browse knowledge through structures such as:

```text
Subject
  ↓
Topic
  ↓
Concept
```

Example:

```text
Mathematics
  ↓
Algebra
  ↓
Linear Equations
```

The exact hierarchy should reflect curriculum configuration.

---

# 21. Concept Page

A Concept page may combine:

```text
Concept Title
Overview
Learning Outcomes
Resources
Practice
Assessments
Related Concepts
Prerequisites
Progress
Ask AI
```

This creates a knowledge-centred experience.

---

# 22. Concept Page Principle

The learner should not need to navigate to five unrelated apps to study one concept.

The Concept page acts as a unified educational hub.

---

# 23. Library Experience

Library navigation may support:

```text
Search
Browse Subjects
Browse Topics
Recommended
Recently Read
Saved
New Resources
```

---

# 24. Library Search

Search should support:

- keyword;
- subject;
- topic;
- concept;
- resource type;
- education level;
- curriculum;
- author.

Results must respect access rights and entitlements.

---

# 25. Resource Card

A resource card may show:

- title;
- type;
- subject;
- relevant concepts;
- author/publisher;
- access status;
- progress;
- saved state.

Avoid overcrowding cards with unnecessary metadata.

---

# 26. Digital Reader Experience

The digital reader is a central learning surface.

It should support:

```text
Resource Content
Navigation
Reading Position
Bookmarks
Highlights
Annotations
Notes
Ask AI
Related Concepts
```

---

# 27. Reader Layout

Potential desktop layout:

```text
┌─────────────┬───────────────────────────┬──────────────┐
│ Contents    │                           │ Learning     │
│             │        Book/Page          │ Tools        │
│ Chapters    │                           │              │
│ Sections    │                           │ Notes        │
│             │                           │ AI           │
└─────────────┴───────────────────────────┴──────────────┘
```

On mobile, sidebars should collapse.

---

# 28. Reader Learning Tools

Available tools may include:

```text
Highlight
Bookmark
Add Note
Explain Selection
Simplify
Ask Question
Find Related Concept
Practice This Concept
```

---

# 29. Selection-Based AI

A learner may select text and request:

```text
Explain this
Simplify this
Give an example
What does this word mean?
```

The selected text and resource context may be passed securely to AI.

---

# 30. Reader Progress

The UI may show:

```text
Chapter progress
Resource progress
Last position
```

but must not label reading completion as mastery.

---

# 31. Personal Notes Experience

Learner notes may be organised by:

- subject;
- concept;
- resource;
- learning activity.

Potential sections:

```text
My Notes
Highlights
Saved AI Explanations
Reflections
```

---

# 32. Note Privacy

Notes should be private by default.

Future sharing controls may include:

```text
Private
Share with Teacher
Share with Coach
Share with Group
```

---

# 33. Learning Experience

The `Learn` section should focus on active learning.

Potential categories:

```text
My Goals
My Learning Plans
Current Activities
Assigned Learning
Guided Learning
Independent Learning
Revision
```

---

# 34. Learning Activity Screen

A learning activity page may contain:

```text
Learning Goal
Concept
Instructions
Resource
Practice
Progress
Feedback
AI Assistance
```

depending on activity type.

---

# 35. Independent Learning Experience

Learner flow:

```text
Choose subject
   ↓
Choose concept
   ↓
Set goal
   ↓
Study resource
   ↓
Practise
   ↓
Review feedback
   ↓
Check progress
```

No school context is required.

---

# 36. Teacher-Assigned Learning

Assigned activities should clearly show:

```text
Assigned by
Due date
Organisation / Class
Subject
Instructions
Status
```

without replacing learner-controlled learning.

---

# 37. Coach-Assigned Learning

Coaching activities may show:

```text
Coach
Subject
Learning Goal
Activity
Feedback
```

Only the relevant coaching context should be displayed.

---

# 38. Practice Experience

Practice should support:

```text
Question
Learner Response
Check / Submit
Feedback
Try Again
Hint
Explanation
Next Question
```

depending on practice policy.

---

# 39. Practice vs Assessment UX

Practice should feel exploratory.

Assessment should feel controlled.

Practice may allow:

- hints;
- retries;
- instant feedback.

Formal assessment may restrict:

- hints;
- retries;
- AI;
- answer visibility.

The UI must communicate these differences.

---

# 40. Practice Feedback

Feedback should focus on learning.

Good:

> The sign changes because you subtracted 4 from both sides.

Avoid only:

```text
Incorrect
```

where useful feedback can be provided.

---

# 41. Hint Escalation

The interface may allow:

```text
Hint 1
  ↓
Try Again
  ↓
Hint 2
  ↓
Try Again
  ↓
Full Explanation
```

This supports learner agency.

---

# 42. Revision Experience

The Revision section may answer:

> **What should I revisit?**

Potential categories:

```text
Due for Revision
Recent Mistakes
Prerequisite Gaps
Teacher Assigned
Coach Assigned
My Revision List
```

---

# 43. Revision Card

May show:

- concept;
- reason;
- last activity;
- suggested action.

Example:

```text
Linear Equations

Why revise:
Recent practice showed difficulty with negative coefficients.

Suggested:
5-minute guided practice
```

---

# 44. Assessment Experience

Assessment UI should clearly communicate:

- title;
- type;
- instructions;
- time constraints;
- allowed attempts;
- AI policy;
- due date;
- submission status.

---

# 45. Assessment Start Screen

Before beginning:

```text
Assessment
Duration
Number of questions
Attempts allowed
AI assistance policy
Submission rules
```

Learner explicitly starts when appropriate.

---

# 46. Assessment Navigation

For multi-question assessments:

```text
Question 1
Question 2
Question 3
...
```

may support:

- answered;
- unanswered;
- flagged;
- current.

---

# 47. Assessment Autosave

Where appropriate, responses should autosave to reduce data loss.

The interface should indicate status:

```text
Saving...
Saved
Connection lost
```

---

# 48. Assessment Submission

Submission should use explicit confirmation when appropriate.

Example:

```text
You have 2 unanswered questions.
Submit anyway?
```

---

# 49. Assessment Results

Where policy permits, results may show:

```text
Score
Feedback
Concept Breakdown
Correct / Incorrect Areas
Recommended Revision
```

Assessment is authoritative for result.

Progress is authoritative for broader progress interpretation.

---

# 50. Learner Progress Experience

The Progress experience should answer:

> **What am I understanding, where do I need support, and what should I do next?**

It should not become a ranking system.

---

# 51. Progress Overview

Potential sections:

```text
Current Subjects
Recent Evidence
Concept Progress
Areas to Revisit
Demonstrated Strengths
Recommendations
Learning History
```

---

# 52. Concept Progress

A concept may display:

```text
Not Started
Exploring
Developing
Strong Evidence
Needs Review
```

Final terminology should be validated with educators.

Avoid permanent categories.

---

# 53. Evidence View

Learners may be able to see why a progress interpretation exists.

Example:

```text
Linear Equations

Evidence:
✓ Practice 8/10
✓ Assessment 75%
✓ Revision completed
○ Explanation showed one misconception
```

This improves transparency.

---

# 54. No Permanent Learner Labels

Never display:

```text
Weak Student
Smart Student
Poor Performer
```

as persistent learner identity.

Use contextual language.

---

# 55. Recommendation UX

Recommendations should explain:

```text
What
Why
Suggested Action
```

Example:

```text
Revise Fractions

Why:
Recent ratio questions show difficulty converting fractions.

Suggested Action:
Complete the 10-minute fractions refresher.
```

---

# 56. AI Assistant Experience

AI should be embedded within learning rather than exist only as a generic chat page.

Possible entry points:

```text
Reader
Concept Page
Practice
Revision
Learning Activity
Laboratory
```

---

# 57. Dedicated AI Assistant

A dedicated AI area may still exist for broader questions.

Possible UI:

```text
Ask about:
Current subject
Current book
Current concept
My learning
```

---

# 58. AI Assistance Modes

The UI may present explicit actions:

```text
Explain
Simplify
Give Example
Give Hint
Quiz Me
Check My Explanation
Help Me Find My Mistake
```

This is preferable to requiring learners to formulate perfect prompts.

---

# 59. AI Source Visibility

Grounded answers should show sources where useful.

Example:

```text
Sources
• Biology Textbook — Chapter 4
• Curriculum Concept — Osmosis
```

---

# 60. AI Grounding State

Where source support is insufficient, UI should not pretend certainty.

Possible message:

```text
I couldn't find enough approved material to give a well-grounded answer.
```

---

# 61. AI Failure UX

If AI is unavailable:

```text
AI assistance is temporarily unavailable.
You can continue reading, practising or revising.
```

Core learning must remain usable.

---

# 62. AI Conversation Privacy

The learner should not assume every AI conversation is automatically visible to teachers.

UI privacy information should reflect actual platform policy.

---

# 63. Study Group Experience

Study Group pages may include:

```text
Group Name
Members
Current Topic
Shared Resources
Group Activities
Discussion / Collaboration
```

Private learner progress must not be exposed automatically.

---

# 64. Peer Support Experience

Where peer support is used, the UI should avoid labels such as:

```text
Strong Learners
Weak Learners
```

Use contextual descriptions.

Example:

```text
Learners available to discuss:
Linear Equations
```

---

# 65. Teacher Experience

Teacher navigation may include:

```text
Home
Classes / Groups
Learning
Assessments
Learner Progress
Resources
Notifications
Analytics
```

---

# 66. Teacher Home

Potential priorities:

```text
Activities needing attention
Upcoming assessments
Learners needing support
Recent submissions
Recent progress changes
```

---

# 67. Teacher Class View

Possible structure:

```text
Class
├── Learners
├── Subjects
├── Activities
├── Assessments
├── Progress
└── Groups
```

The teacher sees only authorised learners.

---

# 68. Teacher Learner View

An authorised teacher may see:

```text
Learner
Subject Context
Recent Activities
Assessment Results
Concept Progress
Learning Gaps
Teacher Feedback
Recommended Interventions
```

The teacher should not automatically see unrelated personal learning.

---

# 69. Teacher Intervention UX

The system may support actions such as:

```text
Assign Resource
Assign Practice
Create Revision Activity
Provide Feedback
Create Study Group
```

---

# 70. Tutor / Coach Experience

Tutor navigation may include:

```text
My Learners
Subjects
Assigned Learning
Practice
Feedback
Progress
Schedule / Programme
```

---

# 71. Coach Learner View

The coach should see only scoped information.

Example:

```text
Learner: A
Scope: Mathematics
```

UI should not display unrelated subjects merely because data exists.

---

# 72. Coaching Relationship Status

The UI should clearly show:

```text
Active
Ends 20 Dec 2026
Subject: Mathematics
```

When relationship ends, access-related UI should disappear promptly.

---

# 73. Organisation Administrator Experience

Navigation may include:

```text
Organisation
Members
Academic Structure
Programmes
Educators
Learners
Subscriptions
Reports
Settings
```

---

# 74. School Administration

School-specific areas may include:

```text
Academic Years
Classes
Streams
Subject Offerings
Teacher Assignments
Learner Enrolments
```

These appear only for relevant organisation types.

---

# 75. Coaching Centre Administration

May include:

```text
Programmes
Cohorts
Tutors
Learners
Subject Offerings
```

No need to force school structures such as streams if they do not apply.

---

# 76. Parent / Guardian Experience

Where supported:

```text
Learners
Progress Summary
Assignments
Notifications
Subscriptions
```

Access must follow authorised guardian relationships.

---

# 77. Parent Privacy Boundary

The UI should not expose data the guardian is not authorised to see.

For example, private learner notes or AI conversations may remain hidden.

---

# 78. Content Manager Experience

Content management may include:

```text
Resources
Drafts
Review
Published
Archived
Curriculum Mapping
```

Potential resource workflow:

```text
Draft
 ↓
Review
 ↓
Approved
 ↓
Published
```

---

# 79. Assessment Authoring Experience

Authorised users may create:

```text
Questions
Question Banks
Assessments
Rubrics
Past Papers
```

Publishing actions should be clearly distinguished from editing.

---

# 80. Content Governance UX

The UI should communicate status clearly.

Example:

```text
Draft
Under Review
Approved
Published
Archived
```

Actions depend on permissions.

---

# 81. Subscription Experience

Subscription UI may include:

```text
Current Plan
Enabled Features
Usage Limits
Renewal Status
Upgrade Options
```

Exact pricing and packaging are outside this document.

---

# 82. Entitlement-Aware Navigation

A capability may have several UI states.

Example Virtual Laboratory:

```text
Implemented + entitled
→ Full access

Implemented + not entitled
→ Explain access option

Not implemented
→ Hidden or marked future, depending product strategy
```

---

# 83. Do Not Rely on Hidden Navigation for Security

Even if UI hides:

```text
Laboratory
```

backend entitlement and permission checks remain required.

---

# 84. Responsive Design

The platform must support:

- desktop;
- laptop;
- tablet;
- mobile.

This is especially important because many learners may primarily access the platform through phones.

---

# 85. Mobile-First Considerations

Key learner workflows should work effectively on smaller screens:

- search;
- reading;
- practice;
- AI assistance;
- revision;
- progress;
- assessment where appropriate.

---

# 86. Desktop Enhancement

Desktop may provide richer layouts such as:

```text
Reader + Notes + AI
```

simultaneously.

Mobile may sequence these tools instead.

---

# 87. Low-Bandwidth UX

The interface should minimise unnecessary network usage.

Strategies include:

- compressed assets;
- lazy loading;
- pagination;
- progressive image loading;
- avoiding excessive background requests;
- caching stable metadata.

---

# 88. Network Status

Where useful, the UI may indicate:

```text
Online
Slow connection
Offline
Reconnecting
```

particularly during:

- assessments;
- long learning activities;
- future simulations.

---

# 89. Resumability

Important workflows should recover from interrupted connectivity where practical.

Examples:

- return to reading position;
- restore draft assessment response;
- resume activity;
- resume experiment attempt where architecture permits.

---

# 90. Future Offline Experience

The target architecture may later support:

```text
Download for offline reading
Offline practice
Queued notes
Offline learning package
Offline experiment package
```

followed by synchronisation.

This is not required initially.

---

# 91. Accessibility

The frontend should target recognised web accessibility practices.

Important areas include:

- keyboard navigation;
- semantic HTML;
- screen-reader support;
- visible focus;
- text alternatives;
- colour contrast;
- scalable text;
- understandable labels.

---

# 92. Accessibility and Reader

Reader functionality should support:

- font-size adjustment;
- line spacing;
- readable widths;
- keyboard navigation;
- text alternatives where available.

---

# 93. Accessibility and AI

AI may help provide:

- simpler language;
- alternate explanations;
- text descriptions.

AI accessibility support should complement rather than replace accessible UI design.

---

# 94. Language Architecture

The frontend should be designed to support localisation.

Avoid hardcoding all user-facing strings throughout components.

Conceptually:

```text
translation keys
   ↓
language resources
```

---

# 95. Multilingual Learning

Interface language and educational content language may differ.

Example:

```text
Interface: Luganda
Textbook: English
AI Explanation: Luganda
```

where supported.

---

# 96. Design System

A shared design system should provide consistent components.

Potential components:

```text
Button
Input
Select
Card
Modal
Tabs
Table
Badge
Progress Indicator
Alert
Toast
Drawer
Navigation
Skeleton
Empty State
```

---

# 97. Educational Components

The platform may also define:

```text
ResourceCard
ConceptCard
PracticeQuestion
EvidenceCard
ProgressIndicator
LearningActivityCard
AssessmentStatus
AIMessage
ExperimentCard
```

---

# 98. Design Tokens

Shared tokens may include:

- spacing;
- typography;
- radius;
- responsive breakpoints;
- elevation.

Exact visual styling is a product-design concern.

---

# 99. Avoid Feature-Specific Visual Chaos

Library, Practice, Assessment and Laboratory should feel like parts of the same platform.

A shared design system helps preserve continuity.

---

# 100. Loading States

Every network-dependent page should have appropriate loading behaviour.

Use:

```text
Skeleton
Progress Indicator
Local optimistic state where safe
```

Avoid blank screens.

---

# 101. Empty States

Empty states should explain the next action.

Bad:

```text
No data.
```

Better:

```text
You have no learning goals yet.
Create your first goal to start building a learning plan.
```

---

# 102. Error States

Errors should be:

- clear;
- actionable;
- non-technical where possible.

Example:

```text
We couldn't save your response.
Your answer is still on this device. Try again.
```

---

# 103. Permission Error

Example:

```text
You don't have access to this learner in the selected learning context.
```

Avoid exposing internal authorisation details.

---

# 104. Entitlement Error

Example:

```text
Virtual Laboratory isn't included in your current access.
```

The UI may provide appropriate product information where configured.

---

# 105. API Client Layer

The frontend should use a central API abstraction.

Conceptually:

```text
api/
├── authClient
├── learnerClient
├── organisationClient
├── curriculumClient
├── libraryClient
├── learningClient
├── assessmentClient
├── progressClient
├── aiClient
└── laboratoryClient
```

These communicate only through the API Gateway.

---

# 106. Avoid Direct Fetch Scattering

Avoid placing raw API URL construction throughout UI components.

Preferred:

```text
Component
   ↓
Feature Hook
   ↓
API Client
```

This improves consistency.

---

# 107. API Types

Frontend API types should reflect contracts.

Where practical, OpenAPI-generated types may reduce mismatch.

However, generated types should not dictate UI architecture.

---

# 108. Server vs Client Components

Next.js server-side capabilities may be used for:

- initial data retrieval;
- SEO/public content;
- secure server-side composition.

Client components are appropriate for:

- interactive practice;
- forms;
- reader tools;
- AI chat;
- simulations.

The decision should follow interaction needs rather than ideology.

---

# 109. Server-Side Security

Server-side rendering does not replace backend authorisation.

Even server-side frontend code must access data through authorised APIs.

---

# 110. Frontend State Categories

State should be separated conceptually into:

### Server State

Data owned by backend services.

Examples:

```text
learner profile
resources
activities
assessments
progress
```

### UI State

Examples:

```text
selected tab
open modal
reader sidebar state
```

### Session State

Examples:

```text
current role mode
selected organisation context
```

### Draft State

Examples:

```text
unsaved assessment response
note draft
```

---

# 111. Server State

Server data should generally be fetched and cached through a consistent data-fetching approach.

The frontend must not pretend local state is authoritative when the server owns the record.

---

# 112. Optimistic Updates

Optimistic updates may be useful for:

- bookmarks;
- read state;
- preference toggles.

Use cautiously for:

- official grades;
- assessment submissions;
- entitlement changes;
- experiment completion.

---

# 113. Form Architecture

Forms should provide:

- client-side validation for usability;
- backend validation for authority;
- clear field errors;
- safe retry behaviour.

Client validation alone is insufficient.

---

# 114. Assessment Draft State

Assessment answers may temporarily exist locally while being saved remotely.

The UI should clearly indicate save state.

---

# 115. Authentication State

The frontend should maintain current authentication status securely.

Avoid exposing sensitive token details to unnecessary components.

---

# 116. Role-Aware UI

The UI may adapt based on roles.

Example:

```text
TEACHER
→ show teaching features

LEARNER
→ show learner features
```

This is presentation logic.

Backend services remain authoritative.

---

# 117. Relationship-Aware UI

The frontend may hide learner data when an educator lacks an appropriate relationship.

But backend access checks remain mandatory.

---

# 118. Entitlement-Aware UI

The frontend may request entitlement state and decide whether to:

- show;
- disable;
- explain;
- hide;

a feature.

This improves user experience but does not enforce security.

---

# 119. Notifications UX

Notifications may include:

```text
Assignment
Assessment Result
Coach Feedback
Revision Reminder
Study Group Update
Subscription Notice
Experiment Assignment
```

---

# 120. Notification Centre

A central notification area may support:

```text
Unread
All
Learning
Assessment
Organisation
```

Avoid overwhelming users with low-value alerts.

---

# 121. Real-Time Notifications

Future implementation may use:

- Server-Sent Events;
- WebSockets;
- polling.

Kafka remains internal and is not exposed directly to the browser.

---

# 122. Search UX

Search should allow users to find:

- resources;
- concepts;
- potentially assessments;
- experiments later.

A unified discovery layer may combine results while preserving domain ownership.

---

# 123. Unified Search Result

Example:

```text
Search: "photosynthesis"

Concepts
• Photosynthesis

Resources
• Biology Chapter 7
• Photosynthesis Animation

Practice
• Photosynthesis Practice Set

Future Laboratory
• Investigating Light and Photosynthesis
```

---

# 124. Search Result Access

Only resources the user is permitted to discover should appear where necessary.

Avoid showing sensitive content titles if even metadata is restricted.

---

# 125. Learning History

A learner may view chronological activity such as:

```text
Read Chapter 4
Completed Fractions Practice
Received Coach Feedback
Completed Assessment
Revised Ratios
```

This should support reflection rather than surveillance.

---

# 126. Analytics Visualisation

Analytics UI should use clear visualisations only where they improve understanding.

Avoid dashboards filled with metrics with no actionable meaning.

---

# 127. Learner Analytics Principle

Learner analytics should answer:

```text
What changed?
Why does it matter?
What should I do next?
```

---

# 128. Teacher Analytics Principle

Teacher analytics should help identify:

- concepts requiring attention;
- groups needing support;
- assessment patterns;
- learning participation.

They should support educator judgement.

---

# 129. Virtual Laboratory UX

The future Laboratory should be integrated into the same platform.

Potential navigation:

```text
Laboratory
├── Discover Experiments
├── My Experiments
├── Assigned Experiments
└── Experiment History
```

---

# 130. Experiment Discovery

Experiment cards may show:

- title;
- subject;
- concepts;
- estimated duration;
- mode;
- availability.

---

# 131. Experiment Start Screen

Before starting:

```text
Experiment Goal
Learning Outcomes
Apparatus
Materials
Instructions
Mode
AI Assistance Policy
Estimated Duration
```

---

# 132. Laboratory Modes

Potential modes:

```text
GUIDED
INDEPENDENT
PRACTICE
ASSESSMENT
```

The UI should change appropriately.

---

# 133. Laboratory Desktop Layout

Potential:

```text
┌────────────┬───────────────────────────┬──────────────┐
│ Procedure  │                           │ Observation  │
│            │        Simulation         │ / Data       │
│ Steps      │                           │              │
│            │                           │ AI Help      │
└────────────┴───────────────────────────┴──────────────┘
```

---

# 134. Laboratory Mobile Layout

On mobile:

```text
Simulation
   ↓
Controls
   ↓
Procedure
   ↓
Observation / Measurement
```

Panels may use drawers/tabs.

---

# 135. Simulation Rendering

The browser may render:

- 2D apparatus;
- animations;
- interactive controls;
- graphs.

3D may be added selectively where educational value justifies it.

---

# 136. 2D-First Principle

The initial Laboratory should prioritise:

```text
Educational clarity
+
Performance
+
Device compatibility
```

over visual complexity.

Therefore:

> **2D first; 3D where useful.**

---

# 137. Experiment Interaction

Learners may:

- select apparatus;
- add material;
- change variables;
- start actions;
- observe outcomes;
- measure values;
- record results.

---

# 138. Experiment State

The frontend may render state locally for responsiveness.

However, the backend/scientific model remains authoritative for trusted outcomes where required.

---

# 139. Observation UX

Learners should explicitly record observations.

Example:

```text
Observation:
The solution changed from colourless to pink.
```

Observation is different from an automatically generated scientific result.

---

# 140. Measurement UX

Measurement interaction may include:

```text
Variable
Value
Unit
Trial
```

Example:

```text
Temperature
42
°C
Trial 2
```

---

# 141. Experiment Data Table

Example:

| Trial | Temperature | Time |
|---|---:|---:|
| 1 | 38°C | 30s |
| 2 | 42°C | 30s |
| 3 | 45°C | 30s |

---

# 142. Graphing

Future Laboratory may generate graphs from recorded measurements.

The learner should be able to distinguish:

```text
Measured Data
```

from:

```text
Calculated / Derived Data
```

---

# 143. Experiment Analysis

The learner may answer:

```text
What happened?
Why?
What relationship do the data show?
Were there anomalies?
```

---

# 144. Reflection Experience

Reflection prompts may include:

```text
Was your prediction correct?
What would you change?
What did this experiment show?
What sources of error might exist?
```

---

# 145. AI in Laboratory UX

Potential actions:

```text
Explain apparatus
Explain concept
Give hint
Help analyse graph
Ask reflection question
```

AI should not fabricate experiment state.

---

# 146. Assessment Laboratory UX

In assessment mode:

- hints may disappear;
- AI may be disabled;
- resets may be limited;
- submission may become final.

The UI should make those restrictions clear before starting.

---

# 147. Experiment Version Transparency

Historical attempts should display the experiment version where relevant.

For most learners this may remain subtle.

For educators/authors it may be explicit.

---

# 148. Experiment Authoring UX

Future authorised users may have:

```text
Experiment Builder
├── Metadata
├── Curriculum Mapping
├── Apparatus
├── Materials
├── Variables
├── Procedure
├── Scientific Model
├── Validation
└── Preview
```

---

# 149. Experiment Governance UX

Statuses:

```text
Draft
Under Review
Scientifically Validated
Educationally Validated
Approved
Published
Archived
```

Available actions depend on role.

---

# 150. Frontend Security Principles

The frontend must assume:

```text
Browser = Untrusted Environment
```

Never rely on the browser as the final authority for:

- permission;
- entitlement;
- assessment score;
- learner ownership;
- experiment completion;
- official progress.

---

# 151. Sensitive Storage

Avoid storing sensitive data in:

- localStorage;
- URLs;
- analytics events;

without clear need.

Authentication storage strategy must follow security architecture.

---

# 152. URL Security

Avoid placing sensitive content in URLs.

Bad:

```text
/assessment?answer=...
```

because URLs may appear in:

- browser history;
- logs;
- analytics.

---

# 153. XSS Protection

User-generated content should be escaped/sanitised.

Examples:

- notes;
- reflections;
- group content;
- AI output.

---

# 154. Content Security Policy

The frontend should support an appropriate Content Security Policy, especially when rendering:

- third-party resources;
- rich educational content;
- simulation assets.

---

# 155. Third-Party Scripts

Minimise third-party scripts because they may affect:

- privacy;
- security;
- performance.

Educational platforms should be particularly careful with learner data.

---

# 156. Frontend Performance

Key metrics may include:

- initial page load;
- interaction responsiveness;
- route transition;
- reader render time;
- practice response time;
- AI response perceived latency;
- simulation frame performance.

---

# 157. Code Splitting

Heavy features should not unnecessarily increase initial bundle size.

Future Laboratory 3D libraries should be loaded only when needed.

---

# 158. Image and Media Optimisation

Resources should use:

- appropriate image formats;
- responsive images;
- lazy loading;
- adaptive quality.

---

# 159. Reader Performance

Large digital books should not require loading the entire document into memory where avoidable.

Use pagination/chunking/streaming appropriate to the resource format.

---

# 160. AI Perceived Performance

Because AI may take longer:

```text
Thinking...
Retrieving sources...
Generating explanation...
```

may provide helpful progress cues.

Avoid fake deterministic progress percentages.

---

# 161. Laboratory Performance

Simulation UI should target acceptable interaction on modest devices.

Avoid requiring high-end GPUs for core experiments.

---

# 162. Frontend Observability

Track technical issues such as:

- JavaScript errors;
- route failures;
- API failure rates;
- performance;
- failed saves;
- reader rendering errors;
- simulation errors.

---

# 163. Product Analytics

Product analytics may capture:

- feature usage;
- navigation;
- task completion;
- drop-off.

It should respect privacy and data minimisation.

---

# 164. Analytics Does Not Equal Learning

A learner clicking:

```text
Practice
```

does not prove:

```text
Understanding
```

Frontend analytics must not become learning evidence without appropriate domain interpretation.

---

# 165. Feature Flags

Feature flags may support controlled rollout.

Examples:

```text
AI Assistant
New Reader
Virtual Laboratory
Advanced Progress
```

Feature flags are operational controls.

They are not the same as commercial entitlement.

---

# 166. Feature Flag vs Entitlement

```text
Feature Flag
→ Is capability enabled in this deployment/cohort?

Entitlement
→ Is this customer allowed to use it?
```

Both may apply.

---

# 167. Progressive Rollout

A new capability may be introduced to:

```text
Internal testers
   ↓
Pilot schools
   ↓
Selected learners
   ↓
General availability
```

without changing domain architecture.

---

# 168. Frontend Testing Strategy

Testing should include:

- unit tests;
- component tests;
- accessibility tests;
- API integration tests;
- end-to-end tests;
- responsive testing;
- browser compatibility;
- low-connectivity testing.

---

# 169. Learner Journey Test

Test:

```text
Create learner
  ↓
Choose subject
  ↓
Find resource
  ↓
Read
  ↓
Practise
  ↓
View progress
```

---

# 170. Independent Learner Test

Verify the entire journey works with:

```text
organisationId = none
```

This is a critical architecture test.

---

# 171. Teacher Access Test

Verify Teacher A cannot view learners outside authorised scope.

---

# 172. Coach Scope Test

Verify coach with Mathematics scope does not see unrelated Biology information.

---

# 173. Assessment UX Test

Verify:

- autosave;
- reconnection;
- final submission;
- AI restriction;
- unanswered-question warning.

---

# 174. AI Grounding UX Test

Verify grounded response displays appropriate sources.

---

# 175. Accessibility Test

Verify important workflows using:

- keyboard;
- screen reader;
- zoomed text;
- mobile viewport.

---

# 176. Low-Bandwidth Test

Test realistic slow networks for:

- login;
- reader;
- practice;
- progress;
- assessments.

---

# 177. Future Laboratory Test

Test:

```text
Discover experiment
Start
Interact
Observe
Measure
Analyse
Reflect
Complete
```

on:

- desktop;
- tablet;
- mobile.

---

# 178. Frontend Deployment

The Next.js frontend should be independently deployable from backend services.

Configuration should define:

- API Gateway base URL;
- environment;
- feature flags;
- analytics configuration;
- public runtime settings.

Secrets must not be shipped to the browser.

---

# 179. Environment Separation

At minimum:

```text
Development
Testing
Staging
Production
```

Each environment should use appropriate API endpoints and configuration.

---

# 180. Frontend Configuration Principle

Only public configuration may be exposed in browser bundles.

Never expose:

- database credentials;
- AI provider secrets;
- Kafka credentials;
- signing keys.

---

# 181. UX Architecture and Backend Boundaries

The frontend may compose data from several services into one experience.

Example:

```text
Concept Page
├── Curriculum
├── Library
├── Learning
├── Progress
└── AI
```

This does not mean these domains should merge in the backend.

---

# 182. Composition Pattern

Conceptually:

```text
Frontend
   ↓
Several API calls through Gateway
   ↓
Compose User Experience
```

Where API aggregation becomes necessary for performance, it should be explicitly designed rather than embedding business ownership in the Gateway.

---

# 183. Avoid Gateway Business Aggregation

The API Gateway should not evolve into:

```text
Learner Dashboard Business Service
```

unless a dedicated composition/BFF pattern is intentionally introduced.

---

# 184. Future Backend-for-Frontend

If frontend complexity later justifies it, the platform may introduce a BFF or composition layer.

This should solve:

- excessive client requests;
- complex view aggregation;
- frontend-specific composition.

It should not become a new source of authoritative business data.

---

# 185. UX Architectural Invariants

The following should remain true:

1. The learner can use the platform without belonging to a school.
2. The learner experiences one platform across contexts.
3. Personal and organisation contexts remain distinguishable.
4. Backend service boundaries are hidden from ordinary users.
5. Reading does not equal mastery.
6. Practice and assessment feel different.
7. Progress remains evidence-based and explainable.
8. AI is integrated into learning rather than isolated as a chatbot.
9. AI failure does not block core learning.
10. Tutor access remains scoped.
11. Organisation features adapt to organisation type.
12. Mobile use is a first-class requirement.
13. Low bandwidth is considered throughout.
14. Accessibility is built into core components.
15. Hidden UI does not replace backend security.
16. Entitlement and permission remain separate.
17. The Virtual Laboratory fits naturally into the same platform.
18. 2D practical learning is prioritised before unnecessary immersive complexity.
19. Scientific results are not client- or AI-invented.
20. Learners are not permanently labelled by performance.

---

# 186. Target Learner Experience

```text
                         HOME
                           │
                           ▼
                      WHAT'S NEXT?
                           │
       ┌───────────────────┼───────────────────┐
       ▼                   ▼                   ▼
     LEARN              LIBRARY            PRACTICE
       │                   │                   │
       └───────────────────┼───────────────────┘
                           ▼
                      ASSESSMENT
                           │
                           ▼
                       EVIDENCE
                           │
                           ▼
                       PROGRESS
                           │
                           ▼
                       REVISION
                           │
                           ▼
                    NEXT LEARNING
```

Supporting throughout:

```text
AI Assistant
Notes
Study Groups
Teacher / Coach Feedback
```

Future:

```text
Virtual Laboratory
```

---

# 187. Final Frontend Principle

The user should never need to understand that the platform contains:

```text
learner-service
organisation-service
knowledge-service / curriculum module
knowledge-service / library module
learning-service
learning-service / assessment module
learner-progress-service
ai-service
```

They should experience:

> **One coherent place to learn.**

The learner experience should therefore be:

```text
Find what I need
      ↓
Understand it
      ↓
Practise it
      ↓
Ask for help
      ↓
Demonstrate what I know
      ↓
See where I am improving
      ↓
Know what to do next
```

For educators:

```text
See what matters
      ↓
Understand learner evidence
      ↓
Provide useful support
      ↓
Assign appropriate learning
```

For organisations:

```text
Manage learning context
      ↓
Support users
      ↓
See appropriate educational information
```

For the future Laboratory:

```text
Experiment
      ↓
Observe
      ↓
Measure
      ↓
Analyse
      ↓
Reflect
      ↓
Build practical evidence
```

The final frontend rule is:

> **Design around the learner's journey, expose complexity only when it helps the user, preserve context and privacy, keep the experience usable on ordinary devices and connections, and make every capability feel like part of the same learning environment.**