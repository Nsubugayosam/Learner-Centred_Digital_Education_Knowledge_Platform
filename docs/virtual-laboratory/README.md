# VIRTUAL LABORATORY DOCUMENTATION

## Documentation Index & Developer Guidance

**Document:** Virtual Laboratory Documentation README  
**Status:** Documentation Navigation Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**Location:** `docs/virtual-laboratory/`

---

> **Reviewing an experiment?** Start with [11-experiment-readiness-records.md](11-experiment-readiness-records.md).

# 1. Purpose

This directory contains the detailed product, domain, architecture, scientific-simulation and future implementation documentation for the Virtual Laboratory capability.

The Virtual Laboratory is:

> **A major future practical-learning capability of the Learner-Centred Digital Education and Knowledge Platform.**

It is not intended to operate as an independent learner-management platform.

---

# 2. Relationship to the Main Platform

The broader education platform remains authoritative for shared capabilities including:

- authentication;
- user accounts;
- learner identity;
- organisation membership;
- teacher relationships;
- tutor/coaching relationships;
- curriculum structure;
- educational resources;
- general learning activities;
- formal assessment;
- learner progress;
- AI platform architecture;
- Kafka integration;
- security;
- observability;
- deployment;
- testing;
- commercial-access architecture.

The Virtual Laboratory documentation defines the additional architecture required for:

```text
Practical Experimentation
Scientific Simulation
Observations
Measurements
Experimental Analysis
Practical Evidence
```

---

# 3. Documentation Structure

The Virtual Laboratory documentation set is:

```text
docs/virtual-laboratory/

README.md

01-problem-statement.md
02-solution-document.md
03-brd.md
04-srs.md
05-system-architecture.md
06-domain-architecture-design.md
07-experiment-simulation-model.md
08-ai-rag-design.md
09-future-roadmap.md
10-requirements-traceability-matrix.md
```

The first nine files form the core architecture set.

The Requirements Traceability Matrix is a supporting implementation/governance document.

---

# 4. Document 01 — Problem Statement

```text
01-problem-statement.md
```

Defines:

> **WHY the Virtual Laboratory is needed.**

It describes problems such as:

- limited laboratory access;
- insufficient individual practical experience;
- cost of materials;
- safety constraints;
- limited opportunities for repetition;
- theory-practice gaps;
- practical-assessment limitations;
- unequal access to laboratory resources.

This document should remain focused on the problem rather than technical implementation.

---

# 5. Document 02 — Solution Document

```text
02-solution-document.md
```

Defines:

> **WHAT kind of solution should address the identified problem.**

It introduces the concept of an interactive practical-learning environment where learners can:

```text
Prepare
 ↓
Perform
 ↓
Observe
 ↓
Measure
 ↓
Analyse
 ↓
Reflect
 ↓
Improve
```

It establishes major solution principles without becoming a detailed software architecture document.

---

# 6. Document 03 — Business Requirements Document

```text
03-brd.md
```

Defines:

> **WHAT educational and business capabilities the product must provide.**

It covers:

- learner requirements;
- educator requirements;
- experiment modes;
- scientific accuracy;
- governance;
- practical assessment;
- practical evidence;
- AI boundaries;
- curriculum integration;
- accessibility;
- business success criteria.

---

# 7. Document 04 — Software Requirements Specification

```text
04-srs.md
```

Defines:

> **WHAT the software must do.**

It contains detailed functional and non-functional requirements including:

- experiment catalogue;
- experiment versions;
- attempts;
- apparatus;
- materials;
- variables;
- procedures;
- simulation;
- observations;
- measurements;
- analysis;
- AI;
- APIs;
- Kafka;
- database ownership;
- security;
- testing.

---

# 8. Document 05 — System Architecture

```text
05-system-architecture.md
```

Defines:

> **HOW the Virtual Laboratory fits into the wider technical ecosystem.**

It establishes:

```text
Next.js
   ↓
API Gateway
   ↓
laboratory-service
   ↓
PostgreSQL / Kafka / Object Storage
```

and integration with existing platform services.

---

# 9. Document 06 — Domain Architecture Design

```text
06-domain-architecture-design.md
```

