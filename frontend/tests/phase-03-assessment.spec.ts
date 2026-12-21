import { expect, test } from "@playwright/test";
import { signup } from "./auth-journey";
import { provisionPublishedAssessment } from "./assessment-setup";
import { receiveLearningEvents } from "./learning-events";

test("independent learner with no organisation or educator relationship attempts an OPEN published assessment", async ({ page, browser }, testInfo) => {
  const title = `Arithmetic quiz ${Date.now()}`;
  const seededConcept = "30000000-0000-0000-0000-000000000002";
  const { assessmentId } = await provisionPublishedAssessment(title, "17", seededConcept);
  await signup(page, "assessment-learner");
  await page.goto("/assessments");
  const card = page.locator("article", { hasText: title });
  await expect(card).toBeVisible();
  const started = page.waitForResponse(response => /\/assessments\/[^/]+\/attempts$/.test(response.url())
    && response.request().method() === "POST");
  await card.getByRole("button", { name: "Start assessment", exact: true }).click();
  const start = await started; expect(start.status()).toBe(201);
  const attempt = await start.json();
  const id = attempt.attempt.id;
  expect(attempt.attempt.assessmentId).toBe(assessmentId);
  const sink = receiveLearningEvents(id, ["SubmissionStarted", "SubmissionCompleted", "AssessmentMarked", "ResultPublished"]);
  try {
    const question = page.getByRole("region", { name: "Question 1", exact: true });
    await expect(question.getByText("What is 8 + 9?")).toBeVisible();
    await question.getByLabel("Your answer", { exact: true }).fill("17");
    const saved = page.waitForResponse(response => response.url().endsWith(`/attempts/${id}/responses`));
    await question.getByRole("button", { name: "Save answer", exact: true }).click();
    const save = await saved; expect(save.status()).toBe(204);
    await expect(page.getByText("Answer saved.", { exact: true })).toBeVisible();
    const submitted = page.waitForResponse(response => response.url().endsWith(`/attempts/${id}/submit`));
    await page.getByRole("button", { name: "Submit assessment", exact: true }).click();
    const submission = await submitted; expect(submission.status()).toBe(200);
    await expect(page.getByRole("heading", { name: "Result", exact: true })).toBeVisible();
    await expect(page.getByText("Score: 1 / 1", { exact: true })).toBeVisible();
    await expect(question.getByRole("status")).toHaveText("Correct");
    const events = await sink.events;
    expect(events.map(event => event.eventType)).toEqual(
      ["SubmissionStarted", "SubmissionCompleted", "AssessmentMarked", "ResultPublished"]);
    expect(events[2]).toMatchObject({ eventVersion: 1, producer: "learning-service", aggregateId: id,
      aggregateType: "AssessmentAttempt", payload: { score: 1, maximumScore: 1,
        // CHG-049 (RISK-023): the same mark broken down by the question concept.
        conceptResults: [{ conceptId: seededConcept, score: 1, maximumScore: 1 }] } });
    for (const event of events) {
      expect(event.payload).not.toHaveProperty("expectedAnswer");
      expect(event.payload).not.toHaveProperty("explanation");
      expect(JSON.stringify(event.payload)).not.toContain("8 + 9");
    }
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
    await page.screenshot({ path: testInfo.outputPath("assessment-result.png"), fullPage: true });
  } finally { sink.cancel(); }

  // RISK-023 closed: the official mark now reaches Learner Progress as evidence for that concept.
  await expect.poll(async () => (await page.request.get(`/api/platform/progress/concepts/${seededConcept}`)).status(),
    { timeout: 60000 }).toBe(200);
  const conceptProgress = await (await page.request.get(`/api/platform/progress/concepts/${seededConcept}`)).json();
  expect(JSON.stringify(conceptProgress)).toContain(seededConcept);

  // One attempt per learner per assessment (CHG-022's recorded minimum-safe default): the
  // catalogue now offers review, not a second attempt, and the backend rejects restarting.
  await page.goto("/assessments");
  await expect(page.locator("article", { hasText: title }).getByRole("link", { name: "View my result" })).toBeVisible();
  const headers = { Origin: new URL(page.url()).origin };
  expect((await page.request.post(`/api/platform/assessments/${assessmentId}/attempts`, { headers, data: {} })).status())
    .toBe(409);

  // Cross-learner denial: a second independent learner cannot read this attempt or answer keys.
  const context = await browser.newContext();
  try {
    const other = await context.newPage();
    await signup(other, "assessment-learner-other");
    expect((await other.request.get(`/api/platform/assessments/attempts/${id}`)).status()).toBe(404);
    const otherHeaders = { Origin: new URL(other.url()).origin };
    expect((await other.request.post(`/api/platform/assessments/attempts/${id}/responses`,
      { headers: otherHeaders, data: { questionId: attempt.items[0].questionId, answer: "17" } })).status()).toBe(404);
  } finally { await context.close(); }
});

