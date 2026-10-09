-- curriculum_schema.subjects / concepts (docs/platform/07-data-architecture-database-design.md §39-40).
-- parent_concept_id is a self-referencing FK WITHIN this schema (not cross-schema — AGENTS.md §27
-- only prohibits FKs crossing schema/service boundaries).

CREATE TABLE subjects (
    id           UUID PRIMARY KEY,
    curriculum_id UUID,
    name         VARCHAR(128) NOT NULL,
    code         VARCHAR(32) NOT NULL,
    status       VARCHAR(32) NOT NULL,
    created_at   TIMESTAMP NOT NULL,
    updated_at   TIMESTAMP NOT NULL,
    CONSTRAINT uq_subjects_code UNIQUE (code),
    CONSTRAINT chk_subjects_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE TABLE concepts (
    id                 UUID PRIMARY KEY,
    subject_id         UUID NOT NULL REFERENCES subjects(id),
    parent_concept_id  UUID REFERENCES concepts(id),
    name               VARCHAR(128) NOT NULL,
    description        TEXT,
    status             VARCHAR(32) NOT NULL,
    created_at         TIMESTAMP NOT NULL,
    updated_at         TIMESTAMP NOT NULL,
    CONSTRAINT chk_concepts_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE INDEX idx_concepts_subject_id ON concepts(subject_id);
CREATE INDEX idx_concepts_parent_concept_id ON concepts(parent_concept_id);
