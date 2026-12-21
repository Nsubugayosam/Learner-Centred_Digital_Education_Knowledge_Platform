# VIRTUAL LABORATORY

## Future Roadmap

**Document:** Virtual Laboratory Future Roadmap  
**Document Number:** 09  
**Version:** 1.0  
**Status:** Future Implementation Roadmap  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**Initial Subject:** Chemistry  
**Future Subjects:** Physics, Biology, Agriculture and other practical disciplines

---

# 1. Purpose

This document defines the recommended future implementation sequence for the Virtual Laboratory.

The roadmap intentionally avoids treating every envisioned capability as an immediate requirement.

The key principle is:

> **Build a small scientifically trustworthy Laboratory first, validate educational value, then expand.**

---

# 2. Relationship to Main Platform Roadmap

The Laboratory should not begin before the core platform foundations required by it are sufficiently stable.

Important dependencies include:

```text
Learner Identity
Curriculum
Learning
Assessment
Learner Progress
Security
Kafka
Frontend Foundation
Observability
```

---

# 3. Entry Conditions

Before significant Laboratory implementation begins, the broader platform should have sufficiently stable:

- learner identity;
- curriculum identifiers;
- authentication;
- role/permission model;
- API Gateway;
- Kafka conventions;
- schema ownership;
- frontend design system;
- learner-progress evidence model.

---

# 4. Existing Infrastructure Reuse

Laboratory implementation shall reuse:

```text
API Gateway
Discovery Service
Authentication Service
Infrastructure Baseline
PostgreSQL
Kafka
OpenTelemetry
Jaeger
CI/CD
```

rather than creating new equivalents.

---

# 5. Laboratory Phase 0 — Scientific and Product Preparation

Before implementing the runtime, prepare the first experiment set.

Tasks:

1. select initial Chemistry topics;
2. identify candidate experiments;
3. map experiments to curriculum concepts;
4. define educational objectives;
5. identify scientific reviewers;
6. identify educational reviewers;
7. document model assumptions;
8. prepare expected scientific outcomes;
9. prepare scientific regression cases.

---

# 6. Initial Experiment Selection

Recommended initial quantity:

```text
3–5 Chemistry experiments
```

Do not begin with a large catalogue.

---

# 7. Experiment Selection Criteria

Initial experiments should have:

- clear curriculum value;
- manageable scientific rules;
- meaningful learner interaction;
- observable outcomes;
- measurable variables;
- strong practical-learning value;
- limited simulation ambiguity.

---

# 8. Laboratory Phase 1 — Technical Foundation

Implement:

```text
laboratory-service
laboratory_schema
API Gateway routes
Eureka registration
Laboratory permissions
Kafka topic
OpenTelemetry
Jaeger
```

---

# 9. Phase 1 Goal

The service should:

```text
Start
Register
Authenticate
Persist
Publish Events
Produce Traces
```

before advanced experiment logic is built.

---

# 10. Laboratory Phase 2 — Experiment Definition

Implement:

```text
Experiment
ExperimentVersion
Curriculum Mapping
Apparatus Definition
Material Definition
Variable Definition
Procedure Definition
Scientific Model Version
```

---

# 11. Phase 2 Goal

The platform should be able to represent and publish one scientifically reviewed experiment definition.

---

# 12. Laboratory Phase 3 — First Simulation Runtime

Implement:

```text
Experiment Attempt
Simulation State
Action Validation
Scientific Transition
Observable Effects
```

---

# 13. Phase 3 Goal

One learner should be able to:

```text
Start Experiment
      ↓
Perform Action
      ↓
Receive Scientific Outcome
```

for one validated experiment.

---

# 14. Laboratory Phase 4 — First Complete Learner Experiment

Add:

- frontend workspace;
- apparatus interaction;
- material interaction;
- observation;
- measurement;
- completion.

Target vertical slice:

```text
Discover Experiment
      ↓
Start
      ↓
Interact
      ↓
Observe
      ↓
Measure
      ↓
Complete
```

---

# 15. Phase 4 Quality Gate

Do not move forward until the first experiment has:

```text
Software Validation
+
Scientific Validation
+
Educational Validation
```

---

# 16. Laboratory Phase 5 — Small Chemistry Catalogue

Add the remaining initial experiments.

Target:

```text
3–5 validated Chemistry experiments
```

---

# 17. Catalogue Diversity

The initial experiments should ideally test different capability types such as:

