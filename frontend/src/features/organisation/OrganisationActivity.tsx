"use client";
import { useApi } from "@/lib/api/useApi";

type Summary = { learnerCount: number; suppressed: boolean; activeLearners?: number; practiceCompleted?: number;
  assessmentsMarked?: number; resourcesOpened?: number };

/** FR-143: aggregates for an organisation's administrators; small groups are never broken down. */
export function OrganisationActivity({ organisationId }: { organisationId: string }) {
  const summary = useApi<Summary>(`analytics/organisations/${organisationId}`);
  if (!summary.data) return null;
  const data = summary.data;
  return <div role="group" aria-label="Organisation activity">
    <h3>Activity, last 30 days</h3>
    <p className="muted">Learners: {data.learnerCount}</p>
    {data.suppressed
      ? <p className="muted">Activity appears once at least 5 learners have joined, so nobody can be singled out.</p>
      : <ul>
        <li>Active learners: {data.activeLearners}</li>
        <li>Practice sets finished: {data.practiceCompleted}</li>
        <li>Assessments marked: {data.assessmentsMarked}</li>
        <li>Resources opened: {data.resourcesOpened}</li>
      </ul>}
  </div>;
}
