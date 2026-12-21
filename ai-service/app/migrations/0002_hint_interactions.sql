-- Hint mode (docs/platform/11-ai-rag-architecture.md §45): one row per hint interaction, scoped
-- to exactly one learner and one question. Persists only the hint-progression counter -- never
-- conversation history or generated hint wording -- so it stays a small, Hint-specific record
-- rather than a general conversation/session framework. The server alone decides the next
-- level; a client never supplies it.
--
-- status: ACTIVE (more hints available), COMPLETED (max level delivered), EXPIRED (reserved;
-- nothing sets it automatically yet -- no expiry requirement exists).
-- learner_id is the authenticated user id from the validated token (a logical id, never a
-- cross-schema foreign key -- AGENTS.md §27).
CREATE TABLE hint_interactions (
    interaction_id UUID PRIMARY KEY,
    learner_id TEXT NOT NULL,
    question_id TEXT NOT NULL,
    concept_id TEXT,
    resource_id TEXT,
    attempt_id TEXT,
    current_hint_level INTEGER NOT NULL DEFAULT 0 CHECK (current_hint_level >= 0),
    max_hint_level INTEGER NOT NULL CHECK (max_hint_level >= 1),
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED', 'EXPIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_hint_level_within_max CHECK (current_hint_level <= max_hint_level)
);
CREATE INDEX idx_hint_interactions_learner ON hint_interactions (learner_id);
