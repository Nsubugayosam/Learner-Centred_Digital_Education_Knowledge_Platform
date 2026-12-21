import { expect, test } from "@playwright/test";
import { receiveOtp } from "./otp-receiver";
import { randomUUID } from "node:crypto";
import { completeCreatedAccountSetup } from "./account-setup";
import { login } from "./auth-journey";
import { provisionOrganisationCreator } from "./organisation-setup";

test("admin proxy keeps unimplemented mutations closed", async ({ request }) => {
  for (const path of ["users/stats", "users/search", "permissions",
    "auth/role-permissions"]) {
    const response = await request.post(`/api/platform/${path}`, {
      headers: { origin: "http://127.0.0.1:3000" }, data: {},
    });
    expect(response.status(), `POST ${path}`).toBe(404);
  }
  const forbidden = await request.get("/api/platform/auth/users");
  expect(forbidden.status()).toBe(404);
  expect((await request.post("/api/platform/users", {
    headers: { Origin: process.env.PLAYWRIGHT_BASE_URL ?? "http://127.0.0.1:3000" },
    data: {},
  })).status()).toBe(401);
  expect((await request.post("/api/platform/roles", {
    headers: { Origin: process.env.PLAYWRIGHT_BASE_URL ?? "http://127.0.0.1:3000" },
    data: { roleName: "NO_ANONYMOUS_ROLE" },
  })).status()).toBe(401);
});

test("anonymous visitor cannot read platform administration data", async ({ request, page }) => {
  for (const path of ["auth/me/access", "users/stats", "users/search", "roles", "permissions",
    "auth/role-permissions"]) {
    const response = await request.get(`/api/platform/${path}`);
    expect([401, 403], `GET ${path}`).toContain(response.status());
  }
  await page.goto("/admin");
  await expect(page.getByRole("heading", { name: "Administration access required" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "User directory" })).toHaveCount(0);
});

test("ordinary administrator cannot use custom role creation", async ({ page }) => {
  const email = process.env.E2E_ORDINARY_ADMIN_EMAIL;
  const password = process.env.E2E_ORDINARY_ADMIN_PASSWORD;
  test.skip(!email || !password, "Requires an isolated ordinary development admin.");

  await page.goto("/login");
  await page.getByLabel("Email", { exact: true }).fill(email!);
  await page.getByLabel("Password", { exact: true }).fill(password!);
  const receiver = receiveOtp(email!, Date.now() - 1000);
  try {
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
    await page.getByLabel("Verification code").fill(await receiver.code);
    const verified = page.waitForResponse(response =>
      response.url().endsWith("/api/auth/verify-otp") && response.ok());
    await page.getByRole("button", { name: "Verify code" }).click();
    await verified;
    await page.goto("/admin");
    await expect(page.getByRole("heading", { name: "Role and permission matrix" })).toBeVisible();
    await expect(page.getByRole("heading", { name: "Create a custom role" })).toHaveCount(0);
    const denied = await page.request.post("/api/platform/roles", {
      headers: { Origin: process.env.PLAYWRIGHT_BASE_URL ?? "http://127.0.0.1:3000" },
      data: { roleName: `DENIED_${randomUUID().replaceAll("-", "").toUpperCase()}` },
    });
    expect(denied.status()).toBe(403);
  } finally { receiver.cancel(); }
});

