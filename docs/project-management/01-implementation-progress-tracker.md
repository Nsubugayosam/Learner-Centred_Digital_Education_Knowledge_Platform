# IMPLEMENTATION PROGRESS TRACKER & DELIVERY DOCUMENTATION GOVERNANCE

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Implementation Progress Tracker & Delivery Documentation Governance  
**Version:** 1.0  
**Status:** Project Execution Baseline  
**Purpose:** Track implementation progress and define mandatory project-execution records  
**Applies To:** Human Developers, AI Coding Agents, Technical Leads, Architects, QA Engineers, DevOps/Infrastructure Engineers  
**Related Documents:** Implementation Roadmap, Requirements Traceability Matrix, Testing & QA Strategy, Architecture Documents 01–18

**Last Updated:** 2026-12-18
**Updated By:** Phase 8 slices 1-5 (CHG-061 to CHG-066, CHG-071), carried-forward risk remediation (CHG-067 to CHG-070), UI/UX design system and workspace upgrades (CHG-072/073), reviewer send-back UI (CHG-074), source-based pre-review and input correction (CHG-075), owner-directed Laboratory pause (CHG-076), non-Laboratory account setup journey (CHG-077), CI browser coverage wiring (CHG-078), demo credential log removal (CHG-079), Assessment interruption coverage (CHG-080), and Focused Frontend Implementation Pack (`CHG-081`, canonical screens `S01–S32` & journeys `F01–F20`).
Phases 0-7 are closed; the per-phase detail that used to sit in this header now lives in each phase
note under `02-phase-notes/`, and the change history in `05-change-register.md`.

> **Active non-Laboratory completion programme, 2026-12-18 (CHG-082):** The owner directed the
> [18 December audit](../audits/2026-12-18-product-functionality-audit.md) into a dependency-aware
> implementation programme. [Phase A](02-phase-notes/phase-a-runtime-and-integrity.md) is IN_PROGRESS;
> the [master completion register](12-system-completion-register.md) tracks active work. AI hint
> question/context binding and expiry are implemented and focused-tested (34 route/integration tests
> plus one separate concurrency test passed using disposable PostgreSQL). The isolated
> `education-impl` stack reached selected-service readiness and the read-only admin journey passed
> desktop/mobile Chromium 6/6, including OTP login and anonymous denial. Frontend typecheck, lint
> and production build passed after the admin change. A live independent-learner AI hint request passed
> create 200, changed-question 409 and original resume 200 through BFF/Gateway; live expiry and broader
> learner/cross-service regression remain pending. The independent learner Phase 1 journey passed
> desktop/mobile Chromium 4/4, including private reader state and a Gateway/Knowledge Jaeger trace.

> **Continuation, 2026-12-18:** Bounded live hint expiry/context/ownership/level checks, school relationship revocation, and real admin user setup plus ordinary-admin denial passed in the isolated stack. The ops check observed zero current lag after a Progress restart, but automatic consumer recovery and wider acceptance remain open. Phase A and Phase B are IN_PROGRESS; see the [Phase A note](02-phase-notes/phase-a-runtime-and-integrity.md) and [evidence register](10-verification-evidence-register.md).

> **Further continuation, 2026-12-18:** The existing admin now performs reasoned account deactivation/reactivation; its real browser suite passed 6/6 desktop/mobile. A controlled `education-impl` broker stop/start showed consumer reassignment and post-recovery OTP delivery, followed by a passing operational check. The earlier coordinator-only stall remains unexplained, so Phase A and B remain IN_PROGRESS.

> **Selected-account continuation:** Auth account detail and status-change history are now displayed in `/admin`; a disposable create/setup/status/history journey passed desktop/mobile Chromium 2/2. Full audit attribution and the rest of user/role/school administration remain open.

> **Phase B role continuation, 2026-12-19:** The existing `/admin` workspace now creates custom roles with selected Auth catalog permissions for standing `SUPER_ADMIN` users; ordinary `ADMIN` sees no form and receives 403 on direct POST. Focused Auth tests passed 9/9 and the desktop/mobile admin browser suite passed 8/8. Foundational role mutation guards are implemented. Phase B remains IN_PROGRESS; see [phase-b-administration.md](02-phase-notes/phase-b-administration.md).

> **Later Phase B continuation, 2026-12-19:** Docker Desktop was restarted under owner authorization and the isolated stack recovered. Auth live validation now rejects stale role/permission claims after grant changes; user-role write events carry the authenticated actor. The selected-account admin UI assigns and revokes eligible roles with confirmation. Focused Auth tests passed 31/31; a live grant/revoke security test passed 1/1; the expanded admin desktop/mobile journey passed 2/2. Earlier learner/admin regression recorded 10 passed and 2 skipped due a missing test credential; those two were rerun with the credential and passed 2/2. Phase A Kafka coordinator recovery and the rest of Phase B remain open.

> **Phase B custom-role lifecycle, 2026-12-20:** The existing `/admin` workspace now edits custom-role descriptions/permissions and changes role status with reason and confirmation. Auth/Audit focused tests passed 12/12 and 6/6; the real admin journey passed desktop 1/1 and mobile 1/1 after Mailpit and image recovery. Audit rows confirmed actor-attributed RoleCreatedEvent, RoleUpdatedEvent and RoleStatusChangedEvent. Phase B remains IN_PROGRESS; user editing, school administration, typed settings, audit UI and wider acceptance remain.

> **Phase B account editing, 2026-12-20:** The selected-account `/admin` panel now saves first/last/other name and phone number through the existing Auth `USER:UPDATE` contract. The expanded desktop/mobile admin journey passed 2/2 with persisted directory changes; frontend lint/typecheck/build passed. Membership visibility, broader account policy and actor-attributed update history remain open.

> **Phase B account audit continuation, 2026-12-20:** Auth now publishes changed-field-only `UserUpdatedEvent`; Audit maps an actor-attributed IDENTITY record with validated field names. Focused Auth 9/9 and Audit integration 6/6 passed; rebuilt isolated Auth/Audit images became healthy, browser account edit passed 1/1, and read-only Audit SQL found the actor-attributed event without private values.

> **Phase B selected-account audit UI, 2026-12-20:** The existing `/admin` selected-account panel reads the latest 20 Audit facts through a GET-only BFF route; `AUDIT:VIEW` remains backend-enforced. Lint/typecheck/production build and desktop/mobile browser journeys passed; a separate ordinary-user denial and proxy-write test passed. Wider audit filtering, membership visibility and school administration remain open.

> **Phase B account validation, 2026-12-20:** Auth now validates profile field bounds and duplicate changed username/email before saving. Focused tests passed 11/11 and a normal admin edit/history journey passed on the rebuilt Auth image. Verified email change policy, membership visibility and school administration remain open.