- measurement;
- heating;
- reaction;
- colour change;
- gas production;
- titration.

---

# 18. Laboratory Phase 6 — Guided Mode

Add structured learner guidance.

Capabilities:

```text
Step Guidance
Contextual Instructions
Progressive Procedure
Safe Learning Feedback
```

---

# 19. Laboratory Phase 7 — Practice Mode

Add repeatable practical learning.

Flow:

```text
Attempt
 ↓
Feedback
 ↓
Repeat
 ↓
Improve
```

---

# 20. Laboratory Phase 8 — Practical Notebook

Add:

```text
Observations
Measurements
Calculations
Analysis
Conclusion
Reflection
```

into a coherent learner experience.

---

# 21. Laboratory Phase 9 — Learner Progress Integration

Publish meaningful evidence.

Examples:

```text
ExperimentCompleted
ExperimentEvidenceRecorded
```

Learner Progress consumes and interprets it.

---

# 22. Progress Integration Quality Gate

Verify:

```text
Experiment Completion
≠
Automatic Mastery
```

---

# 23. Laboratory Phase 10 — Independent Mode

Allow learners to perform practicals with reduced procedural guidance.

This phase should follow validated Guided/Practice experience.

---

# 24. Independent Mode Goal

The learner should increasingly decide:

- apparatus;
- sequence;
- quantities;
- procedure.

within the experiment's supported scientific model.

---

# 25. Laboratory Phase 11 — Educator Integration

Add educator workflows.

Potential capabilities:

- assign experiment;
- review attempts;
- review observations;
- review measurements;
- provide feedback.

---

# 26. Organisation Integration

Teacher access shall use existing Organisation Service relationships.

Do not create Laboratory-specific teacher/student relationships.

---

# 27. Tutor and Coach Integration

Support authorised coaching contexts.

Example:

```text
Learner
+
Chemistry Tutor Relationship
      ↓
Assigned Experiment
      ↓
Tutor Reviews Relevant Attempt
```

---

# 28. Laboratory Phase 12 — AI Assistance

Once experiment context and scientific state are reliable, enable Laboratory-specific AI modes.

Add:

```text
Explain Experiment
Explain Apparatus
Explain Observation
Hints
Guided Reasoning
Reflection Support
```

---

# 29. Why AI Comes After Simulation

Without trusted experiment state, AI would have insufficient authoritative context.

Therefore:

```text
Simulation First
      ↓
AI Explanation Later
```

---

# 30. Laboratory Phase 13 — RAG Maturity

Improve grounding with:

- experiment-version retrieval;
- curriculum retrieval;
- approved Library resources;
- scientific references;
- source visibility.

---

# 31. Laboratory Phase 14 — Formal Practical Assessment

After Laboratory runtime is stable, integrate formal practical assessment.

Add:

- Assessment Mode;
- AI policy;
- time limits;
- attempt limits;
- trusted evidence;
- Assessment module in Learning Service integration.

---

# 32. Assessment Responsibility

Maintain:

```text
Laboratory
→ Practical Attempt
```

and:

```text
Assessment
→ Official Result
```

---

# 33. Laboratory Phase 15 — Content Governance Tools

Develop authoring/review tools for authorised content teams.

Support:

```text
Draft
Review
Scientific Validation
Educational Validation
Approval
Publication
Archive
```

---

# 34. Authoring Strategy

Initially, experiment authoring may remain developer/content-team controlled.

A sophisticated visual experiment builder is not required early.

---

# 35. Laboratory Phase 16 — Advanced Chemistry

Expand Chemistry only after the core architecture is proven.

Potential future categories:

- qualitative analysis;
- rates of reaction;
- electrochemistry;
- equilibrium;
- advanced titration;
- energetics.

Selection should remain curriculum-led.

---

# 36. Laboratory Phase 17 — Physics

Extend scientific models for:

```text
Mechanics
Electricity
Waves
Optics
Heat
```

as educationally justified.

---

# 37. Physics Architecture Rule

Do not create an entirely separate Physics Laboratory product if the shared Laboratory abstractions remain suitable.

---

# 38. Laboratory Phase 18 — Biology

Possible Biology practical domains:

- microscopy;
- cells;
- osmosis;
- food tests;
- classification;
- physiology;
- ecology.

---

# 39. Biology Simulation Differences

Biology may require more:

- image interpretation;
- observation;
- specimen state;

