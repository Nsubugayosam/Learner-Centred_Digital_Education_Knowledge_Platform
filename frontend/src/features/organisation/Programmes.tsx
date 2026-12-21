"use client";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Subject } from "@/lib/api/types";
import { LearnerProgress } from "@/features/coaching/Coaching";
import { AssignLearning } from "@/features/learning/AssignLearning";

type Programme = { programmeId: string; name: string; description?: string; startDate?: string; endDate?: string;
  status: string };
type Cohort = { cohortId: string; programmeId: string; name: string; status: string };
type Place = { enrolmentId: string; cohortId: string; learnerId: string; status: string };
type Teaching = { assignmentId: string; cohortId: string; educatorUserId: string; subjectId: string; status: string;
  mine: boolean };
type Member = { membershipId: string; userId: string; learnerId?: string; membershipRole: string; status: string };
type Act = (action: () => Promise<unknown>, success: string, after?: () => void) => void;

function ManageCohort({ organisationId, cohort, places, teachers, members, subjects, subjectName, act, busy, reload }: {
  organisationId: string; cohort: Cohort; places: Place[]; teachers: Teaching[]; members: Member[];
  subjects: Subject[]; subjectName: (id: string) => string; act: Act; busy: boolean; reload: () => void }) {
  const learners = members.filter(member => member.membershipRole === "LEARNER" && member.status === "ACTIVE"
    && member.learnerId && !places.some(place => place.learnerId === member.learnerId));
  const educators = members.filter(member => member.membershipRole === "EDUCATOR" && member.status === "ACTIVE");
  function place(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const learnerId = String(new FormData(event.currentTarget).get("learnerId"));
    act(() => api(`organisations/${organisationId}/cohort-enrolments`, "POST", { cohortId: cohort.cohortId, learnerId }),
      "Learner placed.", reload);
  }
  function assign(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget).entries());
    act(() => api(`organisations/${organisationId}/cohort-assignments`, "POST", { cohortId: cohort.cohortId,
      educatorUserId: values.educatorUserId, subjectId: values.subjectId }), "Educator assigned.", reload);
  }
  return <div className="saved-item" role="group" aria-label={`Cohort ${cohort.name}`}>
    <h5>{cohort.name}</h5>
    <p className="muted">Learners: {places.length === 0 ? "none yet" : ""}</p>
    <ul>{places.map(entry => <li key={entry.enrolmentId}><code>{entry.learnerId}</code></li>)}</ul>
    <p className="muted">Educators: {teachers.length === 0 ? "none yet" : ""}</p>
    <ul>{teachers.map(entry => <li key={entry.assignmentId}>{subjectName(entry.subjectId)} · <code>{entry.educatorUserId}</code></li>)}</ul>
    {learners.length > 0 && <form className="form" onSubmit={place}>
      <label>Learner<select name="learnerId" required>
        {learners.map(member => <option key={member.membershipId} value={member.learnerId}>{member.learnerId}</option>)}
      </select></label>
      <button disabled={busy}>Place learner</button></form>}
    {educators.length > 0 && <form className="form" onSubmit={assign}>
      <label>Educator<select name="educatorUserId" required>
        {educators.map(member => <option key={member.membershipId} value={member.userId}>{member.userId}</option>)}
      </select></label>
      <label>Subject<select name="subjectId" required defaultValue="">
        <option value="" disabled>Choose a subject</option>
        {subjects.map(subject => <option key={subject.id} value={subject.id}>{subject.name}</option>)}
      </select></label>
      <button disabled={busy}>Assign educator</button></form>}
  </div>;
}

