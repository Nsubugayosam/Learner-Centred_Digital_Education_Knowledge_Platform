"use client";
import { useEffect, useState } from "react";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";

type Goal = { id: string; title: string; description: string | null; targetDate: string | null };
const pageSize = 20;

const GOAL_TEMPLATES = [
  { title: "Solve linear equations step by step", description: "Practise balancing equations and checking solutions by substitution." },
  { title: "Master acid-base titration concepts", description: "Read Chemistry Foundations and review equivalence-point calculations." },
  { title: "Complete two focused reading sessions", description: "Read passages in the Library and record private study notes." },
] as const;

export function Goals() {
  const [offset, setOffset] = useState(0);
  const goals = useApi<Goal[]>(`learning/goals?limit=${pageSize}&offset=${offset}`);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [draftTitle, setDraftTitle] = useState("");
  const [draftDescription, setDraftDescription] = useState("");
  const { error: loadError, reload } = goals;

  useEffect(() => {
    if (loadError?.status !== 409) return;
    const timer = setTimeout(reload, 2000);
    return () => clearTimeout(timer);
  }, [loadError, reload]);

  async function create(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = new FormData(form);
    const title = String(values.get("title") ?? "").trim();
    if (!title) { setError("Give your goal a short title."); return; }
    setBusy(true); setError(""); setMessage("");
    try {
      await api("learning/goals", "POST", {
        title,
        description: String(values.get("description") ?? "").trim() || null,
        targetDate: values.get("targetDate") || null,
      });
      form.reset();
      setDraftTitle("");
      setDraftDescription("");
      setOffset(0);
      reload();
      setMessage("Your goal is saved.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Could not save your goal."); }
    finally { setBusy(false); }
  }

  return <section aria-labelledby="goals-heading" className="goals-section">
    <div className="section-heading">
      <div>
        <p className="eyebrow">A direction for your learning</p>
        <h2 id="goals-heading">My goals</h2>
      </div>
      <p className="muted">Small, clear goals can help you choose what to explore next.</p>
    </div>
    <div className="goals-grid">
      <form className="panel form" onSubmit={create} aria-label="Create a learning goal">
        <div>
          <span className="eyebrow">Quick goal templates</span>
          <div className="chip-row">
            {GOAL_TEMPLATES.map(template => <button
              key={template.title}
              type="button"
              className="chip"
              onClick={() => { setDraftTitle(template.title); setDraftDescription(template.description); }}
            >{template.title}</button>)}
          </div>
        </div>
        <label>Goal title<input name="title" required maxLength={200} value={draftTitle} onChange={e => setDraftTitle(e.target.value)} placeholder="For example, solve linear equations" /></label>
        <label>How will you work towards it? (optional)<textarea name="description" maxLength={4000} value={draftDescription} onChange={e => setDraftDescription(e.target.value)} /></label>
        <label>Target date (optional)<input name="targetDate" type="date" /></label>
        <button disabled={busy || loadError?.status === 409}>{busy ? "Saving…" : "Save goal"}</button>
        {message && <p role="status" className="feedback-banner">{message}</p>}
        {error && <p role="alert" className="notice">{error}</p>}
      </form>
      <div aria-label="Saved learning goals">
        {goals.loading && <p role="status">Loading your goals…</p>}
        {loadError && <div className="notice" role="alert">
          {loadError.status === 409 ? "Getting your learning space ready. Your goals will appear shortly." : loadError.message}
          <button className="quiet" onClick={reload}>Try again</button>
        </div>}
        {goals.data?.length === 0 && <div className="panel">
          <h3>{offset ? "No more goals" : "What would you like to learn?"}</h3>
          <p className="muted">{offset ? "Return to the previous page to see your saved goals." : "You have no learning goals yet. Add your first goal to give your next session a direction."}</p>
        </div>}
        {goals.data?.map(goal => <article className="panel goal-card" key={goal.id}>
          <div className="page-header">
            <h3>{goal.title}</h3>
            <span className="badge status-active">Personal goal</span>
          </div>
          {goal.description && <p className="goal-description">{goal.description}</p>}
          {goal.targetDate && <p className="muted">Target: <time dateTime={goal.targetDate}>{goal.targetDate}</time></p>}
        </article>)}
        {(offset > 0 || goals.data?.length === pageSize) && <div className="reader-actions" aria-label="Goal pages">
          <button className="secondary" disabled={offset === 0} onClick={() => setOffset(value => Math.max(0, value - pageSize))}>Previous goals</button>
          <button className="secondary" disabled={goals.data?.length !== pageSize} onClick={() => setOffset(value => value + pageSize)}>More goals</button>
        </div>}
      </div>
    </div>
  </section>;
}
