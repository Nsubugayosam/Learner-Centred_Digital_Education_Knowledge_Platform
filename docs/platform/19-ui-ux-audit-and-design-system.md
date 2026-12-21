# 19. UI/UX Audit, Reference Comparison, Unified Design System, and Prioritised Improvement Strategy

## 1. Executive Summary & Architectural Alignment

This document establishes the evidence-based UI/UX audit, reference-design evaluation, unified design system, information architecture, and incremental improvement plan for **NileLearn (`Open Learning`)**.

It aligns strictly with:
- [`AGENTS.md`](../../AGENTS.md) (§§1, 8–23, 39–41, 47–49, 57–62)
- [`docs/platform/12-frontend-ux-architecture.md`](12-frontend-ux-architecture.md)
- [`docs/platform/17-implementation-roadmap.md`](17-implementation-roadmap.md)
- [`docs/project-management/01-implementation-progress-tracker.md`](../project-management/01-implementation-progress-tracker.md)

### Current Platform State Verified Before UI Strategy Work
- **Completed & Verified Capability Phases:** Phases 0 through 8 (`CHG-001` through `CHG-071`) are `VERIFIED` on the live 19-container Docker Compose runtime (`PostgreSQL`, `Kafka`, `Eureka`, `API Gateway`, `Authentication`, `Learner`, `Organisation`, `Knowledge`, `Learning`, `Learner Progress`, `AI`, `Notification`, `Analytics`, `Audit`, `Laboratory`, `Frontend`, `OpenTelemetry Collector`, `Jaeger`, `MailPit`).
- **Working Next.js Frontend:** Located in [`frontend/src/`](../../frontend/src/), using Next.js App Router, TypeScript, Same-Origin HttpOnly cookie BFF routes (`/api/auth/**` and `/api/platform/**`), and verified by 19 Playwright Chromium E2E test suites (desktop + mobile viewports).
- **Non-Negotiable Strategy Rule:** Do **not** replace the working frontend wholesale, invent fake backend endpoints, or break existing accessible selectors, routes, `aria-label` contracts, or `data-testid` hooks verified by the Playwright regression suite.

---

## 2. Evidence-Based Audit of the Existing Frontend

### 2.1 Route & Screen Inventory

