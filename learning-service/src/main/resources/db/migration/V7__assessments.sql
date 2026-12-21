-- SR-ASM-001 / FR-082-084 continuation: author-owned assembly and one-way publication of questions
-- already owned by that author. Same-schema foreign keys only; publication is immutable, not deleted.
CREATE TABLE assessment_assessments (
    assessment_id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    assessment_type VARCHAR(16) NOT NULL CHECK (assessment_type IN ('QUIZ', 'TEST', 'ASSIGNMENT')),
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    created_by_user_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ
);
CREATE INDEX assessments_author_created
    ON assessment_assessments(created_by_user_id, created_at DESC, assessment_id);
CREATE TABLE assessment_assessment_items (
    assessment_id UUID NOT NULL REFERENCES assessment_assessments(assessment_id),
    question_id UUID NOT NULL REFERENCES assessment_questions(question_id),
    item_position INTEGER NOT NULL CHECK (item_position > 0),
    added_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (assessment_id, question_id),
    UNIQUE (assessment_id, item_position)
);
