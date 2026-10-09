-- library_schema.learner_projections — a local read-model of learner-service's LearnerCreated
-- events (docs/platform/05-system-architecture.md's documented "Interested consumers create
-- local projections" flow). This is how this service resolves "which learner is the current
-- user" without a synchronous call to learner-service (AGENTS.md §28-29: Kafka is the normal
-- cross-service mechanism, not REST chains) and without a cross-schema FK (AGENTS.md §27).
CREATE TABLE learner_projections (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL,
    learner_id  UUID NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    CONSTRAINT uq_learner_projections_user_id UNIQUE (user_id)
);

-- docs/platform/07-data-architecture-database-design.md §51 Reader State.
CREATE TABLE reader_states (
    id                    UUID PRIMARY KEY,
    learner_id            UUID NOT NULL,
    resource_id           UUID NOT NULL REFERENCES resources(id),
    position               VARCHAR(256),
    percentage_complete    NUMERIC(5,2) NOT NULL DEFAULT 0,
    last_opened_at         TIMESTAMP NOT NULL,
    CONSTRAINT uq_reader_states_learner_resource UNIQUE (learner_id, resource_id)
);

-- docs/platform/07-data-architecture-database-design.md §52 Bookmark Entity.
CREATE TABLE bookmarks (
    id           UUID PRIMARY KEY,
    learner_id   UUID NOT NULL,
    resource_id  UUID NOT NULL REFERENCES resources(id),
    position      VARCHAR(256),
    note          TEXT,
    created_at    TIMESTAMP NOT NULL
);

CREATE INDEX idx_reader_states_learner_id ON reader_states(learner_id);
CREATE INDEX idx_bookmarks_learner_id ON bookmarks(learner_id);