| Route | Component File | Primary Persona / Scope | Backend Integration (`/api/platform/**`) | Playwright Coverage | Audit Findings |
|---|---|---|---|---|---|
| `/` | [`app/page.tsx`](../../frontend/src/app/page.tsx) | Public / Independent Learner | Static entry linking to `/learn`, `/library`, `/login` | [`phase-01.spec.ts`](../../frontend/tests/phase-01.spec.ts) | Uses CSS classes (`.home`, `.actions`, `.hero-note`, `.intro-grid`, `.step`) that had **no styles** in `globals.css`. Lacks visual hierarchy for the core learner journey. |
| `/login` | [`features/auth/Login.tsx`](../../frontend/src/features/auth/Login.tsx) | All Users (`User ≠ Learner`) | `/api/auth/login`, `/api/auth/verify-otp`, `/api/auth/signup`, `/api/auth/logout` | [`auth-journey.ts`](../../frontend/tests/auth-journey.ts) | Clean 3-mode state machine (`signin`, `signup`, `otp`). Needs clearer visual framing explaining the two-step OTP flow and independent learner access. |
| `/learn` | [`features/learner/LearningHome.tsx`](../../frontend/src/features/learner/LearningHome.tsx) | Independent Learner (Primary Hub) | `learners/me`, `learning/goals`, `learning/activities`, `analytics/learners/{id}`, `curriculum/frameworks`, `curriculum/subjects` | `phase-01`, `phase-02-*`, `phase-07-analytics` | Stacks Goals, Activities, ActivitySummary, a bare text paragraph of links (`Practice with feedback · My revision · Assessments · My progress`), Frameworks, and Subjects into one long column without a clear "What should I do next?" action hierarchy. |
| `/profile` | [`features/learner/Profile.tsx`](../../frontend/src/features/learner/Profile.tsx) | Independent Learner | `learners/me`, `learners/me/preferences` | [`phase-01.spec.ts`](../../frontend/tests/phase-01.spec.ts) | Supports profile creation (404 → create) and reader preferences (`textSize`, `theme`). Functional, minimal form layout. |
| `/subjects/[id]` | [`features/curriculum/KnowledgeBrowser.tsx`](../../frontend/src/features/curriculum/KnowledgeBrowser.tsx) | Independent Learner | `curriculum/subjects/{id}`, `/topics`, `/concepts`, `library/resources/search`, `laboratory/experiments` | `phase-01`, `phase-08-laboratory` | Functional curriculum drill-down, but topics, concepts, resources, and starter experiments render as plain bulleted lists inside flat `.panel` containers. |
| `/topics/[id]` | [`features/curriculum/KnowledgeBrowser.tsx`](../../frontend/src/features/curriculum/KnowledgeBrowser.tsx) | Independent Learner | `curriculum/topics/{id}`, `/concepts`, `library/resources/search`, `laboratory/experiments` | `phase-01`, `phase-08-laboratory` | Same as `/subjects/[id]`; needs structured cards and clear badges for concept prerequisites and linked resources/practicals. |
| `/concepts/[id]` | [`features/curriculum/KnowledgeBrowser.tsx`](../../frontend/src/features/curriculum/KnowledgeBrowser.tsx) | Independent Learner | `curriculum/concepts/{id}`, `/outcomes`, `/relationships`, `library/resources/search`, `laboratory/experiments`, `ai/*` | `phase-01`, `phase-02-practice`, `phase-05-explain`, `phase-08-laboratory` | Central learning hub, but learning outcomes, prerequisite relationships, practice/revision links, reading resources, lab experiments, and 3 AI panels stack vertically without visual grouping or step guidance. |
| `/library` | [`features/library/Library.tsx`](../../frontend/src/features/library/Library.tsx) | Independent Learner | `library/resources`, `library/resources/search`, `library/bookmarks` | [`phase-01.spec.ts`](../../frontend/tests/phase-01.spec.ts) | Functional keyword + type search and saved bookmarks list; resource cards lack type badges, metadata chips, and grid responsiveness. |
| `/reader/[resourceId]` | [`features/library/Reader.tsx`](../../frontend/src/features/library/Reader.tsx) | Independent Learner | `library/resources/{id}`, `/content`, `/reader-state`, `/bookmarks`, `/highlights`, `/annotations`, `learners/me/preferences`, `ai/explain` | `phase-01`, `phase-02-practice`, `phase-05-explain` | Strong functional reader with passage pagination, text selection highlighting, bookmarks, private notes, theme/size preferences, and AI explain. Needs a visual progress bar, distinct reading surface vs. study-notebook sidebar, and clearer post-reading next-step callouts. |
| `/practice` | [`features/learning/Practice.tsx`](../../frontend/src/features/learning/Practice.tsx) | Independent Learner | `learning/practice-sets`, `learning/practice-attempts`, `/responses`, `/complete` | `phase-02-practice`, `phase-04-progress` | Supports hints, immediate feedback, retries, and response history, but visually looks identical to formal assessments. Needs encouraging, exploratory "safe-to-retry" visual framing. |
| `/revision` | [`features/learning/Revision.tsx`](../../frontend/src/features/learning/Revision.tsx) | Independent Learner | `learning/revision`, `curriculum/concepts/{id}` | [`phase-02-practice.spec.ts`](../../frontend/tests/phase-02-practice.spec.ts) | Functional revision scheduling and completion; needs clearer separation between scheduled upcoming sessions and completed history. |
| `/assessments` & `/assessments/[attemptId]` | [`features/learning/Assessment.tsx`](../../frontend/src/features/learning/Assessment.tsx) | Independent & Scoped Learner | `assessments/published`, `assessments/attempts`, `/responses`, `/submit`, `/result` | `phase-03-assessment`, `phase-06-scoped-assessment` | Enforces single attempt and authoritative server marking. Needs formal assessment framing (instructions banner, question progress header, distinct result breakdown) to contrast with exploratory practice. |
| `/progress` & `/progress/[conceptId]` | [`features/learner/Progress.tsx`](../../frontend/src/features/learner/Progress.tsx) | Independent Learner | `progress/concepts`, `progress/recommendations`, `progress/evidence`, `curriculum/concepts/{id}` | [`phase-04-progress.spec.ts`](../../frontend/tests/phase-04-progress.spec.ts) | Displays raw concept UUIDs on `/progress` unless resolved, and lacks semantic status pills (`Secure`, `Developing`, `Needs review`) and visual evidence ratio meters. **Note:** `phase-04-progress.spec.ts` asserts exact `getByRole("listitem")` counts (`1`, `2`, `3`) on `/progress/[conceptId]`, so only the evidence history list may render `<li>` items on that route. |
| `/laboratory` & `/laboratory/[id]` | [`features/laboratory/Laboratory.tsx`](../../frontend/src/features/laboratory/Laboratory.tsx), [`Bench.tsx`](../../frontend/src/features/laboratory/Bench.tsx) | Independent Learner | `laboratory/experiments`, `laboratory/attempts/*`, `ai/explain` | [`phase-08-laboratory.spec.ts`](../../frontend/tests/phase-08-laboratory.spec.ts) | Recently upgraded in `CHG-071` with 2D SVG apparatus, subject/topic/concept filters, practical notebook, and attempt history. |
| `/coaching` | [`features/coaching/Coaching.tsx`](../../frontend/src/features/coaching/Coaching.tsx) | Learner & Tutor (`TUTOR` / `LEARNER` viewerRole) | `organisations/coach-relationships`, `progress/learners/{id}/concepts`, `learning/activities` | `phase-06-coaching`, `phase-06-scoped-progress` | Clear consent-based subject-scoped relationship management and scoped progress/assignment tools. |
| `/organisations` | [`features/organisation/Organisations.tsx`](../../frontend/src/features/organisation/Organisations.tsx), `School.tsx`, `Programmes.tsx` | Learner, Educator, Org Admin | `organisations/**`, `analytics/organisations/{id}` | `phase-06-organisations`, `phase-06-school`, `phase-06-programmes`, `phase-07-analytics` | Functional multi-role workspace (consent-based membership, academic years, classes, streams, programmes, cohorts, privacy-preserving analytics). |
| `/notifications` | [`features/notification/Notifications.tsx`](../../frontend/src/features/notification/Notifications.tsx) | All Authenticated Users | `notifications`, `notifications/preferences` | [`phase-07-notifications.spec.ts`](../../frontend/tests/phase-07-notifications.spec.ts) | Clean in-app notification inbox and preference toggles. |

