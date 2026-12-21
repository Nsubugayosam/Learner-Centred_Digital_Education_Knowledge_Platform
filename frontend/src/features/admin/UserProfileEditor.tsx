"use client";

import { useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api/client";

type Account = { id: string; email: string; firstName?: string; lastName?: string;
  otherName?: string; phoneNumber?: string };

export function UserProfileEditor({ account, onSaved }: {
  account: Account; onSaved: (updated: Account) => void;
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    setBusy(true); setError(""); setSuccess("");
    try {
      const updated = await api<Account>(`users/${account.id}`, "PUT", {
        firstName: String(values.get("firstName") ?? "").trim(),
        lastName: String(values.get("lastName") ?? "").trim(),
        otherName: String(values.get("otherName") ?? "").trim(),
        phoneNumber: String(values.get("phoneNumber") ?? "").trim(),
      });
      onSaved(updated);
      setSuccess(`Account details saved for ${updated.email}.`);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "Account details could not be saved.");
    } finally { setBusy(false); }
  }

  return <form className="form" aria-label={`Edit ${account.email} details`} onSubmit={event => void save(event)}>
    <h3>Edit account details</h3>
    <p className="muted">Names and phone number belong to the Authentication account. Account status and roles have separate controls.</p>
    <label>Account first name<input name="firstName" required maxLength={100} defaultValue={account.firstName ?? ""} /></label>
    <label>Account last name<input name="lastName" required maxLength={100} defaultValue={account.lastName ?? ""} /></label>
    <label>Account other name<input name="otherName" maxLength={100} defaultValue={account.otherName ?? ""} /></label>
    <label>Account phone number<input name="phoneNumber" type="tel" maxLength={32} defaultValue={account.phoneNumber ?? ""} /></label>
    <button type="submit" disabled={busy}>{busy ? "Saving details…" : "Save account details"}</button>
    {error && <p role="alert">{error}</p>}
    {success && <p role="status">{success}</p>}
  </form>;
}
