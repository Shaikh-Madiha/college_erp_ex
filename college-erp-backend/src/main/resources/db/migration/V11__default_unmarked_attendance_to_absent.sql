-- New/unmarked roster records must not count as present by default.
ALTER TABLE attendance_records
    ALTER COLUMN status SET DEFAULT 'ABSENT';
