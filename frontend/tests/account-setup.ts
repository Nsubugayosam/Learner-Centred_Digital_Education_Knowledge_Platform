import { expect, type Browser } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { receiveOtp } from "./otp-receiver";

const mailpit = process.env.MAILPIT_URL ?? "http://127.0.0.1:8025/api/v1";

async function messageText(email: string, subject: string, since: number): Promise<string | null> {
  const response = await fetch(`${mailpit}/search?query=${encodeURIComponent(`to:"${email}"`)}`);
  if (!response.ok) return null;
  const { messages } = await response.json() as { messages: {
    ID: string; Subject: string; Created: string;
  }[] };
  const message = messages.find(item => item.Subject === subject && Date.parse(item.Created) >= since);
  if (!message) return null;
  const detail = await fetch(`${mailpit}/message/${message.ID}`);
  if (!detail.ok) return null;
  return ((await detail.json()) as { Text: string }).Text;
}

export async function completeCreatedAccountSetup(browser: Browser, email: string, since: number) {
  let welcome: string | null = null;
  await expect.poll(async () => {
    welcome = await messageText(email, "Your OpenLearning account", since);
    return welcome;
  }, { timeout: 30000, intervals: [1000] }).not.toBeNull();
  expect(welcome).toContain("Forgot password");
  expect(welcome).not.toContain("temporary password");

  const page = await (await browser.newContext()).newPage();
  try {
    const newPassword = `Setup-${randomUUID()}-A9!`;
    await page.goto("/login");
    await page.getByRole("button", { name: "Forgot password?" }).click();
    await page.getByLabel("Email", { exact: true }).fill(email);
    const resetStarted = Date.now() - 1000;
    await page.getByRole("button", { name: "Send reset code" }).click();
    await expect(page.getByRole("heading", { name: "Check your reset code" })).toBeVisible();
    let resetMail: string | null = null;
    await expect.poll(async () => {
      resetMail = await messageText(email, "Your OpenLearning password reset code", resetStarted);
      return resetMail;
    }, { timeout: 30000, intervals: [1000] }).not.toBeNull();
    const resetCode = /password reset code is ([0-9]{6})/.exec(resetMail!)?.[1];
    expect(resetCode).toMatch(/^[0-9]{6}$/);
    await page.getByLabel("Reset code").fill(resetCode!);
    await page.getByRole("button", { name: "Verify reset code" }).click();
    await expect(page.getByRole("heading", { name: "Choose a new password" })).toBeVisible();
    await page.getByLabel("Password", { exact: true }).fill(newPassword);
    await page.getByLabel("Confirm password").fill(newPassword);
    await page.getByRole("button", { name: "Set new password" }).click();
    await expect(page.getByRole("status")).toContainText("Password set");

    await page.getByLabel("Password", { exact: true }).fill(newPassword);
    const receiver = receiveOtp(email, Date.now() - 1000);
    try {
      await page.getByRole("button", { name: "Sign in", exact: true }).click();
      await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
      await page.getByLabel("Verification code").fill(await receiver.code);
      const verified = page.waitForResponse(response =>
        response.url().endsWith("/api/auth/verify-otp") && response.ok());
      await page.getByRole("button", { name: "Verify code" }).click();
      await verified;
      await expect(page).toHaveURL(/\/learn$/);
    } finally { receiver.cancel(); }
  } finally { await page.context().close(); }
}