test("platform administrator can inspect real users and role permissions", async ({ page, browser }) => {
  const email = process.env.E2E_ADMIN_EMAIL;
  const password = process.env.E2E_ADMIN_PASSWORD;
  test.skip(!email || !password, "Requires the isolated development admin account.");

  await page.goto("/login");
  await page.getByLabel("Email", { exact: true }).fill(email!);
  await page.getByLabel("Password", { exact: true }).fill(password!);
  const receiver = receiveOtp(email!, Date.now() - 1000);
  try {
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
    await page.getByLabel("Verification code").fill(await receiver.code);
    const verified = page.waitForResponse(response =>
      response.url().endsWith("/api/auth/verify-otp") && response.ok());
    await page.getByRole("button", { name: "Verify code" }).click();
    await verified;
    await page.goto("/admin");
    await expect(page.getByRole("heading", { name: "User directory" })).toBeVisible();
    await expect(page.getByText(/matching accounts/)).toBeVisible();
    await expect(page.getByRole("heading", { name: "Role and permission matrix" })).toBeVisible();
    const roleName = `E2E_REVIEWER_${randomUUID().replaceAll("-", "").toUpperCase()}`;
    await page.getByLabel("Role name").fill(roleName);
    await page.getByLabel("Description").fill("Disposable review role");
    const permissionChoice = page.getByRole("group", { name: "Permissions" })
      .getByRole("checkbox", { name: "USER:VIEW" });
    const permissionId = await permissionChoice.getAttribute("value");
    await permissionChoice.check();
    const roleCreated = page.waitForResponse(response => response.url().endsWith("/api/platform/roles")
      && response.request().method() === "POST");
    await page.getByRole("button", { name: "Create role", exact: true }).click();
    const roleResponse = await roleCreated;
    expect(roleResponse.status()).toBe(201);
    const createdRole = await roleResponse.json() as { id: string };
    const grantsResponse = await page.request.get("/api/platform/auth/role-permissions");
    expect(grantsResponse.status()).toBe(200);
    expect(await grantsResponse.json()).toContainEqual(expect.objectContaining({
      roleId: createdRole.id, permissionId,
    }));
    await expect(page.getByRole("status").filter({ hasText: roleName }))
      .toContainText(`Role ${roleName} created.`);
    await expect(page.getByRole("columnheader", { name: roleName }).first()).toBeVisible();
    await page.getByRole("region", { name: "Edit a custom role" })
      .getByRole("combobox", { name: "Custom role" }).selectOption({ label: roleName });
    await page.getByLabel("Role description").fill("Verified edited review role");
    await expect(page.getByRole("group", { name: "Role permissions" })
      .getByRole("checkbox", { name: "USER:VIEW" })).toBeChecked();
    const editedRole = page.waitForResponse(response => response.url().endsWith(`/api/platform/roles/${createdRole.id}`)
      && response.request().method() === "PUT");
    await page.getByRole("button", { name: "Save role" }).click();
    expect((await editedRole).status()).toBe(200);
    await page.getByLabel("New role status").selectOption("INACTIVE");
    await page.getByLabel("Role status reason").fill("Role lifecycle verification");
    await page.getByLabel("Confirm this role status change").check();
    const inactiveRole = page.waitForResponse(response => response.url().endsWith(`/api/platform/roles/${createdRole.id}/status`)
      && response.request().method() === "POST");
    await page.getByRole("button", { name: "Update role status" }).click();
    expect((await inactiveRole).status()).toBe(200);
    await expect(page.getByText("Current status: INACTIVE")).toBeVisible();
    await page.getByLabel("New role status").selectOption("ACTIVE");
    await page.getByLabel("Role status reason").fill("Role lifecycle verification complete");
    await page.getByLabel("Confirm this role status change").check();
    const activeRole = page.waitForResponse(response => response.url().endsWith(`/api/platform/roles/${createdRole.id}/status`)
      && response.request().method() === "POST");
    await page.getByRole("button", { name: "Update role status" }).click();
    expect((await activeRole).status()).toBe(200);
    await expect(page.getByText("Current status: ACTIVE")).toBeVisible();
    await expect(page.getByRole("button", { name: "View permissions and manage" }).first()).toBeVisible();
    await page.getByRole("button", { name: "View permissions and manage" }).first().click();
    await expect(page.getByRole("heading", { name: /effective permissions/ })).toBeVisible();
    await expect(page.getByRole("heading", { name: "Account details" })).toBeVisible();
    const id = randomUUID();
    const newEmail = `platform-admin-created-${id}@example.test`;
    const createForm = page.getByRole("region", { name: "Create a user account" });
    await createForm.getByLabel("First name", { exact: true }).fill("Created");
    await createForm.getByLabel("Last name", { exact: true }).fill("Account");
    await createForm.getByLabel("Username", { exact: true }).fill(`created-${id}`);
    await createForm.getByLabel("Email", { exact: true }).fill(newEmail);
    const welcomeStarted = Date.now() - 1000;
    const created = page.waitForResponse(response => response.url().endsWith("/api/platform/users")
      && response.request().method() === "POST");
    await createForm.getByRole("button", { name: "Create account", exact: true }).click();
    expect((await created).status()).toBe(201);
    await expect(page.getByRole("status").filter({ hasText: "Account created" }))
      .toContainText("Account created");
    await page.getByLabel("Search users").fill(newEmail);
    await page.getByRole("button", { name: "Search", exact: true }).click();
    await expect(page.getByText(newEmail, { exact: true })).toBeVisible();
    await completeCreatedAccountSetup(browser, newEmail, welcomeStarted);
    await page.getByRole("row").filter({ hasText: newEmail })
      .getByRole("button", { name: "View permissions and manage" }).click();
    const statusForm = page.getByRole("form", { name: `Manage ${newEmail} status` });
    await expect(statusForm).toBeVisible();
    const editForm = page.getByRole("form", { name: `Edit ${newEmail} details` });
    await editForm.getByLabel("Account first name").fill("Updated");
    const editedAccount = page.waitForResponse(response =>
      /\/api\/platform\/users\/[0-9a-f-]{36}$/.test(response.url())
      && response.request().method() === "PUT");
    await editForm.getByRole("button", { name: "Save account details" }).click();
    const editedResponse = await editedAccount;
    expect(editedResponse.status()).toBe(200);
    const editedUserId = (await editedResponse.json()).id as string;
    await expect(page.getByRole("row").filter({ hasText: newEmail })).toContainText("Updated Account");
    await expect.poll(async () => {
      const response = await page.request.get(`/api/platform/audit/events?targetId=${editedUserId}&limit=20`);
      if (!response.ok()) return [];
      return ((await response.json()) as { eventType: string }[]).map(item => item.eventType);
    }, { timeout: 20000 }).toContain("UserUpdatedEvent");
    await page.getByRole("button", { name: "Refresh audit history" }).click();
    await expect(page.getByRole("list", { name: "Account audit history" })).toContainText("UserUpdatedEvent");
    await statusForm.getByLabel("New status").selectOption("INACTIVE");
    await statusForm.getByLabel("Reason").fill("Account lifecycle verification");
    await statusForm.getByLabel("I confirm this account status change").check();
    const inactivated = page.waitForResponse(response =>
      /\/api\/platform\/users\/[0-9a-f-]{36}\/status$/.test(response.url())
      && response.request().method() === "POST");
    await statusForm.getByRole("button", { name: "Update account status" }).click();
    expect((await inactivated).status()).toBe(200);
    await expect(page.getByRole("status").filter({ hasText: `${newEmail} is now inactive.` }))
      .toBeVisible();
    await expect(page.getByRole("row").filter({ hasText: newEmail })).toContainText("INACTIVE");

    await statusForm.getByLabel("New status").selectOption("ACTIVE");
    await statusForm.getByLabel("Reason").fill("Account lifecycle verification complete");
    await statusForm.getByLabel("I confirm this account status change").check();
    const reactivated = page.waitForResponse(response =>
      /\/api\/platform\/users\/[0-9a-f-]{36}\/status$/.test(response.url())
      && response.request().method() === "POST");
    await statusForm.getByRole("button", { name: "Update account status" }).click();
    expect((await reactivated).status()).toBe(200);
    await expect(page.getByRole("row").filter({ hasText: newEmail })).toContainText("ACTIVE");
    await expect(page.getByRole("list", { name: "Status history" }).getByRole("listitem"))
      .toHaveCount(2);

    const assignment = page.getByRole("heading", { name: `Role assignments for ${newEmail}` });
    await expect(assignment).toBeVisible();
    await page.getByLabel("Assign platform role").selectOption({ label: roleName });
    await page.getByLabel(`Confirm this role assignment for ${newEmail}`).check();
    const assigned = page.waitForResponse(response => response.url().endsWith("/api/platform/auth/user-roles")
      && response.request().method() === "POST");
    await page.getByRole("button", { name: "Assign role", exact: true }).click();
    expect((await assigned).status()).toBe(201);
    await expect(page.getByRole("button", { name: `Revoke ${roleName}` })).toBeVisible();
    await page.getByRole("button", { name: `Revoke ${roleName}` }).click();
    const revoked = page.waitForResponse(response => /\/api\/platform\/auth\/user-roles\/[0-9a-f-]{36}$/.test(response.url())
      && response.request().method() === "DELETE");
    await page.getByRole("button", { name: `Confirm revoke ${roleName}` }).click();
    expect((await revoked).status()).toBe(204);
    await expect(page.getByRole("button", { name: `Revoke ${roleName}` })).toHaveCount(0);
    await page.getByLabel("New role status").selectOption("INACTIVE");
    await page.getByLabel("Role status reason").fill("Retire disposable role after verification");
    await page.getByLabel("Confirm this role status change").check();
    const retired = page.waitForResponse(response => response.url().endsWith(`/api/platform/roles/${createdRole.id}/status`)
      && response.request().method() === "POST");
    await page.getByRole("button", { name: "Update role status" }).click();
    expect((await retired).status()).toBe(200);
    const deleteForm = page.getByRole("form", { name: `Delete ${roleName}` });
    await expect(deleteForm).toBeVisible();
    await deleteForm.getByLabel("Role deletion reason").fill("Disposable role verification finished");
    await deleteForm.getByLabel("Confirm permanent role deletion").check();
    const deleted = page.waitForResponse(response => response.url().endsWith(`/api/platform/roles/${createdRole.id}`)
      && response.request().method() === "DELETE");
    await deleteForm.getByRole("button", { name: "Delete role" }).click();
    expect((await deleted).status()).toBe(204);
    await expect(page.getByRole("columnheader", { name: roleName }).first()).toHaveCount(0);
    const explorer = page.getByRole("region", { name: "Platform audit events" });
    await expect.poll(async () => {
      const response = await page.request.get(`/api/platform/audit/events?targetId=${createdRole.id}`);
      return response.ok() && (await response.json() as {eventType: string}[])
        .some(event => event.eventType === "RoleDeletedEvent");
    }).toBe(true);
    await explorer.getByLabel("Category").selectOption("ACCESS_CONTROL");
    await explorer.getByLabel("Event type").fill("RoleDeletedEvent");
    await explorer.getByLabel("Target ID").fill(createdRole.id);
    await explorer.getByRole("button", { name: "Apply filters" }).click();
    await expect(explorer.getByRole("row")).toHaveCount(2);
    await expect(explorer.getByRole("row").last()).toContainText(createdRole.id);
    const day = (await explorer.getByRole("cell").first().innerText()).slice(0, 10);
    const from = explorer.getByLabel("From date (UTC)");
    const through = explorer.getByLabel("Through date (UTC)");
    await from.fill(day);
    await through.fill("2000-01-01");
    await expect(explorer.getByRole("alert")).toContainText("on or after");
    await from.fill("");
    await explorer.getByRole("button", { name: "Apply filters" }).click();
    await expect(explorer.getByText("No audit events match these filters.")).toBeVisible();
    await through.fill(day);
    await from.fill(day);
    await explorer.getByRole("button", { name: "Apply filters" }).click();
    await expect(explorer.getByRole("row").last()).toContainText(createdRole.id);
    await explorer.getByLabel("Organisation ID").fill(randomUUID());
    await explorer.getByRole("button", { name: "Apply filters" }).click();
    await expect(explorer.getByText("No audit events match these filters.")).toBeVisible();
    await explorer.getByRole("button", { name: "Clear filters" }).click();
    await expect(from).toHaveValue("");
    await expect(through).toHaveValue("");
    await expect(explorer.getByRole("table")).toBeVisible();
    const more = explorer.getByRole("button", { name: "Next audit page" });
    if (await more.isVisible() && await more.isEnabled()) {
      const next = page.waitForResponse(response => response.url().includes("audit/events?limit=26&offset=25"));
      await more.click();
      expect((await next).status()).toBe(200);
      await expect(explorer.getByText("Page 2", { exact: true })).toBeVisible();
      await explorer.getByRole("button", { name: "Previous audit page" }).click();
      await expect(explorer.getByText("Page 1", { exact: true })).toBeVisible();
    }
  } finally {
    receiver.cancel();
  }
});

