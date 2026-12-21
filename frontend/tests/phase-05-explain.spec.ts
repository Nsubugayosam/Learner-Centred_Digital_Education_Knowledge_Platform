import { expect, test } from "@playwright/test";
import { execFileSync } from "node:child_process";
import { signup } from "./auth-journey";

const conceptId = "30000000-0000-0000-0000-000000000002";
const resourceId = "40000000-0000-0000-0000-000000000001";

// Works with any AI_PROVIDER (ADR 0006): with a working model the answer is GROUNDED and cites
// sources; without one (none, missing key, unreachable) it degrades honestly with no sources.
// Either way the status and what the learner sees must agree.
function expectGroundedOrHonest(body: { groundingStatus: string; sources?: unknown[] }) {
  expect(["GROUNDED", "INSUFFICIENT_CONTEXT"]).toContain(body.groundingStatus);
  if (body.groundingStatus === "GROUNDED") expect(body.sources?.length ?? 0).toBeGreaterThan(0);
  else expect(body.sources ?? []).toEqual([]);
}

test("independent learner can ask AI to explain a concept, grounded in approved sources or honestly degraded", async ({ page }, testInfo) => {
  await signup(page, "explain");
  await page.goto(`/concepts/${conceptId}`);
  await expect(page.getByRole("heading", { name: "Ask AI to explain", exact: true })).toBeVisible();

  const panel = page.getByRole("region", { name: "Ask AI to explain" });
  await panel.getByLabel("Your question").fill("Why do you solve for x this way?");
  const asked = page.waitForResponse(response => response.url().endsWith("/ai/explain")
    && response.request().method() === "POST");
  await panel.getByRole("button", { name: "Ask AI", exact: true }).click();
  const response = await asked;
  expect(response.status()).toBe(200);
  const body = await response.json();

  expectGroundedOrHonest(body);
  const shown = panel.getByRole("status", { name: "AI explanation" });
  await expect(shown).toContainText(body.response.slice(0, 60));
  if (body.groundingStatus === "GROUNDED") {
    await expect(panel.getByText("Sources:", { exact: true })).toBeVisible();
    await expect(shown).toContainText(body.sources[0].title);
  } else {
    await expect(panel.getByText("Sources:", { exact: true })).not.toBeVisible();
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath("explain.png"), fullPage: true });
});

test("learner can switch to Simplify/Example modes and the request carries the chosen mode", async ({ page }) => {
  await signup(page, "explain-mode");
  await page.goto(`/concepts/${conceptId}`);
  const panel = page.getByRole("region", { name: "Ask AI to explain" });

  await panel.getByLabel("How would you like help?").selectOption("SIMPLIFY");
  await panel.getByLabel("Your question").fill("Explain this more simply please.");
  const simplifyAsked = page.waitForResponse(response => response.url().endsWith("/ai/explain")
    && response.request().method() === "POST");
  await panel.getByRole("button", { name: "Ask AI", exact: true }).click();
  const simplifyResponse = await simplifyAsked;
  expect((await simplifyResponse.json()).mode).toBe("SIMPLIFY");
  await expect(panel.getByRole("status", { name: "AI explanation" })).toBeVisible();

  await panel.getByLabel("How would you like help?").selectOption("EXAMPLE");
  const exampleAsked = page.waitForResponse(response => response.url().endsWith("/ai/explain")
    && response.request().method() === "POST");
  await panel.getByRole("button", { name: "Ask AI", exact: true }).click();
  const exampleResponse = await exampleAsked;
  expect((await exampleResponse.json()).mode).toBe("EXAMPLE");
});

test("learner can ask AI about the resource being read, scoped by resourceId", async ({ page }) => {
  await signup(page, "ask-resource");
  await page.goto(`/reader/${resourceId}`);
  const panel = page.getByRole("region", { name: "Ask AI to explain" });
  await expect(panel).toBeVisible();

  await panel.getByLabel("Your question").fill("What is this passage about?");
  const asked = page.waitForResponse(response => response.url().endsWith("/ai/explain")
    && response.request().method() === "POST");
  await panel.getByRole("button", { name: "Ask AI", exact: true }).click();
  const request = asked.then(response => response.request());
  const body = JSON.parse((await request).postData() ?? "{}");

  // Scoped by resourceId, never conceptId -- this is the same Explain capability, applied to the
  // resource currently open in the Reader (roadmap §67's "Ask About Resource").
  expect(body.resourceId).toBe(resourceId);
  expect(body.conceptId).toBeUndefined();
  await expect(panel.getByRole("status", { name: "AI explanation" })).toBeVisible();
});

