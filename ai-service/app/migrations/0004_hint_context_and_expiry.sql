-- Existing interactions did not retain a question digest, so they cannot be safely resumed.
-- Expire them when adding an immutable question binding. New rows retain only the digest.
ALTER TABLE hint_interactions ADD COLUMN question_hash TEXT;
ALTER TABLE hint_interactions ADD COLUMN expires_at TIMESTAMPTZ;

UPDATE hint_interactions
SET question_hash = repeat('0', 64),
    expires_at = now(),
    status = 'EXPIRED';

ALTER TABLE hint_interactions ALTER COLUMN question_hash SET NOT NULL;
ALTER TABLE hint_interactions ALTER COLUMN expires_at SET NOT NULL;
ALTER TABLE hint_interactions ADD CONSTRAINT ck_hint_question_hash_length
    CHECK (length(question_hash) = 64);
