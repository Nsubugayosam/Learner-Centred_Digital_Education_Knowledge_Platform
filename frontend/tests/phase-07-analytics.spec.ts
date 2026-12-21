import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";
import { provisionOrganisationCreator } from "./organisation-setup";

const headers = { Origin: "http://127.0.0.1:3000" };
const resourceId = "40000000-0000-0000-0000-000000000001";

// Roadmap 90-91, FR-142 to FR-145 (CHG-058): opening a resource for the first time reaches derived
// analytics. A learner sees only their own summary; an organisation with few learners gets counts
// suppressed; platform views stay out of the browser proxy.
test("a learner sees their own activity, and small organisations are never broken down", async ({ browser }) => {
  const learnerPage = await (await browser.newContext()).newPage();
  const otherPage = await (await browser.newContext()).newPage();
  const adminPage = await (await browser.newContext()).newPage();
  await signup(learnerPage, "analytics-learner");
  await signup(otherPage, "analytics-other");
  await login(adminPage, await provisionOrganisationCreator());
  await learnerPage.goto("/organisations");
  const learnerId = (await learnerPage.getByTestId("org-learner-id").textContent())?.trim() ?? "";

  // First open publishes ResourceAccessed; saving a later position does not add another.
  for (const position of ["page-1", "page-2"]) {
    expect((await learnerPage.request.put(`/api/platform/library/resources/${resourceId}/reader-state`,
      { headers, data: { position, percentageComplete: 10 } })).status()).toBe(200);
  }
  const summary = `/api/platform/analytics/learners/${learnerId}`;
  await expect.poll(async () => {
    const response = await learnerPage.request.get(summary);
    return response.status() === 200 ? (await response.json()).resourcesOpened : -1;
  }, { timeout: 60000, intervals: [2000] }).toBe(1);
  await learnerPage.goto("/learn");
  await expect(learnerPage.getByRole("region", { name: "My activity" })).toContainText("Resources opened: 1");
  expect((await otherPage.request.get(summary)).status()).toBe(404);

  const created = await adminPage.request.post("/api/platform/organisations", { headers,
    data: { name: `Small School ${randomUUID().slice(0, 6)}`, organisationType: "SCHOOL" } });
  const organisationId = (await created.json()).organisationId as string;
  const route = `/api/platform/analytics/organisations/${organisationId}`;
  await expect.poll(async () => (await adminPage.request.get(route)).status(), { timeout: 60000, intervals: [2000] }).toBe(200);
  expect(await (await adminPage.request.get(route)).json()).toEqual({ learnerCount: 0, suppressed: true });
  expect((await otherPage.request.get(route)).status()).toBe(404);
  await adminPage.goto("/organisations");
  await expect(adminPage.getByRole("group", { name: "Organisation activity" }).first()).toContainText("nobody can be singled out");

  // Platform-wide views are not reachable from the browser at all.
  expect((await adminPage.request.get("/api/platform/analytics/assessments")).status()).toBe(404);
  expect((await adminPage.request.get("/api/platform/analytics/resources")).status()).toBe(404);
});