### 2.2 Navigation, Styling, Responsive & Accessibility Findings
1. **Navigation (`Navigation.tsx`):**
   - Renders 9 flat items (`My learning`, `Library`, `Tutors`, `Organisations`, `Laboratory`, `Notifications`, `Profile`, `Sign in`, `Sign out`) without active-route highlighting (`aria-current="page"`) or visual grouping between **Core Learning** and **Workspaces & Account**.
   - High-frequency learning destinations (`Practice`, `Assessments`, `Progress`, `Revision`) are hidden inside a plain text paragraph halfway down `/learn`.
2. **Styling (`globals.css`):**
   - Only 21 lines of compact rules. Missing design tokens for semantic states (`--success`, `--warning`, `--danger`, `--info`), elevation (`--shadow-sm`, `--shadow-md`), surface hierarchy (`--surface-subtle`, `--surface-raised`), status pills, progress meters, and responsive multi-column grids.
3. **Accessibility & Responsive Behaviour:**
   - Strong semantic HTML foundation (`<main>`, `<nav aria-label="Main navigation">`, `<section aria-label="...">`, `role="status"`, `role="alert"`).
   - Must preserve `document.documentElement.scrollWidth <= window.innerWidth` across desktop (`1280×720`) and mobile (`390×844` Pixel 5) Chromium viewports verified in every Playwright spec.

---

## 3. Evaluation of the 24 Reference UI Images (`School ui\School ui\`)

