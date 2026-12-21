# NileLearn — Frontend Integration Policy, Test Matrix, Execution Plan and Delivery Contract

**Read with:** `00`, `01`, `02`, `03`. This file removes ambiguity about how to implement frontend flows when backend coverage varies. Do not stop at a beautiful mockup. Do not silently create backend features. Do not break working integrations.

## 1. Start by discovering the existing stack, tools and skills

Before implementation inspect:

- Repository `AGENTS.md` and all relevant frontend-specific agent instructions/skills; **use the installed frontend, UI/UX, design-system, accessibility, browser and test skills when available**. Do not assume any named skill is installed: discover the repository/runtime inventory first.
- Actual frontend framework/version, routing system, build scripts, lockfile/package manager, language rules, lint, test setup, component libraries, Tailwind/CSS conventions, icons, forms, API/query helpers, state management, auth store, existing theme and image assets.
- Current endpoint clients; backend route contracts; generated types; real service availability; mock infrastructure, if any.
- Existing tests (unit, component, Playwright/Cypress), app shell, pages, screenshots and current production UI; run baseline checks before large refactors.
- Current phase and trackers. **Do not assume Phase 9**; owner said *approximately* Phase 9.

**Do not create a new Next.js/React/Vite app, router, auth system, component kit or style framework** if the existing project already has one. Build within the actual frontend. An additional component-development/visual-preview tool may be used only if it fits the existing stack and does not duplicate production routing.

## 2. One feature interface, two explicit execution modes

Each capability must expose one coherent UI-facing contract. Suggested abstraction (adapt to actual stack; conceptual TypeScript, not mandatory names):

```ts
type DataOrigin = 'server' | 'local-preview';
type FeatureReadiness = 'real-connected' | 'partial' | 'preview-only' | 'unavailable';

interface FeatureResult<T> {
  data: T;
  origin: DataOrigin;
  updatedAt?: string;
}

interface LearningRepository {
  listResources(query: ResourceQuery): Promise<FeatureResult<ResourcePage>>;
  getResource(id: string): Promise<FeatureResult<ResourceDetail>>;
  // Add only operations actually used by current UI.
}
```

**Required design:** `ExistingRealClient` for actual backend operations; `LocalPreviewClient` for unsupported demonstration operations; a small configuration/feature-capability resolver; shared typed view-model mapping; UI that clearly surfaces `origin`. Do not create separate duplicate page trees for real and preview. Reuse existing repository/client patterns if already appropriate.

### 2.1 Reality matrix — mandatory per feature/operation

Document each operation, not only the overall page:

| Capability | Existing API verified? | Default UI behavior | Required label if simulated |
|---|---|---|---|
| Sign-in / auth | Inspect | Use real existing auth; do not fake real login | Preview auth only in isolated demo harness, never real |
| Learner profile / progress | Inspect | Use Phase 4 APIs if present | `Preview progress — not synced` |
| Discover / curriculum / resources | Inspect | Query real published catalogue when available | `Preview content` |
| Reader/book content | Inspect | Render permitted real content | `Sample reading content` |
| Notes/bookmarks/reading position | Inspect per write | Real reads/writes where present; preview fallback separate | `Saved in this browser only` |
| Practice / assessments / results | Inspect per operation | Use existing authoritative attempt/submission/marking | `Practice preview — scores not recorded` |
| Question banks/publication | Inspect | Use actual owner-scoped API | `Preview draft — not published` |
| Knowledge create/publish | Inspect | Use existing DRAFT→PUBLISHED API when real | `Preview draft — not uploaded or published` |
| Assignments/class audience | Inspect | Real only with verified assignment/relationship API | `Assignment preview — not sent to learners` |
| Reports | Inspect | Real authorised metrics | `Preview analytics — sample data` |
| Messaging | Inspect | Real send only when delivery endpoint exists | `Local preview — not sent` |
| Study groups | Inspect | Real join only when supported | `Preview group — not joined on server` |
| Calendar/events | Inspect | Real create/update only when supported | `Preview event — saved on this device` |
| AI Explain/Hint/Simplify/Example | Inspect provider/config | Real API if available; unavailable state otherwise | `Static preview example — not AI generated` |
| Virtual Laboratory | Existing implementation | **Leave unchanged** | No new simulated lab or UI |

### 2.2 Preview behavior (not dead mocks)

A missing backend does **not** mean a static page. Build a full UX demo that behaves like an application:

- Define deterministic, varied fixtures matching the current domain shape (biology, mathematics, science, etc.) using clearly fictional records. No real person's private data in fixtures.
- Use IDs prefixed/typed so they cannot be mistaken for actual server IDs. Keep preview IDs from reaching backend endpoints.
- Persist preview edits in a **scoped local preview store** so navigation, editing, filtering, selection, create/update/delete, marking in simulated practice, and refresh work. Use the existing state/cache approach; for persistence prefer `localStorage` or IndexedDB as fits requirements and existing stack. Guard server-side rendering and storage errors. Provide a **Reset preview data** action.
- Preview state must be isolated by demo persona; do not cross-contaminate with production learner/educator records. Don't let persona selection alter JWT claims or real permissions.
- At point of action and in the affected record UI, show explicit truthful status: e.g., `Preview — not uploaded`, `Local only`, `Not sent to learners`, `Sample data`. A subtle global badge alone is insufficient for actions with real-world consequences.
- If UI mixes real and demo, visually separate datasets and never combine preview items in server-generated counts, scores, reports or activity logs.
- Include local failure/validation simulation test hooks if needed to demonstrate retry/error UX, but do not deliberately make default demo flaky.
- Do not store credentials, API keys, real sensitive learner data, hidden real assessment answers or raw JWTs in browser preview storage.
- **No pretending to transmit:** local message/assignment/group/calendar/publish actions must never use language such as "Sent", "Published to all learners", "Notified teachers", "File uploaded to server" unless real backend confirms it.
- A future API switch should require changing the feature adapter/client mapping, not rebuilding the page and all forms.

### 2.3 Real API policy

- Do not invent endpoints, statuses, permission strings or response fields. Derive them from current source/contracts; retain existing API error handling.
- Do not bypass the API gateway/auth scheme used by the existing app.
- Respect JWT/session lifecycle, CSRF rules where applicable, request cancellation, timeouts, schema validation and server-side permissions.
- Use typed mapping to normalize server responses to page view models, but do not discard important statuses, IDs or relationships.
- Do not construct feature availability solely from a successful health check; verify actual endpoint and permissions.
- If new UI requires missing backend, create `docs/frontend-experience/backend-alignment-backlog.md` with exact user action, desired request/response fields, existing partial API, permission expectation, error cases, data ownership and recommended service; **do not implement backend in this frontend-focused task**.
- In mixed capability, e.g. real question creation but absent classroom assignment, a real question persists via backend while assignment remains clearly preview and cannot be attached to a real learner through made-up operations.

## 3. Screen status & acceptance ledger

Create and keep current `docs/frontend-experience/screen-implementation-matrix.md` with one row for **every S01–S32** plus lab regression row:

`Screen ID | Reference(s) | Existing route | Final canonical route | Existing component(s) reused | Read API | Write API | Backend readiness | Visual status | Interaction status | Desktop test | Mobile test | A11y test | Remaining gap`.

Allowed status terms:

- `ALIGNED_REAL_VERIFIED`: existing backend integration and full UI flow verified.
- `ALIGNED_PREVIEW_VERIFIED`: complete front-end flow verified with **explicit preview semantics**, backend not implemented.
- `PARTIAL`: a specific control/route/scenario still fails; must have issue link.
- `BLOCKED`: genuine unresolved repo/environment/security blocker, with reason.
- `NOT_STARTED`: not yet worked.
- `LAB_PRESERVED`: lab navigation/regression tested; not redesigned.

Do not use blanket `DONE` to conceal backend gaps. In final reporting, separate **frontend-complete** from **system-integrated**.

## 4. Required test strategy

Use the existing test toolchain and scripts. The exact command names depend on repo discovery; **do not assert unrun `npm test`, Playwright or screenshot evidence**. Add tests in the established project structure.

### 4.1 Static/component tests

- No duplicate canonical routes/nav items; all visible nav links have destinations.
- Shared components render across learner/educator contexts without accidental permission leak.
- Cards preserve title, type, descriptive labels with missing metadata; images have accessible alt/fallback.
- Input validation and field errors for login, notes, assignment editor, resource authoring and scheduling.
- Search+filter+sort+pagination truly affect results and restore state.
- Reader note keyed to resource + chapter/page/anchor, edit/delete and bookmark toggle persist as expected.
- Question state machine (unanswered/answered/submitted/released), no second submission, correct answer hidden in real assessment mode.
- Preview records cannot be passed to real API clients; preview origin is visibly marked.
- Date/time formatting and event scheduling validation; no static date copied from screenshot.

### 4.2 Accessibility checks

