ALTER TABLE courses
    ADD COLUMN available_places INTEGER;

UPDATE courses curso
SET available_places = curso.capacity - (
    SELECT COUNT(*)
    FROM inscripciones inscripcion
    WHERE inscripcion.course_id = curso.id
);

ALTER TABLE courses
    ALTER COLUMN available_places SET NOT NULL;

ALTER TABLE courses
    ADD CONSTRAINT ck_courses_available_places_non_negative
        CHECK (available_places >= 0),
    ADD CONSTRAINT ck_courses_available_places_within_capacity
        CHECK (available_places <= capacity);
