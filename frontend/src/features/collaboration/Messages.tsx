"use client";
import Link from "next/link";
import { useState } from "react";
import { OriginBadge, PreviewBanner } from "@/components/PreviewBanner";
import { usePreviewStore } from "@/lib/preview/store";

export function Messages() {
  const { state: preview, update } = usePreviewStore();
  const [category, setCategory] = useState<"ALL" | "Classes" | "Study Groups" | "Tutors">("ALL");
  const [search, setSearch] = useState("");
  const [activeThreadId, setActiveThreadId] = useState(preview.messageThreads[0]?.id ?? "preview-thread-biology101");
  const [draft, setDraft] = useState("");
  const [simulateFailure, setSimulateFailure] = useState(false);
  const [failedText, setFailedText] = useState("");
  const [statusMessage, setStatusMessage] = useState("");
  const [errorMessage, setErrorMessage] = useState("");

  const visibleThreads = preview.messageThreads.filter(thread => {
    if (category !== "ALL" && thread.category !== category) return false;
    if (search.trim()) {
      const hay = `${thread.title} ${thread.subtitle} ${thread.messages.map(m => m.text).join(" ")}`.toLowerCase();
      if (!hay.includes(search.trim().toLowerCase())) return false;
    }
    return true;
  });

  const activeThread =
    preview.messageThreads.find(t => t.id === activeThreadId) ?? visibleThreads[0] ?? preview.messageThreads[0];

  function sendPreviewMessage(textToSend: string, forceSuccess = false) {
    const trimmed = textToSend.trim();
    setErrorMessage("");
    setStatusMessage("");
    if (!trimmed) {
      setErrorMessage("Enter a message before adding to the preview thread.");
      return;
    }
    if (trimmed.length > 2000) {
      setErrorMessage("Message is too long (maximum 2000 characters).");
      return;
    }
    if (simulateFailure && !forceSuccess) {
      setFailedText(trimmed);
      setErrorMessage("Simulated network interruption: message could not be added. Your draft is preserved; click Retry.");
      return;
    }
    update(prev => ({
      ...prev,
      messageThreads: prev.messageThreads.map(t =>
        t.id === activeThread.id
          ? {
              ...t,
              unreadCount: 0,
              messages: [
                ...t.messages,
                {
                  id: `preview-msg-${Date.now()}`,
                  sender: "Alex Demo (You)",
                  role: "Learner",
                  text: trimmed,
                  timestamp: "Just now · Local preview",
                  isOwn: true,
                  deliveryState: "local-preview",
                },
              ],
            }
          : t
      ),
    }));
    setDraft("");
    setFailedText("");
    setStatusMessage("Added to local demo conversation; not delivered to any external user.");
  }

  return (
    <div className="page-shell">
      <header className="page-header">
        <div>
          <p className="eyebrow">Learning Conversations · Sandbox Demonstration</p>
          <h1>Messages</h1>
          <p className="muted">Communicate within study groups, classes, and tutoring contexts. In this preview sandbox, messages stay in your browser and are never delivered externally.</p>
        </div>
        <div className="reader-actions">
          <Link className="secondary" href="/study-groups">Study groups</Link>
          <Link className="secondary" href="/coaching">Tutors</Link>
        </div>
      </header>

      <PreviewBanner
        title="Local preview — no message was delivered"
        detail="Conversations shown here use fictional demo participants (Lee Demo, Sam Demo, Jordan Demo). Adding a message updates your local browser state only."
      />

      {statusMessage && <p role="status" className="feedback-banner">{statusMessage}</p>}
      {errorMessage && (
        <div role="alert" className="notice">
          <p style={{ margin: "0 0 0.4rem" }}>{errorMessage}</p>
          {failedText && (
            <button type="button" className="secondary small-btn" onClick={() => sendPreviewMessage(failedText, true)}>
              Retry adding to preview thread
            </button>
          )}
        </div>
      )}

      <div className="tab-bar" role="tablist" aria-label="Message categories">
        {(["ALL", "Classes", "Study Groups", "Tutors"] as const).map(cat => (
          <button
            key={cat}
            type="button"
            className={category === cat ? "tab-btn active" : "tab-btn"}
            onClick={() => setCategory(cat)}
          >
            {cat === "ALL" ? "All Messages" : cat}
          </button>
        ))}
      </div>

      <div className="messages-grid">
        <aside className="panel" aria-label="Conversation threads">
          <label>
            Search messages
            <input
              type="search"
              value={search}
              onChange={e => setSearch(e.target.value)}
              placeholder="Search threads or keywords…"
            />
          </label>
          <div className="thread-list" style={{ marginTop: "0.85rem" }}>
            {visibleThreads.length === 0 && <p className="muted small">No threads match your search.</p>}
            {visibleThreads.map(thread => (
              <button
                key={thread.id}
                type="button"
                className={activeThread?.id === thread.id ? "thread-item active" : "thread-item"}
                onClick={() => setActiveThreadId(thread.id)}
              >
                <div className="page-header" style={{ width: "100%", marginBottom: 0 }}>
                  <strong>{thread.title}</strong>
                  <span className="badge status-neutral">{thread.category}</span>
                </div>
                <span className="muted small">{thread.subtitle}</span>
              </button>
            ))}
          </div>
        </aside>

        {activeThread && (
          <section className="panel" aria-label="Active conversation timeline">
            <div className="page-header">
              <div>
                <span className="eyebrow">{activeThread.category} · {activeThread.participantCount} demo participants</span>
                <h2>{activeThread.title}</h2>
              </div>
              <OriginBadge origin="local-preview" label="Local preview — not sent" />
            </div>

            <div className="chat-timeline" aria-live="polite">
              {activeThread.messages.map(msg => (
                <article key={msg.id} className={msg.isOwn ? "chat-bubble own" : "chat-bubble"}>
                  <div className="page-header" style={{ marginBottom: "0.2rem" }}>
                    <strong>{msg.sender}</strong>
                    <span className="muted small">{msg.timestamp}</span>
                  </div>
                  <p style={{ margin: 0 }}>{msg.text}</p>
                </article>
              ))}
            </div>

            <form
              className="form"
              style={{ marginTop: "1rem", borderTop: "1px solid var(--line)", paddingTop: "1rem" }}
              onSubmit={e => {
                e.preventDefault();
                sendPreviewMessage(draft);
              }}
            >
              <label>
                Compose preview message
                <textarea
                  value={draft}
                  onChange={e => setDraft(e.target.value)}
                  maxLength={2000}
                  placeholder="Write a message for this local preview conversation…"
                />
              </label>
              <div className="page-header" style={{ marginBottom: 0 }}>
                <label style={{ flexDirection: "row", alignItems: "center", gap: "0.5rem", fontWeight: 500 }}>
                  <input
                    type="checkbox"
                    style={{ width: "auto" }}
                    checked={simulateFailure}
                    onChange={e => setSimulateFailure(e.target.checked)}
                  />
                  <span className="small muted">Simulate network failure (test retry UX)</span>
                </label>
                <button type="submit">Add to Preview Thread</button>
              </div>
            </form>
          </section>
        )}

        {activeThread && (
          <aside className="panel messages-context-rail" aria-label="Conversation details">
            <span className="eyebrow">Thread Context</span>
            <h3>About</h3>
            <p className="muted small">{activeThread.subtitle}</p>
            <h4>Demo Participants ({activeThread.participants.length})</h4>
            <ul>
              {activeThread.participants.map(p => (
                <li key={p}>{p}</li>
              ))}
            </ul>
            <h4>Shared Reference Files</h4>
            {activeThread.sharedFiles.length === 0 && <p className="muted small">No files shared in this thread.</p>}
            {activeThread.sharedFiles.map(f => (
              <div className="saved-item" key={f.name}>
                <span className="small">{f.name}</span>
                <span className="muted small">{f.date}</span>
              </div>
            ))}
          </aside>
        )}
      </div>
    </div>
  );
}
