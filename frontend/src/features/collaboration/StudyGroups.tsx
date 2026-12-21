"use client";
import Link from "next/link";
import { useState } from "react";
import { OriginBadge, PreviewBanner } from "@/components/PreviewBanner";
import { relativeIsoDate, usePreviewStore } from "@/lib/preview/store";

export function StudyGroups() {
  const { state: preview, update } = usePreviewStore();
  const [tab, setTab] = useState<"ALL" | "JOINED" | "ACTIVE">("ALL");
  const [subjectFilter, setSubjectFilter] = useState("");
  const [search, setSearch] = useState("");
  const [selectedId, setSelectedId] = useState(preview.studyGroups[0]?.id ?? "preview-group-cell-study");
  const [detailTab, setDetailTab] = useState<"OVERVIEW" | "MEMBERS" | "RESOURCES" | "DISCUSSION">("OVERVIEW");
  const [showCreate, setShowCreate] = useState(false);
  const [confirmLeaveId, setConfirmLeaveId] = useState<string | null>(null);
  const [postText, setPostText] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const groups = preview.studyGroups.filter(g => {
    if (tab === "JOINED" && !g.joined) return false;
    if (tab === "ACTIVE" && g.status !== "Active") return false;
    if (subjectFilter && g.subjectName !== subjectFilter) return false;
    if (search.trim()) {
      const hay = `${g.name} ${g.focusArea} ${g.description} ${g.subjectName}`.toLowerCase();
      if (!hay.includes(search.trim().toLowerCase())) return false;
    }
    return true;
  });

  const selectedGroup = preview.studyGroups.find(g => g.id === selectedId) ?? groups[0] ?? preview.studyGroups[0];

  function joinGroup(groupId: string) {
    update(prev => ({
      ...prev,
      studyGroups: prev.studyGroups.map(g =>
        g.id === groupId && !g.joined
          ? {
              ...g,
              joined: true,
              memberCount: g.memberCount + 1,
              members: g.members.includes("Alex Demo (Learner)") ? g.members : ["Alex Demo (Learner)", ...g.members],
            }
          : g
      ),
    }));
    setMessage("Joined preview study group in this browser only — no server membership was created.");
  }

  function leaveGroup(groupId: string) {
    update(prev => ({
      ...prev,
      studyGroups: prev.studyGroups.map(g =>
        g.id === groupId && g.joined
          ? {
              ...g,
              joined: false,
              memberCount: Math.max(1, g.memberCount - 1),
              members: g.members.filter(m => m !== "Alex Demo (Learner)"),
            }
          : g
      ),
    }));
    setConfirmLeaveId(null);
    setMessage("Left preview study group in this browser.");
  }

  function createGroup(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    const form = event.currentTarget;
    const data = new FormData(form);
    const name = String(data.get("name") ?? "").trim();
    const subjectName = String(data.get("subjectName") ?? "Biology");
    const focusArea = String(data.get("focusArea") ?? "").trim();
    const description = String(data.get("description") ?? "").trim();
    if (!name || !focusArea) {
      setError("Provide a group name and focus area.");
      return;
    }
    const newId = `preview-group-${Date.now()}`;
    update(prev => ({
      ...prev,
      studyGroups: [
        {
          id: newId,
          name,
          subjectName,
          className: "Independent Peer Group",
          focusArea,
          description: description || `Collaborative peer study group focused on ${focusArea}.`,
          memberCount: 1,
          members: ["Alex Demo (Learner)"],
          status: "Active",
          joined: true,
          createdDate: relativeIsoDate(0),
          upcomingActivities: [],
          posts: [],
          sharedResources: [],
          origin: "local-preview",
        },
        ...prev.studyGroups,
      ],
    }));
    setSelectedId(newId);
    setShowCreate(false);
    form.reset();
    setMessage(`Created preview study group "${name}" in this browser only.`);
  }

  function addPost(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedGroup || !postText.trim()) return;
    update(prev => ({
      ...prev,
      studyGroups: prev.studyGroups.map(g =>
        g.id === selectedGroup.id
          ? {
              ...g,
              posts: [
                {
                  id: `preview-post-${Date.now()}`,
                  author: "Alex Demo (Learner)",
                  text: postText.trim(),
                  when: "Just now (Preview)",
                },
                ...g.posts,
              ],
            }
          : g
      ),
    }));
    setPostText("");
    setMessage("Added study note to local preview group discussion.");
  }

  return (
    <div className="page-shell">
      <header className="page-header">
        <div>
          <p className="eyebrow">Optional Peer Collaboration</p>
          <h1>Study Groups</h1>
          <p className="muted">Join or create optional study groups to discuss concepts and review flashcards. Group membership is never required for independent learning.</p>
        </div>
        <div className="reader-actions">
          <button type="button" className="primary" onClick={() => setShowCreate(v => !v)}>
            {showCreate ? "Close form" : "+ Create Study Group"}
          </button>
          <Link className="secondary" href="/messages">Open messages</Link>
        </div>
      </header>

      <PreviewBanner
        title="Preview Study Groups · Not joined on the server"
        detail="All study groups, memberships, and posts on this screen are local demonstration fixtures saved in this browser only."
      />

      {message && <p role="status" className="feedback-banner">{message}</p>}
      {error && <p role="alert" className="notice">{error}</p>}

      {showCreate && (
        <form className="panel-accent form" onSubmit={createGroup} aria-label="Create preview study group">
          <h2>Create a preview study group</h2>
          <label>Group name<input name="name" required maxLength={120} placeholder="For example, Cell Transport Study Circle" /></label>
          <label>
            Subject
            <select name="subjectName" defaultValue="Biology">
              <option value="Biology">Biology</option>
              <option value="Chemistry">Chemistry</option>
              <option value="Mathematics">Mathematics</option>
            </select>
          </label>
          <label>Focus area<input name="focusArea" required maxLength={120} placeholder="For example, Osmosis and Diffusion" /></label>
          <label>Description<textarea name="description" maxLength={500} placeholder="What will your study group work on?" /></label>
          <div className="reader-actions">
            <button type="submit">Create preview group</button>
            <button type="button" className="secondary" onClick={() => setShowCreate(false)}>Cancel</button>
          </div>
        </form>
      )}

      <div className="kpi-row">
        <div className="kpi-card">
          <span className="kpi-label">Total Groups</span>
          <span className="kpi-value">{preview.studyGroups.length}</span>
          <span className="small muted">Preview directory</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Joined Groups</span>
          <span className="kpi-value">{preview.studyGroups.filter(g => g.joined).length}</span>
          <span className="small muted">Saved in this browser</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Active Groups</span>
          <span className="kpi-value">{preview.studyGroups.filter(g => g.status === "Active").length}</span>
          <span className="small muted">Peer study circles</span>
        </div>
      </div>

      <div className="tab-bar" role="tablist" aria-label="Study group filters">
        <button type="button" className={tab === "ALL" ? "tab-btn active" : "tab-btn"} onClick={() => setTab("ALL")}>
          All Groups ({preview.studyGroups.length})
        </button>
        <button type="button" className={tab === "JOINED" ? "tab-btn active" : "tab-btn"} onClick={() => setTab("JOINED")}>
          My Groups ({preview.studyGroups.filter(g => g.joined).length})
        </button>
        <button type="button" className={tab === "ACTIVE" ? "tab-btn active" : "tab-btn"} onClick={() => setTab("ACTIVE")}>
          Active ({preview.studyGroups.filter(g => g.status === "Active").length})
        </button>
      </div>

      <div className="search-form panel">
        <label>
          Search study groups
          <input
            type="search"
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search cell biology, algebra, titration…"
          />
        </label>
        <label>
          Subject
          <select value={subjectFilter} onChange={e => setSubjectFilter(e.target.value)}>
            <option value="">All subjects</option>
            <option value="Biology">Biology</option>
            <option value="Chemistry">Chemistry</option>
            <option value="Mathematics">Mathematics</option>
          </select>
        </label>
      </div>

      <div className="workspace-grid">
        <section className="panel" aria-label="Study groups list">
          <h2>Directory ({groups.length})</h2>
          {groups.length === 0 && <p className="muted">No study groups match your current filter.</p>}
          {groups.map(group => (
            <article
              key={group.id}
              className="panel goal-card"
              style={{ borderColor: selectedGroup?.id === group.id ? "var(--accent)" : undefined }}
            >
              <div className="page-header">
                <div>
                  <span className="eyebrow">{group.subjectName} · {group.focusArea}</span>
                  <h3>{group.name}</h3>
                </div>
                <div className="chip-row">
                  <OriginBadge origin="local-preview" label={group.joined ? "Joined (Preview)" : "Preview group"} />
                </div>
              </div>
              <p className="muted">{group.description}</p>
              <p className="small muted">{group.memberCount} members · Created {group.createdDate}</p>
              <div className="reader-actions">
                <button
                  type="button"
                  className={selectedGroup?.id === group.id ? "primary" : "secondary"}
                  onClick={() => setSelectedId(group.id)}
                >
                  View group detail
                </button>
                {!group.joined ? (
                  <button type="button" className="secondary" onClick={() => joinGroup(group.id)}>
                    Join group (Preview)
                  </button>
                ) : (
                  <button type="button" className="quiet danger" onClick={() => setConfirmLeaveId(group.id)}>
                    Leave group
                  </button>
                )}
              </div>
              {confirmLeaveId === group.id && (
                <div className="panel-subtle" role="dialog" aria-label="Confirm leaving study group">
                  <p>Leave <strong>{group.name}</strong> in this preview session?</p>
                  <div className="reader-actions">
                    <button type="button" className="danger secondary" onClick={() => leaveGroup(group.id)}>
                      Confirm leave
                    </button>
                    <button type="button" className="secondary" onClick={() => setConfirmLeaveId(null)}>
                      Cancel
                    </button>
                  </div>
                </div>
              )}
            </article>
          ))}
        </section>

        {selectedGroup && (
          <aside className="panel" aria-label="Study group detail">
            <div className="page-header">
              <div>
                <span className="eyebrow">Study Group Detail (S32)</span>
                <h2>{selectedGroup.name}</h2>
              </div>
              <OriginBadge origin="local-preview" label={selectedGroup.joined ? "Member (Preview)" : "Preview"} />
            </div>

            <div className="tab-bar" role="tablist" aria-label="Group detail tabs">
              <button type="button" className={detailTab === "OVERVIEW" ? "tab-btn active" : "tab-btn"} onClick={() => setDetailTab("OVERVIEW")}>
                Overview
              </button>
              <button type="button" className={detailTab === "MEMBERS" ? "tab-btn active" : "tab-btn"} onClick={() => setDetailTab("MEMBERS")}>
                Members ({selectedGroup.members.length})
              </button>
              <button type="button" className={detailTab === "RESOURCES" ? "tab-btn active" : "tab-btn"} onClick={() => setDetailTab("RESOURCES")}>
                Resources ({selectedGroup.sharedResources.length})
              </button>
              <button type="button" className={detailTab === "DISCUSSION" ? "tab-btn active" : "tab-btn"} onClick={() => setDetailTab("DISCUSSION")}>
                Discussion ({selectedGroup.posts.length})
              </button>
            </div>

            {detailTab === "OVERVIEW" && (
              <div>
                <p>{selectedGroup.description}</p>
                <p className="small muted">Focus Area: <strong>{selectedGroup.focusArea}</strong> · Scope: {selectedGroup.className}</p>
                <h3>Upcoming Activities</h3>
                {selectedGroup.upcomingActivities.length === 0 && <p className="muted">No scheduled group sessions.</p>}
                {selectedGroup.upcomingActivities.map(act => (
                  <div className="saved-item" key={act.title}>
                    <div>
                      <strong>{act.title}</strong>
                      <p className="muted small">{act.when}</p>
                    </div>
                    <span className="badge status-neutral">{act.type}</span>
                  </div>
                ))}
              </div>
            )}

            {detailTab === "MEMBERS" && (
              <div>
                <h3>Demo Participants ({selectedGroup.members.length})</h3>
                <ul>
                  {selectedGroup.members.map(m => (
                    <li key={m}>{m}</li>
                  ))}
                </ul>
              </div>
            )}

            {detailTab === "RESOURCES" && (
              <div>
                <h3>Shared Study Resources</h3>
                {selectedGroup.sharedResources.length === 0 && <p className="muted">No resources linked yet.</p>}
                {selectedGroup.sharedResources.map(res => (
                  <div className="saved-item" key={res.title}>
                    <span>{res.title}</span>
                    <span className="badge status-neutral">{res.format}</span>
                  </div>
                ))}
                <div className="reader-actions">
                  <Link className="secondary" href="/reader/preview-resource-cell-biology">Open Biology 101 Reader →</Link>
                </div>
              </div>
            )}

            {detailTab === "DISCUSSION" && (
              <div>
                <h3>Group Study Notes (Preview)</h3>
                {selectedGroup.posts.map(post => (
                  <div className="panel-subtle" key={post.id} style={{ marginBottom: "0.65rem" }}>
                    <strong>{post.author}</strong> <span className="muted small">· {post.when}</span>
                    <p style={{ margin: "0.3rem 0 0" }}>{post.text}</p>
                  </div>
                ))}
                <form className="form" onSubmit={addPost} style={{ marginTop: "0.75rem" }}>
                  <label>
                    Share a preview study note
                    <textarea
                      value={postText}
                      onChange={e => setPostText(e.target.value)}
                      required
                      maxLength={500}
                      placeholder="Share a study tip or question in this local preview group…"
                    />
                  </label>
                  <button type="submit">Post to preview group</button>
                </form>
              </div>
            )}
          </aside>
        )}
      </div>
    </div>
  );
}
