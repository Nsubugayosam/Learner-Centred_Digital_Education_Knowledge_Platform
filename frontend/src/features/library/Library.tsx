"use client";
import { useState } from "react";
import { useApi } from "@/lib/api/useApi";
import type { LearningResource } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { ResourceCards } from "@/features/curriculum/KnowledgeBrowser";

export function Library() {
  const [query, setQuery] = useState("");
  const resources = useApi<LearningResource[]>(`library/resources/search?${query}`);
  function search(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget);
    setQuery(new URLSearchParams({ q: String(form.get("q") ?? ""), resourceType: String(form.get("resourceType") ?? ""), author: String(form.get("author") ?? "") }).toString());
  }
  return <div className="page-shell"><p className="eyebrow">The library</p><h1>Make room for a new idea.</h1><p className="lede">A growing collection of reading for your independent learning.</p>
    <form className="search-form panel" onSubmit={search}><label>Search resources<input name="q" type="search" placeholder="Try linear equations" maxLength={200} /></label>
      <label>Resource type<select name="resourceType"><option value="">All types</option><option value="BOOK">Books</option><option value="ARTICLE">Articles</option></select></label>
      <label>Author<input name="author" maxLength={100} placeholder="Any author" /></label><button>Search</button></form>
    <Feedback error={resources.error?.message} loading={resources.loading} />
    {resources.data && <p className="muted" role="status">{resources.data.length} {resources.data.length === 1 ? "resource" : "resources"} found</p>}
    <ResourceCards resources={resources.data ?? []} />
    {resources.data?.length === 0 && <div className="panel"><h2>No matching resources</h2><p>Try a shorter search or choose all resource types.</p></div>}
  </div>;
}