test("hint requests reuse the server-issued interactionId and never send a hint level", async ({ page }) => {
  await signup(page, "hint");
  await page.goto(`/concepts/${conceptId}`);
  const panel = page.getByRole("region", { name: "Ask AI to explain" });
  await panel.getByLabel("Your question").fill("How do I start solving this?");

  const hintCall = () => page.waitForResponse(response => response.url().endsWith("/ai/hint")
    && response.request().method() === "POST");
  const first = hintCall();
  await panel.getByRole("button", { name: "Give me a hint", exact: true }).click();
  const firstResponse = await first;
  const firstBody = await firstResponse.json();
  expect(JSON.parse(firstResponse.request().postData() ?? "{}").interactionId).toBeUndefined();
  // A real hint spends level 1; a degraded one spends nothing (level 0) but still issues an
  // interaction the client can retry against. Either way the server, not the client, decides.
  expectGroundedOrHonest(firstBody);
  expect(firstBody.hintLevel).toBe(firstBody.groundingStatus === "GROUNDED" ? 1 : 0);
  expect(firstBody.interactionId).toMatch(/^[0-9a-f-]{36}$/);
  await expect(panel.getByRole("status", { name: "AI hint" })).toContainText(firstBody.response.slice(0, 60));

  const second = hintCall();
  await panel.getByRole("button", { name: "Next hint", exact: true }).click();
  const secondRequest = (await second).request();
  const sent = JSON.parse(secondRequest.postData() ?? "{}");
  expect(sent.interactionId).toBe(firstBody.interactionId);
  expect(sent.hintLevel).toBeUndefined();

  // Editing the question starts a new interaction rather than reusing this one's progression.
  await panel.getByLabel("Your question").fill("A different question entirely.");
  await expect(panel.getByRole("button", { name: "Give me a hint", exact: true })).toBeVisible();
});

test("a changed question cannot resume a learner's hint interaction", async ({ page }) => {
  await signup(page, "hint-context");
  const headers = { Origin: new URL(page.url()).origin };
  const question = "How do I start solving this?";
  const created = await page.request.post("/api/platform/ai/hint", {
    headers, data: { question, conceptId },
  });
  expect(created.status()).toBe(200);
  const { interactionId } = await created.json();
  expect(interactionId).toMatch(/^[0-9a-f-]{36}$/);

  const mismatched = await page.request.post("/api/platform/ai/hint", {
    headers, data: { question: "What is the final answer?", conceptId, interactionId },
  });
  expect(mismatched.status()).toBe(409);

  const resumed = await page.request.post("/api/platform/ai/hint", {
    headers, data: { question, conceptId, interactionId },
  });
  expect(resumed.status()).toBe(200);
  expect((await resumed.json()).interactionId).toBe(interactionId);
});

test("an expired live hint can be restarted for the same question", async ({ page }) => {
  test.skip(process.env.E2E_COMPOSE_PROJECT !== "education-impl",
    "Expires only a synthetic interaction in the isolated education-impl database.");
  await signup(page, "hint-expiry");
  await page.goto(`/concepts/${conceptId}`);
  const panel = page.getByRole("region", { name: "Ask AI to explain" });
  await panel.getByLabel("Your question").fill("How do I begin this problem?");
  const firstCall = page.waitForResponse(response => response.url().endsWith("/ai/hint"));
  await panel.getByRole("button", { name: "Give me a hint" }).click();
  const first = await (await firstCall).json();
  expect(first.interactionId).toMatch(/^[0-9a-f-]{36}$/);

  const changed = execFileSync("docker", ["exec", "-u", "postgres", "education-impl-postgres",
    "psql", "-U", "postgres", "-d", "education_platform_db", "-Atc",
    `UPDATE ai_schema.hint_interactions SET expires_at = now() - interval '1 second' WHERE interaction_id = '${first.interactionId}' RETURNING interaction_id;`],
  { windowsHide: true }).toString();
  expect(changed).toContain(first.interactionId);
  const expiredCall = page.waitForResponse(response => response.url().endsWith("/ai/hint"));
  await panel.getByRole("button", { name: "Next hint" }).click();
  const expired = await (await expiredCall).json();
  expect(expired.status).toBe("EXPIRED");
  expect(expired.hintLevel).toBe(first.hintLevel);
  await expect(panel.getByText("This hint interaction has expired.", { exact: false })).toBeVisible();
  await panel.getByRole("button", { name: "Start new hints" }).click();
  await expect(panel.getByRole("button", { name: "Give me a hint" })).toBeEnabled();
});

