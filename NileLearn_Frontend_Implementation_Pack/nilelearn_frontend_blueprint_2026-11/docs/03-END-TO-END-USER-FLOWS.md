# NileLearn — End-to-End Frontend Journey Specifications

**Meaning of “end to end” for this frontend-focused iteration:** an actual user can complete every frontend step, receive correct state and navigation, and return/reload coherently. When corresponding backend operations exist, the journey must use those endpoints and verify server persistence. Where backend operations do not exist, the journey must execute against an **explicitly labeled, isolated, stateful preview adapter** and be documented as **frontend-complete / backend-pending**, **not** as production end-to-end. No dead UI, image-only prototypes, or ungrounded success messages.

## Shared lifecycle rules

- Each `Fxx` flow starts at a reachable route from the app shell or another specified flow. Buttons, tabs, breadcrumbs, back/cancel, keyboard and mobile navigation must be functional.
- Keep operation states explicit: `IDLE → VALIDATING → SAVING/PENDING → SUCCESS | ERROR`; prevent duplicate operations; preserve input on errors; display server validation/errors where applicable.
- Use repository's actual domain/status naming and API semantics; names in this file are conceptual unless verified from source.
- Real operations stay **real and authorized**. Preview operations stay **isolated and labeled**, even if mixed on one page. No mixing of preview ids with server ids.
- Avoid fabricated obligations (e.g., school enrollment for independent learner), unauthorized learner data, hidden assessment keys, misleading notifications and nonexistent file transfers.
- All meaningful non-idempotent actions require reliable duplicate-click prevention; destructive actions require confirmation; errors allow retry safely.
- Refresh/return continuity: preserve real server state where supported. For preview, persist local state per preview persona and show `Preview — saved on this device only` with a reset action.

## F01 — Public visitor → discover → sign in → return to destination

**Screens:** S01 → S04/S05 if public access permitted → S02 → S03 or intended destination.

1. Open public landing, navigate responsive header, choose Explore or Get Started.
2. Explore opens permitted public material if the backend supports anonymous access; otherwise show safe preview/public samples without leaking protected content. Clicking a course/card opens its detail.
3. Attempting authenticated action redirects to real sign-in, preserving the intended destination when existing auth supports it.
4. Sign in with existing provider; show loading, error and password visibility; on success route to appropriate authorised destination, not a static dashboard for all accounts.
5. Logout clears real session via current implementation; protected routes are not accessible merely through browser history.

**Checks:** mobile header, invalid credentials, empty public results, redirect guard, no fake SSO. Preview-only login form must not capture actual credentials.

## F02 — Independent learner first visit → home → start learning

**Screens:** S03 → S04/S05 → S06.

1. An authenticated user with eligible independent learner profile sees their home even without a school or class.
2. First-time user sees a clear empty state and subjects to explore; returning user sees Continue Learning based on actual state or labeled preview data.
3. Choosing a subject/resource opens details. Start creates or selects a learning activity only when a real API supports it; otherwise starts local preview progress.
4. My Learning reflects the started item; reopening restores position/status. No fake course completion just because a page opened.

**Checks:** independent no-organisation user, existing learner, no learner profile where provisioning exists, no courses, backend unavailable, back/refresh/mobile.

## F03 — Discover → search/filter → content detail → save/open

**Screens:** S04 → S05 → S07/S08.

1. Search by keyword; combine subject/type/level filters; change sort; clear all filters; result count and cards update.
2. Open a selected item and inspect description, outline, format and availability.
3. Save/bookmark toggles correct state, including unsave; opening item routes to correct content viewer.
4. On return, search filters and pagination remain coherent; a saved item appears in the appropriate My Learning/Library view if supported.

**Checks:** no search matches, invalid URL item, missing image/metadata, no infinite pagination, filter works on small phone, actual backend filtering/pagination is respected when available.

## F04 — Reading journey → navigation → notes/highlights/bookmarks → resume

**Screens:** S05/S07 → S08 with S09.

1. Open a published/readable resource. Render actual available content with visible title and chapter/section navigation.
2. Jump to chapter via contents; move next/previous; update reading position according to actual capability.
3. Open Notes drawer; create a note anchored to resource and current chapter/page/selection, save, edit, delete with confirmation, jump back to anchor.
4. Add/remove bookmark; highlight selected text if renderer reliably supports it; if not, show anchored note option rather than fake highlighting.
5. Leave Reader and return via My Learning; reopen to saved position. On mobile use full-width reading and accessible drawer rather than 3 cramped columns.
6. Open contextual AI tools only if configured/permitted; otherwise show graceful unconfigured state without blocking reading.

