# Phase 2 readiness - CHG-015/016/017

Functional verification: 2026-10-15. Final security review/closure: 2026-10-16. **Status: VERIFIED for the documented local Phase 2 scope.**

Scope: roadmap 39-48, independent Goal -> Learn -> Practise -> Feedback -> Revise.
This is the local capability milestone, not whole-platform or production-release certification.

| Gate | Executed evidence | Status |
|---|---|---|
| Goal and activity/session | Existing goal/activity suites rerun in full Learning verify and desktop/mobile regression | VERIFIED |
| Concept practice and retries (SR-LNG-006; FR-077/078/080) | Versioned optional catalogue, own attempts/responses, known answers, wrong-answer completion, retries, bounded private history | VERIFIED |
| Educational feedback and authority (SR-LNG-007/011; FR-079) | Server-generated explanations and latest-answer score; no official grade or mastery; private answers excluded from events | VERIFIED |
| PracticeCompleted (SR-LNG-008) | Atomic rollback, concurrent single completion and actual broker-delivered events | VERIFIED |
| Independent revision (SR-LNG-009; FR-107/109) | Personal concept schedule/completion, owner isolation, idempotency and actual lifecycle facts | VERIFIED |
| Backend/static checks | Full clean Maven verify: 45 tests, zero failures/errors/skips; enforced Checkstyle zero | VERIFIED |
| Frontend/static checks | ESLint, TypeScript, production Compose build; production dependency audit zero | VERIFIED |
| Browser journey and regression | 16 passed in 5.5 minutes: eight desktop/eight mobile, actual OTP, reading, retries, feedback/history, revision, fresh sign-in, second-learner denial and origin checks | VERIFIED |
| Layout | Desktop practice and mobile revision screenshots inspected; both projects' overflow assertions passed | VERIFIED |
| Migration and preservation | V4 applied; five existing goals and three activities retained; all migrations successful | VERIFIED |
| Database boundaries | All five runtime principals: own CRUD, cross-schema/privilege denials, rolled-back probes; corrected success exit rerun passed | VERIFIED |
| Kafka/trace propagation | Eight Practice/Revision facts matched stored event metadata, correlation and W3C headers; zero invalid/missing; existing publisher reliability suite passed | VERIFIED |
| HTTP tracing | Browser checks found Gateway and Learning spans in Jaeger for completed practice | VERIFIED |
| Artifact integrity | CRC: 48,704 entries/137 nested archives; tested/image/deployed JAR SHA matches | VERIFIED |
| Image vulnerabilities | Valid October 15 DB: Learning 72 findings (2 Critical), frontend 51 (0 Critical); exact image/layers verified; new findings and exposure reviewed in RISK-012/020 | REVIEWED; open maintenance risks, no clean-security claim |
| CI | Existing job discovers all 16 browser cases and seven Java modules; local equivalents above | Configured; hosted run unobserved |
| Records and automatic progression | Tracker, phase note, RTM, risk/blocker/change records updated; Phase 3 opened under AGENTS.md 100 | UPDATED; Phase 3 IN_PROGRESS |

Boundary: organisation/coach assignments require later relationship checks. SR-LNG-004/005/010 remain
later scope under roadmap 40/42 and Phase 6; they do not prevent the independent Phase 2 exit.
Advanced spaced repetition and revision recommendations follow Progress. Initial practice uses
three original numeric exercises; general content authoring and other question types are extensions.
Published fixture content is immutable by identity/version. No Assessment question bank or result
is stored in Learning, and no future Progress consumer is claimed to exist.

RISK-012/018/020 remain reviewed maintenance limitations. Authentication OTP stays enabled;
test-only notification consumption is not real email delivery. No Git commit or push was made.
Evidence: ignored scripts/verification/target/phase-02-practice/ and the Phase 2 phase note.