All 24 reference images in `School ui\School ui\` were visually inspected and compared against `AGENTS.md` and `docs/platform/12-frontend-ux-architecture.md`.

### 3.1 Image-by-Image Classification & Decision Matrix

| # | File Name | Depicted Screen & Persona | Useful Ideas to Adopt / Adapt | Elements to Reject (Architectural / Scope Violations) |
|---|---|---|---|---|
| 1 | `file_00000000134c8211a7fe324de96f2a43.png` | **Study Groups** (Teacher view) | Summary KPI stat cards (`stat-grid`), clean status badges (`Active`, `Completed`), master-detail overview panel. | **Reject:** Teacher-owned study groups scoped to `"Biology 101"` class; unimplemented group chat/meeting scheduler. |
| 2 | `file_0000000024808211889f0d6562341868.png` | **Assessments** (Learner view) | Clear status pills (`In progress`, `Completed`, `Not started`), structured metadata table (`Attempts allowed: 1 attempt`), distinct instructions/details card. | **Reject:** File upload (`PDF, DOC, DOCX`), overdue school homework framing for independent learners, unimplemented rubric percentages. |
| 3 | `file_00000000407c821188021473f81a4d48.png` | **Library** (Teacher view) | Search + type filter bar, resource type pills (`Book`, `Article`), featured vs. list hierarchy. | **Reject:** Teacher-only framing (`"support your teaching"`), Google Drive import, raw file download counts (`12.4K downloads`). |
| 4 | `file_0000000058148208b2101fd7b9974c0c.png` | **Messages** (Teacher/Parents/Staff chat) | Clean 3-column list/detail spacing and typography hierarchy. | **Reject Whole Screen:** Real-time chat with parents/teaching staff is out of scope (`17-implementation-roadmap.md`) and violates independent learner privacy boundaries. |
| 5 | `file_000000007fac8211bb7d5478331f5c58.png` | **Discover** (Learner view) | Subject category cards, clean filter controls, structured content cards with level/topic metadata and clear primary CTAs. | **Reject:** Star ratings (`4.8 (1.2k)`), commercial course-marketplace framing, arbitrary hour durations (`8h 20m`). |
| 6 | `file_0000000080888211a68a5898aee97421.png` | **Assignments** (Teacher management) | Progress bars inside summary rows, clear status pills. | **Reject:** Teacher homework-grading table and bulk reminder actions (not in current backend API). |
| 7 | `file_00000000847882119f6460cf3a14a452.png` | **Calendar** (Teacher weekly timetable) | Color-coded category pills and clean date formatting. | **Reject Whole Screen:** School lecture/office-hours weekly timetable does not exist in backend and assumes school scheduling. |
| 8 | `file_000000008cf48211b4b312b2b9457818.png` | **Reports** (Teacher class analytics) | Topic performance bars, clean summary KPI row. | **Reject:** `"Top Performing Learners"` leaderboard (violates `12-frontend-ux-architecture.md` §15: *"Avoid comparative ranking without educational justification"*), A–F letter grade distribution, per-student surveillance table (violates `FR-143` k-anonymity suppression < 5 learners). |
| 9 | `file_0000000091d4821191cf7cbbff28df58.png` | **Learners** (Teacher roster) | Clean progress bar component and detail drawer layout. | **Reject:** Labelling learners `"At risk"` in red badges (`12-frontend-ux-architecture.md` §23: *"Never use permanent labels; use changeable states"*), exposing learner email addresses to teachers (`AGENTS.md` §8: `User ≠ Learner`). |
| 10 | `file_000000009d9882119f91e615ef18c164.png` | **My Learning** (Learner hub) | Top 4 summary stat cards, `"Continue Learning"` cards with progress bars and `Continue →` CTAs, dedicated `"Your Learning Goal"` card, and `"Start a Practice"` callout. | **Reject:** School deadline pressure (`"Today, 11:59 PM"`) for personal learning, conflating reading percentage with course mastery. |
| 11 | `file_000000009ed48211aa4d05397b7f1bfa.png` | **Create Assignment** (Teacher wizard) | Step indicator (`1 Basic Details — 2 Content...`), clean radio-card selection for activity type (`Practice`, `Reading`, `Guided learning`). | **Reject:** Rich-text WYSIWYG editor, PDF upload, PhET external link embedding. |
| 12 | `file_00000000a31882118b3b9371f8ad5350.png` | **Learner Dashboard** (`Welcome back`) | Clear `"Continue Learning"` cards, `"Recommended for you"` row, `"Your Learning Progress"` breakdown by subject/concept, and `"Quick Actions"` grid (`Browse`, `Practice`, `Explore Library`). | **Reject:** `"7-Day Learning Streak"` gamification trophies (`12-frontend-ux-architecture.md` §15: *"Do not turn education into shallow point collection"*), single `"78% Overall progress"` ring that conflates completion with mastery (`AGENTS.md` §§13–14). |
| 13 | `file_00000000af688211b85c714f340d04e0.png` | **Book Reader — TOC view** | Clean reader header with breadcrumb (`← Library`), resource metadata badge (`Textbook`), reading toolbar (`Passage X of Y`), and structured right-hand sidebar (`Notes`, `Highlights`). | **Reject:** Star review ratings (`4.8 (124 reviews)`), raw PDF page zoom controls (`100%`), file download button. |
| 14 | `file_00000000b5088208863c9fa9f068cd98.png` | **Sign In / Split Hero** | Inspiring value proposition (`"Learn. Practise. Grow. Anywhere."`), clear 4-pillar feature list (`Rich learning content`, `Interactive practice`, `Track your progress`, `Learn together`), clean card-based sign-in form. | **Reject:** Social OAuth buttons (`Google`, `Microsoft`, `Apple`) and `"Forgot password?"` link not backed by the current OTP authentication flow. |
| 15 | `file_00000000bab082119bb9010f63b96132.png` | **Library** (Teacher resource grid) | Resource type summary cards, clean search + filter bar, well-structured resource cards with type badges and clear `Open reading` CTAs. | **Reject:** `"+ Upload Resource"` button (library ingestion is curated/backend-governed). |
| 16 | `file_00000000c0ac8211ae30cf450ab9ccb5.png` | **Learner Detail** (Teacher view) | `"Strengths"` and `"Areas for Improvement"` side-by-side cards (`12-frontend-ux-architecture.md` §23), Learning Goals summary. | **Reject:** Exposing student email (`grace.namutebi@school.edu`), uncontextualised percentage rings. |
| 17 | `file_00000000c20482118fbd6fc6cf23cbd0.png` | **Tutor Dashboard** | Clear separation of Tutor role from School Teacher role, subject-scoped learner list, quick actions to view progress or assign learning. | **Reject:** `"Learner Satisfaction 4.8/5"` star ratings, video-call `"Join"` session buttons, `"At risk"` red badges. |
| 18 | `file_00000000c95c8211b3addd5ecfefc97e.png` | **Public Landing Page** (`A brighter future through learning`) | Two-column hero with clear headline, 4 value-proposition feature cards (`High-quality content`, `Interactive practice`, `Instant feedback`, `Track your progress`), and subject discovery preview grid. | **Reject:** `"Pricing"` nav link (`AGENTS.md` §59: commercial work is deferred to Phase 10), `"Watch video"` modal button, fake `"320+ courses"` counters. |
| 19 | `file_00000000d07082118374f26041417f79.png` | **Virtual Laboratory — Acid-Base Titration** | 3-zone laboratory layout (`Experiment Information & Procedure` left, `2D Virtual Lab Bench` centre, `Lab Notebook & Grounded AI` right), safety notes callout, structured measurement table. | **Reject:** `"3D"` view toggle (`AGENTS.md` §20: `2D-first`), `"12 days Learning Streak"` sidebar widget. *(Note: This 3-zone 2D workbench pattern is already implemented and verified in `Bench.tsx` via `CHG-067`–`CHG-071`!)* |
| 20 | `file_00000000def48211a0305cdec1effa6e.png` | **Flashcards** (Library sub-tab) | Focused single-card question presentation with progress indicator (`Question X of Y`) and collapsible hint callout (`💡 Think about...`). | **Reject:** Standalone Flashcards feature (not in backend API); adapt the clean question card & hint styling for `Practice.tsx`. |
| 21 | `file_00000000eb3c8211822c856586a4bed0.png` | **Settings** (Teacher profile & preferences) | Clean separation of Profile details, Reading/Learning Preferences, and Notification Preferences. | **Reject:** Google Drive / Microsoft OneDrive integrations, public teacher profile preview, grade display toggles. |
| 22 | `file_00000000f0d882088e5268fe744143da.png` | **Library** (Learner view) | Clean search input + type dropdown, bookmark indicator, clear resource type badge (`BOOK`, `ARTICLE`, `LESSON_NOTE`). | **Reject:** `"Upload resource"` button for learners, fake `1,240 resources` pagination. |
| 23 | `file_00000000f5dc82118f65154435cd4cf7.png` | **Create Assignment** (Settings form) | Clean 2-column form layout and radio-card activity type selector. | **Reject:** Late submission percentage penalties, drag-and-drop file attachments. |
| 24 | `file_00000000f7288211a56d01d26e612c0b.png` | **Book Reader — Notes & Highlights Sidebar** | Structured right-hand study notebook showing saved `Bookmarks`, `Highlights`, and `Private Notes` as clean cards with passage badges and edit/remove actions. | **Reject:** Unauthenticated download buttons and arbitrary note tags not in the backend schema. |

---

## 4. Unified Design System Specification

### 4.1 Design Principles
1. **Clarity Over Decoration:** Every card, badge, and callout serves learner orientation ("Where am I?", "What does this mean?", "What should I do next?").
2. **Preserve Architectural Invariants Visually:**
   - **Independent-First:** Never display empty school/class placeholders to an independent learner.
   - **Reading ≠ Mastery & Activity ≠ Evidence:** Reading progress uses neutral/blue progress bars (`Passage X of Y`); concept progress uses semantic evidence-backed indicators (`Needs review`, `Developing`, `Secure` with `X / Y correct across Z piece(s) of evidence`).
   - **Practice ≠ Assessment:** Practice uses warm/exploratory framing with hints and retries; Assessment uses structured, formal framing with explicit save and single-submission controls.
   - **AI Is Non-Authoritative:** AI panels use distinct assistive styling with explicit grounding badges and non-authoritative disclaimers.

### 4.2 Design Tokens (`frontend/src/app/globals.css`)
- **Brand & Surface Palette:**
  - `--paper`: `#f8fafc` (calm cool-alabaster page background, inspired by the clean NileLearn reference canvas)
  - `--surface`: `#ffffff` (elevated card/panel surface)
  - `--surface-subtle`: `#f1f5f9` (secondary panel / toolbar / metadata background)
  - `--ink`: `#0f172a` (high-contrast slate-navy primary text)
  - `--ink-secondary`: `#334155` (body copy & secondary labels)
  - `--muted`: `#475569` (AA-accessible muted metadata text)
  - `--line`: `#e2e8f0` (hairline borders)
  - `--line-strong`: `#cbd5e1` (interactive control borders)
