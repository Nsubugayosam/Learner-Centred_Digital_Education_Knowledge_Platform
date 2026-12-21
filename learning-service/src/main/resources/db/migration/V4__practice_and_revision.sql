-- SR-LNG-006/007/008/009/011: Learning-owned practice evidence, never official grades/mastery.
CREATE TABLE practice_sets (
    practice_set_id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    concept_id UUID NOT NULL,
    version INTEGER NOT NULL CHECK (version > 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);
CREATE TABLE practice_items (
    practice_item_id UUID PRIMARY KEY,
    practice_set_id UUID NOT NULL REFERENCES practice_sets(practice_set_id),
    position INTEGER NOT NULL CHECK (position > 0),
    prompt VARCHAR(2000) NOT NULL,
    hint VARCHAR(2000) NOT NULL,
    expected_answer NUMERIC(20,8) NOT NULL,
    explanation VARCHAR(4000) NOT NULL,
    UNIQUE (practice_set_id, position)
);
CREATE TABLE practice_attempts (
    practice_attempt_id UUID PRIMARY KEY,
    practice_set_id UUID NOT NULL REFERENCES practice_sets(practice_set_id),
    learner_id UUID NOT NULL,
    attempt_number INTEGER NOT NULL CHECK (attempt_number > 0),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,
    score INTEGER,
    maximum_score INTEGER NOT NULL CHECK (maximum_score > 0),
    UNIQUE (learner_id, practice_set_id, attempt_number),
    CHECK ((status = 'ACTIVE' AND completed_at IS NULL AND score IS NULL)
        OR (status = 'COMPLETED' AND completed_at IS NOT NULL AND completed_at >= started_at
            AND score IS NOT NULL AND score BETWEEN 0 AND maximum_score))
);
CREATE INDEX practice_attempts_owner_started ON practice_attempts
    (learner_id, started_at DESC, practice_attempt_id DESC);
CREATE TABLE practice_responses (
    sequence BIGSERIAL PRIMARY KEY,
    practice_response_id UUID NOT NULL UNIQUE,
    practice_attempt_id UUID NOT NULL REFERENCES practice_attempts(practice_attempt_id),
    practice_item_id UUID NOT NULL REFERENCES practice_items(practice_item_id),
    answer VARCHAR(64) NOT NULL,
    correct BOOLEAN NOT NULL,
    feedback VARCHAR(4200) NOT NULL,
    responded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX practice_responses_attempt_item ON practice_responses
    (practice_attempt_id, practice_item_id, sequence DESC);
CREATE TABLE revision_activities (
    revision_activity_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    concept_id UUID NOT NULL,
    scheduled_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED', 'COMPLETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,
    CHECK ((status = 'SCHEDULED' AND completed_at IS NULL)
        OR (status = 'COMPLETED' AND completed_at IS NOT NULL AND completed_at >= created_at))
);
CREATE INDEX revision_owner_schedule ON revision_activities
    (learner_id, scheduled_at, revision_activity_id);
