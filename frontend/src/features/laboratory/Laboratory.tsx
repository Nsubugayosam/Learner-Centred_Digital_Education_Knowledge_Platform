"use client";
import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import { Feedback } from "@/components/Feedback";

type Version = { experimentId: string; versionId: string; versionNumber: number; title: string; subject: string;
  status: string; objective: string; safetyNote: string; conceptIds?: string[] };
type Decision = { fromStatus: string; toStatus: string; notes: string; decidedAt: string };
type ReviewVersion = { version: Version; decisions: Decision[] };
type AttemptSummary = { attemptId: string; experimentId: string; versionId: string; title: string;
  subject: string; status: "STARTED" | "COMPLETED"; startedAt: string; completedAt?: string;
  measurementsRecorded: number; observationsRecorded: number };
type Started = { attemptId: string };

const NEXT: Record<string, string> = { DRAFT: "REVIEW", REVIEW: "SCIENTIFICALLY_VALIDATED",
  SCIENTIFICALLY_VALIDATED: "EDUCATIONALLY_VALIDATED", EDUCATIONALLY_VALIDATED: "APPROVED", APPROVED: "PUBLISHED" };
const LABEL: Record<string, string> = { DRAFT: "Draft", REVIEW: "In review", SCIENTIFICALLY_VALIDATED: "Scientifically validated",
  EDUCATIONALLY_VALIDATED: "Educationally validated", APPROVED: "Approved", PUBLISHED: "Published",
  SUPERSEDED: "Superseded", ARCHIVED: "Archived" };

function ConceptLinks({ conceptIds }: { conceptIds?: string[] }) {
  if (!conceptIds || conceptIds.length === 0) return null;
  return <p className="muted">Linked concepts: {conceptIds.map((conceptId, index) => <span key={conceptId}>
    {index > 0 && ", "}<Link href={`/concepts/${conceptId}`}>Concept {index + 1}</Link></span>)}</p>;
}

function ForReview({ item, busy, act, open }: { item: ReviewVersion; busy: boolean;
  act: (action: () => Promise<unknown>, success: string) => void; open: (attemptId: string) => void }) {
  const [notes, setNotes] = useState("");
  const version = item.version;
  const next = NEXT[version.status];
  const canSendBack = version.status !== "DRAFT" && next !== undefined;
  const route = `laboratory/governance/versions/${version.versionId}`;
  function recordDecision(toStatus: string) {
    act(async () => {
      await api(`${route}/transitions`, "POST", { toStatus, notes: notes.trim() });
      setNotes("");
    }, "Decision recorded.");
  }
  return <article className="panel goal-card" aria-label={`Review ${version.title}`}>
    <div className="page-header">
      <h3>{version.title}</h3>
      <span className={`badge ${version.status === "PUBLISHED" ? "status-completed" : "status-active"}`}>
        {LABEL[version.status] ?? version.status}
      </span>
    </div>
    <p className="muted small">Version {version.versionNumber}</p>
    <p>{version.objective}</p>
    <ConceptLinks conceptIds={version.conceptIds} />
    <div className="reader-actions">
      <button className="secondary" disabled={busy} onClick={() => act(async () => {
        open((await api<Started>(`${route}/attempts`, "POST")).attemptId);
      }, "Opening the bench.")}>Try this as a reviewer</button>
    </div>
    {next && <form className="form" onSubmit={event => { event.preventDefault(); recordDecision(next); }}>
      <label>Reason for this decision<textarea value={notes} required maxLength={2000}
        onChange={event => setNotes(event.target.value)} /></label>
      <div className="reader-actions">
        <button disabled={busy || !notes.trim()}>Move to: {LABEL[next]}</button>
        {canSendBack && <button type="button" className="secondary" disabled={busy || !notes.trim()}
          onClick={() => recordDecision("DRAFT")}>Send back to draft</button>}
      </div>
    </form>}
    {item.decisions.length > 0 && <ul aria-label="Decisions">{item.decisions.map(decision => <li key={decision.decidedAt}>
      {LABEL[decision.toStatus] ?? decision.toStatus}: {decision.notes}</li>)}</ul>}
  </article>;
}

