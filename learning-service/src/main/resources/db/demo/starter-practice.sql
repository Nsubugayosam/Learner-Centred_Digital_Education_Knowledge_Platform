-- Original starter exercises. Logical concept ID matches Curriculum's curated linear-equations set.
-- Immutable version: corrections must use a new set/item identity, preserving past attempts.
INSERT INTO practice_sets(practice_set_id,title,concept_id,version,status) VALUES
('50000000-0000-0000-0000-000000000001','Linear equations: first steps',
 '30000000-0000-0000-0000-000000000002',1,'PUBLISHED') ON CONFLICT DO NOTHING;
INSERT INTO practice_items
(practice_item_id,practice_set_id,position,prompt,hint,expected_answer,explanation) VALUES
('51000000-0000-0000-0000-000000000001','50000000-0000-0000-0000-000000000001',1,
 'Solve 2x + 3 = 11. What is x?',
 'Subtract 3 from both sides before dividing by 2.',4,
 'Subtracting 3 from both sides gives 2x = 8. Divide both sides by 2: x = 4. Check: 2(4) + 3 = 11.'),
('51000000-0000-0000-0000-000000000002','50000000-0000-0000-0000-000000000001',2,
 'Solve x / 3 = 5. What is x?',
 'Undo division by multiplying both sides by the same number.',15,
 'Multiply both sides by 3: x = 15. Check: 15 / 3 = 5. Applying the same operation preserves equality.'),
('51000000-0000-0000-0000-000000000003','50000000-0000-0000-0000-000000000001',3,
 'Solve -2x = 6. What is x?',
 'Divide both sides by -2, keeping track of the sign.',-3,
 'Divide both sides by -2: x = -3. A positive number divided by a negative number is negative. Check: -2(-3) = 6.')
ON CONFLICT DO NOTHING;
