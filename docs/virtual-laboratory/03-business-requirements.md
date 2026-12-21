# VIRTUAL LABORATORY

## Business Requirements Document

**Document:** Business Requirements Document  
**Document Number:** 03  
**Version:** 2.0  
**Status:** Architecture-Aligned Business Requirements Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**Initial Subject:** Chemistry  
**Future Subjects:** Physics, Biology, Agriculture and other practical disciplines  
**Primary Users:** Learners, Teachers, Tutors/Coaches, Scientific/Educational Reviewers, Content Administrators  
**Product Type:** Interactive Digital Practical Learning Capability

---

# 1. Document Purpose

This Business Requirements Document defines the business and educational requirements for the Virtual Laboratory capability.

The document establishes:

- why the capability is needed;
- who it serves;
- what educational value it must provide;
- what business capabilities are required;
- what responsibilities belong to learners and educators;
- what practical-learning evidence should be captured;
- how experiments should be governed;
- how the Laboratory relates to the wider education platform;
- what principles constrain AI and scientific simulation;
- what should and should not be included in the initial implementation.

This document defines:

```text
WHAT the product must achieve
```

rather than:

```text
HOW the software must technically implement it
```

Technical requirements are defined in the Virtual Laboratory Software Requirements Specification and subsequent architecture documents.

---

# 2. Product Context

The Virtual Laboratory is a future major capability of the:

> **Learner-Centred Digital Education and Knowledge Platform.**

It is not a separate learner-management system.

It reuses the wider platform's concepts of:

- learner identity;
- organisation relationships;
- teachers;
- tutors/coaches;
- curriculum;
- learning activities;
- assessments;
- learner progress;
- AI assistance;
- security and access control.

The learner remains the centre of the product.

---

# 3. Product Vision

The Virtual Laboratory shall provide an interactive environment where learners can:

> **Learn science by performing scientifically meaningful practical activities.**

The learner should move beyond:

```text
Read the experiment
```

or:

```text
Watch somebody perform the experiment
```

toward:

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
Understand
```

---

# 4. Business Problem

Practical learning can be constrained by:

- limited laboratories;
- insufficient apparatus;
- limited consumables;
- cost of chemicals and materials;
- large learner groups;
- limited practical time;
- safety requirements;
- specialised-equipment shortages;
- limited opportunities for repeated experimentation;
- unequal access between learning environments.

As a result, learners may understand theoretical concepts without receiving enough opportunity to personally practise scientific procedures.

The Virtual Laboratory shall provide an additional environment for practical learning.

---

# 5. Product Position

The Virtual Laboratory shall:

```text
Complement Physical Laboratory Learning
```

not:

```text
Replace Physical Laboratory Learning
```

It should expand practical-learning opportunities before, between and after physical laboratory sessions.

---

# 6. Business Objectives

The Virtual Laboratory shall pursue the following objectives.

## 6.1 Increase Practical Learning Opportunities

Provide learners with additional opportunities to actively perform practical activities.

## 6.2 Support Independent Practical Learning

Allow eligible learners to access practical activities without requiring school membership.

## 6.3 Improve Theory-Practice Integration

Connect theoretical scientific concepts with practical experimental behaviour.

## 6.4 Support Repeated Practice

Allow learners to repeat experiments where the selected learning mode permits it.

## 6.5 Enable Safe Learning Through Mistakes

Allow learners to experience appropriate simulated consequences without creating real-world physical danger.

## 6.6 Improve Preparation for Physical Laboratories

Allow learners to understand equipment and procedures before physical practical sessions.

## 6.7 Reinforce Learning After Physical Laboratories

Allow learners to repeat, analyse or reflect on experiments after a physical session.

## 6.8 Support Practical Assessment

Capture meaningful evidence of practical work.

## 6.9 Support Educators

Give teachers and tutors additional ways to assign, review and guide practical learning.

## 6.10 Improve Practical-Learning Evidence

Provide evidence that can contribute to broader Learner Progress.

---

# 7. Expected Educational Outcomes

The Virtual Laboratory should help learners develop their ability to:

- identify appropriate apparatus;
- understand apparatus purpose;
- identify materials;
- prepare experiments;
- follow procedures;
- manage variables;
- make observations;
- take measurements;
- use units correctly;
- recognise mistakes;
- understand safety;
- analyse data;
- interpret outcomes;
- explain scientific behaviour;
- draw conclusions;
- reflect;
- repeat and improve.

---

# 8. Learner-Centred Access

A learner shall be able to use the Virtual Laboratory in different contexts.

Examples include:

```text
PERSONAL
SCHOOL
COACHING
EDUCATIONAL_PROGRAMME
STUDY_GROUP
ASSESSMENT
```

Organisation membership shall not be a universal requirement.

---

# 9. Persistent Learner Identity

The Laboratory shall use the same learner identity as the broader platform.

A learner must not receive a separate "Laboratory learner profile."

Practical history should remain associated with the learner even if organisation relationships change.

---

# 10. Stakeholders

## 10.1 Learners

Primary participants in practical activities.

## 10.2 Teachers

May:

- assign experiments;
- review practical work;
- provide feedback;
- use practical activities during instruction;
- use practical evidence in assessment.

## 10.3 Tutors / Coaches

May support learners within authorised coaching relationships.

## 10.4 Laboratory Educators / Technicians

May participate in:

- experiment configuration;
- apparatus validation;
- procedural review;
- safety review.

## 10.5 Scientific Reviewers

Validate scientific correctness.

## 10.6 Educational Reviewers

Validate educational suitability.

## 10.7 Curriculum Specialists

Validate curriculum alignment.

## 10.8 Content Administrators

Manage experiment lifecycle and publication.

## 10.9 Organisation Administrators

Manage organisation-level use where appropriate.

## 10.10 Platform Administrators

Manage overall system administration.

---

# 11. Learner Business Requirements

Learners shall be able to:

- discover experiments;
- understand objectives;
- review required preparation;
- view apparatus;
- view relevant materials;
- enter the virtual workspace;
- perform permitted actions;
- manipulate applicable variables;
- make observations;
- take measurements;
- record data;
- make appropriate mistakes;
- repeat experiments;
- receive feedback;
- request assistance where permitted;
- analyse experimental results;
- submit conclusions;
- reflect;
- review previous attempts.

---

# 12. Experiment Catalogue

The product shall provide an organised experiment catalogue.

Experiments should be discoverable through:

- subject;
- topic;
- concept;
- learning outcome;
- curriculum level;
- difficulty;
- experiment type;
- assignment;
- recommendation.

Example:

```text
Chemistry
   ↓
