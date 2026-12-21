"use client";
import Link from "next/link";
import { useEffect, useState } from "react";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import { Feedback } from "@/components/Feedback";

type Revision = { id: string; conceptId: string; scheduledAt: string; status: "SCHEDULED" | "COMPLETED"; completedAt: string | null };
type ConceptName = { id: string; name: string };

function presetDateTime(daysAhead: number): string {
  const date = new Date(Date.now() + daysAhead * 86400000);
  date.setHours(9, 0, 0, 0);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T09:00`;
}

export function RevisionPlanner({ conceptId }: { conceptId?: string }) {
  const [offset, setOffset] = useState(0);
  const revisions = useApi<Revision[]>(`learning/revision?limit=10&offset=${offset}`);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [scheduledAtInput, setScheduledAtInput] = useState("");
  const [names, setNames] = useState<Record<string, string>>({});

  const conceptIdsKey = [...new Set([
    ...(conceptId ? [conceptId] : []),
    ...(revisions.data ?? []).map(item => item.conceptId),
  ])].join(",");

  useEffect(() => {
    if (!conceptIdsKey) return;
    let active = true;
    Promise.all(conceptIdsKey.split(",").filter(Boolean).map(async id => {
      try {
        const c = await api<ConceptName>(`curriculum/concepts/${id}`);
        return [id, c.name] as const;
      } catch {
        return [id, ""] as const;
      }
    })).then(entries => {
      if (active) setNames(Object.fromEntries(entries.filter(([, name]) => Boolean(name))));
    });
    return () => { active = false; };
  }, [conceptIdsKey]);

  async function act(path: string, body: object, success: string) {
    setBusy(true); setError(""); setMessage("");
    try { await api(path, "POST", body); revisions.reload(); setMessage(success); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Could not save revision."); }
    finally { setBusy(false); }
  }

  return <div className="page-shell">
    <Link className="back" href="/learn">← Back to my learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">Return to an idea · Spaced retention</p>
        <h1>My revision</h1>
        <p className="muted">Choose when to revisit a concept. Mark it complete after you revise; completion records your activity, not mastery.</p>
      </div>
      <div className="reader-actions">
        <Link className="secondary" href="/practice">Practice with feedback</Link>
        <Link className="secondary" href="/progress">My progress</Link>
      </div>
    </header>

    {conceptId ? <form className="panel-accent form" aria-label="Schedule revision" onSubmit={event => {
      event.preventDefault();
      const date = String(new FormData(event.currentTarget).get("scheduledAt"));
      void act("learning/revision", { conceptId, scheduledAt: new Date(date).toISOString() }, "Revision scheduled.");
    }}>
      <div className="page-header">
        <div>
          <span className="eyebrow">Selected concept</span>
          <h2>{names[conceptId] ?? "Schedule concept revision"}</h2>
        </div>
        <Link className="secondary" href={`/concepts/${conceptId}`}>Review the selected concept</Link>
      </div>
      <div>
        <span className="small muted">Quick schedule presets:</span>
        <div className="chip-row">
          <button type="button" className="chip" onClick={() => setScheduledAtInput(presetDateTime(1))}>Tomorrow 09:00</button>
          <button type="button" className="chip" onClick={() => setScheduledAtInput(presetDateTime(3))}>In 3 days</button>
          <button type="button" className="chip" onClick={() => setScheduledAtInput(presetDateTime(7))}>In 1 week</button>
        </div>
      </div>
      <label>Revision date and time<input type="datetime-local" name="scheduledAt" required value={scheduledAtInput} onChange={e => setScheduledAtInput(e.target.value)} /></label>
      <p className="muted">Times use your device timezone. This plan does not send reminders.</p>
      <div className="reader-actions">
        <button disabled={busy}>Schedule revision</button>
      </div>
    </form> : <div className="panel-subtle">
      <p>Choose a concept from <Link href="/learn">your subjects</Link> or <Link href="/practice">review a practice attempt</Link> to schedule revision.</p>
    </div>}

    <Feedback loading={revisions.loading} error={error || revisions.error?.message} />
    {message && <p role="status" className="feedback-banner">{message}</p>}
    {revisions.error && <button className="secondary" onClick={revisions.reload}>Reload revision</button>}
    {revisions.data?.length === 0 && <p className="muted">{offset ? "No more revision activities." : "You have no revision activities yet."}</p>}
    <div className="card-grid">
      {revisions.data?.map(revision => <article className="panel goal-card" key={revision.id} aria-label="Revision activity">
        <span className={`badge ${revision.status === "COMPLETED" ? "status-completed" : "status-active"}`}>
          {revision.status === "COMPLETED" ? "Completed" : "Scheduled"}
        </span>
        <h2>{revision.status === "COMPLETED" ? "Revision completed" : "Scheduled revision"}</h2>
        {names[revision.conceptId] && <p><strong>{names[revision.conceptId]}</strong></p>}
        <p className="muted">Scheduled: <time dateTime={revision.scheduledAt}>{new Date(revision.scheduledAt).toLocaleString()}</time></p>
        <div className="reader-actions">
          <Link className="secondary" href={`/concepts/${revision.conceptId}`}>Revisit concept and reading</Link>
          <Link className="secondary" href={`/practice?conceptId=${revision.conceptId}`}>Practice this concept</Link>
        </div>
        {revision.completedAt && <p className="muted">Completed: <time dateTime={revision.completedAt}>{new Date(revision.completedAt).toLocaleString()}</time></p>}
        {revision.status === "SCHEDULED" && <button disabled={busy}
          onClick={() => act(`learning/revision/${revision.id}/complete`, {}, "Revision completed.")}>Complete revision</button>}
      </article>)}
    </div>
    {(offset > 0 || revisions.data?.length === 10) && <div className="reader-actions">
      <button disabled={offset === 0} onClick={() => setOffset(value => Math.max(0, value - 10))}>Previous revision</button>
      <button disabled={revisions.data?.length !== 10} onClick={() => setOffset(value => value + 10)}>More revision</button>
    </div>}
  </div>;
}
