-- SR-PRG-004: deterministic, explainable, versioned concept-level progress (roadmap §61).
-- Derived from learning_evidence; never replaces or rewrites it (SR-PRG-003). One row per
-- (learner, concept) pair, recomputed in the same transaction as the triggering evidence insert —
-- never a separately-scheduled job, so it can never observe a half-committed evidence set.
-- model_version lets a future rule change be distinguished from today's classification without
-- silently reinterpreting historical rows (roadmap §61's "versioned" requirement).
CREATE TABLE concept_progress (
    learner_id UUID NOT NULL,
    concept_id UUID NOT NULL,
    model_version INTEGER NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('NEEDS_REVIEW', 'DEVELOPING', 'SECURE')),
    evidence_count INTEGER NOT NULL CHECK (evidence_count > 0),
    correct_total INTEGER NOT NULL CHECK (correct_total >= 0),
    possible_total INTEGER NOT NULL CHECK (possible_total > 0 AND correct_total <= possible_total),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (learner_id, concept_id)
);
CREATE INDEX concept_progress_learner_updated
    ON concept_progress(learner_id, updated_at DESC, concept_id);
