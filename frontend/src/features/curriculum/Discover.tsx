"use client";
import Link from "next/link";
import { useState } from "react";
import { useApi } from "@/lib/api/useApi";
import type { LearningResource, Subject } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { OriginBadge, PreviewBanner } from "@/components/PreviewBanner";
import { usePreviewStore } from "@/lib/preview/store";

export function DiscoverCatalogue({ initialSubject = "", initialQuery = "" }: { initialSubject?: string; initialQuery?: string }) {
  const realSubjects = useApi<Subject[]>("curriculum/subjects");
  const realResources = useApi<LearningResource[]>("library/resources/search?");
  const { state: preview, update } = usePreviewStore();

  const [query, setQuery] = useState(initialQuery);
  const [subjectFilter, setSubjectFilter] = useState(initialSubject);
  const [levelFilter, setLevelFilter] = useState("");
  const [typeFilter, setTypeFilter] = useState<"ALL" | "COURSES" | "RESOURCES">("ALL");
  const [sortBy, setSortBy] = useState<"relevant" | "title" | "duration">("relevant");
  const [statusMessage, setStatusMessage] = useState("");

  function toggleSavePreview(id: string, title: string) {
    const exists = preview.savedIds.includes(id);
    update(prev => ({
      ...prev,
      savedIds: exists ? prev.savedIds.filter(item => item !== id) : [...prev.savedIds, id],
    }));
    setStatusMessage(
      exists
        ? `Removed "${title}" from saved items in this browser.`
        : `Saved "${title}" in this browser only.`
    );
  }

  function clearFilters() {
    setQuery("");
    setSubjectFilter("");
    setLevelFilter("");
    setTypeFilter("ALL");
    setSortBy("relevant");
    setStatusMessage("All filters cleared.");
  }

  const normalizedQuery = query.trim().toLowerCase();

  const filteredPreviewCourses = preview.courses
    .filter(course => {
      if (typeFilter === "RESOURCES") return false;
      if (subjectFilter && course.subjectName.toLowerCase() !== subjectFilter.toLowerCase()) return false;
      if (levelFilter && course.level.toLowerCase() !== levelFilter.toLowerCase()) return false;
      if (normalizedQuery) {
        const hay = `${course.title} ${course.subtitle} ${course.subjectName} ${course.description}`.toLowerCase();
        if (!hay.includes(normalizedQuery)) return false;
      }
      return true;
    })
    .sort((a, b) => {
      if (sortBy === "title") return a.title.localeCompare(b.title);
      if (sortBy === "duration") return a.durationMinutes - b.durationMinutes;
      return 0;
    });

  const filteredRealResources = (realResources.data ?? []).filter(resource => {
    if (typeFilter === "COURSES") return false;
    if (normalizedQuery) {
      const hay = `${resource.title} ${resource.description} ${resource.author ?? ""}`.toLowerCase();
      if (!hay.includes(normalizedQuery)) return false;
    }
    return true;
  });

  const totalCount = filteredPreviewCourses.length + filteredRealResources.length;

  return (
    <div className="page-shell">
      <header className="page-header">
        <div>
          <p className="eyebrow">Unified Learning Catalogue</p>
          <h1>Discover</h1>
          <p className="muted">Find subjects, structured multi-chapter courses, and reading resources to start or continue learning at your own pace.</p>
        </div>
        <div className="reader-actions">
          <Link className="secondary" href="/my-learning">My courses</Link>
          <Link className="secondary" href="/library">Resource library</Link>
        </div>
      </header>

      <PreviewBanner
        title="Discover Catalogue · Live curriculum & interactive preview courses"
        detail="Live subjects and library resources come from the Knowledge Service; multi-chapter course bundles (such as Biology 101) are interactive local preview fixtures."
      />

      {statusMessage && <p role="status" className="feedback-banner">{statusMessage}</p>}

      <div className="chip-row" aria-label="Subject quick filters">
        <button
          type="button"
          className={subjectFilter === "" ? "chip active" : "chip"}
          onClick={() => setSubjectFilter("")}
        >
          All subjects
        </button>
        {["Biology", "Chemistry", "Mathematics"].map(subj => (
          <button
            key={subj}
            type="button"
            className={subjectFilter.toLowerCase() === subj.toLowerCase() ? "chip active" : "chip"}
            onClick={() => setSubjectFilter(subj)}
          >
            {subj}
          </button>
        ))}
        {(realSubjects.data ?? []).map(subject => (
          <Link key={subject.id} href={`/subjects/${subject.id}`} className="chip">
            Live: {subject.name} ↗
          </Link>
        ))}
      </div>

      <div className="discover-layout">
        <aside className="filter-rail" aria-label="Catalogue filters">
          <div className="page-header" style={{ marginBottom: 0 }}>
            <strong>Filters</strong>
            <button type="button" className="quiet small-btn" onClick={clearFilters}>Clear all</button>
          </div>
          <label>
            Search keywords
            <input
              type="search"
              value={query}
              onChange={e => setQuery(e.target.value)}
              placeholder="Search biology, cells, algebra…"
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
          <label>
            Level
            <select value={levelFilter} onChange={e => setLevelFilter(e.target.value)}>
              <option value="">All levels</option>
              <option value="Foundations">Foundations</option>
              <option value="Intermediate">Intermediate</option>
              <option value="Advanced">Advanced</option>
            </select>
          </label>
          <label>
            Content type
            <select value={typeFilter} onChange={e => setTypeFilter(e.target.value as "ALL" | "COURSES" | "RESOURCES")}>
              <option value="ALL">All content types</option>
              <option value="COURSES">Structured courses</option>
              <option value="RESOURCES">Library reading</option>
            </select>
          </label>
          <label>
            Sort by
            <select value={sortBy} onChange={e => setSortBy(e.target.value as "relevant" | "title" | "duration")}>
              <option value="relevant">Most relevant</option>
              <option value="title">Title (A–Z)</option>
              <option value="duration">Shortest duration</option>
            </select>
          </label>
        </aside>

        <div>
          <div className="section-heading">
            <p className="muted" role="status">
              Showing <strong>{totalCount}</strong> {totalCount === 1 ? "learning item" : "learning items"}
            </p>
          </div>

          <Feedback loading={realSubjects.loading && realResources.loading} error={undefined} />

          {totalCount === 0 && (
            <div className="panel">
              <h2>No matching courses or resources</h2>
              <p className="muted">No items match your current filter combination. Clear filters to view the full catalogue.</p>
              <button type="button" className="secondary" onClick={clearFilters}>Clear filters</button>
            </div>
          )}

          <div className="card-grid">
            {filteredPreviewCourses.map(course => {
              const saved = preview.savedIds.includes(course.id);
              const pos = preview.readingPositions[course.resourceId];
              const tone = course.subjectName.toLowerCase();
              return (
                <article className="panel" key={course.id}>
                  <div className={`cover-band ${tone}`}>
                    <span>{course.subjectName} · {course.level}</span>
                    <span>{course.chapters.length} chapters · {course.durationMinutes} min</span>
                  </div>
                  <div className="page-header" style={{ marginBottom: "0.4rem" }}>
                    <OriginBadge origin="local-preview" label="Preview course" />
                    <button
                      type="button"
                      className={saved ? "chip active" : "chip"}
                      onClick={() => toggleSavePreview(course.id, course.title)}
                    >
                      {saved ? "Saved in browser" : "Save for Preview"}
                    </button>
                  </div>
                  <h2><Link href={`/discover/${course.id}`}>{course.title}</Link></h2>
                  <p className="muted">{course.description}</p>
                  <p className="small muted">Author: {course.author}</p>
                  {pos && (
                    <div>
                      <div className="progress-track" aria-hidden="true">
                        <div className="progress-fill" style={{ width: `${pos.percentageComplete}%` }} />
                      </div>
                      <p className="small muted">{pos.percentageComplete}% read · Chapter {pos.paragraphIndex + 1}</p>
                    </div>
                  )}
                  <div className="reader-actions">
                    <Link className="primary" href={`/discover/${course.id}`}>
                      {pos ? "Continue course" : "View course"}
                    </Link>
                    <Link className="secondary" href={`/reader/${course.resourceId}`}>
                      Open reader
                    </Link>
                  </div>
                </article>
              );
            })}

            {filteredRealResources.map(resource => (
              <article className="panel" key={resource.id}>
                <div className="page-header" style={{ marginBottom: "0.4rem" }}>
                  <OriginBadge origin="server" label={`Live ${resource.resourceType.toLowerCase()}`} />
                </div>
                <h2><Link href={`/reader/${resource.id}`}>{resource.title}</Link></h2>
                <p className="muted">{resource.description}</p>
                {resource.author && <p className="small muted">Author: {resource.author}</p>}
                <div className="reader-actions">
                  <Link className="primary" href={`/reader/${resource.id}`}>Open reading →</Link>
                </div>
              </article>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export function DiscoverDetail({ id }: { id: string }) {
  const { state: preview, update } = usePreviewStore();
  const [message, setMessage] = useState("");
  const course = preview.courses.find(item => item.id === id);
  const resource = preview.resources.find(item => item.id === id);

  if (!course && !resource) {
    return (
      <div className="page-shell">
        <Link className="back" href="/discover">← Back to Discover</Link>
        <div className="panel">
          <h1>Content item not found</h1>
          <p className="muted">This course or resource could not be found in the catalogue.</p>
          <Link className="primary" href="/discover">Browse Discover catalogue</Link>
        </div>
      </div>
    );
  }

  const targetCourse = course ?? preview.courses.find(c => c.id === resource?.courseId) ?? preview.courses[0];
  const saved = preview.savedIds.includes(targetCourse.id);
  const pos = preview.readingPositions[targetCourse.resourceId];

  function toggleSave() {
    update(prev => ({
      ...prev,
      savedIds: saved
        ? prev.savedIds.filter(item => item !== targetCourse.id)
        : [...prev.savedIds, targetCourse.id],
    }));
    setMessage(saved ? "Removed from saved items in this browser." : "Saved in this browser only.");
  }

  function startChapter(chapterIdx: number) {
    update(prev => ({
      ...prev,
      savedIds: prev.savedIds.includes(targetCourse.id) ? prev.savedIds : [...prev.savedIds, targetCourse.id],
      readingPositions: {
        ...prev.readingPositions,
        [targetCourse.resourceId]: {
          paragraphIndex: chapterIdx,
          percentageComplete: Math.round(((chapterIdx + 1) / targetCourse.chapters.length) * 100),
          updatedAt: new Date().toISOString().slice(0, 10),
        },
      },
    }));
  }

  return (
    <div className="page-shell">
      <Link className="back" href="/discover">← Back to Discover</Link>
      <PreviewBanner
        title="Course Detail · Interactive local preview"
        detail="Starting or saving this preview course updates your local My Courses and Reader state without altering server records."
      />
      {message && <p role="status" className="feedback-banner">{message}</p>}

      <header className="panel-accent">
        <div className="page-header">
          <div>
            <span className="eyebrow">{targetCourse.subjectName} · {targetCourse.level} · {targetCourse.durationMinutes} minutes</span>
            <h1>{targetCourse.title}</h1>
            <p className="lede">{targetCourse.description}</p>
            <p className="small muted">Author: {targetCourse.author}</p>
          </div>
          <OriginBadge origin="local-preview" label="Preview course" />
        </div>
        <div className="reader-actions">
          <Link
            className="primary"
            href={`/reader/${targetCourse.resourceId}`}
            onClick={() => { if (!pos) startChapter(0); }}
          >
            {pos ? `Continue Chapter ${pos.paragraphIndex + 1} (${pos.percentageComplete}%)` : "Start learning"}
          </Link>
          <button type="button" className="secondary" onClick={toggleSave}>
            {saved ? "Saved in browser (Unsave)" : "Save for Preview"}
          </button>
          <Link className="secondary" href={`/flashcards?deckId=${targetCourse.deckId}`}>
            Flashcard deck
          </Link>
          <Link className="secondary" href={`/practice/${targetCourse.practiceSetId}`}>
            Practice questions
          </Link>
          <Link className="secondary" href={`/assessments/${targetCourse.assessmentId}`}>
            Preview quiz
          </Link>
        </div>
      </header>

      <div className="workspace-grid">
        <section className="panel" aria-label="Course chapters">
          <span className="eyebrow">Structured Reading &amp; Study</span>
          <h2>Chapters ({targetCourse.chapters.length})</h2>
          {targetCourse.chapters.map(chapter => {
            const isCurrent = pos?.paragraphIndex === chapter.index;
            return (
              <div className="saved-item" key={chapter.index}>
                <div>
                  <h3>
                    {chapter.title}{" "}
                    {isCurrent && <span className="badge status-active">Current position</span>}
                  </h3>
                  <p className="muted small">{chapter.summary} · {chapter.durationMinutes} min</p>
                </div>
                <Link
                  className="secondary"
                  href={`/reader/${targetCourse.resourceId}`}
                  onClick={() => startChapter(chapter.index)}
                >
                  {isCurrent ? "Resume chapter" : "Read chapter"}
                </Link>
              </div>
            );
          })}
        </section>

        <aside className="panel" aria-label="Learning outcomes">
          <span className="eyebrow">What you will learn</span>
          <h2>Learning outcomes</h2>
          <ul>
            {targetCourse.outcomes.map(outcome => (
              <li key={outcome}>{outcome}</li>
            ))}
          </ul>
          <div className="panel-subtle" style={{ marginTop: "1rem" }}>
            <strong>Independent learner note</strong>
            <p className="muted small">
              You can read all chapters, take private notes, study flashcards, and complete practice without joining a class or school.
            </p>
          </div>
        </aside>
      </div>
    </div>
  );
}
