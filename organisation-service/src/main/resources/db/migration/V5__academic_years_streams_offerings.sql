-- SR-ORG-004 / FR-018, FR-020, FR-021 (docs/platform/07 sections 26-29): academic years, streams
-- and subject offerings for SCHOOL organisations. All foreign keys stay inside organisation_schema;
-- subject_id is a logical reference to the Curriculum module and never a database key into it.
-- None of these define learner existence, and none publish events (no consumer needs them); only
-- LearnerEnrolled starts carrying its documented academicYearId and streamId.
CREATE TABLE academic_years (
    academic_year_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    name VARCHAR(60) NOT NULL CHECK (length(trim(name)) > 0),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (end_date > start_date)
);
CREATE UNIQUE INDEX uq_academic_year_name ON academic_years (organisation_id, lower(name));

-- A class may belong to an academic year; the same class name may then recur in each year.
ALTER TABLE classes ADD COLUMN academic_year_id UUID REFERENCES academic_years (academic_year_id);
DROP INDEX uq_class_name;
CREATE UNIQUE INDEX uq_class_name ON classes (organisation_id,
    COALESCE(academic_year_id, '00000000-0000-0000-0000-000000000000'::uuid), lower(name));

CREATE TABLE streams (
    stream_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    class_id UUID NOT NULL REFERENCES classes (class_id),
    name VARCHAR(60) NOT NULL CHECK (length(trim(name)) > 0),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uq_stream_name ON streams (class_id, lower(name));

-- The fact that the school offers a curriculum subject, for every year or for one year.
CREATE TABLE subject_offerings (
    subject_offering_id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations (organisation_id),
    subject_id UUID NOT NULL,
    academic_year_id UUID REFERENCES academic_years (academic_year_id),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'WITHDRAWN')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uq_subject_offering_live ON subject_offerings (organisation_id, subject_id,
    COALESCE(academic_year_id, '00000000-0000-0000-0000-000000000000'::uuid))
    WHERE status = 'ACTIVE';

ALTER TABLE enrolments
    ADD COLUMN academic_year_id UUID REFERENCES academic_years (academic_year_id),
    ADD COLUMN stream_id UUID REFERENCES streams (stream_id);
ALTER TABLE educator_assignments
    ADD COLUMN academic_year_id UUID REFERENCES academic_years (academic_year_id);