Defines the Virtual Laboratory domain concepts and ownership boundaries.

Important concepts include:

```text
Experiment
ExperimentVersion
ScientificModel
ExperimentAttempt
Observation
Measurement
Analysis
Reflection
PracticalEvidence
```

---

# 10. Document 07 — Experiment & Scientific Simulation Model

```text
07-experiment-simulation-model.md
```

Defines:

> **HOW scientific experiment behaviour is represented and calculated.**

This is one of the most important Laboratory documents.

Its primary invariant is:

```text
Learner Action
      ↓
Scientific Model
      ↓
Simulation
      ↓
Scientific Outcome
```

Generative AI must not determine the outcome.

---

# 11. Document 08 — AI & RAG Design

```text
08-ai-rag-design.md
```

Defines how the existing AI Service supports Laboratory learning.

Its primary rule is:

```text
Scientific Truth
      ↓
AI Explanation
```

rather than:

```text
AI
 ↓
Scientific Truth
```

---

# 12. Document 09 — Future Roadmap

```text
09-future-roadmap.md
```

Defines the recommended implementation and expansion sequence.

It intentionally begins with:

```text
Small
Scientifically Validated
Chemistry Experiment Set
```

rather than:

```text
Huge 3D Laboratory Platform
```

---

# 13. Document 10 — Requirements Traceability Matrix

```text
10-requirements-traceability-matrix.md
```

Connects:

```text
Problem
 ↓
Business Requirement
 ↓
Software Requirement
 ↓
Domain
 ↓
Implementation
 ↓
Event / API
 ↓
Test
 ↓
Validation
```

This helps developers and agents verify that implementation remains connected to the original educational requirements.

---

# 14. Main Platform Documents Remain Authoritative

If Virtual Laboratory documentation conflicts with the main platform architecture on shared concerns, developers must review the conflict rather than silently creating a second architecture.

For example, the main platform remains authoritative for:

```text
Authentication
Learner Identity
Organisation Relationships
Curriculum Ownership
Assessment Ownership
Learner Progress Ownership
Kafka Standards
Security
Observability
Testing
Deployment
```

---

# 15. Virtual Laboratory Authority

The Virtual Laboratory documentation is authoritative for:

```text
Experiment Definition
Experiment Versioning
Scientific Models
Simulation
Experiment Attempts
Apparatus Configuration
Material Configuration
Observations
Measurements
Experimental Data
Analysis
Reflection
Practical Evidence Production
Experiment Governance
```

---

# 16. Fundamental Ownership Model

```text
Authentication Service
→ User / Credentials / Roles

Learner Service
→ Learner Profile

Organisation Service
→ Teacher / Tutor / Organisation Relationships

Curriculum module in Knowledge Service
→ Curriculum Concepts

Library module in Knowledge Service
→ Educational Resources

Learning Service
→ General Learning Activities

Assessment module in Learning Service
→ Formal Assessment Results

Learner Progress Service
→ Progress Interpretation

AI Service
→ AI Explanation / Assistance

Laboratory Service
→ Experiment Definition / Execution / Practical Evidence
```

---

# 17. User vs Learner

Developers must preserve:

```text
User
≠
Learner
```

Authentication identity is not the same as educational learner identity.

---

# 18. Learner vs School

Developers must preserve:

```text
Learner
≠
School Student Record
```

A learner can use eligible Laboratory functionality independently.

---

# 19. Organisation Optionality

The following is valid:

```text
Learner
  ↓
Personal Virtual Laboratory Attempt
```

without:

```text
School Membership
```

Organisation context is optional unless the particular activity requires it.

---

# 20. Practical Evidence Boundary

Developers must preserve:

```text
Experiment Activity
      ↓
Practical Evidence
      ↓
Learner Progress Interpretation
```

The Laboratory must not directly declare global mastery.

---

# 21. Assessment Boundary

Developers must preserve:

```text
Laboratory
→ Practical Attempt / Evidence
```

while:

```text
Assessment
→ Official Assessment Result
```

when the experiment participates in formal assessment.

---

# 22. AI Boundary

Developers must preserve:

```text
Scientific Model
      ↓
Simulation
      ↓
Outcome
      ↓
AI Explanation
```

