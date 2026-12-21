import { expect, test, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";
import { archivePracticeSet, archiveSubject, grantEducatorPermissions, provisionTutor, publishConcept, seedPracticeSet,
  seedSubject } from "./coaching-setup";
import { provisionOrganisationCreator } from "./organisation-setup";

const mathematics = "20000000-0000-0000-0000-000000000001";
const headers = { Origin: "http://127.0.0.1:3000" };

// Roadmap sections 84-85 (Phase 6 exit test) and AGENTS.md section 62: ONE learner, ONE learner
// profile, learning independently, with a school teacher and with a private tutor at the same time.
// Each educator sees only their own context's subject; ending one context leaves the others intact.
// Seeded: one practice set per concept and a second subject (no authoring API exists for either);
// everything else is the real pipeline (real concepts, events, memberships, relationships).
const cleanup: (() => void)[] = [];
test.afterEach(() => { while (cleanup.length) cleanup.pop()!(); });

async function practise(page: Page, practiceSetId: string) {
  const started = await page.request.post(`/api/platform/learning/practice-sets/${practiceSetId}/attempts`, { headers, data: {} });
  expect(started.status()).toBe(201);
  const attempt = await started.json();
  expect((await page.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/responses`,
    { headers, data: { itemId: attempt.items[0].id, answer: "17" } })).status()).toBeLessThan(300);
  expect((await page.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/complete`,
    { headers, data: {} })).status()).toBe(200);
}

