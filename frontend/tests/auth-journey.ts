import { expect, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { receiveOtp } from "./otp-receiver";
export const password = `Test-${randomUUID()}-A9!`;
export async function login(page: Page, email: string) {
  await page.goto("/login");
  await page.getByLabel("Email", { exact: true }).fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  const receiver = receiveOtp(email, Date.now() - 1000);
  try {
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
    await page.getByLabel("Verification code").fill(await receiver.code);
    const verification = page.waitForResponse(response => response.url().endsWith("/api/auth/verify-otp"));
    await page.getByRole("button", { name: "Verify code" }).click();
    const response = await verification;
    expect(response.status()).toBe(200);
    const data = await response.json();
    expect(data).not.toHaveProperty("token"); expect(data).not.toHaveProperty("refreshToken");
    await expect(page).toHaveURL(/\/learn$/);
  } finally { receiver.cancel(); }
}

export async function signup(page: Page, prefix = "phase1") {
  const id = randomUUID(); const email = `${prefix}-${id}@example.test`;
  await page.goto("/login");
  await page.getByRole("button", { name: "New here? Create an account" }).click();
  await page.getByLabel("First name").fill("Independent");
  await page.getByLabel("Last name").fill("Learner");
  await page.getByLabel("Mobile number").fill(`+2567${Date.now().toString().slice(-8)}`);
  await page.getByLabel("Email", { exact: true }).fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByLabel("Confirm password").fill(password);
  await page.getByRole("button", { name: "Create account", exact: true }).click();
  await expect(page.getByRole("status")).toContainText("Your account is ready");
  await login(page, email);
  await page.getByRole("button", { name: "Create learner profile" }).click();
  await expect(page.getByText("Your learner profile is ready")).toBeVisible();
  await expect.poll(async () => (await page.request.get("/api/platform/library/bookmarks")).status(), { timeout: 45000 }).toBe(200);
  return email;
}