**Checks:** different documents do not share notes, same filename does not determine identity, focus management, content sanitation, previous/next boundaries, refresh consistency, file type fallback, permissions, no data loss on save error.

## F05 — Practice selection → answer → feedback → completion

**Screens:** S11 → S12 → S15 → S16.

1. Select available topic or practice set from My Learning/Practice.
2. Read prompt and answer with correct input type (single/multi choice, text, etc. only as truly supported). Track progress and unanswered state.
3. Check answer/submit according to practice policy; show appropriate feedback and explanation only when policy allows; go next/back where allowed.
4. End practice with completion summary; offer Review Mistakes, Try Again if permitted, Return to Learning and View Progress.
5. Completion reflected in real learner progress if integrated, otherwise preview progress only.

**Checks:** unanswered validation, selected answer retained, double-click prevention, retry semantics, no accidental scoring of unfinished items, keyboard/phone question navigation.

## F06 — Published assessment → attempt → submit → results

**Screens:** S13 → S14 → S15 → S16.

1. Browse only assessments actually **published and accessible** according to the existing access policy; independent learners can attempt open published assessments without organisation membership where current backend policy permits.
2. View instructions, number/types of questions, allowed attempts, time limit **only if documented/actual**. Start (or resume) correct attempt via backend; preview-only assessments use isolated local state.
3. Navigate questions, answer, revisit allowed questions, show current/answered/unanswered progress; never expose correct answer, hidden rubric or scoring internals before authorized feedback release.
4. Submit via clear confirmation that shows unanswered count; pending button prevents double-submission; on success attempt is locked as supported by backend.
5. Show Result when released or Pending Marking/Release if not. No invented grade, answer review or retry if policy prohibits it. Link to learner Progress.

**Checks:** draft/unpublished denied, cross-learner attempts denied, unknown access policy fails closed, submission interruption, submitted cannot mutate, answer key absent from real learner payload, preview grade visibly local, no progress double count.

## F07 — My Learning → progress and learning history → action

**Screens:** S06/S03 → S16 → S05/S11.

1. View actual progress summary and chronological history (where existing Phase 4 endpoints support them).
2. Select subject/topic or period; filter metrics; charts and accessible tables agree with same dataset.
3. Choose an item to continue reading or practice; navigation resolves to the correct resource/activity.
4. Newly completed real practice/assessment changes progress only after authoritative backend update. In preview show demo-only counters.

**Checks:** new independent learner empty state, no fabricated achievements, server mismatch handling, long subject names, mobile chart readability.

## F08 — Notes/learning → flashcard deck → reveal → review summary

**Screens:** S06/S08 → S10 → S06.

1. Open an available deck for current topic or choose deck from a study resource.
2. Show prompt front; Reveal Answer is a deliberate button; record user confidence/mark for review.
3. Next/Previous navigates correctly, includes progress like 3/12, and prevents accidental answer reveal when going to new card.
4. Finish yields summary: reviewed, needs review, try again; restart/review misses works; persistent study stats are backend-only when actually supported.

**Checks:** empty deck, one card, keyboard/screen reader reveal, phone swipe optional but buttons mandatory, refresh continuity.

## F09 — Educator Home → class → learner roster → learner detail

**Screens:** S22 → S23 → S24.

1. Authorised educator opens dashboard with own classes/assignments or a clear no-classes state.
2. Open a class, view its roster, search/filter learners, open a permitted learner detail.
3. Detail shows only data authorised for that educator: progress, assignments, activity; support return to same filtered roster.
4. If relationship/organisation APIs do not exist, the flow is an explicit local Preview with fictitious learner records, never actual user enumeration. No real class creation or unauthorized cross-learner query.

**Checks:** educator with no classes, learner without assigned teacher, access denied, role change, mobile roster and detail, no fake assignments to real people.

## F10 — Educator resources → author/create → review → publish/preview

**Screens:** S25 → S05 or content preview.

1. Browse owned draft resources and published resources with distinct status indicators; filter/search and preview.
2. Create/edit concept/resource metadata using actual Knowledge API where the repository exposes it. Validate required fields.
3. Save Draft; show saved state from server if API succeeds. Publish when authorised and possible, respecting immutable/publish rules and confirmed backend lifecycle.
4. On publication, show actual returned status and resource in appropriate catalogue; if file binary upload is unsupported, **do not fake a server-stored PDF**. Frontend-only upload demo accepts local file with explicit `Preview — not uploaded` labeling, local URL object and no cross-session upload claim.
5. Opening published material from learner side requires actual visibility policy, not educator's local state.

