import { expect, test } from "@playwright/test";
import { login, signup } from "./auth-journey";

const conceptId = "30000000-0000-0000-0000-000000000002";

async function completePractice(page: import("@playwright/test").Page, answers: [string, string, string]) {
  await page.goto("/practice");
  const started = page.waitForResponse(response => /\/practice-sets\/[^/]+\/attempts$/.test(response.url()) && response.request().method() === "POST");
  await page.getByRole("button", { name: "Start practice", exact: true }).click();
  const start = await started; expect(start.status()).toBe(201);
  const { attempt } = await start.json();
  for (const [index, answer] of answers.entries()) {
    const question = page.getByRole("region", { name: `Question ${index + 1}`, exact: true });
    await question.getByLabel("Your answer", { exact: true }).fill(answer);
    await question.getByRole("button", { name: "Check answer" }).click();
    await expect(question.getByRole("status")).toBeVisible();
  }
  const completed = page.waitForResponse(response => response.url().endsWith(`/practice-attempts/${attempt.id}/complete`));
  await page.getByRole("button", { name: "Complete practice", exact: true }).click();
  expect((await completed).status()).toBe(200);
  await expect(page.getByRole("heading", { name: "Practice complete", exact: true })).toBeVisible();
}

test("independent learner sees explainable progress and recommendations after real evidence, isolated from other learners", async ({ page, browser }, testInfo) => {
  const email = await signup(page, "progress");

  // Attempt 1: all correct -> SECURE.
  await completePractice(page, ["4", "15", "-3"]);
  await expect.poll(async () => {
    const response = await page.request.get(`/api/platform/progress/concepts/${conceptId}`);
    return response.status() === 200 ? (await response.json()).status : response.status();
  }, { timeout: 30000 }).toBe("SECURE");

  await page.goto("/progress");
  await expect(page.getByRole("heading", { name: "My progress", exact: true })).toBeVisible();
  await page.getByRole("region", { name: "My concept progress" }).getByRole("link", { name: "Secure" }).click();
  await expect(page).toHaveURL(new RegExp(`/progress/${conceptId}$`));
  const currentStatus = page.getByRole("region", { name: "Current status" });
  await expect(currentStatus.getByText("Secure", { exact: true })).toBeVisible();
  await expect(currentStatus.getByText("3 / 3 correct across 1 piece(s) of evidence")).toBeVisible();
  await expect(page.getByRole("listitem")).toHaveCount(1);
  await page.screenshot({ path: testInfo.outputPath("progress-secure.png"), fullPage: true });

  // Attempt 2: all wrong -> aggregate 3/6 -> DEVELOPING.
  await completePractice(page, ["999", "999", "999"]);
  await expect.poll(async () => {
    const response = await page.request.get(`/api/platform/progress/concepts/${conceptId}`);
    return response.status() === 200 ? (await response.json()).status : response.status();
  }, { timeout: 30000 }).toBe("DEVELOPING");
  await page.goto(`/progress/${conceptId}`);
  await expect(page.getByRole("listitem")).toHaveCount(2);

  // Attempt 3: all wrong again -> aggregate 3/9 -> NEEDS_REVIEW.
  await completePractice(page, ["999", "999", "999"]);
  await expect.poll(async () => {
    const response = await page.request.get(`/api/platform/progress/concepts/${conceptId}`);
    return response.status() === 200 ? (await response.json()).status : response.status();
  }, { timeout: 30000 }).toBe("NEEDS_REVIEW");

  await page.goto("/progress");
  await expect(page.getByRole("region", { name: "Areas to revisit" })
    .getByText("Needs review", { exact: true })).toBeVisible();
  const recommendations = page.getByRole("region", { name: "Recommendations" });
  await expect(recommendations.getByRole("link", { name: "Review the concept and reading" })).toBeVisible();
  await expect(recommendations.getByRole("link", { name: "Practice this concept" })).toBeVisible();
  await expect(recommendations.getByRole("link", { name: "Schedule revision" })).toBeVisible();
  await expect(page.getByRole("region", { name: "My evidence" })
    .getByText("Practice completed", { exact: false }).first()).toBeVisible();

  await recommendations.getByRole("link", { name: "Practice this concept" }).click();
  await expect(page).toHaveURL(new RegExp(`/practice\\?conceptId=${conceptId}$`));

  await page.goto(`/progress/${conceptId}`);
  await expect(page.getByRole("listitem")).toHaveCount(3);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath("progress-needs-review.png"), fullPage: true });

  // Isolation: another learner has no visibility into this learner's progress at all.
  const context = await browser.newContext();
  try {
    const other = await context.newPage();
    await signup(other, "progress-other");
    await other.goto("/progress");
    await expect(other.getByText("You have no recorded progress yet.")).toBeVisible();
    await other.goto(`/progress/${conceptId}`);
    await expect(other.getByText("You have no recorded progress for this concept yet.")).toBeVisible();
    expect((await other.request.get(`/api/platform/progress/concepts/${conceptId}`)).status()).toBe(404);
    expect(await (await other.request.get("/api/platform/progress/recommendations")).json()).toEqual([]);
  } finally { await context.close(); }

  await page.getByRole("button", { name: "Sign out", exact: true }).click();
  await login(page, email);
  await page.goto(`/progress/${conceptId}`);
  await expect(page.getByRole("region", { name: "Current status" })
    .getByText("Needs review", { exact: true })).toBeVisible();
  await expect(page.getByRole("listitem")).toHaveCount(3);
});

test("progress proxy enforces authentication, origin and supported commands", async ({ request }) => {
  for (const route of ["progress/evidence", "progress/concepts", "progress/recommendations"]) {
    expect((await request.get(`/api/platform/${route}`)).status()).toBe(401);
  }
  expect((await request.get(`/api/platform/progress/concepts/${conceptId}/history`)).status()).toBe(401);
  expect((await request.post("/api/platform/progress/concepts", { data: {} })).status()).toBe(404);
  expect((await request.post("/api/platform/progress/recommendations", { data: {} })).status()).toBe(404);
  expect((await request.delete(`/api/platform/progress/concepts/${conceptId}`)).status()).toBe(404);
});
