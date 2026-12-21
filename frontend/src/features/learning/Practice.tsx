"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import { Feedback } from "@/components/Feedback";
import { OriginBadge, PreviewBanner } from "@/components/PreviewBanner";
import { usePreviewStore } from "@/lib/preview/store";

type PracticeSet = { id: string; title: string; conceptId: string; version: number; itemCount: number };
type Summary = { id: string; title: string; conceptId: string; attemptNumber: number; version: number;
  status: "ACTIVE" | "COMPLETED"; score: number | null; maximumScore: number };
type Answer = { id: string; itemId: string; answer: string; correct: boolean; feedback: string; respondedAt: string };
type Attempt = { attempt: Summary; items: { id: string; position: number; prompt: string; hint: string; latestAnswer: Answer | null }[];
  responses: Answer[] };

export function PracticeCatalogue({ conceptId }: { conceptId?: string }) {
  const router = useRouter();
  const [offset, setOffset] = useState(0);
  const sets = useApi<PracticeSet[]>(`learning/practice-sets?limit=100${conceptId ? `&conceptId=${encodeURIComponent(conceptId)}` : ""}`);
  const history = useApi<Summary[]>(`learning/practice-attempts?limit=10&offset=${offset}`);
  const { state: preview } = usePreviewStore();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  async function start(id: string) {
    setBusy(true); setError("");
    try {
      const result = await api<Attempt>(`learning/practice-sets/${id}/attempts`, "POST", {});
      router.push(`/practice/${result.attempt.id}`);
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Could not start practice."); setBusy(false); }
  }
  return <div className="page-shell">
    <Link className="back" href="/learn">← Back to my learning</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">Try, reflect, try again · Exploratory</p>
        <h1>Practice</h1>
        <p className="muted">Explore questions at your own pace. Feedback helps you learn; practice scores are not official grades or mastery.</p>
      </div>
      <div className="reader-actions">
        <Link className="secondary" href="/flashcards">Flashcard decks</Link>
        <Link className="secondary" href="/revision">My revision</Link>
        <Link className="secondary" href="/progress">My progress</Link>
      </div>
    </header>
    <Feedback loading={sets.loading} error={error || sets.error?.message} />
    <div className="card-grid">{sets.data?.map(set => <article className="panel" key={set.id}>
      <span className="badge status-neutral">{set.itemCount} questions · Version {set.version}</span>
      <h2>{set.title}</h2>
      <p><Link href={`/concepts/${set.conceptId}`}>Review the concept and reading</Link></p>
      <button disabled={busy} onClick={() => start(set.id)}>Start practice</button>
    </article>)}</div>
    {sets.data?.length === 0 && <p>No practice is published for this concept yet. <Link href="/practice">Browse all practice</Link></p>}

    <section aria-labelledby="preview-practice-heading" style={{ marginTop: "2rem" }}>
      <div className="section-heading">
        <div>
          <span className="eyebrow">Interactive Preview Practice</span>
          <h2 id="preview-practice-heading">Biology 101 &amp; Science Practice Sets (Preview)</h2>
        </div>
        <OriginBadge origin="local-preview" label="Practice preview — scores not recorded" />
      </div>
      <div className="card-grid">
        {preview.practiceSets.map(ps => (
          <article className="panel" key={ps.id}>
            <div className="page-header" style={{ marginBottom: "0.4rem" }}>
              <span className="badge status-neutral">{ps.questions.length} questions · {ps.subjectName}</span>
              <OriginBadge origin="local-preview" label="Preview" />
            </div>
            <h3>{ps.title}</h3>
            <p className="muted">{ps.description}</p>
            {ps.lastScore !== null && (
              <p className="small muted">Latest preview score: {ps.lastScore} / {ps.questions.length} ({ps.completedCount} completed run)</p>
            )}
            <div className="reader-actions">
              <Link className="primary" href={`/practice/${ps.id}`}>Start preview practice</Link>
              <Link className="secondary" href="/reader/preview-resource-cell-biology">Review Biology 101 reading</Link>
            </div>
          </article>
        ))}
      </div>
    </section>

    <section aria-labelledby="practice-history">
      <h2 id="practice-history">My practice history</h2>
      <Feedback loading={history.loading} error={history.error?.message} />
      {history.error && <button className="secondary" onClick={history.reload}>Reload practice history</button>}
      {history.data?.length === 0 && <p className="muted">{offset ? "No more attempts." : "Your practice attempts will appear here."}</p>}
      <div className="card-grid">{history.data?.map(attempt => <article className="panel goal-card" key={attempt.id}>
        <span className={`badge ${attempt.status === "COMPLETED" ? "status-completed" : "status-active"}`}>
          {attempt.status === "ACTIVE" ? "In progress" : `Completed · ${attempt.score}/${attempt.maximumScore}`}
        </span>
        <h3>{attempt.title}</h3>
        <p className="muted">Attempt {attempt.attemptNumber}</p>
        <Link className="secondary" href={`/practice/${attempt.id}`}>{attempt.status === "ACTIVE" ? "Continue practice" : "Review practice"}</Link>
      </article>)}</div>
      {(offset > 0 || history.data?.length === 10) && <div className="reader-actions">
        <button disabled={offset === 0} onClick={() => setOffset(value => Math.max(0, value - 10))}>Previous attempts</button>
        <button disabled={history.data?.length !== 10} onClick={() => setOffset(value => value + 10)}>More attempts</button>
      </div>}
    </section>
  </div>;
}

function PreviewPracticeRunner({ id }: { id: string }) {
  const { state: preview, update } = usePreviewStore();
  const practiceSet = preview.practiceSets.find(ps => ps.id === id) ?? preview.practiceSets[0];
  const [selectedOptions, setSelectedOptions] = useState<Record<string, string>>(() => {
    const init: Record<string, string> = {};
    for (const [k, v] of Object.entries(practiceSet.answers)) init[k] = v.selected;
    return init;
  });
  const [completed, setCompleted] = useState(false);
  const [onlyMistakes, setOnlyMistakes] = useState(false);
  const [message, setMessage] = useState("");

  const questions = practiceSet.questions;
  const answeredCount = Object.keys(practiceSet.answers).length;
  const correctCount = Object.values(practiceSet.answers).filter(a => a.correct).length;
  const pct = questions.length > 0 ? Math.round((answeredCount / questions.length) * 100) : 0;

  function checkQuestion(qId: string, correctOption: string, index: number) {
    const chosen = selectedOptions[qId];
    if (!chosen) return;
    const isCorrect = chosen === correctOption;
    update(prev => ({
      ...prev,
      practiceSets: prev.practiceSets.map(ps =>
        ps.id === practiceSet.id
          ? {
              ...ps,
              answers: {
                ...ps.answers,
                [qId]: { selected: chosen, correct: isCorrect },
              },
            }
          : ps
      ),
    }));
    setMessage(`Question ${index + 1} checked — ${isCorrect ? "Correct!" : "See explanation and retry anytime."}`);
  }

  function finishPractice() {
    update(prev => ({
      ...prev,
      practiceSets: prev.practiceSets.map(ps =>
        ps.id === practiceSet.id
          ? {
              ...ps,
              completedCount: ps.completedCount + 1,
              lastScore: Object.values(ps.answers).filter(a => a.correct).length,
            }
          : ps
      ),
    }));
    setCompleted(true);
    setMessage("Preview practice complete — this score isn't recorded in your account.");
  }

  function resetPractice() {
    update(prev => ({
      ...prev,
      practiceSets: prev.practiceSets.map(ps =>
        ps.id === practiceSet.id ? { ...ps, answers: {} } : ps
      ),
    }));
    setSelectedOptions({});
    setCompleted(false);
    setOnlyMistakes(false);
    setMessage("Preview practice reset for a fresh attempt.");
  }

  const visibleQuestions = onlyMistakes
    ? questions.filter(q => practiceSet.answers[q.id] && !practiceSet.answers[q.id].correct)
    : questions;

  return (
    <div className="page-shell">
      <Link className="back" href="/practice">← Back to practice</Link>
      <PreviewBanner
        title="Practice Preview · Scores not recorded on the server"
        detail="Check answers for immediate formative explanations, review mistakes, or retry questions."
      />
      <header className="page-header">
        <div>
          <p className="eyebrow">{practiceSet.subjectName} · Exploratory Practice Preview</p>
          <h1>{practiceSet.title}</h1>
          <p className="muted">{practiceSet.description}</p>
        </div>
        <span className={`badge ${completed ? "status-completed" : "status-active"}`}>
          {completed ? "Completed (Preview)" : `${answeredCount} / ${questions.length} answered`}
        </span>
      </header>

      <div className="progress-track" aria-hidden="true">
        <div className="progress-fill secure" style={{ width: `${pct}%` }} />
      </div>

      <div className="step-pills" aria-hidden="true">
        {questions.map((q, idx) => {
          const ans = practiceSet.answers[q.id];
          return (
            <span
              key={q.id}
              className={`step-pill ${ans ? (ans.correct ? "correct" : "answered") : ""}`}
            >
              Q{idx + 1}
            </span>
          );
        })}
      </div>

      {completed && (
        <section className="panel-accent" aria-label="Practice result">
          <h2>Preview practice complete — this score isn&apos;t recorded in your account</h2>
          <p>Latest answers correct: <strong>{correctCount} / {questions.length}</strong></p>
          <p className="muted">This is formative preview feedback, not an official grade or a server mastery record.</p>
          <div className="reader-actions">
            {correctCount < questions.length && (
              <button type="button" className="secondary" onClick={() => setOnlyMistakes(v => !v)}>
                {onlyMistakes ? "Show all questions" : "Review mistakes"}
              </button>
            )}
            <button type="button" className="secondary" onClick={resetPractice}>Try again</button>
            <Link className="primary" href="/my-learning">Return to My Learning</Link>
            <Link className="secondary" href="/progress">View Progress</Link>
          </div>
        </section>
      )}

      {visibleQuestions.map(item => {
        const index = questions.findIndex(q => q.id === item.id);
        const latest = practiceSet.answers[item.id];
        return (
          <section className="panel goal-card" key={item.id} aria-label={`Question ${index + 1}`}>
            <div className="page-header">
              <h2>Question {index + 1}</h2>
              {latest && (
                <span className={`badge ${latest.correct ? "status-correct" : "status-developing"}`}>
                  {latest.correct ? "Correct" : "Retry available"}
                </span>
              )}
            </div>
            <p>{item.prompt}</p>
            <details>
              <summary>Show hint</summary>
              <p className="muted">{item.hint}</p>
            </details>

            <div className="form" style={{ marginTop: "0.75rem" }}>
              {item.options.map(option => (
                <label
                  key={option}
                  className="panel-subtle"
                  style={{ flexDirection: "row", alignItems: "center", gap: "0.65rem", cursor: "pointer" }}
                >
                  <input
                    type="radio"
                    name={`pq-${item.id}`}
                    style={{ width: "auto" }}
                    value={option}
                    checked={(selectedOptions[item.id] ?? "") === option}
                    onChange={() => setSelectedOptions(prev => ({ ...prev, [item.id]: option }))}
                  />
                  <span>{option}</span>
                </label>
              ))}
              <div className="reader-actions">
                <button
                  type="button"
                  disabled={!selectedOptions[item.id]}
                  onClick={() => checkQuestion(item.id, item.correctOption, index)}
                >
                  {latest ? "Try again" : "Check answer"}
                </button>
              </div>
            </div>

            {latest && (
              <div role="status" className={`feedback-banner ${latest.correct ? "correct" : ""}`}>
                <p><strong>Your latest answer:</strong> {latest.selected}</p>
                <p>{item.explanation}</p>
              </div>
            )}
          </section>
        );
      })}

      {message && <p role="status" className="feedback-banner">{message}</p>}

      {!completed && (
        <div className="panel-subtle">
          <button
            type="button"
            disabled={answeredCount < questions.length}
            onClick={finishPractice}
          >
            Finish Practice
          </button>
          <p className="muted">Check every question before finishing practice.</p>
        </div>
      )}
    </div>
  );
}

function LivePracticeAttempt({ id }: { id: string }) {
  const state = useApi<Attempt>(`learning/practice-attempts/${id}`);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  async function act(path: string, body: object, success: string) {
    setBusy(true); setError(""); setMessage("");
    try { await api(path, "POST", body); state.reload(); setMessage(success); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Could not save practice."); }
    finally { setBusy(false); }
  }
  const data = state.data;
  const completed = data?.attempt.status === "COMPLETED";
  const answeredCount = data?.items.filter(item => item.latestAnswer !== null).length ?? 0;
  const totalCount = data?.items.length ?? 0;
  const pct = totalCount > 0 ? Math.round((answeredCount / totalCount) * 100) : 0;

  return <div className="page-shell">
    <Link className="back" href="/practice">← Back to practice</Link>
    <Feedback loading={state.loading} error={error || state.error?.message} />
    {data && <>
      <header className="page-header">
        <div>
          <p className="eyebrow">Attempt {data.attempt.attemptNumber} · Version {data.attempt.version} · Exploratory</p>
          <h1>{data.attempt.title}</h1>
          <p className="muted">Try each question, read the feedback and retry whenever it helps. Completion records your latest answers.</p>
        </div>
        <span className={`badge ${completed ? "status-completed" : "status-active"}`}>
          {completed ? "Completed" : `${answeredCount} / ${totalCount} answered`}
        </span>
      </header>
      <div className="progress-track" aria-hidden="true">
        <div className="progress-fill secure" style={{ width: `${pct}%` }} />
      </div>
      <div className="step-pills" aria-hidden="true">
        {data.items.map((item, idx) => <span
          key={item.id}
          className={`step-pill ${item.latestAnswer ? (item.latestAnswer.correct ? "correct" : "answered") : ""}`}
        >Q{idx + 1}</span>)}
      </div>
      {completed && <section className="panel-accent" aria-label="Practice result">
        <h2>Practice complete</h2>
        <p>Latest answers correct: {data.attempt.score} / {data.attempt.maximumScore}</p>
        <p className="muted">This is practice feedback, not an official grade or a measure of mastery.</p>
        <div className="reader-actions">
          <Link className="primary" href={`/revision?conceptId=${data.attempt.conceptId}`}>Schedule revision for this concept</Link>
          <Link className="secondary" href={`/progress/${data.attempt.conceptId}`}>View concept progress</Link>
        </div>
      </section>}
      {data.items.map((item, index) => <section className="panel goal-card" key={item.id} aria-label={`Question ${index + 1}`}>
        <div className="page-header">
          <h2>Question {index + 1}</h2>
          {item.latestAnswer && <span className={`badge ${item.latestAnswer.correct ? "status-correct" : "status-developing"}`}>
            {item.latestAnswer.correct ? "Correct" : "Retry available"}
          </span>}
        </div>
        <p>{item.prompt}</p>
        <details><summary>Show hint</summary><p className="muted">{item.hint}</p></details>
        {item.latestAnswer && <div role="status" className={`feedback-banner ${item.latestAnswer.correct ? "correct" : ""}`}>
          <p>Your latest answer: {item.latestAnswer.answer}</p>
          <p>{item.latestAnswer.feedback}</p>
        </div>}
        {!completed && <form className="form" onSubmit={event => {
          event.preventDefault(); const answer = String(new FormData(event.currentTarget).get("answer"));
          void act(`learning/practice-attempts/${id}/responses`, { itemId: item.id, answer }, `Question ${index + 1} feedback saved.`);
        }}>
          <label>Your answer<input name="answer" required maxLength={64} autoComplete="off" placeholder="Enter a number, for example -3 or 4.5" /></label>
          <div className="reader-actions">
            <button disabled={busy}>{item.latestAnswer ? "Try again" : "Check answer"}</button>
          </div>
        </form>}
      </section>)}
      {message && <p role="status" className="feedback-banner">{message}</p>}
      {!completed && <div className="panel-subtle">
        <button disabled={busy || data.items.some(item => !item.latestAnswer)}
          onClick={() => act(`learning/practice-attempts/${id}/complete`, {}, "Practice completed.")}>Complete practice</button>
        <p className="muted">Answer every question before completing. Incorrect answers are welcome; you can review them or start another attempt.</p>
      </div>}
      {!!data.responses.length && <details><summary>My response history (latest 100)</summary>
        <ol>{data.responses.map(answer => <li key={answer.id}>
          Question {data.items.findIndex(item => item.id === answer.itemId) + 1}: {answer.answer} — {answer.feedback}
        </li>)}</ol>
      </details>}
    </>}
  </div>;
}

export function PracticeAttempt({ id }: { id: string }) {
  if (id.startsWith("preview-")) {
    return <PreviewPracticeRunner id={id} />;
  }
  return <LivePracticeAttempt id={id} />;
}
