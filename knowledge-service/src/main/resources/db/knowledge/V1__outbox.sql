-- Shared outbox for the whole knowledge-service deployment (both Curriculum and Library modules
-- write into this one table) -- same transactional-outbox convention as every other service
-- (see learning-service's V2__activity_outbox.sql). Deliberately its own "knowledge" migration
-- module/history (flyway_knowledge_history), not curriculum's or library's: this is new,
-- post-consolidation, service-wide infrastructure, not a historical artifact of either
-- pre-consolidation service. KnowledgeMigrationIntegrationTest rehearses the real CHG-019
-- cutover against a historically-accurate legacy curriculum_schema/library_schema snapshot;
-- putting a brand-new table under curriculum's or library's own module path would make that
-- rehearsal see a table the real pre-consolidation services never had, and fail the cutover
-- script's own "no unexpected source objects" safety check.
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