> **Phase B guarded role deletion, 2026-12-21:** Auth now permits reasoned deletion only for inactive, unassigned custom roles, with assignment/deletion serialized on the role row. `/admin` offers a confirmed delete action and Audit records actor-attributed `RoleDeletedEvent`. Focused Auth 16/16, Audit integration 6/6, frontend lint/typecheck/build, and isolated desktop/mobile deletion journeys 1/1 each passed; Audit SQL found the persisted facts. The expanded admin regression encountered an Auth read timeout during account reactivation before reaching deletion. B-03 and Phase B remain PARTIAL pending broader session effects, security and school administration.

> **Expanded admin rerun, 2026-12-21:** After the isolated ops checker passed, the full admin journey passed desktop 1/1 and mobile 1/1 on the rebuilt image, including account reactivation and role deletion. The earlier intermittent read timeout remains RISK-035; B-03 and Phase B are still PARTIAL.

> **Phase B Organisation membership visibility, 2026-12-21:** A selected platform-admin account now shows a bounded Organisation-owned membership list separately from Auth roles. The new read endpoint requires global `ADMIN`/`SUPER_ADMIN` plus `USER:VIEW`; `ORG_ADMIN` alone is denied. Organisation integration tests passed 12/12, including a signed-token regression after correcting Organisation's JWT role converter. Frontend lint/typecheck/build and desktop/mobile browser journeys 1/1 each passed on rebuilt isolated services. B-02 remains PARTIAL pending identity-change policy, broader direct denials and membership pagination/history.

> **Membership pagination continuation, 2026-12-21:** Organisation by-user membership lookup and the selected-account UI now support bounded pages and total counts. Focused Organisation integration 12/12, frontend typecheck and changed-component ESLint passed. Live image/browser verification awaits the next batched build. B-02 remains PARTIAL.

> **Membership pagination live follow-up:** The isolated Organisation image was rebuilt and healthy; a temporary Next development server against the isolated Gateway passed the selected-account membership journey on desktop/mobile 1/1 each with the new page-one response. Production frontend image and browser next/previous control checks remain pending. A first browser attempt timed out on disposable school creation before the membership assertion; the fixture now reuses existing disposable membership data when present. B-02 remains PARTIAL.

> **Deployed membership pagination verification:** The production frontend image built and reached health. The deployed page-one journey passed desktop 1/1; a separate two-page browser fixture passed Next/Previous controls 1/1. Organisation integration covered real paging and backend access. B-02 remains PARTIAL for the other listed acceptance gaps.

> Phase B active sessions (2026-12-21) — A disposable account stayed signed in through a grant, Audit permission removal and restoration, role deactivation and reactivation, and grant revocation. Gateway rejected stale cookies with 401 for Auth statistics and Audit events. The browser refreshed without exposing tokens and retried with current permissions. Removing only AUDIT:VIEW retained user statistics. School administrators and learners received 403 for role creation, assignment and revocation, then 200 for their own access. Desktop and mobile Chromium passed 4/4. This covers requests and navigation, not automatic erasure of already rendered data on an idle tab.

> **Phase B Audit** CHG-096 (2026-12-21) added inclusive UTC occurrence dates to the admin Audit explorer and restricted search API. Either date works alone. PostgreSQL tests covered midnight boundaries, pagination, invalid input and permission denial. Both desktop and mobile tested the real deletion event, reversed range feedback, exclusion, same-day inclusion and reset.

> **Phase B CHG-095, 2026-12-21** — Added school switching, member filters, removal confirmation, platform Audit filtering and paging, and protection against stale account permission responses. Live tests covered school and platform access boundaries and academic structure. CHG-094 now has a live 21-membership browser test. See [Phase B](02-phase-notes/phase-b-administration.md) for outstanding work. Phase B remains IN_PROGRESS.

> **Frontend dependency security, 2026-12-20:** Next.js and its ESLint config are pinned to 16.5.3; compatible transitive tooling fixes removed the 10 findings in the full npm audit, including the critical Windows cross-spawn finding. Production and full audits both report zero; local lint/typecheck/build and the final isolated image build/health passed. The final image passed the admin desktop journey 1/1; mobile passed on the preceding 16.5.3 image before development-only lockfile changes. This does not replace the remaining A–H acceptance work.

> **Phase A mail-path correction, 2026-12-20:** In the isolated Compose override, selecting Notification now starts Mailpit. A controlled isolated Mailpit stop followed by `up notification-service` restored the catcher and an OTP-dependent live browser check passed 1/1. The separate Kafka coordinator RISK-031 remains open.
> The bounded Learner Progress Phase 4 journey passed desktop/mobile Chromium 4/4 after real evidence.
> The Kafka consumer-group coordinator stalled during
> OTP verification despite a green basic broker health probe; the isolated broker restart restored it.
> Laboratory and Parent Portal are excluded from this programme; the Phase 8 pause below remains.

