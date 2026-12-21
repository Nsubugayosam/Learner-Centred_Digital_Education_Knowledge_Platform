-- SR-ORG-004 / roadmap section 81 ("View Scoped Progress"): local projections from Organisation's
-- LearnerEnrolled, EducatorAssigned and MembershipEnded facts, so a teacher sees a learner's
-- progress only for the subjects they teach to a class that learner is enrolled in. Built only
-- from Kafka facts; no call to organisation-service and no other schema read (AGENTS.md 26-29).
-- Organisation keys all of an organisation's facts by its id, so they arrive in order.
CREATE TABLE class_enrolments (
    enrolment_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL,
    class_id UUID NOT NULL,
    learner_id UUID NOT NULL,
    status VARCHAR(8) NOT NULL CHECK (status IN ('ACTIVE', 'ENDED')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX class_enrolments_class ON class_enrolments (class_id, learner_id) WHERE status = 'ACTIVE';
CREATE INDEX class_enrolments_member ON class_enrolments (organisation_id, learner_id);

CREATE TABLE teaching_assignments (
    assignment_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL,
    class_id UUID NOT NULL,
    educator_user_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(8) NOT NULL CHECK (status IN ('ACTIVE', 'ENDED')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX teaching_assignments_educator ON teaching_assignments (educator_user_id, class_id)
    WHERE status = 'ACTIVE';
CREATE INDEX teaching_assignments_member ON teaching_assignments (organisation_id, educator_user_id);
