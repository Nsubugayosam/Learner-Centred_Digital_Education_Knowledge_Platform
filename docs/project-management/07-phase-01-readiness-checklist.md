# Phase 1 readiness — CHG-013

Verified: 2026-10-08. Records reconciled: 2026-10-09. **Status: VERIFIED for the documented local Phase 1 scope.**

This checklist covers roadmap sections 23–38 and the independent learner's first reading slice.
It is not a production-release, email-delivery or whole-platform certification.

| Gate | Evidence | Status |
|---|---|---|
| Independent learner and preferences (SR-LRN-001/002/004) | Learner clean Maven verify: 17 tests, including PostgreSQL ownership/defaults/rejected updates and private outbox payload | VERIFIED |
| Curriculum structure and authority (SR-CUR-001/002/003) | Framework/level/subject/topic/concept/outcome/relationship PostgreSQL test, publication filtering; six tests passed | VERIFIED |
| Catalogue and mappings (SR-LIB-001/002) | Parameterized search, metadata and logical subject/topic/concept/outcome references; published-resource integration tests | VERIFIED |
| Object-backed content (SR-LIB-003) | Private S3 store; SHA-256 version metadata; actual provider upload/read/rewrite test at 511/512/513/2048 bytes | VERIFIED |
| Read, bookmark, highlight, private note, resume (SR-LIB-004/005/006/007) | Existing reader tests plus PostgreSQL anchor/version/ownership tests; 41-test full Library run and four focused storage/content tests | VERIFIED |
| Reading is not mastery (SR-LIB-008) | Reader stores position and private work only; UI distinguishes position from mastery; no Progress writes | VERIFIED |
| Frontend static checks | ESLint, strict TypeScript and production Next.js build passed; public-origin correction built | VERIFIED |
| Browser journey | Real Authentication OTP, Kafka projection, S3 content, desktop/mobile Chromium; includes sign-out/re-login, two-learner denial and CSRF | VERIFIED: 2 desktop + 2 mobile tests |
| Database preservation and isolation | Original 41 users/27 learners/8 reader states/1 bookmark retained; two catalogue resources added; six provisioning tests and live four-role isolation passed | VERIFIED after final restart |
| Kafka durability | Existing CHG-007/011/012 evidence retained; LearnerUpdated uses same outbox and privacy regression test | VERIFIED for recorded scopes |
| Tracing | Existing Jaeger evidence retained; browser content requests verified Gateway/Library traces | VERIFIED: desktop/mobile Gateway-to-Library Jaeger traces |
| Security review | Production npm audit: zero; existing Java findings and new image scan review recorded under RISK-012/CHG-013 | REVIEWED: RISK-012/020 remain open; no clean-security claim |
| Artifact integrity | CRC, local/image/deployed JAR identity required due RISK-018 | VERIFIED: deployed image/JAR identity and scan coverage |
| CI | Six Java jobs and frontend build/lint/audit/real-Compose Chromium job configured | Local equivalents run; hosted execution unobserved |
| Documentation and automatic progression | Update tracker, phase note, risks/blockers/changes and RTM; then open Phase 2 | UPDATED: Phase 1 VERIFIED; Phase 2 IN_PROGRESS |

Phase boundary: SR-LRN-003's membership-change verification explicitly belongs to Phase 6 in its
individual RTM entry; the summary Phase 1 range does not pull Organisation into this phase.
Initial learner status is stored and defaults to ACTIVE. Administrative suspension/reactivation
and corresponding LearnerStatusChanged commands are not exposed through the self-service API.
The roadmap says to keep this slice small; full curriculum governance, general authoring and
additional reader formats remain future extensions. Original starter content has immutable file
version/checksum anchors. Any changed published text must receive a new file version.

Authentication OTP is enforced throughout. Its synthetic-account notification is received by a
test-only Kafka sink because email transport/notification consumption is later-phase work. Do
not claim real email delivery. Reviewed vulnerability and inherited report-only Checkstyle debt
remain visible; do not describe this phase as a clean security or production-readiness sign-off.

Evidence directory (ignored): `scripts/verification/target/phase-01-completion/`.
Browser artifacts (ignored): `frontend/playwright-report/`, `frontend/test-results/`.
