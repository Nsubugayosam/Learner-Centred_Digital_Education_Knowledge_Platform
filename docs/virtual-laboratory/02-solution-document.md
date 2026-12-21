# VIRTUAL LABORATORY

## Solution Document

**Document:** Virtual Laboratory Solution Document  
**Document Number:** 02  
**Version:** 1.0  
**Status:** Proposed Solution Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**Initial Subject:** Chemistry  
**Future Subjects:** Physics, Biology, Agriculture and other practical disciplines

---

# 1. Purpose

This document defines the proposed solution for the problems described in:

> **01 — Virtual Laboratory Problem Statement**

It explains what kind of product should be created to address the identified practical-learning challenges.

This document is deliberately positioned between:

```text
Problem Statement
```

and:

```text
Business Requirements
```

It describes the overall solution concept without yet becoming a detailed software specification.

---

# 2. Proposed Solution

The proposed solution is an:

> **Interactive Virtual Laboratory capability integrated into the Learner-Centred Digital Education and Knowledge Platform.**

The Virtual Laboratory will provide digital environments where learners can actively perform practical scientific activities rather than only reading about or watching experiments.

The learner should be able to:

- discover an experiment;
- understand its purpose;
- prepare;
- select equipment;
- interact with materials;
- manipulate experimental variables;
- perform procedures;
- observe scientifically modelled outcomes;
- take measurements;
- record observations;
- analyse results;
- receive appropriate feedback;
- reflect;
- repeat the experiment;
- demonstrate practical understanding.

---

# 3. Position Within the Main Platform

The Virtual Laboratory is not a separate education ecosystem.

It becomes another major learning capability alongside:

```text
Learner-Centred Education Platform
│
├── Curriculum
├── Library
├── Learning
├── Practice
├── Assessment
├── Learner Progress
├── AI
├── Organisations / Coaching
└── Virtual Laboratory
```

The learner remains the conceptual centre.

---

# 4. Learner-Centred Solution Model

A learner may use the Virtual Laboratory:

```text
Independently
```

or through:

```text
School
Tutor / Coach
Educational Programme
Study Group
Formal Assessment
```

Therefore the solution must not require a school before a learner can access an otherwise available experiment.

---

# 5. Core Practical Learning Experience

The desired practical journey is:

```text
Discover
   ↓
Prepare
   ↓
Select
   ↓
Perform
   ↓
Observe
   ↓
Measure
   ↓
Record
   ↓
Analyse
   ↓
Explain
   ↓
Reflect
   ↓
Receive Feedback
   ↓
Repeat / Complete
```

---

# 6. Experiment Catalogue

The solution will provide an organised experiment catalogue.

Experiments may be discoverable by:

- subject;
- topic;
- concept;
- learning outcome;
- level;
- difficulty;
- mode;
- teacher assignment;
- tutor assignment;
- learner recommendation.

Example:

```text
Chemistry
   ↓
Acids and Bases
   ↓
Neutralisation
   ↓
Titration Experiment
```

---

# 7. Experiment Preparation

Before entering an experiment, learners should be able to understand relevant preparation information such as:

- objective;
- learning outcomes;
- relevant theory;
- apparatus;
- materials;
- safety;
- prior knowledge;
- estimated duration.

The amount of information shown may depend on the experiment mode.

---

# 8. Experiment Modes

The solution should support several ways to use the same experiment.

## 8.1 Guided Mode

The learner receives structured guidance.

Suitable for learning a new procedure.

---

## 8.2 Practice Mode

The learner can repeat an experiment without formal grading.

Purpose:

```text
Practice
   ↓
Feedback
   ↓
Repeat
   ↓
Improve
```

---

## 8.3 Independent Mode

The learner receives the objective and available resources but must make more of the procedural decisions.

---

## 8.4 Assessment Mode

The experiment operates under controlled assessment rules.

Available help may be restricted.

---

## 8.5 Exploration Mode

A future mode may permit more open experimentation within scientifically supported boundaries.

---

# 9. Interactive Laboratory Workspace

The learner should interact with practical elements such as:

- beakers;
- flasks;
- test tubes;
- burettes;
- pipettes;
- measuring cylinders;
- thermometers;
- balances;
- materials;
- chemicals;
- other experiment-specific equipment.

Potential interactions may include:

