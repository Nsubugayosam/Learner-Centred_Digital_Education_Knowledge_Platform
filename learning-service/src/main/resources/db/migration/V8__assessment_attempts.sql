-- SR-ASM-001/FR-087/088/091: learner-owned attempts against an already-immutable published
-- assessment. No snapshotting needed: publication freezes items, and each question has only one
-- version in this slice, so attempt content is already stable by construction.
-- Attempt-limit policy is not yet product-defined; the safe minimum enforced here is exactly one
-- attempt per learner per assessment (UNIQUE below). Revisit when a formal policy is introduced.
CREATE TABLE assessment_attempts (
    attempt_id UUID PRIMARY KEY,
    assessment_id UUID NOT NULL REFERENCES assessment_assessments(assessment_id),
    learner_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'STARTED'
        CHECK (status IN ('STARTED', 'SUBMITTED', 'GRADED')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMPTZ,
    graded_at TIMESTAMPTZ,
    score INTEGER,
    maximum_score INTEGER NOT NULL CHECK (maximum_score > 0),
    UNIQUE (learner_id, assessment_id),
    CHECK ((status = 'STARTED' AND submitted_at IS NULL AND graded_at IS NULL AND score IS NULL)
        OR (status = 'SUBMITTED' AND submitted_at IS NOT NULL AND submitted_at >= started_at
            AND graded_at IS NULL AND score IS NULL)
        OR (status = 'GRADED' AND submitted_at IS NOT NULL AND graded_at IS NOT NULL
            AND graded_at >= submitted_at
            AND score IS NOT NULL AND score BETWEEN 0 AND maximum_score))
);
CREATE INDEX assessment_attempts_owner_started
    ON assessment_attempts(learner_id, started_at DESC, attempt_id);
-- Latest answer only (autosave overwrites); correctness is populated at grading, never before.
CREATE TABLE assessment_attempt_responses (
    attempt_id UUID NOT NULL REFERENCES assessment_attempts(attempt_id),
    question_id UUID NOT NULL REFERENCES assessment_questions(question_id),
    answer VARCHAR(64) NOT NULL,
    correct BOOLEAN,
    answered_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (attempt_id, question_id)
);
