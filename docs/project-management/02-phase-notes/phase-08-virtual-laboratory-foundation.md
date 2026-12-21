# Phase 8 — Virtual Laboratory Foundation

**Status:** PAUSED by owner on 2026-11-19 (opened 2026-11-05; not verified or closed).
**Authority:** roadmap 95-107; docs/virtual-laboratory; owner direction to defer Laboratory work.
**Exit criterion (roadmap 107):** a learner can perform at least one scientifically validated virtual
experiment end-to-end. **This needs a human reviewer who has not been named (RISK-027).**

## Basis agreed with the owner (2026-11-05)

Build the laboratory software and draft experiments. Nothing is published until a qualified person
reviews it. The implementing agent must not advance a version through governance on anyone's behalf.

## Slices

1. Service, governance, titration model, bench (CHG-061): built and tested as software.
2. Practical evidence to Learner Progress (CHG-063): built and tested. Unscored by decision.
3. Flame test and neutralisation drafts on a subject-neutral bench (CHG-064): three drafts now.
4. AI explanation of a scientific outcome (CHG-065, ADR 0008), non-authoritative and optional.
5. Curated `Chemistry Foundations` starter curriculum, experiment-to-concept linking, catalogue filtering, practical notebook (`analysis` and `reflection`), repeat attempts and attempt history (CHG-071): built and verified end-to-end on the local stack while keeping all three experiments in `DRAFT` (`RISK-027`).

## Reality notes

- Slice 4 (CHG-065, ADR 0008) adds the Laboratory's AI explanation. It is the first synchronous call
  from one business service to another; everything else between domains still goes through Kafka.
- Slice 5 (CHG-071) mitigates `RISK-028` for software and starter scope: `knowledge-service` now seeds a
  published `Chemistry Foundations` subject (`CHEM-FOUNDATIONS`) with topic `Acids, bases and quantitative analysis`
  and three child concepts (`Acid-base titration`, `Flame tests for metal ions`, `Temperature change in neutralisation`),
  emitting their `ConceptPublished` events on startup via `PublicationBackfillService`. `laboratory-service` (`V7`)
  links the three draft experiment versions to those three concepts, supports `subject`/`conceptId`/`q` catalogue
  filtering (`LAB-SR-008`), stores learner calculations/analysis and reflections privately in the practical notebook
  (`LAB-SR-042`, `LAB-SR-044` — never placed in Kafka events or AI prompts per `AGENTS.md` §46), and exposes
  learner attempt history and repeat attempts (`LAB-SR-048`, `LAB-SR-049`). The human educational reviewer still
  confirms the concept mappings before publication (`RISK-027`).
- The full Playwright regression was repeated on 2026-11-08 after rebuilding the 19-container stack (89 of 90 passed; the single `ECONNRESET` socket flake in `phase-07-analytics.spec.ts` passed 2/2 on immediate rerun). On 2026-11-09 (`CHG-070`), `laboratory-service`, `frontend`, and `ai-service` were scanned with Grype, all fixable Critical and High dependency/base-image findings were upgraded across the Java, Next.js (`16.4.1`), and Python (`3.12.16` + `pyjwt 2.14.0`) stacks, and a 40/40 Playwright regression across all updated services passed cleanly.
- All three drafts await one reviewer. Adding more now would only lengthen that review, so no further
  experiments should be drafted until the first review has shown what needs changing.
- Adding this service exhausted PostgreSQL's connections and refused logins at random. It was found only
  because the schema isolation check could not log in (CHG-062). Budget is now 85 of 97.
- The learner journey on a published experiment is covered only by service tests. Playwright cannot
  cover it on the local stack without publishing, and publishing a draft is exactly what is ruled out.
- Reference pH values in the model test came from the same textbook chemistry as the model, so they
  catch regressions but are not the independent expectations AGENTS.md 56 asks for.
- A test expected PINK at 25.05 mL; the model gives PALE_PINK at pH 9.9996. The test was wrong and was
  corrected, not the model. A reviewer should still confirm the colour thresholds.
- Parameters sit as JSON on the version instead of the separate Equipment, Material and Variable
  modules in roadmap 97. Revisit once a second experiment shows what is really shared.

## Reviewer send-back control (2026-11-19, CHG-074)

The Laboratory reviewer form now exposes the existing `REVIEW` through `APPROVED` -> `DRAFT`
transition with a required reason. It clears the reason only after a successful request, so a
reviewer can correct and retry a failed submission. The backend already supported and tested this
transition; no governance stage, permission or experiment status was changed in this increment.
Frontend lint and TypeScript checks passed. The local stack was stopped, so the changed browser
interaction was not exercised; run its focused Playwright journey when the review workflow is next
used. RISK-027 remains open until a qualified person performs independent scientific and educational
review. No draft is approved or published by this UI correction.

## Source-based pre-review and pause handoff (2026-11-19, CHG-075/076)

- A [source-based pre-review audit](../../virtual-laboratory/12-source-based-pre-review-audit.md)
  compares the three drafts with RSC teaching sources and separately recalculates the listed pH and
  temperature values. It is preparatory evidence, not qualified scientific or educational sign-off.
- `AcidBaseTitrationModel` now rejects off-step inputs such as 0.049 and 0.051 mL instead of rounding
  them to 0.05 mL. The error and review pack describe 0.05 mL as a simulation increment. The first
  regression run failed as expected before the fix; the final focused run passed 44/44 model tests
  with zero Checkstyle violations. Frontend lint and typecheck passed after the message assertion
  was updated. The stack was stopped, so the updated browser assertion was not run.
- The audit flags decisions for a qualified reviewer: sodium contamination is simplified to one
  `MIXED` flame; the procedure refers to a reference table absent from the bench; the real-world
  hydrochloric acid concentration is unspecified; ideal heat loss and the AI explanation need
  educational judgement. These remain review questions, not approvals or published facts.
- **Owner pause:** stop Laboratory implementation and do not advance any governance stage or begin
  Phase 9. Preserve the three drafts and all existing data. Resume only on a later explicit request;
  first recheck Git/runtime state, name qualified scientific and educational reviewers, resolve
  their findings, run the changed Laboratory browser journey, and meet roadmap 107 before closing
  Phase 8. Non-Laboratory work may proceed in a separately selected scope.
