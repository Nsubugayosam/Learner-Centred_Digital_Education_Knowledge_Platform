"use client";
import { useEffect, useState } from "react";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Concept } from "@/lib/api/types";

type Context = { organisationId: string } | { coachRelationshipId: string };
type Assigned = { id: string; learnerId: string; activityType: string; conceptId: string; status: string;
  assignment: { organisationId?: string; coachRelationshipId?: string } };

const TYPES: Record<string, string> = { PRACTICE: "Practice", READING: "Reading", GUIDED_LEARNING: "Guided learning" };
const STATES: Record<string, string> = { PLANNED: "not started", ACTIVE: "in progress", COMPLETED: "completed" };

/** SR-LNG-004/005: a teacher or tutor assigns learning on a concept in a subject they teach or coach
 *  this learner in. The server checks the permission and the relationship; this form only offers the
 *  concepts of those subjects. Completion shows participation, never understanding. */
export function AssignLearning({ learnerId, subjectIds, context }: { learnerId: string; subjectIds: string[];
  context: Context }) {
  const [concepts, setConcepts] = useState<Concept[]>([]);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const assigned = useApi<Assigned[]>("learning/activities/assigned?limit=100");
  const subjectsKey = subjectIds.join(",");
  useEffect(() => {
    let current = true;
    Promise.all(subjectsKey.split(",").filter(Boolean).map(id => api<Concept[]>(`curriculum/subjects/${id}/concepts`)
      .catch(() => [] as Concept[]))).then(lists => { if (current) setConcepts(lists.flat()); });
    return () => { current = false; };
  }, [subjectsKey]);
  const conceptName = (id: string) => concepts.find(concept => concept.id === id)?.name ?? "Concept";
  const sameContext = (item: Assigned) => "organisationId" in context
    ? item.assignment.organisationId === context.organisationId
    : item.assignment.coachRelationshipId === context.coachRelationshipId;
  const mine = (assigned.data ?? []).filter(item => item.learnerId === learnerId && sameContext(item));

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget).entries());
    setBusy(true); setError(""); setMessage("");
    try {
      await api("learning/activities", "POST", { activityType: values.activityType, conceptId: values.conceptId,
        learnerId, ...context });
      assigned.reload(); setMessage("Assigned. The learner will see it in their activities.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Could not assign that."); }
    finally { setBusy(false); }
  }

  return <div role="group" aria-label="Assign learning">
    <form className="form" onSubmit={submit}>
      <label>Activity<select name="activityType" defaultValue="PRACTICE">
        {Object.entries(TYPES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select></label>
      <label>Concept<select name="conceptId" required defaultValue="">
        <option value="" disabled>Choose a concept</option>
        {concepts.map(concept => <option key={concept.id} value={concept.id}>{concept.name}</option>)}
      </select></label>
      <button disabled={busy || concepts.length === 0}>Assign</button>
    </form>
    {message && <p role="status">{message}</p>}
    {error && <p role="alert" className="notice">{error}</p>}
    {mine.length > 0 && <ul aria-label="Assigned learning">{mine.map(item => <li key={item.id}>
      {TYPES[item.activityType] ?? item.activityType}: {conceptName(item.conceptId)} · {STATES[item.status] ?? item.status}</li>)}</ul>}
  </div>;
}