/** Discover experiments. Only published ones appear for learners; reviewers also see the pipeline. */
export function Laboratory() {
  const router = useRouter();
  const [subject, setSubject] = useState("");
  const [search, setSearch] = useState("");
  const [appliedPath, setAppliedPath] = useState("laboratory/experiments");
  const experiments = useApi<Version[]>(appliedPath);
  const attempts = useApi<AttemptSummary[]>("laboratory/attempts");
  const review = useApi<ReviewVersion[]>("laboratory/governance/versions");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const open = (attemptId: string) => router.push(`/laboratory/attempts/${attemptId}`);

  function applyFilter(nextSubject: string, nextSearch: string) {
    const params = new URLSearchParams();
    if (nextSubject) params.set("subject", nextSubject);
    if (nextSearch.trim()) params.set("q", nextSearch.trim());
    const qs = params.toString();
    setAppliedPath(qs ? `laboratory/experiments?${qs}` : "laboratory/experiments");
  }

  async function act(action: () => Promise<unknown>, success: string) {
    setBusy(true); setError(""); setMessage("");
    try { await action(); setMessage(success); review.reload(); experiments.reload(); attempts.reload(); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "That did not work. Please try again."); }
    finally { setBusy(false); }
  }

  const list = experiments.data ?? [];
  const history = attempts.data ?? [];
  return <div className="page-shell">
    <Link className="back" href="/learn">← My learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">Learn by doing · 2D Scientific Bench</p>
        <h1>Virtual Laboratory</h1>
        <p className="muted">Perform interactive 2D scientific experiments driven by authoritative scientific models, record measurements and observations, and maintain your private practical notebook.</p>
      </div>
    </header>
    <Feedback loading={experiments.loading} error={experiments.error?.message} />
    {message && <p role="status" className="feedback-banner">{message}</p>}
    {error && <p role="alert" className="notice">{error}</p>}
    <section className="panel" aria-label="Experiments">
      <h2>Experiments</h2>
      <form className="search-form panel-subtle" aria-label="Filter experiments" onSubmit={event => {
        event.preventDefault(); applyFilter(subject, search); }}>
        <label>Subject<select value={subject} onChange={event => {
          setSubject(event.target.value); applyFilter(event.target.value, search); }}>
          <option value="">All subjects</option>
          <option value="CHEMISTRY">Chemistry</option>
          <option value="PHYSICS">Physics</option>
          <option value="BIOLOGY">Biology</option>
        </select></label>
        <label>Search experiments<input type="search" value={search}
          onChange={event => setSearch(event.target.value)} placeholder="Search titration, flame test, neutralisation…" /></label>
        <button type="submit" className="secondary" disabled={busy}>Filter catalogue</button>
      </form>
      {list.length === 0 && !experiments.loading && <p className="muted">No experiments are available yet. Each one must be
        checked by a scientific and an educational reviewer before it opens to learners.</p>}
      <div className="card-grid">
        {list.map(item => <article className="panel goal-card" key={item.versionId} aria-label={item.title}>
          <span className="badge status-completed">{item.subject}</span>
          <h3>{item.title}</h3>
          <p>{item.objective}</p>
          <p className="muted small">{item.safetyNote}</p>
          <ConceptLinks conceptIds={item.conceptIds} />
          <div className="reader-actions">
            <button disabled={busy} onClick={() => act(async () => {
              open((await api<Started>(`laboratory/experiments/${item.experimentId}/attempts`, "POST")).attemptId);
            }, "Opening the bench.")}>Start experiment</button>
          </div>
        </article>)}
      </div>
    </section>
    {history.length > 0 && <section className="panel" aria-label="Your attempts">
      <h2>Your attempts</h2>
      <ul aria-label="Attempt history">{history.map(item => <li key={item.attemptId}>
        <Link href={`/laboratory/attempts/${item.attemptId}`}>{item.title}</Link>
        {" "}({item.status === "COMPLETED" ? "Completed" : "In progress"} · {item.measurementsRecorded} readings · {item.observationsRecorded} observations)
      </li>)}</ul>
    </section>}
    {review.data && <section className="panel" aria-label="Experiments for review">
      <div className="page-header">
        <div>
          <span className="eyebrow">Publication Governance Pipeline</span>
          <h2>For review</h2>
        </div>
        <span className="badge status-developing">Scientific &amp; Educational Gate</span>
      </div>
      <p className="muted">A trial run here is never recorded as learning. Publishing needs separate permission.</p>
      <div className="card-grid">
        {review.data.map(item => <ForReview key={item.version.versionId} item={item} busy={busy} act={act} open={open} />)}
      </div>
    </section>}
  </div>;
}
