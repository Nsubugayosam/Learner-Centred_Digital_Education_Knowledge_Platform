"use client";
import { useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Preferences, Profile as LearnerProfile } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";

export function Profile() {
  const profile = useApi<LearnerProfile>("learners/me");
  const preferences = useApi<Preferences>("learners/me/preferences");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  async function save(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); setBusy(true); setError(""); setMessage("");
    const values = Object.fromEntries(new FormData(event.currentTarget).entries());
    try {
      await api("learners/me", "PATCH", { preferredLanguage: values.preferredLanguage, educationLevelReference: values.educationLevelReference });
      await api("learners/me/preferences", "PUT", { textSize: values.textSize, theme: values.theme, assistance: values.assistance });
      profile.reload(); preferences.reload(); setMessage("Your preferences are saved.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Could not save your preferences."); }
    finally { setBusy(false); }
  }
  return <div className="page-shell narrow"><p className="eyebrow">Your learning, your way</p><h1>Learner profile</h1>
    <Feedback loading={profile.loading || preferences.loading} error={error || profile.error?.message || preferences.error?.message} />
    {profile.error?.status === 404 && <Link className="button" href="/learn">Set up your learner profile</Link>}
    {profile.data && preferences.data && <form className="panel form" onSubmit={save}>
      <p className="muted">Learner ID <code>{profile.data.id}</code></p><p>Status: {profile.data.status}</p>
      <label>Education level<input name="educationLevelReference" defaultValue={profile.data.educationLevelReference ?? ""} maxLength={128} placeholder="For example, Foundations" /></label>
      <label>Preferred language<select name="preferredLanguage" defaultValue={profile.data.preferredLanguage}><option value="en">English</option></select></label>
      <label>Reader text size<select name="textSize" defaultValue={preferences.data.textSize}><option value="small">Small</option><option value="medium">Medium</option><option value="large">Large</option></select></label>
      <label>Reader appearance<select name="theme" defaultValue={preferences.data.theme}><option value="system">Use device setting</option><option value="light">Light</option><option value="dark">Dark</option></select></label>
      <label>Preferred learning assistance<select name="assistance" defaultValue={preferences.data.assistance}><option value="guided">Step-by-step guidance</option><option value="concise">Concise explanations</option></select></label>
      <p className="muted">Your assistance preference is saved for future learning tools.</p>
      <button disabled={busy}>{busy ? "Saving…" : "Save preferences"}</button>{message && <p role="status">{message}</p>}
    </form>}
  </div>;
}
