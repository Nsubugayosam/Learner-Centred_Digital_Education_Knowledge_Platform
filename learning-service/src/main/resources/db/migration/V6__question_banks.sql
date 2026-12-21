-- SR-ASM-001 / FR-082-084 continuation: private author-owned grouping of existing draft questions.
-- Same-schema foreign keys only (no cross-service reference); ownership is author-scoped, not shared.
CREATE TABLE assessment_question_banks (
    bank_id UUID PRIMARY KEY,
    name VARCHAR(200) NOT NULL CHECK (length(trim(name)) > 0),
    description VARCHAR(2000),
    created_by_user_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX question_banks_author_created
    ON assessment_question_banks(created_by_user_id, created_at DESC, bank_id);
CREATE TABLE assessment_question_bank_items (
    bank_id UUID NOT NULL REFERENCES assessment_question_banks(bank_id),
    question_id UUID NOT NULL REFERENCES assessment_questions(question_id),
    added_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (bank_id, question_id)
);