test("platform administrator can retire and delete an unused custom role", async ({ page }) => {
  const email = process.env.E2E_ADMIN_EMAIL;
  const password = process.env.E2E_ADMIN_PASSWORD;
  test.skip(!email || !password, "Requires the isolated development admin account.");

  await page.goto("/login");
  await page.getByLabel("Email", { exact: true }).fill(email!);
  await page.getByLabel("Password", { exact: true }).fill(password!);
  const receiver = receiveOtp(email!, Date.now() - 1000);
  try {
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
    await page.getByLabel("Verification code").fill(await receiver.code);
    const verified = page.waitForResponse(response => response.url().endsWith("/api/auth/verify-otp") && response.ok());
    await page.getByRole("button", { name: "Verify code" }).click();
    await verified;
    await page.goto("/admin");
    await expect(page.getByRole("heading", { name: "Create a custom role" })).toBeVisible();

    const roleName = `E2E_DELETE_${randomUUID().replaceAll("-", "").toUpperCase()}`;
    await page.getByLabel("Role name").fill(roleName);
    await page.getByLabel("Description").fill("Disposable deletion review role");
    const created = page.waitForResponse(response => response.url().endsWith("/api/platform/roles")
      && response.request().method() === "POST");
    await page.getByRole("button", { name: "Create role", exact: true }).click();
    const createdResponse = await created;
    expect(createdResponse.status()).toBe(201);
    const roleId = ((await createdResponse.json()) as { id: string }).id;
    await page.getByRole("region", { name: "Edit a custom role" })
      .getByRole("combobox", { name: "Custom role" }).selectOption({ label: roleName });
    await page.getByLabel("New role status").selectOption("INACTIVE");
    await page.getByLabel("Role status reason").fill("Retire disposable role");
    await page.getByLabel("Confirm this role status change").check();
    const retired = page.waitForResponse(response => response.url().endsWith(`/api/platform/roles/${roleId}/status`)
      && response.request().method() === "POST");
    await page.getByRole("button", { name: "Update role status" }).click();
    expect((await retired).status()).toBe(200);

    const deleteForm = page.getByRole("form", { name: `Delete ${roleName}` });
    await expect(deleteForm).toBeVisible();
    await deleteForm.getByLabel("Role deletion reason").fill("Disposable role verification finished");
    await deleteForm.getByLabel("Confirm permanent role deletion").check();
    const deleted = page.waitForResponse(response => response.url().endsWith(`/api/platform/roles/${roleId}`)
      && response.request().method() === "DELETE");
    await deleteForm.getByRole("button", { name: "Delete role" }).click();
    expect((await deleted).status()).toBe(204);
    await expect(page.getByRole("columnheader", { name: roleName }).first()).toHaveCount(0);
  } finally { receiver.cancel(); }
});

