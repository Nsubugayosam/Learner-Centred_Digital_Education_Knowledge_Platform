-- From LearnerCreated: resolves the signed-in user to their learner without another service.
CREATE TABLE learner_projections (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    learner_id UUID NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL
);

-- SR-INT-006: laboratory state and publication intent commit together in laboratory_schema.
CREATE TABLE outbox_events (
    id BIGSERIAL PRIMARY KEY,
    event_id UUID NOT NULL UNIQUE,
    topic VARCHAR(255) NOT NULL,
    partition_key VARCHAR(128) NOT NULL,
    event_type VARCHAR(128) NOT NULL,
    envelope JSONB NOT NULL,
    traceparent VARCHAR(128),
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    retry_count INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ,
    CONSTRAINT chk_outbox_status CHECK (status IN ('PENDING', 'PUBLISHED')),
    CONSTRAINT chk_outbox_retry CHECK (retry_count >= 0),
    CONSTRAINT chk_outbox_publication CHECK (
        (status = 'PENDING' AND published_at IS NULL)
        OR (status = 'PUBLISHED' AND published_at IS NOT NULL)
    )
);
CREATE INDEX idx_outbox_pending ON outbox_events(next_attempt_at, id)
    WHERE status = 'PENDING';
CREATE INDEX idx_outbox_pending_key ON outbox_events(topic, partition_key, id)
    WHERE status = 'PENDING';
