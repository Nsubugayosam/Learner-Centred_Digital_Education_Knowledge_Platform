-- Roadmap 79, FR-022/FR-025, docs/platform/06 section 26 and 07 sections 31-32: programmes and
-- cohorts for organisations that work through programmes rather than school classes (a holiday
-- mathematics programme, an examination group), so no organisation is forced into a school
-- structure. Any organisation type may run them. Placement still requires an accepted membership,
-- and ending that membership ends the cohort places that depend on it. All keys stay in
-- organisation_schema; subject_id is a logical Curriculum reference.
CREATE TABLE programmes (
    programme_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    name VARCHAR(120) NOT NULL CHECK (length(trim(name)) > 0),
    description VARCHAR(1000),
    start_date DATE,
    end_date DATE,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (start_date IS NULL OR end_date IS NULL OR end_date > start_date)
);
CREATE UNIQUE INDEX uq_programme_name ON programmes (organisation_id, lower(name));

CREATE TABLE cohorts (
    cohort_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    programme_id UUID NOT NULL REFERENCES programmes (programme_id),
    name VARCHAR(120) NOT NULL CHECK (length(trim(name)) > 0),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uq_cohort_name ON cohorts (programme_id, lower(name));

CREATE TABLE cohort_enrolments (
    enrolment_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    cohort_id UUID NOT NULL REFERENCES cohorts (cohort_id),
    learner_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX uq_cohort_enrolment_live ON cohort_enrolments (cohort_id, learner_id)
    WHERE status = 'ACTIVE';
CREATE INDEX idx_cohort_enrolments_learner ON cohort_enrolments (organisation_id, learner_id);

CREATE TABLE cohort_assignments (
    assignment_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    cohort_id UUID NOT NULL REFERENCES cohorts (cohort_id),
    educator_user_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX uq_cohort_assignment_live ON cohort_assignments
    (cohort_id, educator_user_id, subject_id) WHERE status = 'ACTIVE';
CREATE INDEX idx_cohort_assignments_educator ON cohort_assignments (organisation_id, educator_user_id);
