# NileLearn — Frontend Experience Implementation Mandate

**Status:** Owner-directed implementation brief. **Purpose:** Upgrade and complete a cohesive, high-quality, end-to-end frontend experience against the **actual existing repository**, informed by 24 illustrative UI references. **Scope:** FRONTEND-FIRST. **Explicit exclusion:** no virtual-laboratory UI redevelopment in this workstream.

> **Instruction to the coding agent:** Read this document and the five accompanying Markdown documents in order, examine the `references/R01–R24` PNGs, read repository `AGENTS.md`, and inspect the real frontend before writing code. Execute this brief autonomously using the decision rules below. Do not ask routine design or implementation questions. Do not assume the current frontend is empty or that screenshot artwork defines backend behavior.

## 1. Outcome and non-negotiables

The end result must be a **single coherent NileLearn web application**, not a collection of disconnected screenshot clones. Implement useful **real interactions** across complete journeys for learners and educators, plus frontend-ready tutor/organisation-oriented experiences when supported by the existing product requirements. The existing frontend is already functional in parts; **preserve it, improve it, extend it, and keep its real integrations operational**. Some capabilities lack a backend: implement a **clearly identified, realistic, stateful frontend preview adapter** for those flows, with a path to replace it with a real API later. No unrelated backend implementation or migrations are authorised by this brief.

Non-negotiable constraints:

1. **Inspect before modifying.** Read `AGENTS.md`, UX architecture, phase plan, trackers, route tree, auth and role logic, components, API clients, tests, assets, build config, and design tokens. Verify the phase in the repo; the owner suggested approximately Phase 9 but this is not a fact to assume.
2. **Preserve proven features.** Existing routes, backend calls, permissions, accessibility, working journeys, and accepted tests should not regress. Refactor incrementally, not via a blank-slate rebuild.
3. **The Virtual Laboratory is explicitly out of scope.** Do not delete, rename, replace, restyle globally into breakage, change the lab's execution mechanics, or recreate the lab. Preserve its working route/navigation and existing components. Reference `R19` is **context only**. Verify lab regression/navigation after global shell changes.
4. **No duplicate experiences.** One canonical Learner Home, My Learning, Discover, Library, Reader, Practice, Assessment, Progress; one canonical educator assignment editor; role-specific variations built on shared components. Consolidate duplicates only after reviewing actual behavior. Do not delete unique functionality in the process.
5. **Independent learner first.** The learner must not require membership of a school, class, coach, tutor, or organisation to discover, learn, read, practice, take eligible assessments, use available AI help, and view progress. Educator/class/organisation features should be additive and scoped to real permissions.
6. **Frontend-first, backend-respectful.** Use the existing backend whenever implemented. Where absent, provide stateful, deterministic preview flows behind replaceable adapters. Never quietly present simulated payments, published content, assessment grades, sent messages, account changes, organisation assignments, or AI responses as confirmed by a real backend.
7. **Every visible interactive element must work.** No dead CTA, inert icon, fake paginator, decorative search box, unresponsive filters, or button that always shows a generic success toast. If an action is unsupported in production, either route to an explicit functional Preview experience or show a clearly explained unavailable state; do not pretend it succeeded remotely.
8. **High quality.** Responsive across phone, tablet, desktop; keyboard accessible; usable with a screen reader; graceful loading, empty, permission denied, error, retry, offline/network-loss where relevant; clear ownership and status; consistent visual grammar.
9. **Do not accidentally expand scope.** Preserve future labs, AI, school relationships and integrations as navigable existing capabilities, but do not invent missing backend contracts, school-only constraints, payment processing, social networking, or scientific simulation engines.
10. **Do not claim tests or features as verified unless you ran them.** Record actual evidence, blockers and deviations.

## 2. Supplied pack — required reading order

