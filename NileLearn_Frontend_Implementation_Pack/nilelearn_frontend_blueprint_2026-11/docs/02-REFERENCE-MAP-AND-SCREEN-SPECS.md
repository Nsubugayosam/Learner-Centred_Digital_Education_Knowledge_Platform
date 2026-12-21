# NileLearn — Reference Image Map and Canonical Screen Specifications

**Implementation target:** consolidate 24 indicative PNGs into **one connected product UX**. This is not a demand to create 24 unrelated pages. Preserve and improve corresponding existing screens when present; use the image as visual inspiration, never as code or an API contract. **R19 Virtual Laboratory is preserved, not redesigned.**

## 1. Source reference map — all 24 images accounted for

These exact images are included in `../references/`. `Rxx` names remain stable for audit/traceability. **Review every image at full size**, not only a contact sheet.

| Ref | Image filename | What is depicted / useful elements | Canonical destination and decision |
|---|---|---|---|
| R01 | `R01-study-groups.png` | Study groups list, members, activity, actions | **S18/S32**. Keep searchable group list, group detail, participation; do not copy school-only assumptions |
| R02 | `R02-educator-assessments.png` | Assessments table, status, create/manage details and rubric panel | **S28**. One educator assessment management area; preserve genuine question bank/authoring implementations |
| R03 | `R03-educator-library.png` | Educator resource browsing, featured and recent items | **S25**. Combine with R15 under one resource library route |
| R04 | `R04-messages.png` | Threads, message timeline, conversation info and attachments | **S19**. Responsive messaging UI; real send only if API exists; otherwise clearly marked preview |
| R05 | `R05-discover.png` | Subject strips, search and filters, course tiles | **S04**. Unified discover catalogue; cards navigate to detail and learning |
| R06 | `R06-educator-assignments.png` | Assignment list, filter/status, completion summary, actions | **S26**. Same assignment domain as S27; no second feature tree |
| R07 | `R07-calendar.png` | Teaching calendar, events, sidebar agenda | **S20**. Shared calendar component with learner/educator scoping |
| R08 | `R08-educator-reports.png` | Educational analytics charts, learner performance table | **S29**. Grounded data and role-scoped charts, not decorative fake metrics |
| R09 | `R09-educator-learners.png` | Learner roster, search, progress list, selected detail | **S24**. Educator relationship-scoped roster; do not expose all users globally |
| R10 | `R10-my-learning.png` | Courses in progress, progress and deadlines | **S06**. Distinct from Learner Home; actual personal learning workspace |
| R11 | `R11-assignment-creation-wizard.png` | Stepwise create assignment and preview | **S27**. This plus R23 must become one canonical assignment editor |
| R12 | `R12-learner-home.png` | Learner dashboard: continue, recommended, activity, calendar | **S03**. Quiet, purpose-driven learner home; preserve independent learner flows |
| R13 | `R13-reading-viewer.png` | Biology book/chapter viewer with contents rail | **S08**. One canonical reading workspace |
| R14 | `R14-sign-in.png` | Split-screen authentication layout | **S02**. Keep existing real auth; only style and improve UX |
| R15 | `R15-educator-resource-library.png` | Content card grid with filters and upload action | **S25**. Same educator library as R03; grid/list modes may coexist |
| R16 | `R16-learner-detail.png` | Individual learner analytics, recent activity, goals | **S24** learner detail. Respect access/consent and existing progress data |
| R17 | `R17-educator-dashboard.png` | Educator home, classes, learner status, pending reviews | **S22**. One educator dashboard, linked to relevant management pages |
| R18 | `R18-public-landing.png` | Public hero, subject discovery and benefits | **S01**. Build responsive public entry; no invented testimonials/metrics |
| R19 | `R19-virtual-laboratory-reference-only.png` | Virtual titration workbench | **OUT OF SCOPE**. Existing lab route/components/operations preserved exactly; test navigation regression only |
| R20 | `R20-flashcards.png` | Flashcard study, deck list, progress, reveal action | **S10**. Learner study mode integrated with My Learning/Reader |
| R21 | `R21-educator-settings.png` | Account/preferences/notification settings | **S21**. Single account settings area with role-context subsections |
| R22 | `R22-learner-library.png` | Learner resource grid, category/type filters, saved items | **S07**. Shared `ResourceCard`; distinct learner actions from educator authoring |
| R23 | `R23-assignment-creation-form.png` | Assignment creation, due dates, toggles, attachments | **S27**. Incorporate relevant fields into same editor as R11 |
| R24 | `R24-reading-notes.png` | Reading with contextual notes drawer | **S08/S09**. Same Reader as R13; notes are a panel, not duplicate full page |

