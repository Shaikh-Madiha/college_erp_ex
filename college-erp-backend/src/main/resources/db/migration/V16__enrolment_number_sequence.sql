-- Atomic PostgreSQL sequence for race-free student enrolment number generation
CREATE SEQUENCE IF NOT EXISTS student_enrolment_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

-- Advance sequence past any existing generated enrolment numbers or row count
SELECT setval(
    'student_enrolment_seq',
    GREATEST(
        COALESCE((
            SELECT MAX(CAST(substring(enrolment_no FROM '([0-9]+)$') AS BIGINT))
            FROM students
            WHERE enrolment_no ~ '^ENR-[0-9]{4}-C[0-9]+-P[0-9]+-[0-9]+$'
        ), 0),
        (SELECT COUNT(*) FROM students)
    ) + 1,
    false
);
