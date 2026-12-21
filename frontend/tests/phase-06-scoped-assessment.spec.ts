import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, password, signup } from "./auth-journey";
import { call, containerBaseUrl, loginWithOtp, provisionAuthor } from "./assessment-setup";
import { grantEducatorPermissions } from "./coaching-setup";
import { provisionOrganisationCreator } from "./organisation-setup";

const mathematics = "20000000-0000-0000-0000-000000000001";
const headers = { Origin: "http://127.0.0.1:3000" };

// Roadmap 81 "Create Assessment" / ADR 0007 (CHG-053): a teacher who also holds ASSESSMENT:CREATE
// authors an ORGANISATION_SCOPED quiz for the school they teach in. Only a learner in a class that
// teacher teaches sees and can attempt it; an independent learner sees only OPEN assessments and is
// refused. Authoring stays Gateway-only (no authoring UI or proxy route exists), as before.
test("a teacher's organisation-scoped quiz reaches only the learners that teacher teaches", async ({ browser }) => {
  const adminPage = await (await browser.newContext()).newPage();
  const learnerPage = await (await browser.newContext()).newPage();
  const outsiderPage = await (await browser.newContext()).newPage();
  const gateway = containerBaseUrl("education-platform-gateway", 8080);

  await login(adminPage, await provisionOrganisationCreator());
  await signup(learnerPage, "scoped-quiz-learner");
  await signup(outsiderPage, "scoped-quiz-outsider");
  await learnerPage.goto("/organisations");
  const learnerId = (await learnerPage.getByTestId("org-learner-id").textContent())?.trim() ?? "";
  const author = await provisionAuthor();
  await grantEducatorPermissions(author.userId);
  const token = await loginWithOtp(gateway, author.email, password);

  // School, membership, class, enrolment and the author's teaching assignment.
  const created = await adminPage.request.post("/api/platform/organisations", { headers,
    data: { name: `Quiz School ${randomUUID().slice(0, 6)}`, organisationType: "SCHOOL" } });
  const organisationId = (await created.json()).organisationId as string;
  const route = `/api/platform/organisations/${organisationId}`;
  const learnerInvite = await (await adminPage.request.post(`${route}/memberships`, { headers,
    data: { membershipRole: "LEARNER", learnerId } })).json();
  expect((await learnerPage.request.patch(`${route}/memberships/${learnerInvite.membershipId}`,
    { headers, data: { status: "ACTIVE" } })).status()).toBe(200);
  const teacherInvite = await (await adminPage.request.post(`${route}/memberships`, { headers,
    data: { membershipRole: "EDUCATOR", userId: author.userId } })).json();
  await call(gateway, `/api/v1/organisations/${organisationId}/memberships/${teacherInvite.membershipId}`,
    { method: "PATCH", token, body: { status: "ACTIVE" } });
  expect((await adminPage.request.post(`${route}/subject-offerings`, { headers, data: { subjectId: mathematics } })).status()).toBe(201);
  const classId = (await (await adminPage.request.post(`${route}/classes`, { headers,
    data: { name: "Senior 2" } })).json()).classId as string;
  expect((await adminPage.request.post(`${route}/enrolments`, { headers, data: { classId, learnerId } })).status()).toBe(201);
  expect((await adminPage.request.post(`${route}/educator-assignments`, { headers,
    data: { classId, educatorUserId: author.userId, subjectId: mathematics } })).status()).toBe(201);

  // The author creates the scoped quiz once Learning's projection knows they teach there.
  const title = `Senior 2 quiz ${randomUUID().slice(0, 6)}`;
  const question = await call<{ id: string }>(gateway, "/api/v1/assessments/questions", { token,
    body: { questionType: "NUMERIC", conceptId: "30000000-0000-0000-0000-000000000002",
      prompt: "What is 6 + 7?", expectedAnswer: "13", explanation: "Add them." } });
  let assessmentId = "";
  await expect.poll(async () => {
    try {
      assessmentId = (await call<{ id: string }>(gateway, "/api/v1/assessments", { token, body: { title,
        assessmentType: "QUIZ", accessPolicy: "ORGANISATION_SCOPED", organisationId } })).id;
      return true;
    } catch { return false; }
  }, { timeout: 60000, intervals: [2000] }).toBe(true);
  await call(gateway, `/api/v1/assessments/${assessmentId}/items`, { token, body: { questionId: question.id } });
  await call(gateway, `/api/v1/assessments/${assessmentId}/publish`, { token, body: {} });

  // The taught learner sees it in the ordinary assessments page and can start it.
  // Wait for each load of the list itself; counting cards before it arrives would always see 0.
  await expect.poll(async () => {
    const loaded = learnerPage.waitForResponse(response => response.url().includes("/api/platform/assessments/published"));
    await learnerPage.goto("/assessments");
    return ((await (await loaded).json()) as { id: string }[]).some(item => item.id === assessmentId);
  }, { timeout: 60000, intervals: [2000] }).toBe(true);
  const card = learnerPage.locator("article", { hasText: title });
  await card.getByRole("button", { name: "Start assessment", exact: true }).click();
  await expect(learnerPage.getByRole("region", { name: "Question 1", exact: true })).toContainText("What is 6 + 7?");

  // An independent learner neither sees nor can start it.
  const listed = outsiderPage.waitForResponse(response => response.url().includes("/api/platform/assessments/published"));
  await outsiderPage.goto("/assessments");
  const visible = (await (await listed).json()) as { id: string }[];
  expect(visible.map(item => item.id)).not.toContain(assessmentId);
  await expect(outsiderPage.locator("article", { hasText: title })).toHaveCount(0);
  expect((await outsiderPage.request.post(`/api/platform/assessments/${assessmentId}/attempts`,
    { headers, data: {} })).status()).toBe(404);
  expect(await learnerPage.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});
