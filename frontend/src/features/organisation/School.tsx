"use client";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Subject } from "@/lib/api/types";
import { LearnerProgress } from "@/features/coaching/Coaching";
import { AssignLearning } from "@/features/learning/AssignLearning";

type SchoolClass = { classId: string; name: string; academicYearId?: string; status: string };
type Enrolment = { enrolmentId: string; classId: string; learnerId: string; streamId?: string; status: string };
type Assignment = { assignmentId: string; classId: string; educatorUserId: string; subjectId: string;
  status: string; mine: boolean };
type Member = { membershipId: string; userId: string; learnerId?: string; membershipRole: string; status: string };
type Year = { academicYearId: string; name: string; startDate: string; endDate: string; status: string };
type Stream = { streamId: string; classId: string; name: string; status: string };
type Offering = { subjectOfferingId: string; subjectId: string; academicYearId?: string; status: string };
type Act = (action: () => Promise<unknown>, success: string, after?: () => void) => void;

function ManageClass({ organisationId, item, yearName, enrolled, teachers, members, streams, offered, subjectName,
  act, busy, reload }: {
  organisationId: string; item: SchoolClass; yearName?: string; enrolled: Enrolment[]; teachers: Assignment[];
  members: Member[]; streams: Stream[]; offered: string[]; subjectName: (id: string) => string; act: Act;
  busy: boolean; reload: () => void }) {
  const learners = members.filter(member => member.membershipRole === "LEARNER" && member.status === "ACTIVE"
    && member.learnerId && !enrolled.some(entry => entry.learnerId === member.learnerId));
  const educators = members.filter(member => member.membershipRole === "EDUCATOR" && member.status === "ACTIVE");
  const streamName = (id?: string) => streams.find(stream => stream.streamId === id)?.name;
  function enrol(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget).entries());
    act(() => api(`organisations/${organisationId}/enrolments`, "POST", { classId: item.classId,
      learnerId: values.learnerId, streamId: values.streamId || undefined }), "Learner enrolled.", reload);
  }
  function assign(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget).entries());
    act(() => api(`organisations/${organisationId}/educator-assignments`, "POST", { classId: item.classId,
      educatorUserId: values.educatorUserId, subjectId: values.subjectId }), "Teacher assigned.", reload);
  }
  function addStream(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const name = String(new FormData(form).get("streamName")).trim();
    act(() => api(`organisations/${organisationId}/streams`, "POST", { classId: item.classId, name }),
      "Stream added.", () => { form.reset(); reload(); });
  }
  return <div className="saved-item" role="group" aria-label={`Class ${item.name}${yearName ? ` (${yearName})` : ""}`}>
    <h4>{item.name}{yearName && <span className="muted"> · {yearName}</span>}</h4>
    <p className="muted">Streams: {streams.length === 0 ? "none" : streams.map(stream => stream.name).join(", ")}</p>
    <p className="muted">Learners: {enrolled.length === 0 ? "none yet" : ""}</p>
    <ul>{enrolled.map(entry => <li key={entry.enrolmentId}><code>{entry.learnerId}</code>
      {streamName(entry.streamId) && ` · ${streamName(entry.streamId)}`}</li>)}</ul>
    <p className="muted">Teachers: {teachers.length === 0 ? "none yet" : ""}</p>
    <ul>{teachers.map(entry => <li key={entry.assignmentId}>{subjectName(entry.subjectId)} · <code>{entry.educatorUserId}</code></li>)}</ul>
    <form className="form" onSubmit={addStream}>
      <label>Stream name<input name="streamName" required maxLength={60} /></label>
      <button disabled={busy}>Add stream</button></form>
    {learners.length > 0 && <form className="form" onSubmit={enrol}>
      <label>Learner<select name="learnerId" required>
        {learners.map(member => <option key={member.membershipId} value={member.learnerId}>{member.learnerId}</option>)}
      </select></label>
      {streams.length > 0 && <label>Stream<select name="streamId" defaultValue="">
        <option value="">No stream</option>
        {streams.map(stream => <option key={stream.streamId} value={stream.streamId}>{stream.name}</option>)}
      </select></label>}
      <button disabled={busy}>Enrol</button></form>}
    {educators.length > 0 && offered.length === 0
      && <p className="muted">Offer a subject for this class&apos;s year before assigning teachers.</p>}
    {educators.length > 0 && offered.length > 0 && <form className="form" onSubmit={assign}>
      <label>Teacher<select name="educatorUserId" required>
        {educators.map(member => <option key={member.membershipId} value={member.userId}>{member.userId}</option>)}
      </select></label>
      <label>Subject<select name="subjectId" required defaultValue="">
        <option value="" disabled>Choose a subject</option>
        {offered.map(id => <option key={id} value={id}>{subjectName(id)}</option>)}
      </select></label>
      <button disabled={busy}>Assign teacher</button></form>}
  </div>;
}

