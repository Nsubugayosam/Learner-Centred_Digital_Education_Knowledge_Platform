#!/usr/bin/env node
// Operational health check for the local stack (roadmap 92, RISK-025): service health, Kafka consumer
// lag, dead-letter counts, undelivered outbox rows and agreement between the two relationship
// projections. Read-only. Prints counts only, never event contents. Exit 0 healthy, 1 attention needed.
// Usage: node scripts/verification/platform-ops-check.cjs [maxLag] [--watch=<minutes>]
// --watch repeats the check on that interval (RISK-025, no extra infrastructure) and appends one line per
// failing run to scripts/verification/target/ops-alerts.log, so a problem is recorded even if nobody is
// looking. It pages no one: read the log, or point an external monitor at it.
const { spawnSync } = require("node:child_process");
const fs = require("node:fs");
const path = require("node:path");

const watchArg = process.argv.find(arg => arg.startsWith("--watch="));
const numericArg = process.argv.slice(2).find(arg => /^\d+$/.test(arg));
const maxLag = Number(numericArg ?? 100);
const prefix = process.env.OPS_CONTAINER_PREFIX ?? "education-platform";
if (!/^education-[a-z0-9-]+$/.test(prefix)) { console.error("Invalid OPS_CONTAINER_PREFIX"); process.exit(2); }

