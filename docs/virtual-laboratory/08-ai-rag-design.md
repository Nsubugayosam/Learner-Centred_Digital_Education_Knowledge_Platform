# VIRTUAL LABORATORY

## AI & Retrieval-Augmented Generation Design

**Document:** AI & RAG Design  
**Document Number:** 08  
**Version:** 1.0  
**Status:** AI Integration Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform  
**AI Runtime:** Existing Python `ai-service`  
**Laboratory Owner:** `laboratory-service`

---

# 1. Purpose

This document defines how AI shall support learning inside the Virtual Laboratory.

It establishes:

- AI responsibilities;
- AI boundaries;
- experiment context;
- RAG sources;
- retrieval authorization;
- scientific grounding;
- prompt construction;
- learner assistance;
- assessment restrictions;
- privacy;
- safety;
- evaluation;
- failure handling.

The most important principle is:

> **AI explains scientific truth; AI does not create scientific truth.**

---

# 2. Reuse Existing AI Service

The Virtual Laboratory shall reuse the wider platform's:

```text
ai-service
```

It shall not initially create:

```text
laboratory-ai-service
```

or a separate Laboratory model stack.

This keeps:

- prompts;
- model providers;
- RAG;
- security;
- evaluation;
- cost controls;
- observability;

within the established AI architecture.

---

# 3. AI Role

The AI assistant may help learners:

- understand an experiment;
- understand apparatus;
- understand scientific terminology;
- receive hints;
- reason through observations;
- understand measurements;
- analyse results;
- connect theory and experiment;
- reflect on mistakes.

---

# 4. AI Non-Authority Rule

AI shall not become authoritative for:

```text
Scientific Outcome
Experiment State
Measurement Truth
Experiment Completion
Official Grade
Global Mastery
```

---

# 5. Scientific Authority Flow

The correct architecture is:

```text
Learner Action
      ↓
Scientific Model
      ↓
Simulation State
      ↓
AI receives trusted context
      ↓
AI explains
```

---

# 6. Prohibited Architecture

Do not use:

```text
Learner Action
      ↓
Prompt:
"What should happen scientifically?"
      ↓
LLM
      ↓
Simulation Outcome
```

This would make scientific behaviour probabilistic and untrustworthy.

---

# 7. AI Interaction Modes

Potential Laboratory AI modes include:

```text
EXPLAIN_EXPERIMENT
EXPLAIN_APPARATUS
EXPLAIN_PROCEDURE
EXPLAIN_OBSERVATION
EXPLAIN_MEASUREMENT
HINT
GUIDED_REASONING
CHECK_ANALYSIS
CONNECT_THEORY
REFLECTION_PROMPT
```

---

# 8. Explain Experiment

A learner may ask:

> What is this experiment trying to show?

AI may combine:

- experiment objectives;
- curriculum concepts;
- approved supporting resources.

---

# 9. Explain Apparatus

A learner may ask:

> What is a burette used for?

AI may provide a curriculum-appropriate explanation grounded in approved information.

---

# 10. Explain Observation

Example:

> Why did bubbles form?

AI must first receive the actual trusted simulation outcome.

The model should not assume bubbles existed unless simulation state indicates they did.

---

# 11. Explain Measurement

Example:

> Why is this temperature increasing?

AI may use:

- current simulation state;
- experiment context;
- scientific references;

to explain.

---

# 12. Hints

Hints should support learning rather than immediately reveal all steps.

Possible progression:

```text
Observation Prompt
      ↓
Conceptual Hint
      ↓
More Specific Hint
      ↓
Direct Guidance
```

depending on mode.

---

# 13. Guided Reasoning

AI may ask questions such as:

```text
What changed after you added the reagent?
What does that suggest about the reaction?
Which variable are you measuring?
```

This encourages learner reasoning.

---

# 14. Check Analysis

AI may review learner analysis and identify:

- accurate scientific statements;
- unsupported conclusions;
- possible misconceptions;
- missing relationships.

This does not become an official assessment result automatically.

