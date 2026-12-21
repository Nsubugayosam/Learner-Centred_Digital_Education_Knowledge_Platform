-- SR-ORG-006/007 (roadmap section 83): local security projections so a tutor's view of progress is
-- limited to an authorised relationship's subject, without calling organisation-service or reading
-- another schema (AGENTS.md section 26-29). Both are derived solely from Kafka facts.

-- From CoachRelationshipCreated / CoachRelationshipEnded. ENDED is final: a late or duplicate
-- Created can never resurrect revoked access.
CREATE TABLE coaching_access (
    relationship_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    tutor_user_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(8) NOT NULL CHECK (status IN ('ACTIVE', 'ENDED')),
    end_date DATE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX coaching_access_tutor_learner ON coaching_access (tutor_user_id, learner_id)
    WHERE status = 'ACTIVE';

-- From ConceptPublished (payload carries the concept's subject). A concept absent from this table
-- is outside every tutor's scope: unknown means denied, never allowed.
CREATE TABLE concept_subjects (
    concept_id UUID PRIMARY KEY,
    subject_id UUID NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
