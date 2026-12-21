// A local test helper, never application code. Preserve real OTP enforcement.
//
// Reads the code from the development mailbox, the way a person would, so every journey also proves
// real email delivery (CHG-060). This used to start a Kafka console consumer per sign-in that replayed
// the whole notification topic: a new JVM inside the broker each time, one abandoned consumer group
// each time, and slower with every run, which made journeys time out at random (CHG-066).
const mailpit = process.env.MAILPIT_URL ?? "http://127.0.0.1:8025/api/v1";
const waitMs = 110000;
const pollMs = 500;
type Summary = { ID: string; Subject: string; Created: string };
// A new sign-in supersedes the last code. An account signing in twice within the "since" margin would
// otherwise be handed the previous email before the new one lands, so each email is used only once.
const used = new Set<string>();

async function freshCode(email: string, since: number): Promise<string | null> {
  const search = await fetch(`${mailpit}/search?query=${encodeURIComponent(`to:"${email}"`)}`);
  if (!search.ok) return null;
  const { messages } = await search.json() as { messages: Summary[] };
  const message = messages.find(item => item.Subject === "Your OpenLearning sign-in code"
    && Date.parse(item.Created) >= since && !used.has(item.ID));
  if (!message) return null;
  const body = await (await fetch(`${mailpit}/message/${message.ID}`)).json() as { Text: string };
  const code = /sign-in code is ([0-9]{6})/.exec(body.Text)?.[1] ?? null;
  if (code) used.add(message.ID);
  return code;
}

export function receiveOtp(email: string, since: number) {
  let cancelled = false;
  const code = (async () => {
    const deadline = Date.now() + waitMs;
    while (!cancelled && Date.now() < deadline) {
      const found = await freshCode(email, since).catch(() => null);
      if (found) return found;
      await new Promise(resolve => setTimeout(resolve, pollMs));
    }
    throw new Error("Test mailbox did not receive this account's fresh sign-in code.");
  })();
  // Attach immediately so a UI failure before awaiting the code cannot create an unhandled rejection.
  void code.catch(() => {});
  return { code, cancel: () => { cancelled = true; } };
}