- Automated axe or equivalent where available, and targeted manual keyboard tests.
- Skip to content, landmark/heading order, explicit labels, form messages associated with fields, high enough contrast, visible focus, no keyboard traps except proper modal focus trap.
- Menus/drawers/dialogs: Escape, focus trap/return, keyboard operation. Responsive navigation doesn't lose selected route.
- Charts have accessible summaries or tables. Progress values announced. Flashcard reveal is operable without hover.
- Touch targets comfortable (~44px where practical); no horizontal page overflow at 320/375/390px on core routes.
- Reduced-motion setting respected; no motion essential to convey assessment/learning status.

### 4.3 Browser end-to-end tests (real paths when available, preview otherwise)

**Use explicit test names** so QA can evaluate scope. Minimum cases:

| ID | Browser scenario | Mandatory checks |
|---|---|---|
| UI-E2E-001 | Public landing → sign-in route | Mobile header works, CTA route correct, real auth unaffected |
| UI-E2E-002 | Independent learner home | No organisation needed; Continue/Discover/Practice links work |
| UI-E2E-003 | Discover filters | Search + multi-filter + clear + detail + back preserve state |
| UI-E2E-004 | Reading notes | Open resource, jump chapter, create/edit/delete note, bookmark, reopen |
| UI-E2E-005 | My Learning resume | Start content, navigate elsewhere, reopen correct resource/position |
| UI-E2E-006 | Practice | Answer multiple questions, feedback, completion, legitimate progress |
| UI-E2E-007 | Assessment | Published attempt, answer, confirm submit, locked state, released/pending result |
| UI-E2E-008 | Safe assessment payload | No answer-key leakage in learner-visible real data, 403/ownership as existing backend permits |
| UI-E2E-009 | Learner progress | Progress history backed by real endpoints or visible preview; no fake scores |
| UI-E2E-010 | Flashcards | Reveal/next/previous/review summary/refresh |
| UI-E2E-011 | Educator learner views | Own class/learner only, 403 for non-owned where backend supports |
| UI-E2E-012 | Knowledge authoring | Draft → review → publish where real API; else labeled preview without server side effects |
| UI-E2E-013 | Assessment authoring | Question bank → draft assembly → publish once; re-publish denied per actual API |
| UI-E2E-014 | Assignment creation | Basics → content → audience/date → review → save, reopen; no fake real assignment |
| UI-E2E-015 | Educator submissions/reports | Filter, view detail, feedback where real; charts/table consistent |
| UI-E2E-016 | Study groups | Browse group, open, join/leave real/preview with truthful status |
| UI-E2E-017 | Messages | Open thread, compose and send or explicitly local preview; status truthful |
| UI-E2E-018 | Calendar | Navigate month, open event, create/edit if supported/preview, timezone |
| UI-E2E-019 | Settings | Edit supported preference, cancel, save, refresh; no fake security operation |
| UI-E2E-020 | AI fallback | No key/unavailable → graceful state; Reader and Practice remain functional |
| UI-E2E-021 | Virtual lab regression | Existing lab route loads, existing interaction controls still work, no UI rewrite |
| UI-E2E-022 | Mobile connected learner flow | On 390px phone, Home → Reader → Notes → Practice → Result |
| UI-E2E-023 | Mobile educator editor | On 390px phone, assignment editor steps, validation, review and save |
| UI-E2E-024 | Narrow-screen and keyboard | 320px critical routes, keyboard dialogs/menus/tab order, no overflow |
| UI-E2E-025 | Preview separation | Local preview records never appear in real API collections or as real server success |

Run desktop Chromium and mobile device emulation for core cases; add another browser if existing CI supports it. Exercise real server integration in an environment with appropriate fixture accounts where possible. If credentials/services absent, mark exact tests **not run**, run preview and component alternatives, and report limitation transparently. Never create real accounts or change production data just to get a passing test.

### 4.4 Visual regression and responsive snapshots

Capture screenshot baselines of S01, S02, S03, S04, S06, S08 (+ Notes drawer), S10, S14, S15, S16, S17 (unavailable), S19, S20, S22, S24, S25, S27, S28, S29 and the existing lab route **unchanged**. Snapshot at approximate 1440, 834, 390; check 320 critical path. Compare changes for typography, scale, overflow, density, spacing, chart readability, sticky UI and modal overlays. Snapshot tests supplement but **do not substitute for interaction tests**.

## 5. Incremental implementation gate

For each vertical slice:

1. Read the related `Fxx` flow, `Sxx` specifications, image references, existing route and actual clients.
2. Map existing components and backend operations. Preserve proven behavior and avoid duplicating routes.
3. Implement shared foundation changes in small diff; add component tests.
4. Build/refine screen and wire its real or preview adapter; every visible CTA must be meaningful.
5. Run static checks, unit/component tests and relevant browser flow on desktop and phone.
6. Check auth/ownership and truthful preview behavior.
7. Update screen matrix, integration backlog and progress notes with **actual** evidence.
8. Continue automatically to next unfinished frontend slice; do not pause for routine design questions or each route/phase boundary.

