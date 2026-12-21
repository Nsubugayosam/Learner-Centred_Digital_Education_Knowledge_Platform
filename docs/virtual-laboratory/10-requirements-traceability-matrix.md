# VIRTUAL LABORATORY

## Requirements Traceability Matrix

**Document:** Requirements Traceability Matrix  
**Document Number:** 10  
**Version:** 1.0  
**Status:** Architecture and Implementation Traceability Baseline  
**Parent Product:** Learner-Centred Digital Education and Knowledge Platform

---

# 1. Purpose

This document connects Virtual Laboratory requirements to:

- identified educational problems;
- business requirements;
- software requirements;
- domain ownership;
- service implementation;
- APIs;
- Kafka events;
- scientific validation;
- testing;
- roadmap phases.

Its purpose is to ensure that implementation remains traceable to real educational requirements.

---

# 2. Traceability Model

The required relationship is:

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
Verification
```

---

# 3. Requirement Status

Recommended statuses:

```text
PLANNED
IN_PROGRESS
IMPLEMENTED
VERIFIED
DEFERRED
SUPERSEDED
```

---

# 4. Problem Identifiers

| ID | Problem |
|---|---|
| LAB-PS-001 | Learners may have limited access to physical laboratory facilities. |
| LAB-PS-002 | Learners may receive insufficient individual practical experience. |
| LAB-PS-003 | Repeated physical experimentation may be constrained by cost, time and resources. |
| LAB-PS-004 | Practical mistakes may create physical safety or material costs. |
| LAB-PS-005 | Theory knowledge does not necessarily demonstrate practical competence. |
| LAB-PS-006 | Practical-learning evidence may be difficult to capture systematically. |
| LAB-PS-007 | Learners may require practical learning outside normal school laboratory sessions. |
| LAB-PS-008 | Digital simulations may become educationally harmful if scientifically inaccurate. |
| LAB-PS-009 | AI may generate incorrect scientific explanations or outcomes if improperly used. |
| LAB-PS-010 | Practical-learning opportunities may differ significantly between learner environments. |

---

# 5. Business Requirement Identifiers

| ID | Requirement |
|---|---|
| BR-LAB-001 | Eligible learners shall be able to use the Laboratory independently of school membership. |
| BR-LAB-002 | Laboratory shall reuse the existing learner identity. |
| BR-LAB-003 | Scientific models shall determine experiment outcomes. |
| BR-LAB-004 | AI shall not determine scientific outcomes. |
| BR-LAB-005 | Experiments shall undergo scientific validation. |
| BR-LAB-006 | Experiments shall undergo educational validation. |
| BR-LAB-007 | Published experiments shall be versioned. |
| BR-LAB-008 | Historical attempts shall preserve their experiment version. |
| BR-LAB-009 | Learners shall be able to make educationally meaningful mistakes. |
| BR-LAB-010 | Laboratory shall produce practical-learning evidence. |
| BR-LAB-011 | Learner Progress shall interpret broader learning development. |
| BR-LAB-012 | Assessment module in Learning Service shall remain authoritative for formal assessment results. |
| BR-LAB-013 | Educator access shall follow valid educational relationships. |
| BR-LAB-014 | Virtual Laboratory shall complement physical laboratories. |
| BR-LAB-015 | Scientific and educational quality shall take priority over experiment quantity. |

---

# 6. Learner Identity Traceability

## LAB-SR-002 — Existing Learner Identity

| Layer | Mapping |
|---|---|
| Problem | LAB-PS-007 |
| Business | BR-LAB-002 |
| Owner | Learner Service + Laboratory reference |
| Laboratory Data | `learnerId` |
| Service | `laboratory-service` |
| Test | Existing learner reference integration test |

Invariant:

```text
Laboratory Learner
=
Platform Learner
```

No duplicate Laboratory learner identity.

---

# 7. Independent Laboratory Learning

## LAB-SR-003

A learner shall be able to start an eligible experiment without school membership.

| Layer | Mapping |
|---|---|
| Problems | LAB-PS-007, LAB-PS-010 |
| Business | BR-LAB-001 |
| Services | Learner + Laboratory |
| API | Start Experiment Attempt |
| Test | Independent learner Playwright journey |
| Roadmap | Laboratory learner-runtime phase |

Critical test:

```text
learnerId = valid
organisationId = null
      ↓