Acids and Bases
   ↓
Neutralisation
   ↓
Titration
```

---

# 13. Experiment Preparation

Before starting an experiment, the learner should be able to understand appropriate preparation information such as:

- experiment title;
- objective;
- learning outcomes;
- relevant theory;
- required apparatus;
- required materials;
- safety information;
- prerequisite knowledge;
- expected duration;
- mode.

Assessment mode may deliberately hide information that would reveal expected answers.

---

# 14. Experiment Modes

The product shall support different practical-learning modes.

## 14.1 Guided Mode

Provides structured guidance.

Suitable for learning procedures.

## 14.2 Practice Mode

Allows repeated practice without formal grading.

## 14.3 Independent Mode

Provides objectives and available resources while requiring more learner decision-making.

## 14.4 Assessment Mode

Runs the practical under defined assessment conditions.

## 14.5 Exploration Mode

May later permit broader scientifically valid experimentation within defined limits.

---

# 15. Interactive Practical Environment

The product shall provide meaningful interaction with laboratory objects.

Possible actions include:

- select;
- move;
- place;
- transfer;
- pour;
- measure;
- mix;
- heat;
- cool;
- filter;
- stir;
- add;
- connect;
- disconnect;
- observe;
- record.

The supported actions depend on the experiment.

---

# 16. Scientific Behaviour Requirement

The Virtual Laboratory must behave according to explicit scientific rules.

Where a learner changes:

- quantity;
- concentration;
- temperature;
- time;
- apparatus;
- procedure;

the scientific outcome should be determined by the relevant validated experiment model.

---

# 17. Scientific Authority Rule

The product shall preserve:

```text
Learner Action
      ↓
Scientific Model
      ↓
Simulation
      ↓
Scientific Outcome
```

AI must not determine experiment outcomes.

---

# 18. Scientific Accuracy Requirement

Published experiments shall undergo scientific validation.

Scientific review should consider:

- scientific assumptions;
- procedures;
- equations;
- reactions;
- units;
- measurements;
- expected results;
- error conditions;
- safety behaviour.

---

# 19. Educational Accuracy Requirement

Published experiments shall also undergo educational validation.

Review should consider:

- curriculum alignment;
- learner level;
- terminology;
- learning objectives;
- difficulty;
- clarity;
- feedback;
- assessment suitability.

---

# 20. Experiment Governance

Target lifecycle:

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
  ↓
SUPERSEDED / ARCHIVED
```

Publication must not bypass required review.

---

# 21. Experiment Versioning

Experiments shall be versioned.

Significant changes to a published experiment should produce a new version.

Historical attempts shall remain associated with the exact version used.

---

# 22. Learner Mistakes

The system shall allow educationally appropriate mistakes.

Examples may include:

