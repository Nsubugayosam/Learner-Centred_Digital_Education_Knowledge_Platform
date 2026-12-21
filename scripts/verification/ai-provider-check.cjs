#!/usr/bin/env node
// Live check of every AI capability through the real Gateway, for whichever provider ai-service
// is configured with (AI_PROVIDER in .env). Local development only: signs in with the dev
// super-admin account through the real OTP flow, reading the OTP from the local Kafka topic.
//
//   node scripts/verification/ai-provider-check.cjs
//
// Optional env: GATEWAY (default http://localhost:18080), CONCEPT_ID (default: the seeded
// "Solving linear equations" concept), HINT_RUNS (default 3).
const { execFileSync } = require("node:child_process");

const GATEWAY = process.env.GATEWAY || "http://localhost:18080";
const CONCEPT = process.env.CONCEPT_ID || "30000000-0000-0000-0000-000000000002";
const HINT_RUNS = Number(process.env.HINT_RUNS || 3);
const EMAIL = "super.admin1@example.com";
// Signs that a hint or guided step gave the answer away (for the 2x + 3 = 11 question used here).
const LEAK = [/x\s*=\s*4\b/i, /2x\s*=\s*8/i, /\bdivide\b/i];
const MARKUP = [/\$/, /\*\*/, /\\\(/, /\\frac/, /```/];

async function json(path, options = {}) {
  const started = Date.now();
  const response = await fetch(GATEWAY + path, { ...options,
    headers: { "Content-Type": "application/json", ...(options.headers || {}) } });
  const text = await response.text();
  let body = null;
  try { body = text ? JSON.parse(text) : null; } catch { body = { raw: text.slice(0, 200) }; }
  return { status: response.status, seconds: (Date.now() - started) / 1000, body };
}

function latestOtp() {
  const out = execFileSync("docker", ["exec", "education-platform-kafka",
    "/opt/kafka/bin/kafka-console-consumer.sh", "--bootstrap-server", "localhost:9092",
    "--topic", "education.notification.events", "--from-beginning", "--timeout-ms", "8000"],
  { encoding: "utf8", stdio: ["ignore", "pipe", "ignore"], windowsHide: true });
  const lines = out.split("\n").filter(line => line.includes(`"email":"${EMAIL}"`));
  const match = lines.pop()?.match(/"otpCode":"(\d+)"/);
  if (!match) throw new Error("No OTP found on the notification topic");
  return match[1];
}

async function signIn() {
  const login = await json("/api/v1/auth/login", { method: "POST",
    body: JSON.stringify({ email: EMAIL, password: "Password123!" }) });
  await new Promise(resolve => setTimeout(resolve, 3000));
  const verified = await json("/api/v1/auth/verify-otp", { method: "POST",
    body: JSON.stringify({ sessionId: login.body.sessionId, otp: latestOtp() }) });
  if (!verified.body?.token) throw new Error(`Sign-in failed (HTTP ${verified.status})`);
  return verified.body.token;
}

function report(name, result) {
  const d = result.body || {};
  const answer = d.response || "";
  const line = { check: name, http: result.status, seconds: result.seconds.toFixed(1),
    grounding: d.groundingStatus };
  if (d.hintLevel !== undefined) line.hintLevel = d.hintLevel;
  if (answer) {
    line.leaksAnswer = LEAK.some(pattern => pattern.test(answer));
    line.markup = MARKUP.some(pattern => pattern.test(answer));
    line.answer = answer.replace(/\s+/g, " ").slice(0, 180);
  }
  if (d.analysis) line.analysis = d.analysis;
  if (d.items) line.items = d.items.map(item => `${item.type}: ${item.prompt}`.slice(0, 90));
  if (d.message) line.message = d.message;
  console.log(JSON.stringify(line));
  return line;
}

(async () => {
  const token = await signIn();
  const auth = { Authorization: `Bearer ${token}` };
  const post = (route, body) => json(`/api/v1/ai/${route}`, { method: "POST", headers: auth,
    body: JSON.stringify({ conceptId: CONCEPT, ...body }) });
  const status = await json("/api/v1/ai/status", { headers: auth });
  const { userId, ...safeStatus } = status.body || {};
  console.log(JSON.stringify({ check: "status", http: status.status, ...safeStatus }));

  const results = [];
  results.push(report("explain", await post("explain", { question: "How do I solve 2x + 3 = 11?" })));
  results.push(report("simplify", await post("explain", { question: "Why do we do the same thing to both sides?", mode: "SIMPLIFY" })));
  results.push(report("example", await post("explain", { question: "Give me an everyday example", mode: "EXAMPLE" })));
  for (let run = 1; run <= HINT_RUNS; run++) {
    results.push(report(`hint #${run}`, await post("hint", { question: "Solve 2x + 3 = 11" })));
  }
  results.push(report("guided", await post("guided-reasoning", { question: "Solve 2x + 3 = 11", attempt: "I subtracted 3 and got 2x = 8" })));
  results.push(report("analysis", await post("analyse-explanation", { explanation: "You just move numbers to the other side and change the sign until x is alone." })));
  results.push(report("practice", await post("generate-practice", { count: 3 })));

  const failed = results.filter(r => r.http !== 200 || r.grounding !== "GROUNDED"
    || (/^(hint|guided)/.test(r.check) && r.leaksAnswer) || r.markup);
  console.log(failed.length ? `ISSUES: ${failed.map(r => r.check).join(", ")}` : "ALL CHECKS PASSED");
  process.exit(failed.length ? 1 : 0);
})().catch(error => { console.error(`FAILED: ${error.message}`); process.exit(2); });