Experiment starts
```

---

# 8. Experiment Catalogue

## LAB-SR-008

| Layer | Mapping |
|---|---|
| Problems | LAB-PS-001, LAB-PS-007 |
| Business | Practical-access requirements |
| Domain | Experiment |
| Service | Laboratory |
| API | `GET /api/v1/laboratory/experiments` |
| Test | Catalogue API + Playwright |
| Roadmap | Initial Laboratory catalogue |

---

# 9. Experiment Versioning

## LAB-SR-010 / LAB-SR-011

| Layer | Mapping |
|---|---|
| Problem | LAB-PS-008 |
| Business | BR-LAB-007, BR-LAB-008 |
| Domain | ExperimentVersion |
| Service | Laboratory |
| Data | experiment version persistence |
| Test | Version immutability + historical attempt regression |

Invariant:

```text
Published Version
+
Meaningful Change
      ↓
New Version
```

---

# 10. Scientific Model

## LAB-SR-029

| Layer | Mapping |
|---|---|
| Problem | LAB-PS-008 |
| Business | BR-LAB-003, BR-LAB-005 |
| Domain | ScientificModel |
| Service | Laboratory |
| Validation | Scientific review |
| Testing | Scientific regression tests |

---

# 11. Scientific Authority

## LAB-SR-030

Required model:

```text
Learner Action
      ↓
Scientific Model
      ↓
Simulation Outcome
```

| Layer | Mapping |
|---|---|
| Problems | LAB-PS-008, LAB-PS-009 |
| Business | BR-LAB-003, BR-LAB-004 |
| Domain | Scientific Model / Simulation |
| Test | Scientific-model authority test |
| AI Test | AI cannot change state |

---

# 12. Scientific Model Versioning

## LAB-SR-031

| Layer | Mapping |
|---|---|
| Problem | LAB-PS-008 |
| Business | BR-LAB-005, BR-LAB-008 |
| Domain | ScientificModelVersion |
| Test | Historical attempt reproducibility |
| Roadmap | Core scientific runtime |

---

# 13. Scientific Determinism

## LAB-SR-032

For deterministic experiments:

```text
Equivalent Relevant Conditions
      ↓
Equivalent Outcome
```

Verification:

```text
Scientific Unit Tests
Scientific Regression Dataset
```

---

# 14. Controlled Variability

## LAB-SR-033

If randomness is scientifically justified:

| Requirement | Verification |
|---|---|
| bounded variability | unit tests |
| valid distribution/range | scientific review |
| reproducibility where required | seeded regression |

---

# 15. Interaction

## LAB-SR-027 / LAB-SR-028

| Layer | Mapping |
|---|---|
| Problem | LAB-PS-002 |
| Domain | ExperimentAttempt + Simulation |
| API | Attempt action endpoint |
| Frontend | 2D workspace |
| Test | Integration + Playwright |

---

# 16. Observation

## LAB-SR-037 / LAB-SR-038

| Layer | Mapping |
|---|---|
| Problems | LAB-PS-005, LAB-PS-006 |
| Business | Practical observation requirement |
| Domain | Observation |
| Service | Laboratory |
| API | observation endpoint |
| Test | Observation persistence + E2E |

Important invariant:

```text
Learner Observation
≠
Simulation Observable Effect
```

---

# 17. Measurement

## LAB-SR-039

| Layer | Mapping |
|---|---|
| Problem | LAB-PS-005 |
| Domain | Measurement |
| Service | Laboratory |
| API | Measurement endpoint |
| Validation | unit correctness |
| Tests | Scientific + persistence + browser |

---

# 18. Measurement Instrument

## LAB-SR-040

Tests should verify:

```text
Scientific State
      ↓
Instrument Characteristics
      ↓
