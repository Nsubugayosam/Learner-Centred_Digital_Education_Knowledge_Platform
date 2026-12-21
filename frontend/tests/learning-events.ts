import { spawn } from "node:child_process";
import { randomUUID } from "node:crypto";

type LearningEvent = { eventId: string; eventType: string; eventVersion: number; producer: string;
  aggregateId: string; correlationId: string; payload: Record<string, unknown> };

// Local verification sink only. The browser and application never connect directly to Kafka.
export function receiveActivityEvents(activityId: string) {
  return receiveLearningEvents(activityId, ["LearningActivityStarted", "LearningActivityCompleted"]);
}

export function receiveLearningEvents(aggregateId: string, eventTypes: string[]) {
  let cancel = () => {};
  const events = new Promise<LearningEvent[]>((resolve, reject) => {
    const child = spawn("docker", ["exec", "education-platform-kafka", "/opt/kafka/bin/kafka-console-consumer.sh",
      "--bootstrap-server", "kafka:9092", "--topic", "education.learning.events", "--from-beginning",
      "--group", `activity-browser-${randomUUID()}`, "--timeout-ms", "60000"], { windowsHide: true });
    const found: LearningEvent[] = [];
    let buffer = "", done = false;
    const finish = (success: boolean) => {
      if (done) return; done = true; clearTimeout(timer); child.kill();
      if (success) resolve(found); else reject(new Error("Learning verification sink did not receive the expected events."));
    };
    const timer = setTimeout(() => finish(false), 70000);
    cancel = () => finish(false);
    child.stdout.on("data", chunk => {
      buffer += chunk.toString(); let newline: number;
      while ((newline = buffer.indexOf("\n")) >= 0) {
        const line = buffer.slice(0, newline); buffer = buffer.slice(newline + 1);
        try {
          const event = JSON.parse(line) as LearningEvent;
          if (event.aggregateId === aggregateId && eventTypes.includes(event.eventType)
            && !found.some(item => item.eventId === event.eventId)) {
            found.push(event); if (eventTypes.every(type => found.some(item => item.eventType === type))) finish(true);
          }
        } catch { /* Ignore non-record consumer output; never print topic data. */ }
      }
    });
    child.stderr.on("data", () => {});
    child.on("error", () => finish(false)); child.on("exit", () => { if (!done) finish(false); });
  });
  void events.catch(() => {});
  return { events, cancel: () => cancel() };
}