- **Primary Accent (Nile Blue):**
  - `--accent`: `#1d4ed8` (accessible royal blue for primary actions, active links, and focus rings)
  - `--accent-hover`: `#1e40af`
  - `--accent-soft`: `#eff6ff` (soft blue highlight/callout surface)
  - `--accent-border`: `#bfdbfe`
- **Semantic Status Tokens:**
  - `--success`: `#15803d` / `--success-soft`: `#f0fdf4` / `--success-border`: `#bbf7d0` (`SECURE`, `Correct`, `COMPLETED`)
  - `--warning`: `#b45309` / `--warning-soft`: `#fffbeb` / `--warning-border`: `#fde68a` (`DEVELOPING`, `ACTIVE`, `Hint`)
  - `--danger`: `#b91c1c` / `--danger-soft`: `#fef2f2` / `--danger-border`: `#fecaca` (`NEEDS_REVIEW`, `Alerts`, `Remove`)
- **Reader Adaptive Themes:**
  - `.reader.theme-light`: Warm paper (`#fffdf9`) with deep charcoal ink (`#1e293b`) for comfortable long-form reading.
  - `.reader.theme-dark`: Deep slate (`#0f172a` / `#1e293b`) with high-contrast soft ivory text (`#f1f5f9`) and accessible dark-mode form controls.
  - `.reader.text-small`, `.reader.text-medium`, `.reader.text-large`, `.reader.text-xlarge`: Proportional font-size and line-height scaling.

