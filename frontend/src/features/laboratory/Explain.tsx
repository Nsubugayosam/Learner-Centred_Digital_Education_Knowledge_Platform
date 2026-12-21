"use client";
import { useState } from "react";
import { api } from "@/lib/api/client";

type Explanation = { response: string; groundingStatus: string };

/**
 * Asks the server to explain what the scientific model produced (ADR 0008). The answer is help,
 * not authority: the apparatus above it is the record of what happened, and an unavailable AI
 * changes nothing about the experiment.
 */
export function Explain({ attemptId }: { attemptId: string }) {
  const [question, setQuestion] = useState("");
  const [answer, setAnswer] = useState<Explanation | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function ask(event: React.FormEvent) {
    event.preventDefault();
    setBusy(true); setError(""); setAnswer(null);
    try {
      setAnswer(await api<Explanation>(`laboratory/attempts/${attemptId}/explain`, "POST", { question }));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "That did not work. Please try again.");
    } finally { setBusy(false); }
  }

  return <section className="panel" aria-label="Ask about this experiment">
    <h2>Ask about this experiment</h2>
    <p className="muted">An assistant can help explain what you observed. It is not given your
      readings and is there to help you understand, not to work out your result. It can make
      mistakes, so check what it says against your own work.</p>
    <form className="form" onSubmit={ask}>
      <label>Your question<input type="text" required maxLength={500} value={question}
        placeholder="Why did the colour change?"
        onChange={event => setQuestion(event.target.value)} /></label>
      <button className="secondary" disabled={busy}>{busy ? "Asking…" : "Ask"}</button>
    </form>
    {error && <p role="alert" className="notice">{error}</p>}
    {answer && <div role="status" aria-label="Explanation">
      <p>{answer.response}</p>
      <p className="muted">Written by an assistant, not a marker. Your results and your conclusion
        are your own.</p>
    </div>}
  </section>;
}
