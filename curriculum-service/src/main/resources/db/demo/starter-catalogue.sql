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