### Consolidation rules (mandatory)

- **R11 + R23 ⇒ ONE S27 editor** with create/edit and review flow. Do not implement a second `New Assignment` route just for a different layout.
- **R03 + R15 ⇒ ONE S25 educator content/resources area**, with tab/filters/grid-list presentation; not two independent library modules.
- **R13 + R24 ⇒ ONE S08 reader** with switchable Contents/Notes/Highlights/Bookmarks and one consistent toolbar.
- **R12 vs R10** are different jobs: **S03 Home = next action + overview**, **S06 My Learning = personal catalogue and activity**. No two learner dashboards serving the same purpose.
- **R09 + R16** are roster and detail views of **one** educator learner-management route family.
- **R05 + R22** share resource/search/filter/card primitives but **Discover** is exploration and **Library** is resources/saved content; remove redundant tabs if repository domain suggests one combined catalogue.
- Educator and learner workspaces share visual foundations but have different permissions and primary actions.

## 2. Canonical route catalogue (S01–S32)

**IMPORTANT:** `Sxx` are stable screen identifiers, **not required literal URLs**. First audit the existing route conventions and align to them; do not create conflicting duplicate URL trees. All page-to-page links must use the canonical route actually chosen.

| ID | Screen / destination | Persona | Reference | Required reality |
|---|---|---|---|---|
| S01 | Public landing / entry | Public | R18 | Feature summary, subject browse/CTA, sign-in, mobile header |
| S02 | Authentication | Public | R14 | Existing sign-in, validation, error, reset path if supported; no fake SSO |
| S03 | Learner Home | Learner | R12 | Resume primary, recommendations, actionable progress, upcoming real events |
| S04 | Discover | Learner/public allowed | R05 | Query, subject/category/type filters, sort, cards, details |
| S05 | Content/course/resource detail | Learner | R05/R22 inferred | Summary, outline, metadata, preview/start/resume/bookmark, availability |
| S06 | My Learning | Learner | R10 | In-progress/completed/saved activities, continue, search/sort |
| S07 | Learner Library | Learner | R22 | Resources grid/list, filters, open/read/save, downloads only if supported |
| S08 | Unified Reader | Learner | R13/R24 | Actual document/text view, chapter navigation, progress and contextual tools |
| S09 | Reader annotations | Learner | R24 | Notes/highlights/bookmarks in S08 panel/sheet, edit/delete/jump to anchor |
| S10 | Flashcard study | Learner | R20 | Deck selection, reveal, next/prev, mark confidence, review completion |
| S11 | Practice hub | Learner | R10 inferred | Topic/practice selection, activity and repeat/review entry |
| S12 | Practice run | Learner | inferred | Question stepper, answer selection, submit/check, feedback, next |
| S13 | Learner assessments catalogue | Learner | R02 domain variant | Published/available assessment list, start/resume/status |
| S14 | Assessment attempt | Learner | inferred | Safe question content, navigation, answers, submit confirmation |
| S15 | Attempt/practice results | Learner | inferred | Correctly released score/feedback, next steps and progress link |
| S16 | Learner Progress | Learner | R10/R12 concept | Real current goals, history, achieved milestones, topic progress |
| S17 | Contextual AI assistance | Learner | inferred | Explain/Simplify/Example/Hint when backend supports; graceful unavailable |
| S18 | Study groups directory | Learner/educator where permitted | R01 | Search groups, group preview, memberships and scoped actions |
| S19 | Messages | Learner/educator where permitted | R04 | Thread list, conversation detail, compose/send or marked preview |
| S20 | Calendar | Learner/educator | R07 | Event list/day/week/month where feasible, filter, create only when authorised |
| S21 | Profile & Settings | Any authenticated | R21 | Profile, accessibility/preferences, notification settings if supported |
| S22 | Educator Dashboard | Educator | R17 | Classes, learner support, assigned work, pending actions, schedule |
| S23 | Classes/teaching workspace | Educator | R17/R06 inferred | Classes/activities list, detail, roster links, assignment links |
| S24 | Educator Learners + detail | Educator | R09/R16 | Scoped roster and learner detail with permitted progress |
| S25 | Educator Content & Resources | Educator | R03/R15 | Browse/manage owned resources, upload/publish if real/preview according to API |
| S26 | Educator Assignments list/detail | Educator | R06 | Filter/status, open, edit draft, submissions, create entry |
| S27 | Unified Assignment Editor | Educator | R11/R23 | Details, instructions/resources, targets, due dates, review, save/publish |
| S28 | Educator Assessments & question bank | Educator | R02 | List/create/edit draft, question selection, publication, attempt/review rules |
| S29 | Educator Reports | Educator | R08 | Auth-scoped metrics, filters, chart+accessible table, export only if supported |
| S30 | Submission/review workspace | Educator | R02/R06 inferred | Learner submissions, review/feedback/mark where backend supports |
| S31 | Tutor/coach contextual workspace | Tutor/coach if present | R17 adapted | Own relationship-scoped overview; preview only if relationship model missing |
| S32 | Study group detail | Permitted members | R01 | Group overview, membership, discussions/resources/scheduled sessions if supported |

