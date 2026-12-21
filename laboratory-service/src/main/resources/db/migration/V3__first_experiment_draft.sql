-- The first experiment, as a DRAFT only (AGENTS.md 23; simulation model section 69). It is NOT
-- scientifically or educationally reviewed, so no learner can see it. A person must take it through
-- review and approval; no migration or automated process may publish it.
INSERT INTO experiments (experiment_id, title, subject)
VALUES ('60000000-0000-0000-0000-000000000001',
        'Find the concentration of an acid by titration', 'CHEMISTRY');

INSERT INTO experiment_versions (version_id, experiment_id, version_number, status, model_key,
    model_version, objective, safety_note, procedure, parameters)
VALUES ('60000000-0000-0000-0000-000000000101', '60000000-0000-0000-0000-000000000001', 1, 'DRAFT',
    'strong-acid-strong-base-titration', 1,
    'Use a titration with sodium hydroxide of known concentration to work out the concentration of a hydrochloric acid sample.',
    'In a real laboratory, wear eye protection: both solutions are irritants at these strengths.',
    '["Add a few drops of phenolphthalein indicator to the acid in the flask.", "Add sodium hydroxide from the burette, slowly near the end point.", "Stop when the colour first stays pale pink.", "Record the burette reading as your titre.", "Write what you observed, then work out the concentration of the acid."]'::jsonb,
    '{"acidVolumeMl": 25.00, "acidConcentrationM": 0.100, "baseConcentrationM": 0.100, "buretteCapacityMl": 50.00}'::jsonb);