> **Current Phase:** Phase 8 - Virtual Laboratory Foundation (PAUSED by owner 2026-11-19; not closed).
> Phases 0-4 VERIFIED and closed; Phase 5 VERIFIED (real models, local Ollama default);
> Phase 6 VERIFIED; Phase 7 VERIFIED for local scope. See the status table below.
> **Current Milestone:** three Chemistry experiments run end-to-end on a 2D bench linked to the starter
> `Chemistry Foundations` curriculum concepts (`CHG-071`), with catalogue filtering, a private practical
> notebook (calculations/analysis and reflection), repeat attempts, attempt history, the scientific model
> as the only authority on outcomes, full governance, and practical evidence reaching Learner Progress
> unscored. All three remain unreviewed DRAFTs that no learner can reach.
> **Overall Status:** IN_PROGRESS
> **Owner direction, 2026-11-19:** Defer Laboratory work and continue with a separately chosen
> non-Laboratory task. Do not advance the three drafts, claim scientific/educational validation,
> or begin Phase 9 during the pause. The Phase 8 handoff and preparatory source audit are linked
> from `02-phase-notes/phase-08-virtual-laboratory-foundation.md`.
> **Phase 8 restart action (deferred during the owner pause):** one thing is needed to close Phase 8,
> and it is not code.
> 1. **A qualified scientific and educational reviewer must be named (RISK-027).** Phase 8's exit
>    criterion needs a validated experiment, and nothing can be published without one. The review
>    pack is `docs/virtual-laboratory/11-experiment-readiness-records.md`; it needs no code reading.
> 2. ~~Repeat the Playwright regression~~ Done 2026-11-08: 89 of 90 passed on a rebuilt stack; the one
>    failure (`phase-07-analytics`, ECONNRESET) passed on isolated rerun (2/2). See
>    `10-verification-evidence-register.md`. Mains power was not confirmed by the agent.
>
> Carried forward before any real pilot: a real email provider and external paging for the operations
> check. Mitigated on 2026-11-08/09:
> - **RISK-026 (CHG-067, CHG-068, CHG-077):** no password in Kafka events; 1-hour retention on `education.notification.events`; admin-created welcome email, reset and sign-in verified locally on desktop/mobile. Short-lived codes remain in Kafka.
> - **CHG-078:** the CI browser job now configures the existing admin-created account setup test against its fresh-volume development bootstrap account; workflow syntax and test discovery passed locally. Hosted CI execution is still unobserved.
> - **CHG-079 / RISK-030:** Authentication no longer writes its demo account password to startup logs. A focused captured-output regression failed before the fix and passed after it; Checkstyle remains report-only with inherited violations.
> - **CHG-080 / SR-ASM-004:** the interrupted answer save, unsaved server state, retry, reload and final submission case passed desktop/mobile Chromium 2/2 on 2026-12-18 against the isolated stack. The test setup now accepts an isolated Compose project name; frontend lint and typecheck passed.
> - **RISK-025 (CHG-069):** dead-letter growth detection and `--watch` scheduled alerting to `ops-alerts.log`.
> - **RISK-012 / RISK-021 (CHG-070):** Grype scans and upgrades across all 13 Java services (`temurin 21.0.13_9`,
>   `zlib 1.4-r0`, `httpcore5 5.4.3`, `snappy-java 1.1.10.9`, `lz4-java 1.11.4`), `frontend` (`next 16.4.1`,
>   `node 24.22.2`, `zlib 1.4-r0`, runtime npm stripped -> 0 Critical / 0 High), and `ai-service` (`python 3.12.16`,
>   `pyjwt 2.14.0` -> 0 Critical). Zero fixable Criticals remain across the platform; residual unfixed upstream
>   items are recorded in `03-risk-register.md`.
> - **RISK-028 (CHG-071):** starter `Chemistry Foundations` curriculum (`CHEM-FOUNDATIONS`) seeded and published in
>   `knowledge-service`, linked to the three draft Chemistry experiments in `laboratory-service` (`V7`), with
>   catalogue filtering (`LAB-SR-008`), practical notebook (`LAB-SR-042`, `LAB-SR-044`), repeat attempts and
>   attempt history (`LAB-SR-048`, `LAB-SR-049`).
> - **UI/UX Strategy, Persistent Sidebar App Shell & Workspace Upgrades (CHG-072, CHG-073):** evidence-based UI audit
>   and 24-image reference evaluation (`docs/platform/19-ui-ux-audit-and-design-system.md`), unified design system
>   (`globals.css`), persistent left sidebar navigation + top utility bar (`layout.tsx`, `Navigation.tsx`), and
>   upgraded screens across the entire platform (`Learner Home`, `Curriculum/Concepts`, `Library`, `Reader`,
>   `Practice`, `Revision`, `Assessments`, `Progress`, `AI Study Aid`, `Virtual Laboratory`, `Tutors`,
>   `Organisations`, `Notifications`, `Profile`) verified across **70/70** Playwright E2E tests (24/24 + 46/46) on
>   desktop and mobile Chromium.

> **Handover reconciliation (2026-10-06):** The Phase 0 VERIFIED label and earlier Phase 1 verification logs are historical records, not a new whole-platform verification claim. Reader-state/bookmark code exists despite stale NOT_STARTED rows below; their current status is corrected here. See the active phase note and RISK-015/RISK-016 for source/documentation conflicts. GitHub-hosted CI has not run, Checkstyle is report-only, and the requirements matrix has not previously tracked per-requirement implementation status.

---

# 1. Purpose

This document defines how implementation progress must be tracked once development of the platform begins.

It also establishes a mandatory rule:

> **Developers and implementation agents must create and maintain project-execution records while implementing the system.**

Implementation must not rely only on:

- chat history;
- developer memory;
- Git commits;
- pull-request descriptions;
- issue comments;
- informal conversations.

Important implementation knowledge must be preserved in structured project documentation.

---

# 2. Why This Document Exists

The architecture defines:

```text
WHAT should be built
WHY it should exist
WHO owns each capability
HOW services interact
```

The Implementation Roadmap defines:

```text
WHEN major capabilities should be built
and
IN WHAT ORDER
```

The Requirements Traceability Matrix defines:

```text
Requirement
   ↓
Domain
   ↓
Service
   ↓
API / Event
   ↓
Test
```

This document answers:

```text
Where are we now?
What has been completed?
What changed?
What remains?
What is blocked?
What risks have appeared?
What decisions were made?
What must the next developer know?
```

---

# 3. Mandatory Developer / Agent Rule

Any developer or AI coding agent working on implementation must review relevant architecture documentation before making significant changes.

During implementation, the responsible developer/agent must also update the appropriate execution documentation.

The expected cycle is:

```text
Read Architecture
      ↓
Read Current Progress
      ↓
Read Phase Notes
      ↓
Review Risks / Blockers
      ↓
Implement
      ↓
Test
      ↓
Record Changes
      ↓
Update Progress
      ↓
Record Decisions / Risks
      ↓
Hand Off Clearly
```

---

# 4. Required Project Execution Documentation

The following project-management documents shall exist during implementation:

```text
docs/project-management/

01-implementation-progress-tracker.md
02-phase-notes/
03-risk-register.md
04-issue-blocker-register.md
05-change-register.md
06-release-readiness-checklists/
10-verification-evidence-register.md
```

`10-verification-evidence-register.md` (added 2026-10-22, per `AGENTS.md` §101-105 and
`docs/platform/16-testing-quality-assurance.md` §189-195) tracks which verification results
remain reusable and which require re-execution; check it before re-running a previously-passed
check.

Architecture decisions shall be maintained separately:

```text
docs/adr/
```

---

# 5. Responsibility for Creating These Documents

These files do not all need to be manually prepared before development starts.

Instead:

> **The developer or implementation agent shall create a required tracking document when the project reaches the point where that document is needed, if it does not already exist.**

For example:

```text
Developer starts Phase 1
      ↓
Phase 1 notes file does not exist
      ↓
Developer creates it
```

Similarly:

```text
New implementation risk discovered
      ↓
Risk Register does not exist
      ↓
Developer creates it
      ↓
Risk recorded
```

---

# 6. Existing Documents Must Be Updated, Not Duplicated

Before creating a project-management document, the developer/agent must check whether it already exists.

If it exists:

```text
Update Existing Document
```

Do not create:

```text
risk-register-new.md
risk-register-v2.md
risk-register-final.md
risk-register-final-final.md
```

The repository should maintain one authoritative register.

---

# 7. Implementation Progress Tracker

The central execution file shall be:

```text
docs/project-management/
01-implementation-progress-tracker.md
```

Its purpose is to provide a current overview of implementation status.

---

# 8. Progress Tracker Responsibilities

The tracker should show:

- current implementation phase;
- overall milestone;
- services involved;
- completed capabilities;
- work in progress;
- planned next work;
- blocked work;
- relevant requirement IDs;
- test status;
- important dependencies;
- current risks;
- associated phase notes.

---

# 9. Progress Status Values

Use consistent status values.

Recommended:

