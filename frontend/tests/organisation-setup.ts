import { randomUUID } from "node:crypto";
import { password } from "./auth-journey";
import { call, containerBaseUrl, loginWithOtp } from "./assessment-setup";

// Test-only arrangement, never application code: ORGANISATION:CREATE is granted through the real
// Authentication admin API (permission -> role -> assign), as for the other authoring authorities.
type Permission = { id: string; resource: string; action: string };
type Role = { id: string; roleName: string };

/** Creates one account (sign-in password shared with the UI helpers) holding ORGANISATION:CREATE. */
export async function provisionOrganisationCreator(): Promise<string> {
  return (await provisionOrganisationCreatorGrant()).email;
}

export async function provisionOrganisationCreatorGrant() {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: adminToken });
  const permission = permissions.find(item => item.resource === "ORGANISATION" && item.action === "CREATE")
    ?? await call<Permission>(base, "/api/v1/permissions", { token: adminToken,
      body: { resource: "ORGANISATION", action: "CREATE", description: "Create organisations" } });
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: adminToken });
  const roleId = roles.find(item => item.roleName === "ORGANISATION_CREATOR_E2E")?.id
    ?? (await call<Role>(base, "/api/v1/roles", { token: adminToken,
      body: { roleName: "ORGANISATION_CREATOR_E2E", description: "Playwright E2E organisation creator",
        status: "ACTIVE", permissionIds: [permission.id] } })).id;
  const email = `org-admin-${randomUUID()}@example.test`;
  const signup = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "School", lastName: "Admin", email, mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password, confirmPassword: password } });
  const grant = await call<{ id: string }>(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId: signup.id, roleId } });
  return { email, roleId, grantId: grant.id };
}

/** Creates one account (shared test password) holding only AUDIT:VIEW, as an operator would. */
export async function provisionAuditor(): Promise<string> {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: adminToken });
  const permission = permissions.find(item => item.resource === "AUDIT" && item.action === "VIEW")
    ?? await call<Permission>(base, "/api/v1/permissions", { token: adminToken,
      body: { resource: "AUDIT", action: "VIEW", description: "View audit records" } });
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: adminToken });
  const roleId = roles.find(item => item.roleName === "AUDITOR_E2E")?.id
    ?? (await call<Role>(base, "/api/v1/roles", { token: adminToken,
      body: { roleName: "AUDITOR_E2E", description: "Playwright E2E auditor", status: "ACTIVE",
        permissionIds: [permission.id] } })).id;
  const email = `auditor-${randomUUID()}@example.test`;
  const signup = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "Audit", lastName: "Viewer", email, mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password, confirmPassword: password } });
  await call(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId: signup.id, roleId } });
  return email;
}

/** Creates one account (shared test password) holding only LABORATORY:REVIEW, never publishing. */
export async function provisionLabReviewer(): Promise<string> {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: adminToken });
  const permission = permissions.find(item => item.resource === "LABORATORY" && item.action === "REVIEW")
    ?? await call<Permission>(base, "/api/v1/permissions", { token: adminToken,
      body: { resource: "LABORATORY", action: "REVIEW", description: "Review laboratory experiments" } });
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: adminToken });
  const roleId = roles.find(item => item.roleName === "LAB_REVIEWER_E2E")?.id
    ?? (await call<Role>(base, "/api/v1/roles", { token: adminToken,
      body: { roleName: "LAB_REVIEWER_E2E", description: "Playwright E2E laboratory reviewer", status: "ACTIVE",
        permissionIds: [permission.id] } })).id;
  const email = `lab-reviewer-${randomUUID()}@example.test`;
  const signup = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "Lab", lastName: "Reviewer", email, mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password, confirmPassword: password } });
  await call(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId: signup.id, roleId } });
  return email;
}
