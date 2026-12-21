# NileLearn — Preview Dataset, Cross-Screen Consistency and UX Copy Contract

**Purpose:** When a backend capability is not yet available, implement coherent, functioning frontend **Preview** journeys rather than a random disconnected set of sample cards. The fixture catalogue below is explicitly fictional and must never be represented as production learner data or authoritative content. **Real APIs take precedence wherever available.**

## 1. Preview activation and isolation

- Determine the project's existing mock/demo conventions first. Reuse them if secure and clearly labeled.
- Enable simulated **write** operations only in a development/test/demo context selected by explicit frontend config/feature availability. Avoid silently activating fake save/publish/send actions for production users. A production build with an unsupported feature may show a polished but truthful unavailable/read-only state instead.
- Preview mode should be visible in the screen toolbar and again by affected action/status: **`Preview — local demonstration, not synced with the server`**.
- No preview operation should issue an API write, Kafka trigger, email, invitation, notification, real upload or AI call that isn't actually supported.
- Preview data persistence may be local to the browser; include Reset Preview so tests and users can return to baseline. Isolation must distinguish demo persona and feature.
- All preview objects use IDs prefixed `preview-` and a typed `origin: 'local-preview'` marker, even if the server uses UUIDs. Never submit `preview-` IDs to real services.
- Learner and educator examples may refer to one another **inside the same isolated demonstration store** for a coherent demo (e.g., assignment appears in demo learner view), but this is never equivalent to sending a real assignment.

## 2. Single shared fixture graph (do not clone per page)

Use ONE seed dataset for the entire preview experience, with stable relationships. Suggested content; if the app already has a consistent richer demo seed, reuse it rather than creating duplicates.

### Catalogue / learning content

| Entity | Preview ID | Display content | Relationships |
|---|---|---|---|
| Subject | `preview-subject-biology` | Biology | Course Biology 101, Cell Structure |
| Subject | `preview-subject-chemistry` | Chemistry | Intro Chemistry, Atomic Structure |
| Subject | `preview-subject-maths` | Mathematics | Algebra Foundations |
| Course | `preview-course-biology101` | Biology 101 — Cell Structure and Function | Biology; 4 chapters; 1 practice set; 1 deck |
| Course | `preview-course-chemistry101` | Introductory Chemistry | Chemistry; at least 2 chapters |
| Course | `preview-course-algebra` | Algebra Foundations | Mathematics; at least 2 chapters |
| Resource | `preview-resource-cell-biology` | Biology 101: Cells and Organelles | Course Biology 101; readable document/text |
| Resource | `preview-resource-plant-cells` | Plant vs Animal Cells | Biology 101; illustrated material if suitable media exists |
| Resource | `preview-resource-chemistry` | Atomic Structure Notes | Chemistry |
| Practice set | `preview-practice-cell-organelle` | Organelles Practice | Biology 101; 5–8 example questions |
| Flashcard deck | `preview-deck-cell-organelle` | Cell Organelles — Quick Review | Biology 101; 6–10 cards |
| Assessment | `preview-assessment-cell-basics` | Cell Biology Quiz | Published in **preview only**; 5 questions |

**Chapter structure for Biology 101 example:**

1. Cell theory and types of cells.
2. Cytoplasm and organelles.
3. Nucleus, mitochondria and ribosomes.
4. Plant vs animal cells and review.

Use concise scientifically sound elementary explanations. Avoid fabricated scientific claims, pseudo-real lab measurements or user-generated AI facts. References contain example illustrations; do not rip screenshot crops as actual content. Use existing licensed learning media, simple sourced/public domain assets, or readable vector explanations that are actually part of the frontend.

### Practice and flashcard consistency

- Practice questions reference exact Biology 101 chapter IDs; marking in preview is deterministic. At least one correct and one incorrect path must exist, with meaningful explanations.
- A sample flashcard such as `What does a mitochondrion do?` → `Produces much of the cell's usable ATP through cellular respiration` may be reused consistently across the deck and topic link. Answers are revealed only after the user chooses Reveal.
- **Preview assessment** may contain an answer key inside preview fixtures, but this must NEVER be confused with, merged into or exposed from a real backend assessment. For real attempts, render only safe DTO fields; no answer-key leakage.
- Practice completion may increment **preview** progress history, not real progress. Real Phase 4 progress must not be patched to align with a cosmetic demo stat.

### Demo participants, groups, classes and schedule

| Preview ID | Meaning | Use / restrictions |
|---|---|---|
| `preview-learner-alex` | Alex Demo, independent learner | No class/organisation relationship required for ordinary learning |
| `preview-learner-sam` | Sam Demo, classroom learner | Only inside isolated Preview educator/class data |
| `preview-learner-jordan` | Jordan Demo, classroom learner | Only inside isolated Preview educator/class data |
| `preview-educator-lee` | Lee Demo, biology educator | Owns Preview class/group/assignment only |
| `preview-class-biology` | Biology 101 — Practice Class | Fictional class used for the educator journey |
| `preview-group-cell-study` | Cell Biology Study Group | Fictional optional study group, not school enrollment |
| `preview-assignment-cell-worksheet` | Cell Membrane Worksheet | Preview class assignment linked to biology content |

Prefer explicit `Demo` labels in personas rather than realistic full identities that might be confused with real accounts. No actual contact addresses, bank details, identifiable minors, health profiles, school records or personal messages.

