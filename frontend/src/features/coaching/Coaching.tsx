"use client";
import { useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Profile, Subject } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { AssignLearning } from "@/features/learning/AssignLearning";

type Relationship = { relationshipId: string; learnerId: string; tutorUserId: string; subjectId: string;
  status: "PENDING" | "ACTIVE" | "DECLINED" | "ENDED"; startDate?: string; endDate?: string; endedReason?: string;
  viewerRole: "TUTOR" | "LEARNER" };

type TutorProgress = { conceptId: string; status: string; evidenceCount: number; correctTotal: number; possibleTotal: number };
type ConceptName = { id: string; name: string };

/** A tutor's or teacher's view: only concepts in subjects they coach or teach this learner; the
 *  server enforces that scope (also used by the school view). */
export function LearnerProgress({ learnerId }: { learnerId: string }) {
  const [rows, setRows] = useState<(TutorProgress & { name: string })[] | null>(null);
  const [error, setError] = useState("");
  async function load() {
    setError("");
    try {
      const progress = await api<TutorProgress[]>(`progress/learners/${learnerId}/concepts`);
      const named = await Promise.all(progress.map(async item => {
        const concept = await api<ConceptName>(`curriculum/concepts/${item.conceptId}`).catch(() => null);
        return { ...item, name: concept?.name ?? "Concept" };
      }));
      setRows(named);
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Progress is not available."); }
  }
  return <div>
    <button className="secondary" type="button" onClick={load}>View progress</button>
    {error && <p role="alert" className="notice">{error}</p>}
    {rows && <ul aria-label="Learner progress">{rows.length === 0
      ? <li className="muted">No progress you can see yet.</li>
      : rows.map(row => <li key={row.conceptId}>{row.name}: {row.status.replace("_", " ").toLowerCase()}
        {" "}({row.correctTotal} of {row.possibleTotal} from {row.evidenceCount} activities)</li>)}</ul>}
  </div>;
}

/** SR-ORG-005/006/007: a tutor proposes a subject-scoped relationship; only the learner can
 *  accept it, and either side can end it. Access that depends on it stops when it ends. */
export function Coaching() {
  const profile = useApi<Profile>("learners/me");
  const subjects = useApi<Subject[]>("curriculum/subjects");
  const relationships = useApi<Relationship[]>("organisations/coach-relationships");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [copied, setCopied] = useState(false);
  const subjectName = (id: string) => subjects.data?.find(subject => subject.id === id)?.name ?? "Subject";

  async function act(action: () => Promise<unknown>, success: string) {
    setBusy(true); setError(""); setMessage("");
    try { await action(); relationships.reload(); setMessage(success); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "That did not work. Please try again."); }
    finally { setBusy(false); }
  }

  function propose(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = Object.fromEntries(new FormData(form).entries());
    void act(async () => {
      await api("organisations/coach-relationships", "POST", {
        learnerId: String(values.learnerId).trim(), subjectId: values.subjectId,
        endDate: values.endDate ? values.endDate : undefined });
      form.reset();
    }, "Request sent. It only starts if the learner accepts it.");
  }

  const mine = profile.data;
  const list = relationships.data ?? [];
  const asLearner = list.filter(item => item.viewerRole === "LEARNER");
  const asTutor = list.filter(item => item.viewerRole === "TUTOR");
  const end = (item: Relationship) => act(
    () => api(`organisations/coach-relationships/${item.relationshipId}/end`, "POST"), "Relationship ended.");

  return <div className="page-shell">
    <Link className="back" href="/learn">← My learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">People who help you learn · Consent-based scope</p>
        <h1>Tutors and coaches</h1>
        <p className="muted">A tutor can only see what you have agreed to, for one subject, for as long as the
          relationship lasts. You can end it at any time.</p>
      </div>
    </header>
    <Feedback loading={profile.loading || relationships.loading}
      error={relationships.error?.message ?? (profile.error && profile.error.status !== 404 ? profile.error.message : undefined)} />
    {message && <p role="status" className="feedback-banner">{message}</p>}
    {error && <p role="alert" className="notice">{error}</p>}

    {mine && <section className="panel-accent" aria-label="Your learner ID">
      <div className="page-header">
        <div>
          <span className="eyebrow">Consent Key</span>
          <h2>Your learner ID</h2>
          <p className="muted">Share this with a tutor so they can send you a request. Nothing happens until you accept.</p>
        </div>
        <div className="id-chip">
          <code data-testid="learner-id">{mine.id}</code>
          <button type="button" className="quiet" onClick={() => {
            if (typeof navigator !== "undefined" && navigator.clipboard) {
              void navigator.clipboard.writeText(mine.id).then(() => { setCopied(true); setTimeout(() => setCopied(false), 2000); });
            }
          }}>{copied ? "Copied!" : "Copy"}</button>
        </div>
      </div>
    </section>}

    <div className="workspace-grid">
      <section className="panel" aria-label="Requests and tutors for you">
        <span className="eyebrow">Learner View</span>
        <h2>Your tutors</h2>
        {asLearner.length === 0 && <p className="muted">No tutor requests yet.</p>}
        {asLearner.map(item => <div className="saved-item" key={item.relationshipId}>
          <div>
            <span className={`badge ${item.status === "ACTIVE" ? "status-completed" : item.status === "PENDING" ? "status-active" : "status-neutral"}`}>
              {item.status}
            </span>
            <p><strong>{subjectName(item.subjectId)}</strong> — {item.status === "PENDING" ? "waiting for your answer"
              : item.status.toLowerCase()}{item.endDate ? ` · until ${item.endDate}` : ""}</p>
          </div>
          {item.status === "PENDING" && <div className="reader-actions">
            <button disabled={busy} onClick={() => act(() => api(`organisations/coach-relationships/${item.relationshipId}`,
              "PATCH", { status: "ACTIVE" }), "Accepted. This tutor can now help with that subject.")}>Accept</button>
            <button className="secondary" disabled={busy} onClick={() => act(() => api(
              `organisations/coach-relationships/${item.relationshipId}`, "PATCH", { status: "DECLINED" }), "Declined.")}>Decline</button></div>}
          {item.status === "ACTIVE" && <button className="quiet danger" disabled={busy} onClick={() => end(item)}>End this relationship</button>}
        </div>)}
      </section>

      <section className="panel" aria-label="Learners you tutor">
        <span className="eyebrow">Tutor Workspace</span>
        <h2>Learners you tutor</h2>
        <form className="form" onSubmit={propose}>
          <label>Learner ID<input name="learnerId" required placeholder="Ask the learner to share their ID" /></label>
          <label>Subject<select name="subjectId" required defaultValue="">
            <option value="" disabled>Choose a subject</option>
            {(subjects.data ?? []).map(subject => <option key={subject.id} value={subject.id}>{subject.name}</option>)}
          </select></label>
          <label>Ends on (optional)<input name="endDate" type="date" /></label>
          <button disabled={busy}>Send request</button>
        </form>
        {asTutor.map(item => <div className="saved-item" key={item.relationshipId}>
          <p><strong>{subjectName(item.subjectId)}</strong> — {item.status.toLowerCase()}{item.endDate ? ` · until ${item.endDate}` : ""}</p>
          {item.status === "ACTIVE" && <LearnerProgress learnerId={item.learnerId} />}
          {item.status === "ACTIVE" && <AssignLearning learnerId={item.learnerId} subjectIds={[item.subjectId]}
            context={{ coachRelationshipId: item.relationshipId }} />}
          {(item.status === "ACTIVE" || item.status === "PENDING") && <button className="quiet danger" disabled={busy}
            onClick={() => end(item)}>{item.status === "PENDING" ? "Withdraw request" : "End this relationship"}</button>}
        </div>)}
      </section>
    </div>
  </div>;
}
