"use client";
import { useRef, useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Annotation, Bookmark, DocumentContent, Highlight, LearningResource, Preferences, ReadingState } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { PreviewBanner } from "@/components/PreviewBanner";
import { ExplainPanel } from "@/features/ai/Explain";
import { usePreviewStore } from "@/lib/preview/store";

function PreviewReader({ id }: { id: string }) {
  const { state: preview, update } = usePreviewStore();
  const resource = preview.resources.find(item => item.id === id) ?? preview.resources[0];
  const savedPos = preview.readingPositions[resource.id]?.paragraphIndex ?? 0;
  const [index, setIndex] = useState(Math.min(savedPos, Math.max(0, resource.paragraphs.length - 1)));
  const [notebookTab, setNotebookTab] = useState<"ALL" | "TOC" | "NOTES" | "HIGHLIGHTS">("ALL");
  const [message, setMessage] = useState("");
  const [editingNoteId, setEditingNoteId] = useState<string | null>(null);
  const [editingContent, setEditingContent] = useState("");

  const paragraphs = resource.paragraphs;
  const text = paragraphs[index] ?? "";
  const chapterTitle = resource.chapterTitles[index] ?? `Section ${index + 1}`;
  const resourceNotes = preview.notes.filter(n => n.resourceId === resource.id);
  const resourceHighlights = preview.highlights.filter(h => h.resourceId === resource.id);
  const isBookmarked = preview.savedIds.includes(`${resource.id}:p:${index}`);

  function moveTo(next: number) {
    const clamped = Math.max(0, Math.min(next, paragraphs.length - 1));
    setIndex(clamped);
    update(prev => ({
      ...prev,
      readingPositions: {
        ...prev.readingPositions,
        [resource.id]: {
          paragraphIndex: clamped,
          percentageComplete: Math.round(((clamped + 1) / paragraphs.length) * 100),
          updatedAt: new Date().toISOString().slice(0, 10),
        },
      },
    }));
    setMessage("Preview reading position saved in this browser.");
  }

  function toggleBookmark() {
    const key = `${resource.id}:p:${index}`;
    update(prev => ({
      ...prev,
      savedIds: prev.savedIds.includes(key) ? prev.savedIds.filter(k => k !== key) : [...prev.savedIds, key],
    }));
    setMessage(isBookmarked ? "Preview bookmark removed." : "Bookmark saved in this browser only.");
  }

  function addHighlight() {
    const selected = typeof window !== "undefined" ? window.getSelection()?.toString().trim() : "";
    const quote = selected || text.split(".")[0] || text.slice(0, 80);
    update(prev => ({
      ...prev,
      highlights: [
        {
          id: `preview-hl-${Date.now()}`,
          resourceId: resource.id,
          paragraphIndex: index,
          quote,
          createdAt: new Date().toISOString().slice(0, 10),
          origin: "local-preview",
        },
        ...prev.highlights,
      ],
    }));
    setMessage("Highlight saved in this browser only.");
  }

  function addNote(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const content = String(new FormData(form).get("content") ?? "").trim();
    if (!content) return;
    update(prev => ({
      ...prev,
      notes: [
        {
          id: `preview-note-${Date.now()}`,
          resourceId: resource.id,
          paragraphIndex: index,
          chapterTitle,
          title: `Note on ${chapterTitle}`,
          content,
          tags: [resource.subjectName, `Section ${index + 1}`],
          updatedAt: new Date().toISOString().slice(0, 10),
          origin: "local-preview",
        },
        ...prev.notes,
      ],
    }));
    form.reset();
    setMessage("Private preview note saved in this browser.");
  }

  function deleteNote(noteId: string) {
    update(prev => ({ ...prev, notes: prev.notes.filter(n => n.id !== noteId) }));
    setMessage("Note removed from this browser.");
  }

  function saveEditedNote(noteId: string) {
    if (!editingContent.trim()) return;
    update(prev => ({
      ...prev,
      notes: prev.notes.map(n => (n.id === noteId ? { ...n, content: editingContent.trim() } : n)),
    }));
    setEditingNoteId(null);
    setMessage("Note updated in this browser.");
  }

  return (
    <div className="page-shell reader">
      <Link className="back" href="/library">← Back to library</Link>
      <PreviewBanner
        title="Preview Reader · Sample reading content"
        detail="Reading positions, bookmarks, highlights, and notes for this preview resource are saved in this browser only."
      />
      <header className="page-header reader-heading">
        <div>
          <span className="badge">{resource.resourceType.toLowerCase()} · {resource.subjectName}</span>
          <p className="eyebrow">Your quiet reading space</p>
          <h1>{resource.title}</h1>
          <p className="muted">{chapterTitle} · Reading position is saved in this browser. Reading does not establish mastery.</p>
        </div>
        <div className="reader-actions">
          <Link className="secondary" href="/flashcards?deckId=preview-deck-cell-organelle">Study flashcards</Link>
          <Link className="primary" href="/practice/preview-practice-cell-organelle">Explore practice after reading</Link>
        </div>
      </header>

      <div className="reader-grid">
        <article className="reading-page">
          <div className="section-heading">
            <span data-testid="passage-number" className="badge status-neutral">
              Passage {index + 1} of {paragraphs.length}
            </span>
            <span className="muted small">{text.trim().split(/\s+/).filter(Boolean).length} words · {chapterTitle}</span>
          </div>
          <progress aria-label="Reading position" value={index + 1} max={paragraphs.length} />
          <div className="chip-row" aria-label="Passage quick jump">
            {paragraphs.map((_, idx) => (
              <button
                key={idx}
                type="button"
                className={idx === index ? "chip active" : "chip"}
                onClick={() => moveTo(idx)}
              >
                Section {idx + 1}
              </button>
            ))}
          </div>
          <p data-testid="reading-text" className="reading-text">{text}</p>
          <div className="reader-actions">
            <button disabled={index === 0} onClick={() => moveTo(index - 1)}>Previous passage</button>
            <button disabled={index >= paragraphs.length - 1} onClick={() => moveTo(index + 1)}>Next passage</button>
            <button className="secondary" onClick={() => moveTo(index)}>Save position</button>
          </div>
          <div className="reader-actions">
            <button className="secondary" onClick={toggleBookmark}>
              {isBookmarked ? "Bookmarked (Remove)" : "Bookmark passage"}
            </button>
            <button className="secondary" onClick={addHighlight}>Highlight selection</button>
          </div>
          {message && <p role="status" className="feedback-banner">{message}</p>}
          <ExplainPanel resourceId={resource.id} />
        </article>

        <aside className="reader-notes panel" aria-label="Your reading notebook">
          <p className="eyebrow">Private study notes (Preview)</p>
          <h2>Your notebook</h2>
          <div className="chip-row" role="tablist" aria-label="Notebook view tabs">
            <button type="button" className={notebookTab === "ALL" ? "chip active" : "chip"} onClick={() => setNotebookTab("ALL")}>All</button>
            <button type="button" className={notebookTab === "TOC" ? "chip active" : "chip"} onClick={() => setNotebookTab("TOC")}>Contents ({paragraphs.length})</button>
            <button type="button" className={notebookTab === "NOTES" ? "chip active" : "chip"} onClick={() => setNotebookTab("NOTES")}>Notes ({resourceNotes.length})</button>
            <button type="button" className={notebookTab === "HIGHLIGHTS" ? "chip active" : "chip"} onClick={() => setNotebookTab("HIGHLIGHTS")}>Highlights ({resourceHighlights.length})</button>
          </div>

          {(notebookTab === "ALL" || notebookTab === "TOC") && (
            <>
              <h3>Table of contents</h3>
              {resource.chapterTitles.map((title, idx) => (
                <div className="saved-item" key={title}>
                  <button type="button" className="quiet" onClick={() => moveTo(idx)}>
                    {title}
                  </button>
                  {idx === index && <span className="badge status-active">Reading</span>}
                </div>
              ))}
            </>
          )}

          {(notebookTab === "ALL" || notebookTab === "HIGHLIGHTS") && (
            <>
              <h3>Highlights ({resourceHighlights.length})</h3>
              {resourceHighlights.length === 0 && <p className="muted">No highlights yet.</p>}
              {resourceHighlights.map(hl => (
                <div className="saved-item" key={hl.id}>
                  <q>{hl.quote}</q>
                  <button
                    type="button"
                    className="quiet danger"
                    aria-label="Remove highlight"
                    onClick={() => update(prev => ({ ...prev, highlights: prev.highlights.filter(i => i.id !== hl.id) }))}
                  >
                    Remove
                  </button>
                </div>
              ))}
            </>
          )}

          {(notebookTab === "ALL" || notebookTab === "NOTES") && (
            <>
              <h3>Notes ({resourceNotes.length})</h3>
              {resourceNotes.map(note => (
                <div className="panel-subtle" key={note.id} style={{ marginBottom: "0.75rem" }}>
                  <div className="page-header" style={{ marginBottom: "0.25rem" }}>
                    <span className="small muted">{note.chapterTitle}</span>
                    <button type="button" className="quiet" onClick={() => moveTo(note.paragraphIndex)}>Jump to section</button>
                  </div>
                  {editingNoteId === note.id ? (
                    <div className="form">
                      <label>
                        Edit private note
                        <textarea value={editingContent} onChange={e => setEditingContent(e.target.value)} />
                      </label>
                      <div className="reader-actions">
                        <button type="button" className="secondary" onClick={() => saveEditedNote(note.id)}>Update note</button>
                        <button type="button" className="quiet" onClick={() => setEditingNoteId(null)}>Cancel</button>
                      </div>
                    </div>
                  ) : (
                    <>
                      <p style={{ margin: "0.35rem 0" }}>{note.content}</p>
                      <div className="reader-actions">
                        <button type="button" className="quiet" onClick={() => { setEditingNoteId(note.id); setEditingContent(note.content); }}>Edit</button>
                        <button type="button" className="quiet danger" onClick={() => deleteNote(note.id)}>Remove note</button>
                      </div>
                    </>
                  )}
                </div>
              ))}

              <form className="form" onSubmit={addNote}>
                <label>
                  Add a private note
                  <textarea name="content" required maxLength={4000} placeholder="What would you like to remember from this chapter?" />
                </label>
                <button type="submit">Save note</button>
              </form>
            </>
          )}
        </aside>
      </div>
    </div>
  );
}