```text
Select
Move
Place
Pour
Measure
Transfer
Mix
Heat
Cool
Stir
Filter
Connect
Observe
Record
```

Only meaningful actions for the current experiment should be supported.

---

# 10. 2D-First Implementation

The initial solution should use a:

> **2D-first interaction model.**

Reasons include:

- easier operation on ordinary devices;
- better low-bandwidth support;
- lower asset size;
- simpler development;
- easier testing;
- stronger mobile/tablet support;
- faster iteration;
- reduced GPU requirements.

3D should be introduced selectively only when it meaningfully improves learning.

---

# 11. Scientific Simulation

The Virtual Laboratory will include scientifically defined experiment behaviour.

The central architecture is:

```text
Current Experiment State
        +
Learner Action
        +
Scientific Variables
        ↓
Scientific Model
        ↓
New Experiment State
        ↓
Observable Effects
```

---

# 12. Experiment-Specific Scientific Models

The initial product should not attempt to simulate every possible scientific reaction.

Instead, each supported experiment or experiment family may contain a validated model defining:

- variables;
- allowed actions;
- state transitions;
- expected outcomes;
- measurement behaviour;
- failure states;
- safety behaviour.

This provides a manageable path to scientific reliability.

---

# 13. Scientific Authority

The simulation engine/model determines what happens scientifically.

The authority chain is:

```text
Learner Action
      ↓
Scientific Model
      ↓
Simulation Result
```

The system must not use generative AI to invent the result.

---

# 14. Observable Scientific Effects

Depending on the experiment, learners may observe effects such as:

- colour changes;
- precipitate formation;
- gas production;
- temperature changes;
- state changes;
- movement;
- volume changes;
- other scientifically relevant behaviour.

---

# 15. Measurement

Learners should use virtual instruments to obtain measurements.

Examples:

- mass;
- volume;
- temperature;
- time;
- concentration;
- pressure;
- electrical measurements in future Physics experiments.

Measurements should use appropriate units.

---

# 16. Observation Recording

The solution should allow learners to personally record observations.

For example:

```text
"The solution changed from colourless to pink."
```

The learner's written observation must remain distinct from the simulation's internal scientific state.

---

# 17. Practical Notebook

Each learner attempt should provide a practical-learning record.

Potential sections include:

```text
Aim
Apparatus
Materials
Procedure
Observations
Measurements
Calculations
Analysis
Conclusion
Reflection
```

The notebook should remain associated with the learner's experiment attempt.

---

# 18. Learning Through Mistakes

The system should allow appropriate mistakes.

Examples:

- wrong apparatus;
- incorrect measurement;
- wrong quantity;
- incorrect order;
- unsafe procedure;
- failed experiment.

A mistake may produce:

```text
Scientific Consequence
+
Educational Feedback
```

rather than simply:

```text
Action rejected
```

where the experiment model permits it.

---

# 19. Safety Learning

The Virtual Laboratory can safely demonstrate why some actions are dangerous.

Example:

```text
Unsafe Action
      ↓
Simulated Consequence
      ↓
Explanation
```

The goal is to teach safety rather than merely disable every incorrect action.

---

# 20. Experiment Attempts

Every practical session should be represented as a distinct attempt.

An attempt should preserve enough information to answer:

- which experiment?
- which version?
- which learner?
- which mode?
- when did it occur?
- what observations were recorded?
- what measurements were taken?
- what result was reached?

---

# 21. Repeated Practice

Where the mode permits it, learners should be able to repeat experiments.

The system should support:

```text
Attempt 1
   ↓
Feedback
   ↓
Attempt 2
   ↓
Comparison
   ↓
Improvement
```

---

# 22. Experiment Versioning

Experiments should be versioned.

If a published experiment changes significantly:

```text
Version 1
   ↓
New Scientific / Educational Change
   ↓
Version 2
```

Historical learner attempts should continue to point to Version 1.

This is essential for reproducibility.

---

# 23. Scientific Validation

Experiments should not be published merely because they function technically.

They must undergo scientific validation.

Review should consider:

- scientific assumptions;
- formulas;
- reactions;
- expected outcomes;
- units;
- measurement behaviour;
- safety;
- state transitions.

---

# 24. Educational Validation

Experiments should also undergo educational review.

Review should consider:

