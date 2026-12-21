import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";
import { archivePracticeSet, backfillPublicationFacts, provisionTutor, publishConcept, seedPracticeSet } from "./coaching-setup";

const mathematics = "20000000-0000-0000-0000-000000000001";

// SR-ORG-006/007 end to end on the real stack: a real published concept (ConceptPublished event),
// real practice evidence on it, a tutor whose relationship does or does not cover the concept's
// subject, and revocation. Only the practice content is seeded (as the platform's own dev seeding
// does); nothing is seeded into the progress service's projections. Assessment results are not
// used because AssessmentMarked events carry no concept id, so they cannot feed concept progress.
test.afterEach(() => { if (seededSet) archivePracticeSet(seededSet); seededSet = ""; });
let seededSet = "";

test("a tutor sees a learner's progress only inside the relationship subject, and loses it when it ends", async ({ browser }) => {
  const learnerPage = await (await browser.newContext()).newPage();
  const tutorPage = await (await browser.newContext()).newPage();
  const headers = { Origin: "http://127.0.0.1:3000" };

  const conceptName = `Scoped concept ${randomUUID().slice(0, 8)}`;
  const conceptId = await publishConcept(mathematics, conceptName);
  const practiceSetId = seedPracticeSet(conceptId);
  seededSet = practiceSetId;

  await signup(learnerPage, "scoped-learner");
  await login(tutorPage, await provisionTutor());
  await learnerPage.goto("/coaching");
  const learnerId = (await learnerPage.getByTestId("learner-id").textContent())?.trim() ?? "";

  // The learner completes real practice on the concept, producing PracticeCompleted evidence.
  const own = { Origin: "http://127.0.0.1:3000" };
  await expect.poll(async () => (await learnerPage.request.get("/api/platform/learning/practice-attempts")).status()).toBe(200);
  const started = await learnerPage.request.post(`/api/platform/learning/practice-sets/${practiceSetId}/attempts`, { headers: own, data: {} });
  expect(started.status()).toBe(201);
  const attempt = await started.json();
  expect((await learnerPage.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/responses`,
    { headers: own, data: { itemId: attempt.items[0].id, answer: "17" } })).status()).toBeLessThan(300);
  expect((await learnerPage.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/complete`,
    { headers: own, data: {} })).status()).toBe(200);

  const progress = `/api/platform/progress/learners/${learnerId}/concepts`;
  const relationship = async (subjectId: string) => {
    const created = await tutorPage.request.post("/api/platform/organisations/coach-relationships",
      { headers, data: { learnerId, subjectId } });
    expect(created.status()).toBe(201);
    const id = (await created.json()).relationshipId as string;
    const accepted = await learnerPage.request.patch(`/api/platform/organisations/coach-relationships/${id}`,
      { headers, data: { status: "ACTIVE" } });
    expect(accepted.status()).toBe(200);
    return id;
  };
  const seen = async () => {
    const response = await tutorPage.request.get(progress);
    return response.status() === 200 ? ((await response.json()) as { conceptId: string }[]).map(item => item.conceptId) : [];
  };

  // No relationship at all: indistinguishable from an unknown learner.
  expect((await tutorPage.request.get(progress)).status()).toBe(404);

  // A relationship for a DIFFERENT subject: the learner exists for this tutor, but nothing leaks.
  const other = await relationship(randomUUID());
  // The access projection catches up asynchronously through Kafka, so poll rather than assert once.
  await expect.poll(async () => (await tutorPage.request.get(progress)).status(), { timeout: 60000 }).toBe(200);
  expect(await seen()).toEqual([]);

  // Add the concept's own subject: the projection catches up from the real events.
  const inScope = await relationship(mathematics);
  await expect.poll(async () => (await seen()).includes(conceptId), { timeout: 60000 }).toBe(true);

  // The tutor UI shows it, by name, with the explainable counts.
  await tutorPage.goto("/coaching");
  await tutorPage.getByRole("button", { name: "View progress" }).first().click();
  await expect(tutorPage.getByRole("list", { name: "Learner progress" })).toContainText(conceptName);

  // Ending the in-scope relationship revokes it, while the unrelated one grants nothing.
  expect((await learnerPage.request.post(`/api/platform/organisations/coach-relationships/${inScope}/end`,
    { headers })).status()).toBe(200);
  await expect.poll(async () => (await seen()).includes(conceptId), { timeout: 60000 }).toBe(false);
  expect((await tutorPage.request.get(progress)).status()).toBe(200); // the unrelated relationship remains

  // Ending the last relationship removes even the empty view.
  await learnerPage.request.post(`/api/platform/organisations/coach-relationships/${other}/end`, { headers });
  await expect.poll(async () => (await tutorPage.request.get(progress)).status(), { timeout: 60000 }).toBe(404);
});

// The curated starter curriculum is loaded by the demo seeder and so emits no ConceptPublished
// facts, so without Knowledge's explicit backfill every tutor is denied it (default deny, covered by
// CoachingAccessIntegrationTest). This runs the backfill (idempotent after its first run) and proves
// a Mathematics-scoped tutor then sees the learner's real progress on it.
test("after publication facts are backfilled, a Mathematics tutor sees progress on the seeded starter curriculum", async ({ browser }) => {
  const seededConcept = "30000000-0000-0000-0000-000000000002";
  const seededSet = "50000000-0000-0000-0000-000000000001";
  const learnerPage = await (await browser.newContext()).newPage();
  const tutorPage = await (await browser.newContext()).newPage();
  const headers = { Origin: "http://127.0.0.1:3000" };

  await backfillPublicationFacts();

  await signup(learnerPage, "seeded-learner");
  await login(tutorPage, await provisionTutor());
  await learnerPage.goto("/coaching");
  const learnerId = (await learnerPage.getByTestId("learner-id").textContent())?.trim() ?? "";
  await expect.poll(async () => (await learnerPage.request.get("/api/platform/learning/practice-attempts")).status()).toBe(200);
  const started = await learnerPage.request.post(`/api/platform/learning/practice-sets/${seededSet}/attempts`, { headers, data: {} });
  expect(started.status()).toBe(201);
  const attempt = await started.json();
  const answers = ["4", "15", "-3"];
  for (const [index, item] of (attempt.items as { id: string }[]).entries()) {
    expect((await learnerPage.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/responses`,
      { headers, data: { itemId: item.id, answer: answers[index] } })).status()).toBeLessThan(300);
  }
  expect((await learnerPage.request.post(`/api/platform/learning/practice-attempts/${attempt.attempt.id}/complete`,
    { headers, data: {} })).status()).toBe(200);

  const created = await tutorPage.request.post("/api/platform/organisations/coach-relationships",
    { headers, data: { learnerId, subjectId: mathematics } });
  expect(created.status()).toBe(201);
  const id = (await created.json()).relationshipId as string;
  expect((await learnerPage.request.patch(`/api/platform/organisations/coach-relationships/${id}`,
    { headers, data: { status: "ACTIVE" } })).status()).toBe(200);

  const progress = `/api/platform/progress/learners/${learnerId}/concepts`;
  await expect.poll(async () => {
    const response = await tutorPage.request.get(progress);
    return response.status() === 200
      ? ((await response.json()) as { conceptId: string }[]).map(item => item.conceptId) : [];
  }, { timeout: 60000 }).toContain(seededConcept);
});
