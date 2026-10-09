import { spawn } from "node:child_process";
import { randomUUID } from "node:crypto";

// A local test notification receiver, never application code. Preserve real OTP enforcement.
// Kafka records, codes and credentials stay in memory and are never attached to test reports.
export function receiveOtp(email: string, since: number) {
  let cancel = () => {};
  const code = new Promise<string>((resolve, reject) => {
    const child = spawn("docker", ["exec", "education-platform-kafka", "/opt/kafka/bin/kafka-console-consumer.sh",
      "--bootstrap-server", "kafka:9092", "--topic", "education.notification.events", "--from-beginning",
      "--group", `phase1-browser-${randomUUID()}`, "--timeout-ms", "45000"], { windowsHide: true });
    let buffer = "";
    let done = false;
    const finish = (value?: string) => {
      if (done) return; done = true; clearTimeout(timer); child.kill();
      if (value) resolve(value); else reject(new Error("Test notification receiver did not receive this account's fresh OTP."));
    };
    const timer = setTimeout(() => finish(), 55000);
    cancel = () => finish();
    child.stdout.on("data", chunk => {
      buffer += chunk.toString();
      let newline: number;
      while ((newline = buffer.indexOf("\n")) >= 0) {
        const line = buffer.slice(0, newline); buffer = buffer.slice(newline + 1);
        try {
          const event = JSON.parse(line);
          const payload = event.payload;
          if (Date.parse(event.occurredAt) >= since && payload?.notificationType === "OtpSentEvent"
            && payload.templateVariables?.recipientEmail === email
            && /^[0-9]{6}$/.test(payload.templateVariables.otpCode)) finish(payload.templateVariables.otpCode);
        } catch { /* Non-record consumer output is intentionally discarded. */ }
      }
    });
    child.stderr.on("data", () => {});
    child.on("error", () => finish());
    child.on("exit", () => { if (!done) finish(); });
  });
  // Attach immediately so a UI failure before awaiting the code cannot create an unhandled rejection.
  void code.catch(() => {});
  return { code, cancel: () => cancel() };
}
