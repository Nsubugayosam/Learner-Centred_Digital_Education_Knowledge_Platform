-- SR-LNG-004/005 (roadmap 81-83; event design section "Learning Service may maintain"): an educator
-- or coach assigns learning, checked against local projections built only from Organisation's and
-- Knowledge's Kafka facts. No call to either service and no other schema read (AGENTS.md 26-29).

-- From CoachRelationshipCreated / CoachRelationshipEnded. ENDED is final: a late or duplicate
-- Created can never resurrect revoked scope.
CREATE TABLE coach_relationship_projection (
    relationship_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    coach_user_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(8) NOT NULL CHECK (status IN ('ACTIVE', 'ENDED')),
    end_date DATE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- From LearnerEnrolled / EducatorAssigned / MembershipEnded (keyed by organisation, so in order).
CREATE TABLE class_enrolment_projection (
    enrolment_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL,
    class_id UUID NOT NULL,
    learner_id UUID NOT NULL,
    status VARCHAR(8) NOT NULL CHECK (status IN ('ACTIVE', 'ENDED')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX class_enrolment_projection_class ON class_enrolment_projection (class_id, learner_id)
    WHERE status = 'ACTIVE';
CREATE INDEX class_enrolment_projection_member ON class_enrolment_projection (organisation_id, learner_id);

CREATE TABLE teacher_assignment_projection (
    assignment_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL,
    class_id UUID NOT NULL,
    educator_user_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(8) NOT NULL CHECK (status IN ('ACTIVE', 'ENDED')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX teacher_assignment_projection_educator ON teacher_assignment_projection
    (educator_user_id, organisation_id) WHERE status = 'ACTIVE';
CREATE INDEX teacher_assignment_projection_member ON teacher_assignment_projection
    (organisation_id, educator_user_id);

-- From ConceptPublished: a concept absent here is outside every educator's scope (unknown = denied).
CREATE TABLE concept_subject_projection (
    concept_id UUID PRIMARY KEY,
    subject_id UUID NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Assignment context on the learner's own activity. An independent activity has none of these
-- (SR-LNG-003 unchanged); an assigned one names exactly one context, its assigner and a concept.
ALTER TABLE learning_activities
    ADD COLUMN organisation_id UUID,
    ADD COLUMN coach_relationship_id UUID,
    ADD COLUMN assigned_by_user_id UUID;
ALTER TABLE learning_activities DROP CONSTRAINT learning_activities_activity_type_check;
ALTER TABLE learning_activities ADD CONSTRAINT learning_activities_activity_type_check
    CHECK (activity_type IN ('READING', 'GUIDED_LEARNING', 'PRACTICE'));
ALTER TABLE learning_activities ADD CONSTRAINT learning_activities_assignment_context_check
    CHECK ((assigned_by_user_id IS NULL AND organisation_id IS NULL
            AND coach_relationship_id IS NULL AND activity_type <> 'PRACTICE')
        OR (assigned_by_user_id IS NOT NULL AND concept_id IS NOT NULL
            AND (organisation_id IS NULL) <> (coach_relationship_id IS NULL)));
CREATE INDEX learning_activities_assigner ON learning_activities
    (assigned_by_user_id, created_at DESC) WHERE assigned_by_user_id IS NOT NULL;
