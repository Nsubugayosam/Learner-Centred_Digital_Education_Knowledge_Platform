"use client";
import { useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import { Feedback } from "@/components/Feedback";

type Notification = { id: string; type: string; title: string; body: string; link?: string;
  status: "UNREAD" | "READ"; createdAt: string };
type Preference = { type: string; enabled: boolean };

const TYPE_LABEL: Record<string, string> = { LEARNING_ASSIGNED: "Learning assigned to me",
  RESULT_PUBLISHED: "Assessment results" };

/** FR-139/140/141: a user's own in-app notifications and which kinds they receive. */
export function Notifications() {
  const notifications = useApi<Notification[]>("notifications?limit=50");
  const preferences = useApi<Preference[]>("notifications/preferences");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [filter, setFilter] = useState<"ALL" | "UNREAD">("ALL");

  async function act(action: () => Promise<unknown>, success: string, after: () => void) {
    setBusy(true); setError(""); setMessage("");
    try { await action(); after(); setMessage(success); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "That did not work. Please try again."); }
    finally { setBusy(false); }
  }

  const list = notifications.data ?? [];
  const visible = filter === "ALL" ? list : list.filter(item => item.status === "UNREAD");

  return <div className="page-shell">
    <Link className="back" href="/learn">← My learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">What is new for you</p>
        <h1>Notifications</h1>
        <p className="muted">Stay updated on assigned learning and published assessment results, with full control over which notifications you receive.</p>
      </div>
    </header>
    <Feedback loading={notifications.loading} error={notifications.error?.message} />
    {message && <p role="status" className="feedback-banner">{message}</p>}
    {error && <p role="alert" className="notice">{error}</p>}
    <div className="workspace-grid">
      <section className="panel" aria-label="Your notifications">
        <div className="page-header">
          <h2>Your notifications</h2>
          <div className="chip-row">
            <button type="button" className={filter === "ALL" ? "chip active" : "chip"} onClick={() => setFilter("ALL")}>All ({list.length})</button>
            <button type="button" className={filter === "UNREAD" ? "chip active" : "chip"} onClick={() => setFilter("UNREAD")}>Unread ({list.filter(i => i.status === "UNREAD").length})</button>
          </div>
        </div>
        {visible.length === 0 && !notifications.loading && <p className="muted">Nothing new. You will see assigned learning and
          assessment results here.</p>}
        {visible.map(item => <article className="saved-item" key={item.id} aria-label={item.title}>
          <div>
            <h3>{item.title}{item.status === "UNREAD" && <span className="badge status-active"> New</span>}</h3>
            <p>{item.body}</p>
            <p className="muted"><time dateTime={item.createdAt}>{new Date(item.createdAt).toLocaleString()}</time></p>
          </div>
          <div className="reader-actions">
            {item.link && <Link className="secondary" href={item.link}>Open</Link>}
            {item.status === "UNREAD" && <button className="secondary" disabled={busy} onClick={() => act(
              () => api(`notifications/${item.id}`, "PATCH", { status: "READ" }), "Marked as read.", notifications.reload)}>
              Mark as read</button>}
          </div>
        </article>)}
      </section>
      <section className="panel" aria-label="Notification settings">
        <span className="eyebrow">Channel Controls</span>
        <h2>Settings</h2>
        <p className="muted">Choose what appears here. Turning a kind off stops new ones; it never hides your learning.</p>
        <div className="form">
          {(preferences.data ?? []).map(item => <label key={item.type} className="panel-subtle" style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
            <span>{TYPE_LABEL[item.type] ?? item.type}</span>
            <input style={{ width: "auto" }} type="checkbox" checked={item.enabled} disabled={busy} onChange={event => act(
              () => api("notifications/preferences", "PATCH", { [item.type]: event.target.checked }), "Settings saved.",
              preferences.reload)} />
          </label>)}
        </div>
      </section>
    </div>
  </div>;
}