AI must never be used as a replacement simulation engine.

---

# 23. Database Ownership

Laboratory Service owns:

```text
laboratory_schema
```

It must not directly query:

```text
learner_schema
organisation_schema
curriculum_schema
assessment_schema
learner_progress_schema
```

---

# 24. Integration

Cross-domain integration should follow the wider platform architecture.

Backend business events should normally use Kafka.

The Laboratory domain topic is expected to be:

```text
education.laboratory.events
```

---

# 25. Frontend

Laboratory functionality should initially integrate into the existing Next.js platform.

It should not become a disconnected standalone application without a demonstrated technical reason.

---

# 26. Rendering Direction

Initial rendering is:

```text
2D-first
```

3D may be introduced selectively where it provides significant educational value.

---

# 27. Initial Service Strategy

The initial backend should remain:

```text
laboratory-service
```

Do not prematurely create:

```text
experiment-service
apparatus-service
material-service
measurement-service
simulation-service
```

---

# 28. Future Service Extraction

A module should only become a separate service because of demonstrated:

```text
Scale
Security
Team Ownership
Special Runtime
Independent Deployment
Operational Isolation
```

needs.

---

# 29. Initial Experiment Strategy

The project should begin with approximately:

```text
3–5 validated Chemistry experiments
```

rather than attempting a large experiment catalogue.

---

# 30. Experiment Governance

Experiment content should follow:

```text
DRAFT
 ↓
REVIEW
 ↓
SCIENTIFICALLY_VALIDATED
 ↓
EDUCATIONALLY_VALIDATED
 ↓
APPROVED
 ↓
PUBLISHED
```

Published experiment versions should remain historically reproducible.

---

# 31. Scientific Validation

Scientific models require:

```text
Known Inputs
      ↓
Expected Outcomes
```

validated against trusted scientific knowledge and expert review.

---

# 32. Educational Validation

Scientific correctness alone is insufficient.

Experiments also require review for:

- curriculum alignment;
- learner level;
- clarity;
- learning objectives;
- instructional value.

---

# 33. Testing Expectations

Laboratory implementation must use the broader platform QA strategy including:

```text
Linting
Unit Tests
Integration Tests
Scientific Regression Tests
Playwright
Chromium
Grype
NVD/CVE Review
Maven Dependency Tree
OpenTelemetry
Jaeger
```

---

# 34. Developer / Agent Startup Rule

Before implementing significant Virtual Laboratory functionality, the responsible developer or coding agent should review:

```text
01 Problem Statement
02 Solution Document
03 BRD
04 SRS
05 System Architecture
06 Domain Architecture
07 Scientific Simulation Model
08 AI & RAG Design
09 Future Roadmap
10 Traceability Matrix
```

plus relevant main-platform architecture documents.

---

# 35. Project Management Records

Implementation must also use the shared project-management documentation:

```text
Implementation Progress Tracker
Phase Notes
Risk Register
Issue / Blocker Register
Change Register
ADRs
Release Readiness Checklist
```

---

# 36. Architecture Change Rule

If implementation requires a significant deviation from these documents:

```text
Identify Difference
      ↓
Record Change
      ↓
Assess Impact
      ↓
Create ADR where necessary
      ↓
Update Architecture
      ↓
Implement
```

Do not silently change architectural assumptions.

---

# 37. Priority of Concerns

When design choices conflict, prefer:

```text
Scientific Correctness
       ↓
Educational Correctness
       ↓
Security / Privacy
       ↓
Learner Usability
       ↓
Maintainability
       ↓
Visual Sophistication
```

Visual realism is not the highest priority.

---

# 38. Final Documentation Principle

The Virtual Laboratory documentation should collectively answer:

```text
Why do we need it?
        ↓
What should it achieve?
        ↓
What must the software do?
        ↓
How does it fit into the platform?
        ↓
What does the Laboratory domain own?
        ↓
How is scientific truth calculated?
        ↓
How does AI assist safely?
        ↓
How should implementation evolve?
        ↓
How do we verify the requirements?
```

> **Developers and implementation agents should treat the documentation as one connected architecture set while preserving each document as an independent artifact with a distinct purpose.**