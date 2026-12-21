import { expect, test, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";
import { archivePracticeSet, grantEducatorPermissions, publishConcept, seedPracticeSet } from "./coaching-setup";
import { provisionOrganisationCreator } from "./organisation-setup";

const mathematics = "20000000-0000-0000-0000-000000000001";
const headers = { Origin: "http://127.0.0.1:3000" };

// Roadmap 79 / FR-022 (CHG-052): a coaching centre, not a school, runs a holiday programme. Its
// admin builds a programme and cohort in the UI, places an accepted learner and assigns an accepted
// educator for Mathematics. The educator then sees that learner's real progress in Mathematics and
// can assign learning, through the same Organisation facts a school class uses; the learner leaving
// the centre revokes both. Only the practice content is seeded.
test.afterEach(() => { if (seededSet) archivePracticeSet(seededSet); seededSet = ""; });
let seededSet = "";

test("a coaching centre's programme cohort scopes its educator like a school class", async ({ browser }) => {
  const adminPage = await (await browser.newContext()).newPage();
  const learnerPage = await (await browser.newContext()).newPage();
  const educatorPage = await (await browser.newContext()).newPage();
  const conceptName = `Holiday concept ${randomUUID().slice(0, 8)}`;
  const conceptId = await publishConcept(mathematics, conceptName);
  seededSet = seedPracticeSet(conceptId);

  await login(adminPage, await provisionOrganisationCreator());
  await signup(learnerPage, "programme-learner");
  const educatorEmail = await signup(educatorPage, "programme-educator");
  const ids = async (page: Page) => {
    await page.goto("/organisations");
    return { learnerId: (await page.getByTestId("org-learner-id").textContent())?.trim() ?? "",
      userId: (await page.getByTestId("org-user-id").textContent())?.trim() ?? "" };
  };
  const learner = await ids(learnerPage);
  const educator = await ids(educatorPage);
  await grantEducatorPermissions(educator.userId);
  await login(educatorPage, educatorEmail);

  // Real practice evidence on the concept, before and independent of the centre.
  await expect.poll(async () => (await learnerPage.request.get("/api/platform/learning/practice-attempts")).status()).toBe(200);
  const started = await learnerPage.request.post(`/api/platform/learning/practice-sets/${seededSet}/attempts`, { headers, data: {} });
  expect(started.status()).toBe(201);
  const attempt = await started.json();
  expect((await learnerPage.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/responses`,
    { headers, data: { itemId: attempt.items[0].id, answer: "17" } })).status()).toBeLessThan(300);
  expect((await learnerPage.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/complete`,
    { headers, data: {} })).status()).toBe(200);

  const name = `Bright Centre ${randomUUID().slice(0, 6)}`;
  const created = await adminPage.request.post("/api/platform/organisations", { headers,
    data: { name, organisationType: "COACHING_CENTRE" } });
  expect(created.status()).toBe(201);
  const organisationId = (await created.json()).organisationId as string;
  const route = `/api/platform/organisations/${organisationId}`;
  const join = async (page: Page, data: object) => {
    const invited = await adminPage.request.post(`${route}/memberships`, { headers, data });
    expect(invited.status()).toBe(201);
    expect((await page.request.patch(`${route}/memberships/${(await invited.json()).membershipId}`,
      { headers, data: { status: "ACTIVE" } })).status()).toBe(200);
    return (await invited.json()).membershipId as string;
  };
  const learnerMembership = await join(learnerPage, { membershipRole: "LEARNER", learnerId: learner.learnerId });
  await join(educatorPage, { membershipRole: "EDUCATOR", userId: educator.userId });

  // The programme, cohort, placement and assignment are made through the admin UI.
  await adminPage.goto("/organisations");
  const programmes = adminPage.getByRole("region", { name }).getByRole("group", { name: "Programmes", exact: true });
  await programmes.getByLabel("Programme name").fill("Holiday maths");
  await programmes.getByLabel("Starts (optional)").fill("2027-07-01");
  await programmes.getByLabel("Ends (optional)").fill("2027-08-15");
  await programmes.getByRole("button", { name: "Create programme" }).click();
  const holiday = programmes.getByRole("group", { name: "Programme Holiday maths", exact: true });
  await expect(holiday).toContainText("2027-07-01 to 2027-08-15");
  await holiday.getByLabel("Cohort name").fill("Group A");
  await holiday.getByRole("button", { name: "Add cohort" }).click();
  const groupA = holiday.getByRole("group", { name: "Cohort Group A", exact: true });
  await groupA.getByLabel("Learner").selectOption(learner.learnerId);
  await groupA.getByRole("button", { name: "Place learner" }).click();
  await expect(groupA).toContainText(learner.learnerId);
  await groupA.getByLabel("Educator").selectOption(educator.userId);
  await groupA.getByLabel("Subject").selectOption(mathematics);
  await groupA.getByRole("button", { name: "Assign educator" }).click();
  await expect(groupA).toContainText(`Mathematics Foundations · ${educator.userId}`);

  // The educator sees the learner's progress in Mathematics only through the cohort.
  const progress = `/api/platform/progress/learners/${learner.learnerId}/concepts`;
  await expect.poll(async () => {
    const response = await educatorPage.request.get(progress);
    return response.status() === 200 ? JSON.stringify(await response.json()).includes(conceptId) : false;
  }, { timeout: 60000 }).toBe(true);
  await educatorPage.goto("/organisations");
  const teaching = educatorPage.getByRole("region", { name }).getByRole("group", { name: "Teaching Group A", exact: true });
  await expect(teaching).toContainText("You teach Mathematics Foundations here.");
  await teaching.getByRole("button", { name: "View progress" }).click();
  await expect(teaching.getByRole("list", { name: "Learner progress" })).toContainText(conceptName);
  // ...and can assign learning in that subject, once Learning's own projection has caught up.
  const work = { activityType: "PRACTICE", conceptId, learnerId: learner.learnerId, organisationId };
  await expect.poll(async () => (await educatorPage.request.post("/api/platform/learning/activities",
    { headers, data: work })).status(), { timeout: 60000 }).toBe(201);
  expect(await educatorPage.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);

  // Leaving the centre ends the cohort place, and with it the educator's view and assigning.
  expect((await learnerPage.request.post(`${route}/memberships/${learnerMembership}/end`, { headers, data: {} })).status()).toBe(200);
  await expect.poll(async () => (await educatorPage.request.get(progress)).status(), { timeout: 60000 }).toBe(404);
  await expect.poll(async () => (await educatorPage.request.post("/api/platform/learning/activities",
    { headers, data: work })).status(), { timeout: 60000 }).toBe(404);
});

test("programme proxy routes are exact and still require authentication and origin", async ({ request }) => {
  const id = "00000000-0000-4000-8000-000000000000";
  expect((await request.get(`/api/platform/organisations/${id}/programmes`)).status()).toBe(401);
  expect((await request.post(`/api/platform/organisations/${id}/cohort-enrolments`, {
    headers: { Origin: "https://untrusted.example.test" }, data: {} })).status()).toBe(403);
  expect((await request.delete(`/api/platform/organisations/${id}/cohorts`)).status()).toBe(404);
  expect((await request.get(`/api/platform/organisations/${id}/programmes/${id}`)).status()).toBe(404);
});
