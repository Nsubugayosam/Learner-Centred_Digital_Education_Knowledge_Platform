# NileLearn — Focused Frontend Implementation Pack

**Six detailed Markdown specifications + 24 labeled UI reference images.**

This is an **agent-ready frontend implementation brief**, not an existing frontend repository and not finished frontend code. The agent must first inspect the real NileLearn source tree, preserve working functionality, and then carry out the implementation. Backend gaps are handled as **explicit, stateful frontend previews** for this UI-focused work; they are documented for later API alignment. The existing **Virtual Laboratory must not be redesigned or removed**.

## Give the coding agent this pack

1. Place this extracted folder somewhere the agent can read (for example `frontend-design-input/` within or alongside the project repository). Keep `references/` and `docs/` together.
2. Give the agent the entire folder and the copy-paste instruction below. The agent should follow `AGENTS.md` first and then the docs in numerical order.
3. Retain the current application and existing backend. The agent must inspect what exists before altering anything.

## Copy-paste agent instruction

> Implement the focused NileLearn frontend/UX workstream described in the supplied `nilelearn_frontend_blueprint_2026-11` package. Read repository `AGENTS.md`, inspect the existing code and functional frontend, then read `docs/00-START-HERE-AGENT-MANDATE.md` through `docs/05-PREVIEW-DATA-AND-CONSISTENCY-CONTRACT.md` and inspect all 24 images in `references/`. This is an **implementation request, not a planning-only task**. Preserve/reuse existing working frontend code and backend integrations, consolidate duplicates, and implement the specified coherent responsive screens and genuinely interactive end-to-end frontend journeys. Where backend operations are not yet implemented, use clearly labeled, isolated, stateful Preview adapters, never fake server success. Do not modify, remove, replace, or redesign the existing Virtual Laboratory frontend/simulator; only regression-test its integration with shared navigation. Use available frontend/UI/UX/accessibility/testing skills and existing repo tooling. Audit first, implement incrementally, run actual component/E2E/accessibility/mobile tests, record genuine verification and backend gaps, and automatically continue across the specified frontend slices without routine questions. Stop only for real security, destructive-data or unresolvable domain-contract decisions. Follow `AGENTS.md` and do not add agent attribution to commits.

## Directory

```text
nilelearn_frontend_blueprint_2026-11/
  README.md
  docs/
    00-START-HERE-AGENT-MANDATE.md
    01-DESIGN-SYSTEM-AND-INFORMATION-ARCHITECTURE.md
    02-REFERENCE-MAP-AND-SCREEN-SPECS.md
    03-END-TO-END-USER-FLOWS.md
    04-INTEGRATION-TESTING-AND-DELIVERY.md
    05-PREVIEW-DATA-AND-CONSISTENCY-CONTRACT.md
  references/
    R01-study-groups.png
    ...
    R19-virtual-laboratory-reference-only.png  # do not redesign
    ...
    R24-reading-notes.png
```

**Design input:** these reference images are suggested visual directions, not literal production content or evidence that a backend feature exists. The `docs/02` mapping tells the agent exactly how overlapping images consolidate into canonical screens.
