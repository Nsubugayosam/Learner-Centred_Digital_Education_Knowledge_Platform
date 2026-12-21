"use client";
import { useState } from "react";
import { api, ApiError } from "@/lib/api/client";

type ExplainMode = "EXPLAIN" | "SIMPLIFY" | "EXAMPLE";
type ExplainSource = { sourceType: string; sourceId: string; title: string | null };
type ExplainResponse = { interactionId: string; mode: string; response: string;
  groundingStatus: "GROUNDED" | "PARTIALLY_GROUNDED" | "UNGROUNDED" | "INSUFFICIENT_CONTEXT";
  sources: ExplainSource[] };

type HintResponse = { interactionId: string; hintLevel: number; maxHintLevel: number;
  status: "ACTIVE" | "COMPLETED" | "EXPIRED"; response: string;
  groundingStatus: string; sources: ExplainSource[] };

type GuidanceResponse = { interactionId: string; response: string; groundingStatus: string;
  sources: ExplainSource[] };

const MODE_LABEL: Record<ExplainMode, string> = {
  EXPLAIN: "Explain", SIMPLIFY: "Explain more simply", EXAMPLE: "Give an example",
};

const QUICK_PROMPTS = [
  "Why does each step keep both sides equal?",
  "Walk me through a concrete example.",
  "What is the most common mistake to avoid?",
] as const;

/** docs/platform/11-ai-rag-architecture.md §47: the learner chooses how much help they want.
 *  Scoped to exactly one of a concept or a resource — "Ask About Resource" (roadmap §67) is this
 *  same capability used from the Reader page rather than a new one. */
export function ExplainPanel({ conceptId, resourceId }: { conceptId?: string; resourceId?: string }) {
  const [mode, setMode] = useState<ExplainMode>("EXPLAIN");
  const [question, setQuestion] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [result, setResult] = useState<ExplainResponse | null>(null);
  const [hint, setHint] = useState<HintResponse | null>(null);
  const [attempt, setAttempt] = useState("");
  const [guidance, setGuidance] = useState<GuidanceResponse | null>(null);
  const [showStaticExample, setShowStaticExample] = useState(false);

  async function ask(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true); setError(""); setResult(null);
    try {
      const response = await api<ExplainResponse>("ai/explain", "POST",
        { question, mode, conceptId, resourceId });
      setResult(response);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "AI assistance is unavailable right now. You can continue learning normally.");
    } finally { setBusy(false); }
  }

  // A hint interaction belongs to one question: editing the question starts a new interaction,
  // so hint progression for one question is never reused for another.
  async function askHint() {
    setBusy(true); setError(""); setResult(null);
    try {
      const response = await api<HintResponse>("ai/hint", "POST",
        { question, conceptId, resourceId, interactionId: hint?.interactionId });
      setHint(response);
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 409) {
        setHint(null);
        setError("This hint belongs to a different question or learning context. Start a new hint for the current question.");
      } else {
        setError(cause instanceof Error ? cause.message : "AI assistance is unavailable right now. You can continue learning normally.");
      }
    } finally { setBusy(false); }
  }

  async function askGuidance() {
    setBusy(true); setError(""); setResult(null);
    try {
      setGuidance(await api<GuidanceResponse>("ai/guided-reasoning", "POST",
        { question, attempt: attempt.trim() || undefined, conceptId, resourceId }));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "AI assistance is unavailable right now. You can continue learning normally.");
    } finally { setBusy(false); }
  }

  return <section className="panel" aria-label="Ask AI to explain">
    <div className="page-header">
      <div>
        <span className="eyebrow">Grounded AI Study Aid · Non-authoritative</span>
        <h2>Ask AI to explain</h2>
      </div>
      <span className="badge status-neutral">{resourceId ? "Scoped to passage" : "Scoped to concept"}</span>
    </div>
    <p className="muted">AI explanations are a learning aid grounded in approved material where
      possible — never an official grade, an assessment answer, or a measure of mastery.</p>
    <div className="chip-row">
      {QUICK_PROMPTS.map(prompt => <button
        key={prompt}
        type="button"
        className="chip"
        onClick={() => { setQuestion(prompt); setHint(null); }}
      >{prompt}</button>)}
    </div>
    <form className="form" onSubmit={ask}>
      <label>How would you like help?
        <select value={mode} onChange={event => setMode(event.target.value as ExplainMode)}>
          {Object.entries(MODE_LABEL).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </label>
      <label>Your question<textarea required value={question}
        onChange={event => { setQuestion(event.target.value); setHint(null); }}
        placeholder="For example: why does this happen?" /></label>
      <label>Your attempt so far (optional)<textarea value={attempt} maxLength={4000}
        onChange={event => setAttempt(event.target.value)}
        placeholder="Share your working and the AI will guide you to the next step." /></label>
      <div className="reader-actions">
        <button disabled={busy || !question.trim()}>{busy ? "Asking…" : "Ask AI"}</button>
        <button type="button" className="secondary" disabled={busy || !question.trim()}
          onClick={askGuidance}>Guide me step by step</button>
        <button type="button" className="secondary"
          disabled={busy || !question.trim() || (hint !== null && hint.status !== "ACTIVE")}
          onClick={askHint}>{hint ? "Next hint" : "Give me a hint"}</button>
      </div>
    </form>
    {error && <div role="alert" className="notice">
      <p style={{ margin: "0 0 0.4rem" }}>{error}</p>
      <p className="small" style={{ margin: "0 0 0.5rem" }}>AI assistance is unavailable right now. You can continue learning normally.</p>
      <button type="button" className="secondary small-btn" onClick={() => setShowStaticExample(v => !v)}>
        {showStaticExample ? "Hide static preview example" : "Show static preview example"}
      </button>
    </div>}
    {showStaticExample && (
      <div className="panel-subtle" aria-label="Static preview explanation example">
        <span className="badge status-preview">Static Preview Example — not generated by AI</span>
        <p style={{ margin: "0.5rem 0 0" }}>
          <strong>Example study breakdown:</strong> When solving a one-variable equation or analysing a biological process, identify what stays conserved (such as equality on both sides of an equation, or energy conversion in mitochondria) and check each intermediate step against the passage text.
        </p>
      </div>
    )}
    {guidance && <div role="status" aria-label="AI guidance" className="feedback-banner">
      <span className="badge status-active">Step-by-step guidance</span>
      <p>{guidance.response}</p>
    </div>}
    {hint && <div role="status" aria-label="AI hint" className="feedback-banner">
      {hint.hintLevel > 0 && <p className="muted"><strong>Hint {hint.hintLevel} of {hint.maxHintLevel}</strong></p>}
      <p>{hint.response}</p>
      {hint.status === "EXPIRED" && <button type="button" className="secondary"
        onClick={() => { setHint(null); setError(""); }}>Start new hints</button>}
    </div>}
    {result && <div role="status" aria-label="AI explanation" className="feedback-banner">
      <span className={`badge ${result.groundingStatus === "GROUNDED" ? "status-secure" : "status-developing"}`}>
        {result.groundingStatus === "GROUNDED" ? "Grounded in curriculum sources" : "Limited context"}
      </span>
      <p>{result.response}</p>
      {result.groundingStatus === "GROUNDED" && result.sources.length > 0 && <>
        <p className="muted">Sources:</p>
        <ul>{result.sources.map(source => <li key={source.sourceId}>{source.title ?? source.sourceType}</li>)}</ul>
      </>}
    </div>}
  </section>;
}