test("platform administrator can inspect Organisation-owned account membership", async ({ page }) => {
  const email = process.env.E2E_ADMIN_EMAIL;
  const password = process.env.E2E_ADMIN_PASSWORD;
  test.skip(!email || !password, "Requires the isolated development admin account.");

  await page.goto("/login");
  await page.getByLabel("Email", { exact: true }).fill(email!);
  await page.getByLabel("Password", { exact: true }).fill(password!);
  const receiver = receiveOtp(email!, Date.now() - 1000);
  try {
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
    await page.getByLabel("Verification code").fill(await receiver.code);
    const verified = page.waitForResponse(response => response.url().endsWith("/api/auth/verify-otp") && response.ok());
    await page.getByRole("button", { name: "Verify code" }).click();
    await verified;

    const search = await page.request.get(`/api/platform/users/search?query=${encodeURIComponent(email!)}&page=0&size=20`);
    expect(search.status()).toBe(200);
    const admin = ((await search.json()) as { content: { id: string; email: string }[] }).content
      .find(item => item.email === email);
    expect(admin).toBeDefined();
    const existing = await page.request.get(`/api/platform/organisations/memberships/by-user/${admin!.id}?page=0&size=20`);
    expect(existing.status()).toBe(200);
    const current = (await existing.json()) as { content: { organisationName: string;
      organisationType: string; membershipRole: string; status: string }[] };
    let expected = current.content[0];
    if (!expected) {
      const organisationName = `Membership review ${randomUUID().slice(0, 8)}`;
      const created = await page.request.post("/api/platform/organisations", {
        headers: { Origin: process.env.PLAYWRIGHT_BASE_URL ?? "http://127.0.0.1:3000" },
        data: { name: organisationName, organisationType: "SCHOOL" },
      });
      expect(created.status()).toBe(201);
      expected = { organisationName, organisationType: "SCHOOL", membershipRole: "ORG_ADMIN", status: "ACTIVE" };
    }
    await page.goto("/admin");
    await expect(page.getByRole("heading", { name: "User directory" })).toBeVisible();
    await page.getByLabel("Search users").fill(email!);
    await page.getByRole("button", { name: "Search", exact: true }).click();
    const account = page.getByRole("row").filter({ hasText: email! });
    await expect(account).toBeVisible();
    await account.getByRole("button", { name: "View permissions and manage" }).click();
    await expect(page.getByRole("list", { name: "Organisation memberships" }))
      .toContainText(`${expected.organisationName} (${expected.organisationType}) — ${expected.membershipRole}, ${expected.status}`);
  } finally { receiver.cancel(); }
});

