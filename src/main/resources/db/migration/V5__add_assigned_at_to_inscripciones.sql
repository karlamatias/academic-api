ALTER TABLE inscripciones
    ADD COLUMN assigned_at TIMESTAMPTZ;

UPDATE inscripciones
SET assigned_at = CURRENT_TIMESTAMP
WHERE assigned_at IS NULL;

ALTER TABLE inscripciones
    ALTER COLUMN assigned_at SET NOT NULL;

CREATE INDEX idx_inscripciones_course_assigned_at
    ON inscripciones (course_id, assigned_at);
