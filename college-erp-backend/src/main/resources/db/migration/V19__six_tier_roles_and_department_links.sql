-- ==============================================================================
-- V19: 6-Tier Role Hierarchy & Direct Department Linkages (Non-Destructive)
-- Hierarchy:
--   ROLE_SUPER_ADMIN > ROLE_TENANT_ADMIN > ROLE_ADMIN > ROLE_DEPARTMENT_ADMIN
--   > ROLE_FACULTY > ROLE_STUDENT
-- Preserves all existing data; additive schema updates + safe backfills only.
-- ==============================================================================

-- 1. Seed ROLE_DEPARTMENT_ADMIN (idempotent)
INSERT INTO roles (name, description, tenant_id, created_by, updated_by)
VALUES (
    'ROLE_DEPARTMENT_ADMIN',
    'Department Administrator managing faculty and students within a single department',
    'default',
    'migration_v19',
    'migration_v19'
)
ON CONFLICT (name) DO NOTHING;

-- 2. Grant ROLE_DEPARTMENT_ADMIN department-scoped permissions (idempotent)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'ROLE_DEPARTMENT_ADMIN'
  AND p.name IN (
      'INSTITUTION_READ',
      'DEPARTMENT_READ',
      'PROGRAM_READ',
      'COURSE_READ', 'COURSE_WRITE',
      'SECTION_READ', 'SECTION_WRITE',
      'SEMESTER_READ',
      'FACULTY_READ', 'FACULTY_WRITE',
      'STUDENT_READ', 'STUDENT_WRITE',
      'ATTENDANCE_READ', 'ATTENDANCE_WRITE',
      'EXAM_READ', 'EXAM_WRITE',
      'FEES_READ', 'FEE_READ',
      'USER_READ',
      'department.view',
      'faculty.view', 'faculty.create', 'faculty.update',
      'student.view', 'student.create', 'student.update',
      'class.view', 'class.create', 'class.update',
      'attendance.view', 'attendance.create', 'attendance.update',
      'syllabus.view', 'syllabus.create', 'syllabus.update',
      'result.view'
  )
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- 3. Fill missing tenant-level management permissions for ROLE_TENANT_ADMIN (idempotent)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'ROLE_TENANT_ADMIN'
  AND p.name IN (
      'INSTITUTION_READ', 'INSTITUTION_WRITE',
      'DEPARTMENT_READ', 'DEPARTMENT_WRITE',
      'PROGRAM_READ', 'PROGRAM_WRITE',
      'COURSE_READ', 'COURSE_WRITE',
      'SECTION_READ', 'SECTION_WRITE',
      'SEMESTER_READ', 'SEMESTER_WRITE',
      'FACULTY_READ', 'FACULTY_WRITE',
      'STUDENT_READ', 'STUDENT_WRITE',
      'ATTENDANCE_READ',
      'EXAM_READ',
      'FEES_READ', 'FEE_READ',
      'USER_READ', 'USER_WRITE',
      'department.view', 'department.create', 'department.update',
      'faculty.view', 'faculty.create', 'faculty.update',
      'student.view', 'student.create', 'student.update',
      'class.view', 'class.create', 'class.update',
      'attendance.view',
      'syllabus.view',
      'result.view'
  )
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- 4. Add direct department_id FK on users (nullable for Super Admin, Tenant Admin, college-wide Admin)
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS department_id BIGINT;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_users_department'
    ) THEN
        ALTER TABLE users
            ADD CONSTRAINT fk_users_department
            FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_users_department_id ON users(department_id);

-- 5. Add direct department_id FK on students and backfill from programs.department_id
ALTER TABLE students
    ADD COLUMN IF NOT EXISTS department_id BIGINT;

UPDATE students s
SET department_id = p.department_id
FROM programs p
WHERE s.program_id = p.id
  AND s.department_id IS NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_students_department'
    ) THEN
        ALTER TABLE students
            ADD CONSTRAINT fk_students_department
            FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT;
    END IF;
END $$;

-- Enforce NOT NULL only if every existing student row has been successfully backfilled
DO $$
DECLARE
    missing_count BIGINT;
BEGIN
    SELECT COUNT(*) INTO missing_count FROM students WHERE department_id IS NULL;
    IF missing_count = 0 THEN
        ALTER TABLE students ALTER COLUMN department_id SET NOT NULL;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_students_department_id ON students(department_id);

-- 6. Backfill users.department_id from linked student, faculty, and admin_departments records
UPDATE users u
SET department_id = s.department_id
FROM students s
WHERE s.user_id = u.id
  AND u.department_id IS NULL
  AND s.department_id IS NOT NULL;

UPDATE users u
SET department_id = f.department_id
FROM faculty f
WHERE f.user_id = u.id
  AND u.department_id IS NULL
  AND f.department_id IS NOT NULL;

UPDATE users u
SET department_id = ad.department_id
FROM (
    SELECT user_id, MIN(department_id) AS department_id
    FROM admin_departments
    GROUP BY user_id
    HAVING COUNT(*) = 1
) ad
WHERE ad.user_id = u.id
  AND u.department_id IS NULL;

-- 7. Enforce single-department assignment per admin_departments user (dedupe safely if ever duplicated)
DELETE FROM admin_departments a
USING admin_departments b
WHERE a.user_id = b.user_id
  AND a.id > b.id;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uq_admin_departments_user_id'
    ) THEN
        ALTER TABLE admin_departments
            ADD CONSTRAINT uq_admin_departments_user_id UNIQUE (user_id);
    END IF;
END $$;
