"use client";
import { useApi } from "@/lib/api/useApi";

type Summary = { resourcesOpened: number; practiceCompleted: number; assessmentsMarked: number; activeDays: number };

/** FR-142: a learner's own activity summary from the read-only Analytics projection — never a grade or mastery. */
export function ActivitySummary({ learnerId }: { learnerId: string }) {
  const summary = useApi<Summary>(`analytics/learners/${learnerId}`);
  const s = summary.data;
  if (!s) return null;
  return <section className="panel" aria-label="My activity">
    <p className="eyebrow">Personal study activity</p>
    <h2>My activity, last 30 days</h2>
    <p className="muted">What you have worked on recently. Activity is not a grade or a measure of mastery.</p>
    <ul className="stat-grid">
      <li className="stat-card">Resources opened: {s.resourcesOpened}</li>
      <li className="stat-card">Practice sets finished: {s.practiceCompleted}</li>
      <li className="stat-card">Assessments marked: {s.assessmentsMarked}</li>
      <li className="stat-card">Active days: {s.activeDays}</li>
    </ul>
  </section>;
}
