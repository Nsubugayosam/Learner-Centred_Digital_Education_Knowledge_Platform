"use client";
import Link from "next/link";
import { useEffect, useState } from "react";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import { Feedback } from "@/components/Feedback";

type Status = "NEEDS_REVIEW" | "DEVELOPING" | "SECURE";
type ConceptProgress = { conceptId: string; status: Status; modelVersion: number;
  evidenceCount: number; correctTotal: number; possibleTotal: number; updatedAt: string };
type HistoryEntry = { status: Status; modelVersion: number; evidenceCount: number;
  correctTotal: number; possibleTotal: number; changedAt: string };
type Recommendation = { conceptId: string; reason: Status; suggestedActions: string[]; updatedAt: string };
type Evidence = { id: string; conceptId: string | null; evidenceType: string;
  score: number | null; maximumScore: number | null; occurredAt: string };
type ConceptName = { id: string; name: string };

const STATUS_LABEL: Record<Status, string> = {
  NEEDS_REVIEW: "Needs review", DEVELOPING: "Developing", SECURE: "Secure",
};
const STATUS_CLASS: Record<Status, string> = {
  NEEDS_REVIEW: "status-needs-review", DEVELOPING: "status-developing", SECURE: "status-secure",
};
const FILL_CLASS: Record<Status, string> = {
  NEEDS_REVIEW: "needs-review", DEVELOPING: "developing", SECURE: "secure",
};
const EVIDENCE_LABEL: Record<string, string> = {
  PRACTICE_COMPLETED: "Practice completed", ASSESSMENT_MARKED: "Assessment marked",
  REVISION_COMPLETED: "Revision completed", EXPERIMENT_EVIDENCE: "Experiment completed",
};
const ACTION_LINK: Record<string, (conceptId: string) => string> = {
  PRACTICE: conceptId => `/practice?conceptId=${conceptId}`,
  REVISION: conceptId => `/revision?conceptId=${conceptId}`,
};

function pct(correct: number, possible: number) {
  if (possible <= 0) return 0;
  return Math.max(0, Math.min(100, Math.round((correct / possible) * 100)));
}

