"use client";

import { useEffect, useMemo, useState } from "react";
import { api, ApiError } from "@/lib/api/client";
import { UserManagement } from "./UserManagement";
import { RoleManagement } from "./RoleManagement";
import { UserRoleManagement } from "./UserRoleManagement";
import { RoleEditor } from "./RoleEditor";
import { UserProfileEditor } from "./UserProfileEditor";
import { AuditExplorer } from "./AuditExplorer";

type User = { id: string; firstName?: string; lastName?: string; email: string;
  status: string; roles?: { roleId: string; roleName: string }[] };
type UserPage = { content: User[]; page: number; totalElements: number; totalPages: number };
type Role = { id: string; roleName: string; description?: string; status: string };
type Permission = { id: string; resource: string; action: string; description?: string };
type RolePermission = { roleId: string; permissionId: string };
type EffectivePermission = { resource: string; action: string; viaRoles: string[] };
type EffectiveAccess = { permissions: EffectivePermission[] };
type UserDetail = User & { username?: string; otherName?: string; phoneNumber?: string;
  createdAt?: string; updatedAt?: string };
type HistoryEvent = { id: string; eventType: string; detail?: string; createdAt: string };
type HistoryPage = { content: HistoryEvent[] };
type AuditEvent = { auditEventId: string; eventType: string; actorType: string;
  actorUserId?: string; occurredAt: string; metadata: Record<string, string> };
type AccountMembership = { membershipId: string; organisationId: string; organisationName: string;
  organisationType: string; membershipRole: string; status: string;
  startDate?: string; endDate?: string };
type AccountMembershipPage = { content: AccountMembership[]; totalElements: number;
  page: number; totalPages: number };

const PAGE_SIZE = 20;

