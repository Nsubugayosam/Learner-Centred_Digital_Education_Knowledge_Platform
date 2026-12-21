-- LAB-SR-051/052 (CHG-063). Laboratory evidence arrives without a score, so it is recorded but never
-- classified: completing an experiment cannot change a concept's status (AGENTS.md 14, 16). A scoring
-- rule for practical work is an educational decision for a qualified reviewer, and would need a new
-- ConceptProgressModel version.
ALTER TABLE learning_evidence DROP CONSTRAINT learning_evidence_evidence_type_check;
ALTER TABLE learning_evidence ADD CONSTRAINT learning_evidence_evidence_type_check
    CHECK (evidence_type IN ('PRACTICE_COMPLETED', 'ASSESSMENT_MARKED', 'REVISION_COMPLETED',
                             'EXPERIMENT_EVIDENCE'));
ALTER TABLE learning_evidence ADD CONSTRAINT experiment_evidence_has_no_score
    CHECK (evidence_type <> 'EXPERIMENT_EVIDENCE' OR (score IS NULL AND maximum_score IS NULL));