**Suggested concrete sequence**:

- Slice 0: audit + documentation + existing app/test baseline.
- Slice 1: tokens, shell, nav, core primitives and route safeguards; lab non-regression.
- Slice 2: S01–S07, F01–F03 — public, auth, Home, discover, My Learning, Library.
- Slice 3: S08–S10, S17, F04/F08/F19 — Reader, notes, bookmarks, flashcards, AI context.
- Slice 4: S11–S16, F05–F07 — Practice, Assessment, Result and Progress.
- Slice 5: S22–S25, S28, F09–F11 — Educator home, learners, Knowledge, assessments.
- Slice 6: S26–S30, F12–F14 — assignment editor/list, submissions, reporting.
- Slice 7: S18–S21/S31/S32, F15–F18 — collaboration, calendar, settings, tutor Preview.
- Slice 8: cross-flow visual/accessibility/regression QA and evidence.

Actual order may be adjusted if repo evidence shows a working reusable route that should be preserved/refined first. Do not delete verified feature work to satisfy a predetermined order.

## 6. Performance, privacy, security and stability requirements

- Reuse app's lazy loading, suspense, caching and request deduplication; avoid importing the entire content browser or a heavy chart/PDF renderer into global shell.
- Prefer server-side/real API pagination for large datasets. Provide skeletons and no-data states without full-page flashing.
- Do not put secrets in preview fixture/local storage; sanitize rich content and user-entered rendering against XSS; handle PDFs safely using existing approved renderer.
- Do not send real personal data to third-party image/analytics/AI services merely to beautify screens. Hide or mask preview names as fictional.
- Restrict image sizing and prevent cumulative layout shift; compress/optimize legitimate app imagery in its existing pipeline. Original reference PNGs are design artifacts; **not** assets to blindly ship to all users.
- UI permission checks are for experience only; preserve server ownership/403 behavior and do not request broad user lists without authorization.
- Avoid breaking `Virtual Laboratory` by isolating CSS scopes, reader styles, reset CSS and other global style changes. Test its core interaction after shell/token changes.

## 7. Documents to create/update inside repo

Prefer existing docs structure and naming. At minimum maintain:

- `docs/frontend-experience/implementation-audit.md` — as-is audit with routes, components, skills/tools, API inventory, preserve/refactor decisions.
- `docs/frontend-experience/screen-implementation-matrix.md` — S01–S32 + lab statuses and evidence.
- `docs/frontend-experience/interaction-and-design-decisions.md` — only significant UX tradeoffs/ADRs, no giant duplicated prose.
- `docs/frontend-experience/backend-alignment-backlog.md` — precise missing endpoint/contract gaps; **not** a request to build them now.
- `docs/frontend-experience/verification-evidence.md` — exact commands, tested builds, browser paths, device widths, test counts, issues and limitations, with screenshots if repo conventions allow.
- Update relevant phase tracker, phase notes, change register and UX/architecture documentation according to `AGENTS.md` and actual project state. Do not invent statuses or overwrite earlier verified records.

## 8. Definition of DONE and final handoff format

Final deliverable must include **implemented source code**, not merely a PDF/Figma/static design or generated screenshot. The agent's final summary must contain:

1. Exact original frontend routes/components inspected and what was kept vs refactored.
2. Unified navigation/design-system work and changed file groups.
3. Canonical screen matrix: counts **real-integrated verified**, **preview-verified**, **partial**, **blocked**, and **not started**; lab preserved.
4. Working journeys demonstrated for independent learner and educator, including at least one desktop and one mobile browser run.
5. Backend-alignment backlog with each unavailable operation clearly identified, not falsely marked complete.
6. Commands actually executed with outcomes; failures/test limitations clearly separated.
7. Visual/accessibility/keyboard issues resolved and remaining issues recorded.
8. Git working-tree status and files modified; follow `AGENTS.md` for staging/commit. Never add the coding agent as co-author or in other commit attribution.
9. Next incremental frontend action, and continue autonomously until focused frontend scope is verified unless an actual stop condition applies.

**Successful outcome:** a visitor, independent learner, educator, and a preview-only tutor (where relevant) can navigate a polished coherent experience. Core real APIs still work. Unsupported backend capabilities are still demonstrable as truthful, functional frontend previews. The virtual lab is still there and operational, untouched by a redesign. No duplicate or decorative dead-end pages remain.