/** FR-018 / FR-021: academic years and the subjects the school offers, in every year or one year. */
function YearsAndOfferings({ organisationId, years, offerings, subjects, subjectName, act, busy, reload }: {
  organisationId: string; years: Year[]; offerings: Offering[]; subjects: Subject[];
  subjectName: (id: string) => string; act: Act; busy: boolean; reload: () => void }) {
  const yearName = (id?: string) => years.find(year => year.academicYearId === id)?.name;
  function addYear(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = Object.fromEntries(new FormData(form).entries());
    act(() => api(`organisations/${organisationId}/academic-years`, "POST", { name: String(values.yearName).trim(),
      startDate: values.startDate, endDate: values.endDate }), "Academic year added.", () => { form.reset(); reload(); });
  }
  function offer(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = Object.fromEntries(new FormData(form).entries());
    act(() => api(`organisations/${organisationId}/subject-offerings`, "POST", { subjectId: values.subjectId,
      academicYearId: values.academicYearId || undefined }), "Subject offered.", () => { form.reset(); reload(); });
  }
  return <>
    <div role="group" aria-label="Academic years">
      <h3>Academic years</h3>
      {years.length === 0 && <p className="muted">No academic years yet. Classes can exist without one.</p>}
      <ul>{years.map(year => <li key={year.academicYearId}>{year.name} ({year.startDate} to {year.endDate})</li>)}</ul>
      <form className="form" onSubmit={addYear}>
        <label>Year name<input name="yearName" required maxLength={60} /></label>
        <label>Starts<input name="startDate" type="date" required /></label>
        <label>Ends<input name="endDate" type="date" required /></label>
        <button disabled={busy}>Add year</button>
      </form>
    </div>
    <div role="group" aria-label="Subjects offered">
      <h3>Subjects offered</h3>
      {offerings.length === 0 && <p className="muted">No subjects offered yet. Teachers can only be assigned offered subjects.</p>}
      <ul>{offerings.filter(item => item.status === "ACTIVE").map(item => <li key={item.subjectOfferingId}>
        {subjectName(item.subjectId)} · {yearName(item.academicYearId) ?? "every year"}</li>)}</ul>
      <form className="form" onSubmit={offer}>
        <label>Subject<select name="subjectId" required defaultValue="">
          <option value="" disabled>Choose a subject</option>
          {subjects.map(subject => <option key={subject.id} value={subject.id}>{subject.name}</option>)}
        </select></label>
        <label>Offered in<select name="academicYearId" defaultValue="">
          <option value="">Every year</option>
          {years.map(year => <option key={year.academicYearId} value={year.academicYearId}>{year.name}</option>)}
        </select></label>
        <button disabled={busy}>Offer subject</button>
      </form>
    </div>
  </>;
}

