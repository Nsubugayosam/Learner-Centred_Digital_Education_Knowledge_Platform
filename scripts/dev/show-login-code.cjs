#!/usr/bin/env node
// Local development only. No email provider is configured yet (roadmap 88), so a sign-in code only
// exists as a notification request on Kafka. This prints the newest code for one email address so a
// person can sign in locally. It reads what the email would have said; OTP checks stay fully on.
// Usage: node scripts/dev/show-login-code.cjs someone@example.test
const { spawnSync } = require("node:child_process");
const { randomUUID } = require("node:crypto");

const email = process.argv[2];
if (!email) { console.error("Usage: node scripts/dev/show-login-code.cjs <email>"); process.exit(2); }
const result = spawnSync("docker", ["exec", "education-platform-kafka", "/opt/kafka/bin/kafka-console-consumer.sh",
  "--bootstrap-server", "kafka:9092", "--topic", "education.notification.events", "--from-beginning",
  "--group", `dev-login-code-${randomUUID()}`, "--timeout-ms", "10000"],
{ encoding: "utf8", maxBuffer: 256 * 1024 * 1024, windowsHide: true });
let newest = null;
for (const line of (result.stdout ?? "").split("\n")) {
  try {
    const event = JSON.parse(line);
    const vars = event.payload?.templateVariables;
    if (event.payload?.notificationType === "OtpSentEvent" && vars?.recipientEmail === email
      && /^[0-9]{6}$/.test(vars.otpCode)) newest = { code: vars.otpCode, at: event.occurredAt };
  } catch { /* Not an event line. */ }
}
if (!newest) { console.error(`No sign-in code found for ${email}. Press "Sign in" first, then run this again.`); process.exit(1); }
const age = Math.round((Date.now() - Date.parse(newest.at)) / 1000);
console.log(`Sign-in code for ${email}: ${newest.code}  (sent ${age}s ago; codes expire after 5 minutes)`);
