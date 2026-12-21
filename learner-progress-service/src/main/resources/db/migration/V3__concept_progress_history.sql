-- SR-PRG-009: preserve historical changes in learner progress. A row is written only when
-- recompute() produces a status actually different from the prior one (including the first-ever
-- classification) -- never on every recompute -- so this stays a log of real transitions, not a
-- noisy duplicate of concept_progress's own update timestamps.
CREATE TABLE concept_progress_history (
    history_id BIGSERIAL PRIMARY KEY,
    learner_id UUID NOT NULL,
    concept_id UUID NOT NULL,
    model_version INTEGER NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('NEEDS_REVIEW', 'DEVELOPING', 'SECURE')),
    evidence_count INTEGER NOT NULL CHECK (evidence_count > 0),
    correct_total INTEGER NOT NULL CHECK (correct_total >= 0),
    possible_total INTEGER NOT NULL CHECK (possible_total > 0 AND correct_total <= possible_total),
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX concept_progress_history_learner_concept
    ON concept_progress_history(learner_id, concept_id, changed_at DESC);
