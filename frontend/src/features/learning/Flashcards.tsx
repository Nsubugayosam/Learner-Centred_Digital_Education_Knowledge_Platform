"use client";
import Link from "next/link";
import { useState } from "react";
import { PreviewBanner } from "@/components/PreviewBanner";
import { usePreviewStore } from "@/lib/preview/store";

export function Flashcards({ initialDeckId = "" }: { initialDeckId?: string }) {
  const { state: preview, update } = usePreviewStore();
  const [selectedDeckId, setSelectedDeckId] = useState(
    initialDeckId && preview.decks.some(d => d.id === initialDeckId)
      ? initialDeckId
      : preview.decks[0]?.id ?? "preview-deck-cell-organelle"
  );
  const [chapterFilter, setChapterFilter] = useState("ALL");
  const [cardSearch, setCardSearch] = useState("");
  const [currentIndex, setCurrentIndex] = useState(0);
  const [revealed, setRevealed] = useState(false);
  const [showHint, setShowHint] = useState(false);
  const [onlyMissed, setOnlyMissed] = useState(false);
  const [statusMsg, setStatusMsg] = useState("");

  const deck = preview.decks.find(d => d.id === selectedDeckId) ?? preview.decks[0];
  const chapters = ["ALL", ...new Set(deck.cards.map(c => c.chapter))];

  const filteredCards = deck.cards.filter(card => {
    if (chapterFilter !== "ALL" && card.chapter !== chapterFilter) return false;
    if (onlyMissed && card.rating !== "AGAIN" && !card.difficult) return false;
    if (cardSearch.trim()) {
      const hay = `${card.prompt} ${card.answer} ${card.chapter}`.toLowerCase();
      if (!hay.includes(cardSearch.trim().toLowerCase())) return false;
    }
    return true;
  });

  const safeIndex = Math.min(currentIndex, Math.max(0, filteredCards.length - 1));
  const currentCard = filteredCards[safeIndex];

  const reviewedCount = deck.cards.filter(c => c.rating !== undefined).length;
  const goodCount = deck.cards.filter(c => c.rating === "GOOD").length;
  const againCount = deck.cards.filter(c => c.rating === "AGAIN").length;
  const pct = deck.cards.length > 0 ? Math.round((reviewedCount / deck.cards.length) * 100) : 0;

  function goToCard(nextIdx: number) {
    setCurrentIndex(Math.max(0, Math.min(nextIdx, Math.max(0, filteredCards.length - 1))));
    setRevealed(false);
    setShowHint(false);
  }

  function rateCard(rating: "AGAIN" | "GOOD") {
    if (!currentCard) return;
    update(prev => ({
      ...prev,
      decks: prev.decks.map(d =>
        d.id === deck.id
          ? {
              ...d,
              cards: d.cards.map(c => (c.id === currentCard.id ? { ...c, rating } : c)),
            }
          : d
      ),
    }));
    setStatusMsg(
      rating === "GOOD"
        ? "Marked as 'Got it' in this browser."
        : "Marked for review ('Again') in this browser."
    );
    if (safeIndex < filteredCards.length - 1) {
      goToCard(safeIndex + 1);
    }
  }

  function toggleDifficult() {
    if (!currentCard) return;
    update(prev => ({
      ...prev,
      decks: prev.decks.map(d =>
        d.id === deck.id
          ? {
              ...d,
              cards: d.cards.map(c => (c.id === currentCard.id ? { ...c, difficult: !c.difficult } : c)),
            }
          : d
      ),
    }));
    setStatusMsg(currentCard.difficult ? "Removed difficult flag." : "Flagged card as difficult.");
  }

  function restartDeck() {
    update(prev => ({
      ...prev,
      decks: prev.decks.map(d =>
        d.id === deck.id
          ? {
              ...d,
              cards: d.cards.map(c => ({ ...c, rating: undefined, difficult: false })),
            }
          : d
      ),
    }));
    setOnlyMissed(false);
    goToCard(0);
    setStatusMsg("Deck review progress reset in this browser.");
  }

  return (
    <div className="page-shell">
      <Link className="back" href={`/reader/${deck.resourceId}`}>← Back to {deck.title} reading</Link>
      <header className="page-header">
        <div>
          <p className="eyebrow">Active Recall Study Mode · {deck.subjectName}</p>
          <h1>{deck.title}</h1>
          <p className="muted">{deck.description}</p>
        </div>
        <div className="reader-actions">
          <Link className="secondary" href={`/reader/${deck.resourceId}`}>Open book reader</Link>
          <Link className="secondary" href="/practice/preview-practice-cell-organelle">Practice questions</Link>
        </div>
      </header>

      <PreviewBanner
        title="Flashcard Study · Preview deck saved in this browser only"
        detail="Deliberately reveal answers, rate your confidence, and review missed cards. Flashcard study aids memory and does not modify your official mastery record."
      />

      {statusMsg && <p role="status" className="feedback-banner">{statusMsg}</p>}

      <div className="search-form panel">
        <label>
          Choose flashcard deck
          <select
            value={deck.id}
            onChange={e => {
              setSelectedDeckId(e.target.value);
              setChapterFilter("ALL");
              setOnlyMissed(false);
              goToCard(0);
            }}
          >
            {preview.decks.map(d => (
              <option key={d.id} value={d.id}>{d.title} ({d.cards.length} cards)</option>
            ))}
          </select>
        </label>
        <label>
          Chapter filter
          <select value={chapterFilter} onChange={e => { setChapterFilter(e.target.value); goToCard(0); }}>
            {chapters.map(ch => (
              <option key={ch} value={ch}>{ch === "ALL" ? "All chapters" : ch}</option>
            ))}
          </select>
        </label>
        <label>
          Search cards
          <input
            type="search"
            value={cardSearch}
            onChange={e => { setCardSearch(e.target.value); goToCard(0); }}
            placeholder="Search mitochondrion, ATP…"
          />
        </label>
        <button type="button" className="secondary" onClick={restartDeck}>Restart deck</button>
      </div>

      <div className="workspace-grid">
        <div>
          {currentCard ? (
            <section className="flashcard-stage" aria-label="Active flashcard">
              <div className="page-header" style={{ marginBottom: 0 }}>
                <span className="badge status-neutral" data-testid="flashcard-position">
                  Card {safeIndex + 1} of {filteredCards.length}
                </span>
                <div className="chip-row" style={{ margin: 0 }}>
                  <span className="badge">{currentCard.chapter}</span>
                  {currentCard.difficult && <span className="badge status-needs-review">Difficult</span>}
                  {currentCard.rating && (
                    <span className={`badge ${currentCard.rating === "GOOD" ? "status-completed" : "status-developing"}`}>
                      {currentCard.rating === "GOOD" ? "Got it" : "Needs review"}
                    </span>
                  )}
                </div>
              </div>

              <div>
                <p className="flashcard-prompt" data-testid="flashcard-prompt">{currentCard.prompt}</p>
                {showHint && <p className="muted" role="status" style={{ marginTop: "0.75rem" }}>Hint: {currentCard.hint}</p>}
              </div>

              {revealed && (
                <div className="flashcard-answer" role="status" data-testid="flashcard-answer">
                  <strong>Answer:</strong>
                  <p style={{ margin: "0.35rem 0 0" }}>{currentCard.answer}</p>
                </div>
              )}

              <div>
                <div className="reader-actions" style={{ justifyContent: "center" }}>
                  <button
                    type="button"
                    className="secondary"
                    disabled={safeIndex === 0}
                    onClick={() => goToCard(safeIndex - 1)}
                  >
                    Previous card
                  </button>
                  <button
                    type="button"
                    className="primary"
                    onClick={() => setRevealed(v => !v)}
                  >
                    {revealed ? "Hide answer" : "Show answer"}
                  </button>
                  <button
                    type="button"
                    className="secondary"
                    disabled={safeIndex >= filteredCards.length - 1}
                    onClick={() => goToCard(safeIndex + 1)}
                  >
                    Next card
                  </button>
                </div>

                <div className="reader-actions" style={{ justifyContent: "center" }}>
                  <button type="button" className="quiet" onClick={() => setShowHint(v => !v)}>
                    {showHint ? "Hide hint" : "Show hint"}
                  </button>
                  <button type="button" className="quiet" onClick={toggleDifficult}>
                    {currentCard.difficult ? "Unmark difficult" : "Mark as difficult"}
                  </button>
                  {revealed && (
                    <>
                      <button type="button" className="secondary" onClick={() => rateCard("AGAIN")}>
                        Needs review (Again)
                      </button>
                      <button type="button" className="primary" onClick={() => rateCard("GOOD")}>
                        Got it (Good)
                      </button>
                    </>
                  )}
                </div>
              </div>
            </section>
          ) : (
            <div className="panel">
              <h2>No cards match this filter</h2>
              <p className="muted">Reset your chapter or missed-cards filter to continue studying.</p>
              <button type="button" className="secondary" onClick={() => { setChapterFilter("ALL"); setOnlyMissed(false); setCardSearch(""); }}>
                Show all cards
              </button>
            </div>
          )}

          <section className="panel" aria-label="Deck review summary">
            <div className="page-header">
              <div>
                <span className="eyebrow">Review Summary</span>
                <h2>Progress: {reviewedCount} / {deck.cards.length} cards reviewed ({pct}%)</h2>
              </div>
              <div className="chip-row">
                <span className="badge status-completed">Got it: {goodCount}</span>
                <span className="badge status-developing">Needs review: {againCount}</span>
              </div>
            </div>
            <div className="progress-track" aria-hidden="true">
              <div className="progress-fill secure" style={{ width: `${pct}%` }} />
            </div>
            <div className="reader-actions">
              {againCount > 0 && (
                <button
                  type="button"
                  className="secondary"
                  onClick={() => { setOnlyMissed(v => !v); goToCard(0); }}
                >
                  {onlyMissed ? "Show all cards in deck" : `Review missed cards (${againCount})`}
                </button>
              )}
              <button type="button" className="secondary" onClick={restartDeck}>Restart deck</button>
            </div>
          </section>
        </div>

        <aside className="panel" aria-label="Cards in this deck">
          <span className="eyebrow">Deck Index</span>
          <h2>Cards in this set ({filteredCards.length})</h2>
          {filteredCards.map((card, idx) => (
            <div className="saved-item" key={card.id}>
              <button
                type="button"
                className={idx === safeIndex ? "quiet active" : "quiet"}
                style={{ textAlign: "left", fontWeight: idx === safeIndex ? 700 : 500 }}
                onClick={() => goToCard(idx)}
              >
                {idx + 1}. {card.prompt}
              </button>
              <span className="badge status-neutral">{card.chapter}</span>
            </div>
          ))}
        </aside>
      </div>
    </div>
  );
}
