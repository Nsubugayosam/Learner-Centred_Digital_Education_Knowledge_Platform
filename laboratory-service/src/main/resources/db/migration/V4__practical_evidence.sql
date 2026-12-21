-- docs/virtual-laboratory/06 sections 54-56 (CHG-063). One row per completed learner attempt, keeping
-- provenance. It holds no score, reading or learner text: practical evidence is not mastery, and the
-- concepts it relates to stay on the immutable version it points at.
CREATE TABLE practical_evidence (
    evidence_id UUID PRIMARY KEY,
    attempt_id UUID NOT NULL UNIQUE REFERENCES experiment_attempts (attempt_id),
    learner_id UUID NOT NULL,
    experiment_id UUID NOT NULL REFERENCES experiments (experiment_id),
    version_id UUID NOT NULL REFERENCES experiment_versions (version_id),
    model_key VARCHAR(100) NOT NULL,
    model_version INTEGER NOT NULL,
    measurements_recorded INTEGER NOT NULL CHECK (measurements_recorded >= 0),
    observations_recorded INTEGER NOT NULL CHECK (observations_recorded >= 0),
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX practical_evidence_learner_idx ON practical_evidence (learner_id, occurred_at DESC);