and less continuous mathematical simulation than some Physics experiments.

The architecture should allow such differences.

---

# 40. Laboratory Phase 19 — Agriculture

Possible practical areas:

- soil analysis;
- plant growth;
- farm-tool identification;
- measurements;
- agricultural processes.

---

# 41. Laboratory Phase 20 — Advanced Analytics

After meaningful usage exists, analytics may investigate:

```text
Common Errors
Common Measurement Problems
Experiment Completion
Repeated Attempts
Experiment Effectiveness
```

---

# 42. Analytics Is Not Progress

Maintain:

```text
Usage Analytics
≠
Learner Mastery
```

---

# 43. Laboratory Phase 21 — Offline Capability

Investigate offline practical learning after online functionality is mature.

Potential architecture requires:

- downloadable experiment packages;
- versioning;
- local state;
- trusted execution;
- synchronisation;
- evidence verification.

---

# 44. Offline Complexity

Offline assessment requires stronger integrity controls than offline practice.

Do not treat all offline modes identically.

---

# 45. Laboratory Phase 22 — Selective 3D

Introduce 3D only where it produces meaningful educational benefit.

Potential candidates may involve:

- spatial apparatus configuration;
- complex equipment;
- structures difficult to represent in 2D.

---

# 46. 3D Decision Rule

Use:

```text
Educational Benefit
      >
Development Cost
+
Performance Cost
+
Accessibility Cost
```

---

# 47. Laboratory Phase 23 — Advanced Real-Time Simulation

Some future experiments may need continuous or high-frequency simulation.

Only then consider:

- WebSockets;
- dedicated simulation runtime;
- specialised compute.

---

# 48. Laboratory Phase 24 — Simulation Execution Extraction

A future:

```text
simulation-execution-service
```

may be created only when justified.

Possible reasons:

- heavy compute;
- independent scaling;
- specialised runtime;
- GPU;
- strong fault-isolation need.

---

# 49. Microservice Extraction Criteria

Do not split Laboratory modules simply because they are conceptually separate.

Extract only for demonstrated:

```text
Scale
Ownership
Security
Runtime
Deployment
Operational Isolation
```

needs.

---

# 50. Laboratory Phase 25 — Collaboration

Potential future:

- paired experiments;
- group investigations;
- shared data;
- peer discussion.

Collaboration must preserve individual practical evidence where relevant.

---

# 51. Laboratory Phase 26 — Extended Accessibility

Continue improving:

- keyboard alternatives;
- screen-reader compatibility;
- reduced-motion options;
- adaptable interaction;
- device support.

---

# 52. Laboratory Phase 27 — Immersive Technologies

VR/AR may eventually be explored.

They are optional presentation technologies, not core scientific architecture.

---

# 53. Laboratory Phase 28 — External Equipment Integration

Hardware-connected experiments could later be explored.

Examples might include:

- sensors;
- microcontrollers;
- real measurement devices.

This is not part of early Laboratory development.

---

# 54. Commercialisation Timing

Commercialisation remains deferred.

Do not prioritise:

```text
Subscription Plans
Billing
Payment Gateways
Seat Management
```

during early Laboratory development.

---

# 55. Commercial Readiness Questions

Before commercial packaging, answer:

```text
Do learners use the Laboratory?
Does it improve practical learning?
Do teachers value it?
Do tutors value it?
What does simulation cost?
What does AI cost?
How expensive is experiment validation?
Which customers want the capability?
```

---

# 56. Possible Future Packaging

Only after validation, Laboratory may become:

```text
Included Capability
Premium Capability
Organisation Capability
Individual Capability
Sponsored Educational Capability
```

depending on commercial strategy.

No model is fixed now.

---

# 57. Laboratory Project Tracking

When Laboratory implementation begins, developers/agents must use the main project's:

```text
Implementation Progress Tracker
Phase Notes
Risk Register
Issue / Blocker Register
Change Register
ADRs
Release Readiness Checklists
Requirements Traceability Matrix
```

---

# 58. Laboratory Phase Notes

A dedicated phase file should be created when implementation begins.

Example:

```text
docs/project-management/02-phase-notes/
phase-08-virtual-laboratory-foundation.md
```

---

# 59. Laboratory Risks

The project Risk Register should include risks such as:

```text
Incorrect Scientific Models
Visual Realism Prioritised Over Science
AI Hallucination
High Device Requirements
Over-Engineering
Too Many Experiments Too Early
Weak Scientific Review
Laboratory Treated as Physical-Lab Replacement
```

