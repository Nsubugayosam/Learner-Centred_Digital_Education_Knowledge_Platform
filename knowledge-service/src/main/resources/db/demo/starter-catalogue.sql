-- Stable IDs identify this curated development dataset; no other service schema is queried.
INSERT INTO curriculum_frameworks VALUES
('10000000-0000-0000-0000-000000000001','Open Learning Starter','1','Platform learning team','PUBLISHED')
ON CONFLICT DO NOTHING;
INSERT INTO education_levels VALUES
('10000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000001','Foundations',1)
ON CONFLICT DO NOTHING;
INSERT INTO subjects (id,curriculum_id,level_id,name,code,status,created_at,updated_at) VALUES
('20000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001',
 '10000000-0000-0000-0000-000000000002','Mathematics Foundations','MATH-FOUNDATIONS','PUBLISHED',now(),now())
ON CONFLICT DO NOTHING;
INSERT INTO concepts (id,subject_id,parent_concept_id,name,description,status,created_at,updated_at) VALUES
('30000000-0000-0000-0000-000000000001','20000000-0000-0000-0000-000000000001',NULL,
 'Algebra foundations','Explore equality, variables and equations.','PUBLISHED',now(),now()) ON CONFLICT DO NOTHING;
INSERT INTO concepts (id,subject_id,parent_concept_id,name,description,status,created_at,updated_at) VALUES
('30000000-0000-0000-0000-000000000002','20000000-0000-0000-0000-000000000001',
 '30000000-0000-0000-0000-000000000001','Solving linear equations',
 'Use inverse operations while preserving equality.','PUBLISHED',now(),now()),
('30000000-0000-0000-0000-000000000003','20000000-0000-0000-0000-000000000001',
 '30000000-0000-0000-0000-000000000001','Equality and balance',
 'Understand why both sides of an equation must stay equal.','PUBLISHED',now(),now()) ON CONFLICT DO NOTHING;
INSERT INTO learning_outcomes VALUES
('30000000-0000-0000-0000-000000000004','30000000-0000-0000-0000-000000000002',
 'Solve a one-variable linear equation and check the result by substitution.','PUBLISHED'),
('30000000-0000-0000-0000-000000000006','30000000-0000-0000-0000-000000000003',
 'Explain why applying the same operation to both sides preserves equality.','PUBLISHED') ON CONFLICT DO NOTHING;
INSERT INTO concept_relationships VALUES
('30000000-0000-0000-0000-000000000005','30000000-0000-0000-0000-000000000003',
 '30000000-0000-0000-0000-000000000002','PREREQUISITE_OF') ON CONFLICT DO NOTHING;

-- Curated Chemistry Foundations starter curriculum (CHG-071; roadmap §32; LAB-SR-005; RISK-028).
INSERT INTO subjects (id,curriculum_id,level_id,name,code,status,created_at,updated_at) VALUES
('20000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000001',
 '10000000-0000-0000-0000-000000000002','Chemistry Foundations','CHEM-FOUNDATIONS','PUBLISHED',now(),now())
ON CONFLICT DO NOTHING;
INSERT INTO concepts (id,subject_id,parent_concept_id,name,description,status,created_at,updated_at) VALUES
('30000000-0000-0000-0000-000000000101','20000000-0000-0000-0000-000000000002',NULL,
 'Acids, bases and quantitative analysis',
 'Explore neutralisation, indicators, titration, flame tests and reaction enthalpy.','PUBLISHED',now(),now())
ON CONFLICT DO NOTHING;
INSERT INTO concepts (id,subject_id,parent_concept_id,name,description,status,created_at,updated_at) VALUES
('30000000-0000-0000-0000-000000000102','20000000-0000-0000-0000-000000000002',
 '30000000-0000-0000-0000-000000000101','Acid-base titration',
 'Determine an unknown acid or alkali concentration from an indicator end point and titre volume.',
 'PUBLISHED',now(),now()),
('30000000-0000-0000-0000-000000000103','20000000-0000-0000-0000-000000000002',
 '30000000-0000-0000-0000-000000000101','Flame tests for metal ions',
 'Identify metal cations from their characteristic emission colours in a clean flame.',
 'PUBLISHED',now(),now()),
('30000000-0000-0000-0000-000000000104','20000000-0000-0000-0000-000000000002',
 '30000000-0000-0000-0000-000000000101','Temperature change in neutralisation',
 'Follow the exothermic temperature rise and fall during acid-base neutralisation to locate the equivalence point.',
 'PUBLISHED',now(),now()) ON CONFLICT DO NOTHING;
INSERT INTO learning_outcomes VALUES
('30000000-0000-0000-0000-000000000105','30000000-0000-0000-0000-000000000102',
 'Measure a concordant titre with phenolphthalein and calculate the unknown acid concentration.','PUBLISHED'),
('30000000-0000-0000-0000-000000000106','30000000-0000-0000-0000-000000000103',
 'Clean a wire loop, record characteristic flame colours and identify unknown metal ions.','PUBLISHED'),
('30000000-0000-0000-0000-000000000107','30000000-0000-0000-0000-000000000104',
 'Record temperature against volume of base added and identify the neutralisation peak.','PUBLISHED')
ON CONFLICT DO NOTHING;
INSERT INTO concept_relationships VALUES
('30000000-0000-0000-0000-000000000108','30000000-0000-0000-0000-000000000102',
 '30000000-0000-0000-0000-000000000104','RELATED_TO') ON CONFLICT DO NOTHING;
