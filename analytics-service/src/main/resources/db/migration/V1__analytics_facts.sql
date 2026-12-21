-- FR-142 to FR-145, docs/platform/07 section 103, 10 sections 116-117 (CHG-058). Everything here is
-- derived from other domains' Kafka facts and can be rebuilt by replay (event design 59). It is never
-- an operational source of truth, holds no names or answers, and no key crosses schemas.

-- From LearnerCreated: lets a user read only their own summary.
CREATE TABLE learner_projections (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    learner_id UUID NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL
);

-- One row per learning fact. reference_id is the assessment or resource where one applies.
CREATE TABLE activity_facts (
    source_event_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    activity VARCHAR(24) NOT NULL
        CHECK (activity IN ('PRACTICE', 'REVISION', 'ACTIVITY', 'ASSESSMENT', 'RESOURCE_OPENED')),
    reference_id UUID,
    score INTEGER,
    maximum_score INTEGER,
    occurred_at TIMESTAMPTZ NOT NULL,
    CHECK ((score IS NULL AND maximum_score IS NULL)
        OR (score IS NOT NULL AND maximum_score IS NOT NULL AND score BETWEEN 0 AND maximum_score))
);
CREATE INDEX activity_facts_learner ON activity_facts (learner_id, occurred_at DESC);
CREATE INDEX activity_facts_reference ON activity_facts (activity, reference_id);

-- From MembershipCreated / MembershipEnded: who counts as an organisation's learners and admins.
-- ended is final, so a redelivered or late Created can never reopen a membership.
CREATE TABLE organisation_memberships (
    membership_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL,
    membership_role VARCHAR(16) NOT NULL,
    user_id UUID,
    learner_id UUID,
    ended BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX organisation_memberships_organisation ON organisation_memberships
    (organisation_id, membership_role) WHERE NOT ended;
