-- The third experiment, as a DRAFT only (AGENTS.md 21, 23; CHG-064). Like the others it is NOT
-- scientifically or educationally reviewed, so no learner can see it. A person must take it through
-- review and approval; no migration or automated process may publish it.
INSERT INTO experiments (experiment_id, title, subject)
VALUES ('60000000-0000-0000-0000-000000000003',
        'Follow the temperature change in a neutralisation', 'CHEMISTRY');

INSERT INTO experiment_versions (version_id, experiment_id, version_number, status, model_key,
    model_version, objective, safety_note, procedure, parameters)
VALUES ('60000000-0000-0000-0000-000000000103', '60000000-0000-0000-0000-000000000003', 1, 'DRAFT',
    'neutralisation-temperature-change', 1,
    'Add sodium hydroxide to hydrochloric acid in steps, and use the highest temperature to work out the concentration of the acid.',
    'In a real laboratory, wear eye protection: sodium hydroxide at this strength is corrosive and the acid is an irritant.',
    '["Note the starting temperature of the acid in the cup.", "Add sodium hydroxide a few millilitres at a time, reading the thermometer after each addition.", "Keep going until the temperature has clearly started to fall.", "Record the highest temperature.", "Use the volume of base at the highest temperature to work out the concentration of the acid."]'::jsonb,
    '{"acidVolumeMl": 25.00, "acidConcentrationM": 1.000, "baseConcentrationM": 1.000, "startTemperatureC": 21.0, "baseAvailableMl": 50.00}'::jsonb);
