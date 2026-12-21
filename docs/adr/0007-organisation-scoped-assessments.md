# ADR 0007: Organisation-scoped assessments for a teacher's own learners (amends ADR 0003)

Date: 2026-11-03. Status: Accepted under the project owner's delegation of 2026-11-03 (CHG-050),
implemented by CHG-053.

## Context

ADR 0003 made assessment attempt access an explicit policy and shipped only `OPEN`, reserving
`ASSIGNMENT_REQUIRED`, `ORGANISATION_SCOPED` and `COACHING_SCOPED` until "the owning domain
(Organisation Service, Phase 6) exists". Phase 6 has since delivered memberships, classes, cohorts,
educator assignments and Learning's own Kafka-fed projections of them (CHG-046, CHG-047, CHG-052).
Roadmap section 81's teacher workflow includes "Create Assessment" between "Assign Learning" and
"View Scoped Progress", which an `OPEN`-only model cannot express: a teacher's class quiz would be
visible to every learner on the platform.

## Decision

Add `ORGANISATION_SCOPED` as the second operational policy:

```text
AttemptAccessPolicy
  OPEN                  — supported (unchanged)
  ORGANISATION_SCOPED   — supported from ADR 0007
  ASSIGNMENT_REQUIRED   — reserved, unsupported
  COACHING_SCOPED       — reserved, unsupported
```

- Creating an `ORGANISATION_SCOPED` assessment needs `ASSESSMENT:CREATE` **and** an ACTIVE teaching
  assignment (class or cohort) of the author in that organisation, read from Learning's
  `teacher_assignment_projection` (security doc 14: permission and relationship). The check is
  repeated at publication.
- Its audience is learners ACTIVELY placed in a class or cohort that the author ACTIVELY teaches in
  that organisation, in any subject. Everyone else gets the same 404 as an unknown assessment, and
  it does not appear in their published list.
- When the author stops teaching there (assignment ended by `MembershipEnded`), the audience is
  empty: the assessment disappears for learners, including resuming an unfinished attempt, and the
  author cannot publish further scoped assessments for that organisation.
- `OPEN` is unchanged, so independent learners keep exactly their current access (AGENTS.md 9, 61).
- Marking, results and evidence are unchanged: Assessment still owns the official result, and
  `AssessmentMarked` (with `conceptResults`, CHG-049) feeds Learner Progress as before.

## Alternatives considered

Scoping to the whole organisation (every learner member) would let a teacher reach classes they do
not teach, which security doc 16 rules out. Requiring a per-learner assignment
(`ASSIGNMENT_REQUIRED`) needs an assignment model for assessments that does not exist; it stays
reserved. `COACHING_SCOPED` follows the same pattern with `coach_relationship_projection` and can be
added the same way when a requirement asks for it.

## Consequences

An author's scoped assessments depend on Learning's projections, so they inherit the projection lag
and dead-letter risk recorded in RISK-025. Submitted attempts and their results are never removed
when the audience changes; only access to see or start the assessment is.

## Related

ADR 0003; CHG-022, CHG-047, CHG-049, CHG-050, CHG-052, CHG-053; roadmap 81; security doc 14-16,
156; RISK-025.