```text
NOT_STARTED
PLANNED
IN_PROGRESS
BLOCKED
IMPLEMENTED
VERIFIED
DEFERRED
```

Meaning:

### NOT_STARTED

No implementation work has begun.

### PLANNED

The capability has been prepared for implementation.

### IN_PROGRESS

Implementation is actively underway.

### BLOCKED

Work cannot continue until a blocker is resolved.

### IMPLEMENTED

Code exists, but complete verification may still be pending.

### VERIFIED

Implementation and required tests have passed.

### DEFERRED

Work has intentionally been postponed.

---

# 10. Main Implementation Phase Tracker

Current tracker (2026-11-05):

| Phase | Capability | Status |
|---|---|---|
| Phase 0 | Existing Foundation Alignment | VERIFIED |
| Phase 1 | Learner + Curriculum + Library | VERIFIED (CHG-013) |
| Phase 2 | Learning + Practice + Revision | VERIFIED (CHG-017; local independent scope) |
| Phase 3 | Assessment | VERIFIED for OPEN/NUMERIC/auto-marked scope (CHG-018/020/021/022/023/024); manual marking deferred |
| Phase 4 | Learner Progress & Evidence | VERIFIED (CHG-026/027/028/029/030); Learning Evidence, Concept Progress (substantively covers Gaps/Strengths), Recommendation, Progress History and the Progress UI all verified end-to-end for an independent learner; roadmap §65 exit criteria met; CLOSED |
| Phase 5 | AI & RAG | VERIFIED (2026-11-05; CHG-031-039, CHG-045, CHG-050, CHG-051): grounded Explain, Hint, Guided Reasoning, explanation feedback and practice drafts verified with real models (local Ollama default, Gemini optional), degrading honestly without one; open decisions settled in CHG-050. Virtual Laboratory AI follows with Phase 8 |
| Phase 6 | Organisation / Teacher / Coaching Maturity | VERIFIED (2026-11-05; CHG-040-044, CHG-046-053, ADR 0007): organisations, memberships, full school structure, programmes and cohorts, coaching, scoped progress, assigned learning, teacher-scoped assessments; multi-context exit test passed; see the evidence register |
| Phase 7 | Notifications / Audit / Analytics / Operational Maturity | VERIFIED for local scope (2026-11-05; CHG-054-060): in-app and email notifications, append-only audit, derived analytics, operations check and runbook; all journeys passed. Before real pilots: a real email provider, automatic alerting, RISK-012, RISK-025 and RISK-026 |
| Phase 8 | Virtual Laboratory Foundation | IN_PROGRESS (opened 2026-11-05; CHG-061): laboratory-service, governance and a 2D bench are built and tested; the first experiment is an unreviewed DRAFT that no learner can reach. Cannot close until a qualified person validates an experiment (RISK-027) |
| Phase 9 | Virtual Laboratory Expansion | DEFERRED |
| Phase 10 | Commercial Access | DEFERRED |

---

# 11. Phase 0 — Existing Foundation Alignment

## Objective

Reuse and align:

```text
API Gateway
Discovery Service
Authentication Service
Infrastructure Baseline
```

rather than rebuilding them.

### Initial Status

```text
PLANNED
```

---

# 12. Phase 0 Work Items

| Item | Status | Notes |
|---|---|---|
| Review existing API Gateway | VERIFIED | Reactive gateway, JWT resource server, rate limiting, circuit breaker present and test-verified; full `/api/v1/**` route inventory deferred to Phase 1+ |
| Review Discovery Service | VERIFIED | Eureka server reusable as-is; all tests pass |
| Review Authentication Service | VERIFIED | Data model reusable; role/permission catalog aligned to generic platform baseline (CHG-001); 44/44 tests pass |
| Review infrastructure baseline | VERIFIED | Docker Compose stack confirmed starts all 6 containers healthy, renamed to platform naming (CHG-001) |
| Validate PostgreSQL strategy | IMPLEMENTED | Single DB confirmed as `education_platform_db` (verified via `\l` inside the running container); only `authentication-service` owns a schema today — multi-schema validation deferred until a second service exists (Phase 1) |
| Validate Kafka setup | VERIFIED | Topic-manifest-driven provisioning confirmed working; topics confirmed renamed to `education.identity.events`/`education.notification.events` via `kafka-topics --list` inside the running container |
| Configure OpenTelemetry | VERIFIED | All 3 services migrated to `micrometer-tracing-bridge-otel` + OTLP exporter (CHG-002); confirmed generating spans at runtime |
| Configure Jaeger | VERIFIED | Added to `docker-compose.yml`; confirmed receiving real cross-service traces (`api-gateway` → `authentication-service` in one trace ID) via Jaeger's own API |
| Configure linting | IMPLEMENTED | Checkstyle (Google ruleset, report-only) added to all 3 `pom.xml`; real violation counts recorded (58/821/3094) — see RISK-012 |
| Configure Grype scanning | VERIFIED | Real scans run against all 3 built images; one Critical actively-exploited CVE (tomcat-embed-core, CISA KEV) found and fixed (CHG-003) |
| Define NVD/CVE investigation process | IMPLEMENTED | Process documented in `docs/project-management/03-risk-register.md` |
| Verify Maven dependency analysis | VERIFIED | `mvn dependency:tree` run successfully for authentication-service; confirms OTel deps resolve via the Spring Boot BOM |
| Establish Playwright | VERIFIED in CHG-013 | Real Phase 1 desktop/mobile journeys, no mocked domain APIs |
| Establish Chromium test runtime | VERIFIED in CHG-013 | Chromium installed and both viewport projects passed |

---

# 13. Phase 0 Completion Criteria

Phase 0 may be marked:

```text
VERIFIED
```

only when:

- existing Gateway has been reviewed and aligned;
- Discovery is working;
- Authentication has required roles/permissions;
- infrastructure baseline works for this project;
- PostgreSQL is available;
- Kafka is available;
- tracing works;
- Jaeger displays traces;
- CI quality checks work;
- dependency/security scanning works;
- at least one service can register, route and communicate successfully.

---

# 14. Phase 1 — Learner + Curriculum + Library

Status:

```text
VERIFIED (2026-10-08; CHG-013 and 07-phase-01-readiness-checklist.md)
```

Required capabilities:

```text
learner-service
curriculum-service
library-service
```

plus frontend work.

---

# 15. Phase 1 Work Items

Current evidence: CHG-013, the Phase 1 phase note and [readiness checklist](07-phase-01-readiness-checklist.md).

