-- SR-LNG-002/003, FR-074: personal activity/session state; only same-schema foreign keys.
CREATE TABLE learning_activities (
    learning_activity_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    activity_type VARCHAR(32) NOT NULL CHECK (activity_type IN ('READING', 'GUIDED_LEARNING')),
    concept_id UUID,
    resource_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'ACTIVE', 'COMPLETED')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK ((status = 'PLANNED' AND started_at IS NULL AND completed_at IS NULL)
        OR (status = 'ACTIVE' AND started_at IS NOT NULL AND completed_at IS NULL)
        OR (status = 'COMPLETED' AND started_at IS NOT NULL AND completed_at IS NOT NULL
            AND completed_at >= started_at))
);
CREATE INDEX learning_activities_owner_created ON learning_activities
    (learner_id, created_at DESC, learning_activity_id DESC);

CREATE TABLE learning_sessions (
    learning_session_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    learning_activity_id UUID NOT NULL UNIQUE REFERENCES learning_activities(learning_activity_id),
    started_at TIMESTAMPTZ NOT NULL,
    ended_at TIMESTAMPTZ,
    status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE', 'COMPLETED')),
    CHECK ((status = 'ACTIVE' AND ended_at IS NULL)
        OR (status = 'COMPLETED' AND ended_at IS NOT NULL AND ended_at >= started_at))
);
