# Phase 6 - Organisation / Teacher / Coaching Maturity

**Status:** IN_PROGRESS (opened 2026-10-26)
**Roadmap:** `docs/platform/17-implementation-roadmap.md` sections 76-85
**Requirements:** SR-ORG-001..007, SR-CTX-001, SR-SEC relationship requirements

## Why this phase started with Phase 5 not fully VERIFIED

Phase 5's capabilities are all implemented and verified against the real stack with a fake or
absent model provider, but no real model call has ever run (RISK-022, no `OPENAI_API_KEY`). The
project owner instructed continuing; Phase 5 stays "implemented, real-model unverified" and is NOT
marked VERIFIED. The unresolved Phase 5 owner decisions (evidence publication, practice promotion,
conversation retention) are recorded in the Phase 5 note and do not block Phase 6.

## Increment order (bounded slices, AGENTS.md section 103)

1. **Coaching relationship (CHG-040)** - the second platform success criterion needs a tutor
   relationship that is scoped, learner-accepted and revocable. Needs no school structures, so it
   is the smallest slice that proves relationship-based access. Includes the new
   `organisation-service` (Learner projection, outbox, `education.organisation.events`).
2. **Access projection** - Learning / Learner Progress consume `CoachRelationshipCreated/Ended`
   to maintain local security projections, then enforce "tutor sees only their scope"
   (roadmap section 83; security doc section 17-18). The coaching relationship alone grants nothing
   until a consumer enforces it, so slice 1 is NOT a complete tutor capability.
3. Organisation + Membership (SR-ORG-001/002/003).
4. School structure and educator assignment (SR-ORG-004), teacher workflow (roadmap section 81).
5. Multi-context learner E2E (school + tutor + personal) - the phase exit test (section 84-85).

## Slice 1 design decisions (flagged for owner confirmation)

- **Activation policy.** Security doc section 49 leaves the workflow to product policy. Chosen,
  as the most restrictive documented option: the tutor proposes, only the learner can accept
  (PATCH status ACTIVE / DECLINED), either party can end. A relationship is never effective because
  one party submitted the other's id.
- **Who may propose.** New `COACHING:CREATE` authority (provisioned via the Authentication admin
  API, same pattern as `CURRICULUM:CREATE`). A role or authority never implies access to a
  particular learner (AGENTS.md section 86): visibility is by party membership only.
- **How a tutor finds a learner.** Not solved: the tutor must be given the learner id out of band.
  There is deliberately no learner search or enumeration. A learner-issued invite code is a likely
  better product answer and is an open decision.
- **Scope.** Subject is mandatory (never unrestricted, architecture doc section 30); concept /
  programme scope and per-relationship permissions are not built yet. `subjectId` is a logical id,
  not verified against Knowledge synchronously.
- **Events.** `CoachRelationshipCreated` is published when the learner accepts (the moment it
  becomes an authorised relationship); a proposal publishes nothing. `CoachRelationshipEnded`
  is published for explicit end of an ACTIVE relationship and for expiry (a scheduler turns an
  elapsed `endDate` into an explicit fact so consumers revoke). Topic `education.organisation.events`.

## Reality log

See the change register (CHG-040) and the verification evidence register for what actually ran.

## Slice 1 log (2026-10-26, CHG-040)

Built: organisation-service (26 tests: 12 coaching integration, 14 projection/reliability, 0
Checkstyle violations), Gateway route, compose, provisioning, CI, `/coaching` page. Live and browser
verification results are recorded in the evidence register. Next: slice 2, access projection.

## Slice 2 log (2026-10-26, CHG-041)

Built and verified: access projections in Learner Progress, the scoped tutor read, the "View
progress" UI, and `viewerRole`. Found and recorded rather than hidden: a UI bug (tutors without a
learner profile saw nothing), a test race on Kafka catch-up, a silently failed image build masked by
`| tail`, and RISK-023 (assessment results carry no concept id, so they never feed concept
progress). Environment: the Alpine package CDN does not resolve from this machine, so the
`brotli-libs` Critical (RISK-012) is still unpatched locally.

Next candidates, each needing a scoping choice: Knowledge backfill of publication facts for seeded
concepts; Organisation + Membership (SR-ORG-001..003); educator assignment and school structure;
a Learning-side tutor view (assign learning). Slice 3 should be chosen deliberately rather than
defaulted, because the first two slices built the relationship mechanism but only one read path.

## Slice 3 log (2026-10-27, CHG-042)

Knowledge now has an explicit, authority-gated, idempotent backfill of `ConceptPublished` for
seeded concepts. Verified end to end: after it, a Mathematics tutor sees a learner's real progress
on the seeded linear-equations concept. The CHG-041 limit "seeded concepts invisible to tutors" is
resolved for concepts; resources have no equivalent. Test hygiene lesson recorded: an end-to-end
test that seeds shared data must clean up after itself (it once left published practice sets that
broke 4 unrelated specs).

Remaining Phase 6: Organisation + Membership (SR-ORG-001..003), educator assignment and school
structure (SR-ORG-004), a Learning-side tutor capability (assign learning), and the multi-context
learner E2E that is the phase exit test (roadmap 84-85).

## Slice 4 log (2026-10-30, CHG-043 + CHG-044)

