"use client";
import Link from "next/link";
import { useState } from "react";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Profile, Subject } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { Frameworks } from "@/features/curriculum/Frameworks";
import { Goals } from "@/features/learning/Goals";

export function LearningHome() {
  const profile = useApi<Profile>("learners/me");
  const subjects = useApi<Subject[]>("curriculum/subjects");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  async function createProfile() {
    setBusy(true); setError("");
    try { await api("learners/me", "POST"); profile.reload(); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Please try again."); }
    finally { setBusy(false); }
  }
  return <div className="page-shell"><div className="page-heading"><p className="eyebrow">Personal learning</p>
    <h1>A little curiosity.<br />A new possibility.</h1><p>Choose a subject and explore the ideas inside it.</p></div>
    <Feedback loading={profile.loading} error={profile.error?.status === 404 ? error : profile.error?.message ?? error} />
    {profile.error?.status === 404 && <section className="panel welcome"><h2>Make this space yours</h2>
      <p>Create your learner profile to save reading positions and keep private notes. You don’t need a school or tutor.</p>
      <button onClick={createProfile} disabled={busy}>{busy ? "Creating…" : "Create learner profile"}</button></section>}
    {profile.data && <div className="status-strip"><span className="dot" /><strong>Your learner profile is ready</strong>
      <span>Independent learning · {profile.data.status.toLowerCase()}</span><Link href="/profile">Preferences ↗</Link></div>}
    {profile.data && <Goals />}
    <Frameworks />
    <div className="section-heading"><h2>Explore a subject</h2><Link href="/library">Browse all resources ↗</Link></div>
    <Feedback loading={subjects.loading} error={subjects.error?.message} />
    <div className="card-grid">{subjects.data?.map((subject, index) => <Link className="subject-card" href={`/subjects/${subject.id}`} key={subject.id}>
      <span className="card-number">{String(index + 1).padStart(2, "0")}</span><span className="eyebrow">Knowledge collection</span>
      <h3>{subject.name}</h3><p>Discover topics, concepts and useful reading.</p><span className="card-arrow" aria-hidden>↗</span></Link>)}</div>
    {subjects.data?.length === 0 && <p className="notice">No subjects have been published yet.</p>}
    <aside className="reading-reminder"><h2>Pick up where you left off</h2><p>Open a resource from the library to return to your last saved section. Reading progress records your place, not mastery.</p><Link href="/library">Go to the library →</Link></aside>
  </div>;
}
