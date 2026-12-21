# Phase 4 — Learner Progress

**Status:** IN_PROGRESS. **Opened:** 2026-10-22, automatically after Phase 3's exit criterion
(roadmap 56) was met for the OPEN/NUMERIC/auto-marked case (CHG-022/023/024), per AGENTS.md §100's
automatic phase progression — no unresolved blocker or architectural decision required stopping.

**Requirements:** `docs/platform/17-implementation-roadmap.md` §57-65 (Phase 4 definition);
AGENTS.md §12 (Learner Progress Service ownership: Evidence Interpretation, Concept Progress,
Mastery Indicators, Learning Gaps, Recommendations); §13-16 (Reading ≠ Mastery, Activity ≠
Completion ≠ Evidence ≠ Mastery, Learner Progress owns interpretation).

## New service: learner-progress-service

The roadmap and AGENTS.md's domain model both name this as a distinct service (not a Learning
module) — this is pre-existing approved architecture, not a decision made in this increment. It
evaluates evidence produced by other services via Kafka, the same "interested consumer creates a
local projection" pattern already used throughout the platform, rather than owning data another
service already owns.

Scaffolded exactly mirroring `learning-service`'s established conventions: same JWT/security
pattern (HS512, `JwtAuthenticationConverter`, `.denyAll()` default), same Flyway/Checkstyle/
OTel/actuator setup, same Kafka consumer/retry/DLT pattern (`DeadLetterPublishingRecoverer`,
`FixedBackOff`, non-retryable contract exceptions). Database role `learner_progress_service_db_user`
/ schema `learner_progress_schema` added to `infra/postgres/provision-service-users.sql` following
the identical guarded, idempotent pattern used for the other four services. Gateway route
`/api/v1/progress/**` added with the same rate-limit/auth/circuit-breaker filter chain as every
other authenticated route.

## CHG-026 first bounded slice: Learning Evidence capture (roadmap §58-59's first input)

