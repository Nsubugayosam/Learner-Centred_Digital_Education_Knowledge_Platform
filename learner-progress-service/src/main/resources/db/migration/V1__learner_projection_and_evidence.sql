-- SR-PRG-001: owns only learner_progress_schema. External IDs have no cross-schema FK (AGENTS.md
-- §27); this service resolves "which learner" via its own Kafka-fed projection, same pattern as
-- every other consumer of education.learner.events.
CREATE TABLE learner_projections (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    learner_id UUID NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL
);

-- Roadmap 58-59: the first reliable evidence inputs. One immutable row per source domain event;
-- idempotency is enforced by source_event_id uniqueness (at-least-once Kafka delivery is assumed).
-- concept_id is nullable: AssessmentMarked is not yet concept-scoped (an assessment may span
-- several concepts), so that evidence type is recorded without inventing a mapping that does not
-- exist. Never store raw learner answers or question text here — only the evidence fact itself.
CREATE TABLE learning_evidence (
    evidence_id UUID PRIMARY KEY,
    learner_id UUID NOT NULL,
    concept_id UUID,
    evidence_type VARCHAR(32) NOT NULL
        CHECK (evidence_type IN ('PRACTICE_COMPLETED', 'ASSESSMENT_MARKED', 'REVISION_COMPLETED')),
    source_event_id UUID NOT NULL UNIQUE,
    source_aggregate_id UUID NOT NULL,
    score INTEGER,
    maximum_score INTEGER,
    occurred_at TIMESTAMPTZ NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK ((score IS NULL AND maximum_score IS NULL)
        OR (score IS NOT NULL AND maximum_score IS NOT NULL AND score BETWEEN 0 AND maximum_score))
);
CREATE INDEX learning_evidence_learner_concept
    ON learning_evidence(learner_id, concept_id, occurred_at DESC);
CREATE INDEX learning_evidence_learner_recorded
    ON learning_evidence(learner_id, recorded_at DESC, evidence_id);
