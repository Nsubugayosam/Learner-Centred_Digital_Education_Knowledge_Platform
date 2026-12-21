import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";

const resourceId = "40000000-0000-0000-0000-000000000001";
test.beforeAll(async ({ request }) => {
  await expect.poll(async () => {
    const response = await request.get("/api/platform/curriculum/frameworks/10000000-0000-0000-0000-000000000001/subjects");
    if (response.status() !== 200) return false;
    const data = await response.json(); return Array.isArray(data) && data.some(item => item.name === "Mathematics Foundations");
  }, { timeout: 90000 }).toBe(true);
});

test("independent learner discovers, reads, saves private work and resumes after OTP sign-in", async ({ page, context, browser }, testInfo) => {
  const email = await signup(page);
  const cookies = await context.cookies();
  expect(cookies.filter(cookie => cookie.name.startsWith("education_")).every(cookie => cookie.httpOnly && cookie.sameSite === "Lax")).toBeTruthy();
  expect(await page.evaluate(() => localStorage.length)).toBe(0);
  const profile = await (await page.request.get("/api/platform/learners/me")).json();
  expect(profile.id).not.toBe(profile.userId); expect(profile).not.toHaveProperty("organisationId");
  for (const [filter, id, expected] of [
    ["subjectId", "20000000-0000-0000-0000-000000000001", 2],
    ["topicId", "30000000-0000-0000-0000-000000000001", 2],
    ["conceptId", "30000000-0000-0000-0000-000000000002", 1],
    ["learningOutcomeId", "30000000-0000-0000-0000-000000000004", 1],
  ] as const) {
    const response = await page.request.get(`/api/platform/library/resources/search?${filter}=${id}`);
    expect(response.status()).toBe(200); expect(await response.json()).toHaveLength(expected);
  }
  await page.getByRole("link", { name: "Profile", exact: true }).click();
  await page.getByLabel("Reader text size").selectOption("large");
  await page.getByLabel("Reader appearance").selectOption("dark");
  await page.getByLabel("Education level").fill("Foundations");
  await page.getByRole("button", { name: "Save preferences" }).click();
  await expect(page.getByRole("status")).toHaveText("Your preferences are saved.");
  await page.getByRole("link", { name: "My learning", exact: true }).click();
  await expect(page.getByText("Open Learning Starter", { exact: true })).toBeVisible();
  await page.getByRole("link", { name: "Mathematics Foundations", exact: true }).click();
  await page.getByRole("link", { name: /Algebra foundations/ }).click();
  await page.getByRole("link", { name: /Solving linear equations/ }).click();
  await expect(page.getByText("Solve a one-variable linear equation and check the result by substitution.")).toBeVisible();
  await expect(page.getByText("prepares you for")).toBeVisible();
  await page.getByRole("link", { name: "Linear equations: a first guide", exact: true }).click();
  await expect(page.getByTestId("reading-text")).not.toBeEmpty();
  await expect(page.locator(".reader")).toHaveClass(/text-large/);
  await expect(page.locator(".reader")).toHaveClass(/theme-dark/);
  const contentResponse = await page.request.get(`/api/platform/library/resources/${resourceId}/content`);
  expect(contentResponse.status()).toBe(200);
  const traceId = contentResponse.headers().traceparent.split("-")[1];
  await expect.poll(async () => {
    const result = await page.request.get(`http://127.0.0.1:16686/api/traces/${traceId}`);
    const data = await result.json();
    const processes = data.data?.[0]?.processes ?? {};
    return Object.values(processes).map(process => (process as { serviceName: string }).serviceName);
  }, { timeout: 30000 }).toEqual(expect.arrayContaining(["api-gateway", "knowledge-service"]));
  await testInfo.attach("reader-trace-id", { body: traceId, contentType: "text/plain" });
  await page.getByRole("button", { name: "Next passage" }).click();
  await expect(page.getByTestId("passage-number")).toContainText("Passage 2 of");
  await page.getByRole("button", { name: "Bookmark passage" }).click();
  await expect(page.getByRole("status")).toHaveText("Bookmark saved.");
  await page.getByTestId("reading-text").evaluate(element => {
    const node = element.querySelector("span")!.firstChild!;
    const range = document.createRange(); range.setStart(node, 0); range.setEnd(node, 8);
    window.getSelection()!.removeAllRanges(); window.getSelection()!.addRange(range);
    element.dispatchEvent(new MouseEvent("mouseup", { bubbles: true }));
  });
  await page.getByRole("button", { name: "Highlight selection" }).click();
  await expect(page.getByTestId("reading-text").locator("mark")).toHaveCount(1);
  await page.getByLabel("Add a private note").fill("Apply the same operation to both sides.");
  await page.getByRole("button", { name: "Save note", exact: true }).click();
  await expect(page.getByLabel("Edit private note")).toHaveValue("Apply the same operation to both sides.");
  await page.getByLabel("Edit private note").fill("Check equality by substitution.");
  await page.getByRole("button", { name: "Update note" }).click();
  await expect(page.getByRole("status")).toHaveText("Note updated.");
  const marks = await (await page.request.get(`/api/platform/library/resources/${resourceId}/highlights`)).json();
  const notes = await (await page.request.get(`/api/platform/library/resources/${resourceId}/annotations`)).json();
  const origin = new URL(page.url()).origin;
  const second = await browser.newContext({ baseURL: origin });
  try {
    const other = await second.newPage(); await signup(other);
    expect(await (await second.request.get(`/api/platform/library/resources/${resourceId}/annotations`)).json()).toEqual([]);
    expect((await second.request.delete(`/api/platform/library/highlights/${marks[0].id}`, { headers: { Origin: origin } })).status()).toBe(404);
    expect((await second.request.put(`/api/platform/library/annotations/${notes[0].id}`, { headers: { Origin: origin }, data: { content: "Not mine" } })).status()).toBe(404);
    expect(await (await second.request.get("/api/platform/learners/me/preferences")).json()).toHaveProperty("textSize", "medium");
  } finally { await second.close(); }
  await page.getByRole("button", { name: "Sign out", exact: true }).click();
  await expect(page).toHaveURL(/\/login$/);
  expect((await page.request.get(`/api/platform/library/resources/${resourceId}/content`)).status()).toBe(401);
  await login(page, email);
  await page.goto(`/reader/${resourceId}`);
  await expect(page.getByTestId("passage-number")).toContainText("Passage 2 of");
  await expect(page.getByLabel("Edit private note")).toHaveValue("Check equality by substitution.");
  await expect(page.getByTestId("reading-text").locator("mark")).toHaveCount(1);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("reader.png"), fullPage: true });
  await page.getByRole("button", { name: "Remove highlight", exact: true }).click();
  await expect(page.getByTestId("reading-text").locator("mark")).toHaveCount(0);
  await page.getByRole("button", { name: "Remove note", exact: true }).click();
  await expect(page.getByLabel("Edit private note")).toHaveCount(0);
  await page.getByRole("button", { name: "Remove bookmark Passage 2", exact: true }).click();
  await expect(page.getByRole("status")).toHaveText("Bookmark removed.");
  await page.goto("/library");
  await page.getByLabel("Search resources").fill("linear equations");
  await page.getByLabel("Resource type").selectOption("BOOK");
  await page.getByRole("button", { name: "Search", exact: true }).click();
  await expect(page.getByRole("status")).toHaveText("1 resource found");
  await page.getByLabel("Search resources").fill(randomUUID());
  await page.getByRole("button", { name: "Search", exact: true }).click();
  await expect(page.getByRole("heading", { name: "No matching resources" })).toBeVisible();
});

test("anonymous reader, unsupported proxy paths and cross-origin writes are denied", async ({ page }) => {
  await page.goto(`/reader/${resourceId}`);
  await expect(page.getByRole("alert").filter({ hasText: "Sign in" })).toBeVisible();
  expect((await page.request.post("/api/auth/login", { headers: { Origin: "https://untrusted.example" }, data: {} })).status()).toBe(403);
  expect((await page.request.put(`/api/platform/library/resources/${resourceId}/reader-state`, { headers: { Origin: "https://untrusted.example" }, data: {} })).status()).toBe(403);
  expect((await page.request.get("/api/platform/auth/users")).status()).toBe(404);
  const response = await page.request.get(`/api/platform/library/resources/${resourceId}/content`);
  expect(response.status()).toBe(401); expect(response.headers()["cache-control"]).toBe("no-store");
});
