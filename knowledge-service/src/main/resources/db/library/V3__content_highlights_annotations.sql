CREATE TABLE books (
    id UUID PRIMARY KEY, resource_id UUID NOT NULL UNIQUE REFERENCES resources(id),
    author VARCHAR(200) NOT NULL, publisher VARCHAR(200) NOT NULL
);
CREATE TABLE editions (
    id UUID PRIMARY KEY, book_id UUID NOT NULL REFERENCES books(id),
    edition_number INT NOT NULL CHECK (edition_number > 0), publication_date DATE NOT NULL,
    isbn VARCHAR(32), UNIQUE(book_id, edition_number)
);
CREATE TABLE resource_files (
    id UUID PRIMARY KEY, resource_id UUID NOT NULL REFERENCES resources(id),
    storage_key VARCHAR(500) NOT NULL UNIQUE, mime_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL CHECK (file_size >= 0), checksum VARCHAR(64) NOT NULL,
    version INT NOT NULL CHECK(version > 0), created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(resource_id, version)
);
ALTER TABLE resource_curriculum_mappings ADD COLUMN subject_id UUID;
ALTER TABLE resource_curriculum_mappings ADD COLUMN topic_id UUID;
ALTER TABLE resource_curriculum_mappings ADD COLUMN learning_outcome_id UUID;
-- External curriculum IDs are logical references only, never cross-schema foreign keys.
CREATE TABLE highlights (
    id UUID PRIMARY KEY, learner_id UUID NOT NULL, resource_id UUID NOT NULL REFERENCES resources(id),
    file_version INT NOT NULL, paragraph_index INT NOT NULL CHECK(paragraph_index >= 0),
    start_offset INT NOT NULL CHECK(start_offset >= 0), end_offset INT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), CHECK(end_offset > start_offset),
    FOREIGN KEY(resource_id, file_version) REFERENCES resource_files(resource_id, version)
);
CREATE INDEX idx_highlights_owner_resource ON highlights(learner_id, resource_id);
CREATE TABLE resource_annotations (
    id UUID PRIMARY KEY, learner_id UUID NOT NULL, resource_id UUID NOT NULL REFERENCES resources(id),
    file_version INT NOT NULL, paragraph_index INT NOT NULL CHECK(paragraph_index >= 0),
    content VARCHAR(4000) NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY(resource_id, file_version) REFERENCES resource_files(resource_id, version)
);
CREATE INDEX idx_annotations_owner_resource ON resource_annotations(learner_id, resource_id);
