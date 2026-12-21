import { expect, test, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";
import { archivePracticeSet, grantEducatorPermissions, publishConcept, seedPracticeSet } from "./coaching-setup";
import { provisionOrganisationCreator } from "./organisation-setup";

const mathematics = "20000000-0000-0000-0000-000000000001";
const headers = { Origin: process.env.PLAYWRIGHT_BASE_URL ?? "http://127.0.0.1:3000" };

// SR-ORG-004 + roadmap section 81 on the real stack: an administrator builds a class, enrols an
// accepted learner and assigns an accepted teacher to one subject. The teacher then sees that
// learner's progress only in the subject taught to the learner's class, a teacher of another class
// sees nothing, and the learner leaving the school revokes it. Every grant reaches Learner Progress
// only through organisation-service's real Kafka facts. Only the practice content is seeded.
test.afterEach(() => { if (seededSet) archivePracticeSet(seededSet); seededSet = ""; });
let seededSet = "";

async function joinByAccepting(page: Page, schoolName: string) {
  await page.goto("/organisations");
  const invited = page.getByRole("region", { name: schoolName });
  await invited.getByRole("button", { name: "Accept" }).click();
  await expect(page.getByRole("status")).toContainText("You have joined");
}

test("a teacher sees only the subject they teach to the learner's class, and loses it when the learner leaves", async ({ browser }) => {
  // Several people sign in here, each waiting for a real sign-in code, so it needs longer.
  test.setTimeout(360000);
  const adminPage = await (await browser.newContext()).newPage();
  const learnerPage = await (await browser.newContext()).newPage();
  const teacherPage = await (await browser.newContext()).newPage();
  const otherTeacherPage = await (await browser.newContext()).newPage();

  const conceptName = `School concept ${randomUUID().slice(0, 8)}`;
  const conceptId = await publishConcept(mathematics, conceptName);
  const practiceSetId = seedPracticeSet(conceptId);
  seededSet = practiceSetId;

  await login(adminPage, await provisionOrganisationCreator());
  await signup(learnerPage, "school-learner");
  const teacherEmail = await signup(teacherPage, "school-teacher");
  const otherTeacherEmail = await signup(otherTeacherPage, "school-other-teacher");
  const ids = async (page: Page) => {
    await page.goto("/organisations");
    return { learnerId: (await page.getByTestId("org-learner-id").textContent())?.trim() ?? "",
      userId: (await page.getByTestId("org-user-id").textContent())?.trim() ?? "" };
  };
  const learner = await ids(learnerPage);
  const teacher = await ids(teacherPage);
  const otherTeacher = await ids(otherTeacherPage);
  // Both teachers hold the documented educator permissions; the relationship still decides scope.
  for (const [page, email, user] of [[teacherPage, teacherEmail, teacher], [otherTeacherPage, otherTeacherEmail, otherTeacher]] as const) {
    await grantEducatorPermissions(user.userId);
    await login(page, email);
  }

  // The learner's real practice on the concept produces PracticeCompleted evidence.
  await expect.poll(async () => (await learnerPage.request.get("/api/platform/learning/practice-attempts")).status()).toBe(200);
  const started = await learnerPage.request.post(`/api/platform/learning/practice-sets/${practiceSetId}/attempts`, { headers, data: {} });
  expect(started.status()).toBe(201);
  const attempt = await started.json();
  expect((await learnerPage.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/responses`,
    { headers, data: { itemId: attempt.items[0].id, answer: "17" } })).status()).toBeLessThan(300);
  expect((await learnerPage.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/complete`,
    { headers, data: {} })).status()).toBe(200);

  // The administrator founds the school and invites all three; each joins only by accepting.
  const name = `Lake School ${randomUUID().slice(0, 6)}`;
  await adminPage.goto("/organisations");
  const create = adminPage.getByRole("region", { name: "Create an organisation" });
  await create.getByLabel("Name").fill(name);
  const created = adminPage.waitForResponse(response => response.url().endsWith("/api/platform/organisations")
    && response.request().method() === "POST");
  await create.getByRole("button", { name: "Create" }).click();
  const organisationId = (await (await created).json()).organisationId as string;
  const school = adminPage.getByRole("region", { name });
  const invite = async (role: string, id: string) => {
    await school.getByLabel("Invite as").selectOption(role);
    await school.getByLabel(role === "LEARNER" ? "Learner ID" : "User ID", { exact: true }).fill(id);
    await school.getByRole("button", { name: "Send invitation" }).click();
    await expect(adminPage.getByRole("status").filter({ hasText: "only takes effect when the person accepts" })).toBeVisible();
  };
  await invite("LEARNER", learner.learnerId);
  await invite("EDUCATOR", teacher.userId);
  await invite("EDUCATOR", otherTeacher.userId);
  for (const page of [learnerPage, teacherPage, otherTeacherPage]) await joinByAccepting(page, name);

  // The offering, classes, enrolment and the Mathematics assignment are made through the admin UI.
  await adminPage.reload();
  // A teacher can only be assigned a subject the school offers (FR-021, CHG-048).
  const offered = adminPage.getByRole("region", { name }).getByRole("group", { name: "Subjects offered" });
  await offered.getByLabel("Subject").selectOption(mathematics);
  await offered.getByRole("button", { name: "Offer subject" }).click();
  await expect(offered).toContainText("Mathematics Foundations · every year");
  const classes = adminPage.getByRole("region", { name }).getByRole("group", { name: "Classes", exact: true });
  for (const className of ["Senior 1", "Senior 2"]) {
    await classes.getByLabel("Class name").fill(className);
    await classes.getByRole("button", { name: "Create class" }).click();
    await expect(classes.getByRole("group", { name: `Class ${className}`, exact: true })).toBeVisible();
  }
  const senior1 = classes.getByRole("group", { name: "Class Senior 1", exact: true });
  await senior1.getByLabel("Learner").selectOption(learner.learnerId);
  await senior1.getByRole("button", { name: "Enrol" }).click();
  await expect(senior1).toContainText(learner.learnerId);

  const route = `/api/platform/organisations/${organisationId}`;
  const senior2Id = ((await (await adminPage.request.get(`${route}/classes`)).json()) as { classId: string; name: string }[])
    .find(item => item.name === "Senior 2")!.classId;
  // The other teacher teaches Mathematics, but to a class the learner is not in.
  expect((await adminPage.request.post(`${route}/educator-assignments`, { headers,
    data: { classId: senior2Id, educatorUserId: otherTeacher.userId, subjectId: mathematics } })).status()).toBe(201);

  const progress = `/api/platform/progress/learners/${learner.learnerId}/concepts`;
  const seen = async (page: Page) => {
    const response = await page.request.get(progress);
    return response.status() === 200 ? ((await response.json()) as { conceptId: string }[]).map(item => item.conceptId) : [];
  };
  // Before any assignment covering the learner's class: indistinguishable from an unknown learner.
  expect((await teacherPage.request.get(progress)).status()).toBe(404);

  await senior1.getByLabel("Teacher").selectOption(teacher.userId);
  await senior1.getByLabel("Subject").selectOption(mathematics);
  await senior1.getByRole("button", { name: "Assign teacher" }).click();
  await expect(adminPage.getByRole("status").filter({ hasText: "Teacher assigned" })).toBeVisible();
  await expect.poll(async () => (await seen(teacherPage)).includes(conceptId), { timeout: 60000 }).toBe(true);
  expect((await otherTeacherPage.request.get(progress)).status()).toBe(404);

  // The teacher's own view lists only the class they teach, with the learner's progress by name.
  await teacherPage.goto("/organisations");
  const teaching = teacherPage.getByRole("region", { name }).getByRole("group", { name: "Teaching Senior 1", exact: true });
  await expect(teaching).toContainText("Mathematics Foundations");
  await expect(teacherPage.getByRole("group", { name: "Teaching Senior 2", exact: true })).toHaveCount(0);
  await teaching.getByRole("button", { name: "View progress" }).click();
  await expect(teaching.getByRole("list", { name: "Learner progress" })).toContainText(conceptName);
  // SR-LNG-004: the teacher assigns practice on the concept; the learner owns the new activity.
  const assign = teaching.getByRole("group", { name: "Assign learning" });
  await assign.getByLabel("Concept").selectOption(conceptId);
  // Learning builds its own scope projection from the same facts and may still be catching up.
  await expect.poll(async () => {
    const response = teacherPage.waitForResponse(r => r.url().endsWith("/api/platform/learning/activities") && r.request().method() === "POST");
    await assign.getByRole("button", { name: "Assign" }).click();
    return (await response).status();
  }, { timeout: 60000, intervals: [2000] }).toBe(201);
  await expect(assign.getByRole("status")).toContainText("Assigned");
  await expect(assign.getByRole("list", { name: "Assigned learning" })).toContainText(`Practice: ${conceptName}`);
  // The other teacher holds the same permission but no relationship to this learner's class.
  expect((await otherTeacherPage.request.post("/api/platform/learning/activities", { headers,
    data: { activityType: "PRACTICE", conceptId, learnerId: learner.learnerId, organisationId } })).status()).toBe(404);
  await learnerPage.goto("/learn");
  const assigned = learnerPage.getByRole("article", { name: "Practice activity" });
  await expect(assigned).toContainText("Assigned by your school");
  await assigned.getByRole("button", { name: "Start activity" }).click();
  await expect(assigned).toContainText("In progress");
  expect(await teacherPage.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  // A teacher cannot administer the school.
  expect((await teacherPage.request.post(`${route}/classes`, { headers, data: { name: "Rogue" } })).status()).toBe(403);

  // The learner leaves the school: their enrolment ends and the teacher's access goes with it.
  await learnerPage.goto("/organisations");
  await learnerPage.getByRole("region", { name }).getByRole("button", { name: "Leave" }).click();
  await expect(learnerPage.getByRole("status")).toContainText("You have left");
  await expect.poll(async () => (await teacherPage.request.get(progress)).status(), { timeout: 60000 }).toBe(404);
  // Personal learning is untouched: the learner still sees their own progress.
  expect((await learnerPage.request.get("/api/platform/progress/concepts")).status()).toBe(200);
});

test("school proxy routes are exact and still require authentication and origin", async ({ request }) => {
  const id = "00000000-0000-4000-8000-000000000000";
  expect((await request.get(`/api/platform/organisations/${id}/classes`)).status()).toBe(401);
  expect((await request.post(`/api/platform/organisations/${id}/enrolments`, {
    headers: { Origin: "https://untrusted.example.test" }, data: {} })).status()).toBe(403);
  expect((await request.delete(`/api/platform/organisations/${id}/educator-assignments`)).status()).toBe(404);
  expect((await request.get(`/api/platform/organisations/${id}/classes/${id}`)).status()).toBe(404);
});

// FR-018 / FR-020 / FR-021 (SR-ORG-004, CHG-048): an administrator adds an academic year, offers a
// subject for that year, creates a class in it, adds a stream and enrols an accepted learner into
// the stream, all through the UI; the enrolment then carries the documented year and stream.
test("a school admin builds a year, an offering, a class with a stream, and enrols into the stream", async ({ browser }) => {
  const adminPage = await (await browser.newContext()).newPage();
  const learnerPage = await (await browser.newContext()).newPage();
  const strangerPage = await (await browser.newContext()).newPage();
  await login(adminPage, await provisionOrganisationCreator());
  await signup(learnerPage, "year-learner");
  await signup(strangerPage, "year-stranger");
  await learnerPage.goto("/organisations");
  const learnerId = (await learnerPage.getByTestId("org-learner-id").textContent())?.trim() ?? "";

  const name = `Valley School ${randomUUID().slice(0, 6)}`;
  const created = await adminPage.request.post("/api/platform/organisations", { headers,
    data: { name, organisationType: "SCHOOL" } });
  expect(created.status()).toBe(201);
  const route = `/api/platform/organisations/${(await created.json()).organisationId}`;
  const invited = await adminPage.request.post(`${route}/memberships`, { headers,
    data: { membershipRole: "LEARNER", learnerId } });
  expect((await learnerPage.request.patch(`${route}/memberships/${(await invited.json()).membershipId}`,
    { headers, data: { status: "ACTIVE" } })).status()).toBe(200);

  await adminPage.goto("/organisations");
  const school = adminPage.getByRole("region", { name });
  const years = school.getByRole("group", { name: "Academic years" });
  await years.getByLabel("Year name").fill("2027");
  await years.getByLabel("Starts").fill("2027-02-01");
  await years.getByLabel("Ends").fill("2027-12-01");
  await years.getByRole("button", { name: "Add year" }).click();
  await expect(years).toContainText("2027 (2027-02-01 to 2027-12-01)");

  const offered = school.getByRole("group", { name: "Subjects offered" });
  await offered.getByLabel("Subject").selectOption(mathematics);
  await offered.getByLabel("Offered in").selectOption({ label: "2027" });
  await offered.getByRole("button", { name: "Offer subject" }).click();
  await expect(offered).toContainText("Mathematics Foundations · 2027");

  const classes = school.getByRole("group", { name: "Classes", exact: true });
  await classes.getByLabel("Class name").fill("Senior 3");
  await classes.getByLabel("Academic year").selectOption({ label: "2027" });
  await classes.getByRole("button", { name: "Create class" }).click();
  const senior3 = classes.getByRole("group", { name: "Class Senior 3 (2027)", exact: true });
  await senior3.getByLabel("Stream name").fill("East");
  await senior3.getByRole("button", { name: "Add stream" }).click();
  await expect(senior3).toContainText("Streams: East");
  await senior3.getByLabel("Learner").selectOption(learnerId);
  await senior3.locator("select[name=streamId]").selectOption({ label: "East" });
  await senior3.getByRole("button", { name: "Enrol" }).click();
  await expect(senior3).toContainText(`${learnerId} · East`);

  const enrolments = await (await adminPage.request.get(`${route}/enrolments`)).json();
  expect(enrolments).toHaveLength(1);
  expect(enrolments[0].academicYearId).toMatch(/^[0-9a-f-]{36}$/);
  expect(enrolments[0].streamId).toMatch(/^[0-9a-f-]{36}$/);
  // Members read the school's years; strangers cannot tell the school exists.
  expect((await learnerPage.request.get(`${route}/academic-years`)).status()).toBe(200);
  expect((await strangerPage.request.get(`${route}/academic-years`)).status()).toBe(404);
  expect((await strangerPage.request.get(`${route}/subject-offerings`)).status()).toBe(404);
  expect(await adminPage.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});
