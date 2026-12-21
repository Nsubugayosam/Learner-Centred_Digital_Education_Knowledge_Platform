-- SR-ORG-001/002/003; docs/platform/07 sections 21-24. A membership references a learner or a user
-- by logical id and never owns the learner profile (AGENTS.md sections 8-11, 27). Foreign keys stay
-- inside organisation_schema.
CREATE TABLE organisations (
    organisation_id UUID PRIMARY KEY,
    organisation_type VARCHAR(32) NOT NULL
        CHECK (organisation_type IN ('SCHOOL', 'COACHING_CENTRE', 'ACADEMY', 'EDUCATIONAL_PROGRAMME')),
    name VARCHAR(200) NOT NULL CHECK (length(trim(name)) > 0),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    country VARCHAR(64),
    created_by_user_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- States follow the documented lifecycle; only INVITED, ACTIVE and ENDED are produced today
-- (SUSPENDED / COMPLETED / PENDING are reserved for later workflows). An invitation is never a
-- membership until the invited person accepts it.
CREATE TABLE memberships (
    membership_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    user_id UUID NOT NULL,
    learner_id UUID,
    membership_role VARCHAR(16) NOT NULL
        CHECK (membership_role IN ('LEARNER', 'EDUCATOR', 'ORG_ADMIN')),
    status VARCHAR(16) NOT NULL
        CHECK (status IN ('INVITED', 'PENDING', 'ACTIVE', 'SUSPENDED', 'COMPLETED', 'ENDED')),
    ended_reason VARCHAR(16) CHECK (ended_reason IN ('DECLINED', 'MEMBER_LEFT', 'REMOVED')),
    invited_by_user_id UUID,
    start_date DATE,
    end_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_learner_membership CHECK (
        (membership_role = 'LEARNER' AND learner_id IS NOT NULL)
        OR (membership_role <> 'LEARNER' AND learner_id IS NULL)),
    CONSTRAINT chk_membership_ended CHECK (
        (status = 'ENDED' AND ended_reason IS NOT NULL) OR (status <> 'ENDED' AND ended_reason IS NULL))
);
-- One live membership per person, role and organisation.
CREATE UNIQUE INDEX uq_membership_live ON memberships (organisation_id, user_id, membership_role)
    WHERE status IN ('INVITED', 'PENDING', 'ACTIVE', 'SUSPENDED');
CREATE INDEX idx_memberships_user ON memberships (user_id, created_at DESC);
CREATE INDEX idx_memberships_org ON memberships (organisation_id, created_at DESC);
