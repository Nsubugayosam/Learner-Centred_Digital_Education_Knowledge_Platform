import { expect, test } from "@playwright/test";
import { login, signup } from "./auth-journey";
import { receiveActivityEvents } from "./learning-events";

test("independent activity session completes, publishes facts and survives fresh sign-in", async ({ page, browser }, testInfo) => {
  const email = await signup(page, "activity");
  await expect(page.getByText("You have no planned activities yet.")).toBeVisible();
  const profile = await (await page.request.get("/api/platform/learners/me")).json();
  const planned = page.waitForResponse(response => response.url().endsWith("/api/platform/learning/activities")
    && response.request().method() === "POST");
  await page.getByRole("button", { name: "Plan activity", exact: true }).click();
  const response = await planned; expect(response.status()).toBe(201);
  const activity = await response.json(); expect(activity.status).toBe("PLANNED");
  const sink = receiveActivityEvents(activity.id);
  try {
    await page.getByRole("button", { name: "Start activity", exact: true }).click();
    await expect(page.getByRole("status").filter({ hasText: "Your session has started." })).toBeVisible();
    const completion = page.waitForResponse(result => result.url().endsWith(`/learning/activities/${activity.id}`)
      && result.request().method() === "PATCH");
    await page.getByRole("button", { name: "Complete activity", exact: true }).click();
    const completed = await completion; expect(completed.status()).toBe(200);
    const data = await completed.json();
    expect(data).toMatchObject({ status: "COMPLETED", learnerId: profile.id, session: { status: "COMPLETED" } });
    expect(data.startedAt).toBeTruthy(); expect(data.completedAt).toBeTruthy();
    expect(data).not.toHaveProperty("mastery"); expect(data).not.toHaveProperty("grade");
    const events = await sink.events;
    expect(events.map(event => event.eventType)).toEqual(["LearningActivityStarted", "LearningActivityCompleted"]);
    for (const event of events) expect(event).toMatchObject({ eventVersion: 1, producer: "learning-service",
      aggregateId: activity.id, payload: { learnerId: profile.id, learningActivityId: activity.id } });
    const traceId = completed.headers().traceparent.split("-")[1];
    await expect.poll(async () => {
      const trace = await (await page.request.get(`http://127.0.0.1:16686/api/traces/${traceId}`)).json();
      return Object.values(trace.data?.[0]?.processes ?? {}).map(value => (value as { serviceName: string }).serviceName);
    }, { timeout: 30000 }).toEqual(expect.arrayContaining(["api-gateway", "learning-service"]));
    await testInfo.attach("activity-http-trace-id", { body: traceId, contentType: "text/plain" });
  } finally { sink.cancel(); }

  const context = await browser.newContext();
  try {
    const other = await context.newPage(); await signup(other, "activity-other");
    await expect.poll(async () => (await other.request.get("/api/platform/learning/activities")).status()).toBe(200);
    expect(await (await other.request.get("/api/platform/learning/activities")).json()).toEqual([]);
    expect((await other.request.get(`/api/platform/learning/activities/${activity.id}`)).status()).toBe(404);
    expect((await other.request.patch(`/api/platform/learning/activities/${activity.id}`, {
      headers: { Origin: new URL(other.url()).origin }, data: { status: "ACTIVE" },
    })).status()).toBe(404);
  } finally { await context.close(); }
  await page.getByRole("button", { name: "Sign out", exact: true }).click();
  await login(page, email);
  const card = page.getByRole("article", { name: "Reading activity" });
  await expect(card.getByText("Completed", { exact: true })).toBeVisible();
  await expect(card.getByRole("button")).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath("activities.png"), fullPage: true });
});

test("activity proxy rejects anonymous, cross-origin and unsupported commands", async ({ request }) => {
  expect((await request.get("/api/platform/learning/activities")).status()).toBe(401);
  expect((await request.post("/api/platform/learning/activities", {
    headers: { Origin: "https://untrusted.example.test" }, data: { activityType: "READING" },
  })).status()).toBe(403);
  expect((await request.delete("/api/platform/learning/activities/00000000-0000-0000-0000-000000000001")).status()).toBe(404);
  expect((await request.patch("/api/platform/learning/activities", { data: { status: "ACTIVE" } })).status()).toBe(404);
});