export function PlatformAdmin() {
  const [access, setAccess] = useState<"loading" | "allowed" | "denied" | "error">("loading");
  const [stats, setStats] = useState<Record<string, number>>({});
  const [roles, setRoles] = useState<Role[]>([]);
  const [roleAccess, setRoleAccess] = useState<"loading" | "granted" | "denied" | "error">("loading");
  const [permissions, setPermissions] = useState<Permission[]>([]);
  const [rolePermissions, setRolePermissions] = useState<RolePermission[]>([]);
  const [matrixError, setMatrixError] = useState("");
  const [query, setQuery] = useState("");
  const [submittedQuery, setSubmittedQuery] = useState("");
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const [users, setUsers] = useState<UserPage | null>(null);
  const [usersError, setUsersError] = useState("");
  const [usersBusy, setUsersBusy] = useState(false);
  const [selected, setSelected] = useState<User | null>(null);
  const [effective, setEffective] = useState<EffectivePermission[] | null>(null);
  const [effectiveError, setEffectiveError] = useState("");
  const [detail, setDetail] = useState<UserDetail | null>(null);
  const [detailError, setDetailError] = useState("");
  const [history, setHistory] = useState<HistoryEvent[] | null>(null);
  const [historyError, setHistoryError] = useState("");
  const [auditHistory, setAuditHistory] = useState<AuditEvent[] | null>(null);
  const [auditError, setAuditError] = useState("");
  const [auditRevision, setAuditRevision] = useState(0);
  const [memberships, setMemberships] = useState<AccountMembershipPage | null>(null);
  const [membershipsError, setMembershipsError] = useState("");
  const [membershipPage, setMembershipPage] = useState(0);
  const [reload, setReload] = useState(0);

  useEffect(() => {
    let active = true;
    api<{ roles: string[] }>("auth/me/access").then(result => {
      if (active) setRoleAccess(result.roles.includes("SUPER_ADMIN") ? "granted" : "denied");
    }).catch(() => { if (active) setRoleAccess("error"); });
    api<Record<string, number>>("users/stats").then(result => {
      if (!active) return;
      setStats(result);
      setAccess("allowed");
      Promise.all([
        api<Role[]>("roles"), api<Permission[]>("permissions"),
        api<RolePermission[]>("auth/role-permissions"),
      ]).then(([nextRoles, nextPermissions, links]) => {
        if (active) { setRoles(nextRoles); setPermissions(nextPermissions); setRolePermissions(links); }
      }).catch(() => { if (active) setMatrixError("The permission matrix could not be loaded. Try reloading this page."); });
    }).catch(error => {
      if (active) setAccess(error instanceof ApiError && [401, 403].includes(error.status) ? "denied" : "error");
    });
    return () => { active = false; };
  }, []);

  const usersPath = useMemo(() => {
    const params = new URLSearchParams({ page: String(page), size: String(PAGE_SIZE) });
    if (submittedQuery) params.set("query", submittedQuery);
    if (status) params.set("status", status);
    return `users/search?${params}`;
  }, [page, status, submittedQuery]);

  useEffect(() => {
    if (access !== "allowed") return;
    let active = true;
    api<UserPage>(usersPath).then(result => {
      if (active) { setUsers(result); setUsersError(""); setUsersBusy(false); }
    }).catch(() => {
      if (active) { setUsersError("The user directory could not be loaded. Try again."); setUsersBusy(false); }
    });
    return () => { active = false; };
  }, [access, usersPath, reload]);

  async function retryUsers() {
    setUsersBusy(true);
    setUsersError("");
    try { setUsers(await api<UserPage>(usersPath)); }
    catch { setUsersError("The user directory could not be loaded. Try again."); }
    finally { setUsersBusy(false); }
  }

  function selectUser(user: User) {
    if (selected?.id === user.id) {
      setReload(value => value + 1);
      return;
    }
    setSelected(user);
    setDetail(null);
    setDetailError("");
    setHistory(null);
    setHistoryError("");
    setAuditHistory(null);
    setAuditError("");
    setMemberships(null);
    setMembershipsError("");
    setMembershipPage(0);
    setEffective(null);
    setEffectiveError("");
  }

  useEffect(() => {
    const id = selected?.id;
    if (!id) return;
    let active = true;
    api<EffectiveAccess>(`users/${id}/effective-permissions`).then(result => {
      if (active) { setEffective(result.permissions ?? []); setEffectiveError(""); }
    }).catch(() => {
      if (active) { setEffective(null); setEffectiveError("Effective permissions could not be loaded for this user."); }
    });
    api<UserDetail>(`users/${id}`).then(result => {
      if (active) { setDetail(result); setDetailError(""); }
    }).catch(() => { if (active) setDetailError("Account details could not be loaded."); });
    api<HistoryPage>(`users/${id}/login-history?size=20`).then(result => {
      if (active) { setHistory(result.content.filter(item => item.eventType === "USER_STATUS_CHANGED")); setHistoryError(""); }
    }).catch(() => { if (active) setHistoryError("Status history could not be loaded."); });
    return () => { active = false; };
  }, [selected?.id, reload]);

  useEffect(() => {
    const id = selected?.id;
    if (!id) return;
    let active = true;
    api<AccountMembershipPage>(`organisations/memberships/by-user/${id}?page=${membershipPage}&size=20`)
      .then(result => { if (active) { setMemberships(result); setMembershipsError(""); } })
      .catch(error => {
        if (!active) return;
        setMembershipsError(error instanceof ApiError && error.status === 403
          ? "Organisation membership visibility requires platform administrator access."
          : "Organisation memberships could not be loaded.");
      });
    return () => { active = false; };
  }, [selected?.id, membershipPage, reload]);

  useEffect(() => {
    const id = selected?.id;
    if (!id || access !== "allowed") return;
    let active = true;
    api<AuditEvent[]>(`audit/events?targetId=${encodeURIComponent(id)}&limit=20`)
      .then(result => { if (active) setAuditHistory(result); })
      .catch(error => {
        if (!active) return;
        setAuditError(error instanceof ApiError && error.status === 403
          ? "Audit history requires AUDIT:VIEW permission."
          : "Account audit history could not be loaded.");
      });
    return () => { active = false; };
  }, [selected?.id, access, auditRevision, reload]);

  const byResource = useMemo(() => {
    const groups = new Map<string, Permission[]>();
    for (const permission of permissions) {
      const list = groups.get(permission.resource) ?? [];
      list.push(permission);
      groups.set(permission.resource, list);
    }
    return [...groups].sort(([a], [b]) => a.localeCompare(b));
  }, [permissions]);

  if (access === "loading") return <section className="panel" role="status">Checking administration access…</section>;
  if (access === "denied") return <section className="panel"><h1>Administration access required</h1><p>This workspace is available to accounts with user-view permission. Sign in with an authorized platform account.</p></section>;
  if (access === "error") return <section className="panel" role="alert"><h1>Administration is unavailable</h1><p>The access check could not complete. Reload the page when the service is available.</p></section>;

  return <div className="stack">
    <header className="page-header"><div><h1>Platform administration</h1><p>Review account status and the permissions that control platform operations.</p></div></header>

    <section className="panel" aria-labelledby="account-overview-heading">
      <h2 id="account-overview-heading">Account overview</h2>
      <p className="muted">Counts come from Authentication. They describe account status, not school enrolment or learning progress.</p>
      <div className="stat-grid">
        {Object.entries(stats).sort(([a], [b]) => a.localeCompare(b)).map(([name, count]) =>
          <div className="stat-card" key={name}><strong>{count}</strong><span>{name}</span></div>)}
      </div>
    </section>

    <UserManagement selected={selected} onChanged={updated => {
      if (updated) setSelected(previous => previous?.id === updated.id ? { ...previous, ...updated } : previous);
      setReload(value => value + 1);
      void api<Record<string, number>>("users/stats").then(setStats);
    }} />

    <section className="panel" aria-labelledby="directory-heading">
      <h2 id="directory-heading">User directory</h2>
      <form className="form" onSubmit={event => {
        event.preventDefault();
        if (page === 0 && submittedQuery === query.trim()) { void retryUsers(); return; }
        setUsersBusy(true);
        setPage(0);
        setSubmittedQuery(query.trim());
      }}>
        <label>Search users<input type="search" value={query} onChange={event => setQuery(event.target.value)} placeholder="Name or email" /></label>
        <label>Account status<select value={status} onChange={event => { setUsersBusy(true); setPage(0); setStatus(event.target.value); }}><option value="">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option><option value="SUSPENDED">Suspended</option><option value="LOCKED">Locked</option></select></label>
        <button type="submit">Search</button>
      </form>
      {usersBusy && <p role="status">Loading users…</p>}
      {usersError && <p role="alert">{usersError} <button type="button" onClick={() => void retryUsers()}>Retry</button></p>}
      {!usersBusy && users && <>
        <p className="muted">{users.totalElements} matching accounts</p>
        {users.content.length === 0 ? <p>No accounts match these filters.</p> :
          <div className="table-wrap"><table><thead><tr><th scope="col">Person</th><th scope="col">Email</th><th scope="col">Status</th><th scope="col">Roles</th><th scope="col">Access</th></tr></thead>
            <tbody>{users.content.map(user => <tr key={user.id}><td>{[user.firstName, user.lastName].filter(Boolean).join(" ") || user.id}</td><td>{user.email}</td><td>{user.status}</td><td>{user.roles?.map(role => role.roleName).join(", ") || "None"}</td><td><button type="button" className="quiet" onClick={() => void selectUser(user)}>View permissions and manage</button></td></tr>)}</tbody></table></div>}
        <div className="button-row"><button type="button" className="secondary" disabled={page === 0} onClick={() => { setUsersBusy(true); setPage(value => value - 1); }}>Previous</button><span>Page {page + 1} of {Math.max(users.totalPages, 1)}</span><button type="button" className="secondary" disabled={page + 1 >= users.totalPages} onClick={() => { setUsersBusy(true); setPage(value => value + 1); }}>Next</button></div>
      </>}
    </section>

    {selected && <section className="panel" aria-labelledby="account-detail-heading">
      <h2 id="account-detail-heading">Account details</h2>
      {detailError && <p role="alert">{detailError}</p>}
      {!detail && !detailError && <p role="status">Loading account details…</p>}
      {detail && <dl>
        <dt>Name</dt><dd>{[detail.firstName, detail.lastName].filter(Boolean).join(" ") || "Not provided"}</dd>
        <dt>Username</dt><dd>{detail.username || "Not provided"}</dd>
        <dt>Email</dt><dd>{detail.email}</dd>
        <dt>Status</dt><dd>{detail.status}</dd>
        <dt>Roles</dt><dd>{detail.roles?.map(role => role.roleName).join(", ") || "None"}</dd>
        <dt>Created</dt><dd>{detail.createdAt?.replace("T", " ") || "Unavailable"}</dd>
      </dl>}
      {detail && roleAccess === "granted" && <UserProfileEditor key={detail.id} account={detail}
        onSaved={updated => {
          setDetail(previous => previous?.id === updated.id ? { ...previous, ...updated } : previous);
          setSelected(previous => previous?.id === updated.id ? { ...previous, ...updated } : previous);
          setReload(value => value + 1);
        }} />}
      <h3>Organisation memberships</h3>
      <p className="muted">Organisation owns these relationships; platform roles above are separate.</p>
      {membershipsError && <p role="alert">{membershipsError}</p>}
      {!memberships && !membershipsError && <p role="status">Loading organisation memberships…</p>}
      {memberships?.totalElements === 0 && <p>No organisation memberships are recorded for this account.</p>}
      {memberships && memberships.content.length > 0 && <ul aria-label="Organisation memberships">{memberships.content.map(item =>
        <li key={item.membershipId}>{item.organisationName} ({item.organisationType}) — {item.membershipRole}, {item.status}</li>)}</ul>}
      {memberships && memberships.totalPages > 1 && <div className="button-row" aria-label="Organisation membership pages">
        <button type="button" className="secondary" disabled={membershipPage === 0}
          onClick={() => { setMemberships(null); setMembershipPage(value => value - 1); }}>Previous memberships</button>
        <span>Page {membershipPage + 1} of {memberships.totalPages} · {memberships.totalElements} memberships</span>
        <button type="button" className="secondary" disabled={membershipPage + 1 >= memberships.totalPages}
          onClick={() => { setMemberships(null); setMembershipPage(value => value + 1); }}>Next memberships</button>
      </div>}
      <h3>Status history</h3>
      {historyError && <p role="alert">{historyError}</p>}
      {!history && !historyError && <p role="status">Loading status history…</p>}
      {history?.length === 0 && <p>No status changes are recorded for this account.</p>}
      {history && history.length > 0 && <ul aria-label="Status history">{history.map(item =>
        <li key={item.id}>{item.createdAt.replace("T", " ")}: {item.detail || "Status changed"}</li>)}</ul>}
      <h3>Account audit history</h3>
      <p className="muted">Recent account and access changes recorded by Audit. Field values are not included.</p>
      <button type="button" className="secondary" onClick={() => {
        setAuditHistory(null); setAuditError(""); setAuditRevision(value => value + 1);
      }}>Refresh audit history</button>
      {auditError && <p role="alert">{auditError}</p>}
      {!auditHistory && !auditError && <p role="status">Loading account audit history…</p>}
      {auditHistory?.length === 0 && <p>No audit events are recorded for this account.</p>}
      {auditHistory && auditHistory.length > 0 && <ul aria-label="Account audit history">{auditHistory.map(item =>
        <li key={item.auditEventId}>{item.occurredAt.replace("T", " ")}: {item.eventType}
          {item.metadata.changedFields ? ` (${item.metadata.changedFields})` : ""}
          {item.actorUserId ? ` by ${item.actorUserId}` : ` by ${item.actorType.toLowerCase()}`}</li>)}</ul>}
    </section>}

    {selected && <section className="panel" aria-labelledby="effective-heading"><h2 id="effective-heading">{selected.email}: effective permissions</h2>
      {effectiveError && <p role="alert">{effectiveError}</p>}
      {effective === null && !effectiveError && <p role="status">Loading permissions…</p>}
      {effective && (effective.length === 0 ? <p>No permissions assigned.</p> : <ul>{effective.map(item => <li key={`${item.resource}:${item.action}`}>{item.resource}:{item.action} via {item.viaRoles.join(", ")}</li>)}</ul>)}
    </section>}

    {selected && roleAccess === "granted" && <UserRoleManagement key={selected.id}
      userId={selected.id} email={selected.email} roles={roles} onChanged={() => {
        setReload(value => value + 1);
        setEffective(null);
      }} />}

    <AuditExplorer />

    <section className="panel" aria-labelledby="matrix-heading"><h2 id="matrix-heading">Role and permission matrix</h2>
      <p className="muted">Read-only view of current role grants. Changes to foundational access are managed separately.</p>
      {matrixError && <p role="alert">{matrixError}</p>}
      {!matrixError && roles.length === 0 && <p role="status">Loading roles and permissions…</p>}
      {!matrixError && roles.length > 0 && byResource.map(([resource, actions]) => <div key={resource} className="table-wrap"><h3>{resource}</h3><table><thead><tr><th scope="col">Action</th>{roles.map(role => <th scope="col" key={role.id}>{role.roleName}</th>)}</tr></thead><tbody>{actions.map(permission => <tr key={permission.id}><th scope="row">{permission.action}</th>{roles.map(role => <td key={role.id}>{rolePermissions.some(link => link.roleId === role.id && link.permissionId === permission.id) ? "Granted" : "—"}</td>)}</tr>)}</tbody></table></div>)}
    </section>
    {roleAccess === "loading" && <p role="status">Checking role management access…</p>}
    {roleAccess === "error" && <p role="alert">Role management access could not be checked. Reload this page.</p>}
    {roleAccess === "granted" && <RoleManagement permissions={permissions} onCreated={role => {
      setRoles(previous => [...previous, role]);
      void api<RolePermission[]>("auth/role-permissions").then(setRolePermissions);
    }} />}
    {roleAccess === "granted" && <RoleEditor roles={roles} permissions={permissions}
      grants={rolePermissions} onChanged={() => {
        void api<Role[]>("roles").then(setRoles);
        void api<RolePermission[]>("auth/role-permissions").then(setRolePermissions);
      }} />}
  </div>;
}