| Item | Status |
|---|---|
| Learner Profile | VERIFIED: real OTP signup/login and self-service profile without organisation membership |
| Learner Preferences | VERIFIED: own-schema defaults/update/validation, browser persistence and reader appearance/text size |
| Learner Status | VERIFIED for initial ACTIVE state and persisted lifecycle field; administrative transitions are not exposed |
| Curriculum Framework | VERIFIED: published framework/version/authority and education levels |
| Subject | VERIFIED: published browse and framework/level grouping |
| Topic | VERIFIED: parentless concept in the existing hierarchy |
| Concept | VERIFIED: published hierarchy and direct retrieval |
| Learning Outcome | VERIFIED: published outcome shown with its concept |
| Concept Relationships | VERIFIED: prerequisite relationship between published concepts |
| Resource Catalogue | VERIFIED: title/type/author search, empty results and published metadata |
| Resource Mapping | VERIFIED: logical subject/topic/concept/outcome filters; no cross-schema joins or foreign keys |
| Object Storage Integration | VERIFIED: private S3, actual text retrieval, checksum and repeated upload/read interoperability |
| Digital Reader | VERIFIED: real content, paragraph navigation, desktop/mobile Chromium |
| Reading Position | VERIFIED: saved position survives sign-out and fresh OTP sign-in |
| Bookmarks | VERIFIED: browser create/jump/remove and authenticated ownership |
| Highlights | VERIFIED: versioned selection, persistence/removal and cross-learner denial |
| Annotations | VERIFIED: private note create/edit/persist/remove and cross-learner denial |
| Learner frontend foundation | VERIFIED: Next.js build/lint/typecheck; real Gateway APIs; four desktop/mobile browser tests |

---

# 16. Phase 1 Critical Verification

Required Playwright journey:

```text
Login
   ↓
Learner Profile
   ↓
Browse Subject
   ↓
Open Concept
   ↓
Find Resource
   ↓
Read
   ↓
Bookmark
   ↓
Return Later
   ↓
Resume Reading
```

The learner must have:

```text
No School Membership
```

for this test.

---

# 17. Phase 2 — Learning + Practice + Revision

Status:

```text
IN_PROGRESS (2026-10-08; automatic progression after Phase 1 verification)
```

Capabilities:

```text
Learning Goal
Learning Activity
Learning Session
Practice
Feedback
Revision
```

---

# 18. Phase 2 Critical Requirement

The following must work:

```text
Learner
   ↓
Independent Learning Activity
```

with:

```text
organisationId = null
coachRelationshipId = null
```

---

# 19. Phase 3 — Assessment

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Question Bank
Questions
Assessment
Submission
Marking
Results
```

---

# 20. Phase 3 Verification

Required E2E:

```text
Start Assessment
      ↓
Answer
      ↓
Autosave
      ↓
Submit
      ↓
Mark
      ↓
View Result
```

---

# 21. Phase 4 — Learner Progress

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Evidence
Concept Progress
Learning Gaps
Recommendations
Progress History
```

---

# 22. Phase 4 Critical Verification

Verify:

```text
Practice
+
Assessment
+
Revision
      ↓
Evidence
      ↓
Progress
```

while preserving:

```text
Source Evidence
≠
Derived Interpretation
```

---

# 23. Phase 5 — AI & RAG

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Explain
Simplify
Example
Hint
Guided Reasoning
RAG
Learner Explanation Analysis
```

---

# 24. Phase 5 Verification

AI must satisfy:

```text
Trusted Source
      ↓
Authorised Retrieval
      ↓
Grounded Context
      ↓
AI Explanation
```

and:

```text
AI Analysis
≠
Mastery Decision
```

---

# 25. Phase 6 — Organisation / Teacher / Coaching

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Organisation
Membership
Academic Structure
Learner Enrolment
Educator Assignment
Coaching Relationship
Relationship Scope
Study Groups
```

---

# 26. Phase 6 Verification

Create one learner with:

```text
School A
+
Private Mathematics Tutor
+
Personal Learning
```

and verify each context remains appropriately isolated.

---

# 27. Phase 7 — Operational Maturity

Initial:

```text
NOT_STARTED
```

Capabilities:

```text
Notifications
Audit
Analytics
Operational Monitoring
```

---

# 28. Phase 8 — Virtual Laboratory Foundation

Initial:

```text
DEFERRED
```

It becomes active after core platform capabilities are sufficiently stable.

Initial capabilities:

```text
Experiment
Experiment Version
Equipment
Materials
Variables
Procedure
Scientific Model
Simulation
Attempt
Observation
Measurement
```

---

# 29. Phase 9 — Laboratory Expansion

Initial:

```text
DEFERRED
```

Possible capabilities:

```text
Guided Mode
Independent Mode
Practice Mode
Assessment Mode
Experiment Governance
Additional Subjects
Authoring Tools
```

---

# 30. Phase 10 — Commercial Access

Initial:

```text
DEFERRED
```

This phase must remain deferred until product value is validated.

Potential future capabilities:

```text
Customer Account
Plan
Subscription
Entitlement
Billing Integration
```

---

# 31. Phase Notes

Each active implementation phase must have its own notes file.

Structure:

```text
docs/project-management/
02-phase-notes/
```

Examples:

```text
phase-00-foundation-alignment.md
phase-01-learner-curriculum-library.md
phase-02-learning-practice-revision.md
phase-03-assessment.md
phase-04-learner-progress.md
phase-05-ai-rag.md
phase-06-organisation-coaching.md
phase-07-operational-maturity.md
phase-08-virtual-laboratory-foundation.md
```

---

# 32. Mandatory Phase Note Creation Rule

When work begins on a phase:

```text
Phase Status
NOT_STARTED
      ↓
IN_PROGRESS
```

the responsible developer/agent must ensure its phase-notes file exists.

If not:

```text
Create It
```

---

# 33. Phase Notes Template

Each phase note should include:

```text
Phase
Started
Current Status
Objective
Requirements
Services
Completed Work
Current Work
Implementation Notes
Architecture Deviations
Problems Encountered
Risks Discovered
Decisions Made
Tests Added
Known Limitations
Next Actions
```

---

# 34. Example Phase Note Header

```markdown
# Phase 1 — Learner, Curriculum & Library

Status: IN_PROGRESS

Started:
2026-XX-XX

Requirements:
SR-LRN-001
SR-CUR-001
SR-LIB-001
...
```

---

# 35. Phase Notes Must Record Reality

Phase notes should describe what actually happened during implementation.

They should not simply copy the architecture document.

Examples worth recording:

```text
Initial model was insufficient because...
Kafka event required an additional field because...
Existing Gateway required modification because...
Database index was added because...
Original assumption proved incorrect because...
```

---

# 36. Risk Register

Required file:

```text
docs/project-management/
03-risk-register.md
```

---

# 37. Developer / Agent Risk Responsibility

Whenever a developer or agent identifies something that could materially threaten:

- scope;
- security;
- performance;
- schedule;
- architecture;
- data integrity;
- educational correctness;
- scientific correctness;
- maintainability;

it must be recorded in the Risk Register.

Do not leave the risk only in comments or chat.

---

# 38. Risk Record Structure

Each risk should contain:

```text
Risk ID
Date Identified
Title
Description
Category
Probability
Impact
Severity
Affected Phase
Affected Requirements
Mitigation
Contingency
Owner
Status
```