test("platform administrator can page through account memberships", async ({ page, browser }) => {
  const email = process.env.E2E_ADMIN_EMAIL;
  const password = process.env.E2E_ADMIN_PASSWORD;
  test.skip(!email || !password, "Requires the isolated development admin account.");
  await page.goto("/login");
  await page.getByLabel("Email", { exact: true }).fill(email!);
  await page.getByLabel("Password", { exact: true }).fill(password!);
  const receiver = receiveOtp(email!, Date.now() - 1000);
  try {
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
    await page.getByLabel("Verification code").fill(await receiver.code);
    const verified = page.waitForResponse(response => response.url().endsWith("/api/auth/verify-otp") && response.ok());
    await page.getByRole("button", { name: "Verify code" }).click();
    await verified;
    const persisted = process.env.E2E_SEED_MEMBERSHIP_PAGES === "true";
    const target = persisted ? await provisionOrganisationCreator() : email!;
    const names: string[] = [];
    if (persisted) {
      const context = await browser.newContext();
      try {
        const creator = await context.newPage();
        await login(creator, target);
        for (let n = 1; n <= 21; n++) {
          const name = `Paging school ${randomUUID().slice(0, 8)}`;
          const created = await creator.request.post("/api/platform/organisations", {
            headers: { Origin: new URL(creator.url()).origin },
            data: { name, organisationType: "SCHOOL" },
          });
          expect(created.status(), `school ${n}`).toBe(201);
          names.push(name);
        }
      } finally { await context.close(); }
    } else await page.route("**/api/platform/organisations/memberships/by-user/**", async route => {
      const requestedPage = Number(new URL(route.request().url()).searchParams.get("page") ?? "0");
      await route.fulfill({ status: 200, contentType: "application/json", body: JSON.stringify({
        content: [{ membershipId: `00000000-0000-0000-0000-00000000000${requestedPage + 1}`,
          organisationId: `10000000-0000-0000-0000-00000000000${requestedPage + 1}`,
          organisationName: requestedPage === 0 ? "First School" : "Second School",
          organisationType: "SCHOOL", membershipRole: "ORG_ADMIN", status: "ACTIVE" }],
        totalElements: 2, page: requestedPage, totalPages: 2,
      }) });
    });
    await page.goto("/admin");
    await expect(page.getByRole("heading", { name: "User directory" })).toBeVisible();
    await page.getByLabel("Search users").fill(target);
    await page.getByRole("button", { name: "Search", exact: true }).click();
    await page.getByRole("row").filter({ hasText: target })
      .getByRole("button", { name: "View permissions and manage" }).click();
    const list = page.getByRole("list", { name: "Organisation memberships" });
    await expect(list.getByRole("listitem")).toHaveCount(persisted ? 20 : 1);
    const first = await list.innerText();
    if (!persisted) expect(first).toContain("First School");
    await page.getByRole("button", { name: "Next memberships" }).click();
    await expect(page.getByText(`Page 2 of 2 · ${persisted ? 21 : 2} memberships`)).toBeVisible();
    await expect(list.getByRole("listitem")).toHaveCount(1);
    if (persisted) {
      const both = first + await list.innerText();
      for (const name of names) expect(both).toContain(name);
    } else await expect(list).toContainText("Second School");
    await page.getByRole("button", { name: "Previous memberships" }).click();
    await expect(list).toHaveText(first, { useInnerText: true });
  } finally { receiver.cancel(); }
});