**Checks:** unauthorized create/publish; invalid file/type; save error; re-publish disallowed where server says so; object URL cleanup; no preview resource sent to RAG/Kafka; draft never public.

## F11 — Educator assessment authoring → question bank → publish

**Screens:** S28, S26 optionally S30; related to learner F06.

1. View owned assessments with DRAFT/PUBLISHED states; search/filter.
2. Create question-bank grouping and author questions where existing backend implements it; view/add questions belonging to own bank.
3. Create draft assessment (QUIZ/TEST/ASSIGNMENT when backend supports), add/select items, review, publish using **actual one-way publication contract**. Do not invent an edit-published control.
4. Learner catalogue sees newly published OPEN assessments if authorized and data refreshes. Learner attempt flow F06 remains distinct.
5. If a part of question authoring is missing, visually mark that **specific** step Preview, without sending preview question IDs to a real publish endpoint.

**Checks:** ownership/403, missing items, validation, re-publish conflict, response payload safety, navigation, refresh, backend unchanged.

## F12 — Educator assignment lifecycle → create → schedule/assign → manage

**Screens:** S22/S26 → S27 → S26/S23.

1. Click Create Assignment. Open **one** editor (R11 and R23 are references to this same route).
2. Complete Basics; attach/select available content; choose audience and scheduling; review validation summary.
3. Navigate steps back and forth without losing data; Save Draft; reopen/edit draft; then Assign/Publish only if real backend supports the actual operation and audience scope. If no assignment backend exists, whole workflow runs as Preview and completion message reads `Saved as a preview on this device — not assigned to learners`.
4. Assignment appears in correctly scoped list with honest status. Open details; change draft when allowed; inspect submissions if real/preview data exists.

**Checks:** blank title, invalid dates/timezone, missing audience, attachments, unsaved changes, double submit, preview record never visible to real learner accounts, only one editor.

## F13 — Learner assignment → submit → educator review

**Screens:** S06/S26 learner variant → S30 educator.

1. Learner sees an assignment **only if it is genuinely distributed through an authorised existing backend**, or in a dedicated Preview persona scenario.
2. Open instructions, attach/text response according to actual supported format; save draft if supported; submit with confirmation; status updates.
3. Educator sees the submission only within permitted scope; reviews and sends feedback/mark only where backend supports it.
4. Learner sees status/feedback only after real release. For Preview, both sides work on the same **isolated preview fixture store** (not a claim of messaging between real users).

**Checks:** no real class/relationship => Preview only, cross-learner data denied, no hidden rubric/answer key, status transitions, refresh, return navigation.

## F14 — Educator reports → filter → inspect → export

**Screens:** S22/S24 → S29.

1. Open Reports, choose permitted class/learner group and reporting period.
2. Apply filters and see updated metrics, chart and detailed table; chart legends/data match table totals.
3. Click a row to a permitted learner detail, preserving report filter on back; export only if backend supports or create an explicitly labeled Preview CSV from the displayed preview records.
4. No learners => useful empty state; denial for out-of-scope learner.

**Checks:** data consistency, privacy scoping, no fabricated pass rates, mobile chart scroll and table alternative, export filename/content.

## F15 — Profile/settings → edit preferences → verify result

**Screens:** S21.

1. Open own profile/preferences. Editable fields reflect actual backend capability; frontend-only display preferences may persist locally.
2. Save and show location of persistence; cancel returns unchanged. Security/password change routes only to real existing identity provider flows.
3. Notification preferences toggle only if supported or are explicitly local Preview settings. Switching profile mode never changes backend roles.

**Checks:** invalid data, unsaved changes, reload, inaccessible setting, no password storage in mock.

## F16 — Study groups → discover/join → group detail → activity

**Screens:** S18 → S32.

1. Search or filter groups; open description and members if permitted.
2. Join/request/leave only via actual supported backend, or in a clearly labeled local Preview. Reflect membership state correctly.
3. Open group detail; navigate to available posts/resources/sessions where present; otherwise show appropriate empty states and limit unsupported controls.
4. Group involvement is **optional**; does not gate independent learning.

