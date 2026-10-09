CREATE TABLE learner_preferences (
    learner_id UUID NOT NULL REFERENCES learners(id),
    preference_type VARCHAR(40) NOT NULL,
    preference_value VARCHAR(40) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (learner_id, preference_type)
);