test("an interrupted assessment answer can be retried without losing the learner's input", async ({ page }) => {
  const title = `Interrupted quiz ${Date.now()}`;
  const { assessmentId } = await provisionPublishedAssessment(title, "17",
    "30000000-0000-0000-0000-000000000002");
  await signup(page, "assessment-retry");
  await page.goto("/assessments");
  const card = page.locator("article", { hasText: title });
  await expect(card).toBeVisible();
  const started = page.waitForResponse(response => /\/assessments\/[^/]+\/attempts$/.test(response.url())
    && response.request().method() === "POST");
  await card.getByRole("button", { name: "Start assessment", exact: true }).click();
  const start = await started;
  expect(start.status()).toBe(201);
  const attempt = await start.json();
  const id: string = attempt.attempt.id;
  expect(attempt.attempt.assessmentId).toBe(assessmentId);

  const question = page.getByRole("region", { name: "Question 1", exact: true });
  await expect(question.getByText("What is 8 + 9?")).toBeVisible();
  await question.getByLabel("Your answer", { exact: true }).fill("17");
  let interrupted = 0;
  const saveRoute = `**/api/platform/assessments/attempts/${id}/responses`;
  await page.route(saveRoute, route => {
    interrupted++;
    return route.abort("internetdisconnected");
  });
  await question.getByRole("button", { name: "Save answer", exact: true }).click();
  await expect(page.locator(".notice[role='alert']")).toBeVisible();
  await expect(question.getByLabel("Your answer", { exact: true })).toHaveValue("17");
  await expect(page.getByRole("button", { name: "Submit assessment", exact: true })).toBeDisabled();
  expect(interrupted).toBe(1);
  const unsaved = await page.request.get(`/api/platform/assessments/attempts/${id}`);
  expect(unsaved.status()).toBe(200);
  expect((await unsaved.json()).items[0].answer).toBeNull();

  await page.unroute(saveRoute);
  const saved = page.waitForResponse(response => response.url().endsWith(`/attempts/${id}/responses`));
  await question.getByRole("button", { name: "Save answer", exact: true }).click();
  expect((await saved).status()).toBe(204);
  await expect(page.getByText("Answer saved.", { exact: true })).toBeVisible();
  await page.reload();
  await expect(question.getByLabel("Your answer", { exact: true })).toHaveValue("17");
  await page.getByRole("button", { name: "Submit assessment", exact: true }).click();
  await expect(page.getByText("Score: 1 / 1", { exact: true })).toBeVisible();
});

test("assessment proxy exposes only the learner attempt surface, never authoring routes", async ({ request }) => {
  for (const route of ["assessments/published", "assessments/attempts"]) {
    expect((await request.get(`/api/platform/${route}`)).status()).toBe(401);
  }
  // Authoring routes (question/question-bank/assessment creation, item assembly, publish) must
  // never be reachable through this public-facing proxy — no authoring UI exists for them.
  for (const route of ["assessments", "assessments/questions", "assessments/question-banks"]) {
    expect((await request.post(`/api/platform/${route}`, { data: {} })).status()).toBe(404);
  }
  expect((await request.delete("/api/platform/assessments/attempts/00000000-0000-0000-0000-000000000000")).status()).toBe(404);
});
