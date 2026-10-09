-- SR-LNG-001: owns only learning_schema. External IDs have no cross-schema FK.
CREATE TABLE learner_projections (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    learner_id UUID NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE learning_goals (
    learning_goal_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    title VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    description VARCHAR(4000),
    target_date DATE,
    created_by_user_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX learning_goals_owner_created ON learning_goals
    (learner_id, created_at DESC, learning_goal_id DESC);
