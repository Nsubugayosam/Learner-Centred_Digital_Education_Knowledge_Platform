# Source-based pre-review audit — three Chemistry drafts

**Date:** 2026-11-19  
**Status:** Preparatory technical review only. This is not independent qualified scientific or
educational validation. No governance decision was recorded; all three versions remain `DRAFT` in
the project record.  
**Review pack:** [Experiment readiness records](11-experiment-readiness-records.md).

## Method and limits

The model code, seeded procedures, and learner-facing bench were compared with Royal Society of
Chemistry teaching resources. A separate Node calculation reproduced the listed numerical outputs
from the documented ideal-model assumptions. This checks arithmetic and source alignment, but it
cannot decide whether the simplified simulations are suitable for the intended learners, nor replace
a qualified person's review of safety, curriculum and misconceptions. The local stack was stopped,
so no new reviewer trial or governance state was observed in this pass.

## Titration draft

- For 25.00 mL of 0.100 M HCl titrated with 0.100 M NaOH at 25 C, the separate calculation gives
  pH 1.0000 at 0 mL, 3.6981 at 24.90 mL, 7.0000 at 25.00 mL, 9.9996 at 25.05 mL, and 10.3002
  at 25.10 mL. These round to the values in the review pack. The RSC gives phenolphthalein's
  transition range as pH 8.2-10.0 and teaches stopping at a lasting pale-pink endpoint
  ([indicator range](https://edu.rsc.org/experiments/indicators-and-dry-ice-demonstration/703.article),
  [titration procedure](https://edu.rsc.org/experiments/microscale-titration-11-16-years/4020614.article)).
- The simulation's 0.05 mL control increment is a simplification. The RSC describes a burette
  *reading* precision of 0.05 mL and dropwise addition near the endpoint; it does not say that a
  real burette dispenses fixed-size drops
  ([titration teaching guidance](https://edu.rsc.org/ideas/secure-student-success-writing-titration-methods/4024010.article)).
  The code and review pack now describe this as a simulation increment. An input parser defect that
  silently rounded off-step requests (for example, 0.049 mL to 0.05 mL) was corrected and tested.
- Reviewer decision still needed: whether the jump from colourless at 25.00 mL to pale pink at
  25.05 mL, ideal mixing, absent reading error and no indicator fading are fit for the target level.

## Flame-test draft

- The nominal colours in the model agree with the RSC's school reference for lithium, sodium,
  potassium, calcium and copper, allowing for normal shade variation
  ([flame-test practical](https://edu.rsc.org/experiments/flame-tests-the-wooden-splint-method/759.article)).
- The model turns every contaminated-loop test into one `MIXED` category. The RSC explains that
  even small sodium contamination can mask other colours, especially potassium's lilac. The
  simplification is documented, but its educational acceptability needs a reviewer decision
  ([RSC flame-test guide](https://edu.rsc.org/infographics/how-to-carry-out-flame-tests/4024075.article)).
- The seeded procedure asks learners to compare observations with a reference table. The current
  bench does not provide one. A reviewer should decide whether to add an in-app table or identify
  the course resource that supplies it before publication.
- The safety note names hydrochloric acid without a concentration. RSC guidance notes that the
  traditional wire-loop method may use concentrated HCl, which is corrosive and a respiratory
  irritant. The note should specify the intended real-world method and hazard controls before it
  is relied on for physical practice
  ([RSC flame-test safety guidance](https://edu.rsc.org/experiments/flame-tests-the-wooden-splint-method/759.article)).

## Neutralisation-temperature draft

- The RSC gives -57.1 kJ/mol for strong acid/strong base neutralisation at 298 K
  ([thermodynamics teaching resource](https://edu.rsc.org/download?ac=529625)), matching the
  model's 57,100 J/mol heat-release magnitude. Using its ideal cup equation independently gives
  21.0000, 23.2767, 27.8301, 27.2092 and 25.5534 C at 0, 5, 25, 30 and 50 mL of base; these
  round to the review-pack readings.
- The RSC describes minimising heat loss as part of actual neutralisation experiments, so the
  model's perfectly insulated cup and exact sharp peak must be explicitly judged as a teaching
  simplification ([practical teaching guidance](https://edu.rsc.org/cpd/monitoring-reactions-teaching-practical-science/3009854.article)).
- The RSC lists 1 M sodium hydroxide solution as corrosive and requires eye protection; the draft
  note warns of both ([RSC safety notes](https://edu.rsc.org/experiments/testing-acids-and-bases-on-a-microscale/564.article)).

## Before any publication

1. A qualified chemistry reviewer checks the three sets of assumptions, values, ranges, safety
   notes and edge cases against the intended curriculum and records decisions with reasons.
2. An educational reviewer checks procedure clarity, reference-table availability, learning
   outcomes, simplifications and the assistant's known chemistry wording errors. The assistant
   should be explicitly accepted for learner use or kept unavailable at first publication.
3. Only authorised people move a version through the existing governance stages. This audit does
   not authorise `SCIENTIFICALLY_VALIDATED`, `EDUCATIONALLY_VALIDATED`, `APPROVED` or `PUBLISHED`.
