-- SR-ASM-001 / FR-082-084: private Assessment-owned assessment_questions and exact version identities.
CREATE TABLE assessment_questions (
    question_id UUID PRIMARY KEY,
    question_type VARCHAR(24) NOT NULL CHECK (question_type = 'NUMERIC'),
    concept_id UUID NOT NULL,
    learning_outcome_id UUID,
    created_by_user_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' CHECK (status = 'DRAFT'),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX questions_author_created ON assessment_questions(created_by_user_id, created_at DESC, question_id);
CREATE TABLE assessment_question_versions (
    question_version_id UUID PRIMARY KEY,
    question_id UUID NOT NULL REFERENCES assessment_questions(question_id),
    version_number INTEGER NOT NULL CHECK (version_number > 0),
    prompt VARCHAR(4000) NOT NULL CHECK (length(trim(prompt)) > 0),
    expected_answer NUMERIC(20,8) NOT NULL,
    explanation VARCHAR(4000) NOT NULL CHECK (length(trim(explanation)) > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (question_id, version_number)
);
