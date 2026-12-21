"use client";

import { useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api/client";

type Role = { id: string; roleName: string; description?: string; status: string };
type Permission = { id: string; resource: string; action: string };
type Grant = { roleId: string; permissionId: string };

export function RoleEditor({ roles, permissions, grants, onChanged }: {
  roles: Role[]; permissions: Permission[]; grants: Grant[];
  onChanged: () => void;
}) {
  const [roleId, setRoleId] = useState("");
  const [description, setDescription] = useState("");
  const [permissionIds, setPermissionIds] = useState<string[]>([]);
  const [nextStatus, setNextStatus] = useState("");
  const [reason, setReason] = useState("");
  const [confirmed, setConfirmed] = useState(false);
  const [deleteReason, setDeleteReason] = useState("");
  const [deleteConfirmed, setDeleteConfirmed] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const customRoles = roles.filter(role => !["SUPER_ADMIN", "ADMIN", "USER"].includes(role.roleName));
  const selected = customRoles.find(role => role.id === roleId);

  function chooseRole(id: string) {
    const role = customRoles.find(item => item.id === id);
    setRoleId(id);
    setDescription(role?.description ?? "");
    setPermissionIds(grants.filter(grant => grant.roleId === id).map(grant => grant.permissionId));
    setNextStatus(""); setReason(""); setConfirmed(false);
    setDeleteReason(""); setDeleteConfirmed(false); setError(""); setSuccess("");
  }

  async function update(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected) return;
    setBusy(true); setError(""); setSuccess("");
    try {
      await api<Role>(`roles/${selected.id}`, "PUT", { description: description.trim(), permissionIds });
      setSuccess(`Role ${selected.roleName} updated.`);
      onChanged();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The role could not be updated.");
    } finally { setBusy(false); }
  }

  async function changeStatus(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected || !nextStatus || !confirmed) return;
    setBusy(true); setError(""); setSuccess("");
    try {
      await api<Role>(`roles/${selected.id}/status`, "POST", { status: nextStatus, reason: reason.trim() });
      setSuccess(`Role ${selected.roleName} is now ${nextStatus.toLowerCase()}.`);
      setNextStatus(""); setReason(""); setConfirmed(false); onChanged();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The role status could not be changed.");
    } finally { setBusy(false); }
  }

  async function deleteRole(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected || selected.status !== "INACTIVE" || !deleteConfirmed) return;
    setBusy(true); setError(""); setSuccess("");
    try {
      await api<void>(`roles/${selected.id}`, "DELETE", { reason: deleteReason.trim() });
      setSuccess(`Role ${selected.roleName} deleted.`);
      setRoleId(""); setDeleteReason(""); setDeleteConfirmed(false); onChanged();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The role could not be deleted.");
    } finally { setBusy(false); }
  }

  return <section className="panel" aria-labelledby="edit-role-heading">
    <h2 id="edit-role-heading">Edit a custom role</h2>
    <p className="muted">Changing a role&apos;s permissions invalidates older access tokens for its members.</p>
    <label>Custom role<select value={roleId} onChange={event => chooseRole(event.target.value)}>
      <option value="">Choose a role</option>{customRoles.map(role =>
        <option key={role.id} value={role.id}>{role.roleName}</option>)}</select></label>
    {error && <p role="alert">{error}</p>}
    {success && <p role="status">{success}</p>}
    {selected && <>
      <p>Current status: {selected.status}</p>
      <form className="form" onSubmit={event => void update(event)}>
        <label>Role description<input value={description} maxLength={255}
          onChange={event => setDescription(event.target.value)} /></label>
        <fieldset><legend>Role permissions</legend><div className="stack">{permissions.map(permission =>
          <label key={permission.id}><input type="checkbox" checked={permissionIds.includes(permission.id)}
            onChange={event => setPermissionIds(previous => event.target.checked
              ? [...previous, permission.id] : previous.filter(id => id !== permission.id))} />
            {permission.resource}:{permission.action}</label>)}</div></fieldset>
        <button type="submit" disabled={busy}>Save role</button>
      </form>
      <form className="form" onSubmit={event => void changeStatus(event)}>
        <label>New role status<select value={nextStatus} required onChange={event => {
          setNextStatus(event.target.value); setConfirmed(false);
        }}><option value="">Choose status</option>
          <option value="ACTIVE" disabled={selected.status === "ACTIVE"}>Active</option>
          <option value="INACTIVE" disabled={selected.status === "INACTIVE"}>Inactive</option></select></label>
        <label>Role status reason<input value={reason} required minLength={3} maxLength={255}
          onChange={event => setReason(event.target.value)} /></label>
        <label><input type="checkbox" checked={confirmed} onChange={event => setConfirmed(event.target.checked)} />
          Confirm this role status change</label>
        <button type="submit" disabled={busy || !nextStatus || !confirmed}>Update role status</button>
      </form>
      {selected.status === "INACTIVE" && <form className="form" aria-label={`Delete ${selected.roleName}`}
        onSubmit={event => void deleteRole(event)}>
        <h3>Delete unused role</h3>
        <p className="muted">Deletion requires an inactive role with no user assignments. Revoke assignments first.</p>
        <label>Role deletion reason<input value={deleteReason} required minLength={3} maxLength={255}
          onChange={event => setDeleteReason(event.target.value)} /></label>
        <label><input type="checkbox" checked={deleteConfirmed}
          onChange={event => setDeleteConfirmed(event.target.checked)} /> Confirm permanent role deletion</label>
        <button type="submit" className="danger" disabled={busy || !deleteConfirmed || deleteReason.trim().length < 3}>
          Delete role</button>
      </form>}
    </>}
  </section>;
}
