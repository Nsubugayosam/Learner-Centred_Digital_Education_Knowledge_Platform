-- LAB-SR series; AGENTS.md 22-23; docs/virtual-laboratory/05 section 40 (CHG-061). A published
-- version is immutable and every attempt records the exact experiment and model version it used.
CREATE TABLE experiments (
    experiment_id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    subject VARCHAR(40) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE experiment_versions (
    version_id UUID PRIMARY KEY,
    experiment_id UUID NOT NULL REFERENCES experiments (experiment_id),
    version_number INTEGER NOT NULL CHECK (version_number > 0),
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'REVIEW',
        'SCIENTIFICALLY_VALIDATED', 'EDUCATIONALLY_VALIDATED', 'APPROVED', 'PUBLISHED',
        'SUPERSEDED', 'ARCHIVED')),
    model_key VARCHAR(80) NOT NULL,
    model_version INTEGER NOT NULL CHECK (model_version > 0),
    objective VARCHAR(1000) NOT NULL,
    safety_note VARCHAR(1000) NOT NULL,
    procedure JSONB NOT NULL,
    parameters JSONB NOT NULL,
    concept_ids UUID[] NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ,
    UNIQUE (experiment_id, version_number)
);
CREATE UNIQUE INDEX uq_one_published_version ON experiment_versions (experiment_id)
    WHERE status = 'PUBLISHED';

-- Who moved a version, from where to where, and why. Append-only by use.
CREATE TABLE governance_decisions (
    decision_id UUID PRIMARY KEY,
    version_id UUID NOT NULL REFERENCES experiment_versions (version_id),
    from_status VARCHAR(32) NOT NULL,
    to_status VARCHAR(32) NOT NULL,
    decided_by_user_id UUID NOT NULL,
    notes VARCHAR(2000) NOT NULL CHECK (length(trim(notes)) > 0),
    decided_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX governance_decisions_version ON governance_decisions (version_id, decided_at);

-- REVIEW attempts let reviewers run an unpublished version; they never produce events or evidence.
CREATE TABLE experiment_attempts (
    attempt_id UUID PRIMARY KEY,
    version_id UUID NOT NULL REFERENCES experiment_versions (version_id),
    model_key VARCHAR(80) NOT NULL,
    model_version INTEGER NOT NULL,
    user_id UUID NOT NULL,
    learner_id UUID,
    mode VARCHAR(8) NOT NULL CHECK (mode IN ('LEARNER', 'REVIEW')),
    status VARCHAR(12) NOT NULL DEFAULT 'STARTED' CHECK (status IN ('STARTED', 'COMPLETED')),
    state JSONB NOT NULL,
    conclusion VARCHAR(2000),
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,
    CHECK ((mode = 'LEARNER' AND learner_id IS NOT NULL) OR mode = 'REVIEW'),
    CHECK ((status = 'STARTED' AND completed_at IS NULL AND conclusion IS NULL)
        OR (status = 'COMPLETED' AND completed_at IS NOT NULL AND conclusion IS NOT NULL))
);
CREATE INDEX experiment_attempts_user ON experiment_attempts (user_id, started_at DESC);

-- Every accepted action in order, so an attempt can be replayed through its model version.
CREATE TABLE attempt_actions (
    attempt_id UUID NOT NULL REFERENCES experiment_attempts (attempt_id),
    sequence INTEGER NOT NULL,
    action_type VARCHAR(40) NOT NULL,
    parameters JSONB NOT NULL,
    applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (attempt_id, sequence)
);

-- The learner's reading, beside what the instrument showed at that moment.
CREATE TABLE measurements (
    measurement_id UUID PRIMARY KEY,
    attempt_id UUID NOT NULL REFERENCES experiment_attempts (attempt_id),
    quantity VARCHAR(40) NOT NULL,
    recorded_value NUMERIC(12, 4) NOT NULL,
    unit VARCHAR(12) NOT NULL,
    instrument_value NUMERIC(12, 4),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX measurements_attempt ON measurements (attempt_id, recorded_at);

CREATE TABLE observations (
    observation_id UUID PRIMARY KEY,
    attempt_id UUID NOT NULL REFERENCES experiment_attempts (attempt_id),
    observation_text VARCHAR(1000) NOT NULL CHECK (length(trim(observation_text)) > 0),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX observations_attempt ON observations (attempt_id, recorded_at);
