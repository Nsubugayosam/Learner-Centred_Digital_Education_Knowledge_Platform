-- ADR 0007 (amends ADR 0003), CHG-053, roadmap 81 ("Create Assessment"): an assessment is OPEN, as
-- before, or ORGANISATION_SCOPED to one organisation, where only learners actively placed in a class
-- or cohort that its author teaches there may see or attempt it. Scope comes from Learning's own
-- projections of Organisation's facts; no other schema is read and no key crosses schemas.
ALTER TABLE assessment_assessments
    ADD COLUMN access_policy VARCHAR(24) NOT NULL DEFAULT 'OPEN'
        CHECK (access_policy IN ('OPEN', 'ORGANISATION_SCOPED')),
    ADD COLUMN organisation_id UUID;
ALTER TABLE assessment_assessments ADD CONSTRAINT assessment_assessments_scope_check
    CHECK ((access_policy = 'OPEN' AND organisation_id IS NULL)
        OR (access_policy = 'ORGANISATION_SCOPED' AND organisation_id IS NOT NULL));
