import { defineConfig, devices } from "@playwright/test";
export default defineConfig({
  testDir: "./tests", fullyParallel: false, workers: 1, timeout: 180000,
  expect: { timeout: 20000 }, reporter: [["list"], ["html", { open: "never" }]],
  use: { baseURL: process.env.PLAYWRIGHT_BASE_URL ?? "http://127.0.0.1:3000", trace: "off", screenshot: "only-on-failure", video: "off" },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } },
    { name: "mobile-chromium", use: { ...devices["Pixel 7"] } }],
  webServer: process.env.PLAYWRIGHT_EXTERNAL_SERVER ? undefined : {
    command: "npm run start", url: "http://127.0.0.1:3000", reuseExistingServer: !process.env.CI,
    env: { SESSION_COOKIE_SECURE: "false", GATEWAY_URL: "http://127.0.0.1:8080", PUBLIC_ORIGIN: "http://127.0.0.1:3000" }, timeout: 60000,
  },
});