**A screen is not 'done' if it exists as a static picture.** Its interactions and links must satisfy the corresponding flows in `03`, with real or clearly marked preview state. Small screen variants or mobile sheets are not separate route duplicates.

## 3. Detailed screen acceptance by feature cluster

### 3.1 Public and auth — S01/S02

**Landing (S01):** clean main hero with “Learn. Practice. Grow.” style framing (not required exact marketing copy); single primary Get Started CTA, secondary Explore Learning CTA; visible subject/domain collection, benefits grounded in actual platform capabilities; header links route correctly. Mobile navigation works. Public catalogue content must respect actual public access; do not expose drafts. No invented partner logos, accreditation, user counts or testimonials. If signup isn't supported yet, Get Started goes to existing sign-in/onboarding flow rather than a broken sign-up.

**Sign-in (S02):** visually similar to R14 split layout at desktop and single-column mobile; use *existing* authentication and session mechanisms. Email/username and password validated; show/hide password, loading state, invalid credentials message that does not reveal account existence, forgotten-password link only if supported, clear post-auth destination. Do not add Google/Microsoft/Apple SSO buttons unless each is truly configured; do not implement fake social login. Support focus, autofill, and safe error recovery.

### 3.2 Learner Home, discovery and learning — S03–S07

**Home S03:** greeting; **Continue where you left off** prioritized above all stats; 1–3 recommendations if genuine or clearly preview; one compact progress summary; next assessments/deadlines only when present; recent activity or goals if useful; one quick action row. Show a useful clean empty state for a new independent learner. Ensure all cards navigate to the right item, not to the same generic page.

**Discover S04:** text search, subject/type/level filters, sort, clear/reset, results count, card and list as appropriate. Search changes results; filters combine correctly; preserved query in URL/history if feasible. Subject cards go to filtered results, not dead endpoints. Save/bookmark, start/open/preview follow real availability.

**Detail S05:** title, subject/topic path, educator/author if actually available, learning outcomes/description, chapters or resource list, status and real metadata; **Start** vs **Continue** determined from progress/reading position. Link to library resources, relevant practice and optional AI help. Never imply payment/enrolment requirements for independent learners without actual policy.

**My Learning S06:** In Progress, Completed, Saved tabs; continue/resume card with meaningful last activity; optional upcoming deadlines; progress bars with values; search/filter; links to reader/practice/results. Distinguish progress based on backend from preview.

**Learner Library S07:** browse available published resources, filter by book/video/article/document/etc **only for existing supported types**; search, sort, grid/list if useful; resource opens correct viewer/detail, Save/Unsave state toggles and persists appropriately; empty/error states. Respect source access/license; do not show downloadable icon unless a download can occur.

### 3.3 Reader, notes, flashcards and learning support — S08–S10/S17

**Reader S08:** sticky lightweight header with back, title, chapter/page position, optional zoom/text size and bookmark; reading surface dominant; contents panel accessible. PDF via existing safe renderer if implemented; HTML/Markdown/other content via existing sanitized rendering. Support `Next`/`Previous` chapter, TOC jump, reading progress and return to My Learning. On mobile reading is full width; Contents/Notes in accessible drawers. PDF zoom uses actual renderer state rather than scaling screenshot. Do not promise PDF annotation precision if backend/rendering doesn't support it.

