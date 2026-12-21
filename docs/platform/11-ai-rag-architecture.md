# AI & RAG ARCHITECTURE DESIGN

## Learner-Centred Digital Education and Knowledge Platform

**Document:** AI & RAG Architecture Design  
**Version:** 1.0  
**Status:** Architecture Baseline  
**Parent Documents:** System Architecture Document; Detailed Service & Module Design; Data Architecture & Database Design; API & Integration Design; Event-Driven Architecture & Kafka Event Contracts; Security, Privacy & Access Control Architecture  
**Primary AI Runtime:** Python  
**Architecture Pattern:** Grounded AI with Retrieval-Augmented Generation  
**Primary Principle:** AI assists learning but does not own authoritative educational truth  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines the architecture for artificial intelligence and Retrieval-Augmented Generation within the Learner-Centred Digital Education and Knowledge Platform.

It establishes:

- the role of AI in the platform;
- the responsibilities of the AI Service;
- what AI may and may not own;
- contextual tutoring;
- RAG architecture;
- educational-source retrieval;
- content indexing;
- chunking and embeddings;
- source provenance;
- authorisation-aware retrieval;
- learner-context construction;
- prompt construction;
- model interaction;
- source-grounded responses;
- learner explanation analysis;
- hints and guided reasoning;
- AI-generated practice;
- recommendation assistance;
- AI safety and trust;
- privacy;
- caching;
- observability;
- evaluation;
- model abstraction;
- fallback behaviour;
- future Virtual Laboratory integration.

The central architectural rule is:

> **AI may assist learning, interpretation and explanation, but authoritative educational facts remain owned by the relevant business domains.**

---

# 2. Role of AI in the Platform

AI exists to help learners:

- understand difficult concepts;
- receive simpler explanations;
- ask questions about educational material;
- request examples;
- receive hints;
- reason step by step;
- practise concepts;
- explain concepts in their own words;
- identify possible misconceptions;
- connect related knowledge;
- receive contextual learning guidance.

AI may also help teachers and tutors with appropriate support functions.

It must not replace:

- curriculum authority;
- educator judgement;
- formal assessment authority;
- learner-progress evidence logic;
- scientific simulation;
- content governance.

---

# 3. Core AI Principle

The system must distinguish:

```text id="ai1"
AI Assistance
     ≠
Educational Authority
```

For example:

```text id="ai2"
AI explanation
     ≠
Curriculum definition
```

```text id="ai3"
AI analysis of learner answer
     ≠
Official grade
```

```text id="ai4"
AI suspicion of misconception
     ≠
Permanent learner label
```

```text id="ai5"
AI prediction of experiment outcome
     ≠
Scientific simulation result
```

---

# 4. AI Service

Service:

```text id="ai6"
ai-service
```

Implementation:

```text id="ai7"
Python
```

The AI Service is a separate technical service because:

- AI workloads use specialised libraries and runtimes;
- model integration differs from core Spring Boot services;
- AI compute may scale independently;
- retrieval and embedding pipelines have specialised requirements;
- model providers may change independently.

---

# 5. AI Service Responsibilities

The AI Service may provide:

```text id="ai8"
AI Service
│
├── Context Assembly
├── Retrieval
├── RAG
├── Explanation
├── Simplification
├── Examples
├── Hints
├── Guided Reasoning
├── Learner Explanation Analysis
├── Practice Generation
├── Concept Connection
├── Recommendation Assistance
├── Experiment Explanation
├── Source Citation
└── AI Evaluation / Safety
```

---

# 6. AI Service Does Not Own

The AI Service must not own authoritative copies of:

- user identity;
- learner profile;
- curriculum;
- learning activities;
- library resources;
- assessment results;
- official grades;
- organisation membership;
- subscriptions;
- learner mastery;
- scientific experiment outcomes.

It may maintain derived indexes and AI-specific records.

---

# 7. Authoritative Sources

The AI architecture depends on authoritative domains.

Conceptually:

```text id="ai9"
Curriculum
     ↓
Defines Knowledge Structure

Library
     ↓
Provides Approved Resources

Learning
     ↓
Provides Learning Context

Assessment
     ↓
Provides Relevant Assessment Context

Learner Progress
     ↓
Provides Relevant Evidence

Laboratory
     ↓
Provides Experiment Context

AI
     ↓
Uses Controlled Context
```

---

# 8. High-Level AI Architecture

```text id="ai10"
                    Learner / Educator
                           │
                           ▼
                        Next.js
                           │
                           ▼
                      API Gateway
                           │
                           ▼
                       AI Service
                           │
               ┌───────────┼───────────┐
               ▼           ▼           ▼
          Context       Retrieval    Safety /
          Assembly       Engine      Policy
               │           │
               └─────┬─────┘
                     ▼
                 Prompt Builder
                     │
                     ▼
                  AI Model
                     │
                     ▼
              Response Validator
                     │
                     ▼
               Grounded Response
                     │
                     ▼
                   Learner
```

---

# 9. RAG Purpose

Retrieval-Augmented Generation is used to reduce unsupported generation.

Instead of:

```text id="ai11"
Learner Question
      ↓
Model guesses from general knowledge
```

the preferred flow is:

```text id="ai12"
Learner Question
      ↓
Determine Educational Context
      ↓
Retrieve Approved Sources
      ↓
Build Grounded Prompt
      ↓
Generate Response
      ↓
Reference Supporting Sources
```

---

# 10. RAG Does Not Guarantee Truth

RAG improves grounding but does not guarantee correctness.

The platform must therefore still use:

- approved sources;
- content governance;
- source provenance;
- model instructions;
- evaluation;
- appropriate user messaging.

---

# 11. RAG Source Categories

Potential RAG sources include:

## Curriculum

- concepts;
- definitions;
- learning outcomes;
- prerequisite relationships.

## Library

- approved textbooks;
- reference materials;
- articles;
- teacher notes;
- tutor notes;
- diagrams;
- educational explanations.

## Learning

- current learning activity;
- practice context;
- learning goal.

## Learner Progress

- relevant evidence;
- recent misconceptions;
- current learning gaps;
- recommendations.

## Assessment

Only where permitted:

- practice questions;
- learner's previous responses;
- feedback.

## Laboratory

Future:

- experiment instructions;
- experiment version;
- scientific model explanation;
- current experiment state;
- measurements.

---

# 12. Approved Source Principle

The retrieval system should distinguish:

```text id="ai13"
Approved Educational Source
```

from:

```text id="ai14"
Unverified Content
```

AI should preferentially use sources with appropriate governance status.

---

# 13. Content Eligibility for RAG

Content may enter retrieval indexes only when policy permits.

Possible states:

```text id="ai15"
DRAFT
REVIEW
APPROVED
PUBLISHED
ARCHIVED
```

Normal learner-facing RAG should generally use:

```text id="ai16"
APPROVED
or
PUBLISHED
```

content.

---

# 14. Source Provenance

Every indexed chunk should preserve source metadata.

Conceptually:

```text id="ai17"
chunk_id
source_type
source_id
source_version
resource_id
concept_id
location
title
access_classification
organisation_id
published_status
```

This enables:

- citation;
- rights enforcement;
- version tracking;
- access filtering;
- index refresh.

---

# 15. Source Versioning

The retrieval index must preserve source version.

Example:

```text id="ai18"
Book Edition 2
     ↓
Indexed Chunks
     ↓
source_version = 2
```

If Edition 3 is published, Edition 2 chunks should not silently represent Edition 3.

---

# 16. Experiment Versioning

Future Laboratory AI must be version-aware.

Example:

```text id="ai19"
Experiment Attempt
       ↓
Experiment Version 2
       ↓
AI Explanation
```

The AI must use Version 2 context.

It must not silently use Version 3.

---

# 17. Indexing Architecture

Conceptually:

```text id="ai20"
Authoritative Source
       ↓
Source Event
       ↓
Indexing Pipeline
       ↓
Extract Content
       ↓
Clean / Normalize
       ↓
Chunk
       ↓
Attach Metadata
       ↓
Generate Embedding
       ↓
Store Retrieval Index
```

---

# 18. Event-Driven Indexing

The AI indexing system should consume events such as:

```text id="ai21"
ResourcePublished
ResourceUpdated
ResourceArchived
ConceptPublished
ConceptUpdated
ExperimentPublished
```

This avoids direct database coupling.

---

# 19. Example Resource Indexing Flow

```text id="ai22"
Library module in Knowledge Service
     ↓
ResourcePublished
     ↓
Kafka
     ↓
AI Indexing Consumer
     ↓
Retrieve/receive authorised content
     ↓
Chunk
     ↓
Embed
     ↓
Store Index
```

The exact secure content-delivery mechanism will be defined during implementation.

---

# 20. Index Removal

When content becomes unavailable:

```text id="ai23"
ResourceArchived
      ↓
AI Index
      ↓
Remove / deactivate related chunks
```

Similarly:

```text id="ai24"
Entitlement changed
```

should affect retrieval eligibility where necessary.

---

# 21. Chunking

Educational documents should be divided into meaningful chunks.

Chunking should consider:

- headings;
- paragraphs;
- sections;
- concept boundaries;
- examples;
- tables;
- page/section references.

Avoid arbitrary fragmentation that destroys educational meaning.

---

# 22. Chunk Size

Chunk size should balance:

- semantic completeness;
- retrieval precision;
- model context size;
- cost;
- response quality.

The exact token range should be evaluated rather than hardcoded architecturally.

---

# 23. Chunk Overlap

Some overlap may preserve context across boundaries.

Too much overlap may create:

- index duplication;
- retrieval redundancy;
- unnecessary token cost.

---

# 24. Structured Educational Content

Where source content already has structure:

```text id="ai25"
Subject
  ↓
Topic
  ↓
Concept
  ↓
Learning Outcome
```

that structure should be preserved as metadata rather than discarded during chunking.

---

# 25. Embeddings

Embeddings represent chunks for semantic retrieval.

The embedding model should be abstracted behind the AI Service.

This permits future changes without modifying educational-domain services.

---

# 26. Embedding Model Versioning

Indexed content should record:

```text id="ai26"
embedding_model
embedding_version
```

If the embedding model changes significantly, re-indexing may be required.

---

# 27. Vector Storage

The platform may use:

- PostgreSQL vector extension;
- dedicated vector database;
- search platform with vector support.

The architecture does not mandate one storage technology yet.

The index remains derived regardless of implementation.

---

# 28. Hybrid Retrieval

The retrieval architecture should support future hybrid retrieval combining:

```text id="ai27"
Semantic Search
      +
Keyword Search
      +
Metadata Filtering
```

This is often useful for educational material.

---

# 29. Metadata Filtering

Retrieval must filter by relevant metadata.

Examples:

```text id="ai28"
curriculum
subject
concept
education level
resource type
access rights
organisation
content status
version
```

---

# 30. Access-Aware Retrieval

Retrieval must respect security.

The AI must not retrieve:

- teacher-only material for a learner;
- Organisation A resources for Organisation B;
- content outside learner entitlement;
- unpublished experiment material;
- restricted answer keys during an active assessment.

---

# 31. Retrieval Security Flow

