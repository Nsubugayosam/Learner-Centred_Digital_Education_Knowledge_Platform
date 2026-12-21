import { expect, test, type Browser } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { password, signup } from "./auth-journey";

const mailpit = process.env.MAILPIT_URL ?? "http://127.0.0.1:8025/api/v1";
type Summary = { ID: string; Subject: string; To: { Address: string }[]; Created: string };

async function newestCode(email: string, after: number): Promise<string | null> {
  const search = await fetch(`${mailpit}/search?query=${encodeURIComponent(`to:"${email}"`)}`);
  const { messages } = await search.json() as { messages: Summary[] };
  const message = messages.find(item => item.Subject === "Your OpenLearning sign-in code"
    && Date.parse(item.Created) >= after);
  if (!message) return null;
  const body = await (await fetch(`${mailpit}/message/${message.ID}`)).json() as { Text: string };
  return /sign-in code is ([0-9]{6})/.exec(body.Text)?.[1] ?? null;
}

async function newestResetCode(email: string, after: number): Promise<string | null> {
  const search = await fetch(`${mailpit}/search?query=${encodeURIComponent(`to:"${email}"`)}`);
  const { messages } = await search.json() as { messages: Summary[] };
  const message = messages.find(item => item.Subject === "Your OpenLearning password reset code"
    && Date.parse(item.Created) >= after);
  if (!message) return null;
  const body = await (await fetch(`${mailpit}/message/${message.ID}`)).json() as { Text: string };
  return /password reset code is ([0-9]{6})/.exec(body.Text)?.[1] ?? null;
}

async function newestAccountMessage(email: string, after: number): Promise<string | null> {
  const search = await fetch(`${mailpit}/search?query=${encodeURIComponent(`to:"${email}"`)}`);
  const { messages } = await search.json() as { messages: Summary[] };
  const message = messages.find(item => item.Subject === "Your OpenLearning account"
    && Date.parse(item.Created) >= after);
  if (!message) return null;
  const body = await (await fetch(`${mailpit}/message/${message.ID}`)).json() as { Text: string };
  return body.Text;
}

async function resetAndSignIn(browser: Browser, email: string) {
  const newPassword = `Reset-${randomUUID()}-A9!`;
  const page = await (await browser.newContext()).newPage();
  await page.goto("/login");
  await page.getByRole("button", { name: "Forgot password?" }).click();
  await page.getByLabel("Email", { exact: true }).fill(email.toUpperCase());
  const started = Date.now() - 1000;
  await page.getByRole("button", { name: "Send reset code" }).click();
  await expect(page.getByRole("heading", { name: "Check your reset code" })).toBeVisible();
  await expect(page.getByRole("status")).toContainText("If this email is registered");

  let code: string | null = null;
  await expect.poll(async () => { code = await newestResetCode(email, started); return code; },
    { timeout: 30000, intervals: [1000] }).not.toBeNull();
  await page.getByLabel("Reset code").fill(code!);
  await page.getByRole("button", { name: "Verify reset code" }).click();
  await expect(page.getByRole("heading", { name: "Choose a new password" })).toBeVisible();

  await page.getByLabel("Password", { exact: true }).fill(newPassword);
  await page.getByLabel("Confirm password").fill(newPassword);
  await page.getByRole("button", { name: "Set new password" }).click();
  await expect(page.getByRole("status")).toContainText("Password set");
  await page.getByLabel("Password", { exact: true }).fill(newPassword);
  const signInStarted = Date.now() - 1000;
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
  code = null;
  await expect.poll(async () => { code = await newestCode(email, signInStarted); return code; },
    { timeout: 30000, intervals: [1000] }).not.toBeNull();
  await page.getByLabel("Verification code").fill(code!);
  await page.getByRole("button", { name: "Verify code" }).click();
  await expect(page).toHaveURL(/\/learn$/);
}