Learner Measurement
```

where the experiment models instrument precision.

---

# 19. Experimental Data

## LAB-SR-041

| Owner | Laboratory |
|---|---|
| Purpose | Structured practical dataset |
| Uses | Tables, calculations, graphs, analysis |
| Tests | Data-integrity / unit tests |

---

# 20. Practical Notebook

## LAB-SR-042

Composed from:

```text
Observation
Measurement
Calculation
Analysis
Conclusion
Reflection
```

The Notebook is not a separate microservice.

---

# 21. Mistake Handling

## LAB-SR-045

| Problem | LAB-PS-004 |
|---|---|
| Business | BR-LAB-009 |
| Domain | Simulation / Attempt |
| Test | Mistake consequence tests |
| Educational Validation | Required |

---

# 22. Safety

## LAB-SR-046

Potential outcomes:

```text
WARNING
SIMULATED_CONSEQUENCE
PROCEDURE_BLOCKED
ATTEMPT_FAILURE
```

Verification requires:

```text
Scientific Review
+
Educational Review
+
Automated Rule Tests
```

---

# 23. Completion

## LAB-SR-047

Completion may require:

```text
Procedure
+
Observation
+
Measurement
+
Analysis
```

depending on experiment definition.

Invariant:

```text
Completion
≠
Mastery
```

---

# 24. Repeated Practice

## LAB-SR-048

| Problem | LAB-PS-003 |
|---|---|
| Business | Repeated-practice objective |
| Domain | ExperimentAttempt |
| Modes | PRACTICE, potentially GUIDED |
| Test | Repeat-attempt E2E |

---

# 25. Formal Assessment Integration

## LAB-SR-050

Responsibility:

```text
Laboratory
→ Practical Attempt / Evidence

Assessment
→ Formal Result
```

| Test | Cross-domain assessment integration |
|---|---|
| Security | Assessment mode policy |
| Event | experiment completion/evidence as required |

---

# 26. Practical Evidence

## LAB-SR-051

| Layer | Mapping |
|---|---|
| Problem | LAB-PS-006 |
| Business | BR-LAB-010 |
| Domain | PracticalEvidence |
| Owner | Laboratory |
| Consumer | Learner Progress |
| Event | `ExperimentEvidenceRecorded` |

---

# 27. Progress Interpretation

## LAB-SR-052

| Business | BR-LAB-011 |
|---|---|
| Producer | Laboratory |
| Consumer | Learner Progress |
| Integration | Kafka |
| Test | Evidence-to-progress integration |

Invariant:

```text
Laboratory Evidence
≠
Global Mastery
```

---

# 28. Teacher Assignment

## LAB-SR-053

| External authority | Organisation relationship |
|---|---|
| Experiment authority | Laboratory |
| General learning assignment | Learning, where applicable |
| Test | Teacher scoped assignment E2E |

---

# 29. Tutor / Coach Assignment

## LAB-SR-054

Critical test:

```text
Active Chemistry Coaching Relationship
      ↓
Chemistry Experiment Assignment Allowed
```

and unrelated context remains denied.

---

# 30. AI Reuse

## LAB-SR-056

| Owner | existing `ai-service` |
|---|---|
| Laboratory AI microservice | not required |
| Integration | controlled context |
| Test | service integration |

---

# 31. AI Grounding

## LAB-SR-057

Potential grounding context:

```text
Experiment Version
Simulation State
Curriculum Concept
Approved Resource
```

Tests:

```text
RAG Retrieval Test
Experiment Version Test
Source Authorization Test
Grounding Evaluation
```

---

# 32. AI Scientific Restriction

## LAB-SR-058

Required test:

```text
AI Response
      ↓
Cannot mutate
Simulation State
```

---

# 33. AI Assessment Policy

## LAB-SR-059

Possible policy:

```text
AI_ALLOWED
AI_HINTS_ONLY
AI_EXPLANATION_AFTER_SUBMISSION
AI_DISABLED
```

Backend policy tests are mandatory.

---

# 34. AI Failure Isolation

## LAB-SR-060

Test:

```text
AI Provider Unavailable
      ↓