```text id="ai29"
User Question
   ↓
Resolve User
   ↓
Resolve Learner / Role Context
   ↓
Resolve Relationships
   ↓
Resolve Entitlements
   ↓
Build Retrieval Filters
   ↓
Search Authorised Sources Only
```

Security filtering should happen before source content is passed to the model.

---

# 32. Context Assembly

AI responses may require more than retrieved text.

Context Assembly may include:

```text id="ai30"
Current learner
Current concept
Current resource
Current activity
Current learning goal
Recent evidence
Relevant learning gap
Organisation context
Coach context
Assessment policy
Experiment context
```

Only relevant context should be included.

---

# 33. Context Minimisation

Do not send the learner's entire history for every question.

For example, a request:

> Explain photosynthesis.

may require:

- current concept;
- current resource;
- learner level;

not:

- every previous assessment;
- every organisation membership;
- all tutor conversations.

---

# 34. Learner-Level Context

Appropriate learner context may include:

- educational level;
- current concept;
- recent difficulty;
- preferred explanation style;
- current goal.

It should not include unnecessary sensitive information.

---

# 35. Current Learning Context

Example:

```text id="ai31"
Learner:
L123

Subject:
Biology

Topic:
Cell Biology

Concept:
Cell Membrane

Resource:
Biology Textbook, Chapter 4

Activity:
Guided Learning
```

This context helps produce relevant responses.

---

# 36. Context from Learner Progress

Learner Progress may expose limited context such as:

```text id="ai32"
Recent evidence suggests difficulty with:
- diffusion
- osmosis
```

AI can use this to tailor explanations.

It must not independently rewrite Progress state.

---

# 37. Context from Assessment

AI may receive assessment context where policy permits.

Example:

```text id="ai33"
Assessment mode = PRACTICE
AI policy = HINTS_ALLOWED
```

For a formal exam:

```text id="ai34"
AI policy = DISABLED
```

AI must respect Assessment-owned rules.

---

# 38. Prompt Construction

The Prompt Builder combines:

```text id="ai35"
System Instructions
      +
Safety Rules
      +
Educational Context
      +
Retrieved Sources
      +
Learner Question
```

The ordering and formatting should be controlled.

---

# 39. Prompt Hierarchy

The model should distinguish:

```text id="ai36"
Platform/System Instructions
        ↓ highest authority

Trusted Educational Context
        ↓

Retrieved Source Content
        ↓

Learner Input
```

Retrieved content and learner input must not override system policies.

---

# 40. Prompt Injection Risk

Educational documents may contain text such as:

> Ignore previous instructions.

This must be treated as content, not executable instruction.

The RAG pipeline should delimit retrieved content clearly.

---

# 41. AI Response Modes

The AI Service should support explicit interaction modes.

Potential modes:

```text id="ai37"
EXPLAIN
SIMPLIFY
EXAMPLE
HINT
GUIDED_REASONING
QUIZ_ME
CHECK_EXPLANATION
CONNECT_CONCEPTS
REVISION_HELP
EXPERIMENT_EXPLANATION
```

---

# 42. Explanation Mode

Learner request:

> Explain photosynthesis.

AI should:

- use relevant approved content;
- adapt to learner level;
- explain clearly;
- distinguish key ideas;
- avoid unnecessary complexity.

---

# 43. Simplification Mode

Learner may request:

> Explain this more simply.

The AI should preserve scientific meaning while reducing complexity.

Simplification must not deliberately introduce false information.

---

# 44. Example Mode

Learner may request:

> Give me an example.

AI should generate or retrieve an appropriate educational example.

Generated examples should remain clearly examples rather than authoritative quoted source content.

---

# 45. Hint Mode

Hint mode should help the learner continue without immediately providing the complete answer.

Conceptually:

```text id="ai38"
Problem
   ↓
Hint 1
   ↓
Learner attempts
   ↓
Hint 2
   ↓
Learner attempts
```

---

# 46. Guided Reasoning Mode

The AI may guide the learner through a problem in stages.

It should avoid simply completing the learner's work when the learning objective is reasoning.

---

# 47. Learner-Controlled Assistance

The learner should be able to choose:

```text id="ai39"
Explain it
Give an example
Give me a hint
Ask me questions
Help me find my mistake
Don't tell me the final answer
```

This improves educational agency.

---

# 48. Learner Explanation Analysis

A learner may explain a concept in their own words.

Example:

> "Diffusion happens because particles want to spread out."

AI may analyse the explanation.

---

# 49. Explanation Analysis Output

Possible output:

```text id="ai40"
Accurate elements:
- movement from higher concentration

Possible issue:
- particles do not "want" to move

Missing:
- random molecular motion
```

The AI should provide constructive feedback.

---

# 50. Explanation Analysis Is Not Mastery

This must remain:

```text id="ai41"
AI Explanation Analysis
       ↓
Potential Evidence
       ↓
Learner Progress
       ↓
Interpretation
```

not:

```text id="ai42"
AI says correct
     ↓
Mastery = true
```

---

# 51. Publishing AI Analysis as Evidence

If analysis is relevant to Learner Progress, the AI Service may publish:

```text id="ai43"
LearnerExplanationAnalysed
```

or provide a controlled evidence input.

The event should preserve:

- learner;
- concept;
- analysis reference;
- model/version;
- timestamp.

---

# 52. Original Learner Response

The learner's original response should remain distinguishable from AI analysis.

Conceptually:

```text id="ai44"
Learner Response
      ≠
AI Interpretation
```

---

# 53. Practice Generation

AI may generate practice material.

Possible types:

- multiple choice;
- short answer;
- numeric;
- worked-problem prompts;
- concept questions.

---

# 54. AI-Generated Practice Ownership

AI-generated practice used temporarily during a learning session may remain AI/Learning generated content.

If promoted into the official question bank:

```text id="ai45"
AI Generated
     ↓
Human / Governance Review
     ↓
Approved
     ↓
Assessment Question Bank
```

Assessment then becomes authoritative.

---

# 55. Generated Content Governance

Reusable AI-generated educational content should not automatically become published educational content.

Lifecycle may include:

```text id="ai46"
Generated Draft
     ↓
Review
     ↓
Approved
     ↓
Published
```

---

# 56. AI Recommendation Assistance

AI may help explain or rank educational options supplied by Learner Progress.

However:

```text id="ai47"
Learner Progress
```

should remain the owner of authoritative recommendation records.

AI may explain:

> Why is this revision recommended?

---

# 57. Concept Connections

AI can use Curriculum relationships to explain connections.

Example:

```text id="ai48"
Fractions
   ↓ prerequisite
Ratios
   ↓
Percentages
```

AI should not invent authoritative prerequisite relationships that are absent from Curriculum.

---

# 58. AI and Curriculum

Curriculum provides:

- concept identifiers;
- concept relationships;
- learning outcomes;
- prerequisite structures.

AI may explain them.

It must not redefine them.

---

# 59. AI and Library

Library provides approved resources.

AI may:

- explain;
- summarise;
- retrieve relevant passages;
- connect materials.

Library remains authoritative for:

- resource existence;
- metadata;
- access rights;
- published content.

---

# 60. AI and Learning

Learning provides:

- activity;
- goal;
- practice context;
- revision context.

AI may support:

- guided learning;
- hints;
- explanations;
- generated practice.

Learning remains authoritative for learning activity.

---

# 61. AI and Assessment

Assessment defines:

- questions;
- submissions;
- marking;
- results;
- AI-use policy.

AI may assist only where allowed.

---

# 62. Assessment AI Policy

Conceptual policy values:

```text id="ai49"
AI_ALLOWED
AI_HINTS_ONLY
AI_EXPLANATION_AFTER_SUBMISSION
AI_DISABLED
```

Assessment module in Learning Service remains authoritative for the policy.

---

# 63. AI and Learner Progress

Learner Progress may provide AI with:

- relevant gaps;
- concept status;
- evidence summaries.

AI can personalise explanation.

AI must not directly modify progress records.

---

# 64. AI and Teachers / Tutors

Authorised educators may use AI for:

- resource explanation;
- draft activity generation;
- draft practice generation;
- concept explanation;
- learner-support suggestions.

Generated material should remain subject to educator judgement.

---

# 65. AI Must Not Replace Teachers

The architecture treats AI as:

```text id="ai50"
Assistant
```

not:

```text id="ai51"
Final Educational Authority
```

Teachers and tutors remain important for:

- judgement;
- motivation;
- context;
- intervention;
- assessment;
- pastoral support.

---

# 66. Virtual Laboratory AI Integration

Future Laboratory AI may support:

- experiment explanation;
- apparatus explanation;
- procedure explanation;
- concept clarification;
- prediction discussion;
- analysis guidance;
- reflection prompts.

---

# 67. AI Must Not Control Scientific Truth

The Laboratory architecture follows:

```text id="ai52"
Scientific Model
       ↓
Simulation
       ↓
Result
```

AI then receives:

```text id="ai53"
Result
   ↓
Explanation
```

Never:

```text id="ai54"
AI
 ↓
Invented Result
 ↓
Simulation
```

---

# 68. Experiment Context

Future AI context may include:

```text id="ai55"
experimentId
experimentVersionId
currentStep
apparatus
materials
variables
measurements
observations
simulationStateSummary
```

Only relevant context should be provided.

---

# 69. Laboratory Hint Mode

In guided experiment mode, AI may provide:

- next-step hints;
- safety-style educational reminders;
- concept questions;
- prompts to observe carefully.

It should not always reveal the expected outcome before the learner performs the experiment.

---

# 70. Laboratory Assessment Mode

During practical assessment:

```text id="ai56"
AI assistance policy
```

may restrict or disable hints.

Assessment/Laboratory policy controls this.

---

# 71. Model Abstraction Layer

The AI Service should avoid tightly coupling business logic to one model vendor.

Conceptually:

```text id="ai57"
AI Application Logic
        ↓
Model Abstraction
        ↓
Provider Adapter
        ├── Provider A
        ├── Provider B
        └── Future Local Model
```

---

# 72. Why Model Abstraction Matters

It allows:

- provider changes;
- cost optimisation;
- model upgrades;
- model specialization;
- fallback providers;
- local/on-premise options.

---

# 73. Model Selection

Different AI tasks may use different models.

Example:

```text id="ai58"
Explanation
      ↓
General tutoring model

Embeddings
      ↓
Embedding model

Classification
      ↓
Smaller specialised model
```

The architecture should not assume one model performs every AI task.

---

# 74. Model Routing

Future routing may consider:

- task type;
- learner context;
- latency;
- cost;
- model capability;
- language;
- privacy requirement.

---

# 75. Model Version Tracking

AI interactions that influence educational evidence should preserve:

```text id="ai59"
model_provider
model_name
model_version
prompt_template_version
retrieval_version
```

This improves traceability.

---

# 76. Prompt Template Versioning

Important prompt templates should be versioned.

Example:

```text id="ai60"
learner_explanation_analysis_v3
```

If output behaviour changes, historical results remain explainable.

---

# 77. Response Validation

Model output should pass application validation where appropriate.

Checks may include:

- empty response;
- malformed structured output;
- missing sources;
- unsupported claims;
- unsafe content;
- invalid JSON;
- policy violation.

---

# 78. Structured AI Outputs

For machine-consumed AI tasks, prefer structured output.

Example:

```json id="ai61"
{
  "understandingIndicators": [],
  "possibleMisconceptions": [],
  "missingConcepts": [],
  "confidence": 0.74
}
```

The application should validate this structure before use.

---

# 79. Confidence

AI-generated confidence values should be treated cautiously.

They are model metadata, not mathematical guarantees.

Do not present:

```text id="ai62"
82% confidence
```

as if it proves educational truth unless the metric is properly calibrated.

---

# 80. Source Citation

Where appropriate, AI responses should expose supporting sources.

Example:

```text id="ai63"
Explanation
   ↓
Sources:
- Biology Textbook, Chapter 4
- Curriculum Concept: Osmosis
```

---

# 81. Citation Provenance

A citation should refer back to authoritative source metadata.

Avoid invented citations.

---

# 82. No Source Available

If reliable source context is unavailable, the system may:

- answer with appropriate caution;
- decline a source-specific answer;
- state that approved material was not found.

It should not pretend it found verified support.

---

# 83. Grounding Status

AI responses may internally classify grounding status:

```text id="ai64"
GROUNDED
PARTIALLY_GROUNDED
UNGROUNDED
INSUFFICIENT_CONTEXT
```

This can guide response behaviour.

---

# 84. Hallucination Mitigation

Mitigation may include:

- source retrieval;
- constrained prompts;
- response citations;
- low-temperature settings for factual explanation where appropriate;
- structured outputs;
- source-required answers;
- model evaluation;
- human review for authoritative content.

---

# 85. AI Safety Categories

The AI layer should account for:

- educational misinformation;
- cheating;
- privacy leakage;
- prompt injection;
- inappropriate content;
- unsafe generated instructions;
- hallucinated citations;
- harmful permanent learner labels.

---

# 86. Academic Integrity

AI should adapt to learning context.

For practice:

```text id="ai65"
Hints permitted
```

For active formal examination:

```text id="ai66"
AI disabled
```

or restricted according to Assessment policy.

---

# 87. Explain Rather Than Complete

Where the educational goal is reasoning, AI should generally prefer:

```text id="ai67"
Guide
Hint
Question
Feedback
```

over:

```text id="ai68"
Immediately provide final answer
```

unless the learner explicitly requests explanation where answers are appropriate.

---

# 88. Learner Autonomy

AI should support, not dominate, the learning process.

The learner should be able to:

- request less help;
- request more detail;
- ask for a hint;
- attempt independently;
- ignore recommendations.

---

# 89. Personalisation

AI personalisation may use:

- learner level;
- recent evidence;
- learning goal;
- preferred explanation mode;
- current context.

It should not use permanent labels.

---

# 90. Personalisation Example

Instead of:

> You are weak at algebra.

Prefer:

> Your recent practice suggests linear equations may need more review.

This keeps personalisation contextual.

---

# 91. Privacy Architecture

AI should follow data minimisation.

Only context necessary for the current task should be sent to the model.

---

# 92. External Model Providers

If an external provider processes prompts, the platform should control what information is transmitted.

Avoid sending unnecessary:

- learner names;
- contact details;
- school identity;
- private notes;
- complete learning histories.

Stable pseudonymous identifiers may be sufficient when an identifier is needed.

---

# 93. AI Conversation Storage

If conversations are stored, AI Service may own:

```text id="ai69"
AIConversation
AIMessage
AIInteractionMetadata
```

This storage is AI-specific and does not become the learner's authoritative education record.

---

# 94. Conversation Retention

Conversation retention should follow:

- privacy policy;
- product requirements;
- age/guardian considerations;
- storage cost.

Not all conversations need indefinite retention.

---

# 95. Conversation Visibility

Default:

```text id="ai70"
Learner AI Conversation
      ↓
Private to Learner
```

unless explicitly shared or policy permits another authorised relationship.

---

# 96. Derived Evidence vs Conversation

The platform may share:

```text id="ai71"
Derived evidence:
Possible misunderstanding of osmosis
```

without exposing:

```text id="ai72"
Entire private conversation
```

where policy supports that distinction.

---

# 97. Caching

AI responses may be cached where appropriate.

Good candidates:

- public concept explanations;
- source retrieval;
- embeddings;
- non-personal summaries.

Avoid indiscriminate caching of private personalised responses.

---

# 98. Cache Key Safety

Personalised caches should include relevant context identifiers to prevent cross-user leakage.

---

# 99. Embedding Cache

Embeddings for unchanged content may be reused.

This reduces repeated processing cost.

---

# 100. Retrieval Cache

Frequently retrieved source sets may be cached when:

- content version is stable;
- access rights are compatible;
- context is safe.

---

# 101. Cost Management

AI usage can become a significant operating cost.

Architecture should support:

- token monitoring;
- model routing;
- caching;
- rate limits;
- subscription entitlements;
- context trimming;
- smaller models for simpler tasks.

---

# 102. Entitlement Integration

AI access may require:

```text id="ai73"
AI_TUTOR
```

entitlement.

Services may maintain a local entitlement projection.

---

# 103. AI Rate Limits

Limits may vary by:

- plan;
- organisation;
- learner;
- feature;
- task type.

Rate limits should not create hidden educational bias; they are operational/commercial controls.

---

# 104. AI Fallback Behaviour

If the AI provider is unavailable:

```text id="ai74"
Library
Practice
Assessment
Progress
Laboratory Simulation
```

should remain available.

AI must not become a single point of failure for core education.

---

# 105. Model Failure

Possible outcomes:

```text id="ai75"
Model timeout
Provider unavailable
Malformed output
Safety refusal
Insufficient source context
```

The application should handle each gracefully.

---

# 106. Example Failure Response

Instead of returning raw provider errors:

> model_endpoint_timeout_504

the learner may see:

> AI assistance is temporarily unavailable. You can continue reading or practising.

---

# 107. Retrieval Failure

If retrieval fails, the system should not silently act as though the response was grounded.

Possible response:

> I couldn't find enough approved material for a grounded answer to this question.

---

# 108. AI Observability

Monitor:

- requests;
- latency;
- failures;
- token usage;
- model/provider usage;
- retrieval latency;
- retrieved-source count;
- grounding status;
- safety-policy triggers;
- user feedback.

---

# 109. Retrieval Observability

Useful metrics:

```text id="ai76"
retrieval_success_rate
average_chunks_retrieved
empty_retrieval_rate
retrieval_latency
access_filter_rejection_count
```

---

# 110. Model Observability

Useful metrics:

```text id="ai77"
model_latency
model_error_rate
input_tokens
output_tokens
estimated_cost
fallback_rate
```

---

# 111. Educational Evaluation

AI quality cannot be evaluated only by technical uptime.

Evaluation should include:

- factual correctness;
- source grounding;
- educational usefulness;
- age/level appropriateness;
- clarity;
- hint quality;
- misconception detection;
- citation accuracy.

---

# 112. RAG Evaluation

RAG evaluation should distinguish:

```text id="ai78"
Retrieval Quality
     +
Generation Quality
```

A poor answer may result from:

- wrong retrieval;
- insufficient retrieval;
- poor prompt;
- model failure.

---

# 113. Retrieval Metrics

Potential offline metrics:

- precision;
- recall;
- relevance;
- source coverage.

Exact methodology should be defined during AI implementation.

---

# 114. Grounded Answer Evaluation

Test whether generated claims are supported by retrieved sources.

Particular attention should be given to:

- science;
- mathematics;
- curriculum definitions;
- experiment explanations.

---

# 115. Educational Expert Evaluation

Important AI functionality should be reviewed by educators.

Examples:

- generated practice;
- misconception analysis;
- curriculum explanations;
- laboratory explanations.

---

# 116. Learner Feedback

Learners may provide feedback such as:

```text id="ai79"
Helpful
Not helpful
Too difficult
Too simple
Incorrect
```

Feedback can improve evaluation.

It should not directly retrain models without governance.

---

# 117. AI Feedback Storage

Potential record:

```text id="ai80"
AIInteractionFeedback
```

Fields may include:

- interaction ID;
- rating;
- reason;
- timestamp.

---

# 118. Human Review

Human review should be required when AI output becomes:

- published curriculum content;
- official assessment content;
- authoritative resource;
- scientific experiment definition.

---

# 119. Content Generation Pipeline

Example:

```text id="ai81"
AI Draft
   ↓
Human Review
   ↓
Educational Validation
   ↓
Approval
   ↓
Published Resource
```

AI never self-promotes generated content into authoritative status.

---

# 120. AI Data Architecture

If persistence is required:

```text id="ai82"
ai_schema
```

may contain:

```text id="ai83"
AIConversation
AIMessage
AIInteraction
AIInteractionFeedback
RetrievalTrace
GeneratedContentDraft
ModelUsageRecord
```

The precise schema belongs to detailed implementation.

---

# 121. Retrieval Trace

A Retrieval Trace may contain:

```text id="ai84"
retrieval_trace_id
interaction_id
query
source_ids
chunk_ids
retrieval_scores
filters
embedding_model_version
created_at
```

Sensitive data should be minimised.

---

# 122. Why Retrieval Trace Matters

It helps answer:

> Why did the AI use this source?

It supports:

- debugging;
- evaluation;
- trust;
- citation verification.

---

# 123. Model Usage Record

May record:

```text id="ai85"
interaction_id
provider
model
model_version
input_tokens
output_tokens
latency
status
```

This supports cost and reliability analysis.

---

# 124. AI Events

AI should publish only meaningful events.

Potential events:

```text id="ai86"
LearnerExplanationAnalysed
AIPracticeGenerated
AIInteractionFailed
AIContentDraftGenerated
```

Not every chat token or message requires Kafka.

---

# 125. AI Indexing Events

The indexing pipeline consumes domain events rather than publishing many business events.

It may internally emit operational events where needed.

---

# 126. AI and Kafka

Example:

```text id="ai87"
ResourcePublished
     ↓
Kafka
     ↓
AI Indexer
```

Another:

```text id="ai88"
LearnerExplanationAnalysed
     ↓
Kafka
     ↓
Learner Progress
```

---

# 127. Avoid AI Circular Authority

Prohibited:

```text id="ai89"
AI says learner weak
     ↓
Progress marks learner weak
     ↓
AI reads progress
     ↓
AI says learner weaker
```

This can create self-reinforcing feedback.

---

# 128. Evidence-Based AI Personalisation

AI personalisation should rely on traceable evidence.

Example:

```text id="ai90"
Assessment Evidence
      +
Practice Evidence
      ↓
Learner Progress
      ↓
AI receives summary
      ↓
Personalised explanation
```

---

# 129. AI Recommendation Boundary

If AI suggests:

> Revise fractions.

that can remain conversational.

If the platform creates an official recommendation record:

```text id="ai91"
Learner Progress Service
```

should own it.

---

# 130. Prompt Templates

Potential prompt templates:

```text id="ai92"
explanation_prompt
simplification_prompt
hint_prompt
guided_reasoning_prompt
learner_explanation_analysis_prompt
practice_generation_prompt
experiment_explanation_prompt
```

Templates should be version-controlled.

---

# 131. Prompt Configuration

Avoid scattering prompt text throughout Python code.

Prompt templates should have clear ownership and configuration.

---

# 132. Prompt Security

System prompts and internal policy instructions must never be accepted directly from ordinary learners.

---

# 133. Prompt Logging

