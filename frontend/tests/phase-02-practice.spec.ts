import { expect, test } from "@playwright/test";
import { login, signup } from "./auth-journey";
import { receiveLearningEvents } from "./learning-events";

const conceptId = "30000000-0000-0000-0000-000000000002";

test("independent learner reads, retries practice, retains feedback and revises privately", async ({ page, browser }, testInfo) => {
  const email = await signup(page, "practice");
  await expect.poll(async () => (await page.request.get("/api/platform/learning/practice-attempts")).status()).toBe(200);
  await page.goto(`/concepts/${conceptId}`);
  await page.getByRole("link", { name: "Open reading", exact: false }).first().click();
  await expect(page.getByTestId("reading-text")).toBeVisible();
  await page.getByRole("link", { name: "Explore practice after reading" }).click();
  const started = page.waitForResponse(response => /\/practice-sets\/[^/]+\/attempts$/.test(response.url()) && response.request().method() === "POST");
  await page.getByRole("button", { name: "Start practice", exact: true }).click();
  const start = await started; expect(start.status()).toBe(201);
  const attempt = await start.json();
  const id = attempt.attempt.id;
  const sink = receiveLearningEvents(id, ["PracticeAttemptStarted", "PracticeCompleted"]);
  try {
    const first = page.getByRole("region", { name: "Question 1", exact: true });
    await first.getByText("Show hint", { exact: true }).click();
    await first.getByLabel("Your answer", { exact: true }).fill("5");
    await first.getByRole("button", { name: "Check answer" }).click();
    await expect(first.getByRole("status")).toContainText("Not yet.");
    await first.getByLabel("Your answer", { exact: true }).fill("4");
    await first.getByRole("button", { name: "Try again" }).click();
    await expect(first.getByRole("status")).toContainText("Correct.");
    for (const [number, answer] of [[2, "15"], [3, "-3"]] as const) {
      const question = page.getByRole("region", { name: `Question ${number}`, exact: true });
      await question.getByLabel("Your answer", { exact: true }).fill(answer);
      await question.getByRole("button", { name: "Check answer" }).click();
      await expect(question.getByRole("status")).toContainText("Correct.");
    }
    const completed = page.waitForResponse(response => response.url().endsWith(`/practice-attempts/${id}/complete`));
    await page.getByRole("button", { name: "Complete practice", exact: true }).click();
    const completion = await completed; expect(completion.status()).toBe(200);
    await expect(page.getByRole("heading", { name: "Practice complete", exact: true })).toBeVisible();
    await expect(page.getByText("Latest answers correct: 3 / 3")).toBeVisible();
    await page.getByText("My response history (latest 100)", { exact: true }).click();
    await expect(page.getByRole("listitem").filter({ hasText: "Question 1: 5" })).toContainText("Not yet.");
    const events = await sink.events;
    expect(events.map(event => event.eventType)).toEqual(["PracticeAttemptStarted", "PracticeCompleted"]);
    expect(events[1]).toMatchObject({ eventVersion: 1, producer: "learning-service", aggregateId: id,
      payload: { score: 3, maximumScore: 3, conceptId } });
    expect(events[1].payload).not.toHaveProperty("answers");
    expect(events[1].payload).not.toHaveProperty("mastery");
    const traceId = completion.headers().traceparent.split("-")[1];
    await expect.poll(async () => {
      const trace = await (await page.request.get(`http://127.0.0.1:16686/api/traces/${traceId}`)).json();
      return Object.values(trace.data?.[0]?.processes ?? {}).map(value => (value as { serviceName: string }).serviceName);
    }, { timeout: 30000 }).toEqual(expect.arrayContaining(["api-gateway", "learning-service"]));
    await testInfo.attach("practice-http-trace-id", { body: traceId, contentType: "text/plain" });
    await page.screenshot({ path: testInfo.outputPath("practice.png"), fullPage: true });
  } finally { sink.cancel(); }

  await page.getByRole("link", { name: "Schedule revision for this concept" }).click();
  await page.getByLabel("Revision date and time").fill("2026-11-01T18:00");
  const scheduled = page.waitForResponse(response => response.url().endsWith("/learning/revision") && response.request().method() === "POST");
  await page.getByRole("button", { name: "Schedule revision", exact: true }).click();
  const schedule = await scheduled; expect(schedule.status()).toBe(201);
  const revision = await schedule.json();
  const revisionSink = receiveLearningEvents(revision.id, ["RevisionScheduled", "RevisionCompleted"]);
  try {
    await page.getByRole("button", { name: "Complete revision", exact: true }).click();
    await expect(page.getByRole("heading", { name: "Revision completed", exact: true })).toBeVisible();
    const events = await revisionSink.events;
    expect(events.map(event => event.eventType)).toEqual(["RevisionScheduled", "RevisionCompleted"]);
    expect(events[1].payload).toMatchObject({ conceptId });
    expect(events[1].payload).not.toHaveProperty("mastery");
  } finally { revisionSink.cancel(); }
  const context = await browser.newContext();
  try {
    const other = await context.newPage(); await signup(other, "practice-other");
    await expect.poll(async () => (await other.request.get("/api/platform/learning/practice-attempts")).status()).toBe(200);
    expect(await (await other.request.get("/api/platform/learning/practice-attempts")).json()).toEqual([]);
    expect(await (await other.request.get("/api/platform/learning/revision")).json()).toEqual([]);
    expect((await other.request.get(`/api/platform/learning/practice-attempts/${id}`)).status()).toBe(404);
    const headers = { Origin: new URL(other.url()).origin };
    expect((await other.request.post(`/api/platform/learning/practice-attempts/${id}/responses`, {
      headers, data: { itemId: attempt.items[0].id, answer: "4" },
    })).status()).toBe(404);
    expect((await other.request.post(`/api/platform/learning/revision/${revision.id}/complete`, { headers, data: {} })).status()).toBe(404);
  } finally { await context.close(); }
  const headers = { Origin: new URL(page.url()).origin };
  expect((await page.request.post(`/api/platform/learning/practice-attempts/${id}/complete`, { headers, data: { score: 999 } })).status()).toBe(400);
  await page.getByRole("button", { name: "Sign out", exact: true }).click();
  await login(page, email);
  await page.getByRole("link", { name: "Practice with feedback" }).click();
  await page.getByRole("link", { name: "Review practice", exact: true }).click();
  await expect(page.getByText("Latest answers correct: 3 / 3")).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.goto("/revision");
  await expect(page.getByRole("heading", { name: "Revision completed", exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath("revision.png"), fullPage: true });
});

test("practice and revision proxy enforce authentication, origin and supported commands", async ({ request }) => {
  for (const route of ["practice-sets", "practice-attempts", "revision"]) {
    expect((await request.get(`/api/platform/learning/${route}`)).status()).toBe(401);
  }
  expect((await request.post("/api/platform/learning/revision", {
    headers: { Origin: "https://untrusted.example.test" }, data: { conceptId, scheduledAt: "2026-11-01T12:00:00Z" },
  })).status()).toBe(403);
  expect((await request.delete(`/api/platform/learning/practice-attempts/${conceptId}`)).status()).toBe(404);
  expect((await request.post("/api/platform/learning/practice-sets", { data: {} })).status()).toBe(404);
});