test("live hint context, ownership and maximum level remain enforced", async ({ browser }) => {
  test.setTimeout(180000);
  const ownerContext = await browser.newContext();
  const otherContext = await browser.newContext();
  try {
    const owner = await ownerContext.newPage();
    const other = await otherContext.newPage();
    await signup(owner, "hint-integrity-owner");
    await signup(other, "hint-integrity-other");
    const headers = { Origin: new URL(owner.url()).origin };
    const question = "What is the first step in solving an equation?";
    const data = { question, conceptId };
    const post = (page: typeof owner, body: object) => page.request.post("/api/platform/ai/hint",
      { headers, data: body });

    const initial = await post(owner, data);
    expect(initial.status()).toBe(200);
    const first = await initial.json();
    expect(first.interactionId).toMatch(/^[0-9a-f-]{36}$/);
    expect(first.hintLevel).toBe(1);
    expect(first.groundingStatus).toBe("GROUNDED");
    const resume = { ...data, interactionId: first.interactionId };

    for (const changed of [
      { ...resume, question: "What is the final answer?" },
      { ...resume, conceptId: "30000000-0000-0000-0000-000000000003" },
      { ...resume, resourceId: "40000000-0000-0000-0000-000000000001" },
    ]) expect((await post(owner, changed)).status()).toBe(409);
    expect((await post(other, resume)).status()).toBe(404);

    const second = await post(owner, resume);
    expect(second.status()).toBe(200);
    expect((await second.json()).hintLevel).toBe(2);
    const overlapping = await Promise.all([post(owner, resume), post(owner, resume)]);
    for (const response of overlapping) {
      expect(response.status()).toBe(200);
      expect((await response.json()).hintLevel).toBeLessThanOrEqual(3);
    }
    const exhausted = await post(owner, resume);
    expect(exhausted.status()).toBe(200);
    const final = await exhausted.json();
    expect(final.hintLevel).toBe(3);
    expect(final.status).toBe("COMPLETED");
  } finally {
    await ownerContext.close();
    await otherContext.close();
  }
});

test("another learner cannot advance or discover someone else's hint interaction", async ({ browser }) => {
  const owner = await (await browser.newContext()).newPage();
  const other = await (await browser.newContext()).newPage();
  await signup(owner, "hint-owner");
  await signup(other, "hint-other");
  const headers = { Origin: "http://127.0.0.1:3000" };

  const created = await owner.request.post("/api/platform/ai/hint", { headers, data: { question: "Mine?" } });
  expect(created.status()).toBe(200);
  const { interactionId } = await created.json();

  const stolen = await other.request.post("/api/platform/ai/hint", { headers, data: { question: "Mine?", interactionId } });
  const missing = await other.request.post("/api/platform/ai/hint", {
    headers, data: { question: "Mine?", interactionId: "00000000-0000-4000-8000-000000000000" } });
  expect(stolen.status()).toBe(404);
  expect(missing.status()).toBe(404);
  expect(await stolen.text()).toBe(await missing.text());
  expect((await owner.request.post("/api/platform/ai/hint", { headers, data: { question: "Mine?", interactionId } })).status()).toBe(200);
});