### 4.3 Information Architecture & Navigation Pattern
To keep independent learning uncluttered while supporting optional coaching and school/organisation contexts, [`Navigation.tsx`](../../frontend/src/components/Navigation.tsx) organises links inside `<nav aria-label="Main navigation">` (without introducing `<li>` elements that would conflict with page-level `listitem` queries):
- **Brand Identity:** `Open Learning` (with `NileLearn` subtitle badge) linking to `/`.
- **Primary Learning Links:** `My learning` (`/learn`), `Library` (`/library`), `Laboratory` (`/laboratory`).
- **Contextual & Workspace Links:** `Tutors` (`/coaching`), `Organisations` (`/organisations`), `Notifications` (`/notifications`), `Profile` (`/profile`).
- **Session Controls:** `Sign in` (`/login`) and `Sign out` button.
- **Active State:** Automatic `aria-current="page"` and `.active` visual pill on the current route via `usePathname()`.

---

## 5. Screen Specifications for the Prioritised Independent Learner Journey

### Step 1: Public Landing (`/`) & Sign-In (`/login`)
- **Landing (`app/page.tsx`):**
  - Hero banner with clear eyebrow (`Independent-first digital education`), headline, value proposition, primary CTA (`Start learning`, `Browse library`, `Sign in`), and trust note (`No school or class code required`).
  - 4-step connected journey cards (`1. Discover`, `2. Read & Annotate`, `3. Practise & Assess`, `4. Track Evidence & Progress`).
