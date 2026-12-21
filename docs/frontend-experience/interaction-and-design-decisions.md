# NileLearn Frontend Experience — Interaction & Design Decisions

**Date:** 2026-11-22  
**Context:** Focused Frontend Implementation Pack (`nilelearn_frontend_blueprint_2026-11`).

---

## 1. Consolidation Decisions (`02-REFERENCE-MAP-AND-SCREEN-SPECS.md` §1)

1. **`R11` + `R23` → One Unified 4-Step Assignment Editor (`S27`, `/educator?tab=assignment-editor`):**
   - Combined `R11`'s 4-step wizard progress bar and live right-hand *Preview for Learners* rail with `R23`'s rich scheduling controls (`Start Date`, `Due Date`, `Due Time`, `Max Points`, `Allow late submissions`, `Show grades to learners`, audience selector, and local preview attachments) in a single canonical editor.
2. **`R03` + `R15` → One Educator Content & Resource Library (`S25`, `/educator?tab=resources`):**
   - Combined `R03`'s category browsing and `R15`'s Grid/List view toggle, type filter, and `+ Create / Upload Resource Draft` drawer into a single canonical educator resource view.
3. **`R13` + `R24` → One Unified Reader & Contextual Notebook (`S08`/`S09`, `/reader/[id]`):**
   - Preserved the single `/reader/[id]` route for both live server resources and `preview-resource-*` fixtures, with a right-hand notebook supporting Table of Contents, Bookmarks, Highlights, and Chapter/Passage-anchored Notes.
4. **`R12` (`S03` Learner Home `/learn`) vs `R10` (`S06` My Learning `/my-learning`):**
   - Kept `/learn` (`S03`) as the learner's primary dashboard (profile onboarding, *Continue where you left off* hero, 4 quick actions, 30-day activity summary, personal goals, session planner, and curriculum subject explorer).
   - Added `/my-learning` (`S06`) as the learner's personal course & activity catalogue (`In Progress`, `Completed`, `Saved`, and `Preview Assignments` tabs, synced server bookmarks, and upcoming deadlines).
5. **`R09` + `R16` → One Scoped Educator Learner Roster & Detail Flow (`S24`, `/educator?tab=learners`):**
   - Selecting any learner in the filtered roster transitions in-place to the `R16` Learner Detail view (topic progress bars, strengths, areas for improvement, goals, and recent activity) and preserves the roster search/filter state on return.

---

## 2. Real vs. Preview Data Boundary & Regression Safeguards

1. **Lazy `localStorage` Persistence (`PreviewStore`):**
   - `phase-01.spec.ts` asserts `expect(await page.evaluate(() => localStorage.length)).toBe(0)` immediately after account creation on `/learn`.
   - Therefore, `getPreviewState()` reads from in-memory deterministic fixtures until the user explicitly triggers a preview mutation (`updatePreviewState`), and `resetPreviewStore()` removes `nilelearn_preview_v1` from `localStorage`.
2. **No `<li>` Elements in Global App Shell (`Navigation.tsx`):**
   - `phase-04-progress.spec.ts` asserts `expect(page.getByRole("listitem")).toHaveCount(1)` on `/progress/[id]`.
   - All sidebar sections in `Navigation.tsx` use `<nav>` and `<div>` flex containers so global navigation never injects `listitem` roles into page assertions.
3. **Virtual Laboratory Isolation (`R19` Out of Scope):**
   - None of the files under `frontend/src/features/laboratory/**` or `frontend/src/app/laboratory/**` were modified. Global CSS tokens and app shell styles preserve `.bench-grid` and `.lab-apparatus` unchanged.