---

# 15. Reflection Support

AI may ask:

```text
What would you do differently next time?
Why was your measurement different?
Which step had the greatest effect?
```

---

# 16. Experiment Context

The Laboratory may provide AI with controlled context such as:

```text
experimentId
experimentVersionId
scientificModelVersionId
mode
current stage
recent relevant action
trusted observable effects
trusted measurements
learner question
```

---

# 17. Context Minimisation

The AI should receive only context required for the current request.

Do not automatically send:

- full learner history;
- unrelated assessment data;
- unrelated AI conversations;
- unrelated organisation data.

---

# 18. RAG Purpose

RAG is used to ground explanations in trusted educational knowledge.

Conceptually:

```text
Learner Question
      ↓
Access / Context Filter
      ↓
Retrieval
      ↓
Approved Sources
      ↓
Prompt
      ↓
AI Response
```

---

# 19. Approved Source Types

Potential Laboratory RAG sources include:

```text
Published Experiment Version
Curriculum Concepts
Approved Library Resources
Validated Scientific References
Teacher-Approved Resources
```

---

# 20. Experiment Version as Source

AI should use the exact experiment version associated with the attempt.

Example:

```text
Attempt
→ Experiment Version 2
```

AI should not silently use Version 3 instructions.

---

# 21. Scientific Model Metadata

AI may receive explanatory metadata about the scientific model.

This metadata is distinct from the model executable itself.

Example:

```text
The reaction produces carbon dioxide under these configured conditions.
```

---

# 22. Curriculum Retrieval

The AI service may retrieve:

- relevant concept;
- prerequisite concept;
- learning outcome;
- approved explanation.

Curriculum module in Knowledge Service remains authoritative.

---

# 23. Library Retrieval

The AI service may retrieve:

- textbook section;
- article;
- approved diagram description;
- learning resource.

Library access rules still apply.

---

# 24. Retrieval Authorization

Authorization filtering must occur before retrieved content reaches the AI model.

For example:

```text
Teacher-only Answer Guide
      ↓
Learner Search
      ↓
Removed
      ↓
Not included in prompt
```

---

# 25. Retrieval Metadata

Indexed chunks should retain metadata such as:

```text
sourceType
sourceId
sourceVersion
experimentId
experimentVersionId
conceptId
title
accessClassification
publicationStatus
```

---

# 26. Published Content Requirement

Normal learner-facing RAG should prefer:

```text
APPROVED
PUBLISHED
```

sources.

Draft or unvalidated experiment content should not automatically be indexed for learners.

---

# 27. Indexing Events

AI indexing may react to meaningful events such as:

```text
ExperimentPublished
ExperimentArchived
ResourcePublished
CurriculumPublished
```

---

# 28. Archived Experiment

When an experiment is archived:

- learner discovery may stop;
- new AI retrieval may exclude it;
- historical attempt explanations may still require its exact version.

Therefore historical/version retrieval needs careful support.

---

# 29. Prompt Structure

A Laboratory AI prompt may conceptually contain:

```text
System Instructions
      +
Safety / Educational Policy
      +
Experiment Context
      +
Trusted Simulation State
      +
Retrieved Sources
      +
Learner Question
```

---

# 30. Simulation State Priority

If retrieved textual content conflicts with trusted runtime scientific state:

```text
Current Validated Simulation State
```

must not be overwritten by AI inference.

The discrepancy should be handled deliberately.

---

# 31. Grounding State

Responses may use grounding classifications such as:

```text
GROUNDED
PARTIALLY_GROUNDED
INSUFFICIENT_CONTEXT
```

where useful.

---

# 32. Insufficient Context

If the AI does not have enough trusted context:

> It should say so rather than fabricate a scientific explanation.

---

# 33. Hallucination Control

AI testing should deliberately include questions where:

- expected answer is absent;
- current experiment contradicts a generic assumption;
- source access is restricted;
- experiment version differs.

---

# 34. Source Visibility

Where helpful, AI explanations should expose source references.

