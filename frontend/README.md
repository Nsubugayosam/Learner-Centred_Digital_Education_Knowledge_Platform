# Learner frontend

The Next.js application uses the existing Gateway and Authentication OTP flow. Identity tokens
are held in HttpOnly SameSite cookies; browser code never receives or stores them. The server
allowlists API paths and checks the Origin header on writes. Refresh uses the Authentication
service's existing rotating session. No browser accesses Kafka, PostgreSQL or object storage.

From the repository root, populate the ignored `.env` using `.env.example`, then run
`docker compose up -d --build`. Open http://127.0.0.1:3000. Compose binds the frontend to loopback
and explicitly permits HTTP cookies for local use. HTTPS deployments must remove that override
and set `SESSION_COOKIE_SECURE=true`. Set `PUBLIC_ORIGIN` to the exact browser-facing HTTPS
origin so write requests pass the origin check behind a reverse proxy. `GATEWAY_URL` is server-only.

For frontend development, run `npm ci` then `npm run dev` here with the backend Compose stack
running. Verification: `npm run lint`, `npm run build`, `npm run typecheck`,
`npm audit --omit=dev`, `npx playwright install chromium`, `npm run test:e2e`.
Set `PLAYWRIGHT_EXTERNAL_SERVER=true` to test the running Compose frontend. Otherwise Playwright
starts the local production server; build first. Tests require the local Docker Compose Kafka
container and create unique synthetic accounts. They exercise real APIs, OTP, Kafka projection,
object-backed reading, ownership, preferences, marks and resume on desktop/mobile Chromium.
Phase 2 adds private goal creation/listing on My learning, optional descriptions/target dates,
and goal persistence after fresh OTP sign-in. `phase-02-goals.spec.ts` also checks identity
spoofing rejection and Gateway/Learning plus Learner/Kafka/Learning traces. These tests share
the existing real-OTP helper with the Phase 1 regression suite.

Authentication publishes OTP notifications to the existing Kafka notification topic. Actual email
delivery is not implemented until the notification phase. The **test-only** receiver consumes the
synthetic account's fresh notification in memory and enters its OTP in the real browser form.
It does not disable two-factor authentication. Do not use this local test sink as a production
delivery channel. Browser traces/videos are disabled to keep credentials out of artifacts.

The initial curated book/article reader handles UTF-8 text up to 2 MiB. Library verifies the
stored checksum, serves published content, and owns versioned paragraph/selection anchors.
Position is saved on passage navigation or explicitly with Save position. Highlight selection,
private note editing, bookmarks and preference changes persist independently of organisation
membership. Reading position is not a mastery measure. Additional formats, public authoring,
full curriculum governance and organisation relationships follow the documented roadmap.

For coexistence with other local projects, set the optional `EDUCATION_*_PORT` variables in the
root `.env`. Container-to-container addresses remain unchanged. A host-run frontend may set
`GATEWAY_URL` to the overridden gateway port; the Compose frontend uses its internal address.