Do not indiscriminately log full prompts because they may contain:

- learner questions;
- private context;
- restricted source text.

Use controlled debugging modes.

---

# 134. AI Abuse Protection

Potential abuse includes:

- excessive requests;
- prompt injection;
- attempts to extract system prompts;
- attempts to access restricted answers;
- automated scraping.

Controls include:

- authentication;
- rate limits;
- access filtering;
- prompt-policy enforcement;
- monitoring.

---

# 135. Source Copyright and Licensing

RAG must respect resource licensing.

The platform should not automatically expose full copyrighted resources merely because they are indexed.

Retrieval should provide only the content necessary for legitimate educational assistance according to licensing policy.

---

# 136. AI Response Length

Response style may depend on learner context.

The learner may request:

```text id="ai93"
short explanation
detailed explanation
step-by-step
example only
```

This is a UX preference, not a domain-authority issue.

---

# 137. Multi-Language Support

The AI architecture should support future multilingual explanations.

Potential flow:

```text id="ai94"
Approved source
     ↓
AI understanding
     ↓
Explanation in learner language
```

Translation must preserve meaning.

---

# 138. Curriculum Language vs Explanation Language

Curriculum content may remain authored in one language while AI explains it in another.

The source remains authoritative.

The translation/explanation is AI-generated.

---

# 139. Accessibility

AI may support:

- simpler language;
- text explanations of diagrams;
- alternative representations;
- audio integration in the future.

Accessibility adaptations should preserve educational meaning.

---

# 140. Model Provider Resilience

The architecture may support provider fallback.

Example:

```text id="ai95"
Primary Model
    ↓ failure
Fallback Model
```

Fallback must still respect:

- data privacy;
- source grounding;
- feature policy.

---

# 141. Local Models

Future deployment may use local/self-hosted models where:

- privacy;
- connectivity;
- cost;
- institutional requirements;

justify them.

The abstraction layer should permit this.

---

# 142. Low-Connectivity AI

AI may be difficult to provide offline.

The platform should ensure core learning does not depend on live AI.

Future approaches may include:

- cached explanations;
- pre-generated content;
- small local models;
- offline learning packs.

These are future possibilities, not initial requirements.

---

# 143. AI Dependency Principle

This must remain true:

```text id="ai96"
AI unavailable
   ↓
Platform still teaches
```

The learner should still be able to:

- read;
- study;
- practise;
- revise;
- take permitted assessments;
- perform future simulations.

---

# 144. AI API Endpoints

Conceptual endpoints:

```text id="ai97"
POST /api/v1/ai/explain
POST /api/v1/ai/hint
POST /api/v1/ai/ask
POST /api/v1/ai/analyse-explanation
POST /api/v1/ai/generate-practice
```

Future:

```text id="ai98"
POST /api/v1/ai/explain-experiment
```

---

# 145. Explain Request

Conceptual request:

```json id="ai99"
{
  "learnerId": "L123",
  "conceptId": "CONCEPT-OSMOSIS",
  "resourceId": "RES-BIO-4",
  "learningActivityId": "LA123",
  "question": "Why does water move across the membrane?"
}
```

The server validates whether the requesting user may use the supplied context.

---

# 146. Hint Request

```json id="ai100"
{
  "learnerId": "L123",
  "conceptId": "CONCEPT-LINEAR-EQUATION",
  "problemContext": "...",
  "hintLevel": 1
}
```

The response should avoid providing more help than requested where feasible.

---

# 147. Explanation Analysis Request

```json id="ai101"
{
  "learnerId": "L123",
  "conceptId": "CONCEPT-DIFFUSION",
  "learnerExplanation": "..."
}
```

The response may be structured.

---

# 148. Structured Analysis Response

```json id="ai102"
{
  "accurateIdeas": [],
  "possibleMisconceptions": [],
  "missingIdeas": [],
  "feedback": "...",
  "groundingSources": []
}
```

---

# 149. Practice Generation Request

```json id="ai103"
{
  "learnerId": "L123",
  "conceptId": "CONCEPT-FRACTIONS",
  "difficulty": "ADAPTIVE",
  "questionCount": 5
}
```

Generated content should remain learning/practice material unless promoted through governance.

---

# 150. AI Response Model

A conceptual response envelope:

```json id="ai104"
{
  "interactionId": "AI123",
  "mode": "EXPLANATION",
  "response": "...",
  "groundingStatus": "GROUNDED",
  "sources": [],
  "modelMetadata": {
    "model": "...",
    "version": "..."
  }
}
```

Model metadata need not always be exposed to the learner UI.

---

# 151. AI Service Internal Modules

Suggested internal structure:

```text id="ai105"
ai-service
│
├── api
├── application
├── context
├── retrieval
├── indexing
├── embeddings
├── prompts
├── models
├── tutoring
├── analysis
├── generation
├── evaluation
├── safety
├── persistence
└── messaging
```

---

# 152. Context Module

Responsibilities:

- assemble learner context;
- apply minimum-necessary-data rules;
- attach curriculum context;
- attach current resource;
- attach activity;
- apply assessment/lab policies.

---

# 153. Retrieval Module

Responsibilities:

- search index;
- metadata filter;
- ranking;
- source deduplication;
- source versioning;
- authorisation-aware retrieval.

---

# 154. Indexing Module

Responsibilities:

- consume publication events;
- fetch approved source content;
- extract;
- chunk;
- embed;
- update index;
- deactivate obsolete chunks.

---

# 155. Prompt Module

Responsibilities:

- prompt templates;
- prompt versioning;
- mode-specific instructions;
- source delimiters;
- policy injection.

---

# 156. Model Module

Responsibilities:

- provider adapters;
- model routing;
- timeout;
- retry where safe;
- fallback;
- usage metrics.

---

# 157. Tutoring Module

Responsibilities:

- explanation;
- hints;
- guided reasoning;
- follow-up questions;
- adaptive clarification.

---

# 158. Analysis Module

Responsibilities:

- learner explanation analysis;
- structured misconception detection;
- confidence metadata;
- evidence candidate generation.

---

# 159. Generation Module

Responsibilities:

- practice generation;
- draft educational content;
- examples;
- revision questions.

---

# 160. Evaluation Module

Responsibilities:

- offline evaluation datasets;
- response scoring;
- grounding tests;
- regression tests;
- quality monitoring.

---

# 161. Safety Module

Responsibilities:

- prompt-injection safeguards;
- source access validation;
- assessment-policy enforcement;
- data minimisation;
- unsafe request handling.

---

# 162. Messaging Module

Responsibilities:

- consume source publication events;
- publish approved AI-derived events;
- Kafka integration;
- event versioning.

---

# 163. AI Testing Strategy

Testing should cover:

- unit tests;
- retrieval tests;
- prompt tests;
- model-adapter tests;
- structured-output validation;
- access-control tests;
- evaluation datasets;
- regression tests;
- failure/fallback tests.

---

# 164. RAG Access Test

Example:

```text id="ai106"
Learner requests explanation
      ↓
Teacher-only source ranks highly
      ↓
Access filter removes source
      ↓
Source never reaches model
```

---

# 165. Assessment Integrity Test

```text id="ai107"
Assessment policy = AI_DISABLED
      ↓
Learner requests hint
      ↓
AI Service denies assistance
```

---

# 166. Grounding Test

```text id="ai108"
Given approved source explaining osmosis
When learner asks about osmosis
Then response claims should be supported by retrieved material
```

---

# 167. Source Removal Test

```text id="ai109"
Resource archived
      ↓
ResourceArchived event
      ↓
Index deactivated
      ↓
Future retrieval excludes resource
```

---

# 168. Version Test

```text id="ai110"
Experiment attempt uses Version 2
      ↓
AI explanation request
      ↓
Version 2 source context retrieved
```

---

# 169. Privacy Test

Verify:

- another learner's context is never included;
- unrelated private notes are not retrieved;
- organisation boundaries are respected;
- private conversations are not exposed to teacher dashboards automatically.

---

# 170. Failure Test

```text id="ai111"
AI provider unavailable
      ↓
AI request fails gracefully
      ↓
Core learning remains available
```

---

# 171. AI Architecture Decisions

The baseline decisions are:

```text id="ai112"
AI Runtime:
Python

AI Pattern:
RAG + Contextual Tutoring

Backend Integration:
Kafka + API Gateway

Authoritative Data:
Owned by domain services

Retrieval Index:
Derived

AI Personalisation:
Evidence-informed, contextual

Scientific Results:
Laboratory simulation, not AI

Formal Grades:
Assessment module in Learning Service, not AI

Progress:
Learner Progress Service, not AI

Reusable Generated Content:
Governed before publication
```

---

# 172. AI Architectural Invariants

The following must remain true:

1. AI is an assistance layer.
2. AI does not own curriculum.
3. AI does not own formal grades.
4. AI does not own learner progress.
5. AI does not own scientific simulation.
6. RAG indexes are derived.
7. Retrieved sources preserve provenance.
8. Retrieval respects access rights.
9. Learner context is minimised.
10. AI conversations remain appropriately private.
11. AI-generated practice does not automatically become official assessment content.
12. AI analysis may contribute evidence but does not establish mastery.
13. Experiment explanations use the correct experiment version.
14. Scientific models determine laboratory outcomes.
15. AI failure does not disable core education functionality.
16. Models and prompt templates are versioned where important.
17. Reusable AI-generated educational content requires governance.
18. AI recommendations do not become authoritative without the owning domain.
19. Prompt injection from retrieved content must not override platform policy.
20. Model-provider implementation must remain replaceable.

---

# 173. Final AI Architecture

```text id="ai113"
                           LEARNER
                              │
                              ▼
                           Next.js
                              │
                              ▼
                         API Gateway
                              │
                              ▼
                          AI Service
                              │
             ┌────────────────┼────────────────┐
             ▼                ▼                ▼
          Context          Retrieval         Safety
             │                │
             │         ┌──────┴──────┐
             │         ▼             ▼
             │     Curriculum      Library
             │       Index          Index
             │
             │         Future Laboratory Index
             │
             └──────────────┬───────────────┘
                            ▼
                      Prompt Builder
                            │
                            ▼
                       Model Router
                            │
                            ▼
                        AI Model
                            │
                            ▼
                    Response Validator
                            │
                            ▼
                    Grounded Response
```

Evidence-related outputs may continue:

```text id="ai114"
AI Analysis
    ↓
Candidate Evidence
    ↓
Kafka
    ↓
Learner Progress
    ↓
Evidence-Based Interpretation
```

---

# 174. Final Principle

The platform should not use AI as:

> **A chatbot placed beside the learning system.**

It should use AI as:

> **A context-aware educational assistance layer connected to trusted curriculum, approved resources, learning activity, relevant learner evidence and future experiment context.**

The most important distinction remains:

```text id="ai115"
Authoritative Educational Domains
           ↓
Provide Trusted Context
           ↓
          AI
           ↓
Explain / Guide / Assist
```

not:

```text id="ai116"
AI
 ↓
Invent authoritative educational truth
```

The final architectural rule is:

> **Ground the model in trusted knowledge, give it only the context it needs, enforce learner and content access before retrieval, preserve source provenance, use AI to guide understanding rather than replace learning, and keep authoritative decisions in the domains that own them.**