- **Sign-In (`features/auth/Login.tsx`):**
  - Two-column desktop / stacked mobile auth shell: left-hand value proposition card highlighting independent learning, curriculum-aligned reading, interactive practice, and explainable progress; right-hand authentication card preserving all exact form labels (`Email`, `Password`, `Verification code`, `First name`, `Last name`, `Mobile number`, `Confirm password`) and button names.

### Step 2: Learner Home (`/learn`) & Curriculum Discovery (`/subjects/[id]`, `/topics/[id]`, `/concepts/[id]`, `/library`)
- **Learner Home (`features/learner/LearningHome.tsx`):**
  - **Header & Quick-Action Journey Bar:** Prominent action cards for `Practice with feedback` (`/practice`), `My revision` (`/revision`), `Assessments` (`/assessments`), and `My progress` (`/progress`) so learners immediately see their core tools at the top of `/learn`.
  - **My Activity Summary (`ActivitySummary.tsx`):** 4-card KPI stat grid (`Resources opened`, `Practice sets finished`, `Assessments marked`, `Active days`) inside `region[aria-label="My activity"]`.
  - **Two-Column Workspace Grid:** Left column for **Curriculum Discovery** (`Curriculum collections` & `Subjects` grid cards); right column for **Personal Planning** (`My learning goals` & `My activities`).
- **Concept Hub (`features/curriculum/KnowledgeBrowser.tsx`):**
  - Breadcrumb back-navigation, level/code badge, concept description, and a structured **Next Steps Action Bar** (`Practice this concept`, `Schedule revision`).
  - Clear card sections for `Learning outcomes`, `Related concepts` (with directional relationship badges), `Learning resources` (with resource type badge and `Open reading` CTA), `Virtual laboratory` experiments, and `AI learning assistance` (`ExplainPanel`, `ExplainInYourWords`, `PracticeIdeas`).
- **Library (`features/library/Library.tsx`):**
  - Search and type filter toolbar, saved bookmarks strip, and responsive resource card grid with resource type badges (`BOOK`, `ARTICLE`, `LESSON_NOTE`), author/publisher metadata, and `Open reading` CTA.

### Step 3: Lesson Reader (`/reader/[resourceId]`)
- **Reader (`features/library/Reader.tsx`):**
  - Sticky/structured Reader Toolbar with `Previous passage`, `Passage X of Y` (`data-testid="passage-number"`), visual reading progress bar, `Next passage`, `Bookmark passage`, `Highlight selection`, and `Explore practice after reading` CTA.
  - Two-column desktop layout (`.reader-layout`):
    - **Primary Reading Surface (`.reading-page`):** Generous line-height (`1.8`), comfortable measure (`68ch`), visible `<mark>` highlights, and post-passage AI explain panel.
    - **Study Notebook Sidebar (`aside[aria-label="My study notebook"]`):** Structured cards for adding private notes, viewing/removing `Bookmarks`, `Highlights`, and editing/updating `Private notes`.

