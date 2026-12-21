"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import { Feedback } from "@/components/Feedback";
import { OriginBadge, PreviewBanner } from "@/components/PreviewBanner";
import { usePreviewStore } from "@/lib/preview/store";

type OpenAssessment = { id: string; title: string; assessmentType: string; itemCount: number };
type AttemptSummary = { id: string; assessmentId: string; status: "STARTED" | "SUBMITTED" | "GRADED";
  startedAt: string; submittedAt: string | null; gradedAt: string | null; score: number | null; maximumScore: number };
type AttemptItem = { questionId: string; position: number; prompt: string; answer: string | null; correct: boolean | null };
type AttemptDetail = { attempt: AttemptSummary; items: AttemptItem[] };

export function AssessmentCatalogue() {
  const router = useRouter();
  const [offset, setOffset] = useState(0);
  const assessments = useApi<OpenAssessment[]>("assessments/published?limit=100");
  const history = useApi<AttemptSummary[]>(`assessments/attempts?limit=10&offset=${offset}`);
  const { state: preview } = usePreviewStore();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  async function start(id: string) {
    setBusy(true); setError("");
    try {
      const result = await api<AttemptDetail>(`assessments/${id}/attempts`, "POST", {});
      router.push(`/assessments/${result.attempt.id}`);
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Could not start the assessment."); setBusy(false); }
  }
  const attempted = new Map((history.data ?? []).map(attempt => [attempt.assessmentId, attempt]));
  return <div className="page-shell">
    <Link className="back" href="/learn">← Back to my learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">Show what you know · Single attempt</p>
        <h1>Assessments</h1>
        <p className="muted">Open assessments need no school, tutor or teacher. If you are in a class or programme, you also see the ones your teachers set for it. Each assessment may be attempted once.</p>
      </div>
      <div className="reader-actions">
        <Link className="secondary" href="/practice">Practice first</Link>
        <Link className="secondary" href="/progress">My progress</Link>
      </div>
    </header>
    <Feedback loading={assessments.loading} error={error || assessments.error?.message} />
    <div className="card-grid">{assessments.data?.map(item => {
      const existing = attempted.get(item.id);
      return <article className="panel" key={item.id}>
        <span className="badge status-neutral">{item.assessmentType} · {item.itemCount} questions</span>
        <h2>{item.title}</h2>
        <div className="reader-actions">
          {existing
            ? <Link className="secondary" href={`/assessments/${existing.id}`}>{existing.status === "GRADED" ? "View my result" : "Continue attempt"}</Link>
            : <button disabled={busy} onClick={() => start(item.id)}>Start assessment</button>}
        </div>
      </article>;
    })}</div>
    {assessments.data?.length === 0 && <p>No assessments are published yet.</p>}

    <section aria-labelledby="preview-assessments-heading" style={{ marginTop: "2rem" }}>
      <div className="section-heading">
        <div>
          <span className="eyebrow">Preview Assessment Walkthrough</span>
          <h2 id="preview-assessments-heading">Sample Quiz Demonstration (Preview)</h2>
        </div>
        <OriginBadge origin="local-preview" label="Preview quiz — not an official grade" />
      </div>
      <div className="card-grid">
        {preview.assessments
          .filter(a => a.status === "PUBLISHED")
          .map(quiz => (
            <article className="panel" key={quiz.id}>
              <div className="page-header" style={{ marginBottom: "0.4rem" }}>
                <span className="badge status-neutral">{quiz.assessmentType} · {quiz.questions.length} questions</span>
                <OriginBadge
                  origin="local-preview"
                  label={quiz.attemptStatus === "GRADED" ? `Preview result: ${quiz.score}/${quiz.questions.length}` : "Preview only"}
                />
              </div>
              <h3>{quiz.title}</h3>
              <p className="muted small">Demonstrates single-attempt locking, submit confirmation, and preview result display without sending submissions to the server.</p>
              <div className="reader-actions">
                <Link className="primary" href={`/assessments/${quiz.id}`}>
                  {quiz.attemptStatus === "GRADED" ? "View preview result" : "Open preview quiz"}
                </Link>
              </div>
            </article>
          ))}
      </div>
    </section>

    <section aria-labelledby="assessment-history">
      <h2 id="assessment-history">My assessment attempts</h2>
      <Feedback loading={history.loading} error={history.error?.message} />
      {history.error && <button className="secondary" onClick={history.reload}>Reload attempts</button>}
      {history.data?.length === 0 && <p className="muted">{offset ? "No more attempts." : "Your assessment attempts will appear here."}</p>}
      <div className="card-grid">{history.data?.map(attempt => <article className="panel goal-card" key={attempt.id}>
        <p><span className={`badge ${attempt.status === "GRADED" ? "status-completed" : "status-active"}`}>
          {attempt.status === "GRADED" ? `Graded · ${attempt.score}/${attempt.maximumScore}`
            : attempt.status === "SUBMITTED" ? "Submitted, awaiting grading" : "In progress"}
        </span></p>
        <Link className="secondary" href={`/assessments/${attempt.id}`}>{attempt.status === "STARTED" ? "Continue attempt" : "Review attempt"}</Link>
      </article>)}</div>
      {(offset > 0 || history.data?.length === 10) && <div className="reader-actions">
        <button disabled={offset === 0} onClick={() => setOffset(value => Math.max(0, value - 10))}>Previous attempts</button>
        <button disabled={history.data?.length !== 10} onClick={() => setOffset(value => value + 10)}>More attempts</button>
      </div>}
    </section>
  </div>;
}

function PreviewAssessmentRunner({ id }: { id: string }) {
  const { state: preview, update } = usePreviewStore();
  const quiz = preview.assessments.find(a => a.id === id) ?? preview.assessments[0];
  const [confirming, setConfirming] = useState(false);
  const [message, setMessage] = useState("");

  const graded = quiz.attemptStatus === "GRADED";
  const answeredCount = Object.keys(quiz.answers).filter(k => Boolean(quiz.answers[k])).length;
  const totalCount = quiz.questions.length;
  const unansweredCount = totalCount - answeredCount;
  const pct = totalCount > 0 ? Math.round((answeredCount / totalCount) * 100) : 0;

  function selectAnswer(questionId: string, option: string) {
    if (graded) return;
    update(prev => ({
      ...prev,
      assessments: prev.assessments.map(a =>
        a.id === quiz.id
          ? {
              ...a,
              attemptStatus: "STARTED",
              answers: { ...a.answers, [questionId]: option },
            }
          : a
      ),
    }));
    setMessage("Preview answer saved in this browser.");
  }

  function submitPreviewQuiz() {
    let score = 0;
    for (const q of quiz.questions) {
      if (quiz.answers[q.id] === q.correctOption) score += 1;
    }
    update(prev => ({
      ...prev,
      assessments: prev.assessments.map(a =>
        a.id === quiz.id
          ? {
              ...a,
              attemptStatus: "GRADED",
              score,
              submittedAt: new Date().toISOString(),
            }
          : a
      ),
    }));
    setConfirming(false);
    setMessage("Preview quiz submitted and locked in this browser — not recorded as an official grade.");
  }

  return (
    <div className="page-shell">
      <Link className="back" href="/assessments">← Back to assessments</Link>
      <PreviewBanner
        title="Preview Quiz Attempt · Isolated local demonstration"
        detail="This preview attempt demonstrates question navigation, submit confirmation, and locked results without creating a server assessment submission."
      />
      <header className="page-header">
        <div>
          <p className="eyebrow">Preview Assessment · {quiz.subjectName}</p>
          <h1>{quiz.title}</h1>
        </div>
        <OriginBadge
          origin="local-preview"
          label={graded ? `Preview result · ${quiz.score}/${totalCount}` : `${answeredCount}/${totalCount} answered · Preview`}
        />
      </header>
      <div className="progress-track" aria-hidden="true">
        <div className="progress-fill" style={{ width: `${pct}%` }} />
      </div>
      <div className="step-pills" aria-hidden="true">
        {quiz.questions.map((q, idx) => (
          <span
            key={q.id}
            className={`step-pill ${graded && quiz.answers[q.id] === q.correctOption ? "correct" : quiz.answers[q.id] ? "answered" : ""}`}
          >
            Q{idx + 1}
          </span>
        ))}
      </div>

      {graded && (
        <section className="panel-accent" aria-label="Assessment result">
          <div className="page-header">
            <h2>Preview Result</h2>
            <OriginBadge origin="local-preview" label="Sample score — not an official grade" />
          </div>
          <p>Preview score: <strong>{quiz.score} / {totalCount}</strong></p>
          <p className="muted">This attempt is locked in preview mode and is never recorded as an official grade on your account.</p>
          <div className="reader-actions">
            <Link className="primary" href="/my-learning">Return to My Learning</Link>
            <Link className="secondary" href="/progress">View Progress</Link>
          </div>
        </section>
      )}

      {quiz.questions.map((item, idx) => {
        const chosen = quiz.answers[item.id] ?? "";
        const isCorrect = graded ? chosen === item.correctOption : null;
        return (
          <section className="panel goal-card" key={item.id} aria-label={`Question ${idx + 1}`}>
            <div className="page-header">
              <h2>Question {idx + 1}</h2>
              {chosen && !graded && <span className="badge status-neutral">Saved in browser</span>}
              {graded && isCorrect !== null && (
                <span className={`badge ${isCorrect ? "status-correct" : "status-danger"}`}>
                  {isCorrect ? "Correct (Preview)" : "Not correct (Preview)"}
                </span>
              )}
            </div>
            <p>{item.prompt}</p>
            <div className="form">
              {item.options.map(option => (
                <label
                  key={option}
                  className="panel-subtle"
                  style={{ flexDirection: "row", alignItems: "center", gap: "0.65rem", cursor: graded ? "default" : "pointer" }}
                >
                  <input
                    type="radio"
                    name={`aq-${item.id}`}
                    style={{ width: "auto" }}
                    disabled={graded}
                    checked={chosen === option}
                    onChange={() => selectAnswer(item.id, option)}
                  />
                  <span>{option}</span>
                </label>
              ))}
            </div>
          </section>
        );
      })}

      {message && <p role="status" className="feedback-banner">{message}</p>}

      {!graded && !confirming && (
        <div className="panel-subtle">
          <button type="button" disabled={answeredCount === 0} onClick={() => setConfirming(true)}>
            Review &amp; submit preview quiz
          </button>
          <p className="muted">
            {unansweredCount === 0
              ? "All questions answered. Ready to confirm submission."
              : `${unansweredCount} question(s) still unanswered.`}
          </p>
        </div>
      )}

      {!graded && confirming && (
        <div className="panel-accent" role="dialog" aria-label="Confirm preview quiz submission">
          <h3>Confirm preview submission</h3>
          <p>
            You have answered <strong>{answeredCount} of {totalCount}</strong> questions
            {unansweredCount > 0 ? ` (${unansweredCount} unanswered)` : ""}. Once submitted, this preview attempt is locked.
          </p>
          <div className="reader-actions">
            <button type="button" onClick={submitPreviewQuiz}>Confirm submit preview</button>
            <button type="button" className="secondary" onClick={() => setConfirming(false)}>Continue editing answers</button>
          </div>
        </div>
      )}
    </div>
  );
}

function LiveAssessmentAttempt({ id }: { id: string }) {
  const state = useApi<AttemptDetail>(`assessments/attempts/${id}`);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  async function saveAnswer(questionId: string, answer: string) {
    setBusy(true); setError(""); setMessage("");
    try { await api(`assessments/attempts/${id}/responses`, "POST", { questionId, answer });
      state.reload(); setMessage("Answer saved."); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Could not save your answer."); }
    finally { setBusy(false); }
  }
  async function submit() {
    setBusy(true); setError(""); setMessage("");
    try { await api(`assessments/attempts/${id}/submit`, "POST", {});
      state.reload(); setMessage("Assessment submitted and graded."); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Could not submit the assessment."); }
    finally { setBusy(false); }
  }
  const data = state.data;
  const graded = data?.attempt.status === "GRADED";
  const closed = data?.attempt.status !== "STARTED";
  const savedCount = data?.items.filter(item => item.answer !== null && item.answer !== "").length ?? 0;
  const totalCount = data?.items.length ?? 0;
  const pct = totalCount > 0 ? Math.round((savedCount / totalCount) * 100) : 0;

  return <div className="page-shell">
    <Link className="back" href="/assessments">← Back to assessments</Link>
    <Feedback loading={state.loading} error={error || state.error?.message} />
    {data && <>
      <header className="page-header">
        <div>
          <p className="eyebrow">Assessment attempt · Authoritative</p>
          <h1>Assessment</h1>
        </div>
        <span className={`badge ${graded ? "status-completed" : "status-active"}`}>
          {graded ? "Graded" : `${savedCount} / ${totalCount} saved`}
        </span>
      </header>
      <div className="progress-track" aria-hidden="true">
        <div className="progress-fill" style={{ width: `${pct}%` }} />
      </div>
      <div className="step-pills" aria-hidden="true">
        {data.items.map((item, idx) => <span
          key={item.questionId}
          className={`step-pill ${graded && item.correct ? "correct" : item.answer ? "answered" : ""}`}
        >Q{idx + 1}</span>)}
      </div>
      {graded && <section className="panel-accent" aria-label="Assessment result">
        <h2>Result</h2>
        <p>Score: {data.attempt.score} / {data.attempt.maximumScore}</p>
        <p className="muted">This is your official result for this assessment.</p>
      </section>}
      {!closed && <p className="muted">Answer every question, then submit. Autosave keeps your latest answer for each question until you submit; once submitted, answers cannot be changed.</p>}
      {data.items.map((item, index) => <section className="panel goal-card" key={item.questionId} aria-label={`Question ${index + 1}`}>
        <div className="page-header">
          <h2>Question {index + 1}</h2>
          {item.answer && !graded && <span className="badge status-neutral">Saved</span>}
        </div>
        <p>{item.prompt}</p>
        {graded && item.correct !== null && <p role="status" className={`badge ${item.correct ? "status-correct" : "status-danger"}`}>{item.correct ? "Correct" : "Not correct"}</p>}
        {!closed && <form className="form" onSubmit={event => {
          event.preventDefault(); const answer = String(new FormData(event.currentTarget).get("answer"));
          void saveAnswer(item.questionId, answer);
        }}>
          <label>Your answer<input name="answer" required maxLength={64} autoComplete="off"
            defaultValue={item.answer ?? ""} placeholder="Enter a number, for example -3 or 4.5" /></label>
          <div className="reader-actions">
            <button disabled={busy}>Save answer</button>
          </div>
        </form>}
        {closed && item.answer && <p className="muted">Your answer: {item.answer}</p>}
      </section>)}
      {message && <p role="status" className="feedback-banner">{message}</p>}
      {!closed && <div className="panel-subtle">
        <button disabled={busy || data.items.some(item => !item.answer)} onClick={submit}>Submit assessment</button>
        <p className="muted">Answer every question before submitting. Submission is final — this assessment may only be attempted once.</p>
      </div>}
    </>}
  </div>;
}

export function AssessmentAttempt({ id }: { id: string }) {
  if (id.startsWith("preview-")) {
    return <PreviewAssessmentRunner id={id} />;
  }
  return <LiveAssessmentAttempt id={id} />;
}
