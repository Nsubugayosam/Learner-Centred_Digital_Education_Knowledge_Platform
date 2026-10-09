"use client";
import { useRef, useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import type { Annotation, Bookmark, DocumentContent, Highlight, LearningResource, Preferences, ReadingState } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";

export function Reader({ id }: { id: string }) {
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
      <header className="reader-heading"><p className="eyebrow">Your quiet reading space</p><h1>{resource.data.title}</h1><p className="muted">Reading position is saved when you move between passages. Reading does not establish mastery.</p></header>
      <div className="reader-grid"><article className="reading-page">
        <div className="section-heading"><span data-testid="passage-number">Passage {index + 1} of {paragraphs.length}</span><span>Version {version}</span></div>
        <progress aria-label="Reading position" value={index + 1} max={paragraphs.length} />
        <p ref={paragraph} data-testid="reading-text" className="reading-text" onMouseUp={captureSelection} onKeyUp={captureSelection} onTouchEnd={captureSelection}>
          {boundaries.slice(0, -1).map((start, part) => { const end = boundaries[part + 1]; return activeHighlights.some(mark => mark.startOffset <= start && mark.endOffset >= end)
            ? <mark key={start}>{text.slice(start, end)}</mark> : <span key={start}>{text.slice(start, end)}</span>; })}
        </p>
        <div className="reader-actions"><button disabled={busy || index === 0} onClick={() => act(() => savePosition(index - 1), "Reading position saved.")}>Previous passage</button>
          <button disabled={busy || index >= paragraphs.length - 1} onClick={() => act(() => savePosition(index + 1), "Reading position saved.")}>Next passage</button>
          <button className="secondary" disabled={busy} onClick={() => act(() => savePosition(index), "Reading position saved.")}>Save position</button></div>
        <div className="reader-actions"><button className="secondary" disabled={busy} onClick={() => act(async () => { await api(`library/resources/${id}/bookmarks`, "POST", { position: `v${version}:paragraph:${index}`, note: `Passage ${index + 1}` }); bookmarks.reload(); }, "Bookmark saved.")}>Bookmark passage</button>
          <button className="secondary" disabled={busy || !selection} onClick={() => act(async () => { await api(`library/resources/${id}/highlights`, "POST", { fileVersion: version, paragraphIndex: index, ...selection }); highlights.reload(); setSelection(null); }, "Highlight saved.")}>Highlight selection</button></div>
        <p className="muted small">Select words in this passage to highlight them. Your marks and notes are private.</p>
        <Feedback error={error || bookmarks.error?.message || highlights.error?.message || notes.error?.message} />{message && <p role="status">{message}</p>}
      </article><aside className="reader-notes panel" aria-label="Your reading notebook">
        <h2>Your notebook</h2><h3>Bookmarks</h3>
        {!bookmarks.data?.some(item => item.resourceId === id) && <p className="muted">Save a passage to return to it.</p>}
        {bookmarks.data?.filter(item => item.resourceId === id).map(item => <div className="saved-item" key={item.id}><button className="quiet" disabled={busy} onClick={() => act(() => savePosition(parsePosition(item.position)), "Reading position saved.")}>{item.note || "Saved passage"}</button><button className="quiet danger" disabled={busy} aria-label={`Remove bookmark ${item.note ?? ""}`} onClick={() => act(async () => { await api(`library/bookmarks/${item.id}`, "DELETE"); bookmarks.reload(); }, "Bookmark removed.")}>Remove</button></div>)}
        <h3>Highlights in this passage</h3>{activeHighlights.length === 0 && <p className="muted">No highlights yet.</p>}
        {activeHighlights.map(item => <div className="saved-item" key={item.id}><q>{text.slice(item.startOffset, item.endOffset)}</q><button className="quiet danger" disabled={busy} aria-label="Remove highlight" onClick={() => act(async () => { await api(`library/highlights/${item.id}`, "DELETE"); highlights.reload(); }, "Highlight removed.")}>Remove</button></div>)}
        <h3>Notes in this passage</h3>
        {notes.data?.filter(item => item.fileVersion === version && item.paragraphIndex === index).map(item => <form key={`${item.id}:${item.content}`} className="form note" onSubmit={event => { event.preventDefault(); const content = new FormData(event.currentTarget).get("content"); void act(async () => { await api(`library/annotations/${item.id}`, "PUT", { content }); notes.reload(); }, "Note updated."); }}><label>Edit private note<textarea name="content" defaultValue={item.content} required maxLength={4000} /></label><div className="reader-actions"><button className="secondary" disabled={busy}>Update note</button><button type="button" className="quiet danger" disabled={busy} onClick={() => act(async () => { await api(`library/annotations/${item.id}`, "DELETE"); notes.reload(); }, "Note removed.")}>Remove note</button></div></form>)}
        <form className="form" onSubmit={event => { event.preventDefault(); const form = event.currentTarget; const content = new FormData(form).get("content"); void act(async () => { await api(`library/resources/${id}/annotations`, "POST", { fileVersion: version, paragraphIndex: index, content }); form.reset(); notes.reload(); }, "Private note saved."); }}>
          <label>Add a private note<textarea name="content" required maxLength={4000} placeholder="What would you like to remember?" /></label><button disabled={busy}>Save note</button>
        </form>
      </aside></div>
    </>}
  </div>;
}