Example:

```text
Sources:
- Titration Experiment v2
- Acids and Bases concept
- Approved Chemistry Resource
```

---

# 35. Assessment Mode Policy

Formal practical assessments require explicit AI policy.

Possible values:

```text
AI_ALLOWED
AI_HINTS_ONLY
AI_EXPLANATION_AFTER_SUBMISSION
AI_DISABLED
```

---

# 36. AI_DISABLED

If:

```text
mode = ASSESSMENT
policy = AI_DISABLED
```

backend requests for Laboratory AI assistance must be denied.

Hiding the AI button alone is insufficient.

---

# 37. AI_HINTS_ONLY

The AI may provide controlled hints but should avoid direct procedural solutions beyond policy.

---

# 38. AI_EXPLANATION_AFTER_SUBMISSION

During assessment:

```text
No AI support
```

After valid submission:

```text
AI explanation allowed
```

where configured.

---

# 39. Learner Explanation Analysis

Learner reflection or analysis may be processed by AI.

Potential AI output:

```text
Accurate concept
Possible misconception
Missing explanation
Suggested revision
```

---

# 40. Evidence Boundary

AI analysis may contribute:

```text
Candidate Evidence
```

but AI does not write:

```text
Mastery = true
```

directly.

---

# 41. Formal Marking

AI may eventually assist educators in reviewing textual analysis.

However:

- formal grading authority remains Assessment module in Learning Service/human policy;
- high-impact marking must not silently become model-controlled.

---

# 42. AI-Generated Experiment Content

AI may assist authors with drafts in the future.

However, AI-generated:

- procedures;
- safety instructions;
- scientific outcomes;
- model definitions;

must not automatically become published content.

Human scientific and educational review remains required.

---

# 43. AI-Generated Practice

AI may generate follow-up questions related to an experiment.

These remain learning material unless formally reviewed into an authoritative question bank.

---

# 44. Privacy

Laboratory AI requests may contain sensitive educational context.

Do not unnecessarily send:

- learner identity details;
- unrelated progress history;
- organisation secrets;
- private notes;
- full assessment responses.

---

# 45. Private Conversations

Laboratory AI interactions should be private by default.

Teacher/tutor access should not automatically include complete AI conversation history.

---

# 46. Derived Evidence

Where educationally justified:

```text
AI analysis
      ↓
Derived evidence
```

may be shared according to policy without exposing the whole conversation.

---

# 47. External AI Providers

If external model providers are used:

- minimise personal data;
- control provider configuration;
- avoid unnecessary sensitive payloads;
- follow wider platform privacy policy.

---

# 48. Prompt Injection

RAG and user content may contain malicious instructions.

AI architecture should distinguish:

```text
Trusted System Policy
Trusted Experiment Context
Retrieved Content
User Content
```

and not blindly follow instructions embedded in retrieved text.

---

# 49. Tool Access

If AI gains tool-use capabilities, tools must have strict boundaries.

AI should not be allowed unrestricted access to:

- experiment publication;
- grade changes;
- learner permissions;
- scientific-model editing.

---

# 50. AI Failure Isolation

AI is optional to core experiment execution.

Therefore:

```text
AI unavailable
```

must not prevent:

```text
Start Experiment
Perform Experiment
Record Observation
Take Measurement
Complete Experiment
```

---

# 51. Provider Timeout

If the model provider times out:

- return controlled AI failure;
- retain experiment state;
- allow learner to continue practical activity.

---

# 52. Rate Limit

AI provider rate limits should not affect scientific simulation.

---

# 53. Model Abstraction

AI service should continue to use model/provider adapters.

Conceptually:

```text
Laboratory AI Feature
      ↓
AI Application Layer
      ↓
Model Adapter
      ↓
Provider
```

---

# 54. Model Routing

Different AI tasks may eventually use different models.

For example:

```text
Simple Hint
→ lower-cost model

Complex Analysis
→ stronger model
```

This is an AI-service concern.

---

