-- library_schema.resources / resource_curriculum_mappings
-- (docs/platform/07-data-architecture-database-design.md §45, §50).
-- concept_id is an external logical reference to curriculum-service's concepts.id — no
-- cross-schema FK (AGENTS.md §27). resource_id IS a real FK since it references this same
-- service's own resources table.

CREATE TABLE resources (
    id                     UUID PRIMARY KEY,
    resource_type          VARCHAR(32) NOT NULL,
    title                  VARCHAR(256) NOT NULL,
    description            TEXT,
    status                 VARCHAR(32) NOT NULL,
    language               VARCHAR(16) NOT NULL,
    access_classification VARCHAR(32) NOT NULL,
    created_at             TIMESTAMP NOT NULL,
    updated_at             TIMESTAMP NOT NULL,
    CONSTRAINT chk_resources_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE TABLE resource_curriculum_mappings (
    id          UUID PRIMARY KEY,
    resource_id UUID NOT NULL REFERENCES resources(id),
    concept_id  UUID NOT NULL,
    created_at  TIMESTAMP NOT NULL
);

CREATE INDEX idx_resource_curriculum_mappings_concept_id ON resource_curriculum_mappings(concept_id);
