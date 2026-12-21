-- SR-ORG-004 (docs/platform/07 sections 25-27): school structure for SCHOOL organisations. A class
-- never defines learner existence; enrolment requires an ACTIVE LEARNER membership and educator
-- assignment an ACTIVE EDUCATOR membership in the same organisation. Ending a membership ends the
-- person's enrolments or assignments in that organisation. Academic years and streams are not
-- modelled yet; the documented LearnerEnrolled fields for them are published as null.
CREATE TABLE classes (
    class_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    name VARCHAR(120) NOT NULL CHECK (length(trim(name)) > 0),
    education_level_reference VARCHAR(64),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uq_class_name ON classes (organisation_id, lower(name));

CREATE TABLE enrolments (
    enrolment_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    class_id UUID NOT NULL REFERENCES classes (class_id),
    learner_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX uq_enrolment_live ON enrolments (class_id, learner_id) WHERE status = 'ACTIVE';
CREATE INDEX idx_enrolments_learner ON enrolments (organisation_id, learner_id);

CREATE TABLE educator_assignments (
    assignment_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    class_id UUID NOT NULL REFERENCES classes (class_id),
    educator_user_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX uq_assignment_live ON educator_assignments (class_id, educator_user_id, subject_id)
    WHERE status = 'ACTIVE';
CREATE INDEX idx_assignments_educator ON educator_assignments (organisation_id, educator_user_id);
