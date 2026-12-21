"use client";

import { useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api/client";

type SelectedUser = { id: string; email: string; status: string };

export function UserManagement({ selected, onChanged }: {
  selected: SelectedUser | null; onChanged: (updated?: SelectedUser) => void;
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  async function createUser(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = new FormData(form);
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      await api("users", "POST", {
        username: String(values.get("username") ?? "").trim(),
        email: String(values.get("email") ?? "").trim().toLowerCase(),
        firstName: String(values.get("firstName") ?? "").trim(),
        lastName: String(values.get("lastName") ?? "").trim(),
        roleName: "USER",
      });
      form.reset();
      setSuccess("Account created. A welcome email tells the user how to set their password.");
      onChanged();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The account could not be created.");
    } finally {
      setBusy(false);
    }
  }

  async function changeStatus(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected) return;
    const values = new FormData(event.currentTarget);
    const nextStatus = String(values.get("status") ?? "");
    const reason = String(values.get("reason") ?? "").trim();
    if (nextStatus === selected.status) { setError("Choose a different status."); return; }
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      const updated = await api<SelectedUser>(`users/${selected.id}/status`, "POST", { status: nextStatus, reason });
      setSuccess(`${updated.email} is now ${updated.status.toLowerCase()}.`);
      onChanged(updated);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The account status could not be changed.");
    } finally { setBusy(false); }
  }

  return <section className="panel" aria-labelledby="create-user-heading">
    <h2 id="create-user-heading">Create a user account</h2>
    <p className="muted">Creates a basic user account. The person sets their own password through the welcome and reset-code flow.</p>
    <form className="form" onSubmit={event => void createUser(event)}>
      <label>First name<input name="firstName" required maxLength={100} autoComplete="off" /></label>
      <label>Last name<input name="lastName" required maxLength={100} autoComplete="off" /></label>
      <label>Username<input name="username" required maxLength={100} autoComplete="off" /></label>
      <label>Email<input name="email" type="email" required maxLength={254} autoComplete="off" /></label>
      <button type="submit" disabled={busy}>{busy ? "Creating account…" : "Create account"}</button>
    </form>
    {error && <p role="alert">{error}</p>}
    {success && <p role="status">{success}</p>}
    {selected && <form key={`${selected.id}:${selected.status}`} className="form"
      onSubmit={event => void changeStatus(event)} aria-label={`Manage ${selected.email} status`}>
      <h3>Account status: {selected.email}</h3>
      <p className="muted">Current status: {selected.status}. Changing an active account&apos;s status ends its sessions.</p>
      <label>New status<select name="status" required defaultValue="">
        <option value="" disabled>Choose a status</option>
        <option value="ACTIVE">Active</option>
        <option value="INACTIVE">Inactive</option>
        <option value="SUSPENDED">Suspended</option>
      </select></label>
      <label>Reason<input name="reason" required minLength={8} maxLength={300} /></label>
      <label><input name="confirmed" type="checkbox" required /> I confirm this account status change</label>
      <button type="submit" disabled={busy}>{busy ? "Updating status…" : "Update account status"}</button>
    </form>}
  </section>;
}