- wrong apparatus;
- wrong quantity;
- wrong sequence;
- inaccurate measurement;
- inappropriate variable;
- unsafe action;
- incomplete procedure.

The product should treat mistakes as learning opportunities where appropriate.

---

# 23. Learning Through Failure

Where scientifically meaningful, mistakes should produce consequences.

The learner should be able to understand:

```text
What happened?
Why?
What could be improved?
Which scientific principle is involved?
```

---

# 24. Safety Learning

Unsafe experimental actions may produce:

- warning;
- simulated consequence;
- explanation;
- assessment evidence.

The system should teach:

```text
Why this action is unsafe
```

rather than relying only on:

```text
Action prohibited
```

where the educational design allows it.

---

# 25. Observation Requirement

Learners shall be able to record their own observations.

Examples include:

- colour change;
- gas production;
- precipitate formation;
- temperature change;
- state change;
- movement;
- other relevant phenomena.

Learner-entered observations must remain distinct from simulation-generated state.

---

# 26. Measurement Requirement

Learners shall be able to take and record measurements where applicable.

Examples include:

- mass;
- volume;
- temperature;
- time;
- concentration;
- length;
- pressure;
- electrical quantities in future Physics experiments.

Measurement records should use appropriate units.

---

# 27. Practical Notebook

The product should provide a practical notebook associated with each experiment attempt.

Possible sections include:

- aim;
- apparatus;
- materials;
- procedure;
- observations;
- measurements;
- calculations;
- analysis;
- conclusion;
- reflection.

---

# 28. Practical History

Learners should be able to review their practical history.

History may include:

- experiment;
- experiment version;
- mode;
- attempt number;
- observations;
- measurements;
- analysis;
- assessment outcome where applicable;
- feedback.

---

# 29. Repeat Practice

Practice-oriented modes should permit repetition.

The product should support:

```text
Attempt
  ↓
Feedback
  ↓
Repeat
  ↓
Improve
```

Repeated practice should not automatically be treated as failure.

---

# 30. Teacher Assignment Requirement

Authorised teachers may assign experiments to learners or groups within their valid organisational scope.

An assignment may define:

- experiment;
- instructions;
- due date;
- mode;
- attempt limits;
- learning objectives;
- assessment configuration.

---

# 31. Tutor / Coach Assignment Requirement

Authorised tutors or coaches may assign practical activities within the scope of their coaching relationship.

A tutor does not require a school organisation in order to support an eligible learner.

---

# 32. Educator Monitoring

Educators may review appropriate practical information such as:

- assignment status;
- completion;
- observations;
- measurements;
- practical results;
- common mistakes;
- common procedural difficulties.

Access shall respect relationship scope and learner privacy.

---

# 33. Practical Assessment

The product shall support practical assessment.

Assessment may consider:

- preparation;
- apparatus selection;
- material selection;
- procedure;
- action sequence;
- measurement;
- observation;
- safety;
- analysis;
- calculation;
- conclusion;
- scientific reasoning.

---

# 34. Formative Practical Assessment

Formative practical experiences may provide:

- hints;
- corrective feedback;
- guiding questions;
- additional practice;
- reflection prompts.

Their purpose is learning improvement.

---

# 35. Summative Practical Assessment

Where authorised, Laboratory activities may participate in formal practical assessment.

The system should preserve:

- attempt evidence;
- relevant actions;
- measurements;
- observations;
- submitted analysis.

Official assessment authority remains with the main platform's Assessment capability.

---

# 36. Learner Progress

Laboratory work shall contribute practical evidence to the broader Learner Progress model.

Potential evidence includes:

- completed experiments;
- measurements;
- observations;
- procedure evidence;
- analysis;
- repeated improvement;
- formal practical results.

The system must not reduce practical competence to one permanent score.

---

# 37. Progress Interpretation Boundary

The responsibility model is:

```text
Laboratory
→ Produces practical evidence

Learner Progress
→ Interprets evidence
```

The Laboratory does not determine global mastery.

---

# 38. Curriculum Alignment

Each experiment should be linked to relevant curriculum concepts.

Conceptually:

```text
Curriculum
   ↓
Subject
   ↓
Topic
   ↓
Concept
   ↓
Learning Outcome
   ↓
Experiment
```

Curriculum ownership remains outside Laboratory.

---

# 39. Theory-Practice Integration

The product should support movement between:

```text
Theory
  ↕
Resource
  ↕
Experiment
  ↕
Observation
  ↕
Assessment
  ↕
Revision
```

---

# 40. Library Integration

Experiments may reference approved:

- textbooks;
- diagrams;
- articles;
- preparation resources;
- revision resources.

Resource ownership remains with Library module in Knowledge Service.

---

# 41. AI Learning Assistant

The platform may provide contextual AI assistance.