**Reader annotations S09:** contextual note creation/edit/delete; bookmarks; text highlight when reliably supported; notes associated with selected resource + specific chapter/page/anchor, with jump-to-location. Conflicting simultaneous notes actions handled gracefully. Refresh retains real saved notes or labeled preview-local notes. No unexplained three independent Notes apps; one notes model used by Reader/My Learning.

**Flashcards S10:** select deck, show one prompt at a time, reveal answer on action, navigate next/back, progress count, mark review status (e.g. Again/Good) in preview if real backend absent, completion summary, restart/review misses. Accessible flip/reveal button and keyboard, no CSS hover-only revealing answer. Deck and topic links reflect same course/content model.

**AI panel S17:** contextual Explain/Simplify/Example/Hint only if supported in the existing app/backend; show source/provenance from real RAG response; no fabricated live generation. For Hint, if API exists preserve interactionId progression and attempt separation; if missing, show clearly labeled deterministic **Preview** hints, never hidden answer keys or fake model claims. If key not configured, show informative unavailable state while content and practice remain usable.

### 3.4 Practice/assessment/progress — S11–S16

**Practice S11/S12:** choose skill/topic; start; single clear question; answer response; check/submit; feedback; next; completion. Use actual question types supported by backend; for preview use deterministic sample questions with marked preview scoring. Support revisit/retry if policy permits. Avoid auto-revealing correct answers for formal assessment attempts.

