import { expect, test } from "@playwright/test";
import { login, signup } from "./auth-journey";
import { provisionLabReviewer } from "./organisation-setup";

const headers = { Origin: "http://127.0.0.1:3000" };
const draftExperiment = "60000000-0000-0000-0000-000000000001";
const draftVersion = "60000000-0000-0000-0000-000000000101";

// Roadmap 101 and 105, LAB-SR series (CHG-061). The titration is an unreviewed DRAFT, so this runs
// it only as a reviewer's trial and never advances or publishes it. The learner's journey on a
// published experiment is covered by service tests until a real scientific review has happened.
test("a reviewer runs the draft titration on the bench, and the server decides every outcome", async ({ page }) => {
  await login(page, await provisionLabReviewer());
  await page.goto("/laboratory");
  const review = page.getByRole("article", { name: /Review Find the concentration of an acid/ });
  await expect(review).toContainText("Draft");
  await expect(review.getByRole("link", { name: "Concept 1" }))
    .toHaveAttribute("href", "/concepts/30000000-0000-0000-0000-000000000102");
  await review.getByRole("button", { name: "Try this as a reviewer" }).click();
  await expect(page).toHaveURL(/\/laboratory\/attempts\//);
  await expect(page.getByText("Reviewer trial run")).toBeVisible();
  await expect(page.getByRole("heading", { name: "Find the concentration of an acid by titration" })).toBeVisible();
  await expect(page.getByRole("list", { name: "Procedure" })).toContainText("phenolphthalein");
  await expect(page.getByRole("region", { name: "Before you start" })).toContainText("eye protection");
  await expect(page.getByRole("region", { name: "Before you start" }).getByRole("link", { name: "Concept 1" }))
    .toHaveAttribute("href", "/concepts/30000000-0000-0000-0000-000000000102");

  const instruments = page.getByRole("list", { name: "Instruments" });
  await expect(instruments).toContainText("pH meter: 1.00");
  await expect(instruments).toContainText("concentration unknown");
  const volume = page.getByLabel("Volume to add (mL)");
  const add = page.getByRole("button", { name: "Add from burette" });

  // Before the indicator there is no colour change, whatever the pH.
  await volume.fill("24.95");
  await add.click();
  await expect(instruments).toContainText("Burette reading: 24.95 mL");
  await expect(instruments).toContainText("pH meter: 4.00");
  await page.getByRole("button", { name: "Add indicator" }).click();
  await expect(instruments).toContainText("Solution colour: colourless");

  // A burette cannot deliver this volume: the model refuses and nothing changes.
  await volume.fill("0.07");
  await add.click();
  await expect(page.getByText("This simulation adds base in 0.05 mL steps")).toBeVisible();
  await expect(instruments).toContainText("Burette reading: 24.95 mL");

  // One drop past equivalence reaches the end point.
  await volume.fill("0.10");
  await add.click();
  await expect(instruments).toContainText("Burette reading: 25.05 mL");
  await expect(instruments).toContainText("Solution colour: pale pink");
  await expect(page.getByRole("img", { name: /Burette reads 25.05 millilitres/ })).toBeVisible();

  await page.getByLabel("Titre (mL)").fill("25.05");
  await page.getByRole("button", { name: "Record titre" }).click();
  await expect(page.getByRole("list", { name: "Measurements" })).toContainText("25.05 mL");
  await page.getByLabel("What did you observe?").fill("It stayed pale pink after swirling.");
  await page.getByRole("button", { name: "Save observation" }).click();
  await expect(page.getByRole("list", { name: "Observations" })).toContainText("pale pink");
  await page.getByLabel("Calculations and analysis").fill("c1 * 25.00 = 0.100 * 25.05 -> 0.1002 mol/L");
  await page.getByLabel("Reflection").fill("Adding drop by drop near 25 mL prevented overshooting.");
  await page.getByRole("button", { name: "Save notebook notes" }).click();
  await expect(page.getByText("0.1002 mol/L")).toBeVisible();
  await expect(page.getByText("prevented overshooting")).toBeVisible();
  await page.getByLabel("Your conclusion").fill("The acid is about 0.10 mol/L.");
  await page.getByRole("button", { name: "Finish experiment" }).click();
  await expect(page.getByRole("status")).toContainText("Experiment finished");
  await expect(page.getByText("0.1002 mol/L")).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("a reviewer runs the draft flame test, where poor technique has a visible consequence", async ({ page }) => {
  await login(page, await provisionLabReviewer());
  await page.goto("/laboratory");
  const review = page.getByRole("article", { name: /Review Identify metal ions with a flame test/ });
  await expect(review).toContainText("Draft");
  await review.getByRole("button", { name: "Try this as a reviewer" }).click();
  await expect(page).toHaveURL(/\/laboratory\/attempts\//);
  await expect(page.getByRole("heading", { name: "Identify metal ions with a flame test" })).toBeVisible();

  // No reading is asked for, and a sample is only ever described by its colour.
  await expect(page.getByRole("button", { name: /^Record/ })).toHaveCount(0);
  const instruments = page.getByRole("list", { name: "Instruments" });
  const samples = page.getByRole("list", { name: "Samples" });
  await expect(instruments).toContainText("Wire loop: not clean");

  // The loop starts unclean: the test still runs, but the flame is mixed and it does not count.
  await page.getByRole("button", { name: "Test sample A" }).click();
  await expect(samples).toContainText("Sample A: mixed colours");
  await expect(page.getByRole("list", { name: "Still to do" })).toContainText("Test sample A on a clean loop.");

  for (const [sample, colour] of [["A", "lilac"], ["B", "green"], ["C", "yellow"], ["D", "orange-red"]]) {
    await page.getByRole("button", { name: "Clean the loop" }).click();
    await expect(instruments).toContainText("Wire loop: clean");
    await page.getByRole("button", { name: `Test sample ${sample}` }).click();
    await expect(samples).toContainText(`Sample ${sample}: ${colour}`);
    await expect(page.getByRole("img", { name: `The flame shows ${colour}.` })).toBeVisible();
  }
  await page.getByLabel("What did you observe?").fill("Each sample gave its own colour.");
  await page.getByRole("button", { name: "Save observation" }).click();
  await expect(page.getByRole("list", { name: "Still to do" })).toHaveCount(0);
  await page.getByLabel("Your conclusion").fill("A is potassium, B copper, C sodium, D calcium.");
  await page.getByRole("button", { name: "Finish experiment" }).click();
  await expect(page.getByRole("status")).toContainText("Experiment finished");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("a reviewer follows the draft neutralisation to its temperature peak", async ({ page }) => {
  await login(page, await provisionLabReviewer());
  await page.goto("/laboratory");
  const review = page.getByRole("article", { name: /Review Follow the temperature change in a neutralisation/ });
  await review.getByRole("button", { name: "Try this as a reviewer" }).click();
  await expect(page).toHaveURL(/\/laboratory\/attempts\//);
  const instruments = page.getByRole("list", { name: "Instruments" });
  await expect(instruments).toContainText("Thermometer: 21.0 °C");
  await expect(instruments).toContainText("concentration unknown");

  // Only whole millilitres can be added: the model refuses anything else and nothing changes.
  const volume = page.getByLabel("Volume to add (mL)");
  const add = page.getByRole("button", { name: "Add base" });
  await volume.fill("1.5");
  await add.click();
  await expect(page.getByText("Add a whole number of millilitres")).toBeVisible();
  await expect(instruments).toContainText("Base added: 0 mL");

  await volume.fill("25");
  await add.click();
  await expect(instruments).toContainText("Thermometer: 27.8 °C");
  await expect(page.getByRole("list", { name: "Still to do" })).toContainText("started to fall");
  await volume.fill("5");
  await add.click();
  await expect(instruments).toContainText("Thermometer: 27.2 °C");
  await expect(page.getByRole("table", { name: "Readings" })).toContainText("27.8");
  await expect(page.getByRole("img", { name: "The thermometer reads 27.2 degrees Celsius." })).toBeVisible();

  await page.getByLabel("Highest temperature (°C)").fill("27.8");
  await page.getByRole("button", { name: "Record highest temperature" }).click();
  await expect(page.getByRole("list", { name: "Measurements" })).toContainText("Highest temperature: 27.8 °C");
  await page.getByLabel("What did you observe?").fill("It rose, then fell after 25 mL.");
  await page.getByRole("button", { name: "Save observation" }).click();
  await page.getByLabel("Your conclusion").fill("The acid is about 1.0 mol/L.");
  await page.getByRole("button", { name: "Finish experiment" }).click();
  await expect(page.getByRole("status")).toContainText("Experiment finished");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

// CHG-065 / ADR 0008. Works with or without a live model (as phase-05 does): either a real answer
// or an honest degraded one, and what the learner sees must match what the server actually returned.
test("the bench explains what the scientific model produced, without claiming authority", async ({ page }) => {
  await login(page, await provisionLabReviewer());
  await page.goto("/laboratory");
  await page.getByRole("article", { name: /Review Find the concentration of an acid/ })
    .getByRole("button", { name: "Try this as a reviewer" }).click();
  await expect(page).toHaveURL(/\/laboratory\/attempts\//);
  await page.getByRole("button", { name: "Add indicator" }).click();
  await page.getByLabel("Volume to add (mL)").fill("25.05");
  await page.getByRole("button", { name: "Add from burette" }).click();
  await expect(page.getByRole("list", { name: "Instruments" })).toContainText("pale pink");

  const ask = page.getByRole("region", { name: "Ask about this experiment" });
  await expect(ask).toContainText("It can make mistakes");
  await ask.getByLabel("Your question").fill("Why did the colour change?");
  const asked = page.waitForResponse(response => response.request().method() === "POST"
    && /\/laboratory\/attempts\/[0-9a-fA-F-]{36}\/explain$/.test(response.url()), { timeout: 120000 });
  await ask.getByRole("button", { name: "Ask" }).click();

  const response = await asked;
  expect(response.status()).toBe(200);
  const body = await response.json();
  expect(["GROUNDED", "INSUFFICIENT_CONTEXT"]).toContain(body.groundingStatus);
  const shown = page.getByRole("status", { name: "Explanation" });
  await expect(shown).toBeVisible({ timeout: 120000 });
  await expect(shown).toContainText(body.response.slice(0, 60));
  await expect(shown).toContainText("not a marker");
  // Asking changes nothing: the apparatus still shows exactly what the model decided.
  await expect(page.getByRole("list", { name: "Instruments" })).toContainText("Burette reading: 25.05 mL");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("a learner cannot see or start an unreviewed experiment, or use governance", async ({ page }) => {
  await signup(page, "lab-learner");
  // Curated Chemistry Foundations curriculum concepts exist and are browsable (CHG-071 / RISK-028).
  const conceptRes = await page.request.get("/api/platform/curriculum/concepts/30000000-0000-0000-0000-000000000102");
  expect(conceptRes.status()).toBe(200);
  expect(await conceptRes.json()).toMatchObject({
    id: "30000000-0000-0000-0000-000000000102",
    subjectId: "20000000-0000-0000-0000-000000000002",
    name: "Acid-base titration",
    status: "PUBLISHED",
  });
  await page.goto("/laboratory");
  await expect(page.getByRole("region", { name: "Experiments", exact: true })).toContainText("No experiments are available yet");
  await page.getByLabel("Subject").selectOption("CHEMISTRY");
  await page.getByLabel("Search experiments").fill("titration");
  await page.getByRole("button", { name: "Filter catalogue" }).click();
  await expect(page.getByRole("region", { name: "Experiments", exact: true })).toContainText("No experiments are available yet");
  await expect(page.getByRole("region", { name: "Experiments for review" })).toHaveCount(0);
  expect((await page.request.get("/api/platform/laboratory/attempts")).status()).toBe(200);
  expect(await (await page.request.get("/api/platform/laboratory/attempts")).json()).toEqual([]);
  for (const experiment of [draftExperiment, "60000000-0000-0000-0000-000000000002", "60000000-0000-0000-0000-000000000003"]) {
    expect((await page.request.get(`/api/platform/laboratory/experiments/${experiment}`)).status()).toBe(404);
  }
  expect((await page.request.post(`/api/platform/laboratory/experiments/${draftExperiment}/attempts`,
    { headers, data: {} })).status()).toBe(404);
  expect((await page.request.get("/api/platform/laboratory/governance/versions")).status()).toBe(403);
  expect((await page.request.post(`/api/platform/laboratory/attempts/${draftVersion}/explain`,
    { headers, data: { question: "tell me" } })).status()).toBe(404);
  expect((await page.request.post(`/api/platform/laboratory/attempts/${draftVersion}/notebook`,
    { headers, data: { analysis: "notes" } })).status()).toBe(404);
  expect((await page.request.post(`/api/platform/laboratory/governance/versions/${draftVersion}/transitions`,
    { headers, data: { toStatus: "REVIEW", notes: "not allowed" } })).status()).toBe(403);
  expect((await page.request.post(`/api/platform/laboratory/governance/versions/${draftVersion}/attempts`,
    { headers, data: {} })).status()).toBe(403);
});

test("laboratory proxy routes are exact and still require authentication and origin", async ({ request }) => {
  const id = "00000000-0000-4000-8000-000000000000";
  expect((await request.get("/api/platform/laboratory/experiments")).status()).toBe(401);
  expect((await request.post(`/api/platform/laboratory/attempts/${id}/actions`, {
    headers: { Origin: "https://untrusted.example.test" }, data: {} })).status()).toBe(403);
  expect((await request.delete(`/api/platform/laboratory/attempts/${id}`)).status()).toBe(404);
  expect((await request.get("/api/platform/laboratory/authoring")).status()).toBe(404);
});