- `00-START-HERE-AGENT-MANDATE.md` — this execution contract.
- `01-DESIGN-SYSTEM-AND-INFORMATION-ARCHITECTURE.md` — exact presentation, navigation, responsive and component standards.
- `02-REFERENCE-MAP-AND-SCREEN-SPECS.md` — 24-image map, consolidated canonical screens, detailed acceptance requirements.
- `03-END-TO-END-USER-FLOWS.md` — complete user journeys and interaction rules; use these as the primary behavioral specification.
- `04-INTEGRATION-TESTING-AND-DELIVERY.md` — data adapter policy, inspection deliverables, test cases, incremental execution, and done criteria.
- `05-PREVIEW-DATA-AND-CONSISTENCY-CONTRACT.md` — coherent, explicitly fictional sample data and preview behavior while backend operations are missing.
- `../references/R01-...png` to `R24-...png` — visual inspiration; each image maps to a documented screen. **Never infer functional truth from pixels.**

Recommended location for these documents in the project: `docs/frontend-experience/` (or the repository's established documentation location). The images can be placed in an adjacent reference folder or elsewhere according to the repository's asset/documentation conventions. **Do not bundle raw image references into the deployed application unless needed by actual pages**; they are design references, not default production content.

## 3. Implementation precedence: resolve uncertainty without routinely asking

When sources disagree, apply this order:

1. `AGENTS.md`, explicit user decisions, security/privacy policies and mandatory repo conventions.
2. **Real existing backend API contracts and authorised behavior** for connected features; never break a real contract just to resemble a screenshot.
3. Approved platform domain/UX/roadmap documents for business meaning and permissions.
4. This pack for **desired frontend presentation, navigation and interaction coverage**.
5. Reference PNGs for layout/visual mood only.
6. Agent's implementation judgment for minor unspecified details.

Decision defaults:

- If an API exists, use it and preserve its authorization; adapt UX to real behavior.
- If the API does not exist, implement a **Preview adapter** with realistic local state. Label it `Preview — not synced` visibly inside the feature; it must not create misleading server-side facts.
- If a feature is partially implemented, keep its working parts real and route only missing operations to a **separate** preview state; never silently merge preview records into real records.
- If two references show the same feature, merge their best elements into **one route/flow**, not two pages.
- If references conflict with the independent-learner principle, prioritize independent learners.
- If a route name or package convention is unknown, **retain existing convention** and map canonical screens onto it rather than making up an incompatible parallel route tree.
- If a UX microdecision is unspecified, select a reversible accessible design consistent with the shared component system, record it concisely and proceed.
- Do not ask for brand colors, placeholder copy, icon choices, spacing, state names, or routine layout choices. They are defined in this pack or delegated to the current codebase.
- **Stop only** for a genuine unresolved security issue, destructive operation, auth bypass, incompatible public contract, or material owner-only domain decision. An unimplemented backend is **not** a blocker for an explicitly labeled frontend preview.

## 4. Mandatory current-code reconnaissance — before changes

Produce `docs/frontend-experience/implementation-audit.md` (or corresponding tracked location) with these tables:

**A. Existing route/feature matrix**: actual route; user persona; feature; backend endpoint/client; auth requirements; readiness (`REAL_CONNECTED`, `PARTIAL`, `FRONTEND_ONLY`, `MISSING`, `LEGACY_DUPLICATE`); existing tests; preservation decision (`KEEP`, `REFINE`, `COMPOSE`, `REPLACE_WITH_CARE`, `ADD`); risks. Do not invent results.

**B. Component/design inventory**: layouts, navigation, component libraries, CSS/Tailwind/theme, icons, typography, forms, table/grid, dialogs, toasts, skeletons, charts, book/PDF rendering, notes, assessment widgets, state/data-query library, routing, localization, responsive behavior, breakpoints and test tooling.

**C. Role/access matrix**: actual authentication roles/claims/permissions vs learner profile vs tutor/educator/organisation relationships. Never equate authentication `USER` with `LEARNER`; never grant an educator permission just because a mock profile says educator.

**D. Backend capability inventory**: for each journey in `03`, note actual available endpoints, method, resource path, request/response contract, permissions, errors, and whether API-level tests exist. For unknown features, mark `UNKNOWN` until verified; then `MISSING` only after inspection.

**E. Reference mapping**: actual routes matched to `R01–R24` and target canonical screen `S01–S28` (see `02`). Record which elements from each image are kept/rejected, with reasons. Maintain one source of truth.

**F. Screenshot baseline and risks**: capture current app desktop and mobile for key routes (when environment supports it) before making broad visual changes; identify gaps. If services cannot start, record exact failure and continue unit/component/preview development without inventing a passing live check.

After this audit, **implement**, do not end with an audit report alone.

## 5. Work order and build sequencing

**Pass A — Audit & alignment (must do first).** Inspect as above. Identify canonical routes and which current components can be retained. Create a small incremental migration plan and screenshot baseline. Preserve existing functional routes.

**Pass B — Shared foundation.** Establish design tokens, accessible primitives, shared responsive app shell, route-aware nav, search entry point, empty/loading/error states, cards, progress primitives, content cover, consistent filters, modal/drawer patterns, toast/error system, breadcrumb/back behavior, and front-end `REAL`/`PREVIEW` data boundaries. This pass must not break the lab or existing routes.

**Pass C — Public and independent learner vertical journey.** Build fully functioning public landing/sign-in as feasible, Learner Home → Discover → content detail → My Learning → Reader (notes/highlights/bookmarks) → Practice/Quiz/Assessment → result/feedback → Progress; Library, flashcards, AI assistance as supported. Cover return/resume, refresh, mobile and errors. See `F01–F08` in `03`.

**Pass D — Educator vertical journey.** Dashboard → classes/learner details → curriculum/resource library → create/assign assessments & assignments → review submissions → reports → calendar/messaging/settings; respect existing authorization and preview policy. See `F09–F15`.

**Pass E — Connected collaboration and secondary experiences.** Study groups, messages, calendar, account preferences, search, tutor-mode variants only where the product supports them; build frontend previews for missing backend operations. See `F16–F19`.

**Pass F — Hardening and evidence.** Full responsive QA, accessibility, visual consistency, route regression, lab non-regression, real/preview boundaries, automation and documentation. Resolve test failures before moving to the next slice.

Do not batch all screens into one monolithic rewrite. Use incremental cohesive vertical slices, each with tests and an updated status matrix. After completing one slice, continue autonomously unless repo policy provides a genuine stop reason.

## 6. Clear scope boundaries

**Build or improve now (frontend):** all canonical screens and journeys in `02/03`, including forms, validation, interactions, search/filter/sort, frontend draft handling, drawers/dialogs, navigable tabs, session state, undo/confirmation where appropriate, role-aware shells, realistic empty/loading/errors, and mobile layout. Integrate real APIs already present.

**Explicitly not requested now:** backend API creation, database migrations, Kafka, real payment workflows, real social messaging delivery if not already supported, account creation/SSO provider integrations if absent, production AI inference if unconfigured, organisation/coach relationships that do not exist, replacing or redesigning any laboratory simulation.

**Important:** a mock/preview is an intentionally functional UX proving a user journey, **not** a claim that the feature is complete end to end at system level. The eventual backend gaps must be documented and handed off precisely for later alignment.

## 7. Completion contract

The agent may call this focused frontend implementation **completed** only if:

- An audit establishes what was already in the app and maps it to the new canonical UI.
- The 24 references are assessed; `R19` lab is preserved and not rewritten.
- There is one unified design system and no duplicate screen/component patterns without rationale.
- Each required canonical screen is usable, linked, permission-correct and responsive.
- Each journey is exercised as a real integrated flow where possible, or an explicitly labeled stateful preview if not.
- Real backend integrations still work; preview state is never presented as live persisted server data.
- All critical UI controls are interactive; empty/loading/error/success states are intentional.
- Automated tests and actual browser checks are run and recorded; test failures are not relabeled as passed.
- Backend gaps are enumerated in an API-alignment backlog, without starting unrelated backend work.
- Project management documents and affected frontend documentation reflect actual state and verification.
- `AGENTS.md` controls Git behavior. Never insert agent coauthor/attribution trailers. Do not delete unrelated code or assets.

**Deliver a working improved frontend, not only designs, screenshots, or a planning document.**