**Checks:** unauthorized group, duplicate join, leave confirmation, mobile view, no actual invite sent from preview.

## F17 — Messages → thread → compose → send/failed/retry

**Screens:** S19.

1. Open conversation list, select permitted thread, load history with sender and timestamp.
2. Compose message; validate empty input and size, submit once; show pending/sent if real backend confirms, failed/retry otherwise.
3. New thread/search/attachment actions are visible only if supported or clearly preview. In Preview, show `Local preview — no message was delivered` and allow local conversations to demonstrate full UI.

**Checks:** empty inbox, failed request, long message, mobile thread switching and keyboard focus, no reading arbitrary users' threads.

## F18 — Calendar → period/date → event → edit/return

**Screens:** S20, links from S03/S22.

1. Navigate month/week/agenda as implemented; today/next/previous and selected date update actual UI.
2. Click event for details and related resource/assignment; filter by event type.
3. Authorized create/edit/cancel event uses existing API or Preview with local-only label; unsaved changes and time zone handled.
4. Close or save returns to same date/filter; phone shows a legible agenda instead of tiny 7-column grid.

**Checks:** event around month/year boundary, invalid end-before-start, mobile agenda, class scope, timezone formatting, honest notification/schedule status.

## F19 — Contextual AI learning assistance → grounded response or graceful fallback

**Screens:** S08/S11/S17.

1. In Reader/Practice choose Explain, Simplify, Example, or Hint only where current documented feature exists. Show current resource/topic context before sending.
2. Call existing authorised AI endpoint; display loading, cancellation and retry appropriately; present citations/source metadata when returned. Never show hidden assessment answers.
3. Hint interactions keep server-returned `interactionId`; requesting next hint uses the same id; user can enter an attempt before more hints where policy calls for it. Never send client-chosen hintLevel as authoritative.
4. No key/service/data => show `AI assistance is unavailable right now. You can continue learning normally.` Do **not** invent a generated response as real AI.
5. Optional **Preview explanation examples** are allowed only with visible `Static Preview Example — not generated by AI`, separate from real response components.

**Checks:** AI provider missing, retrieval empty, malicious prompt/HTML sanitation, auth denial, sensitive data not logged, mobile help sheet not occluding question.

## F20 — Workspace navigation and laboratory preservation regression

**Screens:** app shell; existing Virtual Laboratory route (out of scope).

1. Navigate across learner Home, Library, Practice and back using top/side/mobile navigation; active states and breadcrumbs stay accurate.
2. Navigate to existing laboratory from original supported entry point. Confirm existing route still mounts, retains its own controls and state, and is not overridden by global CSS or new sidebar.
3. Return to learner workspace without losing required navigation context. **Do not change laboratory workbench, procedures, physics, visuals or backend calls as part of this task.**

**Checks:** no 404, no broken dynamic imports, no CSS collisions, no new duplicate lab route, desktop/mobile navigation, auth and permission boundary unchanged.

## Journey coverage priority and acceptance tiers

**P0 — must be integrated first and visually polished:** F01, F02, F03, F04, F05, F06, F07, F11, F19 where available, F20. These prove the independent learner core and reuse existing completed backend features.

**P1 — must have usable frontend-complete connected flows in this workstream:** F08–F10, F12–F15, F18. Use true API integration where present and honest Preview where absent.

**P2 — must have cohesive functional UI or explicitly isolated Preview, consistent with existing scope:** F16, F17, S31 tutor variant. Do not let P2 block P0 from shipping; do not call the whole UI pack complete until P2 dispositions are recorded and demonstrated.

## Required example journeys to demonstrate to the owner

**Learner walkthrough:** independent login → Home → Discover Biology → open Biology 101 → Reader chapter → add note and bookmark → resume from My Learning → answer practice → open available assessment → submit → result/pending marking → Progress → logout. Use real repo-backed data where present; mark specific Preview steps. Do not hardcode Biology 101 as the only subject; it is a demo fixture inspired by the images.

**Educator walkthrough:** authenticated educator → Dashboard → own learners/class or Preview class → Resources → create/publish supported Knowledge content → Assessment question bank/create/publish → Assignment editor → schedule/assign only if backend supports, otherwise Preview → view submissions/reports → calendar/messages as authorised. Do not claim a Preview assignment reached real learners.

**Mobile walkthrough:** repeat the learner Reader + Practice and educator Assignment Editor at phone width; all navigation, dialogs, drawers and interactions complete without hover or horizontal overflow.
