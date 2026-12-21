"use client";
import { useState } from "react";
import { api } from "@/lib/api/client";

type Item = { type: string; prompt: string; options?: string[] };
type PracticeResponse = { generationId: string; origin: string; items: Item[] | null;
  message: string | null; groundingStatus: string };

/** docs/platform/11-ai-rag-architecture.md §54-55: temporary, unreviewed AI drafts for self-study.
 *  No answers are provided or marked, and this is never official assessment content. */
export function PracticeIdeas({ conceptId }: { conceptId: string }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [result, setResult] = useState<PracticeResponse | null>(null);

  async function generate() {
    setBusy(true); setError(""); setResult(null);
    try { setResult(await api<PracticeResponse>("ai/generate-practice", "POST", { conceptId, count: 3 })); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Could not create practice questions."); }
    finally { setBusy(false); }
  }

  return <section className="panel" aria-label="AI practice ideas">
    <div className="page-header">
      <div>
        <span className="eyebrow">Self-Study Drafts · Non-Authoritative</span>
        <h2>AI practice ideas</h2>
      </div>
      <span className="badge status-developing">Draft only</span>
    </div>
    <p className="muted">AI-generated drafts for self-study. They are unreviewed, come without answers,
      are not marked, and are not part of any official assessment or your progress.</p>
    <div className="reader-actions">
      <button type="button" className="secondary" disabled={busy} onClick={generate}>{busy ? "Creating…" : "Suggest practice questions"}</button>
    </div>
    {error && <p role="alert" className="notice">{error}</p>}
    {result && <div role="status" aria-label="AI practice questions" className="panel-subtle">
      {result.items ? <>
        <p className="muted"><strong>AI-generated draft — not reviewed</strong></p>
        <ol>{result.items.map(item => <li key={item.prompt}>{item.prompt}
          {item.options && <ul>{item.options.map(option => <li key={option}>{option}</li>)}</ul>}</li>)}</ol>
      </> : <p>{result.message}</p>}
    </div>}
  </section>;
}