---

# 39. Risk IDs

Use:

```text
RISK-001
RISK-002
RISK-003
...
```

---

# 40. Risk Categories

Potential categories:

```text
ARCHITECTURE
SECURITY
PRIVACY
DATA
PERFORMANCE
INFRASTRUCTURE
DEPENDENCY
AI
EDUCATIONAL
SCIENTIFIC
SCHEDULE
SCOPE
COST
```

---

# 41. Risk Status

Use:

```text
OPEN
MITIGATING
ACCEPTED
RESOLVED
MATERIALISED
```

---

# 42. Initial Known Risks

The Risk Register should begin with known risks such as:

| ID | Risk |
|---|---|
| RISK-001 | Platform drifts toward school-centric architecture |
| RISK-002 | Excessive microservice creation increases complexity |
| RISK-003 | Cross-schema database access creates coupling |
| RISK-004 | Backend services introduce synchronous REST chains |
| RISK-005 | AI produces insufficiently grounded educational answers |
| RISK-006 | Learner privacy leaks across educational contexts |
| RISK-007 | Kafka consumer lag causes stale access relationships |
| RISK-008 | Existing reusable infrastructure contains assumptions from prior projects |
| RISK-009 | Virtual Laboratory scientific models contain incorrect behaviour |
| RISK-010 | Commercial work distracts from solving the educational problem |

---

# 43. Issue / Blocker Register

Required:

```text
docs/project-management/
04-issue-blocker-register.md
```

A risk is something that may happen.

A blocker is something that is currently preventing or materially delaying work.

---

# 44. Blocker Record

Use:

```text
BLOCK-001
```

with:

```text
Title
Description
Phase
Affected Component
Date Opened
Owner
Impact
Required Resolution
Status
Resolved Date
Resolution Notes
```

---

# 45. Blocker Status

Use:

```text
OPEN
INVESTIGATING
WAITING
RESOLVED
```

---

# 46. Examples of Blockers

```text
Kafka authentication preventing service startup
```

```text
Existing Gateway filter incompatible with new token claim
```

```text
Curriculum dataset unavailable for current development task
```

```text
Scientific validation missing for experiment model
```

---

# 47. Change Register

Required:

```text
docs/project-management/
05-change-register.md
```

---

# 48. Purpose of Change Register

The Change Register tracks deliberate changes to:

- requirements;
- architecture;
- service boundaries;
- API contracts;
- Kafka events;
- database architecture;
- roadmap;
- scope.

---

# 49. Change Record

Use:

```text
CHG-001
```

with:

```text
Date
Requested Change
Reason
Affected Documents
Affected Requirements
Affected Services
Decision
Approved By / Decision Owner
Implementation Status
```

---

# 50. Change vs ADR

A Change Register answers:

> **What changed?**

An ADR answers:

> **Why was an important architectural decision made?**

A change may therefore reference an ADR.

---

# 51. Architecture Decision Records

Directory:

```text
docs/adr/
```

---

# 52. Developer / Agent ADR Rule

A developer or agent must create an ADR when making a significant architectural decision not already settled by the architecture documents.

Examples:

```text
Changing messaging serialization format
Introducing Redis
Extracting a new microservice
Moving a schema to another database
Introducing a dedicated vector database
Changing authentication/token architecture
Extracting simulation execution from Laboratory
```

---

# 53. Do Not Create ADRs for Trivial Decisions

An ADR is not required for:

```text
Rename local variable
Adjust button spacing
Small refactor
Fix obvious bug
```

Use ADRs for decisions with meaningful architectural consequences.

---

# 54. ADR Naming

Recommended:

```text
ADR-001-kafka-for-backend-integration.md
ADR-002-schema-per-service.md
ADR-003-learner-independent-of-organisation.md
```

---

# 55. ADR Structure

Each ADR should include:

```text
Title
Status
Date
Context
Decision
Alternatives Considered
Consequences
Affected Components
Related Requirements
Related Documents
```

---

# 56. Existing Architecture Decisions

Some decisions already exist and may eventually be formalised as ADRs:

```text
Kafka for normal backend integration
One PostgreSQL database with schema-per-service initially
Learner identity independent of organisation
Organisation Service rather than School Service
AI non-authoritative
Transactional outbox
2D-first Laboratory
Subscription deferred
Reuse existing Gateway/Discovery/Authentication
```

---

# 57. Release Readiness Checklists

Directory:

```text
docs/project-management/
06-release-readiness-checklists/
```

---

# 58. Release Checklist Creation Rule

Before declaring a significant phase or release complete, the responsible developer/agent must create or update the relevant readiness checklist.

Examples:

```text
phase-01-readiness.md
phase-02-readiness.md
pilot-01-readiness.md
laboratory-pilot-readiness.md
```

---

# 59. Generic Release Readiness Criteria

A release checklist should consider:

```text
Required capabilities implemented
Unit tests passing
Integration tests passing
Kafka contracts validated
Database migrations validated
Playwright critical journeys passing
Chromium tests passing
Grype scan reviewed
Critical CVEs addressed
Maven dependency issues reviewed
OpenTelemetry functioning
Jaeger traces visible
No unresolved critical blocker
Known risks reviewed
Documentation updated
```

---

# 60. Phase Completion Rule

A developer/agent must not mark a phase:

```text
VERIFIED
```

merely because implementation code exists.

The phase must satisfy its:

- functional requirements;
- architecture requirements;
- critical tests;
- documentation requirements.

---

# 61. Required End-of-Phase Update

Before closing a phase, update:

```text
Implementation Progress Tracker
Phase Notes
Risk Register
Issue / Blocker Register
Change Register
ADRs where applicable
Release Readiness Checklist
Requirements Traceability Status
```

---

# 62. Developer Handoff Rule

If a developer or agent stops work before a phase is complete, they must leave enough information for another developer to continue.

The handoff must include:

```text
What was completed
What is currently in progress
What remains
What is blocked
Important files changed
Important architectural decisions
Tests currently passing/failing
Known risks
Recommended next action
```

---

# 63. No Hidden Implementation State

This project should avoid the situation:

```text
Only Developer A knows
why something works this way.
```

Important implementation knowledge must live in:

```text
Code
+
Tests
+
Documentation
+
ADR / Phase Notes where appropriate
```

---

# 64. Agent Startup Procedure

When an AI coding agent begins a substantial implementation task, it should first review:

```text
Relevant architecture document
Implementation Roadmap
Requirements Traceability Matrix
Current Progress Tracker
Current Phase Notes
Risk Register
Open Blockers
Relevant ADRs
```

before changing architecture-sensitive code.

---

# 65. Agent Completion Procedure

After completing meaningful implementation work, the agent should:

```text
Run Tests
      ↓
Review Quality Gates
      ↓
Update Progress Tracker
      ↓
Update Phase Notes
      ↓
Record New Risks
      ↓
Record Blockers
      ↓
Record Architecture Decisions
      ↓
Record Changes
      ↓
Provide Handoff / Next Action
```

