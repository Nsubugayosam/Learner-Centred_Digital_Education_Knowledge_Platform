"use client";

import { useEffect, useState } from "react";
import { api, ApiError } from "@/lib/api/client";

type AuditEvent = { auditEventId: string; eventType: string; category: string;
  actorType: string; actorUserId?: string; targetType: string; targetId: string;
  organisationId?: string; occurredAt: string };
type Filters = { category: string; eventType: string; targetId: string; organisationId: string;
  fromDate: string; toDate: string };
const PAGE_SIZE = 25;
const EMPTY: Filters = { category: "", eventType: "", targetId: "", organisationId: "", fromDate: "", toDate: "" };

export function AuditExplorer() {
  const [draft, setDraft] = useState<Filters>(EMPTY);
  const [filters, setFilters] = useState<Filters>(EMPTY);
  const [page, setPage] = useState(0);
  const [revision, setRevision] = useState(0);
  const [events, setEvents] = useState<AuditEvent[] | null>(null);
  const [hasNext, setHasNext] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    const params = new URLSearchParams({ limit: String(PAGE_SIZE + 1),
      offset: String(page * PAGE_SIZE) });
    for (const [key, value] of Object.entries(filters)) {
      if (value) params.set(key, value);
    }
    api<AuditEvent[]>(`audit/events?${params}`).then(result => {
      if (!active) return;
      setEvents(result.slice(0, PAGE_SIZE));
      setHasNext(result.length > PAGE_SIZE);
      setError("");
    }).catch(cause => {
      if (!active) return;
      setError(cause instanceof ApiError && cause.status === 403
        ? "Audit history requires AUDIT:VIEW permission."
        : "Audit events could not be loaded. Try again.");
      setEvents(null);
    });
    return () => { active = false; };
  }, [filters, page, revision]);

  function update(key: keyof Filters, value: string) {
    setDraft(previous => ({ ...previous, [key]: value }));
  }

  return <section className="panel" aria-labelledby="audit-explorer-heading">
    <h2 id="audit-explorer-heading">Platform audit events</h2>
    <p className="muted">Recent recorded actions from Audit. Filters narrow the history; operational logs are separate.</p>
    <form className="form" onSubmit={event => {
      event.preventDefault(); setError(""); setEvents(null); setPage(0);
      setFilters({ ...draft, eventType: draft.eventType.trim(),
        targetId: draft.targetId.trim(), organisationId: draft.organisationId.trim() });
      setRevision(value => value + 1);
    }}>
      <label>From date (UTC)<input type="date" min="0001-01-01" max={draft.toDate || "9999-12-31"}
        value={draft.fromDate} onChange={event => update("fromDate", event.target.value)} /></label>
      <label>Through date (UTC)<input type="date" min={draft.fromDate || "0001-01-01"} max="9999-12-31"
        value={draft.toDate} onChange={event => update("toDate", event.target.value)} /></label>
      {draft.fromDate && draft.toDate && draft.fromDate > draft.toDate &&
        <p role="alert">Choose an end date on or after the start date.</p>}
      <label>Category<select value={draft.category} onChange={event => update("category", event.target.value)}>
        <option value="">All categories</option>
        {["ACCESS_CONTROL", "ASSESSMENT", "CONTENT", "IDENTITY", "ORGANISATION", "SECURITY"]
          .map(value => <option key={value} value={value}>{value.replaceAll("_", " ")}</option>)}
      </select></label>
      <label>Event type<input value={draft.eventType} maxLength={100}
        onChange={event => update("eventType", event.target.value)} placeholder="e.g. RoleDeletedEvent" /></label>
      <label>Target ID<input value={draft.targetId} maxLength={100}
        onChange={event => update("targetId", event.target.value)} /></label>
      <label>Organisation ID<input value={draft.organisationId} pattern="[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}"
        onChange={event => update("organisationId", event.target.value)} /></label>
      <div className="button-row"><button type="submit">Apply filters</button>
        <button type="button" className="secondary" onClick={() => {
          setDraft(EMPTY); setFilters(EMPTY); setPage(0); setEvents(null); setError("");
          setRevision(value => value + 1);
        }}>Clear filters</button></div>
    </form>
    {error && <p role="alert">{error} <button type="button" className="secondary"
      onClick={() => { setError(""); setEvents(null); setRevision(value => value + 1); }}>Retry</button></p>}
    {!events && !error && <p role="status">Loading audit events…</p>}
    {events?.length === 0 && <p>No audit events match these filters.</p>}
    {events && events.length > 0 && <div className="table-wrap"><table>
      <thead><tr><th scope="col">Occurred (UTC)</th><th scope="col">Category</th>
        <th scope="col">Event</th><th scope="col">Actor</th><th scope="col">Target</th></tr></thead>
      <tbody>{events.map(item => <tr key={item.auditEventId}>
        <td>{item.occurredAt.replace("T", " ")}</td><td>{item.category}</td>
        <td>{item.eventType}</td><td>{item.actorUserId ?? item.actorType}</td>
        <td>{item.targetType}: {item.targetId}</td>
      </tr>)}</tbody></table></div>}
    {events && (page > 0 || hasNext) && <div className="button-row" aria-label="Audit event pages">
      <button type="button" className="secondary" disabled={page === 0}
        onClick={() => { setEvents(null); setPage(value => value - 1); }}>Previous audit page</button>
      <span>Page {page + 1}</span>
      <button type="button" className="secondary" disabled={!hasNext}
        onClick={() => { setEvents(null); setPage(value => value + 1); }}>Next audit page</button>
    </div>}
  </section>;
}
