import { expect, test } from "@playwright/test";
import { login, signup } from "./auth-journey";
import { provisionTutor } from "./coaching-setup";

// SR-ORG-005/006/007: a tutor with no organisation proposes a subject-scoped relationship; only
// the learner can start it; either side can end it; strangers cannot see or touch it.
test("tutor without an organisation: propose, learner accepts, learner ends, strangers denied", async ({ browser }) => {
  const learnerPage = await (await browser.newContext()).newPage();
  const tutorPage = await (await browser.newContext()).newPage();
  const strangerPage = await (await browser.newContext()).newPage();
  await signup(learnerPage, "coach-learner");
  await signup(strangerPage, "coach-stranger");
  await login(tutorPage, await provisionTutor());

  await learnerPage.goto("/coaching");
  const learnerId = (await learnerPage.getByTestId("learner-id").textContent())?.trim() ?? "";
  expect(learnerId).toMatch(/^[0-9a-f-]{36}$/);

  await tutorPage.goto("/coaching");
  const panel = tutorPage.getByRole("region", { name: "Learners you tutor" });
  await panel.getByLabel("Learner ID").fill(learnerId);
  await panel.getByLabel("Subject").selectOption({ index: 1 });
  const created = tutorPage.waitForResponse(response => response.url().endsWith("/organisations/coach-relationships")
    && response.request().method() === "POST");
  await panel.getByRole("button", { name: "Send request" }).click();
  const createdResponse = await created;
  expect(createdResponse.status()).toBe(201);
  const relationship = await createdResponse.json();
  expect(relationship.status).toBe("PENDING");
  await expect(tutorPage.getByRole("status")).toContainText("only starts if the learner accepts");

  // A tutor cannot activate their own request, and a stranger cannot see it at all.
  const route = `/api/platform/organisations/coach-relationships/${relationship.relationshipId}`;
  const headers = { Origin: "http://127.0.0.1:3000" };
  expect((await tutorPage.request.patch(route, { headers, data: { status: "ACTIVE" } })).status()).toBe(403);
  expect((await strangerPage.request.get(route)).status()).toBe(404);
  expect((await strangerPage.request.patch(route, { headers, data: { status: "ACTIVE" } })).status()).toBe(404);
  expect((await strangerPage.request.post(`${route}/end`, { headers })).status()).toBe(404);

  await learnerPage.goto("/coaching");
  const requests = learnerPage.getByRole("region", { name: "Requests and tutors for you" });
  await expect(requests).toContainText("waiting for your answer");
  await requests.getByRole("button", { name: "Accept" }).click();
  await expect(learnerPage.getByRole("status")).toContainText("Accepted");
  expect((await tutorPage.request.get(route)).status()).toBe(200);
  expect((await (await tutorPage.request.get(route)).json()).status).toBe("ACTIVE");

  await requests.getByRole("button", { name: "End this relationship" }).click();
  await expect(learnerPage.getByRole("status")).toContainText("Relationship ended");
  expect((await (await tutorPage.request.get(route)).json()).status).toBe("ENDED");
  expect(await learnerPage.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("coaching proxy enforces authentication, origin and an exact route allow-list", async ({ request }) => {
  const id = "00000000-0000-4000-8000-000000000000";
  expect((await request.get("/api/platform/organisations/coach-relationships")).status()).toBe(401);
  expect((await request.post("/api/platform/organisations/coach-relationships", {
    headers: { Origin: "https://untrusted.example.test" }, data: {} })).status()).toBe(403);
  expect((await request.delete(`/api/platform/organisations/coach-relationships/${id}`)).status()).toBe(404);
  expect((await request.get(`/api/platform/organisations/${id}/departments`)).status()).toBe(404);
  expect((await request.get("/api/platform/organisations/other")).status()).toBe(404);
});