function LiveReader({ id }: { id: string }) {
  const resource = useApi<LearningResource>(`library/resources/${id}`);
  const document = useApi<DocumentContent>(`library/resources/${id}/content`);
  const state = useApi<ReadingState>(`library/resources/${id}/reader-state`);
  const bookmarks = useApi<Bookmark[]>("library/bookmarks");
  const highlights = useApi<Highlight[]>(`library/resources/${id}/highlights`);
  const notes = useApi<Annotation[]>(`library/resources/${id}/annotations`);
  const preferences = useApi<Preferences>("learners/me/preferences");
  const [chosen, setChosen] = useState<number | null>(null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const paragraph = useRef<HTMLParagraphElement>(null);
  const [selection, setSelection] = useState<{ startOffset: number; endOffset: number } | null>(null);
  const version = document.data?.version ?? 1;
  const paragraphs = document.data?.paragraphs ?? [];
  function parsePosition(position?: string) {
    const match = position?.match(/^v(\d+):paragraph:(\d+)$/);
    return match && Number(match[1]) === version ? Math.min(Number(match[2]), Math.max(0, paragraphs.length - 1)) : 0;
  }
  const index = chosen ?? parsePosition(state.data?.position);
  const text = paragraphs[index] ?? "";
  const activeHighlights = (highlights.data ?? []).filter(item => item.fileVersion === version && item.paragraphIndex === index);
  const boundaries = [...new Set([0, text.length, ...activeHighlights.flatMap(item => [item.startOffset, item.endOffset])])].filter(offset => offset >= 0 && offset <= text.length).sort((a, b) => a - b);
  async function act(action: () => Promise<void>, success: string) {
    setBusy(true); setError(""); setMessage("");
    try { await action(); setMessage(success); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Could not save this change."); }
    finally { setBusy(false); }
  }
  async function savePosition(next: number) {
    await api(`library/resources/${id}/reader-state`, "PUT", { position: `v${version}:paragraph:${next}`, percentageComplete: Math.round((next + 1) / paragraphs.length * 100) });
    setChosen(next); setSelection(null); state.reload();
  }
  function captureSelection() {
    const selected = window.getSelection();
    if (!selected?.rangeCount || selected.isCollapsed || !paragraph.current) { setSelection(null); return; }
    const range = selected.getRangeAt(0);
    if (!paragraph.current.contains(range.startContainer) || !paragraph.current.contains(range.endContainer)) { setSelection(null); return; }
    const before = range.cloneRange(); before.selectNodeContents(paragraph.current); before.setEnd(range.startContainer, range.startOffset);
    setSelection({ startOffset: before.toString().length, endOffset: before.toString().length + range.toString().length });
  }
  const fatal = resource.error || document.error || (state.error?.status !== 404 ? state.error : undefined);
  return <div className={`page-shell reader theme-${preferences.data?.theme ?? "system"} text-${preferences.data?.textSize ?? "medium"}`}>
    <Link className="back" href="/library">← Back to library</Link>
    <Feedback loading={resource.loading || document.loading || state.loading} error={fatal?.message} />
    {document.data && resource.data && !fatal && <>
      <header className="page-header reader-heading">
        <div>
          <span className="badge">{resource.data.resourceType.toLowerCase().replace("_", " ")}</span>
          <p className="eyebrow">Your quiet reading space</p>
          <h1>{resource.data.title}</h1>
          <p className="muted">Reading position is saved when you move between passages. Reading does not establish mastery.</p>
        </div>
        <div className="reader-actions">
          <Link className="secondary" href="/flashcards">Flashcards</Link>
          <Link className="primary" href="/practice">Explore practice after reading</Link>
        </div>
      </header>
      <div className="reader-grid">
        <article className="reading-page">
          <div className="section-heading">
            <span data-testid="passage-number" className="badge status-neutral">Passage {index + 1} of {paragraphs.length}</span>
            <span className="muted small">{text.trim().split(/\s+/).filter(Boolean).length} words · Version {version}</span>
          </div>
          <progress aria-label="Reading position" value={index + 1} max={paragraphs.length} />
          {paragraphs.length > 1 && <div className="chip-row" aria-label="Passage quick jump">
            {paragraphs.map((_, idx) => <button
              key={idx}
              type="button"
              disabled={busy}
              className={idx === index ? "chip active" : "chip"}
              onClick={() => act(() => savePosition(idx), "Reading position saved.")}
            >Section {idx + 1}</button>)}
          </div>}
          <p ref={paragraph} data-testid="reading-text" className="reading-text" onMouseUp={captureSelection} onKeyUp={captureSelection} onTouchEnd={captureSelection}>
            {boundaries.slice(0, -1).map((start, part) => {
              const end = boundaries[part + 1];
              return activeHighlights.some(mark => mark.startOffset <= start && mark.endOffset >= end)
                ? <mark key={start}>{text.slice(start, end)}</mark> : <span key={start}>{text.slice(start, end)}</span>;
            })}
          </p>
          <div className="reader-actions">
            <button disabled={busy || index === 0} onClick={() => act(() => savePosition(index - 1), "Reading position saved.")}>Previous passage</button>
            <button disabled={busy || index >= paragraphs.length - 1} onClick={() => act(() => savePosition(index + 1), "Reading position saved.")}>Next passage</button>
            <button className="secondary" disabled={busy} onClick={() => act(() => savePosition(index), "Reading position saved.")}>Save position</button>
          </div>
          <div className="reader-actions">
            <button className="secondary" disabled={busy} onClick={() => act(async () => { await api(`library/resources/${id}/bookmarks`, "POST", { position: `v${version}:paragraph:${index}`, note: `Passage ${index + 1}` }); bookmarks.reload(); }, "Bookmark saved.")}>Bookmark passage</button>
            <button className="secondary" disabled={busy || !selection} onClick={() => act(async () => { await api(`library/resources/${id}/highlights`, "POST", { fileVersion: version, paragraphIndex: index, ...selection }); highlights.reload(); setSelection(null); }, "Highlight saved.")}>Highlight selection</button>
          </div>
          <p className="muted small">Select words in this passage to highlight them. Your marks and notes are private.</p>
          <Feedback error={error || bookmarks.error?.message || highlights.error?.message || notes.error?.message} />
          {message && <p role="status" className="feedback-banner">{message}</p>}
          <ExplainPanel resourceId={id} />
        </article>
        <aside className="reader-notes panel" aria-label="Your reading notebook">
          <p className="eyebrow">Private study notes</p>
          <h2>Your notebook</h2>
          <h3>Bookmarks</h3>
          {!bookmarks.data?.some(item => item.resourceId === id) && <p className="muted">Save a passage to return to it.</p>}
          {bookmarks.data?.filter(item => item.resourceId === id).map(item => <div className="saved-item" key={item.id}>
            <button className="quiet" disabled={busy} onClick={() => act(() => savePosition(parsePosition(item.position)), "Reading position saved.")}>{item.note || "Saved passage"}</button>
            <button className="quiet danger" disabled={busy} aria-label={`Remove bookmark ${item.note ?? ""}`} onClick={() => act(async () => { await api(`library/bookmarks/${item.id}`, "DELETE"); bookmarks.reload(); }, "Bookmark removed.")}>Remove</button>
          </div>)}
          <h3>Highlights in this passage</h3>
          {activeHighlights.length === 0 && <p className="muted">No highlights yet.</p>}
          {activeHighlights.map(item => <div className="saved-item" key={item.id}>
            <q>{text.slice(item.startOffset, item.endOffset)}</q>
            <button className="quiet danger" disabled={busy} aria-label="Remove highlight" onClick={() => act(async () => { await api(`library/highlights/${item.id}`, "DELETE"); highlights.reload(); }, "Highlight removed.")}>Remove</button>
          </div>)}
          <h3>Notes in this passage</h3>
          {notes.data?.filter(item => item.fileVersion === version && item.paragraphIndex === index).map(item => <form key={`${item.id}:${item.content}`} className="form note" onSubmit={event => { event.preventDefault(); const content = new FormData(event.currentTarget).get("content"); void act(async () => { await api(`library/annotations/${item.id}`, "PUT", { content }); notes.reload(); }, "Note updated."); }}>
            <label>Edit private note<textarea name="content" defaultValue={item.content} required maxLength={4000} /></label>
            <div className="reader-actions">
              <button className="secondary" disabled={busy}>Update note</button>
              <button type="button" className="quiet danger" disabled={busy} onClick={() => act(async () => { await api(`library/annotations/${item.id}`, "DELETE"); notes.reload(); }, "Note removed.")}>Remove note</button>
            </div>
          </form>)}
          <form className="form" onSubmit={event => { event.preventDefault(); const form = event.currentTarget; const content = new FormData(form).get("content"); void act(async () => { await api(`library/resources/${id}/annotations`, "POST", { fileVersion: version, paragraphIndex: index, content }); form.reset(); notes.reload(); }, "Private note saved."); }}>
            <label>Add a private note<textarea name="content" required maxLength={4000} placeholder="What would you like to remember?" /></label>
            <button disabled={busy}>Save note</button>
          </form>
        </aside>
      </div>
    </>}
  </div>;
}

export function Reader({ id }: { id: string }) {
  if (id.startsWith("preview-")) {
    return <PreviewReader id={id} />;
  }
  return <LiveReader id={id} />;
}
