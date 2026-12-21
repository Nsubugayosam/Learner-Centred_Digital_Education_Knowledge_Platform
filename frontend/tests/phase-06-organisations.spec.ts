import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, signup } from "./auth-journey";
import { provisionOrganisationCreatorGrant } from "./organisation-setup";

// SR-ORG-001/002/003 on the real stack: a creator founds a school, invites a learner who joins only
// by accepting, non-members see nothing, and leaving leaves the learner profile intact.
test("learner joins a school only by accepting, strangers see nothing, and leaving keeps the learner", async ({ browser }) => {
  const adminPage = await (await browser.newContext()).newPage();
  const learnerPage = await (await browser.newContext()).newPage();
  const strangerPage = await (await browser.newContext()).newPage();
  const creator = await provisionOrganisationCreatorGrant();
  await login(adminPage, creator.email);
  const headers = { Origin: new URL(adminPage.url()).origin };
  await signup(learnerPage, "org-learner");
  await signup(strangerPage, "org-stranger");

  await learnerPage.goto("/organisations");
  const learnerId = (await learnerPage.getByTestId("org-learner-id").textContent())?.trim() ?? "";
  const userId = (await learnerPage.getByTestId("org-user-id").innerText()).trim();
  expect(learnerId).toMatch(/^[0-9a-f-]{36}$/);

  const name = `Hill School ${randomUUID().slice(0, 6)}`;
  await adminPage.goto("/organisations");
  const create = adminPage.getByRole("region", { name: "Create an organisation" });
  await create.getByLabel("Name").fill(name);
  const created = adminPage.waitForResponse(response => response.url().endsWith("/api/platform/organisations")
    && response.request().method() === "POST");
  await create.getByRole("button", { name: "Create" }).click();
  const organisation = await (await created).json();
  expect(organisation.myMemberships[0]).toMatchObject({ membershipRole: "ORG_ADMIN", status: "ACTIVE" });
  await expect(adminPage.getByRole("status").filter({ hasText: "You are its administrator" })).toBeVisible();
  const second = await adminPage.request.post("/api/platform/organisations", {
    headers, data: { name: name + " Annex", organisationType: "SCHOOL" },
  });
  expect(second.status()).toBe(201);
  await adminPage.reload();
  const switcher = adminPage.getByLabel("School to manage");
  await switcher.selectOption({ label: name + " Annex" });
  await expect(adminPage.getByRole("region", { name, exact: true })).toHaveCount(0);
  await switcher.selectOption({ label: name });
  await expect(adminPage.getByRole("region", { name: name + " Annex" })).toHaveCount(0);

  const school = adminPage.getByRole("region", { name });
  await school.getByLabel("Learner ID", { exact: true }).fill(learnerId);
  await school.getByRole("button", { name: "Send invitation" }).click();
  await expect(adminPage.getByRole("status").filter({ hasText: "only takes effect when the person accepts" })).toBeVisible();
  await school.getByLabel("Member role").selectOption("LEARNER");
  await school.getByLabel("Membership status").selectOption("INVITED");
  const directory = school.getByRole("list", { name: "Member directory" });
  await expect(directory).toContainText(learnerId);
  await directory.getByRole("button", { name: "Remove" }).click();
  await directory.getByRole("button", { name: "Cancel" }).click();
  await school.getByLabel("Find by user or learner ID").fill(randomUUID());
  await expect(directory.getByRole("listitem")).toHaveCount(0);
  // Use a real grant and a distinct recipient so missing records or self-grant
  // validation cannot account for the denial.
  await strangerPage.goto("/organisations");
  const recipient = (await strangerPage.getByTestId("org-user-id").innerText()).trim();
  expect(creator.grantId).toMatch(/^[0-9a-f-]{36}$/);
  for (const visitor of [adminPage, learnerPage]) {
    for (const path of ["users/stats", "audit/events", `organisations/memberships/by-user/${userId}`]) {
      expect((await visitor.request.get(`/api/platform/${path}`)).status(), path).toBe(403);
    }
    const api = visitor.request;
    expect((await api.post("/api/platform/roles", { headers, data: {
      roleName: `DENIED_${randomUUID().replaceAll("-", "").toUpperCase()}`,
    } })).status()).toBe(403);
    expect((await api.post("/api/platform/auth/user-roles", { headers,
      data: { userId: recipient, roleId: creator.roleId },
    })).status()).toBe(403);
    expect((await api.delete(`/api/platform/auth/user-roles/${creator.grantId}`, { headers })).status()).toBe(403);
    expect((await api.get("/api/platform/auth/me/access")).status()).toBe(200);
  }

  const route = `/api/platform/organisations/${organisation.organisationId}`;
  expect((await strangerPage.request.get(route)).status()).toBe(404);
  expect((await strangerPage.request.get(`${route}/memberships`)).status()).toBe(404);
  expect(await (await strangerPage.request.get("/api/platform/organisations")).json()).toEqual([]);

  await learnerPage.goto("/organisations");
  await expect(learnerPage.getByLabel("School to manage")).toHaveCount(0);
  const invited = learnerPage.getByRole("region", { name });
  await expect(invited).toContainText("you have been invited");
  await invited.getByRole("button", { name: "Accept" }).click();
  await expect(learnerPage.getByRole("status")).toContainText("You have joined");
  const visible = await (await learnerPage.request.get(`${route}/memberships`)).json();
  expect(visible).toHaveLength(1);
  expect(visible[0]).toMatchObject({ learnerId, membershipRole: "LEARNER", status: "ACTIVE" });

  // The only admin cannot leave and orphan the organisation.
  const own = organisation.myMemberships[0].membershipId as string;
  const lastAdmin = await adminPage.request.post(`${route}/memberships/${own}/end`, { headers });
  expect(lastAdmin.status()).toBe(409);

  await learnerPage.getByRole("region", { name }).getByRole("button", { name: "Leave" }).click();
  await expect(learnerPage.getByRole("status")).toContainText("You have left");
  expect((await learnerPage.request.get(route)).status()).toBe(404);
  // SR-ORG-001: the learner profile is untouched by joining or leaving.
  const profile = await learnerPage.request.get("/api/platform/learners/me");
  expect(profile.status()).toBe(200);
  expect((await profile.json()).id).toBe(learnerId);
  expect(await learnerPage.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("organisation proxy enforces authentication, origin and an exact route allow-list", async ({ request }) => {
  const id = "00000000-0000-4000-8000-000000000000";
  expect((await request.get("/api/platform/organisations")).status()).toBe(401);
  expect((await request.post("/api/platform/organisations", {
    headers: { Origin: "https://untrusted.example.test" }, data: {} })).status()).toBe(403);
  expect((await request.delete(`/api/platform/organisations/${id}`)).status()).toBe(404);
  expect((await request.patch(`/api/platform/organisations/${id}`, { data: {} })).status()).toBe(404);
  expect((await request.post(`/api/platform/organisations/${id}/memberships/${id}/suspend`, { data: {} })).status()).toBe(404);
});
