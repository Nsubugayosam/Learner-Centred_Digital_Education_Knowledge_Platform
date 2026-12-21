"use client";
import { useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Preferences, Profile as LearnerProfile } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { resetPreviewStore } from "@/lib/preview/store";

export function Profile() {
  const profile = useApi<LearnerProfile>("learners/me");
  const preferences = useApi<Preferences>("learners/me/preferences");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [copied, setCopied] = useState(false);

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

  function copyLearnerId(id: string) {
    if (typeof navigator !== "undefined" && navigator.clipboard) {
      void navigator.clipboard.writeText(id).then(() => {
        setCopied(true);
        setTimeout(() => setCopied(false), 2000);
      });
    }
  }

  function handleResetPreview() {
    resetPreviewStore();
    setMessage("Preview demonstration data in this browser has been reset to baseline.");
  }

  return <div className="page-shell">
    <Link className="back" href="/learn">← Back to my learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">Your learning, your way</p>
        <h1>Learner profile</h1>
        <p className="muted">Configure your personal learning identity, reading typography, appearance theme, and AI study assistance style.</p>
      </div>
      <div className="reader-actions">
        <Link className="secondary" href="/notifications">Notification settings</Link>
        <Link className="secondary" href="/login">Account &amp; password</Link>
      </div>
    </header>
    <Feedback loading={profile.loading || preferences.loading} error={error || profile.error?.message || preferences.error?.message} />
    {profile.error?.status === 404 && <div className="panel-accent">
      <h2>No learner profile yet</h2>
      <p>Create your independent learner profile on the learning dashboard to save reading positions and preferences.</p>
      <Link className="button" href="/learn">Set up your learner profile</Link>
    </div>}
    {message && !profile.data && <p role="status" className="feedback-banner">{message}</p>}
    {(!profile.data || !preferences.data) && !profile.loading && !preferences.loading && (
      <section className="panel" aria-label="Local preview workspace controls">
        <span className="eyebrow">Preview Workspace Controls</span>
        <h2>Local Preview Data &amp; Account Access</h2>
        <p className="muted">Reset browser-local demonstration courses, flashcards, and assignments to baseline at any time.</p>
        <div className="reader-actions">
          <button type="button" className="secondary" onClick={handleResetPreview}>
            Reset preview data
          </button>
          <Link className="primary" href="/login">Sign in to manage server preferences</Link>
        </div>
      </section>
    )}
    {profile.data && preferences.data && <div className="workspace-grid">
      <form className="panel form" onSubmit={save}>
        <div className="page-header">
          <div>
            <span className="eyebrow">Stable Learner Identity</span>
            <h2>Preferences &amp; accessibility</h2>
          </div>
          <span className="badge status-secure">Status: {profile.data.status}</span>
        </div>
        <div className="id-chip">
          <span className="muted small">Learner ID</span>
          <code>{profile.data.id}</code>
          <button type="button" className="quiet" onClick={() => copyLearnerId(profile.data!.id)}>
            {copied ? "Copied!" : "Copy ID"}
          </button>
        </div>
        <label>Education level<input name="educationLevelReference" defaultValue={profile.data.educationLevelReference ?? ""} maxLength={128} placeholder="For example, Foundations" /></label>
        <label>Preferred language<select name="preferredLanguage" defaultValue={profile.data.preferredLanguage}><option value="en">English</option></select></label>
        <label>Reader text size<select name="textSize" defaultValue={preferences.data.textSize}><option value="small">Small</option><option value="medium">Medium</option><option value="large">Large</option></select></label>
        <label>Reader appearance<select name="theme" defaultValue={preferences.data.theme}><option value="system">Use device setting</option><option value="light">Light</option><option value="dark">Dark</option></select></label>
        <label>Preferred learning assistance<select name="assistance" defaultValue={preferences.data.assistance}><option value="guided">Step-by-step guidance</option><option value="concise">Concise explanations</option></select></label>
        <p className="muted">Your assistance preference is saved for future learning tools.</p>
        <button disabled={busy}>{busy ? "Saving…" : "Save preferences"}</button>
        {message && <p role="status" className="feedback-banner">{message}</p>}
      </form>

      <aside className="panel" aria-label="Identity and privacy summary">
        <span className="eyebrow">Independent Learner Architecture</span>
        <h2>Your data stays yours</h2>
        <p className="muted">Your account signs you in, while your learner profile holds your study goals, reading bookmarks, private notes, practice attempts, and explainable progress.</p>
        <div className="card-grid">
          <div className="panel-subtle">
            <strong>Reader appearance</strong>
            <p className="muted small">Active size: <strong>{preferences.data.textSize}</strong> · Theme: <strong>{preferences.data.theme}</strong></p>
            <Link href="/library">Open Library Reader →</Link>
          </div>
          <div className="panel-subtle">
            <strong>Optional connections</strong>
            <p className="muted small">Connect with a subject tutor or school at any time without losing your personal study history.</p>
            <Link href="/coaching">Manage Tutors →</Link>
          </div>
          <div className="panel-subtle">
            <strong>Notification &amp; security settings</strong>
            <p className="muted small">Manage in-app notification channels or use the real authentication flow to reset your password.</p>
            <div className="reader-actions">
              <Link className="secondary small-btn" href="/notifications">Notifications</Link>
              <Link className="secondary small-btn" href="/login">Account security</Link>
            </div>
          </div>
          <div className="panel-subtle">
            <strong>Local Preview Data</strong>
            <p className="muted small">Reset browser-local demonstration courses, flashcards, and assignments without affecting your live account.</p>
            <button type="button" className="secondary small-btn" onClick={handleResetPreview}>
              Reset preview data
            </button>
          </div>
        </div>
      </aside>
    </div>}
  </div>;
}
