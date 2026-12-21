-- FR-139/140/141, docs/platform/07 sections 99-102, 08 section 25 (CHG-054). In-app notifications
-- built from other domains' Kafka facts; this service owns delivery, never the triggering fact
-- (docs/platform/06 rule 13). Every row belongs to exactly one recipient user. Bodies stay short
-- and carry no private learner content (AGENTS.md 46, 90). No key crosses schemas.

-- From LearnerCreated: resolves a learner id in a learning fact to the recipient user.
CREATE TABLE learner_projections (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    learner_id UUID NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE notifications (
    notification_id UUID PRIMARY KEY,
    recipient_user_id UUID NOT NULL,
    notification_type VARCHAR(40) NOT NULL
        CHECK (notification_type IN ('LEARNING_ASSIGNED', 'RESULT_PUBLISHED')),
    title VARCHAR(120) NOT NULL,
    body VARCHAR(300) NOT NULL,
    link VARCHAR(200),
    source_event_id UUID NOT NULL UNIQUE,
    status VARCHAR(8) NOT NULL DEFAULT 'UNREAD' CHECK (status IN ('UNREAD', 'READ')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMPTZ,
    CHECK ((status = 'UNREAD' AND read_at IS NULL) OR (status = 'READ' AND read_at IS NOT NULL))
);
CREATE INDEX notifications_recipient ON notifications (recipient_user_id, created_at DESC);

-- A user's opt-outs per type for the in-app channel; no row means the type is on.
CREATE TABLE notification_preferences (
    user_id UUID NOT NULL,
    notification_type VARCHAR(40) NOT NULL
        CHECK (notification_type IN ('LEARNING_ASSIGNED', 'RESULT_PUBLISHED')),
    enabled BOOLEAN NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, notification_type)
);
