-- The second experiment, as a DRAFT only (AGENTS.md 23; CHG-064). Like the titration it is NOT
-- scientifically or educationally reviewed, so no learner can see it. A person must take it through
-- review and approval; no migration or automated process may publish it.
INSERT INTO experiments (experiment_id, title, subject)
VALUES ('60000000-0000-0000-0000-000000000002',
        'Identify metal ions with a flame test', 'CHEMISTRY');

INSERT INTO experiment_versions (version_id, experiment_id, version_number, status, model_key,
    model_version, objective, safety_note, procedure, parameters)
VALUES ('60000000-0000-0000-0000-000000000102', '60000000-0000-0000-0000-000000000002', 1, 'DRAFT',
    'metal-ion-flame-test', 1,
    'Use flame colours to identify the metal ion in four unknown salts.',
    'In a real laboratory, wear eye protection, tie back long hair and keep flammable items away from the flame. Hydrochloric acid is an irritant, and some metal salts are harmful.',
    '["Clean the wire loop until it gives no colour to the flame.", "Test one sample and note the colour of the flame.", "Clean the loop again before every new sample.", "Write what you observed for each sample.", "Compare your colours with a reference table and name each metal ion in your conclusion."]'::jsonb,
    '{"samples": [{"label": "A", "cation": "POTASSIUM"}, {"label": "B", "cation": "COPPER"}, {"label": "C", "cation": "SODIUM"}, {"label": "D", "cation": "CALCIUM"}]}'::jsonb);
