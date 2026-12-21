"use client";
import Link from "next/link";
import { useState } from "react";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Profile, Subject } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { Frameworks } from "@/features/curriculum/Frameworks";
import { Goals } from "@/features/learning/Goals";
import { Activities } from "@/features/learning/Activities";
import { ActivitySummary } from "@/features/learning/ActivitySummary";
import { usePreviewStore } from "@/lib/preview/store";

export function LearningHome() {
  const profile = useApi<Profile>("learners/me");
  const subjects = useApi<Subject[]>("curriculum/subjects");
  const { state: preview } = usePreviewStore();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function createProfile() {
    setBusy(true); setError("");
    try { await api("learners/me", "POST"); profile.reload(); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Please try again."); }
    finally { setBusy(false); }
  }

  const bioCourse = preview.courses[0];
  const bioPos = preview.readingPositions[bioCourse?.resourceId ?? ""] ?? { paragraphIndex: 2, percentageComplete: 75 };
  const activeChapter = bioCourse?.chapters[bioPos.paragraphIndex] ?? bioCourse?.chapters[0];

  return <div className="page-shell">
    <div className="page-header">
      <div>
        <p className="eyebrow">Personal learning workspace</p>
        <h1>A little curiosity.<br />A new possibility.</h1>
        <p className="muted">Choose a subject, explore concepts, read at your pace, practise with feedback, and review your progress — no school membership required.</p>
      </div>
      <div className="reader-actions">
        <Link className="primary" href="/discover">Explore catalogue</Link>
        <Link className="secondary" href="/my-learning">Open my courses</Link>
        <Link className="secondary" href="/flashcards">Study flashcards</Link>
      </div>
    </div>
    <Feedback loading={profile.loading} error={profile.error?.status === 404 ? error : profile.error?.message ?? error} />
    {profile.error?.status === 404 && <section className="panel-accent welcome">
      <h2>Make this space yours</h2>
      <p>Create your learner profile to save reading positions and keep private notes. You don’t need a school or tutor.</p>
      <button onClick={createProfile} disabled={busy}>{busy ? "Creating…" : "Create learner profile"}</button>
    </section>}
    {profile.data && <div className="status-strip">
      <span className="dot" />
      <strong>Your learner profile is ready</strong>
      <span className="muted">Independent learning · {profile.data.status.toLowerCase()}</span>
      <Link href="/profile">Preferences ↗</Link>
    </div>}

    {bioCourse && (
      <section className="panel" aria-label="Continue where you left off">
        <div className="page-header">
          <div>
            <span className="eyebrow">Continue where you left off</span>
            <h2>{bioCourse.title}</h2>
            <p className="muted">{activeChapter?.title} · {bioPos.percentageComplete}% read</p>
          </div>
          <span className="badge status-preview">Preview course — saved on this device</span>
        </div>
        <div className="progress-track" aria-hidden="true">
          <div className="progress-fill" style={{ width: `${bioPos.percentageComplete}%` }} />
        </div>
        <div className="reader-actions">
          <Link className="primary" href={`/reader/${bioCourse.resourceId}`}>Continue lesson →</Link>
          <Link className="secondary" href={`/discover/${bioCourse.id}`}>Course outline</Link>
          <Link className="secondary" href={`/flashcards?deckId=${bioCourse.deckId}`}>Review flashcards</Link>
          <Link className="secondary" href="/calendar">View study calendar</Link>
        </div>
      </section>
    )}

    {profile.data && <section className="panel" aria-label="Practice and return to ideas">
      <p className="eyebrow">What would you like to do next?</p>
      <h2>Practice and return to ideas</h2>
      <div className="quick-actions-grid">
        <div className="action-card">
          <span className="eyebrow">Exploratory</span>
          <Link href="/practice">Practice with feedback</Link>
          <span className="muted">Try questions with hints, explanations, and retries.</span>
        </div>
        <div className="action-card">
          <span className="eyebrow">Retention</span>
          <Link href="/revision">My revision</Link>
          <span className="muted">Schedule and complete concept revision sessions.</span>
        </div>
        <div className="action-card">
          <span className="eyebrow">Official check</span>
          <Link href="/assessments">Assessments</Link>
          <span className="muted">Attempt published assessments and view results.</span>
        </div>
        <div className="action-card">
          <span className="eyebrow">Evidence-based</span>
          <Link href="/progress">My progress</Link>
          <span className="muted">See concept status, recommendations, and evidence.</span>
        </div>
      </div>
    </section>}
    {profile.data && <ActivitySummary learnerId={profile.data.id} />}
    {profile.data && <Goals />}
    {profile.data && <Activities />}
    <Frameworks />
    <div className="section-heading"><h2>Explore a subject</h2><Link href="/library">Browse all resources ↗</Link></div>
    <Feedback loading={subjects.loading} error={subjects.error?.message} />
    <div className="card-grid">{subjects.data?.map((subject, index) => <Link className="subject-card" href={`/subjects/${subject.id}`} key={subject.id}>
      <span className="card-number">{String(index + 1).padStart(2, "0")}</span><span className="eyebrow">Knowledge collection</span>
      <h3>{subject.name}</h3><p className="muted">Discover topics, concepts and useful reading.</p><span className="card-arrow" aria-hidden>↗</span></Link>)}</div>
    {subjects.data?.length === 0 && <p className="notice">No subjects have been published yet.</p>}
    <aside className="reading-reminder"><h2>Pick up where you left off</h2><p className="muted">Open a resource from the library to return to your last saved section. Reading progress records your place, not mastery.</p><Link href="/library">Go to the library →</Link></aside>
  </div>;
}