AI may:

- explain;
- simplify;
- provide hints;
- explain apparatus;
- explain observations;
- clarify terminology;
- explain measurements;
- connect practical outcomes to theory;
- support reflection.

---

# 42. AI Trust Requirement

AI explanations should be grounded in trusted context.

Potential context includes:

- exact experiment version;
- simulation state;
- curriculum;
- approved Library resources;
- validated scientific information.

---

# 43. AI Scientific Authority Restriction

The following must remain true:

```text
Scientific Model
      ↓
Simulation
      ↓
Outcome
      ↓
AI Explanation
```

The product shall not allow:

```text
AI
 ↓
Invented Outcome
```

---

# 44. Assessment AI Policy

Practical assessment should be able to control AI assistance.

Possible policies include:

```text
AI_ALLOWED
AI_HINTS_ONLY
AI_EXPLANATION_AFTER_SUBMISSION
AI_DISABLED
```

---

# 45. Accessibility Requirement

The product should account for:

- desktop;
- laptop;
- tablet;
- suitable mobile use;
- keyboard interaction;
- accessibility needs;
- lower-performance devices.

---

# 46. Low-Bandwidth Requirement

The Laboratory should avoid requiring unnecessarily large assets or continuous high-bandwidth communication.

A 2D-first implementation should be preferred initially.

---

# 47. Offline Future Requirement

Offline or intermittently connected practical learning may be explored later.

It is not required for the first implementation.

---

# 48. Content Management

Authorised users should be able to manage experiment content through controlled lifecycle processes.

Potential actions:

- create;
- edit draft;
- submit for review;
- validate;
- approve;
- publish;
- supersede;
- archive.

---

# 49. Analytics Requirement

Laboratory analytics may include:

- experiment usage;
- completion;
- repeated attempts;
- common errors;
- measurement difficulties;
- procedural difficulties;
- experiment effectiveness.

Analytics must remain distinct from learner-progress interpretation.

---

# 50. Initial Product Scope

Initial implementation should prioritise:

```text
Chemistry
2D Interaction
Small Experiment Catalogue
Guided Mode
Practice Mode
Observations
Measurements
Practical Notebook
Attempt History
Scientific Validation
Progress Evidence
```

---

# 51. Initial Experiment Strategy

The initial product should prioritise approximately:

```text
3–5 scientifically and educationally validated Chemistry experiments
```

rather than attempting a very large catalogue.

---

# 52. Initial Non-Goals

The following are not initial priorities:

- VR;
- AR;
- massive 3D environments;
- universal chemistry simulation;
- hundreds of experiments;
- professional research simulation;
- autonomous AI experiments;
- commercial billing;
- separate identity platform.

---

# 53. Business Rules Summary

### BR-LAB-001
A learner may use eligible Laboratory functionality independently of school membership.

### BR-LAB-002
The same learner identity is used throughout the platform.

### BR-LAB-003
Scientific models determine authoritative outcomes.

### BR-LAB-004
AI does not control simulation truth.

### BR-LAB-005
Experiments require appropriate scientific validation.

### BR-LAB-006
Experiments require appropriate educational validation.

### BR-LAB-007
Published experiments are versioned.

### BR-LAB-008
Historical attempts preserve experiment-version references.

### BR-LAB-009
Learner mistakes may be part of practical learning.

### BR-LAB-010
Laboratory produces practical evidence.

### BR-LAB-011
Learner Progress interprets global progress.

### BR-LAB-012
Formal assessment remains authoritative in Assessment module in Learning Service.

### BR-LAB-013
Educator access follows valid relationships and scope.

### BR-LAB-014
The Virtual Laboratory complements physical laboratories.

### BR-LAB-015
Educational and scientific quality take priority over catalogue size.

---

# 54. Business Success Criteria

The Virtual Laboratory should be considered educationally successful when:

1. learners can meaningfully perform experiments;
2. learners can repeat practical work;
3. experimental outcomes are scientifically trustworthy;
4. observations and measurements are meaningful;
5. mistakes contribute to learning;
6. practical evidence can be reviewed and interpreted;
7. teachers/tutors can appropriately support learners;
8. practical work connects to curriculum concepts;
9. AI supports learning without controlling science;
10. the capability remains accessible on realistic learner devices.

---

# 55. Final Business Principle

The Virtual Laboratory should not be judged primarily by:

```text
How realistic does the laboratory look?
```

It should be judged by:

```text
Can learners perform meaningful practical actions?
Can they observe scientifically valid consequences?
Can they measure and analyse?
Can they learn from mistakes?
Can they improve?
```

> **The business objective is to expand practical learning opportunities while preserving scientific correctness, learner autonomy, educational quality and integration with the learner's wider educational journey.**