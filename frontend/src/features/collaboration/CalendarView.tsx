"use client";
import Link from "next/link";
import { useState } from "react";
import { useApi } from "@/lib/api/useApi";
import { OriginBadge, PreviewBanner } from "@/components/PreviewBanner";
import { relativeIsoDate, usePreviewStore, type PreviewCalendarEvent } from "@/lib/preview/store";

type RealRevision = { id: string; conceptId: string; scheduledAt: string; status: "SCHEDULED" | "COMPLETED" };

export function CalendarView() {
  const realRevisions = useApi<RealRevision[]>("learning/revision?limit=25");
  const { state: preview, update } = usePreviewStore();
  const [viewMode, setViewMode] = useState<"AGENDA" | "WEEK">("AGENDA");
  const [typeFilter, setTypeFilter] = useState<string>("ALL");
  const [showAdd, setShowAdd] = useState(false);
  const [selectedEvent, setSelectedEvent] = useState<PreviewCalendarEvent | null>(preview.calendarEvents[0] ?? null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const filteredEvents = preview.calendarEvents
    .filter(ev => (typeFilter === "ALL" ? true : ev.eventType === typeFilter))
    .sort((a, b) => `${a.date}T${a.startTime}`.localeCompare(`${b.date}T${b.startTime}`));

  function addEvent(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setMessage("");
    const form = event.currentTarget;
    const data = new FormData(form);
    const title = String(data.get("title") ?? "").trim();
    const eventType = String(data.get("eventType") ?? "Personal") as PreviewCalendarEvent["eventType"];
    const subjectName = String(data.get("subjectName") ?? "Biology");
    const date = String(data.get("date") ?? relativeIsoDate(2));
    const startTime = String(data.get("startTime") ?? "09:00");
    const endTime = String(data.get("endTime") ?? "10:00");
    const description = String(data.get("description") ?? "").trim();

    if (!title) {
      setError("Give your event a title.");
      return;
    }
    if (endTime <= startTime) {
      setError("End time must be after start time.");
      return;
    }

    const created: PreviewCalendarEvent = {
      id: `preview-event-${Date.now()}`,
      title,
      eventType,
      subjectName,
      date,
      startTime,
      endTime,
      description: description || `${eventType} session for ${subjectName}.`,
      linkedRoute: "/my-learning",
      origin: "local-preview",
    };

    update(prev => ({
      ...prev,
      calendarEvents: [...prev.calendarEvents, created],
    }));
    setSelectedEvent(created);
    setShowAdd(false);
    form.reset();
    setMessage("Preview event saved on this device — not synced to a server calendar.");
  }

  return (
    <div className="page-shell">
      <header className="page-header">
        <div>
          <p className="eyebrow">Schedule, Deadlines &amp; Revision</p>
          <h1>Calendar</h1>
          <p className="muted">View your study schedule, upcoming deadlines, and revision sessions. Times are displayed in your device timezone.</p>
        </div>
        <div className="reader-actions">
          <button
            type="button"
            className={viewMode === "AGENDA" ? "chip active" : "chip"}
            onClick={() => setViewMode("AGENDA")}
          >
            Agenda View
          </button>
          <button
            type="button"
            className={viewMode === "WEEK" ? "chip active" : "chip"}
            onClick={() => setViewMode("WEEK")}
          >
            Week Grid
          </button>
          <button type="button" className="primary" onClick={() => setShowAdd(v => !v)}>
            {showAdd ? "Close form" : "+ Add Preview Event"}
          </button>
        </div>
      </header>

      <PreviewBanner
        title="Calendar · Synced revision sessions & relative-date preview schedule"
        detail="Real scheduled concept revisions come from the Learning Service when signed in; preview events are derived relative to today and stay on this device."
      />

      {message && <p role="status" className="feedback-banner">{message}</p>}
      {error && <p role="alert" className="notice">{error}</p>}

      {showAdd && (
        <form className="panel-accent form" onSubmit={addEvent} aria-label="Add preview calendar event">
          <h2>Add a preview calendar event</h2>
          <label>Event title<input name="title" required maxLength={140} placeholder="For example, Biology Chapter 4 Review" /></label>
          <div className="card-grid">
            <label>
              Event type
              <select name="eventType" defaultValue="Personal">
                <option value="Personal">Personal</option>
                <option value="Classes">Classes</option>
                <option value="Assignments">Assignments</option>
                <option value="Assessments">Assessments</option>
                <option value="Study Groups">Study Groups</option>
              </select>
            </label>
            <label>
              Subject
              <select name="subjectName" defaultValue="Biology">
                <option value="Biology">Biology</option>
                <option value="Chemistry">Chemistry</option>
                <option value="Mathematics">Mathematics</option>
              </select>
            </label>
            <label>Date<input name="date" type="date" required defaultValue={relativeIsoDate(2)} /></label>
            <label>Start time<input name="startTime" type="time" required defaultValue="09:00" /></label>
            <label>End time<input name="endTime" type="time" required defaultValue="10:00" /></label>
          </div>
          <label>Description<textarea name="description" maxLength={500} placeholder="Optional notes for this study block…" /></label>
          <div className="reader-actions">
            <button type="submit">Save preview event</button>
            <button type="button" className="secondary" onClick={() => setShowAdd(false)}>Cancel</button>
          </div>
        </form>
      )}

      <div className="chip-row" aria-label="Filter calendar by event type">
        {["ALL", "Classes", "Assignments", "Assessments", "Study Groups", "Personal"].map(t => (
          <button
            key={t}
            type="button"
            className={typeFilter === t ? "chip active" : "chip"}
            onClick={() => setTypeFilter(t)}
          >
            {t === "ALL" ? "All Event Types" : t}
          </button>
        ))}
      </div>

      <div className="workspace-grid">
        <div>
          {realRevisions.data && realRevisions.data.length > 0 && (
            <section className="panel" aria-label="Synced concept revisions">
              <div className="page-header">
                <h2>Synced Concept Revisions</h2>
                <OriginBadge origin="server" label="Synced with Learning Service" />
              </div>
              {realRevisions.data.map(rev => (
                <div className="saved-item" key={rev.id}>
                  <div>
                    <strong>Concept Revision ({rev.status.toLowerCase()})</strong>
                    <p className="muted small">{new Date(rev.scheduledAt).toLocaleString()}</p>
                  </div>
                  <Link className="secondary" href={`/revision?conceptId=${rev.conceptId}`}>Open revision →</Link>
                </div>
              ))}
            </section>
          )}

          <section className="panel" aria-label="Upcoming schedule">
            <div className="page-header">
              <h2>{viewMode === "AGENDA" ? "Schedule Agenda" : "7-Day Schedule"} ({filteredEvents.length})</h2>
              <OriginBadge origin="local-preview" label="Preview events — saved on this device" />
            </div>

            {filteredEvents.length === 0 && <p className="muted">No events match your current filter.</p>}

            {filteredEvents.map(ev => (
              <article
                key={ev.id}
                className="panel goal-card"
                style={{ borderColor: selectedEvent?.id === ev.id ? "var(--accent)" : undefined }}
              >
                <div className="page-header">
                  <div>
                    <span className="eyebrow">{ev.date} · {ev.startTime} – {ev.endTime}</span>
                    <h3>{ev.title}</h3>
                  </div>
                  <span className="badge status-neutral">{ev.eventType}</span>
                </div>
                <p className="muted">{ev.description}</p>
                <div className="reader-actions">
                  <button type="button" className="secondary" onClick={() => setSelectedEvent(ev)}>
                    Inspect event
                  </button>
                  <Link className="secondary" href={ev.linkedRoute}>Open linked activity →</Link>
                </div>
              </article>
            ))}
          </section>
        </div>

        <aside className="panel" aria-label="Selected event details">
          <span className="eyebrow">Event Detail</span>
          {selectedEvent ? (
            <>
              <h2>{selectedEvent.title}</h2>
              <OriginBadge origin="local-preview" label="Preview event — saved on this device" />
              <p style={{ marginTop: "0.75rem" }}>{selectedEvent.description}</p>
              <div className="panel-subtle">
                <p style={{ margin: "0.2rem 0" }}><strong>Date:</strong> {selectedEvent.date}</p>
                <p style={{ margin: "0.2rem 0" }}><strong>Time:</strong> {selectedEvent.startTime} – {selectedEvent.endTime}</p>
                <p style={{ margin: "0.2rem 0" }}><strong>Category:</strong> {selectedEvent.eventType}</p>
                <p style={{ margin: "0.2rem 0" }}><strong>Subject:</strong> {selectedEvent.subjectName}</p>
              </div>
              <div className="reader-actions">
                <Link className="primary" href={selectedEvent.linkedRoute}>Go to related workspace →</Link>
                <Link className="secondary" href="/revision">Schedule real concept revision</Link>
              </div>
            </>
          ) : (
            <p className="muted">Select an event to inspect its details.</p>
          )}
        </aside>
      </div>
    </div>
  );
}