Deliberately scoped to the smallest real capability, matching every previous phase's own first
increment (e.g. CHG-014's goal-only slice, CHG-018's question-only slice): capture the three
documented reliable evidence inputs and let a learner see their own evidence. Concept Progress,
Learning Gap and Recommendation (roadmap §59's remaining modules) are explicitly deferred to the
next increment — scoring logic deserves its own careful increment, not a rushed addition here.

**Implemented:**
- `LearnerProjectionConsumer` — consumes `education.learner.events` (`LearnerCreated`), identical
  validation/idempotency logic to every other consumer of this topic.
- `LearningEvidenceConsumer` — consumes `education.learning.events`, recognising
  `PracticeCompleted`, `AssessmentMarked` and `RevisionCompleted` (ignoring every other Learning
  event type this service does not yet interpret). Validates producer/version/envelope, extracts
  `learnerId` (required), `conceptId` (present for Practice/Revision, absent for Assessment —
  recorded as `NULL` rather than inventing a mapping that doesn't exist), `score`/`maximumScore`
  (present for Practice/Assessment, absent for Revision). Idempotency is enforced by
  `source_event_id`'s unique constraint, not application logic — safe under at-least-once delivery.
- `GET /api/v1/progress/evidence` (optional `conceptId` filter, paginated) — the only endpoint,
  satisfying roadmap §63's transparency requirement at the data level (a learner can see the
  evidence behind their own concepts). Owner-scoped via the same `CurrentLearner`/local-projection
  pattern as Learning; never another learner's evidence, never the source answers or questions.
- A new `education.learning.events.dlt` topic (Learner Progress's own dead-letter identity,
  distinct from Learning's unrelated `education.learner.events.dlt`), added to
  `infra/kafka/topics.conf`.

**Not implemented in this slice (recorded, not hidden):** Concept Progress scoring, Learning Gap
derivation, Recommendation, the learner-facing Progress UI (roadmap §62), and Progress Transparency
beyond raw evidence listing (roadmap §63's "why is this concept Needs Review" explanation requires
Concept Progress to exist first). No outbox/event production from this service yet — nothing
downstream consumes a Progress-owned fact, so none was built speculatively.

## Verification (2026-10-22)

**Backend:** `mvn -B -ntp clean verify` for `learner-progress-service` — 19/19 tests, 0 Checkstyle
violations (enforced). Covers: consumer contract tests for both event streams (valid/malformed/
unrelated-type/wrong-producer/inconsistent-score cases, Mockito-based mirroring the established
`LearnerProjectionConsumerTest` style), and a real Testcontainers+MockMvc integration test
(`EvidenceIntegrationTest`, 7 cases) proving ownership isolation, concept filtering, pagination
bounds, the `LEARNER_NOT_PROJECTED` retry contract, unauthenticated denial, and that no source
event metadata (`sourceEventId`, `sourceAggregateId`, `learnerId`) leaks into the API response.

**High-risk category check (AGENTS.md §101/testing-qa §190 — database isolation):**
`authentication-service`'s `DatabaseIsolationProvisioningTest` was extended to the fifth service
and rerun for real: 8/8 tests pass, confirming the new role/schema correctly rejects cross-schema
access, has no elevated authority, and survives repeated provisioning — on the real guarded SQL,
not a simplified stand-in.

**api-gateway:** rebuilt/retested after adding the route and `progressCB` circuit-breaker config —
40/40 existing tests pass (no route-table regression).

**Live end-to-end** (the real retained Compose stack, not a disposable test environment):
provisioning re-run live, confirming `learner_progress_service_db_user`/`learner_progress_schema`
created with correct ownership on the actual volume; full stack brought up with the new service
healthy and registered in Eureka (`LEARNER-PROGRESS-SERVICE`); V1 migration applied cleanly. A
fresh real learner signup completed a real practice attempt (score 3/3) through the Gateway,
which produced a real `PracticeCompleted` Kafka fact; `learner-progress-service` consumed it live
and the learner retrieved it via `GET /api/v1/progress/evidence` with the correct `conceptId`,
`score` and `maximumScore` — proving the full Kafka → evidence → API loop works end-to-end, not
just in a mocked unit test.

One deployment mistake was caught and disclosed rather than hidden: the Gateway route was added to
source and verified with `mvn verify`, but the running `api-gateway` container was not rebuilt
before the first live test, so the first live request returned a generic 404 from the *old*
deployed image, not from the new service. Caught immediately via container logs, corrected by
rebuilding/recreating `api-gateway`, then the live test passed.

## CHG-027: Concept Progress (SR-PRG-004), substantively covering Gaps/Strengths (SR-PRG-005/006)

Roadmap §61's first progress model: deterministic (pure function of two integers), explainable
(every input the status was computed from is returned alongside it), testable (known-input/
known-output regression test, same rigor as the project's scientific-model convention even though
this isn't scientific), and versioned (`model_version` column; a future rule change is a new
`ConceptProgressModel.VERSION`, never a silent reinterpretation of historical rows).

**Model:** `correctTotal / possibleTotal` aggregated across all of a learner's scored evidence
(`PRACTICE_COMPLETED`/`ASSESSMENT_MARKED`; `REVISION_COMPLETED` has no score and cannot
contribute) for one concept. `< 0.5` → `NEEDS_REVIEW`, `< 0.8` → `DEVELOPING`, else `SECURE`.
Recomputed by full re-aggregation (never an incremental running total) in the same transaction as
the triggering evidence insert — a bug in one update can never compound, and a duplicate Kafka
delivery (caught by evidence's own idempotency) correctly triggers no recompute at all.

**Gaps and Strengths (SR-PRG-005/006) are substantively covered without separate persistence:**
`NEEDS_REVIEW` concepts are contextual gaps, `SECURE` concepts are demonstrated strengths — the
same status field, not a permanent label, since it is recomputed from evidence and changes as
evidence accumulates. A separate `Gap`/`Strength` table would duplicate identical data; this is a
deliberate simplification, not a missing capability.

**Deferred:** Recommendation (SR-PRG-007) needs real cross-module decision logic (what to suggest
for a `NEEDS_REVIEW` concept — a Library resource, a Practice set, a Revision slot — genuinely new
logic, not a copy of this pattern) and stays out of this increment. Progress History (SR-PRG-009)
beyond the current snapshot, full §63 explanation prose, and the Progress UI remain open too.

**Verified:** `mvn -B -ntp clean verify` — 31/31 tests (24 existing + 7 new), 0 Checkstyle
violations. `ConceptProgressModelTest` is a pure known-input/known-output regression test of the
classifier, independent of Spring/the database. `ConceptProgressIntegrationTest` (7 cases) drives
the real `LearningEvidenceService.record(...)` method (not raw SQL) to exercise the actual
recompute wiring: correct evidence reaches `SECURE`; accumulated weak evidence moves a concept to
`DEVELOPING`; duplicate event delivery never double-counts; concept-less (`AssessmentMarked`
without a concept) and score-less (`RevisionCompleted`) evidence never creates a progress row;
cross-learner isolation; unauthenticated denial; no progress content in captured logs.

**Live end-to-end** on the real retained stack: redeployed `learner-progress-service` with the V2
migration applied cleanly; the existing test learner (`progress.learner@example.com`, who already
had one real `PracticeCompleted` evidence row from CHG-026's own live test) completed a *second*,
deliberately all-wrong practice attempt through the Gateway, producing a second real
`PracticeCompleted` event. `GET /api/v1/progress/concepts` correctly showed
`evidenceCount: 2, correctTotal: 3, possibleTotal: 6` — the full historical aggregate, not just
the newly-arrived event — classified as `DEVELOPING`, exactly matching the documented boundary
(a 50% ratio is not `< 0.5`). This incidentally proved recompute correctly aggregates
pre-existing evidence rows inserted before this code existed, not only newly-consumed ones — a
correctness property the integration tests exercise with fresh rows but hadn't been shown against
genuinely historical data until this live check.

## CHG-028 - Recommendation (SR-PRG-007)

Roadmap §65's "recommend next action" — the last step of Phase 4's first educational loop.
`RecommendationService.forLearner` reads `concept_progress WHERE status='NEEDS_REVIEW'` directly;
no new table, same simplification rationale as Gaps/Strengths above. `GET
/api/v1/progress/recommendations` returns `{conceptId, reason: "NEEDS_REVIEW",
suggestedActions: ["PRACTICE","REVISION"], updatedAt}`, paginated and authenticated. No Gateway or
schema change needed.

**Design boundary (AGENTS.md §28-29):** a recommendation is a logical pointer, never a resolved
resource/practice-set link — resolving it would need a synchronous cross-service call into
Knowledge/Learning, which this service deliberately does not make. The frontend composes the
concrete link the same way it already does elsewhere from a `conceptId`. Resource, Prerequisite,
Assessment, Experiment, and Educator-Intervention recommendation types remain unimplemented —
each needs a real cross-domain lookup that does not exist yet.

**Verified:** `mvn -B -ntp clean verify` — 38/38 tests (7 new: needs-review concept recommended
with correct suggested actions; secure/developing concepts never recommended; recommendation is
not a permanent label and disappears once evidence improves; cross-learner isolation;
unauthenticated denial; bounded pagination; no recommendation content in logs), 0 Checkstyle
violations.

**Live end-to-end:** confirmed the negative case first — the existing test learner's `DEVELOPING`
concept (3/6 from CHG-027's live test) correctly produced `[]`. Then drove a third real practice
attempt on the same practice set, all 3 items deliberately answered wrong, producing a third real
`PracticeCompleted` event. `GET /api/v1/progress/concepts/{id}` showed the aggregate move to
`evidenceCount: 3, correctTotal: 3, possibleTotal: 9` (≈0.33) → `NEEDS_REVIEW`, and `GET
/api/v1/progress/recommendations` through the Gateway then correctly returned the concept with
`reason: "NEEDS_REVIEW"` and `suggestedActions: ["PRACTICE","REVISION"]`.

## CHG-029 - Progress History (SR-PRG-009)

SR-PRG-009: "the platform shall preserve historical changes in learner progress where useful."
New `concept_progress_history` table (`V3__concept_progress_history.sql`). `recompute()` now
reads the prior status before upserting and inserts a history row only when the status actually
differs (including the very first classification) — a transition log, not a running snapshot.
`GET /api/v1/progress/concepts/{conceptId}/history` returns entries most-recent-first; the live
`concept_progress` row (unchanged endpoint) remains the one that always reflects the current full
aggregate.

**Bug caught and fixed during live verification:** the first implementation 404'd whenever the
*history table* was empty for a concept, instead of checking whether the concept actually has
progress. Re-querying the stack's real pre-existing `NEEDS_REVIEW` progress row (classified
before this table existed, so it legitimately has zero history rows) surfaced an incorrect
"CONCEPT_PROGRESS_NOT_FOUND" 404. Fixed by checking existence through the existing `get()`
method instead of history-row emptiness, and added a regression test for exactly this scenario.
This is the class of defect sections 76/101 exist to catch — found specifically because
verification was run against real pre-existing data, not only fresh fixtures.

**Verified:** `mvn -B -ntp clean verify` — 47/47 tests (9 new), 0 Checkstyle violations.

**Live end-to-end:** a fresh signup (the session's long-lived test learner's password was no
longer recoverable this far into the session) drove three real practice attempts on the same
practice set — all-correct, then all-wrong, then all-wrong again — producing three real status
transitions (SECURE → DEVELOPING → NEEDS_REVIEW). `GET /api/v1/progress/concepts/{id}/history`
through the Gateway correctly returned all three, most-recent-first, each preserving its own
transition-time snapshot untouched by the later ones.

## CHG-030 - Progress UI (roadmap §62/§63)

The final Phase 4 item: a learner-facing frontend for Learner Progress. `ProgressOverview`
(`/progress`) and `ConceptProgressDetail` (`/progress/[id]`) in
`frontend/src/features/learner/Progress.tsx` are read-only presentations over the existing
learner-progress-service endpoints — no new backend capability was added. "Areas to Revisit"
and "Recommendations" (roadmap §62 names them separately) are both rendered from data that
already exists: Areas to Revisit filters the Concept Progress list to `NEEDS_REVIEW`
client-side; Recommendations renders the `/progress/recommendations` response with its
`suggestedActions` as links into Practice/Revision. Progress Transparency (§63) is answered by
the detail page's explainable breakdown plus the CHG-029 History list, directly — no new logic
needed.

`/progress/**` was added to the Next.js API proxy's route allow-list, GET-only (Learner Progress
has no learner-facing write route). A link to `/progress` was added to the learner dashboard.

**Verified:** `npm run typecheck`/`lint`/`build` all clean. The build surfaced a pre-existing,
unrelated finding — the installed Next.js version (16.4.0) carries a known security advisory
that halts `next build` once with a recommendation before continuing on retry. This is recorded
as RISK-021, not silently fixed: an upgrade is a separate, wider-blast-radius change needing its
own full-suite regression pass, not something to fold into this slice.

**Playwright, desktop + mobile Chromium, full real stack:** new `tests/phase-04-progress.spec.ts`
drives three real practice attempts through the actual UI — all-correct, then all-wrong, then
all-wrong again — confirming via the real API that each produces the expected transition
(SECURE → DEVELOPING → NEEDS_REVIEW), then exercises the full UI: concept progress, the detail
page's explanation and history (asserting the correct entry count at each stage), "Areas to
revisit"/"Recommendations" once NEEDS_REVIEW is reached (including following the "Practice this
concept" action link), the evidence list, cross-learner isolation, and persistence across a
sign-out/sign-in cycle. A second test confirms the proxy rejects unauthenticated requests and
unsupported methods for every `/progress/**` route. Both pass on desktop and mobile Chromium.
The full existing suite (12/12, Phases 1-4) was also run once on chromium since this change
touched the shared proxy route file — no regression.

## Remaining Phase 4 scope

None. Every item on Phase 4's originally-scoped list — Evidence, Concept Progress, Learning
Gaps, Recommendations, Progress History, Progress UI, Progress Transparency — is now implemented
and live-verified end-to-end for an independent learner, with no organisation membership
required. Phase 4's exit criterion (roadmap §65) is fully met.
