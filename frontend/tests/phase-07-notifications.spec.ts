import { expect, test, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";
import { provisionPublishedAssessment } from "./assessment-setup";
import { provisionTutor } from "./coaching-setup";

const mathematics = "20000000-0000-0000-0000-000000000001";
const seededConcept = "30000000-0000-0000-0000-000000000002";
const headers = { Origin: "http://127.0.0.1:3000" };

type Notification = { id: string; type: string; title: string; body: string; link?: string; status: string };
const mine = async (page: Page) =>
  (await (await page.request.get("/api/platform/notifications?limit=50")).json()) as Notification[];

async function attempt(page: Page, assessmentId: string) {
  const started = await page.request.post(`/api/platform/assessments/${assessmentId}/attempts`, { headers, data: {} });
  expect(started.status()).toBe(201);
  const attemptBody = await started.json();
  expect((await page.request.post(`/api/platform/assessments/attempts/${attemptBody.attempt.id}/responses`,
    { headers, data: { questionId: attemptBody.items[0].questionId, answer: "17" } })).status()).toBe(204);
  expect((await page.request.post(`/api/platform/assessments/attempts/${attemptBody.attempt.id}/submit`,
    { headers, data: {} })).status()).toBe(200);
  return attemptBody.attempt.id as string;
}

// Roadmap 86-88, FR-139/140/141 (CHG-054): in-app notifications built from Learning's real facts.
// A tutor's assignment and a published result reach only the learner, can be marked read, and a
// kind the learner switches off stops arriving. Nobody else can see or change them.
test("assigned learning and results notify the learner in-app, privately and by their choice", async ({ browser }) => {
  const learnerPage = await (await browser.newContext()).newPage();
  const tutorPage = await (await browser.newContext()).newPage();
  const strangerPage = await (await browser.newContext()).newPage();
  await signup(learnerPage, "notified-learner");
  await signup(strangerPage, "notified-stranger");
  await login(tutorPage, await provisionTutor());
  await learnerPage.goto("/coaching");
  const learnerId = (await learnerPage.getByTestId("learner-id").textContent())?.trim() ?? "";

  // A Mathematics tutor the learner accepted assigns practice (the real Learning fact).
  const proposed = await tutorPage.request.post("/api/platform/organisations/coach-relationships",
    { headers, data: { learnerId, subjectId: mathematics } });
  const relationshipId = (await proposed.json()).relationshipId as string;
  expect((await learnerPage.request.patch(`/api/platform/organisations/coach-relationships/${relationshipId}`,
    { headers, data: { status: "ACTIVE" } })).status()).toBe(200);
  await expect.poll(async () => (await tutorPage.request.post("/api/platform/learning/activities", { headers,
    data: { activityType: "PRACTICE", conceptId: seededConcept, learnerId, coachRelationshipId: relationshipId } })).status(),
  { timeout: 60000, intervals: [2000] }).toBe(201);

  await expect.poll(async () => (await mine(learnerPage)).some(item => item.type === "LEARNING_ASSIGNED"),
    { timeout: 60000 }).toBe(true);
  await learnerPage.goto("/notifications");
  const assigned = learnerPage.getByRole("article", { name: "New learning assigned" });
  await expect(assigned).toContainText("Your tutor assigned you practice. Find it in My activities.");
  await expect(assigned).toContainText("New");
  await assigned.getByRole("button", { name: "Mark as read" }).click();
  await expect(learnerPage.getByRole("status")).toContainText("Marked as read");
  await expect(assigned.getByRole("button", { name: "Mark as read" })).toHaveCount(0);

  // A published result arrives with the learner's own score and a link to it.
  const first = await provisionPublishedAssessment(`Notify quiz ${randomUUID().slice(0, 6)}`, "17");
  const attemptId = await attempt(learnerPage, first.assessmentId);
  await expect.poll(async () => (await mine(learnerPage)).some(item => item.type === "RESULT_PUBLISHED"),
    { timeout: 60000 }).toBe(true);
  const result = (await mine(learnerPage)).find(item => item.type === "RESULT_PUBLISHED")!;
  expect(result).toMatchObject({ title: "Your result is ready", body: "You scored 1 out of 1.",
    link: `/assessments/${attemptId}`, status: "UNREAD" });

  // Nobody else sees them or can change them.
  expect(await mine(strangerPage)).toEqual([]);
  expect((await strangerPage.request.patch(`/api/platform/notifications/${result.id}`,
    { headers, data: { status: "READ" } })).status()).toBe(404);

  // The learner switches results off in the UI; the next result creates nothing.
  await learnerPage.reload();
  const settings = learnerPage.getByRole("region", { name: "Notification settings" });
  // The checkbox shows the saved setting, so it changes once the server confirms, not on the click.
  await settings.getByLabel("Assessment results").click();
  await expect(learnerPage.getByRole("status")).toContainText("Settings saved");
  await expect(settings.getByLabel("Assessment results")).not.toBeChecked();
  const second = await provisionPublishedAssessment(`Quiet quiz ${randomUUID().slice(0, 6)}`, "17");
  await attempt(learnerPage, second.assessmentId);
  // Give the consumer time to see the fact, then confirm no second result notification exists.
  await learnerPage.waitForTimeout(8000);
  expect((await mine(learnerPage)).filter(item => item.type === "RESULT_PUBLISHED")).toHaveLength(1);
  expect(await learnerPage.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("notification proxy routes are exact and still require authentication and origin", async ({ request }) => {
  const id = "00000000-0000-4000-8000-000000000000";
  expect((await request.get("/api/platform/notifications")).status()).toBe(401);
  expect((await request.patch(`/api/platform/notifications/${id}`, {
    headers: { Origin: "https://untrusted.example.test" }, data: {} })).status()).toBe(403);
  expect((await request.delete(`/api/platform/notifications/${id}`)).status()).toBe(404);
  expect((await request.post("/api/platform/notifications", { data: {} })).status()).toBe(404);
});
