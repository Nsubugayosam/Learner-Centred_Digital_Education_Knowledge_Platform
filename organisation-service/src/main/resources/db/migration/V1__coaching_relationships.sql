-- SR-ORG-005/006/007: owns only organisation_schema. External ids (learner, tutor user, subject)
-- are logical ids with no cross-schema FK (AGENTS.md §27).
CREATE TABLE learner_projections (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    learner_id UUID NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL
);

-- A coaching relationship is scoped (never unrestricted: architecture doc §30) and is not
-- effective until the learner accepts it (security doc §49): PENDING -> ACTIVE -> ENDED, or
-- PENDING -> DECLINED. end_date, when set, expires access (security doc §50).
CREATE TABLE coaching_relationships (
    relationship_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    tutor_user_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACTIVE', 'DECLINED', 'ENDED')),
    start_date DATE,
    end_date DATE,
    ended_reason VARCHAR(24)
        CHECK (ended_reason IN ('LEARNER_ENDED', 'TUTOR_ENDED', 'EXPIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_coaching_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT chk_coaching_ended CHECK (
        (status = 'ENDED' AND ended_reason IS NOT NULL AND ended_at IS NOT NULL)
        OR (status <> 'ENDED' AND ended_reason IS NULL)
    )
);
-- At most one live (pending or active) relationship per learner, tutor and subject.
CREATE UNIQUE INDEX uq_coaching_live ON coaching_relationships (learner_id, tutor_user_id, subject_id)
    WHERE status IN ('PENDING', 'ACTIVE');
CREATE INDEX idx_coaching_learner ON coaching_relationships (learner_id, created_at DESC);
CREATE INDEX idx_coaching_tutor ON coaching_relationships (tutor_user_id, created_at DESC);
