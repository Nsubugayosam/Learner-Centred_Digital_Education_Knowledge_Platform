# ADR 0003: Assessment attempt access is policy-based; Phase 3 ships OPEN only

Date: 2026-10-21. Status: Accepted by explicit project-owner instruction (CHG-022).
Amended by ADR 0007 (2026-11-03): `ORGANISATION_SCOPED` is now supported.

## Context

CHG-018/CHG-020/CHG-021 built private, author-owned question authoring, Question Bank grouping,
and one-way Assessment publication, all gated by the single `ASSESSMENT:CREATE` authority. None of
that work defines who may *attempt* a published assessment — there was no learner-facing surface
yet. The platform's own founding principle (AGENTS.md sections 9-10, 61) is that a learner must be
able to act independently, without organisation membership, educator assignment or a coaching
relationship. Phase 6 (Organisation / Teacher / Coaching Maturity), which would own those
relationship models, has not started. A silent choice here — either hard-coding "published means
open forever" or quietly requiring a relationship model that does not exist — would either close
off future access control or wrongly couple Phase 3 to Phase 6.

## Decision

Assessment attempt access is an explicit, named policy, not an assumption baked into "published":

```text
AttemptAccessPolicy
  OPEN                   — supported now
  ASSIGNMENT_REQUIRED    — reserved, unsupported
  ORGANISATION_SCOPED    — reserved, unsupported
  COACHING_SCOPED        — reserved, unsupported
```

For this phase, **OPEN** is the only operational policy: `assessment.status = PUBLISHED AND
authenticated user has a valid learner profile ⇒ may create an attempt`. No organisation
membership, teacher assignment, class enrolment or coaching relationship is required or checked.
This is intentional, not an oversight — it is the same independent-learner principle already
proven in Phase 1 (discover/read without a school) and Phase 2 (practice without organisation
context), now extended to Phase 3.

Authoring ownership is unaffected: publication changes who may *attempt* an assessment, never who
may edit, add items to, or republish it. `ASSESSMENT:CREATE` remains required for every authoring
route; the attempt routes require only `.authenticated()` plus the existing
`CurrentLearner.learnerFor(user)` projection check (409 if no learner profile exists yet), exactly
mirroring the pattern already used by Learning's Goal/Activity/Practice routes.

The reserved enum values are declared for forward compatibility only. They are not implemented,
have no code path, and must fail closed (there is no way to construct an assessment with any
policy other than the implicit OPEN one in this slice) until their owning relationship models
exist in a later phase. This ADR does not approve implementing them now.

## Implementation (CHG-022)

`assessment_attempts`/`assessment_attempt_responses` tables in `learning_schema` (same-schema FKs
only). No question/content snapshotting: publication already freezes assessment items, and each
question has exactly one version in this slice, so attempt content is stable by construction —
introducing a snapshot table would duplicate data the immutability invariant already guarantees.

Lifecycle: `STARTED → SUBMITTED → GRADED`. Both current question types are deterministically
auto-markable (NUMERIC only, same as Question authoring), so `submit()` performs both transitions
in one transaction; the SUBMITTED state is modelled for forward compatibility with a future
manually-marked question type, not because it is independently observable today. A learner-safe
`Item` DTO never serialises `expectedAnswer`/`explanation`; those fields only exist in the
authoring-side `QuestionModels`/`AssessmentService` and are joined internally, never returned.

Attempt-limit policy is not product-defined yet. The minimum safe default implemented is exactly
one attempt per learner per assessment (`UNIQUE(learner_id, assessment_id)`); starting again while
STARTED is idempotent (resumes), starting again after SUBMITTED/GRADED is rejected (409). This is
recorded as an open product rule, not a final decision — a future policy may permit bounded
retries.

Result release is immediate and automatic: there is no documented requirement yet for a separate
"grading complete" vs. "result released" distinction (FR-090's "where assessment policy allows" is
not yet backed by a policy model), so the simplest correct behaviour is used — the learner sees
their score and per-item correctness as soon as grading completes, never the answer key itself.

## Alternatives considered

Defaulting to "any published assessment is open" without a named policy would have worked
identically today but left no vocabulary for the inevitable next step (assignment/organisation/
coaching-scoped access) — a later change would have had to retrofit a policy concept onto
call sites that assumed openness. Requiring an explicit relationship now would have pulled Phase 6
work into Phase 3 and broken the platform's independent-learner invariant for no present benefit.

## Consequences

Any authenticated user with a learner profile can attempt any published assessment from any
author — there is currently no way for an author to restrict their assessment to a specific
audience. This is accepted for the current phase. Extending to `ASSIGNMENT_REQUIRED`/
`ORGANISATION_SCOPED`/`COACHING_SCOPED` requires a new approved change once the owning domain
(Organisation Service, Phase 6) exists, and must not be implemented speculatively before then.

## Related

CHG-018 (question authoring), CHG-020 (Question Bank), CHG-021 (Assessment assembly/publication),
CHG-022 (this attempt implementation). AGENTS.md sections 9, 10, 61 (learner independence); 85-88
(permission ≠ relationship ≠ entitlement, client context is not authorization).