---

# 66. Agent Must Not Invent Completion

An implementation agent must not mark:

```text
VERIFIED
```

unless required verification actually ran successfully.

If tests were not run:

```text
IMPLEMENTED
```

may be appropriate.

Not:

```text
VERIFIED
```

---

# 67. Agent Must Record Partial Completion

If work is incomplete:

```text
Status = IN_PROGRESS
```

and document exactly what remains.

Do not hide incomplete work by using broad statements such as:

```text
Mostly complete
```

without details.

---

# 68. Agent Must Record Deviations

If implementation differs from architecture:

```text
Architecture says X
Implementation requires Y
```

the developer/agent must not silently implement Y.

Instead:

```text
Record Change
      ↓
Assess Impact
      ↓
Create ADR if architectural
      ↓
Update architecture document if approved
```

---

# 69. Progress Tracker Per-Service Section

The main tracker should also contain a service summary.

Initial structure:

| Service | Type | Status |
|---|---|---|
| API Gateway | Existing reusable | ALIGNED (route inventory pending Phase 1+; OTel tracing added — CHG-002) |
| Discovery Service | Existing reusable | ALIGNED (OTel tracing added — CHG-002) |
| Authentication Service | Existing reusable | ALIGNED (role/permission catalog + naming aligned — CHG-001; OTel tracing added — CHG-002) |
| Learner Service | New | VERIFIED for Phase 1 independent profile/preferences; later relationship work remains |
| Organisation Service | New | VERIFIED (CHG-040/041/043/044/046/048/052): coaching relationships (propose / learner accepts / either ends / expiry), organisations with consent-based memberships (CHG-044), and school classes, enrolment and educator assignment (CHG-046); events on `education.organisation.events`, keyed by organisation for organisation facts. 49/49 tests; live-verified with Learning and Learner Progress consuming them. Also academic years, streams, subject offerings, programmes and cohorts (CHG-048, CHG-052). Not built: unenrol / unassign |
| Knowledge Service (curriculum + library modules, CHG-019) | New | VERIFIED for Phase 1 published framework/level/subject/concept/outcome/relationship browsing and catalogue/object-backed content/reader state/bookmarks/highlights/annotations. CHG-032 (2026-10-23) adds a minimal, live-verified DRAFT → PUBLISHED authoring lifecycle for Concepts/Resources (`CURRICULUM:CREATE`/`LIBRARY:CREATE`), the service's first-ever Kafka producer (`education.knowledge.events`) — built to unblock Phase 5's RAG indexing trigger, not a general CMS. Consolidated from the former Curriculum/Library services 2026-10-20, cutover/regression VERIFIED |
| Learning Service (learning + assessment modules, CHG-019) | New | VERIFIED for independent Phase 2 goals, activities, practice, feedback and revision; Assessment module VERIFIED end-to-end for the OPEN/NUMERIC case: question-authoring (CHG-018), Question Bank (CHG-020), Assessment assembly/publication (CHG-021), learner attempt/autosave/submit/auto-grade with OPEN access policy (CHG-022, ADR 0003), domain events (CHG-023) and the learner-facing UI/Playwright journey (CHG-024) all verified through a real browser against the live stack, including the independent-learner-no-relationship critical path; only manual marking (no non-auto-gradable question type exists) remains open |
| Learner Progress Service | New | VERIFIED: Learning Evidence capture (CHG-026), Concept Progress scoring (CHG-027, substantively covers Gaps/Strengths), Recommendation (CHG-028), Progress History (CHG-029) and the Progress UI (CHG-030) all live-verified end-to-end through the Gateway and the real frontend; Phase 4 complete |
| AI Service | New | IN_PROGRESS: foundation (CHG-033) plus the full RAG indexing pipeline, OpenAI model adapter, and the Explain capability (CHG-034), extended with Simplify/Example modes and Ask About Resource (CHG-035) — `ai_schema`/pgvector, Kafka consumer for `education.knowledge.events` (idempotent, DLT), `POST /api/v1/ai/explain` (mode-aware) and `/admin/reindex`, real frontend panels on both the Concept and Reader pages. 50/50 ai-service tests + live end-to-end verification (real events indexed, honest degradation with no API key configured across all modes, admin re-index without duplication). CHG-036 adds Hint (`POST /api/v1/ai/hint`, `hint_interactions`); CHG-037 adds `POST /api/v1/ai/analyse-explanation`. 74/74 ai-service tests, Playwright 14/14 on the Explain/Hint/Analysis spec. CHG-038 adds Guided Reasoning. Remaining: Practice Generation, explanation-analysis evidence publication |
| Notification Service | New | NOT_STARTED |
| Analytics Service | New | NOT_STARTED |
| Audit Service | New | NOT_STARTED |
| Laboratory Service | Future | DEFERRED |
| Subscription Service | Future | DEFERRED |

---

# 70. Existing Foundation Status

Existing services should use:

```text
REVIEW_REQUIRED
```

before adoption into this project.

They should later become:

```text
ALIGNED
```

or:

```text
MODIFICATION_REQUIRED
```

before final verification.

---

# 71. Existing API Gateway Tracking

Record:

```text
Existing Version
Changes Required
Routes Added
Security Changes
Telemetry Changes
Tests Added
Regression Result
```

---

# 72. Existing Authentication Tracking

Record:

```text
Existing Version
Roles Added
Permissions Added
Token Changes
Security Changes
Tests Added
Regression Result
```

---

# 73. Existing Discovery Tracking

Record:

```text
Existing Version
Service Naming Changes
Registration Changes
Health Changes
Tests Added
Regression Result
```

---

# 74. Existing Infrastructure Tracking

Record:

```text
Existing Baseline Version
Kafka Changes
PostgreSQL Changes
Observability Changes
CI/CD Changes
Security Changes
Container Changes
```

---

# 75. Tooling Progress Section

The tracker should contain a quality-tooling section.

Initial:

| Tool | Status |
|---|---|
| Linting | Frontend ESLint passes; Java Checkstyle runs report-only with inherited debt (RISK-012) |
| Playwright | VERIFIED: CHG-013 desktop/mobile journeys |
| Chromium | VERIFIED: four Phase 1 browser tests |
| Grype | IN_PROGRESS (runnable via `docker run --rm anchore/grype:latest`; not yet in CI) |
| NVD vulnerability review process | IMPLEMENTED; reviewed findings recorded in risk register |
| Maven Dependency Tree review process | VERIFIED (`mvn dependency:tree` run successfully) |
| OpenTelemetry | VERIFIED (traces generated — confirmed at runtime) |
| Jaeger | VERIFIED (traces visible — confirmed via Jaeger API, real cross-service trace) |

---

# 76. Tooling Verification

Tooling should eventually move to:

```text
VERIFIED
```

only when it is actually integrated and working.

