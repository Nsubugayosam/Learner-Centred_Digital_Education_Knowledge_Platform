"use client";

import { useEffect, useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api/client";

type Role = { id: string; roleName: string; status: string };
type Grant = { id: string; userId: string; roleId: string };

export function UserRoleManagement({ userId, email, roles, onChanged }: {
  userId: string; email: string; roles: Role[]; onChanged: () => void;
}) {
  const [grants, setGrants] = useState<Grant[] | null>(null);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [busy, setBusy] = useState(false);
  const [roleId, setRoleId] = useState("");
  const [confirmed, setConfirmed] = useState(false);
  const [revokeId, setRevokeId] = useState("");

  useEffect(() => {
    let active = true;
    api<Grant[]>(`auth/user-roles/user/${userId}`).then(result => {
      if (active) setGrants(result);
    }).catch(() => { if (active) setError("Role assignments could not be loaded."); });
    return () => { active = false; };
  }, [userId]);

  const available = roles.filter(role => role.status === "ACTIVE"
    && role.roleName !== "SUPER_ADMIN" && role.roleName !== "USER"
    && !grants?.some(grant => grant.roleId === role.id));

  async function assign(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!roleId || !confirmed) return;
    setBusy(true); setError(""); setSuccess("");
    try {
      const grant = await api<Grant>("auth/user-roles", "POST", { userId, roleId });
      setGrants(previous => [...(previous ?? []), grant]);
      setSuccess(`${roles.find(role => role.id === roleId)?.roleName ?? "Role"} assigned to ${email}.`);
      setRoleId(""); setConfirmed(false); onChanged();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The role could not be assigned.");
    } finally { setBusy(false); }
  }

  async function revoke(grant: Grant) {
    setBusy(true); setError(""); setSuccess("");
    try {
      await api<void>(`auth/user-roles/${grant.id}`, "DELETE");
      setGrants(previous => previous?.filter(item => item.id !== grant.id) ?? []);
      setSuccess(`Role revoked from ${email}. Existing access tokens now require renewal.`);
      setRevokeId(""); onChanged();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The role could not be revoked.");
    } finally { setBusy(false); }
  }

  return <section className="panel" aria-labelledby="user-roles-heading">
    <h2 id="user-roles-heading">Role assignments for {email}</h2>
    <p className="muted">Authentication owns these platform roles. School membership is managed separately.</p>
    {error && <p role="alert">{error}</p>}
    {success && <p role="status">{success}</p>}
    {!grants && !error && <p role="status">Loading role assignments…</p>}
    {grants && <>
      {grants.length === 0 ? <p>No platform roles are assigned.</p> : <ul>{grants.map(grant => {
        const name = roles.find(role => role.id === grant.roleId)?.roleName ?? "Unknown role";
        const protectedRole = name === "SUPER_ADMIN" || name === "USER";
        return <li key={grant.id}>{name}{!protectedRole && <>
          {revokeId === grant.id ? <span> <button type="button" disabled={busy}
            onClick={() => void revoke(grant)}>Confirm revoke {name}</button>
            <button type="button" className="quiet" onClick={() => setRevokeId("")}>Cancel</button></span>
            : <button type="button" className="quiet" disabled={busy}
              onClick={() => setRevokeId(grant.id)}>Revoke {name}</button>}
        </>}</li>;
      })}</ul>}
      <form className="form" onSubmit={event => void assign(event)}>
        <label>Assign platform role<select value={roleId} onChange={event => { setRoleId(event.target.value); setConfirmed(false); }}
          required><option value="">Choose a role</option>{available.map(role =>
            <option key={role.id} value={role.id}>{role.roleName}</option>)}</select></label>
        <label><input type="checkbox" checked={confirmed} onChange={event => setConfirmed(event.target.checked)} />
          Confirm this role assignment for {email}</label>
        <button type="submit" disabled={busy || !roleId || !confirmed}>Assign role</button>
      </form>
    </>}
  </section>;
}