// Roadmap 88, CHG-060: the sign-in code really reaches a mailbox. A person signs in using only the
// emailed code, the way a real user would, with nothing read from Kafka.
test("a person signs in with the code from their email", async ({ browser }) => {
  const first = await (await browser.newContext()).newPage();
  const email = await signup(first, "emailed");

  const page = await (await browser.newContext()).newPage();
  await page.goto("/login");
  await page.getByLabel("Email", { exact: true }).fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  const started = Date.now() - 1000;
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();

  let code: string | null = null;
  await expect.poll(async () => { code = await newestCode(email, started); return code; },
    { timeout: 30000, intervals: [1000] }).not.toBeNull();
  await page.getByLabel("Verification code").fill(code!);
  await page.getByRole("button", { name: "Verify code" }).click();
  await expect(page).toHaveURL(/\/learn$/);
});

test("a person sets a new password with the code from their email", async ({ browser }) => {
  const accountPage = await (await browser.newContext()).newPage();
  const email = `reset-${randomUUID()}@example.test`;
  await accountPage.goto("/login");
  const crossOrigin = await accountPage.request.post("/api/auth/send-forgot-password-code", {
    headers: { Origin: "https://other-site.example" }, data: { email },
  });
  expect(crossOrigin.status()).toBe(403);
  await accountPage.getByRole("button", { name: "New here? Create an account" }).click();
  await accountPage.getByLabel("First name").fill("Reset");
  await accountPage.getByLabel("Last name").fill("Journey");
  await accountPage.getByLabel("Mobile number").fill(`+2567${Date.now().toString().slice(-8)}`);
  await accountPage.getByLabel("Email", { exact: true }).fill(email);
  await accountPage.getByLabel("Password", { exact: true }).fill(password);
  await accountPage.getByLabel("Confirm password").fill(password);
  const signupResponse = accountPage.waitForResponse(response => response.url().endsWith("/api/auth/signup"),
    { timeout: 45000 });
  await accountPage.getByRole("button", { name: "Create account", exact: true }).click();
  expect((await signupResponse).status()).toBe(201);
  await expect(accountPage.getByRole("status")).toContainText("Your account is ready");
  await resetAndSignIn(browser, email);
});

test("an admin-created person receives setup instructions and sets their password", async ({ browser, request }) => {
  const adminEmail = process.env.E2E_ADMIN_EMAIL;
  const adminPassword = process.env.E2E_ADMIN_PASSWORD;
  const gateway = process.env.E2E_GATEWAY_URL;
  test.skip(!adminEmail || !adminPassword || !gateway,
    "Requires an explicitly configured local admin account and gateway URL.");

  const otpStarted = Date.now() - 1000;
  const login = await request.post(`${gateway}/api/v1/auth/login`,
    { data: { email: adminEmail, password: adminPassword } });
  expect(login.status()).toBe(200);
  const { sessionId } = await login.json() as { sessionId: string };
  expect(sessionId).toBeTruthy();
  let code: string | null = null;
  await expect.poll(async () => { code = await newestCode(adminEmail!, otpStarted); return code; },
    { timeout: 30000, intervals: [1000] }).not.toBeNull();
  const verified = await request.post(`${gateway}/api/v1/auth/verify-otp`,
    { data: { sessionId, otp: code } });
  expect(verified.status()).toBe(200);
  const { token } = await verified.json() as { token: string };
  expect(token).toBeTruthy();

  const email = `admin-created-${randomUUID()}@example.test`;
  const welcomeStarted = Date.now() - 1000;
  const created = await request.post(`${gateway}/api/v1/auth/users`, {
    headers: { Authorization: `Bearer ${token}` },
    data: { username: email, email, firstName: "Admin", lastName: "Created",
      phoneNumber: `+2567${Date.now().toString().slice(-8)}`, roleName: "USER" },
  });
  expect(created.status()).toBe(201);
  let welcome: string | null = null;
  await expect.poll(async () => { welcome = await newestAccountMessage(email, welcomeStarted); return welcome; },
    { timeout: 30000, intervals: [1000] }).not.toBeNull();
  expect(welcome).toContain("Forgot password");
  expect(welcome).not.toContain("temporary password");
  await resetAndSignIn(browser, email);
});
