"use client";

import { useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api/client";

type Permission = { id: string; resource: string; action: string };
type Role = { id: string; roleName: string; description?: string; status: string };

export function RoleManagement({ permissions, onCreated }: {
  permissions: Permission[]; onCreated: (role: Role) => void;
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  async function createRole(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = new FormData(form);
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      const created = await api<Role>("roles", "POST", {
        roleName: String(values.get("roleName") ?? "").trim().toUpperCase(),
        description: String(values.get("description") ?? "").trim(),
        permissionIds: values.getAll("permissionIds").map(String),
      });
      form.reset();
      setSuccess(`Role ${created.roleName} created.`);
      onCreated(created);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The role could not be created.");
    } finally { setBusy(false); }
  }

  return <section className="panel" aria-labelledby="create-role-heading">
    <h2 id="create-role-heading">Create a custom role</h2>
    <p className="muted">Only a super administrator can create roles. Foundational roles are protected.</p>
    <form className="form" onSubmit={event => void createRole(event)}>
      <label>Role name<input name="roleName" required minLength={3} maxLength={64}
        pattern="[A-Za-z][A-Za-z0-9_]{2,63}" placeholder="CURRICULUM_REVIEWER" /></label>
      <label>Description<input name="description" maxLength={255} /></label>
      <fieldset><legend>Permissions</legend>
        {permissions.length === 0 ? <p className="muted">Permissions are unavailable. Try reloading this page.</p> :
          <div className="stack">{permissions.map(permission =>
            <label key={permission.id}><input type="checkbox" name="permissionIds" value={permission.id} />
              {permission.resource}:{permission.action}</label>)}</div>}
      </fieldset>
      <button type="submit" disabled={busy || permissions.length === 0}>
        {busy ? "Creating role…" : "Create role"}</button>
    </form>
    {error && <p role="alert">{error}</p>}
    {success && <p role="status">{success}</p>}
  </section>;
}