test("one learner learns independently, with a school teacher and with a tutor, each context isolated", async ({ browser }) => {
  // Several people sign in here, each waiting for a real sign-in code, so it needs longer.
  test.setTimeout(360000);
  const learnerPage = await (await browser.newContext()).newPage();
  const adminPage = await (await browser.newContext()).newPage();
  const teacherPage = await (await browser.newContext()).newPage();
  const tutorPage = await (await browser.newContext()).newPage();

  const science = seedSubject(`Science E2E ${randomUUID().slice(0, 6)}`);
  cleanup.push(() => archiveSubject(science));
  const schoolConcept = await publishConcept(mathematics, `Fractions ${randomUUID().slice(0, 6)}`);
  const tutorConcept = await publishConcept(science, `Cells ${randomUUID().slice(0, 6)}`);
  const schoolSet = seedPracticeSet(schoolConcept);
  const tutorSet = seedPracticeSet(tutorConcept);
  cleanup.push(() => archivePracticeSet(schoolSet), () => archivePracticeSet(tutorSet));

  // One account, one learner profile, created before and independent of any school or tutor.
  await signup(learnerPage, "multi-learner");
  await learnerPage.goto("/organisations");
  const learnerId = (await learnerPage.getByTestId("org-learner-id").textContent())?.trim() ?? "";
  expect(learnerId).toMatch(/^[0-9a-f-]{36}$/);

  // Independent learning first: real practice in both subjects with no organisation or tutor.
  await expect.poll(async () => (await learnerPage.request.get("/api/platform/learning/practice-attempts")).status()).toBe(200);
  await practise(learnerPage, schoolSet);
  await practise(learnerPage, tutorSet);
  const own = async () => ((await (await learnerPage.request.get("/api/platform/progress/concepts")).json()) as
    { conceptId: string }[]).map(item => item.conceptId);
  await expect.poll(async () => (await own()).filter(id => id === schoolConcept || id === tutorConcept).length,
    { timeout: 60000 }).toBe(2);

  // School context: the learner joins by accepting; a teacher teaches Mathematics to their class.
  await login(adminPage, await provisionOrganisationCreator());
  const teacherEmail = await signup(teacherPage, "multi-teacher");
  await teacherPage.goto("/organisations");
  const teacherUserId = (await teacherPage.getByTestId("org-user-id").textContent())?.trim() ?? "";
  await grantEducatorPermissions(teacherUserId);
  await login(teacherPage, teacherEmail);
  const created = await adminPage.request.post("/api/platform/organisations", { headers,
    data: { name: `Multi School ${randomUUID().slice(0, 6)}`, organisationType: "SCHOOL" } });
  expect(created.status()).toBe(201);
  const organisationId = (await created.json()).organisationId as string;
  const org = `/api/platform/organisations/${organisationId}`;
  const invite = async (data: object) => {
    const response = await adminPage.request.post(`${org}/memberships`, { headers, data });
    expect(response.status()).toBe(201);
    return (await response.json()).membershipId as string;
  };
  const learnerMembership = await invite({ membershipRole: "LEARNER", learnerId });
  const teacherMembership = await invite({ membershipRole: "EDUCATOR", userId: teacherUserId });
  for (const [page, id] of [[learnerPage, learnerMembership], [teacherPage, teacherMembership]] as const) {
    expect((await page.request.patch(`${org}/memberships/${id}`, { headers, data: { status: "ACTIVE" } })).status()).toBe(200);
  }
  const schoolClass = await adminPage.request.post(`${org}/classes`, { headers, data: { name: "Senior 3" } });
  expect(schoolClass.status()).toBe(201);
  const classId = (await schoolClass.json()).classId as string;
  expect((await adminPage.request.post(`${org}/enrolments`, { headers, data: { classId, learnerId } })).status()).toBe(201);
  expect((await adminPage.request.post(`${org}/subject-offerings`, { headers,
    data: { subjectId: mathematics } })).status()).toBe(201);
  expect((await adminPage.request.post(`${org}/educator-assignments`, { headers,
    data: { classId, educatorUserId: teacherUserId, subjectId: mathematics } })).status()).toBe(201);

  // Tutor context: a private Science tutor, no school involved; the learner accepts.
  await login(tutorPage, await provisionTutor());
  const proposed = await tutorPage.request.post("/api/platform/organisations/coach-relationships",
    { headers, data: { learnerId, subjectId: science } });
  expect(proposed.status()).toBe(201);
  const relationshipId = (await proposed.json()).relationshipId as string;
  expect((await learnerPage.request.patch(`/api/platform/organisations/coach-relationships/${relationshipId}`,
    { headers, data: { status: "ACTIVE" } })).status()).toBe(200);

  // Each educator sees exactly their own context's subject, never the other's.
  const progress = `/api/platform/progress/learners/${learnerId}/concepts`;
  const seen = async (page: Page) => {
    const response = await page.request.get(progress);
    return response.status() === 200 ? ((await response.json()) as { conceptId: string }[]).map(item => item.conceptId) : [];
  };
  await expect.poll(async () => (await seen(teacherPage)).includes(schoolConcept), { timeout: 60000 }).toBe(true);
  await expect.poll(async () => (await seen(tutorPage)).includes(tutorConcept), { timeout: 60000 }).toBe(true);
  expect(await seen(teacherPage)).not.toContain(tutorConcept);
  expect(await seen(tutorPage)).not.toContain(schoolConcept);
  // Neither educator can see the other context's structure.
  expect((await tutorPage.request.get(org)).status()).toBe(404);
  expect((await tutorPage.request.get(`${org}/enrolments`)).status()).toBe(404);
  expect(await (await teacherPage.request.get("/api/platform/organisations/coach-relationships")).json()).toEqual([]);

  // Assigning learning follows the same isolation (SR-LNG-004/005): each educator assigns only in
  // their own context and subject, and the learner receives both under one profile.
  const assign = (page: Page, data: object) => page.request.post("/api/platform/learning/activities", { headers, data });
  const schoolWork = { activityType: "PRACTICE", conceptId: schoolConcept, learnerId, organisationId };
  const tutorWork = { activityType: "GUIDED_LEARNING", conceptId: tutorConcept, learnerId, coachRelationshipId: relationshipId };
  // Learning builds its own projections from the same facts, so it may lag Learner Progress.
  await expect.poll(async () => (await assign(teacherPage, schoolWork)).status(), { timeout: 60000 }).toBe(201);
  await expect.poll(async () => (await assign(tutorPage, tutorWork)).status(), { timeout: 60000 }).toBe(201);
  expect((await assign(teacherPage, { ...schoolWork, conceptId: tutorConcept })).status()).toBe(404);
  expect((await assign(tutorPage, { ...tutorWork, conceptId: schoolConcept })).status()).toBe(404);
  expect((await assign(tutorPage, schoolWork)).status()).toBe(404);
  const received = (await (await learnerPage.request.get("/api/platform/learning/activities")).json()) as
    { learnerId: string; assignment?: { organisationId?: string; coachRelationshipId?: string } }[];
  expect(received.filter(item => item.assignment?.organisationId === organisationId)).toHaveLength(1);
  expect(received.filter(item => item.assignment?.coachRelationshipId === relationshipId)).toHaveLength(1);
  expect(received.every(item => item.learnerId === learnerId)).toBe(true);

  // The learner sees every context in one place, under one profile.
  await learnerPage.goto("/organisations");
  await expect(learnerPage.getByRole("region", { name: /Multi School/ })).toContainText("Learner: active");
  await learnerPage.goto("/coaching");
  await expect(learnerPage.getByRole("region", { name: "Requests and tutors for you" })).toContainText("active");
  const profile = await (await learnerPage.request.get("/api/platform/learners/me")).json();
  expect(profile.id).toBe(learnerId);
  expect((await learnerPage.request.get(`${org}/memberships`)).status()).toBe(200);

  // Leaving the school ends only the school context.
  expect((await learnerPage.request.post(`${org}/memberships/${learnerMembership}/end`, { headers, data: {} })).status()).toBe(200);
  await expect.poll(async () => (await teacherPage.request.get(progress)).status(), { timeout: 60000 }).toBe(404);
  await expect.poll(async () => (await assign(teacherPage, schoolWork)).status(), { timeout: 60000 }).toBe(404);
  expect(await seen(tutorPage)).toContain(tutorConcept);
  expect((await assign(tutorPage, tutorWork)).status()).toBe(201);

  // Ending the tutor relationship ends only that context; independent learning is untouched.
  expect((await learnerPage.request.post(`/api/platform/organisations/coach-relationships/${relationshipId}/end`,
    { headers, data: {} })).status()).toBe(200);
  await expect.poll(async () => (await tutorPage.request.get(progress)).status(), { timeout: 60000 }).toBe(404);
  expect((await own()).filter(id => id === schoolConcept || id === tutorConcept)).toHaveLength(2);
  expect((await (await learnerPage.request.get("/api/platform/learners/me")).json()).id).toBe(learnerId);
  expect(await learnerPage.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});
