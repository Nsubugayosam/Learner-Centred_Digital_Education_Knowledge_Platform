"use client";
import Link from "next/link";
import { useState } from "react";
import { useApi } from "@/lib/api/useApi";
import type { Bookmark } from "@/lib/api/types";
import { OriginBadge, PreviewBanner } from "@/components/PreviewBanner";
import { usePreviewStore } from "@/lib/preview/store";

export function MyLearning() {
  const bookmarks = useApi<Bookmark[]>("library/bookmarks");
  const { state: preview, update } = usePreviewStore();
  const [tab, setTab] = useState<"IN_PROGRESS" | "COMPLETED" | "SAVED" | "ASSIGNMENTS">("IN_PROGRESS");
  const [search, setSearch] = useState("");
  const [message, setMessage] = useState("");
  const [responseText, setResponseText] = useState<Record<string, string>>({});

  const coursesWithProgress = preview.courses.map(course => {
    const pos = preview.readingPositions[course.resourceId];
    const pct = pos?.percentageComplete ?? 0;
    const chapter = course.chapters[pos?.paragraphIndex ?? 0] ?? course.chapters[0];
    return { course, pos, pct, chapter };
  });

  const inProgressCourses = coursesWithProgress.filter(item => item.pct > 0 && item.pct < 100);
  const completedCourses = coursesWithProgress.filter(item => item.pct >= 100);
  const savedCourses = coursesWithProgress.filter(item => preview.savedIds.includes(item.course.id));

  const query = search.trim().toLowerCase();
  const filterBySearch = <T extends { course: { title: string; subjectName: string } }>(items: T[]) =>
    !query ? items : items.filter(i => `${i.course.title} ${i.course.subjectName}`.toLowerCase().includes(query));

  function submitPreviewAssignment(assignmentId: string) {
    const text = (responseText[assignmentId] ?? "").trim();
    if (!text) {
      setMessage("Enter your worksheet response before submitting.");
      return;
    }
    update(prev => ({
      ...prev,
      assignments: prev.assignments.map(a =>
        a.id === assignmentId
          ? {
              ...a,
              learnerSubmission: {
                status: "SUBMITTED",
                responseText: text,
                submittedAt: new Date().toISOString().slice(0, 10),
              },
            }
          : a
      ),
      submissions: [
        {
          id: `preview-submission-alex-${Date.now()}`,
          assignmentId,
          assignmentTitle: prev.assignments.find(a => a.id === assignmentId)?.title ?? "Worksheet",
          learnerId: "preview-learner-alex",
          learnerName: "Alex Demo (Learner)",
          submittedAt: new Date().toISOString().slice(0, 10),
          status: "Submitted",
          responseText: text,
          attachmentName: "Submitted via Preview Workspace",
          score: null,
          maxPoints: 20,
          feedback: "",
          origin: "local-preview",
        },
        ...prev.submissions,
      ],
    }));
    setMessage("Preview submission saved on this device — visible in the Educator Submission Review preview.");
  }

  return (
    <div className="page-shell">
      <header className="page-header">
        <div>
          <p className="eyebrow">Personal Learning Catalogue</p>
          <h1>My Learning</h1>
          <p className="muted">Continue where you left off, review saved courses and bookmarks, and track your active study sessions.</p>
        </div>
        <div className="reader-actions">
          <Link className="primary" href="/discover">Discover courses</Link>
          <Link className="secondary" href="/flashcards">Flashcard decks</Link>
          <Link className="secondary" href="/practice">Practice hub</Link>
        </div>
      </header>

      <PreviewBanner
        title="My Learning · Connected bookmarks & local preview courses"
        detail="Real library bookmarks sync with your account when signed in; preview courses and demo class assignments stay in this browser only."
      />

      {message && <p role="status" className="feedback-banner">{message}</p>}

      <div className="kpi-row" aria-label="Learning summary metrics">
        <div className="kpi-card">
          <span className="kpi-label">Active Courses</span>
          <span className="kpi-value">{inProgressCourses.length}</span>
          <span className="small muted">Preview courses in progress</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Completed</span>
          <span className="kpi-value">{completedCourses.length}</span>
          <span className="small muted">All chapters read</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Saved in Browser</span>
          <span className="kpi-value">{preview.savedIds.length}</span>
          <span className="small muted">Preview saved items</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Server Bookmarks</span>
          <span className="kpi-value">{bookmarks.data?.length ?? 0}</span>
          <span className="small muted">Synced reading bookmarks</span>
        </div>
      </div>

      <div className="workspace-grid">
        <div>
          <div className="tab-bar" role="tablist" aria-label="My learning sections">
            <button
              type="button"
              role="tab"
              aria-selected={tab === "IN_PROGRESS"}
              className={tab === "IN_PROGRESS" ? "tab-btn active" : "tab-btn"}
              onClick={() => setTab("IN_PROGRESS")}
            >
              In Progress ({inProgressCourses.length})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={tab === "COMPLETED"}
              className={tab === "COMPLETED" ? "tab-btn active" : "tab-btn"}
              onClick={() => setTab("COMPLETED")}
            >
              Completed ({completedCourses.length})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={tab === "SAVED"}
              className={tab === "SAVED" ? "tab-btn active" : "tab-btn"}
              onClick={() => setTab("SAVED")}
            >
              Saved ({savedCourses.length + (bookmarks.data?.length ?? 0)})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={tab === "ASSIGNMENTS"}
              className={tab === "ASSIGNMENTS" ? "tab-btn active" : "tab-btn"}
              onClick={() => setTab("ASSIGNMENTS")}
            >
              Preview Assignments ({preview.assignments.length})
            </button>
          </div>

          <div className="search-form">
            <label>
              Filter my learning
              <input
                type="search"
                value={search}
                onChange={e => setSearch(e.target.value)}
                placeholder="Search by course title or subject…"
              />
            </label>
          </div>

          {tab === "IN_PROGRESS" && (
            <section aria-label="Continue learning">
              <h2>Continue Learning</h2>
              {filterBySearch(inProgressCourses).length === 0 && (
                <div className="panel">
                  <p className="muted">No courses in progress match your filter. Open a course from Discover to start reading.</p>
                  <Link className="primary" href="/discover">Explore courses</Link>
                </div>
              )}
              {filterBySearch(inProgressCourses).map(({ course, pct, chapter }) => (
                <article className="panel goal-card" key={course.id}>
                  <div className="page-header">
                    <div>
                      <span className="eyebrow">{course.subjectName} · {course.level}</span>
                      <h3>{course.title}</h3>
                      <p className="muted small">Next: {chapter.title}</p>
                    </div>
                    <OriginBadge origin="local-preview" label={`${pct}% read · Preview`} />
                  </div>
                  <div className="progress-track" aria-hidden="true">
                    <div className="progress-fill" style={{ width: `${pct}%` }} />
                  </div>
                  <div className="reader-actions">
                    <Link className="primary" href={`/reader/${course.resourceId}`}>Continue →</Link>
                    <Link className="secondary" href={`/discover/${course.id}`}>Course details</Link>
                    <Link className="secondary" href={`/flashcards?deckId=${course.deckId}`}>Flashcards</Link>
                  </div>
                </article>
              ))}
            </section>
          )}

          {tab === "COMPLETED" && (
            <section aria-label="Completed learning">
              <h2>Completed Courses</h2>
              {filterBySearch(completedCourses).length === 0 && (
                <div className="panel">
                  <p className="muted">You haven’t reached the final chapter of a preview course yet. Continue reading Biology 101 to complete it.</p>
                </div>
              )}
              {filterBySearch(completedCourses).map(({ course }) => (
                <article className="panel goal-card" key={course.id}>
                  <div className="page-header">
                    <h3>{course.title}</h3>
                    <span className="badge status-completed">Completed (Preview)</span>
                  </div>
                  <p className="muted">Reading completed. Remember: reading completion records your place, not concept mastery.</p>
                  <div className="reader-actions">
                    <Link className="primary" href={`/practice/${course.practiceSetId}`}>Practise this topic</Link>
                    <Link className="secondary" href={`/reader/${course.resourceId}`}>Review reading</Link>
                  </div>
                </article>
              ))}
            </section>
          )}

          {tab === "SAVED" && (
            <section aria-label="Saved courses and bookmarks">
              <h2>Saved Courses &amp; Server Bookmarks</h2>
              {bookmarks.data && bookmarks.data.length > 0 && (
                <div className="panel">
                  <div className="page-header">
                    <h3>Synced Library Bookmarks</h3>
                    <OriginBadge origin="server" label="Synced with account" />
                  </div>
                  {bookmarks.data.map(b => (
                    <div className="saved-item" key={b.id}>
                      <span>{b.note || "Saved passage"}</span>
                      <Link className="secondary" href={`/reader/${b.resourceId}`}>Open passage →</Link>
                    </div>
                  ))}
                </div>
              )}
              {filterBySearch(savedCourses).map(({ course, pct }) => (
                <article className="panel goal-card" key={course.id}>
                  <div className="page-header">
                    <div>
                      <span className="eyebrow">{course.subjectName}</span>
                      <h3>{course.title}</h3>
                    </div>
                    <OriginBadge origin="local-preview" label="Saved in browser" />
                  </div>
                  <p className="muted small">Reading progress: {pct}%</p>
                  <div className="reader-actions">
                    <Link className="primary" href={`/reader/${course.resourceId}`}>Open Reader</Link>
                    <button
                      type="button"
                      className="secondary"
                      onClick={() => {
                        update(prev => ({ ...prev, savedIds: prev.savedIds.filter(id => id !== course.id) }));
                        setMessage(`Removed "${course.title}" from saved items in this browser.`);
                      }}
                    >
                      Unsave
                    </button>
                  </div>
                </article>
              ))}
            </section>
          )}

          {tab === "ASSIGNMENTS" && (
            <section aria-label="Preview assignments">
              <h2>Preview Class Assignments (F13 Demonstration)</h2>
              <p className="muted small">These assignments belong to the isolated Biology 101 preview fixture store so you can test learner submission → educator review end-to-end.</p>
              {preview.assignments.map(assignment => (
                <article className="panel goal-card" key={assignment.id}>
                  <div className="page-header">
                    <div>
                      <span className="eyebrow">{assignment.className} · Due {assignment.dueDate}</span>
                      <h3>{assignment.title}</h3>
                    </div>
                    <OriginBadge
                      origin="local-preview"
                      label={assignment.learnerSubmission?.status === "SUBMITTED" ? "Submitted (Preview)" : "Preview assignment"}
                    />
                  </div>
                  <p>{assignment.description}</p>
                  <p className="muted small">{assignment.instructions}</p>
                  {assignment.learnerSubmission?.status === "SUBMITTED" ? (
                    <div className="feedback-banner">
                      <strong>Your preview response is submitted:</strong>
                      <p>{assignment.learnerSubmission.responseText}</p>
                      <Link href="/educator?tab=submissions">Inspect in Educator Submission Review →</Link>
                    </div>
                  ) : (
                    <div className="form" style={{ marginTop: "0.75rem" }}>
                      <label>
                        Your worksheet response (Preview)
                        <textarea
                          value={responseText[assignment.id] ?? ""}
                          onChange={e => setResponseText(prev => ({ ...prev, [assignment.id]: e.target.value }))}
                          placeholder="Write your response comparing diffusion, osmosis, and active transport…"
                        />
                      </label>
                      <div className="reader-actions">
                        <button type="button" onClick={() => submitPreviewAssignment(assignment.id)}>
                          Submit preview response
                        </button>
                      </div>
                    </div>
                  )}
                </article>
              ))}
            </section>
          )}
        </div>

        <aside aria-label="Goals and upcoming deadlines">
          <section className="panel">
            <span className="eyebrow">Direction</span>
            <h2>Your Learning Goal</h2>
            <p className="muted">Set and review personal learning goals on your main learning dashboard.</p>
            <Link className="secondary" href="/learn#goals-heading">View &amp; manage goals →</Link>
          </section>

          <section className="panel">
            <div className="page-header">
              <div>
                <span className="eyebrow">Schedule</span>
                <h2>Upcoming Deadlines</h2>
              </div>
              <OriginBadge origin="local-preview" label="Preview" />
            </div>
            {preview.calendarEvents.slice(0, 3).map(ev => (
              <div className="saved-item" key={ev.id}>
                <div>
                  <strong>{ev.title}</strong>
                  <p className="muted small">{ev.date} · {ev.startTime}</p>
                </div>
                <Link className="quiet" href={ev.linkedRoute}>Open →</Link>
              </div>
            ))}
            <div className="reader-actions">
              <Link className="secondary" href="/calendar">Open full calendar</Link>
            </div>
          </section>

          <section className="panel-accent">
            <h2>Keep Going!</h2>
            <p className="muted">Test your recall with active-recall flashcards or formative practice questions.</p>
            <div className="reader-actions">
              <Link className="primary" href="/flashcards">Study flashcards</Link>
              <Link className="secondary" href="/practice">Start a practice quiz</Link>
            </div>
          </section>
        </aside>
      </div>
    </div>
  );
}