- curriculum alignment;
- learner level;
- learning objective;
- terminology;
- complexity;
- clarity;
- feedback;
- assessment suitability.

---

# 25. Experiment Governance

Target lifecycle:

```text
DRAFT
   ↓
REVIEW
   ↓
SCIENTIFICALLY VALIDATED
   ↓
EDUCATIONALLY VALIDATED
   ↓
APPROVED
   ↓
PUBLISHED
   ↓
SUPERSEDED / ARCHIVED
```

This protects learners from uncontrolled experimental content.

---

# 26. Curriculum Integration

Experiments should connect to the existing Curriculum module in Knowledge Service.

Conceptually:

```text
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

Curriculum module in Knowledge Service remains authoritative for curriculum structure.

---

# 27. Library Integration

Experiments may link to appropriate educational resources.

Examples:

```text
Experiment
   ├── Preparation Reading
   ├── Diagram
   ├── Textbook Section
   ├── Revision Resource
   └── Supporting Explanation
```

Library module in Knowledge Service remains authoritative for resource metadata and access.

---

# 28. Learning Integration

The Learning Service may use experiments within:

- learning goals;
- assigned learning;
- revision;
- guided pathways;
- recommendations.

The Virtual Laboratory should not duplicate general learning-planning functionality.

---

# 29. Assessment Integration

Laboratory practical work may support formal assessment.

The responsibility split should be:

```text
Laboratory Service
→ Owns Experiment Attempt
→ Owns Observation
→ Owns Measurement
→ Owns Practical Evidence
```

while:

```text
Assessment module in Learning Service
→ Owns Official Assessment
→ Owns Submission
→ Owns Marking
→ Owns Result
```

where the experiment is used for formal assessment.

---

# 30. Learner Progress Integration

Meaningful practical evidence should flow to Learner Progress.

Potential evidence includes:

- completion;
- measurement evidence;
- procedure evidence;
- assessment evidence;
- analysis;
- reflection.

The relationship is:

```text
Laboratory Evidence
      ↓
Learner Progress
      ↓
Interpretation
```

The Laboratory does not directly decide global mastery.

---

# 31. Teacher Support

Teachers may eventually be able to:

- discover experiments;
- assign practicals;
- review learner attempts;
- view observations;
- inspect measurements;
- provide feedback;
- use practical work in assessment.

Teacher access must follow the main platform's organisation/relationship permissions.

---

# 32. Tutor and Coach Support

Private tutors or coaches may also use practical activities where authorised.

A tutor relationship should not require creation of a fake school.

Example:

```text
Learner
   ↕
Mathematics / Chemistry Tutor
   ↓
Assigned Practical
```

The tutor only receives access permitted by the relationship scope.

---

# 33. AI Learning Assistant

The existing platform AI Service may support Laboratory learning.

Potential capabilities:

- explain experiment;
- explain apparatus;
- simplify terminology;
- explain observation;
- explain measurement;
- provide hints;
- ask guiding questions;
- connect theory to the experiment;
- help the learner reflect.

---

# 34. AI and Scientific Authority Separation

This separation must always remain:

```text
Scientific Model
      ↓
Simulation
      ↓
Outcome
      ↓
AI Explanation
```

Never:

```text
AI
 ↓
Simulation Truth
```

---

# 35. RAG Grounding

Laboratory AI should use trusted context such as:

- current experiment version;
- simulation state;
- curriculum concepts;
- approved Library resources;
- validated scientific references.

This reduces unsupported explanations.

---

# 36. Assessment AI Policy

When practical activities are formal assessments, AI assistance may be controlled through policies such as:

```text
AI_ALLOWED
AI_HINTS_ONLY
AI_EXPLANATION_AFTER_SUBMISSION
AI_DISABLED
```

---

# 37. Technical Integration Direction

The future technical architecture is expected to use:

```text
Next.js
   ↓
API Gateway
   ↓