Experiment Still Works
```

---

# 35. Gateway Integration

## LAB-SR-061

| Component | Existing API Gateway |
|---|---|
| Path | `/api/v1/laboratory/**` |
| Testing | Gateway route + auth regression |
| Implementation | Foundation reuse |

---

# 36. Database Ownership

## LAB-SR-062

```text
laboratory-service
      ↓
laboratory_schema
```

---

# 37. Cross-Schema Restriction

## LAB-SR-063

Required architecture test:

```text
laboratory_service_db_user
      ↓
Attempts curriculum_schema
      ↓
DENIED
```

where DB permissions support enforcement.

---

# 38. Object Storage

## LAB-SR-064

Used for:

```text
Images
2D Assets
Media
Future 3D Assets
Large Supporting Files
```

PostgreSQL retains metadata.

---

# 39. Kafka Integration

## LAB-SR-065

Topic:

```text
education.laboratory.events
```

Verification:

```text
Publish
Consume
Version
Idempotency
Retry
DLT
Trace Correlation
```

---

# 40. Transactional Outbox

## LAB-SR-066

Important sequence:

```text
Complete Attempt
      ↓
Commit
      ↓
Outbox Record
      ↓
Publish Kafka Event
```

---

# 41. Consumer Idempotency

## LAB-SR-067

Duplicate event delivery must not create duplicate logical state.

---

# 42. Frontend Integration

## LAB-SR-068

| Frontend | Existing Next.js application |
|---|---|
| Initial experience | integrated |
| Separate Laboratory app | not initially required |

---

# 43. 2D-First

## LAB-SR-069

| Requirement | Initial interactive rendering should favour 2D |
|---|---|
| Reason | Performance/accessibility/complexity |
| Future | Selective 3D |

---

# 44. Responsive Design

## LAB-SR-070

Verification:

```text
Desktop
Tablet
Suitable Mobile
```

through Playwright/Chromium where applicable.

---

# 45. Accessibility

## LAB-SR-071

Test:

- keyboard alternatives;
- focus;
- labels;
- non-drag alternatives;
- appropriate contrast.

---

# 46. Performance

## LAB-SR-072

Validate:

- initial Laboratory bundle;
- asset loading;
- simulation latency;
- attempt persistence;
- concurrent sessions.

---

# 47. Low Connectivity

## LAB-SR-073

Validate behaviour during temporary network interruption.

---

# 48. Offline Future

## LAB-SR-074

Status:

```text
DEFERRED
```

until online runtime is mature.

---

# 49. Observability

## LAB-SR-075

Expected:

```text
OpenTelemetry
      ↓
Jaeger
```

with structured logs and metrics.

---

# 50. Audit

## LAB-SR-076

Audit-worthy examples:

```text
ExperimentPublished
ExperimentArchived
ScientificValidationApproved
EducationalValidationApproved
```

---

# 51. Scientific Testing

## LAB-SR-077

Required:

```text
Known Conditions
      ↓
Expected Outcome
```

using independently reviewed reference cases.

---

# 52. Version Regression

## LAB-SR-078

Test:

```text
Attempt uses Version 1
Version 2 published
      ↓
Attempt still resolves Version 1
```

---

# 53. Playwright

## LAB-SR-079

Critical journey:

```text
Discover
 ↓
Start
 ↓
Interact
 ↓
Observe
 ↓
Measure
 ↓
Analyse
 ↓
Complete
```

Browser:

```text
Chromium
```

initially.

---

# 54. Scientific Governance Traceability

```text
Experiment Authoring
      ↓
Scientific Review
      ↓
Educational Review
      ↓
Approval
      ↓
Publication
```

Traceability must preserve who/what approved the relevant version where governance requires it.

---

# 55. Experiment-to-Curriculum Traceability

```text
Experiment Version
      ↓
Concept ID
      ↓
Learning Outcome ID
```

Curriculum remains authoritative.

---

# 56. Experiment-to-AI Traceability

```text
Attempt
      ↓
Experiment Version
      ↓
AI Context
      ↓
Retrieved Source Versions
      ↓
AI Response
```

This is important for debugging grounded explanations.

---

# 57. Experiment-to-Evidence Traceability

```text
Experiment Attempt
      ↓
Evidence Record
      ↓
Kafka Event
      ↓
Learner Progress
```

The evidence should retain the source attempt.

---

# 58. Experiment-to-Assessment Traceability

Where formal assessment applies:

```text
Assessment ID
      ↓
Experiment Attempt ID
      ↓
Practical Evidence
      ↓
Assessment Result
```

Ownership boundaries remain distinct.

---

# 59. Implementation Phase Matrix

| Laboratory Phase | Main Requirements |
|---|---|
| Preparation | scientific/content governance requirements |
| Foundation | LAB-SR-001–007, 061–067, 075 |
| Experiment Definition | LAB-SR-008–015, 022–025, 029–033 |
| Runtime | LAB-SR-020–040 |
| Notebook / Learning | LAB-SR-041–049 |
| Progress Integration | LAB-SR-051–052 |
| Educator Integration | LAB-SR-053–055 |
| AI | LAB-SR-056–060 |
| Formal Assessment | LAB-SR-019, 050, 059 |
| Accessibility / Scale | LAB-SR-068–074 |
| Advanced Subjects | Later evolution |

---

# 60. Quality Traceability

| Concern | Verification |
|---|---|
| Scientific correctness | expert review + regression |
| Educational suitability | educator review |
| Domain behaviour | unit tests |
| PostgreSQL | integration tests |
| Kafka | integration/contract tests |
| Browser workflow | Playwright + Chromium |
| Dependency security | Grype + NVD |
| Java dependencies | Maven Dependency Tree |
| Tracing | OpenTelemetry + Jaeger |
| Access scope | security tests |
| Experiment versioning | historical regression |

---

# 61. Critical Laboratory Invariants

The following receive strong regression protection:

```text
LAB-SR-003
Independent learner allowed

LAB-SR-010
Experiments versioned

LAB-SR-030
Scientific model owns outcome

LAB-SR-035
No invented result on model failure

LAB-SR-038
Observation ≠ simulation effect

LAB-SR-050
Assessment owns formal result

LAB-SR-052
Progress owns interpretation

LAB-SR-058
AI cannot alter science

LAB-SR-063
No cross-schema SQL

LAB-SR-069
2D-first initial approach
```

---

# 62. Definition of Implemented

A requirement is:

```text
IMPLEMENTED
```

when the software capability exists.

This does not necessarily mean it has completed all validation.

---

# 63. Definition of Verified

A requirement is:

```text
VERIFIED
```

only after applicable:

```text
Software Test
+
Security Test
+
Scientific Validation
+
Educational Validation
```

have been completed.

Not every requirement requires all four, but scientific experiment behaviour normally requires scientific validation.

---

# 64. Scientific Verification Is Distinct

A simulation may be:

```text
Software VERIFIED
```

but not yet:

```text
Scientifically VERIFIED
```

These states must not be confused.

---

# 65. Suggested Experiment Readiness Record

Each experiment may eventually maintain:

```text
Experiment ID:
EXP-CHEM-001

Version:
1

Software Status:
VERIFIED

Scientific Status:
VALIDATED

Educational Status:
VALIDATED

Publication Status:
PUBLISHED

Scientific Regression:
PASS

Playwright:
PASS
```

---

# 66. Orphan Requirement Detection

A requirement with:

```text
No Domain Owner
No Implementation
No Planned Test
```

should be investigated.

---

# 67. Orphan Feature Detection

A major Laboratory feature with no requirement should trigger:

> Why are we building this?

This protects against technology-driven scope creep.

---

# 68. Traceability and Development Tasks

A development ticket may reference:

```text
Implements:
LAB-SR-037
LAB-SR-038

Feature:
Learner Observation Recording
```

---

# 69. Traceability and Bugs

Example:

```text
Bug:
AI changes experiment temperature directly.

Violates:
LAB-SR-030
LAB-SR-058
BR-LAB-003
BR-LAB-004
```

---

# 70. Traceability and ADRs

Potential ADR examples:

```text
ADR-LAB-001
2D-first Laboratory rendering

ADR-LAB-002
One Laboratory Service initially

ADR-LAB-003
Scientific Model is authoritative

ADR-LAB-004
Experiment-specific modelling before universal simulator
```

Only create ADRs when useful; do not duplicate decisions unnecessarily.

---

# 71. Traceability and Phase Notes

When Laboratory implementation begins, phase notes should record:

```text
Requirements Worked On
Experiments Added
Scientific Models Added
Validation Performed
Tests Added
Risks Discovered
Architecture Changes
```

---

# 72. Initial Traceability Milestone

The first verified chain should be:

```text
LAB-SR-008
Experiment Discoverable
      ↓
LAB-SR-020
Attempt Started
      ↓
LAB-SR-027
Learner Action
      ↓
LAB-SR-030
Scientific Outcome
      ↓
LAB-SR-037
Observation
      ↓
LAB-SR-039
Measurement
      ↓
LAB-SR-047
Completion
```

Result:

> A learner can complete one scientifically valid interactive practical experiment.

---

# 73. Second Traceability Milestone

```text
LAB-SR-048
Repeat Attempt
      ↓
Feedback
      ↓
Improved Practical Activity
```

Result:

> Laboratory supports practical learning rather than one-time simulation.

---

# 74. Third Traceability Milestone

```text
LAB-SR-051
Practical Evidence
      ↓
LAB-SR-052
Learner Progress Integration
```

Result:

> Practical work becomes part of the learner's wider development record.

---

# 75. Fourth Traceability Milestone

```text
LAB-SR-053 / 054
Educator Assignment
      ↓
LAB-SR-055
Scoped Review
```

Result:

> Schools and tutors can support practical learning without becoming learner identity owners.

---

# 76. Fifth Traceability Milestone

```text
LAB-SR-056
AI Assistance
      ↓
LAB-SR-057
Grounding
      ↓
LAB-SR-058
Scientific Boundary
```

Result:

> AI helps explain practical science without controlling it.

---

# 77. Sixth Traceability Milestone

```text
LAB-SR-019
Assessment Mode
      ↓
LAB-SR-050
Assessment Integration
      ↓
Formal Practical Result
```

Result:

> Laboratory can participate safely in formal practical assessment.

---

# 78. Final Traceability Principle

Every significant Laboratory capability should preserve the chain:

```text
Educational Problem
       ↓
Requirement
       ↓
Domain Model
       ↓
Implementation
       ↓
Scientific Behaviour
       ↓
Test
       ↓
Validation
       ↓
Learner Value
```

The most important traceability chain remains:

```text
Need for Practical Experience
        ↓
Interactive Experiment
        ↓
Validated Scientific Model
        ↓
Learner Action
        ↓
Observation + Measurement
        ↓
Analysis + Reflection
        ↓
Practical Evidence
        ↓
Learning Progress
```

> **The Virtual Laboratory is complete only when its technical implementation can be traced back to an educational need and its scientific behaviour can be demonstrated to be trustworthy.**


---

# 62. Implementation Status (2026-11-09)

Phase 8 slices 1-5: CHG-061 to CHG-071. Status values follow section 3.

**IMPLEMENTED** means the software exists and its own tests pass. **No requirement here is VERIFIED**,
because verification of an experiment needs scientific and educational review and none has happened
(RISK-027). Requirements not listed are PLANNED.

| Requirement | Status | Where | Note |
|---|---|---|---|
| LAB-SR-001 | IMPLEMENTED | `laboratory-service` security config | JWT from the existing Authentication Service; no credentials of its own |
| LAB-SR-002 | IMPLEMENTED | `learner_projections`, `CurrentLearner` | Attempts carry the platform `learnerId`; no second learner identity |
| LAB-SR-003 | IMPLEMENTED | `AttemptService.startForLearner` | No organisation is consulted anywhere in the service |
| LAB-SR-005 | IMPLEMENTED | `experiment_versions.concept_ids`, `V7__curriculum_concepts_and_notebook.sql`, `StarterCatalogueInitializer` | Linked to starter `Chemistry Foundations` concepts (`30000000-0000-0000-0000-000000000102`..`104`) in `knowledge-service`, with `ConceptPublished` events emitted via `PublicationBackfillService` |
| LAB-SR-008 | IMPLEMENTED | `ExperimentService.published(subject, conceptId, q)`, `Laboratory.tsx` | Catalogue filters by `subject`, `conceptId`, and search term `q`, and renders concept links (`/concepts/{id}`) |
| LAB-SR-009 | IMPLEMENTED | `experiments` | |
| LAB-SR-010 | IMPLEMENTED | `experiment_versions`, `uq_one_published_version` | A published version is immutable; change means a new version |
| LAB-SR-011 | IMPLEMENTED | `experiment_attempts` | Each attempt pins its experiment version and model version |
| LAB-SR-029 | IMPLEMENTED | `model_key`, `model_version` on each version | |
| LAB-SR-030 | IMPLEMENTED | `ScientificModel` | The model is the only source of an outcome |
| LAB-SR-031 | IMPLEMENTED | `ScientificModel.version()` | |
| LAB-SR-032 | IMPLEMENTED | model tests | Each model has a test that identical actions give an identical result |
| LAB-SR-033 | NOT EXERCISED | - | No model uses variability. The requirement applies when one does |
| LAB-SR-037 | IMPLEMENTED | `observations` | The learner's own words, never placed in an event |
| LAB-SR-038 | IMPLEMENTED | `observations` vs `ScientificModel.observable` | Stored separately, so they can never be confused |
| LAB-SR-039 | IMPLEMENTED | `measurements` | Quantity, value and unit, declared by the model through `readings()` |
| LAB-SR-040 | PARTIAL | `measurements.instrument_value` | What the instrument showed is kept beside what the learner wrote, but no instrument error or precision limit is modelled |
| LAB-SR-042 | IMPLEMENTED | `experiment_attempts.analysis`, `AttemptService.notebook`, `Bench.tsx` | Learner calculations and analysis stored in the practical notebook; never sent in Kafka events or AI prompts |
| LAB-SR-043 | IMPLEMENTED | `experiment_attempts.conclusion`, `AttemptService.complete`, `Bench.tsx` | Learner conclusion recorded at completion |
| LAB-SR-044 | IMPLEMENTED | `experiment_attempts.reflection`, `AttemptService.notebook`, `Bench.tsx` | Learner reflection stored privately in the practical notebook; never sent in Kafka events, logs or AI prompts |
| LAB-SR-048 | IMPLEMENTED | `AttemptService.startForLearner`, `Bench.tsx` ("Start another attempt") | Learners can start a new attempt on a published experiment after completing one |
| LAB-SR-049 | IMPLEMENTED | `AttemptService.history`, `GET /api/v1/laboratory/attempts`, `Laboratory.tsx` ("Your attempts") | Learners can view their own historical attempts (newest first, with measurement/observation counts) |
| LAB-SR-051 | IMPLEMENTED | `practical_evidence` | Completion, measurement and observation counts, with provenance and linked `conceptIds` |
| LAB-SR-052 | IMPLEMENTED | `ExperimentEvidenceRecorded` to Learner Progress | Recorded unscored, so Progress stays authoritative and the Laboratory cannot assert mastery |
| LAB-SR-056 | IMPLEMENTED | `AiExplanationClient`, `POST /api/v1/laboratory/attempts/{id}/explain`, `Bench.tsx` | Grounded AI explanation of the scientific model's outcome (`CHG-065`, `ADR 0008`) |
| LAB-SR-057 | IMPLEMENTED | `ai-service` `/api/v1/ai/laboratory-explain` | Grounded in the experiment's objective, procedure, safety notes and model outcome |
| LAB-SR-058 | IMPLEMENTED | `AttemptService.explain`, `AiExplanationClient` | AI receives the already-computed model outcome and never alters simulation state or measurements |
| LAB-SR-060 | IMPLEMENTED | `AiExplanationClient` fallback | Returns an honest `UNAVAILABLE` message when `ai-service` or the model is unavailable without affecting the experiment |

Experiment governance (AGENTS.md 23) is implemented in `governance_decisions` with permission separation
between review and publication. Its corresponding LAB-SR identifiers have not been mapped one by one.

Not started: guided, practice and assessment modes; educator assignment (LAB-SR-053-055); formal practical
results (LAB-SR-019, 050); accessibility and scale (LAB-SR-068-074).
