-- CHG-071 (LAB-SR-005, LAB-SR-008, LAB-SR-042, LAB-SR-043, LAB-SR-044, RISK-028):
-- Links the three draft Chemistry experiment versions to the curated Chemistry Foundations
-- concepts (status stays DRAFT: no migration ever publishes an experiment, AGENTS.md 23),
-- and adds optional analysis (calculations / data interpretation) and reflection fields to
-- the attempt's practical notebook.
UPDATE experiment_versions
SET concept_ids = ARRAY['30000000-0000-0000-0000-000000000102'::uuid]
WHERE version_id = '60000000-0000-0000-0000-000000000101' AND concept_ids = '{}';

UPDATE experiment_versions
SET concept_ids = ARRAY['30000000-0000-0000-0000-000000000103'::uuid]
WHERE version_id = '60000000-0000-0000-0000-000000000102' AND concept_ids = '{}';

UPDATE experiment_versions
SET concept_ids = ARRAY['30000000-0000-0000-0000-000000000104'::uuid]
WHERE version_id = '60000000-0000-0000-0000-000000000103' AND concept_ids = '{}';

ALTER TABLE experiment_attempts
    ADD COLUMN analysis VARCHAR(2000),
    ADD COLUMN reflection VARCHAR(2000);
