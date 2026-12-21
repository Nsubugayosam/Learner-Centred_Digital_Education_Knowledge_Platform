-- CHG-050 decision 3 / CHG-051 (docs/platform/11 sections 54-55): an author may turn an AI practice
-- draft into a question bank item only by authoring it themselves, answer key and explanation
-- included. The origin is recorded for review and audit; it never changes how a question is marked,
-- and an AI_ASSISTED question still starts as DRAFT and reaches learners only through publishing.
ALTER TABLE assessment_questions ADD COLUMN origin VARCHAR(16) NOT NULL DEFAULT 'AUTHORED'
    CHECK (origin IN ('AUTHORED', 'AI_ASSISTED'));