function ManageProgrammes({ organisationId, programmes, cohorts, places, teachers, subjects, subjectName, act, busy, reload }: {
  organisationId: string; programmes: Programme[]; cohorts: Cohort[]; places: Place[]; teachers: Teaching[];
  subjects: Subject[]; subjectName: (id: string) => string; act: Act; busy: boolean; reload: () => void }) {
  const members = useApi<Member[]>(`organisations/${organisationId}/memberships`);
  const refresh = () => { reload(); members.reload(); };
  function createProgramme(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = Object.fromEntries(new FormData(form).entries());
    act(() => api(`organisations/${organisationId}/programmes`, "POST", { name: String(values.programmeName).trim(),
      startDate: values.startDate || undefined, endDate: values.endDate || undefined }),
    "Programme created.", () => { form.reset(); refresh(); });
  }
  function addCohort(programmeId: string, event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const name = String(new FormData(form).get("cohortName")).trim();
    act(() => api(`organisations/${organisationId}/cohorts`, "POST", { programmeId, name }), "Cohort added.",
      () => { form.reset(); refresh(); });
  }
  return <div role="group" aria-label="Programmes">
    <h3>Programmes</h3>
    {programmes.length === 0 && <p className="muted">No programmes yet, for example a holiday course or an exam group.</p>}
    {programmes.map(programme => <div className="saved-item" role="group" key={programme.programmeId}
      aria-label={`Programme ${programme.name}`}>
      <h4>{programme.name}</h4>
      {(programme.startDate || programme.endDate) && <p className="muted">{programme.startDate ?? "…"} to {programme.endDate ?? "…"}</p>}
      {cohorts.filter(cohort => cohort.programmeId === programme.programmeId).map(cohort => <ManageCohort
        key={cohort.cohortId} organisationId={organisationId} cohort={cohort}
        places={places.filter(entry => entry.cohortId === cohort.cohortId)}
        teachers={teachers.filter(entry => entry.cohortId === cohort.cohortId)} members={members.data ?? []}
        subjects={subjects} subjectName={subjectName} act={act} busy={busy} reload={refresh} />)}
      <form className="form" onSubmit={event => addCohort(programme.programmeId, event)}>
        <label>Cohort name<input name="cohortName" required maxLength={120} /></label>
        <button disabled={busy}>Add cohort</button>
      </form>
    </div>)}
    <form className="form" onSubmit={createProgramme}>
      <label>Programme name<input name="programmeName" required maxLength={120} /></label>
      <label>Starts (optional)<input name="startDate" type="date" /></label>
      <label>Ends (optional)<input name="endDate" type="date" /></label>
      <button disabled={busy}>Create programme</button>
    </form>
  </div>;
}

/** Roadmap 79 / FR-022: programmes and cohorts for any organisation type. An administrator manages
 *  them; an educator sees only the cohorts they teach, and progress only in the subjects they teach. */
export function Programmes({ organisationId, admin, act, busy }: { organisationId: string; admin: boolean;
  act: Act; busy: boolean }) {
  const programmes = useApi<Programme[]>(`organisations/${organisationId}/programmes`);
  const cohorts = useApi<Cohort[]>(`organisations/${organisationId}/cohorts`);
  const places = useApi<Place[]>(`organisations/${organisationId}/cohort-enrolments`);
  const teachers = useApi<Teaching[]>(`organisations/${organisationId}/cohort-assignments`);
  const subjects = useApi<Subject[]>("curriculum/subjects");
  const subjectName = (id: string) => subjects.data?.find(subject => subject.id === id)?.name ?? "Subject";
  const reload = () => { programmes.reload(); cohorts.reload(); places.reload(); teachers.reload(); };
  const active = <T extends { status: string }>(rows: T[] | undefined) => (rows ?? []).filter(row => row.status === "ACTIVE");
  const livePlaces = active(places.data);
  const liveTeaching = active(teachers.data);
  const teaching = (cohorts.data ?? []).filter(cohort => liveTeaching.some(entry => entry.mine && entry.cohortId === cohort.cohortId));

  return <div role="group" aria-label="Programmes and cohorts">
    {admin && <ManageProgrammes organisationId={organisationId} programmes={programmes.data ?? []}
      cohorts={cohorts.data ?? []} places={livePlaces} teachers={liveTeaching} subjects={subjects.data ?? []}
      subjectName={subjectName} act={act} busy={busy} reload={reload} />}
    {teaching.length > 0 && <div role="group" aria-label="Cohorts you teach">
      <h3>Cohorts you teach</h3>
      {teaching.map(cohort => <div className="saved-item" role="group" key={cohort.cohortId} aria-label={`Teaching ${cohort.name}`}>
        <h4>{cohort.name}</h4>
        <p className="muted">You teach {liveTeaching.filter(entry => entry.mine && entry.cohortId === cohort.cohortId)
          .map(entry => subjectName(entry.subjectId)).join(", ")} here.</p>
        {livePlaces.filter(entry => entry.cohortId === cohort.cohortId).length === 0
          && <p className="muted">No learners placed yet.</p>}
        {livePlaces.filter(entry => entry.cohortId === cohort.cohortId).map(entry => <div key={entry.enrolmentId}
          role="group" aria-label={`Learner ${entry.learnerId}`}>
          <p><code>{entry.learnerId}</code></p><LearnerProgress learnerId={entry.learnerId} />
          <AssignLearning learnerId={entry.learnerId} context={{ organisationId }}
            subjectIds={liveTeaching.filter(own => own.mine && own.cohortId === cohort.cohortId).map(own => own.subjectId)} />
        </div>)}
      </div>)}
    </div>}
  </div>;
}
