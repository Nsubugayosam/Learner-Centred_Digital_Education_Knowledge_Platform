"use client";
import Link from "next/link";
import { useState } from "react";
import { useApi } from "@/lib/api/useApi";
import type { LearningResource } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { OriginBadge } from "@/components/PreviewBanner";
import { ResourceCards } from "@/features/curriculum/KnowledgeBrowser";
import { usePreviewStore } from "@/lib/preview/store";

export function Library() {
  const [query, setQuery] = useState("");
  const resources = useApi<LearningResource[]>(`library/resources/search?${query}`);
  const { state: preview, update } = usePreviewStore();
  const [saveNotice, setSaveNotice] = useState("");

  function search(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget);
    setQuery(new URLSearchParams({
      q: String(form.get("q") ?? ""),
      resourceType: String(form.get("resourceType") ?? ""),
      author: String(form.get("author") ?? ""),
    }).toString());
  }

  function togglePreviewSave(id: string, title: string) {
    const saved = preview.savedIds.includes(id);
    update(prev => ({
      ...prev,
      savedIds: saved ? prev.savedIds.filter(item => item !== id) : [...prev.savedIds, id],
    }));
    setSaveNotice(saved ? `Removed "${title}" from browser saved list.` : `Saved "${title}" in this browser only.`);
  }

  return <div className="page-shell">
    <div className="page-header">
      <div>
        <p className="eyebrow">The library</p>
        <h1>Make room for a new idea.</h1>
        <p className="lede">A growing collection of reading for your independent learning. Your reading position, bookmarks, highlights, and notes stay private to you.</p>
      </div>
      <div className="reader-actions">
        <Link className="secondary" href="/discover">Explore course bundles</Link>
        <Link className="secondary" href="/flashcards">Study flashcards</Link>
      </div>
    </div>
    <form className="search-form panel" onSubmit={search}>
      <label>Search resources<input name="q" type="search" placeholder="Try linear equations" maxLength={200} /></label>
      <label>Resource type<select name="resourceType"><option value="">All types</option><option value="BOOK">Books</option><option value="ARTICLE">Articles</option></select></label>
      <label>Author<input name="author" maxLength={100} placeholder="Any author" /></label>
      <button>Search</button>
    </form>
    <Feedback error={resources.error?.message} loading={resources.loading} />
    {resources.data && <p className="muted" role="status">{resources.data.length} {resources.data.length === 1 ? "resource" : "resources"} found</p>}
    <ResourceCards resources={resources.data ?? []} />
    {resources.data?.length === 0 && <div className="panel"><h2>No matching resources</h2><p>Try a shorter search or choose all resource types.</p></div>}

    <section aria-labelledby="preview-library-heading" style={{ marginTop: "2.25rem" }}>
      <div className="section-heading">
        <div>
          <span className="eyebrow">Interactive Preview Reading</span>
          <h2 id="preview-library-heading">Preview textbooks &amp; study guides</h2>
        </div>
        <OriginBadge origin="local-preview" label="Preview — saved in this browser only" />
      </div>
      {saveNotice && <p role="status" className="feedback-banner">{saveNotice}</p>}
      <div className="card-grid">
        {preview.resources.map(item => {
          const isSaved = preview.savedIds.includes(item.id);
          return (
            <article className="resource-card" key={item.id}>
              <div>
                <div className="page-header" style={{ marginBottom: "0.4rem" }}>
                  <span className="resource-type">{item.resourceType.toLowerCase()} · {item.subjectName}</span>
                  <OriginBadge origin="local-preview" label="Preview" />
                </div>
                <h3><Link href={`/reader/${item.id}`}>{item.title}</Link></h3>
                <p>{item.description}</p>
                <p className="muted small">{item.author} · {item.pages} sections</p>
              </div>
              <div className="reader-actions">
                <Link className="text-link" href={`/reader/${item.id}`}>Open reading →</Link>
                <button
                  type="button"
                  className="secondary small-btn"
                  onClick={() => togglePreviewSave(item.id, item.title)}
                >
                  {isSaved ? "Saved in browser" : "Save for Preview"}
                </button>
              </div>
            </article>
          );
        })}
      </div>
    </section>
  </div>;
}