CHG-043 corrected the coaching events to the documented contract (an earlier unrecorded deviation)
and added the documented `status` to Knowledge publication events. CHG-044 added organisations and
memberships with consent-based invitations, admin-only management, a last-admin guard and the
documented events, verified live. Remaining for the phase exit: school structure (class, enrolment)
and educator assignment, a consumer that turns educator assignment into scoped teacher access
(reusing the CHG-041 projection pattern), and the multi-context learner E2E (school + tutor +
personal) that the roadmap names as the exit test.

## Slice 5 log (2026-10-30, CHG-046)

School structure (classes, enrolment, educator assignment) in organisation-service and teacher-scoped
progress in Learner Progress, built from the documented events with the CHG-041 projection pattern.
Reality notes: (1) organisation facts were keyed by aggregate id, which would let a
`MembershipEnded` overtake the enrolment it revokes on another partition; they are now keyed by
organisation id (recorded in CHG-046). (2) A teacher may have no learner profile, so assignments
carry a server-computed `mine` flag rather than the UI comparing ids from `learners/me`. (3) There
is still no explicit unenrol / unassign; ending happens only through membership end. Verified:
organisation-service 43/43, learner-progress-service 69/69, `phase-06-school` 4/4, full Playwright
regression (see the evidence register).

Remaining for the phase exit: the multi-context learner E2E (personal + school + tutor at the same
time, with context isolation), roadmap 84-85 and AGENTS.md section 62. A Learning-side tutor/teacher
capability (assign learning) is still unscoped and needs a deliberate choice.

## Exit test and slice 6 log (2026-10-31, CHG-047)

The multi-context learner test (roadmap 84-85) passes: one learner and one profile learn
independently, with a school teacher (Mathematics) and a private tutor (a seeded second subject)
at the same time; each educator sees and assigns only in their own context and subject, and ending
either context leaves the other and the learner's own learning untouched.

Slice 6 added assigned learning (SR-LNG-004/005) in learning-service with its own projections of
Organisation's and Knowledge's facts, and corrected an unrecorded deviation: the scoped progress
route had checked only the relationship, while the security design requires permission AND
relationship (`PROGRESS:VIEW`). Reality notes: Learning's new consumer replays history, and coaching
facts from before CHG-043 are dead-lettered (old field names), so old local test relationships do
not exist in Learning's projection; Learning's projections lag Learner Progress's independently, so
the browser tests poll for the first assignment instead of asserting once.

**Phase 6 is not yet complete.** The roadmap's Phase 6 scope still has unbuilt approved items:
academic year, stream and subject offering (roadmap 78), programme and cohort (79), and the
teacher's "Create Assessment" step (81; assessment authoring exists behind `ASSESSMENT:CREATE` but is
not scoped to a class or organisation). Study groups (SR-LNG-010) are optional ("may"). Next slice:
academic years, streams and subject offerings, completing SR-ORG-004.

## Slices 7-9 and delegated decisions (2026-11-03, CHG-048 to CHG-053, ADR 0007)

On 2026-11-03 the owner delegated all pending owner decisions (CHG-050). Work done since:

- **Slice 7 (CHG-048):** academic years, streams and subject offerings complete SR-ORG-004; a
  teacher may only be assigned a subject the school offers (a recorded tightening).
- **RISK-023 closed (CHG-049):** re-reading the contract showed `AssessmentMarked` already
  documents `conceptResults`; Learning had omitted it. Now published, and Learner Progress records
  concept-level assessment evidence. A marked assessment now moves concept progress.
- **CHG-051:** authors may file a question as `AI_ASSISTED` from an AI practice draft; still keyed
  and explained by the author, still DRAFT until published (AI doc 54-55).
- **Slice 8 (CHG-052):** programmes and cohorts for any organisation type; a cohort is a teaching
  group exactly like a class for scoped progress and assigned learning.
- **Slice 9 (CHG-053, ADR 0007):** the teacher's "Create Assessment" step: `ORGANISATION_SCOPED`
  assessments reach only learners the author teaches in that organisation.

Reality notes: three test-only defects were found and fixed along the way (two specs and one
backend test still used `/academic-years` as an example of an unbuilt route after it was built; a
`select` inside a `label` has an accessible name that includes its selected option; a poll counted
cards before the list had loaded). The assessments page wording ("any published assessment is open
to you") became untrue with ADR 0007 and was corrected. One Maven run failed before compiling
because Windows held `target/classes` open; it was re-run without `clean`.

**Phase 6 roadmap scope status:** Organisation, Membership (77); Academic Year, Class, Stream,
Subject Offering, Learner Enrolment, Educator Assignment (78); Coaching Relationship, Relationship
Scope, Programme, Cohort (79); teacher workflow incl. Assign Learning, Create Assessment and Scoped
Progress (81); coaching workflow incl. Assign Learning (82); access projections in Learning and
Progress (83); multi-context learner test (84-85). Remaining known limits are recorded in each
CHG (no explicit unenrol / unassign, no authoring UI, no lag alerting: RISK-025).

## Phase 6 closed: VERIFIED (2026-11-05)

Exit criterion (roadmap 85): the same learner learns independently, with a teacher and with a tutor,
with one profile. Met by `phase-06-multi-context`, and the wider Phase 6 scope is built. The
milestone regression passed all 72 journeys across reruns, with every failure's cause recorded in
the evidence register. Known limits stay listed in each CHG and in RISK-025.
