# NileLearn — Design System, App Shell, Navigation and Interaction Standards

**Applies to:** all non-laboratory frontend UI produced or improved under this brief. **Visual direction:** learn from the references' crisp blue/white academic interface, but create a cleaner, calmer, better-composed, accessible, more polished system. **Do not pixel-copy reference mistakes or embed screenshots as the UI.** Preserve actual app branding if the repo has an approved, newer identity.

## 1. Product UX principles — implementation rules

1. **Learning takes centre stage.** On a lesson screen, content occupies most of the space; utility panels are available without overpowering it. On Home, the next meaningful action appears before analytical detail.
2. **Progressive disclosure.** Show a clear primary action, then supporting information. Keep advanced filters in filter panels/drawers and long metadata in details.
3. **Consistent patterns, not identical screens.** Lists, cards, filters, empty states, dashboards, side sheets, status chips and navigation share primitives. A reader, quiz and authoring wizard may have specialized composition.
4. **Discoverable interactions.** Visible affordances; every clickable element has hover/focus/pressed/disabled states and correct semantics. Do not rely on hidden gestures.
5. **Continuity.** Preserve route/query filters/back behavior; save frontend drafts/reader position appropriately; confirm destructive actions; tell users whether data is synced or preview-only.
6. **Context-sensitive UX.** Learner first; educator workflows have their own information density and tools. Organisation-specific navigation appears only for supported relationships, never as a learner prerequisite.
7. **Truthful statuses.** `Published`, `Submitted`, `Scored`, `Synced`, `Scheduled`, `Sent`, `Saved`, `Assigned` should reflect the data source that actually performed the action; otherwise mark `Preview` clearly.
8. **Accessible by default.** WCAG 2.2 AA target; full keyboard support; usable focus order; status messages announced; minimum practical tap targets; tooltips are supplementary, never the only label.

## 2. Visual style and concrete token baseline

**Before applying values:** inspect existing CSS/theme or component framework. Reuse a coherent established token system if it meets this direction. Do not introduce two competing color frameworks or duplicate `Button`, `Dialog`, `Tabs` implementations. The values below are **the desired visual baseline** when the existing repo lacks suitable approved tokens; adapt semantic naming to the stack.

### Palette (light mode)

| Token/usage | Target | Notes |
|---|---|---|
| `--primary` | `#2563EB` | Blue primary action, active nav, links; white text on blue where contrast passes |
| `--primary-hover` | `#1D4ED8` | Primary interactive hover/active |
| `--primary-subtle` | `#EFF6FF` | Selected sidebar items, calm emphasis |
| `--canvas` | `#F6F8FC` | Page background |
| `--surface` | `#FFFFFF` | Cards, dialogs, panels |
| `--surface-alt` | `#F8FAFC` | Subtle sections, table hover |
| `--text` | `#0F172A` | Primary content |
| `--text-muted` | `#475569` | Secondary labels; avoid faint gray text |
| `--border` | `#E2E8F0` | Dividers, input boundaries |
| `--focus` | `#2563EB` | Visible focus ring with sufficient surrounding contrast |
| `--success` | `#15803D` | Verified success (with icon/text, not color alone) |
| `--warning` | `#A16207` | Requires attention (text+icon) |
| `--danger` | `#B91C1C` | Errors, destructive actions |
| `--info` | `#1D4ED8` | Informational notices |

**Dark mode:** if the repo already supports it, implement equivalent semantic tokens (`canvas` approximately `#0B1220`, `surface` approximately `#111827`, `text` approximately `#F8FAFC`, `border` approximately `#334155`) and check contrast in all states. If no dark mode currently exists, keep the architecture token-ready and do not postpone shipping the fully tested light mode to invent a new theme framework. **Do not hard-code colors throughout pages.**

### Typography, rhythm, shapes

- Use the repo's existing approved font and loading mechanism; if none, use an accessible system sans-serif stack (do not import font binaries). Body base **16px**, line-height ~1.5–1.65. Small secondary text may be 13–14px if contrast and legibility remain good; avoid tiny 10–11px dashboard labels.
- Type hierarchy: page title **28–32px/600–700** desktop, **24–28px** mobile; section **18–22px/600**; card title **16–18px/600**; body **15–16px**; metadata **13–14px**.
- 4px spacing rhythm; common steps 4/8/12/16/20/24/32/40/48. Normal card padding **20–24px** desktop / **16px** phone. Standard gaps **16–24px**.
- Standard card border 1px, radius **12–16px**, subtle neutral shadow only where it helps hierarchy. No giant random gradients or 15 distinct card styles. Buttons and inputs typically 40–44px high; tall mobile primary CTA 44–48px.
- Use one icon family already present (prefer existing Lucide or equivalent). Standard sizes 16/18/20/24; never use emoji as product navigation icons.
- Use actual relevant licensed/provided/attributable imagery for subjects/resources. Never use screenshot mockups as content assets; avoid random stretched stock photos; always show fallback covers and useful alt text.
- Status color must also contain text/icon. Progress bars must have accessible text values.