if (watchArg) {
  const minutes = Number(watchArg.split("=")[1]);
  if (!(minutes > 0)) { console.error("--watch needs a positive number of minutes"); process.exit(2); }
  const alertLog = path.join(__dirname, "target", "ops-alerts.log");
  fs.mkdirSync(path.dirname(alertLog), { recursive: true });
  const tick = () => {
    const result = spawnSync(process.execPath, [__filename, String(maxLag)], { encoding: "utf8", windowsHide: true,
      env: process.env });
    const stamp = new Date().toISOString();
    if (result.status === 0) { console.log(`${stamp} ok`); return; }
    const detail = (result.stdout ?? "").split("NEEDS ATTENTION:")[1]?.trim().replace(/\s*\n\s*/g, " ") ?? `exit ${result.status}`;
    const line = `${stamp} ALERT ${detail}`;
    console.log(line);
    fs.appendFileSync(alertLog, line + "\n");
  };
  tick();
  setInterval(tick, minutes * 60 * 1000);
} else {
const runResult = (command, args, input) => {
  const result = spawnSync(command, args, { encoding: "utf8", input, maxBuffer: 64 * 1024 * 1024, windowsHide: true,
    timeout: 45000, env: { ...process.env, MSYS_NO_PATHCONV: "1" } });
  return { ok: result.status === 0, output: result.stdout ?? "", error: result.error?.code ?? result.status };
};
const run = (command, args, input) => { const r = runResult(command, args, input); return r.ok ? r.output : ""; };
const kafkaResult = (tool, ...args) => runResult("docker", ["exec", `${prefix}-kafka`, `/opt/kafka/bin/${tool}`,
  "--bootstrap-server", "kafka:9092", ...args]);
const kafka = (tool, ...args) => { const r = kafkaResult(tool, ...args); if (!r.ok) problems.push(`${tool} failed (${r.error})`); return r.output; };
const sql = query => run("docker", ["exec", "-i", `${prefix}-postgres`, "psql", "-U", "postgres", "-d",
  "education_platform_db", "-X", "-qAt"], query).trim();

const problems = [];
const section = title => console.log(`\n${title}`);

section("Services");
const containers = run("docker", ["ps", "--filter", `name=${prefix}-`, "--format", "{{.Names}}|{{.Status}}"])
  .trim().split("\n").filter(Boolean);
for (const line of containers) {
  const [name, status] = line.split("|");
  const bad = status.includes("unhealthy") || status.includes("starting");
  if (bad) problems.push(`${name} is ${status}`);
  console.log(`  ${bad ? "!!" : "ok"} ${name.replace(`${prefix}-`, "")}: ${status}`);
}
if (containers.length === 0) problems.push("no platform containers are running");

section("Kafka consumer lag");
const lagBaselineFile = path.join(__dirname, "target", `ops-lag-${prefix}.json`);
let previousLag = {};
try { previousLag = JSON.parse(fs.readFileSync(lagBaselineFile, "utf8")); } catch { /* first run */ }
const currentLag = {};
const groups = kafka("kafka-consumer-groups.sh", "--list").split("\n").map(item => item.trim())
  .filter(item => item.endsWith("-group") || item.includes("-service"));
for (const required of ["notification-service-group", "ai-service-group", "learner-progress-service-group"]) {
  if (!groups.includes(required)) problems.push(`${required} is missing`);
}
for (const group of groups.sort()) {
  const description = kafka("kafka-consumer-groups.sh", "--describe", "--group", group);
  const rows = description.split("\n")
    .map(line => line.trim().split(/\s+/)).filter(cells => cells[0] === group);
  if (rows.length === 0) problems.push(`${group} has no readable partition assignment`);
  if (rows.length > 0 && rows.every(cells => cells[6] === "-"))
    problems.push(`${group} has no active consumer assignment`);
  const lag = rows.reduce((total, cells) => total + (Number(cells[5]) || 0), 0);
  if (rows.length > 0) currentLag[group] = lag;
  if (rows.some(cells => cells.length < 7 ||
      (cells[5] === "-" && cells[4] !== "0") ||
      (cells[5] !== "-" && !/^\d+$/.test(cells[5]))))
    problems.push(`${group} has unknown or unreadable partition lag`);
  if (lag > maxLag) problems.push(`${group} lags by ${lag}`);
  if (lag > 0 && previousLag[group] > 0 && lag >= previousLag[group])
    problems.push(`${group} lag has persisted or increased: ${previousLag[group]} to ${lag}`);
  console.log(`  ${lag > maxLag ? "!!" : "ok"} ${group}: lag ${lag}`);
}
if (groups.length > 0 && Object.keys(currentLag).length === groups.length) {
  fs.mkdirSync(path.dirname(lagBaselineFile), { recursive: true });
  fs.writeFileSync(lagBaselineFile, JSON.stringify(currentLag));
}

section("Dead-letter topics (records held for review)");
// Old test facts sit in some dead-letter topics, so a non-zero count is not itself a problem. Growth since
// the previous run is (RISK-025): the first run only records a baseline.
const baselineFile = path.join(__dirname, "target", prefix === "education-platform"
  ? "ops-dlt-baseline.json" : `ops-dlt-baseline-${prefix}.json`);
let previous = null;
try { previous = JSON.parse(fs.readFileSync(baselineFile, "utf8")); } catch { /* first run */ }
const current = {};
const topics = kafka("kafka-topics.sh", "--list").split("\n").map(item => item.trim()).filter(item => item.endsWith(".dlt"));
for (const topic of topics.sort()) {
  const count = kafka("kafka-get-offsets.sh", "--topic", topic).trim().split("\n")
    .reduce((total, line) => total + (Number(line.split(":")[2]) || 0), 0);
  current[topic] = count;
  const grew = previous && count > (previous[topic] ?? 0);
  if (grew) problems.push(`${topic} grew from ${previous[topic] ?? 0} to ${count} since the last check`);
  console.log(`  ${grew ? "!!" : "ok"} ${topic}: ${count}`);
}
if (topics.length > 0) {
  fs.mkdirSync(path.dirname(baselineFile), { recursive: true });
  fs.writeFileSync(baselineFile, JSON.stringify(current));
}
console.log(previous ? "  (growth is measured against the previous run)" : "  (first run: baseline recorded, growth is checked from the next run)");

section("PostgreSQL connections");
// A full connection table refuses logins on every service at once (CHG-062).
const limit = Number(sql("SELECT current_setting('max_connections')::int - current_setting('superuser_reserved_connections')::int;"));
const used = Number(sql("SELECT count(*) FROM pg_stat_activity WHERE backend_type = 'client backend';"));
console.log(`  ${used <= limit * 0.8 ? "ok" : "!!"} ${used} of ${limit} in use`);
if (used > limit * 0.8) problems.push(`PostgreSQL has ${used} of ${limit} connections in use`);

section("Outbox rows not yet published");
for (const schema of ["learner_schema", "knowledge_schema", "learning_schema", "organisation_schema",
  ...(prefix === "education-impl" ? [] : ["laboratory_schema"])]) {
  const stale = sql(`SELECT count(*) FROM ${schema}.outbox_events WHERE status <> 'PUBLISHED' AND created_at < now() - interval '5 minutes';`);
  if (stale === "") { problems.push(`${schema} outbox is not readable`); console.log(`  ?? ${schema}: not readable`); continue; }
  if (Number(stale) > 0) problems.push(`${schema} has ${stale} unpublished outbox rows older than 5 minutes`);
  console.log(`  ${Number(stale) > 0 ? "!!" : "ok"} ${schema}: ${stale}`);
}

section("Notification delivery and AI indexing outcomes");
for (const [label, query] of [
  ["failed notifications", "SELECT count(*) FROM notification_schema.delivery_attempts WHERE status = 'FAILED' AND attempted_at > now() - interval '1 hour';"],
  ["failed embeddings", "SELECT count(*) FROM ai_schema.chunks WHERE embedding_status = 'FAILED';"],
  ["pending embeddings", "SELECT count(*) FROM ai_schema.chunks WHERE embedding_status = 'PENDING';"],
]) {
  const count = sql(query);
  if (count === "") { problems.push(`${label} unreadable`); console.log(`  ?? ${label}: unreadable`); continue; }
  const bad = label !== "pending embeddings" && Number(count) > 0;
  if (bad) problems.push(`${label}: ${count}`);
  console.log(`  ${bad ? "!!" : "ok"} ${label}: ${count}${label === "pending embeddings" ? " (not searchable yet)" : ""}`);
}

section("Relationship projections: Learner Progress vs Learning (RISK-025)");
const pairs = [
  ["active coaching", "learner_progress_schema.coaching_access", "learning_schema.coach_relationship_projection"],
  ["active enrolments", "learner_progress_schema.class_enrolments", "learning_schema.class_enrolment_projection"],
  ["active teaching", "learner_progress_schema.teaching_assignments", "learning_schema.teacher_assignment_projection"]];
for (const [label, progress, learning] of pairs) {
  const a = sql(`SELECT count(*) FROM ${progress} WHERE status = 'ACTIVE';`);
  const b = sql(`SELECT count(*) FROM ${learning} WHERE status = 'ACTIVE';`);
  console.log(`  ${a === b ? "ok" : "~~"} ${label}: progress ${a}, learning ${b}`);
}
console.log("  (~~ differences are expected for facts from before CHG-043; new differences need review.)");

console.log(problems.length ? `\nNEEDS ATTENTION:\n  - ${problems.join("\n  - ")}` : "\nALL CHECKS PASSED");
process.exit(problems.length ? 1 : 0);
}
