import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { call, containerBaseUrl, loginWithOtp } from "./assessment-setup";
import { login, password as learnerPassword } from "./auth-journey";

type UserPage = { content: { id: string; email: string; status: string }[] };
type Role = { id: string; roleName: string };
type Permission = { id: string; resource: string; action: string };

test("active session refresh enforces role and permission changes across Auth and Audit", async ({ page }) => {
  const admin = process.env.E2E_ADMIN_EMAIL;
  const secret = process.env.E2E_ADMIN_PASSWORD;
  test.skip(!admin || !secret, "Requires the isolated development administrator.");
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const token = await loginWithOtp(base, admin!, secret!);
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token });
  function view(resource: string) {
    const permission = permissions.find(p => p.resource === resource && p.action === "VIEW");
    if (!permission) throw new Error(`Missing ${resource}:VIEW fixture`);
    return permission.id;
  }
  const userView = view("USER");
  const both = [userView, view("AUDIT")];
  const email = `session-${randomUUID()}@example.test`;
  const user = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    email, firstName: "Session", lastName: "Review", mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password: learnerPassword, confirmPassword: learnerPassword,
  } });
  await login(page, email);
  const audit = "/api/platform/audit/events?limit=1";
  const stats = "/api/platform/users/stats";
  const check = async (path: string, status: number) => {
    expect((await page.request.get(path)).status(), path).toBe(status);
  };
  await check(audit, 403);
  await check(stats, 403);
  const role = await call<Role>(base, "/api/v1/roles", { token, body: {
    roleName: `SESSION_${randomUUID().replaceAll("-", "").toUpperCase()}`, permissionIds: both,
  } });
  const rolePath = `/api/v1/roles/${role.id}`;
  const setStatus = (status: string) => call(base, rolePath + "/status", {
    token, body: { status, reason: "Disposable active session verification" },
  });
  const changePermissions = (permissionIds: string[]) => call(base, rolePath, {
    method: "PUT", token, body: { roleName: role.roleName, permissionIds },
  });
  async function verifyChange(usersAllowed: boolean, auditAllowed: boolean) {
    // Direct requests use the browser cookies without the app's automatic retry.
    await check(audit, 401);
    await check(stats, 401);
    const refresh = page.waitForResponse(r => r.url().endsWith("/api/auth/refresh"));
    await page.goto("/admin");
    const response = await refresh;
    expect(response.status()).toBe(200);
    const body = await response.json();
    expect(body).not.toHaveProperty("token");
    expect(body).not.toHaveProperty("refreshToken");
    await expect(page.getByRole("heading", {
      name: usersAllowed ? "User directory" : "Administration access required",
    })).toBeVisible();
    await check(stats, usersAllowed ? 200 : 403);
    await check(audit, auditAllowed ? 200 : 403);
    if (usersAllowed) {
      const explorer = page.getByRole("region", { name: "Platform audit events" });
      if (auditAllowed) await expect(explorer.getByRole("table")).toBeVisible();
      else await expect(explorer.getByRole("alert")).toContainText("AUDIT:VIEW");
    }
    await check("/api/platform/auth/me/access", 200);
  }
  let grantPath: string | undefined;
  try {
    const grant = await call<{ id: string }>(base, "/api/v1/auth/user-roles", {
      token, body: { userId: user.id, roleId: role.id },
    });
    grantPath = `/api/v1/auth/user-roles/${grant.id}`;
    await verifyChange(true, true);
    await changePermissions([userView]);
    await verifyChange(true, false);
    await changePermissions(both);
    await verifyChange(true, true);
    await setStatus("INACTIVE");
    await verifyChange(false, false);
    await setStatus("ACTIVE");
    await verifyChange(true, true);
    await call(base, grantPath, { token, method: "DELETE" });
    grantPath = undefined;
    await verifyChange(false, false);
  } finally {
    if (grantPath) await call(base, grantPath, { token, method: "DELETE" });
    await setStatus("INACTIVE");
    await call(base, rolePath, { token, method: "DELETE", body: { reason: "Session verification finished" } });
  }
});

