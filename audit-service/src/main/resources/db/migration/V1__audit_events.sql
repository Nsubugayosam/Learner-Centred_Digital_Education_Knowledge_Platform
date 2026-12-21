-- FR-156/157, docs/platform/07 sections 104-105, 14 sections 83-97 (CHG-055). Durable accountability
-- records, selected from other domains' Kafka facts. Audit is not logging (AGENTS.md 89) and not
-- every event is audited. Metadata keeps a few named fields only, never names, emails or addresses
-- (AGENTS.md 46, 90). No key crosses schemas.
CREATE TABLE audit_events (
    audit_event_id UUID PRIMARY KEY,
    source_event_id UUID NOT NULL UNIQUE,
    event_type VARCHAR(64) NOT NULL,
    category VARCHAR(24) NOT NULL CHECK (category IN
        ('SECURITY', 'IDENTITY', 'ORGANISATION', 'CONTENT', 'ASSESSMENT', 'ACCESS_CONTROL')),
    actor_type VARCHAR(16) NOT NULL CHECK (actor_type IN ('USER', 'SYSTEM', 'SERVICE')),
    actor_user_id UUID,
    target_type VARCHAR(40) NOT NULL,
    target_id VARCHAR(64) NOT NULL,
    organisation_id UUID,
    correlation_id VARCHAR(128),
    producer VARCHAR(64) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb
);
CREATE INDEX audit_events_occurred ON audit_events (occurred_at DESC, audit_event_id);
CREATE INDEX audit_events_category ON audit_events (category, occurred_at DESC);
CREATE INDEX audit_events_target ON audit_events (target_type, target_id, occurred_at DESC);
CREATE INDEX audit_events_organisation ON audit_events (organisation_id, occurred_at DESC)
    WHERE organisation_id IS NOT NULL;

-- Section 92: append-oriented. Even this service's own role cannot rewrite history through ordinary
-- statements; a retention procedure must be a deliberate, separately reviewed administrative step.
CREATE FUNCTION audit_events_are_append_only() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'audit records are append-only';
END;
$$;
CREATE TRIGGER audit_events_no_rewrite BEFORE UPDATE OR DELETE ON audit_events
    FOR EACH ROW EXECUTE FUNCTION audit_events_are_append_only();
CREATE TRIGGER audit_events_no_truncate BEFORE TRUNCATE ON audit_events
    FOR EACH STATEMENT EXECUTE FUNCTION audit_events_are_append_only();