**Learner assessments S13/S14:** list genuinely published and accessible assessments (the platform's Phase 3 open-access policy if applicable); detail with instructions; start attempt; question navigation; answer state; submit confirmation; submitted locked state; result only according to existing release/marking rules. Save/resume if supported; otherwise be explicit. Enforce API response permissions; don't leak author answer keys in frontend data. Preview assessments must not send fake submissions to backend.

**Results S15:** summary of score/released feedback, question explanations only when policy allows, strengths/areas to review, retry only according to policy, return to My Learning/Progress. Real backend score has precedence. Preview score displays `Preview` label and is never presented as a recorded achievement.

**Progress S16:** actual learner progress overview, timeline/history, per-subject status, practice/assessment history as available. Charts include accessible data labels and do not fabricate metrics when no data exists. Link from any topic back to study/practice. Maintain full independent-learner usability.

### 3.5 Groups, messages, calendar and settings — S18–S21/S32

**Groups S18/S32:** searchable group list with description, member count only if real or preview, join/request/leave only where supported; group detail page with group resources/activity and safe membership operations. Do not make groups equivalent to compulsory school enrolment. A group preview must not create real memberships.

**Messages S19:** conversation list searchable; select thread; timeline with sender/time and attachments if supported; send drafts/optimistic pending/failed behavior. For missing messaging backend, clearly label a local sandbox; demo messages never appear as real communications and never allow claims of actual delivery.

**Calendar S20:** month/week/agenda controls if present/needed, selected date, event cards, previous/next/today, filters, event details and create/edit where authorised; event type colours have labels. Link to related assignment/class/assessment. Preview events can be locally moved/created with explicit preview indication.

**Settings S21:** profile editing via real API if supported, display/read-only fields otherwise; UI-only preferences (density/theme/text size as appropriate), notification preferences only persisted honestly, security settings link to real flows. Do not ask users to enter credentials into a fake form or silently store secrets in browser storage.

### 3.6 Educator dashboard, learners, content and assignments — S22–S27

**Educator home S22:** contextual greeting, total classes/learners/active assignments if real, upcoming teaching/marking actions, links to each; priority actions above decorative charts. Create assignment or content if permitted. Empty state for tutor/educator with no relationships.

**Classes S23:** class list → class detail → roster/assignments/resources where real; filters and permitted actions. If classes or relationships are Phase 6/not available, preview with explicit simulated people and data; do not populate other real learners or create phantom enrollments.

**Learners S24:** scoped roster search/sort/filter; selected learner details, status/progress and activity only for authorised relationships. Real users may have independent learning progress, but educators must not see it without granted scope. Empty/403 handling. Preview sample learner roster must never be presented as actual platform users.

**Content & Resources S25:** one owned/library resource experience with browse/search/filter/type/visibility, preview/view, and if supported upload/create/edit/publish; drafts private, published visibility per real policy. Use the Knowledge Service's current actual create/publish capability if present; file binary upload only if actually available. If upload missing, provide a clearly labeled frontend-only resource draft preview with validation instead of pretending a PDF was stored on the server. R03 and R15 are visual variants, not two deployments.

**Assignments S26:** status tabs (draft/assigned/in progress/completed when supported), list filtering and details; create/edit draft, view submissions, duplicate as draft only where policy permits, archive with confirmation. Accurately show deadlines and submission counts or an empty state.

**Unified Editor S27:** **ONE** multistep form combining R11's clarity and R23's fuller scheduling/attachment controls:

1. **Basics** — title, optional subject/class/context, instructions, type (only existing supported types), clear validation.
2. **Content** — questions/resources/attachments from available source; file attachments only if actual upload API, otherwise preview-safe local attachment list with local-only badge; no fake upload.
3. **Audience & schedule** — select permitted class/learner(s) when real relationship APIs exist; otherwise preview-only targets; due date/time, timezone, start date if requirements support it; visibility options only when supported.
4. **Review** — concise accessible preview, validation summary, action: Save Draft / Assign or Publish according to actual backend model. Do not conflate assessment **publication** with assignment **distribution**. No 'Assign' operation to non-existent real class relationships.

Save partial draft, navigate back/forward without losing values, detect unsaved edits, show actionable errors. If repo already has a working assignment editor with a different step sequence, preserve its business behavior and map the four conceptual tasks into its presentation rather than replacing functional logic.

### 3.7 Educator assessments, reports and review — S28–S30

**Assessments S28:** list, create (if authorised), manage owned question banks, add questions, assemble draft, review and publish once as established by CHG-020/021 (when those modules are in the repo), view appropriate attempts and results. Published content immutable per actual server policy. Never show editable published questions. If model diverges, reconcile to verified backend contract rather than screenshot form.

**Reports S29:** selector for own class, date range and metrics; readable KPI summary, charts with meaningful axes/legends and accessible tables, learners only in owned scope; no invented 88% completion figure copied from screenshot. Empty state for no data. Export only when real or a clearly local preview CSV built from preview data, correctly labeled; do not fabricate official reports.

**Submission review S30:** review actual submissions where available; filter by status; open each submission; feedback/marking only for authorised educator and supported question types. Protect unpublished rubric/answer key. Preview reviewer can simulate marking only within isolated demo data, never change learner results on server.

### 3.8 Tutor/coach contextual variants — S31

Use shared educator shell and components. Tutor/coach relationships are not the same thing as authentication roles. When backend relationship scoping does not exist, supply **Preview-only** tutor workspace with plainly fake named fixtures and no access to real learner records. Do not create a new permanent auth role or relationship model merely to render a page.

## 4. Secondary UI completeness requirements

The screenshots omit several necessary steps. The agent must add the minimal connecting UI to make workflows end to end: content details, quiz runner, confirmation dialogs, results, empty state, submission review, reader save/jump, assignment detail, group detail, navigation back, error/retry pages, unsaved-change warnings, and meaningful not-authorised views. These are **part of the specified frontend scope**, not optional embellishments.

**No laboratory redesign:** Keep current lab page, lab components, simulator, measurement workflow and internal design as-is. Shared shell/nav CSS must be isolated enough that lab controls still function. The only permitted change without a separate owner request is fixing a regression caused by the newly unified app shell.

## 5. Route and component duplication checklist

Before marking any cluster complete, answer in audit with evidence:

- Is there now only one learner Home destination and one My Learning destination, with different purposes?
- Do Discover and Library use shared card/filter elements and clear labels, not two nearly identical pages competing for the same content?
- Can a user access notes from the same Reader regardless of which item opened it? Are highlights/bookmarks coherent?
- Is there one educator assignment editor, merging R11 and R23 without losing existing valid fields?
- Is there one educator resource library experience merging R03 and R15?
- Does the educator Assessment UI preserve existing real question bank/publication behavior and not duplicate an old version?
- Are links correctly scoped to the currently authenticated learner or permitted educator relationships?
- Does the Virtual Laboratory remain reachable and functional with no UI redesign?
- Are generated content cards/resource images responsibly sourced rather than screenshots used as assets?
- Does every screen link into at least one meaningful `Fxx` journey from `03`?
