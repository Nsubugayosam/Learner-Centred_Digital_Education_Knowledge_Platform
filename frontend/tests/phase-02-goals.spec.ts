import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";

test("independent goals persist across OTP sign-in and remain private", async ({ page, browser }, testInfo) => {
  const creation = page.waitForResponse(response => response.url().endsWith("/api/platform/learners/me")
    && response.request().method() === "POST");
  const email = await signup(page, "phase2");
  await expect.poll(async () => (await page.request.get("/api/platform/learning/goals")).status(),
    { timeout: 60000 }).toBe(200);
  await expect(page.getByText("You have no learning goals yet.", { exact: false })).toBeVisible();
  const profile = await (await page.request.get("/api/platform/learners/me")).json();
  expect(profile.id).not.toBe(profile.userId);
  expect(profile).not.toHaveProperty("organisationId");
  const creationTraceId = (await creation).headers().traceparent.split("-")[1];
  await expect.poll(async () => {
    const trace = await (await page.request.get(`http://127.0.0.1:16686/api/traces/${creationTraceId}`)).json();
    return Object.values(trace.data?.[0]?.processes ?? {})
      .map(process => (process as { serviceName: string }).serviceName);
  }, { timeout: 45000 }).toEqual(expect.arrayContaining(["api-gateway", "learner-service", "learning-service"]));
  await testInfo.attach("learner-to-learning-trace-id", { body: creationTraceId, contentType: "text/plain" });
  const title = `Improve algebra ${randomUUID().slice(0, 8)}`;
  const description = `Private plan ${randomUUID()}: practise balancing equations.`;
  await page.getByLabel("Goal title", { exact: true }).fill(title);
  await page.getByLabel("How will you work towards it? (optional)").fill(description);
  await page.getByLabel("Target date (optional)").fill("2026-12-31");
  await page.getByRole("button", { name: "Save goal", exact: true }).click();
  await expect(page.getByRole("status").filter({ hasText: "Your goal is saved." })).toBeVisible();
  await expect(page.getByRole("heading", { name: title, exact: true })).toBeVisible();
  await expect(page.getByText(description, { exact: true })).toBeVisible();
  const response = await page.request.get("/api/platform/learning/goals");
  expect(response.status()).toBe(200);
  const goals = await response.json();
  expect(goals).toHaveLength(1);
  expect(goals[0]).toMatchObject({ title, description, learnerId: profile.id,
    createdByUserId: profile.userId, targetDate: "2026-12-31" });
  expect(goals[0]).not.toHaveProperty("mastery");
  const traceId = response.headers().traceparent.split("-")[1];
  await expect.poll(async () => {
    const trace = await (await page.request.get(`http://127.0.0.1:16686/api/traces/${traceId}`)).json();
    expect(JSON.stringify(trace)).not.toContain(description);
    return Object.values(trace.data?.[0]?.processes ?? {})
      .map(process => (process as { serviceName: string }).serviceName);
  }, { timeout: 30000 }).toEqual(expect.arrayContaining(["api-gateway", "learning-service"]));
  await testInfo.attach("goal-trace-id", { body: traceId, contentType: "text/plain" });

  const otherContext = await browser.newContext();
  try {
    const other = await otherContext.newPage();
    await signup(other, "phase2-other");
    await expect.poll(async () => (await other.request.get("/api/platform/learning/goals")).status(),
      { timeout: 45000 }).toBe(200);
    expect(await (await other.request.get("/api/platform/learning/goals")).json()).toEqual([]);
    const forged = await other.request.post("/api/platform/learning/goals", {
      headers: { Origin: new URL(other.url()).origin }, data: { title: "Forged owner", learnerId: profile.id },
    });
    expect(forged.status()).toBe(400);
    expect(await (await other.request.get("/api/platform/learning/goals")).json()).toEqual([]);
  } finally { await otherContext.close(); }

  const invalid = await page.request.post("/api/platform/learning/goals", {
    headers: { Origin: new URL(page.url()).origin }, data: { title: "x".repeat(201) },
  });
  expect(invalid.status()).toBe(400);
  expect(await (await page.request.get("/api/platform/learning/goals")).json()).toHaveLength(1);
  await page.getByRole("button", { name: "Sign out", exact: true }).click();
  await expect(page).toHaveURL(/\/login$/);
  expect((await page.request.get("/api/platform/learning/goals")).status()).toBe(401);
  await login(page, email);
  await expect(page.getByRole("heading", { name: title, exact: true })).toBeVisible();
  await expect(page.getByText(description, { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath("goals.png"), fullPage: true });
});

test("goal proxy preserves anonymous, origin and route boundaries", async ({ request }) => {
  expect((await request.get("/api/platform/learning/goals")).status()).toBe(401);
  expect((await request.post("/api/platform/learning/goals", {
    headers: { Origin: "https://untrusted.example.test" }, data: { title: "Foreign origin" },
  })).status()).toBe(403);
  expect((await request.get("/api/platform/learning/unimplemented")).status()).toBe(404);
  expect((await request.delete("/api/platform/learning/goals")).status()).toBe(404);
});
