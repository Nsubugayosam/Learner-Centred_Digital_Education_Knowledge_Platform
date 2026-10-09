CREATE TABLE curriculum_frameworks (
    id UUID PRIMARY KEY, name VARCHAR(200) NOT NULL, version VARCHAR(40) NOT NULL,
    authority VARCHAR(200) NOT NULL, status VARCHAR(32) NOT NULL
        CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED'))
);
CREATE TABLE education_levels (
    id UUID PRIMARY KEY, curriculum_id UUID NOT NULL REFERENCES curriculum_frameworks(id),
    name VARCHAR(100) NOT NULL, sequence_number INT NOT NULL
);
ALTER TABLE subjects ADD COLUMN level_id UUID REFERENCES education_levels(id);
CREATE TABLE learning_outcomes (
    id UUID PRIMARY KEY, concept_id UUID NOT NULL REFERENCES concepts(id),
    description TEXT NOT NULL, status VARCHAR(32) NOT NULL
        CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED'))
);
CREATE TABLE concept_relationships (
    id UUID PRIMARY KEY, source_concept_id UUID NOT NULL REFERENCES concepts(id),
    target_concept_id UUID NOT NULL REFERENCES concepts(id),
    relationship_type VARCHAR(32) NOT NULL
        CHECK (relationship_type IN ('PREREQUISITE_OF','RELATED_TO','BUILDS_ON','APPLIED_IN')),
    CHECK (source_concept_id <> target_concept_id),
    UNIQUE (source_concept_id, target_concept_id, relationship_type)
);