test("learner gets feedback on their own explanation, with their words kept separate and no grade", async ({ page }) => {
  await signup(page, "analysis");
  await page.goto(`/concepts/${conceptId}`);
  const panel = page.getByRole("region", { name: "Explain it in your own words" });
  const mine = "Diffusion happens because particles want to spread out.";
  await panel.getByLabel("Your explanation").fill(mine);
  const asked = page.waitForResponse(response => response.url().endsWith("/ai/analyse-explanation")
    && response.request().method() === "POST");
  await panel.getByRole("button", { name: "Get feedback", exact: true }).click();
  const response = await asked;
  expect(response.status()).toBe(200);
  const body = await response.json();
  expect(body.learnerResponse).toBe(mine);
  expectGroundedOrHonest(body);
  const feedback = panel.getByRole("status", { name: "Feedback on your explanation" });
  await expect(feedback.getByText(mine)).toBeVisible();
  if (body.analysis) {
    for (const field of ["accurate", "possibleIssues", "missing"]) expect(Array.isArray(body.analysis[field])).toBe(true);
    expect(body.analysis).not.toHaveProperty("grade");
    expect(body.analysis).not.toHaveProperty("score");
    await expect(feedback.getByText("AI feedback", { exact: true })).toBeVisible();
  } else {
    expect(body.groundingStatus).toBe("INSUFFICIENT_CONTEXT");
    await expect(feedback).toContainText(body.message);
  }
  await expect(panel.getByText("not a grade")).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("learner can ask for step-by-step guidance and their attempt is sent only in that request", async ({ page }) => {
  await signup(page, "guided");
  await page.goto(`/concepts/${conceptId}`);
  const panel = page.getByRole("region", { name: "Ask AI to explain" });
  await panel.getByLabel("Your question").fill("How do I solve 2x + 3 = 7?");
  await panel.getByLabel("Your attempt so far (optional)").fill("I subtract 3 and get 2x = 4");
  const asked = page.waitForResponse(response => response.url().endsWith("/ai/guided-reasoning")
    && response.request().method() === "POST");
  await panel.getByRole("button", { name: "Guide me step by step", exact: true }).click();
  const response = await asked;
  expect(response.status()).toBe(200);
  const body = await response.json();
  expect(JSON.parse(response.request().postData() ?? "{}").attempt).toBe("I subtract 3 and get 2x = 4");
  expectGroundedOrHonest(body);
  await expect(panel.getByRole("status", { name: "AI guidance" })).toContainText(body.response.slice(0, 60));
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("learner sees AI practice ideas labelled as unreviewed drafts with no answers", async ({ page }) => {
  await signup(page, "practice");
  await page.goto(`/concepts/${conceptId}`);
  const panel = page.getByRole("region", { name: "AI practice ideas" });
  await expect(panel.getByText("not marked")).toBeVisible();
  const asked = page.waitForResponse(response => response.url().endsWith("/ai/generate-practice")
    && response.request().method() === "POST");
  await panel.getByRole("button", { name: "Suggest practice questions", exact: true }).click();
  const response = await asked;
  expect(response.status()).toBe(200);
  const body = await response.json();
  expect(body.origin).toBe("AI_GENERATED_DRAFT");
  expectGroundedOrHonest(body);
  const shown = panel.getByRole("status", { name: "AI practice questions" });
  if (body.items) {
    for (const item of body.items) {
      expect(Object.keys(item).sort()).toEqual(item.options ? ["options", "prompt", "type"] : ["prompt", "type"]);
    }
    await expect(shown.getByText("AI-generated draft — not reviewed")).toBeVisible();
    await expect(shown).toContainText(body.items[0].prompt.slice(0, 40));
  } else {
    await expect(shown).toContainText(body.message);
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("explain proxy enforces authentication, origin and the GET/admin boundary", async ({ request }) => {
  expect((await request.post("/api/platform/ai/generate-practice", {
    headers: { Origin: "http://127.0.0.1:3000" }, data: { conceptId },
  })).status()).toBe(401);
  expect((await request.post("/api/platform/ai/guided-reasoning", {
    headers: { Origin: "http://127.0.0.1:3000" }, data: { question: "Why?" },
  })).status()).toBe(401);
  expect((await request.post("/api/platform/ai/analyse-explanation", {
    headers: { Origin: "http://127.0.0.1:3000" }, data: { conceptId, explanation: "x" },
  })).status()).toBe(401);
  expect((await request.post("/api/platform/ai/hint", {
    headers: { Origin: "http://127.0.0.1:3000" }, data: { question: "Why?" },
  })).status()).toBe(401);
  expect((await request.post("/api/platform/ai/hint", {
    headers: { Origin: "https://untrusted.example.test" }, data: { question: "Why?" },
  })).status()).toBe(403);
  // A same-origin request with no token reaches the real auth check (401); a request with no
  // Origin header at all, or the wrong one, is rejected earlier by the origin check (403) --
  // both are exercised, matching the proxy's actual check order (origin before token).
  expect((await request.post("/api/platform/ai/explain", {
    headers: { Origin: "http://127.0.0.1:3000" }, data: { question: "Why?", conceptId },
  })).status()).toBe(401);
  expect((await request.post("/api/platform/ai/explain", {
    headers: { Origin: "https://untrusted.example.test" }, data: { question: "Why?" },
  })).status()).toBe(403);
  // The admin reindex route is never exposed through this learner-facing proxy, same boundary
  // as the excluded assessment-authoring routes.
  expect((await request.post("/api/platform/ai/admin/reindex", { data: { conceptId } })).status()).toBe(404);
  expect((await request.get("/api/platform/ai/status")).status()).toBe(404);
});