### Density and consistency

- Desktop content maximum readable main width approximately **1200–1440px** for dashboard grids; **700–840px** for continuous prose in lesson reading area.
- Learner Home emphasizes three actions: **Continue**, **Find something to learn**, **Practice/Review**; secondary activity below.
- Educator Home emphasizes: **What needs attention**, **Classes/Learners**, **Assignments/Assessments**, then reporting.
- Tables are acceptable for educator management at desktop but become stacked cards or horizontally controlled views on phone; do not force a 14-column table onto mobile.
- Cards used for content discovery must show actual differentiating information: subject/topic, type, learning level if known, author/provider if known, duration only if known, action, real availability.
- Avoid invented performance values, fake test results, fake user counts, or contradictory dates. Preview fixtures must be explicitly attributed to preview mode.

## 3. Responsive app shell (shared, role-aware)

| Width | Behavior |
|---|---|
| ≥1280px | Left sidebar approximately 232–248px, top bar 56–64px; responsive content grid; optional contextual rail only when useful |
| 768–1279px | Collapsible sidebar or compact navigation; 2-column grids as space allows; no overlapping right rail |
| <768px | Drawer/off-canvas navigation; persistent compact top bar; single-column page; filter panel becomes bottom sheet/drawer; reading and assessment maximize content width |
| ~320–375px | Essential flow still usable without horizontal page overflow; one action per line if necessary; accessible keyboard/scroll behavior |

**Top bar:** product logo links to current workspace home; global search opens real search results/command panel when supported; notifications show real unread counts or honest preview indication; profile menu shows actual signed-in user or demo persona banner. Hide unused actions instead of decorating the header.

**Navigation:** one canonical route per destination. Active route is obvious; nested context via breadcrumbs. Sidebar always has consistent order/labels and avoids duplicate `Library` or `Discover` entries. Ensure keyboard navigation and a skip-to-main link. Mobile drawer closes on navigation and Escape; keep focus trapped and restored appropriately.

### Persona navigation defaults (only display permitted destinations)

**Independent learner workspace:** Home; Discover; My Learning; Library; Practice; Assessments; Progress; optional Study Groups, Messages, Calendar; Settings. Reader notes/highlights/bookmarks are **inside Reader and My Learning**, not three competing sidebar apps. AI assistance is contextual and available only when configured/authorised. Virtual Laboratory link remains present wherever already supported, and its current behavior is preserved.

**Educator workspace:** Dashboard; My Classes/Teaching; Learners; Content & Resources; Assignments; Assessments; Reports; Calendar; optional Messages/Study Groups; Settings. Combine resource library and content-management navigation unless genuinely different domains require separate destinations. A learner-scoped profile is a detail page, not another full dashboard app.

**Tutor/coach:** build on educator patterns but show only real relationship-scoped content when available. If relationships are not implemented, expose this only as a **Preview workspace with a clear banner**, not real access to learners.

**Public:** Landing; Explore (only public content); Sign in; Registration/Reset only when supported by current auth or a clearly marked frontend demonstration. Authenticated access and preview persona choices must not bypass real server-side permissions.

### Access and authorization rules

- Backend authorization remains authoritative; **do not infer permission from visually selecting a role**.
- `User` authentication principal is not automatically the learner domain identity. Check actual learner-profile API/data. Respect independent learner onboarding.
- Do not expose educator authoring tools to ordinary learners if not authorised, even if screenshots display them.
- Do not invent student records for real users or show other learners' private performance.
- For unauthorised access display an accessible 403 page with a safe route back; do not silently redirect into another person's workspace.
- Preview personas/test data are development-only and never grant real backend permissions; segregate from production auth and API clients.

## 4. Required reusable component primitives

Implement these by composing/reusing the existing component library; do not introduce clones:

1. `AppShell`, `WorkspaceNav`, `TopBar`, `Breadcrumbs`, `PageHeader`, `ResponsiveContainer`, `ContextPanel`.
2. `Button` (primary/secondary/ghost/destructive), `IconButton` (accessible name), `Link`, `Menu`, `Tooltip`, `Badge/StatusChip`.
3. `Input`, `Textarea`, `Select`, `Combobox`, `Checkbox`, `Radio`, `DateTimeInput`, `FormField` (label/help/error), rich editor only if an existing reliable editor exists.
4. `Dialog`, `ConfirmDialog`, `Drawer`, `Tabs`, `Accordion`, `Popover`, `Toast/LiveRegion`.
5. `Card`, `ResourceCard`, `CourseCard`, `LearningResumeCard`, `AssessmentCard`, `AssignmentCard`, `UserSummaryCard`.
6. `SearchBar`, `FilterBar`, `FilterDrawer`, `SortSelect`, `Pagination`, `DataTable`, mobile list presentation.
7. `ProgressBar`, `ProgressRing`, `MetricCard`, `ActivityTimeline`, `ChartPanel` with accessible summaries.
8. `EmptyState`, `LoadingSkeleton`, `ErrorState`, `PermissionDenied`, `OfflineNotice`, `PreviewModeNotice`.
9. `ReaderFrame`, `TableOfContents`, `ReaderToolbar`, `AnnotationPanel`, `ReadingPositionIndicator`, `DocumentFallback`.
10. `QuestionCard`, `QuestionNavigator`, `AssessmentTimer` if required by genuine assessment policy, `AnswerFeedback`, `ResultsSummary`, `Flashcard`.

All components support typed props, responsive styles, loading/disabled/error states and keyboard/accessible semantics. Prefer the existing project tooling for components, data queries, forms, icons, styling and state. Extract shared code only where it reduces repeated behavior.

## 5. UI state contract for EVERY page

Every route must specify and implement relevant states:

- `INITIAL_LOADING`: skeleton in approximately the final layout; no flicker of protected content.
- `READY_WITH_DATA`: real or visibly preview dataset; actions reflect permissions.
- `EMPTY`: explain what is missing and offer one meaningful next step.
- `FILTERED_EMPTY`: differentiate 'no results for filter' from 'no data'; clear filters action.
- `NETWORK_ERROR`: non-destructive message, retry, preserve user input.
- `PERMISSION_DENIED`: do not expose protected data; actionable way back.
- `PENDING/SAVING`: disable duplicate submissions and show progress.
- `SAVE_SUCCESS`: meaningful confirmation stating saved **where** (backend vs preview local).
- `VALIDATION_ERROR`: inline field-specific issue and summary focus when appropriate.
- `PREVIEW`: visible `Preview — not synced` banner/tag at feature scope, not a misleading polished production badge.
- `MOBILE/KEYBOARD`: responsive reading order, adequate controls and focus management.

Use human copy: e.g. "No lessons started yet. Find a subject to begin." not "Empty dataset." Avoid alarming generic network toasts for validation errors.

## 6. Interaction conventions

- `Enter` submits a form when expected; `Escape` closes a dialog/drawer; tabs use correct keyboard behavior; focus returns after close.
- Filters update results and counts; filter state is reflected in URL query params where feasible; search has clear and no-result affordance; pagination actually changes data.
- Data writes use explicit confirmation for destructive actions, resilient optimistic behavior only when rollback is defined, and prevent accidental double-save.
- Edits on Reader and assignment editor support draft persistence appropriate to actual backend capability; warn about unsaved real changes; no false claim of cloud sync.
- Reader notes and highlights are anchored to the **document/chapter and text selection**, never just to a random global array. If exact positioning is not technically reliable for a media type, fall back to page/chapter anchored notes and document the limitation.
- Assessment attempts must not reveal answer keys, grading rules, hidden rubrics or model solutions before authorised release. Fake preview marking results must be clearly marked, and real backend grading rules must not be overridden.
- If AI is unconfigured, show a graceful contextual state and let reading/practice continue; do not invent generated explanations presented as real model output.
- Statuses, due dates and scores use timezone-aware formatting with user locale and exact server values when connected; reference screenshots' example dates are not product defaults.

## 7. Visual QA and design handoff artifacts

Capture real screenshots (not external mockup renders) of each implemented canonical route at **desktop ~1440px**, **tablet ~834px**, **phone ~390px** and at least one narrow viewport ~320px for critical journeys. Compare typography, spacing, component density, placement, content hierarchy, and states across screens. Target a single recognizable NileLearn UI while allowing distinct purpose-built Reader and authoring layouts.

**Keep the most useful patterns from references:** clear navy/blue active navigation, simple academic cards, polished content covers, focused reading layouts, contextual notes, actionable progress summaries, clean role-specific dashboard toolbars. **Do not copy:** too many competing sidebars, tiny text, decorative numbers, mixed learner/teacher controls in one navigation, duplicate assignment creation routes, multiple competing libraries, fictional data and charts presented as live, or a lab mockup substituted for the existing simulator.
