"use client";
import { useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Profile } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { School } from "./School";
import { Programmes } from "./Programmes";
import { OrganisationActivity } from "./OrganisationActivity";

type MyMembership = { membershipId: string; membershipRole: string; status: string };
type Organisation = { organisationId: string; organisationType: string; name: string; status: string;
  myMemberships: MyMembership[] };
type Membership = { membershipId: string; userId: string; learnerId?: string; membershipRole: string;
  status: string; endedReason?: string };

const TYPE_LABEL: Record<string, string> = { SCHOOL: "School", COACHING_CENTRE: "Coaching centre",
  ACADEMY: "Academy", EDUCATIONAL_PROGRAMME: "Educational programme" };
const ROLE_LABEL: Record<string, string> = { LEARNER: "Learner", EDUCATOR: "Educator", ORG_ADMIN: "Administrator" };

function Members({ organisationId, act, busy }: { organisationId: string; busy: boolean;
  act: (action: () => Promise<unknown>, success: string, after?: () => void) => void }) {
  const members = useApi<Membership[]>(`organisations/${organisationId}/memberships`);
  const [role, setRole] = useState("LEARNER");
  const [filter, setFilter] = useState("");
  const [status, setStatus] = useState("");
  const [query, setQuery] = useState("");
  const [removing, setRemoving] = useState("");
  const visible = (members.data ?? []).filter(member =>
    (!filter || member.membershipRole === filter) && (!status || member.status === status)
    && [member.userId, member.learnerId].some(id => id?.toLowerCase().includes(query.trim().toLowerCase())));
  function invite(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const id = String(new FormData(form).get("personId")).trim();
    act(() => api(`organisations/${organisationId}/memberships`, "POST",
      role === "LEARNER" ? { membershipRole: role, learnerId: id } : { membershipRole: role, userId: id }),
    "Invitation sent. It only takes effect when the person accepts.", () => { form.reset(); members.reload(); });
  }
  return <div aria-label="Members" className="panel-subtle">
    <h3>Members</h3>
    <Feedback loading={members.loading} error={members.error?.message} />
    <div className="form">
      <label>Find by user or learner ID<input type="search" value={query} onChange={event => setQuery(event.target.value)} /></label>
      <label>Member role<select value={filter} onChange={event => setFilter(event.target.value)}>
        <option value="">All roles</option>
        {Object.entries(ROLE_LABEL).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
      </select></label>
      <label>Membership status<select value={status} onChange={event => setStatus(event.target.value)}>
        <option value="">All statuses</option>
        {[...new Set(members.data?.map(member => member.status))].map(value =>
          <option key={value} value={value}>{value.toLowerCase()}</option>)}
      </select></label>
      <button type="button" className="secondary" disabled={busy} onClick={members.reload}>Refresh members</button>
    </div>
    {members.data && <p role="status">{visible.length} matching memberships
      {members.data.length === 500 && " · Showing the first 500 records only"}</p>}
    <ul aria-label="Member directory">{visible.map(member => <li key={member.membershipId}>
      {ROLE_LABEL[member.membershipRole]} · {member.status.toLowerCase()}
      {member.endedReason ? ` (${member.endedReason.toLowerCase().replace("_", " ")})` : ""}
      {" "}<code>{member.learnerId ?? member.userId}</code>
      {(member.status === "ACTIVE" || member.status === "INVITED") && (removing === member.membershipId
        ? <div className="button-row">
          <button className="danger" disabled={busy}
            onClick={() => act(() => api(`organisations/${organisationId}/memberships/${member.membershipId}/end`, "POST"),
              "Membership ended.", () => { setRemoving(""); members.reload(); })}>Confirm removal</button>
          <button className="secondary" disabled={busy} onClick={() => setRemoving("")}>Cancel</button>
        </div>
        : <button className="quiet danger" disabled={busy} onClick={() => setRemoving(member.membershipId)}>Remove</button>)}
    </li>)}</ul>
    <form className="form" onSubmit={invite}>
      <label>Invite as<select value={role} onChange={event => setRole(event.target.value)}>
        <option value="LEARNER">Learner</option><option value="EDUCATOR">Educator</option>
        <option value="ORG_ADMIN">Administrator</option></select></label>
      <label>{role === "LEARNER" ? "Learner ID" : "User ID"}<input name="personId" required /></label>
      <button disabled={busy}>Send invitation</button>
    </form>
  </div>;
}

/** SR-ORG-001/002/003: organisations of several kinds; joining always needs the person's consent,
 *  and a learner's profile stays theirs whether or not they belong to any organisation. */
export function Organisations() {
  const organisations = useApi<Organisation[]>("organisations");
  const profile = useApi<Profile>("learners/me");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [schoolId, setSchoolId] = useState("");

  function act(action: () => Promise<unknown>, success: string, after?: () => void) {
    setBusy(true); setError(""); setMessage("");
    action().then(() => { setMessage(success); organisations.reload(); after?.(); })
      .catch(cause => setError(cause instanceof Error ? cause.message : "That did not work. Please try again."))
      .finally(() => setBusy(false));
  }

  function create(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = Object.fromEntries(new FormData(form).entries());
    act(() => api("organisations", "POST", { name: values.name, organisationType: values.organisationType }),
      "Organisation created. You are its administrator.", () => form.reset());
  }

  const list = organisations.data ?? [];
  const schools = list.filter(org => org.organisationType === "SCHOOL" && org.status === "ACTIVE"
    && org.myMemberships.some(item => item.membershipRole === "ORG_ADMIN" && item.status === "ACTIVE"));
  const currentSchool = schools.find(org => org.organisationId === schoolId);
  return <div className="page-shell">
    <Link className="back" href="/learn">← My learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">Schools, centres and programmes · Optional membership</p>
        <h1>Organisations</h1>
        <p className="muted">Belonging to an organisation is optional. Your learner profile and personal learning stay
          yours whether you join or leave.</p>
      </div>
    </header>
    <Feedback loading={organisations.loading} error={organisations.error?.message} />
    {message && <p role="status" className="feedback-banner">{message}</p>}
    {error && <p role="alert" className="notice">{error}</p>}

    {schools.length > 0 && <section className="panel" aria-label="School administration">
      <h2>School administration</h2>
      <label>School to manage<select disabled={busy} value={currentSchool?.organisationId ?? ""}
        onChange={event => { setSchoolId(event.target.value); setError(""); setMessage(""); }}>
        <option value="">All my organisations</option>
        {schools.map(org => <option key={org.organisationId} value={org.organisationId}>{org.name}</option>)}
      </select></label>
      {currentSchool && <p className="muted">Managing {currentSchool.name}. Choose All my organisations to see other memberships and invitations.</p>}
    </section>}
    {!currentSchool && <div className="workspace-grid">
      {profile.data && <section className="panel" aria-label="Your IDs">
        <span className="eyebrow">Consent Identifiers</span>
        <h2>Your IDs</h2>
        <p className="muted">Share your learner ID if an organisation wants to invite you as a learner, or your user ID
          if you are joining as an educator. Nothing happens until you accept.</p>
        <div className="id-chip">
          <span>Learner ID: <code data-testid="org-learner-id">{profile.data.id}</code></span>
        </div>
        <div className="id-chip">
          <span>User ID: <code data-testid="org-user-id">{profile.data.userId}</code></span>
        </div>
      </section>}

      <section className="panel" aria-label="Create an organisation">
        <span className="eyebrow">Institutional Setup</span>
        <h2>Create an organisation</h2>
        <p className="muted">Needs organisation-creation permission. You become its first administrator.</p>
        <form className="form" onSubmit={create}>
          <label>Name<input name="name" required maxLength={200} /></label>
          <label>Type<select name="organisationType" defaultValue="SCHOOL">
            {Object.entries(TYPE_LABEL).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select></label>
          <button disabled={busy}>Create</button>
        </form>
      </section>
    </div>}

    {list.length === 0 && !organisations.loading && !organisations.error && <p className="muted">You do not belong to any organisation.</p>}
    {(currentSchool ? [currentSchool] : list).map(org => {
      const admin = org.myMemberships.some(item => item.membershipRole === "ORG_ADMIN" && item.status === "ACTIVE");
      const educator = org.myMemberships.some(item => item.membershipRole === "EDUCATOR" && item.status === "ACTIVE");
      return <section className="panel" key={org.organisationId} aria-label={org.name}>
        <div className="page-header">
          <div>
            <span className="badge status-neutral">{TYPE_LABEL[org.organisationType] ?? org.organisationType}</span>
            <h2>{org.name}</h2>
          </div>
        </div>
        {org.myMemberships.map(mine => <div className="saved-item" key={mine.membershipId}>
          <p>{ROLE_LABEL[mine.membershipRole]}: {mine.status === "INVITED" ? "you have been invited" : mine.status.toLowerCase()}</p>
          {mine.status === "INVITED" && <div className="reader-actions">
            <button disabled={busy} onClick={() => act(() => api(`organisations/${org.organisationId}/memberships/${mine.membershipId}`,
              "PATCH", { status: "ACTIVE" }), "You have joined.")}>Accept</button>
            <button className="secondary" disabled={busy} onClick={() => act(() => api(
              `organisations/${org.organisationId}/memberships/${mine.membershipId}`, "PATCH", { status: "DECLINED" }),
            "Invitation declined.")}>Decline</button></div>}
          {mine.status === "ACTIVE" && <button className="quiet danger" disabled={busy} onClick={() => act(() => api(
            `organisations/${org.organisationId}/memberships/${mine.membershipId}/end`, "POST"), "You have left.")}>Leave</button>}
        </div>)}
        {admin && <Members organisationId={org.organisationId} act={act} busy={busy} />}
        {admin && <OrganisationActivity organisationId={org.organisationId} />}
        {org.organisationType === "SCHOOL" && (admin || educator)
          && <School organisationId={org.organisationId} admin={admin} act={act} busy={busy} />}
        {(admin || educator)
          && <Programmes organisationId={org.organisationId} admin={admin} act={act} busy={busy} />}
      </section>;
    })}
  </div>;
}