**Date rule:** derive preview upcoming events relative to the current local date instead of hard-coding the 2024/2025 dates visible in the PNGs. Example: `today + 3 days` for a demo quiz deadline; `today + 7 days` for a demo study session. Timezones must be displayed accurately. Prevent hydration mismatches from locale/date formatting.

## 3. Cross-screen invariants that the agent must enforce

**Resource identity:** the same Biology resource appears in Discover, Library, My Learning, Reader, Saved resources and Recent Activity with the same stable ID/title/type. It should not mysteriously change title/cover/creator between screens.

**Reading position:** after opening Biology 101 chapter 3 and leaving, the same chapter appears as Continue/Resume in My Learning and Learner Home. A note created there appears in that resource's reader notes panel, not in unrelated Chemistry notes.

**Bookmark:** saving a Biology resource in Discover updates its saved state in Library and My Learning. Unsave everywhere updates coherently. A bookmark is distinct from a text selection highlight.

**Practice/progress:** completing the practice set changes preview learner progress/history once, not once per reload. A failed/abandoned practice should not show as completed.

**Assessment:** starting a preview Cell Biology Quiz creates one preview attempt; submission locks that attempt; the result is visibly a sample result, not an authoritative grade. A demo educator can view only that demo's permitted attempt, never a real user's data.

**Educator assignment:** a demo teacher creates or edits Cell Membrane Worksheet in S27; it appears in S26 and the demo class. If demo learner view shows it, label the full cross-persona experience Preview; this must not send a notification to a real learner.

**Messages:** a demo message sent in S19 appears in the local preview conversation thread with clear `not delivered` status; it does not create a real inbox message.

**Calendar:** a preview assignment due date or study session displays consistently in calendar and relevant detail view. Preview events are not emailed or sent to real schedules.

**Reports:** preview charts derive from the same preview class and submission state as the demo roster; avoid hard-coded 88% metrics that do not match underlying records.

**Permissions:** real login/session remains unchanged. A Preview toggle or preview educator persona never elevates the authenticated user's actual permissions. If demonstration of both learner and educator personas is needed, use a clearly isolated developer showcase/fixture mode, not an API role switch.

## 4. Exact action copy for truthful UX

| Situation | UI action | On success display | Must NOT say |
|---|---|---|---|
| Real resource saved | `Save` | `Saved to your library` after API confirmation | `Saved` before server response |
| Preview resource saved | `Save for Preview` or `Save` in labeled Preview | `Saved in this browser only` | `Synced to your account` |
| Preview draft assignment | `Save Preview Draft` | `Preview draft saved on this device. No learner was assigned.` | `Assignment sent` |
| Real published assessment | `Publish` (authorised) | Backend-confirmed `Published` | `Published` on 403 or failed call |
| Preview content publish simulation | `Preview Publication` | `Publication preview complete. No live content was published.` | `ConceptPublished event emitted` |
| Preview message | `Add to Preview Thread` | `Added to local demo conversation; not delivered` | `Message sent` |
| AI service absent | `Explain` if action is available | `AI assistance is unavailable right now. Continue learning normally.` | Fake AI-generated response |
| Demo practice result | `Finish Practice` | `Preview practice complete — this score isn't recorded in your account` | `Official score recorded` |
| Preview file attached | `Add Local File for Preview` | `Attached for preview only; not uploaded` | `Upload complete` |
| Real server error | `Retry` | Specific readable error + preserved input | Generic `Success` toast |

## 5. Visible flags for preview and integration status

Adopt a small status treatment, not a giant intrusive banner on every card:

- On a preview-only page: one persistent contextual notice under the page header, e.g. `Preview mode · Example data; changes stay on this device`.
- On a mixed real/preview page: a small origin chip for each preview section or form plus precise post-action confirmation.
- On actual backend-connected pages: no preview badge needed. Use standard optimistic/pending/error patterns; don't claim every part of a page is real if only read is connected.
- Distinguish `Example`, `Draft`, `Published`, `Assigned`, `Completed`, `Pending Review`, `Not Synced` by text and accessibility label, not color alone.

## 6. Preview-to-real API handoff without UI reconstruction

For every preview operation, add one row in `backend-alignment-backlog.md`:

`Flow ID | Screen ID | User action | Required backend domain/service (if known) | Request conceptual fields | Response conceptual fields | Authorization/ownership | Status transitions | Error cases | Current preview fixture | Priority`.

The backend contract fields may remain conceptual until approved; **do not invent routes**. Design the view models so future integration can replace repository adapters with minimal page changes. Before marking `REAL_CONNECTED`, test server persistence via actual endpoint and browser refresh; the presence of a styled `Save` button is not evidence.

## 7. Fixture quality checks

- Every reference card opens a real preview detail or backend detail, never 404.
- Every example chapter/resource used in learner flows is renderable by existing frontend.
- There are empty and populated fixtures for all major collections (Discover, My Learning, classroom roster, assignments, messages, calendar).
- One learner has no organisation/class; independent learner flow fully works.
- At least one valid/invalid practice response and one graded/pending-result scenario exist.
- One educator can complete assignment editor from start to preview saved draft using only UI actions.
- Every demo event date is relative to the current date and consistent across Home, Calendar and Assignments.
- Reset Preview returns to deterministic baseline and removes preview-only browser state, never any server record.