test("ordinary platform admin cannot create super admins or alter protected accounts", async ({ request }) => {
  const email = process.env.E2E_ORDINARY_ADMIN_EMAIL;
  const password = process.env.E2E_ORDINARY_ADMIN_PASSWORD;
  const superEmail = process.env.E2E_ADMIN_EMAIL;
  test.skip(!email || !password || !superEmail, "Requires isolated development admin accounts.");

  const base = containerBaseUrl("education-platform-gateway", 8080);
  const authBase = containerBaseUrl("education-platform-auth", 8081);
  const token = await loginWithOtp(base, email!, password!);
  const headers = { Authorization: `Bearer ${token}` };
  const find = async (address: string) => {
    const page = await call<UserPage>(base,
      `/api/v1/users/search?query=${encodeURIComponent(address)}`, { token });
    return page.content.find(user => user.email === address);
  };
  const superAdmin = await find(superEmail!);
  const ordinaryAdmin = await find(email!);
  expect(superAdmin?.id).toBeTruthy();
  expect(ordinaryAdmin?.id).toBeTruthy();

  const elevatedEmail = `forbidden-super-${randomUUID()}@example.test`;
  const elevated = await request.post(`${base}/api/v1/users`, { headers, data: {
    username: elevatedEmail, email: elevatedEmail, firstName: "Forbidden", lastName: "Grant",
    roleName: "SUPER_ADMIN",
  } });
  expect(elevated.status()).toBe(403);
  expect(await find(elevatedEmail)).toBeUndefined();

  const roles = await call<Role[]>(base, "/api/v1/roles", { token });
  const superRole = roles.find(role => role.roleName === "SUPER_ADMIN");
  expect(superRole?.id).toBeTruthy();
  expect((await request.post(`${authBase}/api/v1/auth/user-roles`, { headers,
    data: { userId: ordinaryAdmin!.id, roleId: superRole!.id } })).status()).toBe(403);
  expect((await request.post(`${base}/api/v1/roles`, { headers,
    data: { roleName: `FORBIDDEN_${randomUUID()}`, status: "ACTIVE" } })).status()).toBe(403);
  expect((await request.post(`${authBase}/api/v1/auth/permissions`, { headers,
    data: { resource: "FORBIDDEN", action: "MANAGE" } })).status()).toBe(403);

  expect((await request.put(`${base}/api/v1/users/${superAdmin!.id}`, { headers,
    data: { firstName: "Unauthorized" } })).status()).toBe(403);
  expect((await request.post(`${base}/api/v1/users/${superAdmin!.id}/status`, { headers,
    data: { status: "INACTIVE", reason: "Unauthorized" } })).status()).toBe(403);
  expect((await request.post(`${base}/api/v1/users/${ordinaryAdmin!.id}/status`, { headers,
    data: { status: "INACTIVE", reason: "Self change" } })).status()).toBe(403);
  expect((await find(superEmail!))?.status).toBe("ACTIVE");
});

test("role deactivation and revocation invalidate access tokens and protect super-admin grants", async ({ request }) => {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const authBase = containerBaseUrl("education-platform-auth", 8081);
  const superToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const headers = { Authorization: `Bearer ${superToken}` };
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: superToken });
  const viewPermission = permissions.find(item => item.resource === "USER" && item.action === "VIEW");
  expect(viewPermission?.id).toBeTruthy();
  const role = await call<Role>(base, "/api/v1/roles", { token: superToken, body: {
    roleName: `E2E_VIEWER_${randomUUID().replaceAll("-", "_").toUpperCase()}`,
    permissionIds: [viewPermission!.id],
  } });
  const email = `role-revoke-${randomUUID()}@example.test`;
  const password = "Password123!";
  const user = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "Role", lastName: "Revoke", email,
    mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password, confirmPassword: password,
  } });
  const grant = await call<{ id: string }>(authBase, "/api/v1/auth/user-roles", { token: superToken,
    body: { userId: user.id, roleId: role.id } });
  const grantedToken = await loginWithOtp(base, email, password);
  const before = await request.get(`${base}/api/v1/users/search?query=${encodeURIComponent(email)}`, {
    headers: { Authorization: `Bearer ${grantedToken}` },
  });
  expect(before.status()).toBe(200);

  expect((await request.post(`${base}/api/v1/roles/${role.id}/status`, { headers,
    data: { status: "INACTIVE", reason: "Verify access revocation" } })).status()).toBe(200);
  expect((await request.get(`${base}/api/v1/users/search?query=${encodeURIComponent(email)}`, {
    headers: { Authorization: `Bearer ${grantedToken}` },
  })).status()).toBe(401);
  expect((await request.post(`${base}/api/v1/roles/${role.id}/status`, { headers,
    data: { status: "ACTIVE", reason: "Restore disposable role" } })).status()).toBe(200);
  const reactivatedToken = await loginWithOtp(base, email, password);
  expect((await request.get(`${base}/api/v1/users/search?query=${encodeURIComponent(email)}`, {
    headers: { Authorization: `Bearer ${reactivatedToken}` },
  })).status()).toBe(200);

  expect((await request.delete(`${authBase}/api/v1/auth/user-roles/${grant.id}`, { headers })).status()).toBe(204);
  const after = await request.get(`${base}/api/v1/users/search?query=${encodeURIComponent(email)}`, {
    headers: { Authorization: `Bearer ${reactivatedToken}` },
  });
  expect(after.status()).toBe(401);

  const superGrants = await call<{ id: string; roleId: string }[]>(authBase,
    `/api/v1/auth/user-roles/user/${user.id}`, { token: superToken });
  expect(superGrants.some(item => item.id === grant.id)).toBe(false);
  const superAccount = await call<UserPage>(base,
    "/api/v1/users/search?query=super.admin1%40example.com", { token: superToken });
  const superId = superAccount.content.find(item => item.email === "super.admin1@example.com")?.id;
  expect(superId).toBeTruthy();
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: superToken });
  const superRole = roles.find(item => item.roleName === "SUPER_ADMIN");
  const protectedGrants = await call<{ id: string; roleId: string }[]>(authBase,
    `/api/v1/auth/user-roles/user/${superId}`, { token: superToken });
  const protectedGrant = protectedGrants.find(item => item.roleId === superRole?.id);
  expect(protectedGrant?.id).toBeTruthy();
  expect((await request.delete(`${authBase}/api/v1/auth/user-roles/${protectedGrant!.id}`, { headers })).status()).toBe(403);
});
