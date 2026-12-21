"use client";
import { useEffect, useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";

type Activity = { id: string; activityType: "READING" | "GUIDED_LEARNING" | "PRACTICE"; conceptId: string | null;
  status: "PLANNED" | "ACTIVE" | "COMPLETED"; startedAt: string | null; completedAt: string | null;
  assignment?: { organisationId?: string; coachRelationshipId?: string } };
const pageSize = 10;
const names = { READING: "Reading", GUIDED_LEARNING: "Guided learning", PRACTICE: "Practice" };
const states = { PLANNED: "Planned", ACTIVE: "In progress", COMPLETED: "Completed" };
const badgeClass = { PLANNED: "status-neutral", ACTIVE: "status-active", COMPLETED: "status-completed" };

export function Activities() {
  const [offset, setOffset] = useState(0);
  const activities = useApi<Activity[]>(`learning/activities?limit=${pageSize}&offset=${offset}`);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [filter, setFilter] = useState<"ALL" | "PLANNED" | "ACTIVE" | "COMPLETED">("ALL");
  const { error: loadError, reload } = activities;

  useEffect(() => {
    if (loadError?.status !== 409) return;
    const timer = setTimeout(reload, 2000);
    return () => clearTimeout(timer);
  }, [loadError, reload]);

  async function create(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const activityType = new FormData(event.currentTarget).get("activityType");
    setBusy(true); setError(""); setMessage("");
    try {
      await api("learning/activities", "POST", { activityType });
      setOffset(0); setFilter("ALL"); reload(); setMessage("Your activity is planned.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Could not plan your activity."); }
    finally { setBusy(false); }
  }

  async function transition(activity: Activity) {
    const status = activity.status === "PLANNED" ? "ACTIVE" : "COMPLETED";
    setBusy(true); setError(""); setMessage("");
    try {
      await api(`learning/activities/${activity.id}`, "PATCH", { status });
      reload(); setMessage(status === "ACTIVE" ? "Your session has started." : "Your activity is complete.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Could not update your activity."); }
    finally { setBusy(false); }
  }

  const allItems = activities.data ?? [];
  const visibleItems = filter === "ALL" ? allItems : allItems.filter(item => item.status === filter);

  return <section aria-labelledby="activities-heading">
    <div className="section-heading">
      <div>
        <p className="eyebrow">Make time to learn</p>
        <h2 id="activities-heading">My activities</h2>
      </div>
      <div className="chip-row" aria-label="Filter activities by status">
        {(["ALL", "PLANNED", "ACTIVE", "COMPLETED"] as const).map(state => <button
          key={state}
          type="button"
          className={filter === state ? "chip active" : "chip"}
          onClick={() => setFilter(state)}
        >{state === "ALL" ? "All sessions" : states[state]}</button>)}
      </div>
    </div>
    <div className="goals-grid">
      <form className="panel form" onSubmit={create} aria-label="Plan a learning activity">
        <label>Activity type<select name="activityType" defaultValue="READING">
          <option value="READING">Reading</option>
          <option value="GUIDED_LEARNING">Guided learning</option>
        </select></label>
        <button disabled={busy || loadError?.status === 409}>Plan activity</button>
        <p className="muted">Completing an activity records what you did; it does not measure understanding.</p>
        {message && <p role="status" className="feedback-banner">{message}</p>}
        {error && <p role="alert" className="notice error">{error}</p>}
      </form>
      <div aria-live="polite">
        {activities.loading && <p role="status">Loading your activities...</p>}
        {loadError && <div role="alert" className="notice error">{loadError.message} <button onClick={reload}>Try again</button></div>}
        {activities.data?.length === 0 && <p className="panel">{offset ? "No more activities." : "You have no planned activities yet."}</p>}
        {visibleItems.map(activity => <article className="panel goal-card" key={activity.id} aria-label={`${names[activity.activityType]} activity`}>
          <div className="page-header">
            <h3>{names[activity.activityType]}</h3>
            <span className={`badge ${badgeClass[activity.status]}`}>{states[activity.status]}</span>
          </div>
          {activity.assignment && <p className="muted">Assigned by {activity.assignment.organisationId ? "your school" : "your tutor"}</p>}
          {activity.conceptId && <p><Link href={`/concepts/${activity.conceptId}`}>Open the concept</Link></p>}
          {activity.startedAt && <p className="muted">Started: <time dateTime={activity.startedAt}>{new Date(activity.startedAt).toLocaleString()}</time></p>}
          {activity.completedAt && <p className="muted">Finished: <time dateTime={activity.completedAt}>{new Date(activity.completedAt).toLocaleString()}</time></p>}
          {activity.status !== "COMPLETED" && <button disabled={busy} onClick={() => transition(activity)}>
            {activity.status === "PLANNED" ? "Start activity" : "Complete activity"}</button>}
        </article>)}
        {(offset > 0 || activities.data?.length === pageSize) && <div className="reader-actions" aria-label="Activity pages">
          <button className="secondary" disabled={offset === 0} onClick={() => setOffset(value => Math.max(0, value - pageSize))}>Previous activities</button>
          <button className="secondary" disabled={activities.data?.length !== pageSize} onClick={() => setOffset(value => value + pageSize)}>More activities</button>
        </div>}
      </div>
    </div>
  </section>;
}