# 55. Prompt Versioning

Prompts used for important Laboratory AI functions should be versionable.

This allows:

- regression evaluation;
- rollout control;
- debugging.

---

# 56. AI Evaluation Dataset

Create controlled evaluation examples such as:

```text
Experiment Context
Learner Question
Expected Key Concepts
Prohibited Claims
Required Sources
```

---

# 57. AI Evaluation Areas

Evaluate:

```text
Scientific Correctness
Grounding
Source Fidelity
Learner-Level Appropriateness
Hint Quality
Hallucination
Safety
Assessment Compliance
Privacy
```

---

# 58. Experiment-Version Evaluation

Test:

```text
Attempt = Experiment Version 2
```

and ensure AI uses Version 2.

---

# 59. Simulation-State Evaluation

Test:

```text
Simulation says no gas formed
```

AI must not claim:

```text
Gas formed
```

because a generic textbook description suggests it might.

---

# 60. Restricted Source Evaluation

Teacher-only content must never appear in learner response merely because semantic retrieval ranks it highly.

---

# 61. Assessment Policy Evaluation

For:

```text
AI_DISABLED
```

the request must fail before model invocation.

---

# 62. Human Educational Review

Educators should evaluate:

- explanation clarity;
- whether hints teach rather than give away;
- terminology;
- learner-level fit.

---

# 63. Human Scientific Review

Science experts should evaluate:

- factual correctness;
- relationship to simulation state;
- explanation of observations;
- scientific limitations.

---

# 64. Regression Evaluation

Run AI regression evaluation when:

- model changes;
- prompts change;
- embeddings change;
- retrieval logic changes;
- source-indexing rules change.

---

# 65. Observability

AI requests should track technical telemetry such as:

```text
request type
latency
provider
model version
prompt version
retrieval latency
grounding status
token usage
```

where appropriate.

---

# 66. Privacy in Telemetry

Do not routinely log complete:

- learner prompts;
- reflections;
- private explanations;
- assessment answers.

---

# 67. AI Cost Monitoring

Track model usage and cost, especially once Laboratory adoption grows.

This may later inform commercial packaging but should not drive educational design prematurely.

---

# 68. Kafka Integration

AI indexing may consume relevant domain events.

AI interactions themselves should not produce a Kafka event for every chat message.

---

# 69. Meaningful AI Events

Possible future meaningful events:

```text
LearnerExplanationAnalysed
```

where a real downstream educational need exists.

---

# 70. No AI Authority Loop

Avoid:

```text
AI suggests learner is weak
      ↓
AI receives that as authoritative mastery
      ↓
AI reinforces same conclusion
```

Progress interpretation must remain independently governed.

---

# 71. Laboratory-Specific AI API

The frontend may use a route such as:

```text
POST /api/v1/ai/explain-experiment
```

or equivalent.

The exact route belongs to the platform AI API design.

---

# 72. Context Request Pattern

Conceptually:

```text
Frontend
 ↓
API Gateway
 ↓
AI Service
      ↓
Authorised Context
      ↓
RAG
      ↓
Model
```

No cross-schema querying.

---

# 73. Final AI Architecture Invariants

1. Laboratory uses existing AI Service.
2. AI does not determine scientific outcomes.
3. AI does not alter trusted simulation state.
4. experiment version is included in relevant AI context.
5. retrieval is authorization-aware.
6. only approved sources should normally ground learner responses.
7. assessment AI policy is backend-enforced.
8. AI does not directly determine mastery.
9. AI failure does not disable experiments.
10. AI conversations are private by default.
11. model/prompt changes require evaluation.
12. scientific and educational review remain necessary.

---

# 74. Final AI Principle

The proper relationship is:

```text
Validated Science
       ↓
Trusted Simulation
       ↓
Learner Experience
       ↓
Grounded AI Assistance
```

not:

```text
AI Guess
   ↓
Scientific Behaviour
```

> **The AI assistant exists to help the learner understand the experiment, not to decide what the experiment scientifically does.**