Laboratory Service
```

with:

```text
PostgreSQL
Kafka
Object Storage
```

as supporting infrastructure.

Detailed design belongs to later documents.

---

# 38. Single Laboratory Service Initially

The first implementation should use:

```text
laboratory-service
```

with internal modules.

Do not immediately create:

```text
apparatus-service
material-service
experiment-service
measurement-service
simulation-service
```

unless future scale or technical constraints justify separation.

---

# 39. Internal Capability Areas

The future Laboratory Service may contain modules such as:

```text
Experiment
Experiment Version
Authoring
Apparatus
Material
Variable
Procedure
Scientific Model
Simulation
Session
Attempt
Observation
Measurement
Experimental Data
Analysis
Reflection
Evidence
Governance
```

---

# 40. Simulation Service Future Option

A dedicated simulation execution service may be introduced later only if:

- simulation becomes computationally heavy;
- a special runtime is required;
- independent scaling becomes necessary;
- GPU processing becomes necessary;
- isolation is operationally valuable.

It is not an initial requirement.

---

# 41. Low-Bandwidth Design

The solution should minimise:

- large initial downloads;
- unnecessary 3D assets;
- excessive network chatter;
- dependency on continuous high-speed connectivity.

Resources should be loaded progressively.

---

# 42. Offline Future

Offline Laboratory packages may eventually be valuable.

However, offline simulation introduces complexities including:

- package versioning;
- local state;
- synchronisation;
- trusted evidence;
- conflict resolution.

Therefore offline should follow a stable online implementation.

---

# 43. Initial Chemistry Focus

The first implementation should use Chemistry to validate the practical-learning architecture.

Initial experiments should be selected based on:

- curriculum importance;
- scientific clarity;
- manageable simulation complexity;
- observable results;
- useful measurements;
- strong educational value.

---

# 44. Initial Experiment Quantity

Recommended:

```text
3–5 validated experiments
```

rather than a large catalogue.

These experiments should test different aspects of the engine.

For example, the set might include experiments involving:

- measurement;
- reaction;
- heating;
- colour change;
- gas formation;
- titration.

The exact experiments should be selected through curriculum and scientific review.

---

# 45. Product Evolution

The solution should evolve approximately as:

```text
Core Experiment Runtime
       ↓
First Validated Experiment
       ↓
Small Chemistry Catalogue
       ↓
Guided / Practice Modes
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
Additional Science Subjects
```

---

# 46. Future Physics

Physics may introduce models involving:

- motion;
- force;
- electricity;
- circuits;
- waves;
- optics;
- heat.

The same experiment/attempt/evidence architecture should be reused where appropriate.

---

# 47. Future Biology

Biology practicals may introduce:

- microscopy;
- specimens;
- classification;
- physiological models;
- observation-based practical work.

---

# 48. Future Agriculture

Agriculture may introduce:

- soil;
- plant experiments;
- measurement;
- agricultural processes;
- field-practical simulations.

---

# 49. Selective 3D Future

3D may be introduced where spatial manipulation has strong educational value.

The decision should be:

```text
Educational Benefit
      >
Performance + Development Complexity
```

---

# 50. Virtual Reality and Augmented Reality

VR/AR remain long-term possibilities.

They are not required for the initial Virtual Laboratory.

---

# 51. Success Criteria

The solution should eventually demonstrate that:

1. learners can perform meaningful practical actions;
2. experiment results follow validated scientific rules;
3. observations and measurements are first-class learning data;
4. learners can make and learn from mistakes;
5. experiments can be repeated;
6. practical evidence can contribute to broader learning progress;
7. educators can appropriately support practical learning;
8. AI helps learners without becoming scientific authority;
9. the platform works on realistic devices;
10. Virtual Laboratory complements physical laboratory learning.

---

# 52. Solution Constraints

The solution must not become:

- a replacement for physical laboratories;
- a replacement for science teachers;
- an unrestricted research simulation environment;
- an AI-generated scientific world;
- a separate identity platform;
- a school-only capability;
- a large collection of visually impressive but scientifically weak animations.

---

# 53. Core Architectural Direction

The conceptual architecture remains:

```text
Trusted Educational Context
         +
Validated Experiment
         +
Learner Action
         ↓
Scientific Simulation
         ↓
Observation / Measurement / Evidence
         ↓
Learning / Assessment / Progress
```

AI sits alongside this process as an educational assistant.

---

# 54. Final Solution Principle

The Virtual Laboratory should be built according to this priority:

```text
Scientific Correctness
       +
Educational Value
       +
Learner Interaction
       +
Accessibility
       ↓
Useful Practical Learning
```

The system should begin small and trustworthy.

> **Build a few excellent experiments first, prove that learners can genuinely learn from them, and expand the Laboratory only when educational value justifies the next level of complexity.**