function ManageClasses({ organisationId, classes, enrolments, assignments, subjectName, subjects, act, busy, reload }: {
  organisationId: string; classes: SchoolClass[]; enrolments: Enrolment[]; assignments: Assignment[];
  subjectName: (id: string) => string; subjects: Subject[]; act: Act; busy: boolean; reload: () => void }) {
  const members = useApi<Member[]>(`organisations/${organisationId}/memberships`);
  const years = useApi<Year[]>(`organisations/${organisationId}/academic-years`);
  const offerings = useApi<Offering[]>(`organisations/${organisationId}/subject-offerings`);
  const streams = useApi<Stream[]>(`organisations/${organisationId}/streams`);
  const refresh = () => { reload(); members.reload(); years.reload(); offerings.reload(); streams.reload(); };
  const yearName = (id?: string) => (years.data ?? []).find(year => year.academicYearId === id)?.name;
  // A subject offered in every year, or in this class's own year.
  const offeredFor = (item: SchoolClass) => [...new Set((offerings.data ?? []).filter(offer => offer.status === "ACTIVE"
    && (!offer.academicYearId || offer.academicYearId === item.academicYearId)).map(offer => offer.subjectId))];
  function createClass(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = Object.fromEntries(new FormData(form).entries());
    act(() => api(`organisations/${organisationId}/classes`, "POST", { name: String(values.className).trim(),
      academicYearId: values.academicYearId || undefined }), "Class created.", () => { form.reset(); refresh(); });
  }
  return <>
    <YearsAndOfferings organisationId={organisationId} years={years.data ?? []} offerings={offerings.data ?? []}
      subjects={subjects} subjectName={subjectName} act={act} busy={busy} reload={refresh} />
    <div role="group" aria-label="Classes">
      <h3>Classes</h3>
      {classes.length === 0 && <p className="muted">No classes yet.</p>}
      {classes.map(item => <ManageClass key={item.classId} organisationId={organisationId} item={item}
        yearName={yearName(item.academicYearId)}
        enrolled={enrolments.filter(entry => entry.classId === item.classId)}
        teachers={assignments.filter(entry => entry.classId === item.classId)}
        streams={(streams.data ?? []).filter(stream => stream.classId === item.classId && stream.status === "ACTIVE")}
        offered={offeredFor(item)} members={members.data ?? []} subjectName={subjectName} act={act} busy={busy}
        reload={refresh} />)}
      <form className="form" onSubmit={createClass}>
        <label>Class name<input name="className" required maxLength={120} /></label>
        {(years.data ?? []).length > 0 && <label>Academic year<select name="academicYearId" defaultValue="">
          <option value="">No academic year</option>
          {(years.data ?? []).map(year => <option key={year.academicYearId} value={year.academicYearId}>{year.name}</option>)}
        </select></label>}
        <button disabled={busy}>Create class</button>
      </form>
    </div>
  </>;
}

/** SR-ORG-004: academic years, classes, streams, subject offerings, enrolment and educator assignment
 *  inside a school. An administrator manages them; a teacher sees only the classes they teach, and
 *  progress only in the subjects they teach. */
export function School({ organisationId, admin, act, busy }: { organisationId: string; admin: boolean;
  act: Act; busy: boolean }) {
  const classes = useApi<SchoolClass[]>(`organisations/${organisationId}/classes`);
  const enrolments = useApi<Enrolment[]>(`organisations/${organisationId}/enrolments`);
  const assignments = useApi<Assignment[]>(`organisations/${organisationId}/educator-assignments`);
  const subjects = useApi<Subject[]>("curriculum/subjects");
  const subjectName = (id: string) => subjects.data?.find(subject => subject.id === id)?.name ?? "Subject";
  const reload = () => { classes.reload(); enrolments.reload(); assignments.reload(); };
  const active = <T extends { status: string }>(rows: T[] | undefined) => (rows ?? []).filter(row => row.status === "ACTIVE");
  const liveEnrolments = active(enrolments.data);
  const liveAssignments = active(assignments.data);
  const teaching = (classes.data ?? []).filter(item => liveAssignments.some(entry => entry.mine && entry.classId === item.classId));

  return <div role="group" aria-label="School">
    {admin && <ManageClasses organisationId={organisationId} classes={classes.data ?? []}
      enrolments={liveEnrolments} assignments={liveAssignments} subjectName={subjectName}
      subjects={subjects.data ?? []} act={act} busy={busy} reload={reload} />}
    {teaching.length > 0 && <div role="group" aria-label="Classes you teach">
      <h3>Classes you teach</h3>
      {teaching.map(item => <div className="saved-item" role="group" key={item.classId} aria-label={`Teaching ${item.name}`}>
        <h4>{item.name}</h4>
        <p className="muted">You teach {liveAssignments.filter(entry => entry.mine && entry.classId === item.classId)
          .map(entry => subjectName(entry.subjectId)).join(", ")}. You see each learner&apos;s progress only in
          the subjects you teach or coach them in.</p>
        {liveEnrolments.filter(entry => entry.classId === item.classId).length === 0
          && <p className="muted">No learners enrolled yet.</p>}
        {liveEnrolments.filter(entry => entry.classId === item.classId).map(entry => <div key={entry.enrolmentId}
          role="group" aria-label={`Learner ${entry.learnerId}`}>
          <p><code>{entry.learnerId}</code></p><LearnerProgress learnerId={entry.learnerId} />
          <AssignLearning learnerId={entry.learnerId} context={{ organisationId }}
            subjectIds={liveAssignments.filter(own => own.mine && own.classId === item.classId).map(own => own.subjectId)} />
        </div>)}
      </div>)}
    </div>}
  </div>;
}
