-- docs/platform/07 section 102, CHG-060: one outcome per emailed request. It deliberately has no
-- address, name or code column, so delivery history can never leak any of them.
CREATE TABLE delivery_attempts (
    delivery_attempt_id UUID PRIMARY KEY,
    source_event_id UUID NOT NULL UNIQUE,
    notification_type VARCHAR(40) NOT NULL,
    channel VARCHAR(8) NOT NULL CHECK (channel IN ('EMAIL')),
    status VARCHAR(8) NOT NULL CHECK (status IN ('SENT', 'FAILED', 'SKIPPED')),
    attempted_at TIMESTAMPTZ NOT NULL,
    error_reference VARCHAR(80)
);
