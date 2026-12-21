"use client";
import { useState } from "react";
import { api } from "@/lib/api/client";

type Analysis = { accurate: string[]; possibleIssues: string[]; missing: string[] };
type AnalysisResponse = { interactionId: string; learnerResponse: string; analysis: Analysis | null;
  message: string | null; groundingStatus: string };

const SECTIONS: [keyof Analysis, string][] = [
  ["accurate", "What you got right"], ["possibleIssues", "Worth a second look"], ["missing", "You could add"],
];

/** docs/platform/11-ai-rag-architecture.md §48-52: feedback on the learner's own words. The
 *  learner's text and the AI's interpretation stay visibly separate, and this is never a grade. */
export function ExplainInYourWords({ conceptId }: { conceptId: string }) {
  const [text, setText] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [result, setResult] = useState<AnalysisResponse | null>(null);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true); setError(""); setResult(null);
    try { setResult(await api<AnalysisResponse>("ai/analyse-explanation", "POST", { conceptId, explanation: text })); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Could not get feedback."); }
    finally { setBusy(false); }
  }

  return <section className="panel" aria-label="Explain it in your own words">
    <div className="page-header">
      <div>
        <span className="eyebrow">Active Recall Reflection</span>
        <h2>Explain it in your own words</h2>
      </div>
      <span className="badge status-neutral">Unscored aid</span>
    </div>
    <p className="muted">Write what you understand and get feedback. This is a learning aid only — it
      is not a grade and does not change your progress or mastery.</p>
    <form className="form" onSubmit={submit}>
      <label>Your explanation<textarea required maxLength={4000} value={text}
        onChange={event => setText(event.target.value)} placeholder="In your own words…" /></label>
      <div className="reader-actions">
        <button disabled={busy || !text.trim()}>{busy ? "Reading…" : "Get feedback"}</button>
      </div>
    </form>
    {error && <p role="alert" className="notice">{error}</p>}
    {result && <div role="status" aria-label="Feedback on your explanation" className="panel-subtle">
      <h3>Your words</h3>
      <blockquote>{result.learnerResponse}</blockquote>
      {result.analysis ? <>
        <h3>AI feedback</h3>
        <div className="card-grid">
          {SECTIONS.map(([key, label]) => result.analysis![key].length > 0 && <div className="panel" key={key}>
            <p className="muted"><strong>{label}</strong></p>
            <ul>{result.analysis![key].map(item => <li key={item}>{item}</li>)}</ul>
          </div>)}
        </div>
      </> : <p>{result.message}</p>}
    </div>}
  </section>;
}
