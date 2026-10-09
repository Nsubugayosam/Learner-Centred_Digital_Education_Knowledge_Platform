-- learner_schema.learners — the Learner Profile (docs/platform/07-data-architecture-database-design.md §17).
-- user_id is an external logical reference to authentication-service's users.id — no cross-schema
-- foreign key (AGENTS.md §27).

CREATE TABLE learners (
    id                          UUID PRIMARY KEY,
    user_id                     UUID NOT NULL,
    status                      VARCHAR(32) NOT NULL,
    education_level_reference  VARCHAR(128),
    preferred_language          VARCHAR(16) NOT NULL,
    created_at                  TIMESTAMP NOT NULL,
    updated_at                  TIMESTAMP NOT NULL,
    CONSTRAINT uq_learners_user_id UNIQUE (user_id),
    CONSTRAINT chk_learners_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'INACTIVE'))
);