---

# 60. Scientific Review Risk

A major risk is:

```text
Software appears correct
      ↓
Scientific model is wrong
```

Mitigation:

- independent scientific validation;
- reference cases;
- regression tests;
- versioned models.

---

# 61. AI Risk

Risk:

```text
AI gives scientifically incorrect explanation
```

Mitigation:

- trusted simulation state;
- RAG;
- grounding;
- evaluation;
- human review.

---

# 62. Performance Risk

Risk:

```text
Laboratory works only on powerful devices
```

Mitigation:

- 2D-first;
- asset optimisation;
- performance testing;
- progressive loading.

---

# 63. Architecture Risk

Risk:

```text
Every Laboratory concept becomes its own microservice
```

Mitigation:

```text
One laboratory-service initially
```

---

# 64. Content Risk

Risk:

```text
Large experiment catalogue
with weak scientific validation
```

Mitigation:

```text
Small validated catalogue first
```

---

# 65. Quality Gates

Every major Laboratory phase should use applicable:

```text
Linting
Unit Tests
Integration Tests
Scientific Regression Tests
Playwright
Chromium
Grype
NVD Review
Maven Dependency Tree
OpenTelemetry
Jaeger
Scientific Review
Educational Review
```

---

# 66. First Major Laboratory Milestone

```text
One Learner
      ↓
One Validated Experiment
      ↓
Start
      ↓
Interact
      ↓
Scientific Outcome
      ↓
Observe
      ↓
Measure
      ↓
Complete
```

This proves the core runtime.

---

# 67. Second Major Laboratory Milestone

```text
3–5 Chemistry Experiments
      ↓
Guided + Practice
      ↓
Notebook
      ↓
Repeat Attempts
```

This proves a usable learning capability.

---

# 68. Third Major Laboratory Milestone

```text
Laboratory Evidence
      ↓
Learner Progress
      ↓
Practical Learning Interpretation
```

This proves integration into the wider education platform.

---

# 69. Fourth Major Laboratory Milestone

```text
Teacher / Tutor
      ↓
Assigned Experiment
      ↓
Learner Attempt
      ↓
Scoped Review
```

This proves multi-context practical learning.

---

# 70. Fifth Major Laboratory Milestone

```text
Trusted Experiment Context
      ↓
AI
      ↓
Grounded Explanation
```

without AI becoming scientific authority.

---

# 71. Sixth Major Laboratory Milestone

```text
Assessment module in Learning Service
      +
Laboratory Attempt
      ↓
Formal Practical Assessment
```

with correct ownership boundaries.

---

# 72. Long-Term Evolution

```text
Core Platform Stable
        ↓
Laboratory Foundation
        ↓
First Experiment
        ↓
Small Chemistry Catalogue
        ↓
Guided / Practice
        ↓
Progress Integration
        ↓
Educator Integration
        ↓
AI Assistance
        ↓
Practical Assessment
        ↓
Authoring & Governance
        ↓
Advanced Chemistry
        ↓
Physics
        ↓
Biology
        ↓
Agriculture
        ↓
Offline / Selective 3D
        ↓
Advanced Simulation
```

---

# 73. What Not to Build First

Do not begin Laboratory development with:

```text
VR
AR
3D Everything
Hundreds of Experiments
Universal Chemistry Engine
Simulation Microservice Cluster
Advanced Commercial Billing
```

---

# 74. What to Validate First

Validate:

```text
Can the learner understand how to start?
Can the learner interact naturally?
Does the simulation behave correctly?
Can the learner observe meaningfully?
Can they take useful measurements?
Can they learn from mistakes?
Does repetition improve understanding?
```

---

# 75. Expansion Principle

Every future capability should answer:

> **What educational problem does this solve?**

If no clear educational need exists, the feature should not be prioritised simply because it is technically possible.

---

# 76. Final Roadmap Principle

The Virtual Laboratory should grow according to:

```text
Scientific Trust
      ↓
Learner Value
      ↓
Practical Evidence
      ↓
Educator Value
      ↓
Broader Capability
```

not:

```text
Technology Novelty
      ↓
Complexity
```

> **Start with a small number of scientifically trustworthy experiments, prove that learners can genuinely practise and learn from them, then expand subjects, simulation complexity and delivery technologies in response to demonstrated educational value.**
