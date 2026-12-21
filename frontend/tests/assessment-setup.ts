import { execFileSync } from "node:child_process";
import { randomUUID } from "node:crypto";
import { password as sharedPassword } from "./auth-journey";
import { receiveOtp } from "./otp-receiver";

// Test-only arrangement, never application code. No authoring UI exists yet (CHG-021/022), so a
// published assessment is provisioned directly against the real Gateway/Authentication APIs,
// exactly mirroring the documented admin workflow (create permission -> role -> assign -> author).
// The host-mapped Gateway port is discovered at runtime so this never hardcodes an environment-
// specific value; every call below exercises the real backend, nothing is stubbed or mocked.

export function selectedContainer(container: string): string {
  const project = process.env.E2E_COMPOSE_PROJECT;
  return project && /^education-[a-z0-9-]+$/.test(project)
    ? container.replace(/^education-platform-/, `${project}-`) : container;
}

export function containerBaseUrl(container: string, containerPort: number): string {
  const mapping = execFileSync("docker", ["port", selectedContainer(container), String(containerPort)],
    { windowsHide: true }).toString().trim().split("\n")[0];
  const port = mapping.split(":").pop();
  return `http://127.0.0.1:${port}`;
}

export async function call<T>(base: string, path: string, options: { method?: string; token?: string; body?: unknown } = {}): Promise<T> {
  const response = await fetch(`${base}${path}`, {
    method: options.method ?? (options.body ? "POST" : "GET"),
    headers: { "Content-Type": "application/json",
      ...(options.token ? { Authorization: `Bearer ${options.token}` } : {}) },
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  });
  const text = await response.text();
  if (!response.ok) throw new Error(`${options.method ?? "GET"} ${path} -> ${response.status}: ${text}`);
  return (text ? JSON.parse(text) : undefined) as T;
}

export async function loginWithOtp(base: string, email: string, password: string): Promise<string> {
  const since = Date.now() - 1000;
  const login = await call<{ sessionId: string }>(base, "/api/v1/auth/login", { body: { email, password } });
  const receiver = receiveOtp(email, since);
  try {
    const otp = await receiver.code;
    const verified = await call<{ token: string }>(base, "/api/v1/auth/verify-otp",
      { body: { sessionId: login.sessionId, otp } });
    return verified.token;
  } finally { receiver.cancel(); }
}

async function assessmentCreateRoleId(base: string, adminToken: string): Promise<string> {
  type Permission = { id: string; resource: string; action: string };
  type Role = { id: string; roleName: string };
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: adminToken });
  let permission = permissions.find(item => item.resource === "ASSESSMENT" && item.action === "CREATE");
  if (!permission) permission = await call<Permission>(base, "/api/v1/permissions", { token: adminToken,
    body: { resource: "ASSESSMENT", action: "CREATE", description: "Playwright E2E: assessment authoring" } });
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: adminToken });
  const existing = roles.find(item => item.roleName === "ASSESSMENT_AUTHOR_E2E");
  if (existing) return existing.id;
  const role = await call<Role>(base, "/api/v1/roles", { token: adminToken,
    body: { roleName: "ASSESSMENT_AUTHOR_E2E", description: "Playwright E2E author role",
      status: "ACTIVE", permissionIds: [permission.id] } });
  return role.id;
}

/** Creates one author account, grants it ASSESSMENT:CREATE, then creates and publishes one
 *  single-question NUMERIC QUIZ. Returns the published assessment id, its question's expected
 *  answer, and the author's bearer token (for negative-path assertions only). */
export async function provisionPublishedAssessment(title: string, expectedAnswer: string,
  conceptId = "30000000-0000-0000-0000-000000000002") {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const roleId = await assessmentCreateRoleId(base, adminToken);

  const authorEmail = `assessment-author-${randomUUID()}@example.test`;
  const authorPassword = `Test-${randomUUID()}-A9!`;
  const signup = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "Assessment", lastName: "Author", email: authorEmail,
    mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password: authorPassword, confirmPassword: authorPassword } });
  // user-roles is not Gateway-routed (see authentication-service's own AuthController); calling
  // it directly mirrors the documented admin workflow exactly as performed manually for CHG-018.
  const authBase = containerBaseUrl("education-platform-auth", 8081);
  await call(authBase, "/api/v1/auth/user-roles", { token: adminToken, body: { userId: signup.id, roleId } });
  const authorToken = await loginWithOtp(base, authorEmail, authorPassword);

  type Question = { id: string };
  const question = await call<Question>(base, "/api/v1/assessments/questions", { token: authorToken,
    body: { questionType: "NUMERIC", conceptId,
      prompt: "What is 8 + 9?", expectedAnswer, explanation: "Simple addition." } });
  type Assessment = { id: string };
  const assessment = await call<Assessment>(base, "/api/v1/assessments", { token: authorToken,
    body: { title, assessmentType: "QUIZ" } });
  await call(base, `/api/v1/assessments/${assessment.id}/items`, { token: authorToken,
    body: { questionId: question.id } });
  await call(base, `/api/v1/assessments/${assessment.id}/publish`, { token: authorToken, body: {} });
  return { assessmentId: assessment.id, authorToken };
}

/** An account holding ASSESSMENT:CREATE (and nothing else yet) that signs in with the shared test
 *  password. Sign in only after granting any further roles, so the token carries all of them. */
export async function provisionAuthor(): Promise<{ email: string; userId: string }> {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const roleId = await assessmentCreateRoleId(base, adminToken);
  const email = `scoped-author-${randomUUID()}@example.test`;
  const signup = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "Class", lastName: "Teacher", email, mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password: sharedPassword, confirmPassword: sharedPassword } });
  await call(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId: signup.id, roleId } });
  return { email, userId: signup.id };
}