export function ProgressOverview() {
  const progress = useApi<ConceptProgress[]>("progress/concepts?limit=100");
  const recommendations = useApi<Recommendation[]>("progress/recommendations?limit=100");
  const [evidenceOffset, setEvidenceOffset] = useState(0);
  const evidence = useApi<Evidence[]>(`progress/evidence?limit=10&offset=${evidenceOffset}`);
  const [names, setNames] = useState<Record<string, string>>({});
  const needsReview = progress.data?.filter(item => item.status === "NEEDS_REVIEW") ?? [];

  const conceptIdsKey = [...new Set([
    ...(progress.data ?? []).map(i => i.conceptId),
    ...(recommendations.data ?? []).map(i => i.conceptId),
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

  return <div className="page-shell">
    <Link className="back" href="/learn">← Back to my learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">What the evidence shows</p>
        <h1>My progress</h1>
        <p className="muted">Progress is interpreted from your practice, assessment and revision activity — not from what you have opened or read. A concept only changes status when real evidence does.</p>
      </div>
      <div className="reader-actions">
        <Link className="secondary" href="/practice">Practice with feedback</Link>
        <Link className="secondary" href="/revision">My revision</Link>
      </div>
    </header>
    <Feedback loading={progress.loading} error={progress.error?.message} />
    {progress.error && <button className="secondary" onClick={progress.reload}>Reload progress</button>}

    <section aria-labelledby="areas-to-revisit">
      <h2 id="areas-to-revisit">Areas to revisit</h2>
      {needsReview.length === 0 && progress.data
        && <p className="muted">Nothing needs review right now. Keep practising to build more evidence.</p>}
      <div className="card-grid">{needsReview.map(item => <article className="panel" key={item.conceptId}>
        <span className={`badge ${STATUS_CLASS[item.status]}`}>{STATUS_LABEL[item.status]}</span>
        {names[item.conceptId] && <h3>{names[item.conceptId]}</h3>}
        <div className="progress-track" aria-hidden="true">
          <div className={`progress-fill ${FILL_CLASS[item.status]}`} style={{ width: `${pct(item.correctTotal, item.possibleTotal)}%` }} />
        </div>
        <p>{item.correctTotal} / {item.possibleTotal} correct across {item.evidenceCount} piece(s) of evidence</p>
        <Link href={`/progress/${item.conceptId}`}>Why is this marked needs review?</Link>
      </article>)}</div>
    </section>

    <section aria-labelledby="recommendations">
      <h2 id="recommendations">Recommendations</h2>
      <Feedback loading={recommendations.loading} error={recommendations.error?.message} />
      {recommendations.data?.length === 0 && <p className="muted">No recommendations right now.</p>}
      <div className="card-grid">{recommendations.data?.map(item => <article className="panel goal-card" key={item.conceptId}>
        <span className={`badge ${STATUS_CLASS[item.reason]}`}>{STATUS_LABEL[item.reason]}</span>
        {names[item.conceptId] && <h3>{names[item.conceptId]}</h3>}
        <p><Link href={`/concepts/${item.conceptId}`}>Review the concept and reading</Link></p>
        <p>{item.suggestedActions.map((action, index) => {
          const link = ACTION_LINK[action];
          const label = action === "PRACTICE" ? "Practice this concept" : action === "REVISION" ? "Schedule revision" : action;
          return <span key={action}>{index > 0 && " · "}{link ? <Link href={link(item.conceptId)}>{label}</Link> : label}</span>;
        })}</p>
      </article>)}</div>
    </section>

    <section aria-labelledby="concept-progress">
      <h2 id="concept-progress">My concept progress</h2>
      {progress.data?.length === 0 && <p>You have no recorded progress yet. Practice or complete an assessment to begin.</p>}
      <div className="card-grid">{progress.data?.map(item => <Link className="subject-card" href={`/progress/${item.conceptId}`} key={item.conceptId}>
        <span className={`badge ${STATUS_CLASS[item.status]}`}>{STATUS_LABEL[item.status]}</span>
        {names[item.conceptId] && <h3>{names[item.conceptId]}</h3>}
        <div className="progress-track" aria-hidden="true">
          <div className={`progress-fill ${FILL_CLASS[item.status]}`} style={{ width: `${pct(item.correctTotal, item.possibleTotal)}%` }} />
        </div>
        <p>{item.correctTotal} / {item.possibleTotal} correct · {item.evidenceCount} piece(s) of evidence</p>
        <span className="card-arrow" aria-hidden>↗</span>
      </Link>)}</div>
    </section>

    <section aria-labelledby="my-evidence">
      <h2 id="my-evidence">My evidence</h2>
      <p className="muted">Evidence is immutable — it records what happened and is never rewritten.</p>
      <Feedback loading={evidence.loading} error={evidence.error?.message} />
      {evidence.error && <button className="secondary" onClick={evidence.reload}>Reload evidence</button>}
      {evidence.data?.length === 0 && <p className="muted">{evidenceOffset ? "No more evidence." : "Your evidence will appear here as you practise, are assessed, or complete revision."}</p>}
      {evidence.data?.map(item => <article className="panel goal-card" key={item.id}>
        <p><strong>{EVIDENCE_LABEL[item.evidenceType] ?? item.evidenceType}</strong>
          {item.score !== null && item.maximumScore !== null && ` · ${item.score}/${item.maximumScore}`}</p>
        <p className="muted"><time dateTime={item.occurredAt}>{new Date(item.occurredAt).toLocaleString()}</time></p>
        {item.conceptId && <Link href={`/progress/${item.conceptId}`}>View concept progress</Link>}
      </article>)}
      {(evidenceOffset > 0 || evidence.data?.length === 10) && <div className="reader-actions">
        <button disabled={evidenceOffset === 0} onClick={() => setEvidenceOffset(value => Math.max(0, value - 10))}>Previous evidence</button>
        <button disabled={evidence.data?.length !== 10} onClick={() => setEvidenceOffset(value => value + 10)}>More evidence</button>
      </div>}
    </section>
  </div>;
}

export function ConceptProgressDetail({ conceptId }: { conceptId: string }) {
  const current = useApi<ConceptProgress>(`progress/concepts/${conceptId}`);
  const history = useApi<HistoryEntry[]>(`progress/concepts/${conceptId}/history?limit=20`);
  const concept = useApi<ConceptName>(`curriculum/concepts/${conceptId}`);
  const notFound = current.error?.status === 404;
  return <div className="page-shell">
    <Link className="back" href="/progress">← Back to my progress</Link>
    <p className="eyebrow">Progress transparency</p>
    <h1>{concept.data?.name ? `${concept.data.name} — Why this status?` : "Why this status?"}</h1>
    <Feedback loading={current.loading} error={notFound ? undefined : current.error?.message} />
    {notFound && <p>You have no recorded progress for this concept yet.
      {" "}<Link href={`/concepts/${conceptId}`}>Review the concept and reading</Link> or{" "}
      <Link href={`/practice?conceptId=${conceptId}`}>start practising</Link> to begin building evidence.</p>}
    {current.data && <>
      <section className="panel" aria-label="Current status">
        <span className={`badge ${STATUS_CLASS[current.data.status]}`}>{STATUS_LABEL[current.data.status]}</span>
        <div className="progress-track" aria-hidden="true">
          <div className={`progress-fill ${FILL_CLASS[current.data.status]}`} style={{ width: `${pct(current.data.correctTotal, current.data.possibleTotal)}%` }} />
        </div>
        <p>{current.data.correctTotal} / {current.data.possibleTotal} correct across {current.data.evidenceCount} piece(s) of evidence.</p>
        <p className="muted">Model version {current.data.modelVersion} ·
          last updated <time dateTime={current.data.updatedAt}>{new Date(current.data.updatedAt).toLocaleString()}</time></p>
        <div className="reader-actions">
          <Link className="secondary" href={`/concepts/${conceptId}`}>Review the concept and reading</Link>
          <Link className="primary" href={`/practice?conceptId=${conceptId}`}>Practice this concept</Link>
          <Link className="secondary" href={`/revision?conceptId=${conceptId}`}>Schedule revision</Link>
        </div>
      </section>

      <section aria-labelledby="progress-history">
        <h2 id="progress-history">How this changed over time</h2>
        <Feedback loading={history.loading} error={history.error?.message} />
        {history.data?.length === 0 && <p>No recorded transitions yet — this status has not changed since it was first recorded.</p>}
        <ol>{history.data?.map((entry, index) => <li className="panel goal-card" key={`${entry.changedAt}-${index}`}>
          <span className={`badge ${STATUS_CLASS[entry.status]}`}>{STATUS_LABEL[entry.status]}</span>
          <p>{entry.correctTotal} / {entry.possibleTotal} correct across {entry.evidenceCount} piece(s) of evidence</p>
          <p className="muted"><time dateTime={entry.changedAt}>{new Date(entry.changedAt).toLocaleString()}</time></p>
        </li>)}</ol>
      </section>
    </>}
  </div>;
}