### Step 4: Practice (`/practice`) & Assessment (`/assessments`)
- **Practice (`features/learning/Practice.tsx`):**
  - Exploratory banner emphasizing low-stress learning (`Hints, retries, and explanations are available on every question`).
  - Question regions (`aria-label="Question N"`) with collapsible hint callouts, immediate status feedback pills (`Correct.` in green / `Not yet.` in amber), and a completion summary banner with collapsible response history.
- **Assessment (`features/learning/Assessment.tsx`):**
  - Formal assessment framing: clear metadata badges (`Single attempt`, `Server-marked`), structured question cards with explicit `Save answer` confirmation, prominent `Submit assessment` footer bar, and an official `Result` summary card.

### Step 5: Learner Progress (`/progress` & `/progress/[conceptId]`)
- **Progress Overview (`features/learner/Progress.tsx`):**
  - Semantic status badges (`Secure`, `Developing`, `Needs review`) and visual accuracy ratio bars on concept progress cards, resolving human-readable concept names via `curriculum/concepts/{id}` while keeping the exact link text (`Secure`, `Developing`, `Needs review`) required by `phase-04-progress.spec.ts`.
  - Actionable `Recommendations` cards with styled action buttons (`Review the concept and reading`, `Practice this concept`, `Schedule revision`).
  - Transparent `My evidence` feed showing recent practice, assessment, and laboratory evidence records.
- **Concept Progress Detail (`/progress/[conceptId]`):**
  - `Current status` hero card with status badge, evidence ratio bar, and quick links to practice or revise the concept, followed by the chronological `Evidence history` list (preserving the exact single `<ul>` / `<li>` count asserted by `phase-04-progress.spec.ts`).

---

## 6. Prioritised UI Improvement Plan Tied to Implementation Roadmap

| Priority Tier | Scope & Roadmap Alignment | Implementation Status | Details |
|---|---|---|---|
| **Tier 1 (Immediate — `CHG-072`)** | Shared Design System Tokens & Global Responsive Layout (`globals.css`, `Navigation.tsx`) | **IMPLEMENTED & VERIFIED** | Unified CSS token system, responsive grids, status pills, progress meters, active-route navigation, mobile viewport overflow protection. |
| **Tier 1 (Immediate — `CHG-072`)** | Connected Independent Learner Journey (`/` → `/login` → `/learn` → `/subjects`/`/topics`/`/concepts` → `/library` → `/reader` → `/practice` → `/assessments` → `/progress`) | **IMPLEMENTED & VERIFIED** | Upgraded visual hierarchy, quick-action cards, KPI stat grids, concept hub cards, reader toolbar & study notebook, distinct practice vs. assessment framing, and visual progress/evidence indicators. |
| **Tier 2 (Completed Foundation — `CHG-067` to `CHG-071`)** | Virtual Laboratory 2D Workbench (`/laboratory`, `/laboratory/[id]`) | **VERIFIED** | 2D interactive titration/rate/gas/carbonate benches, concept filtering, practical notebook, repeat attempts, and grounded AI assistant. |
| **Tier 3 (Contextual Workspaces — Phase 6 & 7)** | Coaching (`/coaching`), Organisations (`/organisations`), Notifications (`/notifications`) | **IMPLEMENTED & VERIFIED** | Automatically inherits Tier 1's upgraded `.panel`, `.saved-item`, `.badge`, `.form`, and button/alert tokens while preserving all consent and privacy invariants. |
| **Tier 4 (Deferred / Future Roadmap — Phases 9 & 10)** | Additional Science Simulations (Phase 9) & Commercial Subscriptions/Entitlements (Phase 10) | **DEFERRED (Per `AGENTS.md` §59)** | Do not build fake billing, seat-management, or unvalidated 3D/VR screens prior to their scheduled roadmap phases. |
