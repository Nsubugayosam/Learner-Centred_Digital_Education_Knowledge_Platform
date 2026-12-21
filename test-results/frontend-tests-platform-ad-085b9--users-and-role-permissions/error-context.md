# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: frontend\tests\platform-admin.spec.ts >> platform administrator can inspect real users and role permissions
- Location: frontend\tests\platform-admin.spec.ts:27:5

# Error details

```
Error: page.goto: Protocol error (Page.navigate): Cannot navigate to invalid URL
Call log:
  - navigating to "/login", waiting until "load"

```

# Test source

```ts
  1  | import { expect, test } from "@playwright/test";
  2  | import { receiveOtp } from "./otp-receiver";
  3  | 
  4  | test("admin proxy permits only read operations and never opens role mutations", async ({ request }) => {
  5  |   for (const path of ["users/stats", "users/search", "roles", "permissions",
  6  |     "auth/role-permissions"]) {
  7  |     const response = await request.post(`/api/platform/${path}`, {
  8  |       headers: { origin: "http://127.0.0.1:3000" }, data: {},
  9  |     });
  10 |     expect(response.status(), `POST ${path}`).toBe(404);
  11 |   }
  12 |   const forbidden = await request.get("/api/platform/auth/users");
  13 |   expect(forbidden.status()).toBe(404);
  14 | });
  15 | 
  16 | test("anonymous visitor cannot read platform administration data", async ({ request, page }) => {
  17 |   for (const path of ["users/stats", "users/search", "roles", "permissions",
  18 |     "auth/role-permissions"]) {
  19 |     const response = await request.get(`/api/platform/${path}`);
  20 |     expect([401, 403], `GET ${path}`).toContain(response.status());
  21 |   }
  22 |   await page.goto("/admin");
  23 |   await expect(page.getByRole("heading", { name: "Administration access required" })).toBeVisible();
  24 |   await expect(page.getByRole("heading", { name: "User directory" })).toHaveCount(0);
  25 | });
  26 | 
  27 | test("platform administrator can inspect real users and role permissions", async ({ page }) => {
  28 |   const email = process.env.E2E_ADMIN_EMAIL;
  29 |   const password = process.env.E2E_ADMIN_PASSWORD;
  30 |   test.skip(!email || !password, "Requires the isolated development admin account.");
  31 | 
> 32 |   await page.goto("/login");
     |              ^ Error: page.goto: Protocol error (Page.navigate): Cannot navigate to invalid URL
  33 |   await page.getByLabel("Email", { exact: true }).fill(email!);
  34 |   await page.getByLabel("Password", { exact: true }).fill(password!);
  35 |   const receiver = receiveOtp(email!, Date.now() - 1000);
  36 |   try {
  37 |     await page.getByRole("button", { name: "Sign in", exact: true }).click();
  38 |     await expect(page.getByRole("heading", { name: "Check your code" })).toBeVisible();
  39 |     await page.getByLabel("Verification code").fill(await receiver.code);
  40 |     await page.getByRole("button", { name: "Verify code" }).click();
  41 |     await page.goto("/admin");
  42 |     await expect(page.getByRole("heading", { name: "User directory" })).toBeVisible();
  43 |     await expect(page.getByText(/matching accounts/)).toBeVisible();
  44 |     await expect(page.getByRole("heading", { name: "Role and permission matrix" })).toBeVisible();
  45 |     await expect(page.getByRole("button", { name: "View permissions" }).first()).toBeVisible();
  46 |     await page.getByRole("button", { name: "View permissions" }).first().click();
  47 |     await expect(page.getByRole("heading", { name: /effective permissions/ })).toBeVisible();
  48 |   } finally {
  49 |     receiver.cancel();
  50 |   }
  51 | });
  52 | 
```