Example:

```text
OpenTelemetry
→ traces generated

Jaeger
→ traces visible

Playwright
→ test runs against application

Grype
→ scan runs in CI
```

---

# 77. Current Milestone Field

The top of the Progress Tracker should contain:

```text
Current Phase:
Phase 0

Current Milestone:
Foundation Alignment

Overall Status:
PLANNED

Primary Next Action:
Review reusable platform foundations
```

This should always reflect reality.

---

# 78. Last Updated Field

Every project-management register should contain:

```text
Last Updated
```

so developers know whether the record is current.

---

# 79. Updated By Field

Where useful:

```text
Updated By:
Developer / Agent / Team
```

may be recorded.

Do not rely on this as the sole audit mechanism; Git history also provides change history.

---

# 80. Requirement References

Phase work should reference requirement IDs from the Requirements Traceability Matrix.

Example:

```text
Phase 1

Requirements:
SR-LRN-001
SR-LRN-002
SR-CUR-001
SR-LIB-001
...
```

---

# 81. Progress Must Remain Evidence-Based

Do not estimate phase completion merely by:

```text
number of files created
```

or:

```text
number of endpoints written
```

Completion should reflect working capabilities.

---

# 82. No False Percentage Precision

Avoid statements such as:

```text
Phase is 73.4% complete
```

unless there is an actual defined calculation.

Status and completed work are usually more useful.

---

# 83. Recommended Progress Summary

Prefer:

```text
Phase 1 — IN_PROGRESS

Completed:
- Learner profile
- Subject browsing

In Progress:
- Resource catalogue

Blocked:
- None

Next:
- Digital reader
```

---

# 84. Risk Escalation

If a risk becomes an actual problem:

```text
RISK
  ↓
MATERIALISED
```

and if it blocks progress, create:

```text
BLOCK
```

linked back to the Risk ID.

---

# 85. Change Escalation

If a change impacts core architecture:

```text
Change Register
      ↓
ADR
      ↓
Architecture Documentation Update
```

may all be required.

---

# 86. Traceability Update

If implementation alters requirements or their mapping:

```text
Requirements Traceability Matrix
```

must be updated.

---

# 87. Documentation Is Part of Implementation

For this project:

```text
Implementation
≠
Code Only
```

Implementation means:

```text
Code
+
Tests
+
Operational Configuration
+
Execution Documentation
```

where relevant.

---

# 88. Initial Project Management Structure

The repository should eventually contain:

```text
docs/
│
├── platform/
│   └── architecture documents
│
├── project-management/
│   ├── 01-implementation-progress-tracker.md
│   │
│   ├── 02-phase-notes/
│   │   ├── phase-00-foundation-alignment.md
│   │   ├── phase-01-learner-curriculum-library.md
│   │   ├── phase-02-learning-practice-revision.md
│   │   ├── phase-03-assessment.md
│   │   ├── phase-04-learner-progress.md
│   │   ├── phase-05-ai-rag.md
│   │   ├── phase-06-organisation-coaching.md
│   │   ├── phase-07-operational-maturity.md
│   │   └── phase-08-virtual-laboratory-foundation.md
│   │
│   ├── 03-risk-register.md
│   ├── 04-issue-blocker-register.md
│   ├── 05-change-register.md
│   │
│   └── 06-release-readiness-checklists/
│
└── adr/
    ├── ADR-001-...
    └── ADR-002-...
```

---

# 89. Initial Creation Strategy

Do not necessarily create dozens of empty files immediately.

At project start, create:

```text
01-implementation-progress-tracker.md
03-risk-register.md
04-issue-blocker-register.md
05-change-register.md
```

Then create:

```text
phase notes
release checklists
ADRs
```

as implementation reaches them.

---

# 90. Progress Tracker Is Always Required

Unlike phase-specific files, the central:

```text
01-implementation-progress-tracker.md
```

should exist from the beginning of implementation.

It is the primary project execution overview.

---

# 91. Initial Progress Tracker State

At the start of implementation:

```text
Current Phase:
Phase 0

Current Milestone:
Foundation Alignment

Status:
PLANNED
```

Existing foundations:

```text
API Gateway               ALIGNED (route inventory pending Phase 1+)
Discovery Service         ALIGNED
Authentication Service    MODIFICATION_REQUIRED (demo roles/seed data)
Infrastructure Baseline   MODIFICATION_REQUIRED (prior-project naming — CHG-001)
```

---

# 92. Initial Next Actions

The initial tracker should list:

```text
1. Review existing API Gateway.
2. Review existing Discovery Service.
3. Review existing Authentication Service.
4. Review existing infrastructure.
5. Compare against current platform architecture.
6. Record required modifications.
7. Create Phase 0 notes.
8. Begin foundation alignment.
```

---

# 93. Repository Instruction for Future Agents

A repository-level instruction should tell implementation agents:

> Before performing significant implementation work, read the architecture documents relevant to the task, the Implementation Roadmap, the Requirements Traceability Matrix, the current Implementation Progress Tracker, current Phase Notes, open Risks, open Blockers and relevant ADRs.

And:

> After significant implementation work, update the applicable project-execution records before considering the task complete.

---

# 94. Prohibited Agent Behaviour

Implementation agents should not:

- silently change architecture;
- create duplicate project registers;
- mark untested functionality as verified;
- ignore open blockers;
- hide failed tests;
- delete unresolved risks because they are inconvenient;
- implement deferred commercial functionality without requirement change;
- rebuild reusable infrastructure without justification;
- create new microservices without architectural reasoning.

---

# 95. Required Agent Behaviour

Implementation agents should:

- preserve architectural boundaries;
- document meaningful changes;
- create regression tests;
- update progress;
- record risks;
- record blockers;
- write ADRs when necessary;
- maintain requirement traceability;
- leave clear implementation handoffs.

---

# 96. Final Delivery Governance Model

The complete execution loop is:

```text
Architecture
     ↓
Requirements
     ↓
Roadmap
     ↓
Progress Tracker
     ↓
Implementation
     ↓
Testing
     ↓
Phase Notes
     ↓
Risks / Blockers
     ↓
Changes / ADRs
     ↓
Readiness Check
     ↓
Verified Milestone
     ↓
Next Phase
```

---

# 97. Final Principle

The project should never reach a state where:

> **The software exists, but nobody can clearly explain what has been completed, what changed, what remains, what is risky, or why important decisions were made.**

Developers and implementation agents therefore share responsibility not only for writing code but also for preserving the implementation history.

The operating rule is:

```text
Before Work
   ↓
Understand Current State

During Work
   ↓
Implement + Test + Record

After Work
   ↓
Update Progress + Risks + Decisions + Handoff
```

The final requirement is:

> **Every significant implementation phase must leave behind enough structured documentation that another competent developer or agent can understand the current state of the system, identify completed and outstanding work, understand known risks and decisions, and continue implementation without relying on undocumented knowledge.**
