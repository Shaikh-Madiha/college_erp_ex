-- ==============================================================================
-- College ERP Database Schema - V2 Multi-Institution and Academic Foundation
-- Database: PostgreSQL 16
-- Scope: Multi-Institution Linkages, RBAC Expansion, Academic Hierarchy Seed
-- ==============================================================================

-- 1. Multi-Institution User Support: Link Users to Primary College
ALTER TABLE users ADD COLUMN IF NOT EXISTS college_id BIGINT REFERENCES colleges(id) ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS idx_users_college_id ON users(college_id);

-- 2. User Colleges Junction Table: Support Multi-Campus / Multi-Institution Membership
CREATE TABLE IF NOT EXISTS user_colleges (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_colleges_user_college UNIQUE (user_id, college_id)
);

CREATE INDEX IF NOT EXISTS idx_user_colleges_user_id ON user_colleges(user_id);
CREATE INDEX IF NOT EXISTS idx_user_colleges_college_id ON user_colleges(college_id);

-- 3. Academic Year College Association (Optional Per-Institution Academic Calendars)
ALTER TABLE academic_years ADD COLUMN IF NOT EXISTS college_id BIGINT REFERENCES colleges(id) ON DELETE CASCADE;
CREATE INDEX IF NOT EXISTS idx_academic_years_college_id ON academic_years(college_id);

-- 4. Seed Additional Enterprise Roles (from College Management ERP Specification)
INSERT INTO roles (name, description) VALUES
    ('ROLE_CAMPUS_ADMIN', 'Administrator managing a specific branch campus'),
    ('ROLE_PRINCIPAL', 'College Principal / Director with full institutional operational oversight'),
    ('ROLE_HOD', 'Head of Department with departmental curriculum and faculty oversight'),
    ('ROLE_EXAM_CONTROLLER', 'Controller of Examinations managing evaluations, marks and grade publication'),
    ('ROLE_ACCOUNTANT', 'Financial officer handling fee ledgers, receipts and dues'),
    ('ROLE_LIBRARIAN', 'Library resource and catalogue manager'),
    ('ROLE_ALUMNI', 'Graduated former student with alumni portal privileges')
ON CONFLICT (name) DO NOTHING;

-- 5. Seed Additional Granular Permissions
INSERT INTO permissions (name, module, description) VALUES
    ('INSTITUTION_READ', 'INSTITUTION', 'View college, campus and facility details'),
    ('INSTITUTION_WRITE', 'INSTITUTION', 'Create and modify college and campus profiles'),
    ('DEPARTMENT_READ', 'ACADEMIC', 'View academic departments'),
    ('DEPARTMENT_WRITE', 'ACADEMIC', 'Create and update departments and assign HOD'),
    ('PROGRAM_READ', 'ACADEMIC', 'View degree programs, curricula and duration specifications'),
    ('PROGRAM_WRITE', 'ACADEMIC', 'Configure degree programs, courses and credit policies'),
    ('SEMESTER_READ', 'ACADEMIC', 'View active semesters, terms and schedules'),
    ('SEMESTER_WRITE', 'ACADEMIC', 'Configure semesters, terms and section quotas'),
    ('USER_READ', 'AUTH', 'Search and view system users within authorized scope'),
    ('USER_WRITE', 'AUTH', 'Create, update and manage user accounts and statuses'),
    ('ROLE_READ', 'AUTH', 'View roles and their assigned permissions'),
    ('ROLE_WRITE', 'AUTH', 'Configure roles and modify permission mappings')
ON CONFLICT (name) DO NOTHING;

-- 6. Link New Permissions to ROLE_SUPER_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_SUPER_ADMIN'
  AND p.name IN (
    'INSTITUTION_READ', 'INSTITUTION_WRITE',
    'DEPARTMENT_READ', 'DEPARTMENT_WRITE',
    'PROGRAM_READ', 'PROGRAM_WRITE',
    'SEMESTER_READ', 'SEMESTER_WRITE',
    'USER_READ', 'USER_WRITE',
    'ROLE_READ', 'ROLE_WRITE'
  )
ON CONFLICT DO NOTHING;

-- 7. Configure Permissions for ROLE_ADMIN (College-Scoped Administrator)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_ADMIN'
  AND p.name IN (
    'INSTITUTION_READ',
    'DEPARTMENT_READ', 'DEPARTMENT_WRITE',
    'PROGRAM_READ', 'PROGRAM_WRITE',
    'SEMESTER_READ', 'SEMESTER_WRITE',
    'STUDENT_READ', 'STUDENT_WRITE',
    'FACULTY_READ', 'FACULTY_WRITE',
    'ATTENDANCE_READ', 'ATTENDANCE_WRITE',
    'EXAM_READ', 'EXAM_WRITE',
    'FEES_READ', 'FEES_WRITE',
    'USER_READ', 'USER_WRITE'
  )
ON CONFLICT DO NOTHING;

-- 8. Configure Permissions for ROLE_FACULTY (Department Instructor)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_FACULTY'
  AND p.name IN (
    'DEPARTMENT_READ',
    'PROGRAM_READ',
    'SEMESTER_READ',
    'STUDENT_READ',
    'FACULTY_READ',
    'ATTENDANCE_READ', 'ATTENDANCE_WRITE',
    'EXAM_READ', 'EXAM_WRITE'
  )
ON CONFLICT DO NOTHING;

-- 9. Configure Permissions for ROLE_STUDENT (Enrolled Student)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_STUDENT'
  AND p.name IN (
    'DEPARTMENT_READ',
    'PROGRAM_READ',
    'SEMESTER_READ',
    'STUDENT_READ',
    'ATTENDANCE_READ',
    'EXAM_READ',
    'FEES_READ'
  )
ON CONFLICT DO NOTHING;

-- ==============================================================================
-- MULTI-INSTITUTION VERIFICATION SEED DATA
-- ==============================================================================

-- 10. Seed Second College / Institution for Multi-Tenant Testing
INSERT INTO colleges (code, name, address, email, phone, website)
VALUES (
    'CX-MED',
    'Code-X Medical College & Research Institute',
    '500 Health Sciences Way, Med City',
    'admissions@cxmed.edu',
    '+91-80-87654321',
    'https://cxmed.college.erp'
) ON CONFLICT (code) DO NOTHING;

-- 11. Seed Academic Year (2026-2027)
INSERT INTO academic_years (year_name, start_date, end_date, is_current)
VALUES (
    '2026-2027',
    '2026-08-01',
    '2027-05-31',
    TRUE
) ON CONFLICT (year_name) DO NOTHING;

-- 12. Seed Complete Academic Structure for CX-ENG (Engineering College)
-- College (CX-ENG) -> Department (CSE) -> Program (BTECH-CSE) -> Semesters (Sem 1 & Sem 2)
DO $$
DECLARE
    v_college_id BIGINT;
    v_dept_id BIGINT;
    v_prog_id BIGINT;
    v_year_id BIGINT;
    v_sem1_id BIGINT;
    v_sem2_id BIGINT;
BEGIN
    SELECT id INTO v_college_id FROM colleges WHERE code = 'CX-ENG';
    SELECT id INTO v_year_id FROM academic_years WHERE year_name = '2026-2027';

    -- Department CSE
    INSERT INTO departments (college_id, code, name)
    VALUES (v_college_id, 'CSE', 'Department of Computer Science and Engineering')
    ON CONFLICT (college_id, code) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_dept_id;

    IF v_dept_id IS NULL THEN
        SELECT id INTO v_dept_id FROM departments WHERE college_id = v_college_id AND code = 'CSE';
    END IF;

    -- Program BTECH-CSE
    INSERT INTO programs (department_id, code, name, degree_type, duration_years, total_semesters)
    VALUES (v_dept_id, 'BTECH-CSE', 'Bachelor of Technology in Computer Science & Engineering', 'UNDERGRADUATE', 4, 8)
    ON CONFLICT (department_id, code) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_prog_id;

    IF v_prog_id IS NULL THEN
        SELECT id INTO v_prog_id FROM programs WHERE department_id = v_dept_id AND code = 'BTECH-CSE';
    END IF;

    -- Branch CSE
    INSERT INTO branches (program_id, code, name)
    VALUES (v_prog_id, 'CSE-CORE', 'Computer Science and Engineering (Core)')
    ON CONFLICT (program_id, code) DO NOTHING;

    -- Semester 1 (ODD)
    INSERT INTO semesters (program_id, academic_year_id, semester_number, term_type, start_date, end_date)
    VALUES (v_prog_id, v_year_id, 1, 'ODD', '2026-08-01', '2026-12-15')
    ON CONFLICT (program_id, academic_year_id, semester_number) DO UPDATE SET term_type = EXCLUDED.term_type
    RETURNING id INTO v_sem1_id;

    IF v_sem1_id IS NULL THEN
        SELECT id INTO v_sem1_id FROM semesters WHERE program_id = v_prog_id AND academic_year_id = v_year_id AND semester_number = 1;
    END IF;

    -- Semester 2 (EVEN)
    INSERT INTO semesters (program_id, academic_year_id, semester_number, term_type, start_date, end_date)
    VALUES (v_prog_id, v_year_id, 2, 'EVEN', '2027-01-05', '2027-05-20')
    ON CONFLICT (program_id, academic_year_id, semester_number) DO UPDATE SET term_type = EXCLUDED.term_type
    RETURNING id INTO v_sem2_id;

    IF v_sem2_id IS NULL THEN
        SELECT id INTO v_sem2_id FROM semesters WHERE program_id = v_prog_id AND academic_year_id = v_year_id AND semester_number = 2;
    END IF;

    -- Sections for Sem 1
    INSERT INTO sections (semester_id, name, capacity)
    VALUES
        (v_sem1_id, 'Section A', 60),
        (v_sem1_id, 'Section B', 60)
    ON CONFLICT (semester_id, name) DO NOTHING;

    -- Main Campus & Classrooms for CX-ENG
    INSERT INTO campuses (college_id, name, location)
    VALUES (v_college_id, 'Main Campus', 'North Block, Tech City')
    ON CONFLICT DO NOTHING;

    INSERT INTO rooms (college_id, room_number, building, capacity, room_type)
    VALUES
        (v_college_id, 'LH-101', 'Academic Block A', 70, 'LECTURE_HALL'),
        (v_college_id, 'CS-LAB-1', 'Turing Innovation Centre', 40, 'LABORATORY')
    ON CONFLICT (college_id, room_number) DO NOTHING;
END $$;

-- 13. Seed Complete Academic Structure for CX-MED (Medical College)
-- College (CX-MED) -> Department (MED) -> Program (MBBS) -> Semesters (Sem 1)
DO $$
DECLARE
    v_college_id BIGINT;
    v_dept_id BIGINT;
    v_prog_id BIGINT;
    v_year_id BIGINT;
    v_sem1_id BIGINT;
BEGIN
    SELECT id INTO v_college_id FROM colleges WHERE code = 'CX-MED';
    SELECT id INTO v_year_id FROM academic_years WHERE year_name = '2026-2027';

    -- Department Medicine
    INSERT INTO departments (college_id, code, name)
    VALUES (v_college_id, 'MED-DEPT', 'Department of General Medicine & Surgery')
    ON CONFLICT (college_id, code) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_dept_id;

    IF v_dept_id IS NULL THEN
        SELECT id INTO v_dept_id FROM departments WHERE college_id = v_college_id AND code = 'MED-DEPT';
    END IF;

    -- Program MBBS
    INSERT INTO programs (department_id, code, name, degree_type, duration_years, total_semesters)
    VALUES (v_dept_id, 'MBBS', 'Bachelor of Medicine and Bachelor of Surgery', 'UNDERGRADUATE', 5, 10)
    ON CONFLICT (department_id, code) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_prog_id;

    IF v_prog_id IS NULL THEN
        SELECT id INTO v_prog_id FROM programs WHERE department_id = v_dept_id AND code = 'MBBS';
    END IF;

    -- Semester 1 for MBBS
    INSERT INTO semesters (program_id, academic_year_id, semester_number, term_type, start_date, end_date)
    VALUES (v_prog_id, v_year_id, 1, 'ODD', '2026-08-15', '2026-12-31')
    ON CONFLICT (program_id, academic_year_id, semester_number) DO UPDATE SET term_type = EXCLUDED.term_type
    RETURNING id INTO v_sem1_id;

    IF v_sem1_id IS NULL THEN
        SELECT id INTO v_sem1_id FROM semesters WHERE program_id = v_prog_id AND academic_year_id = v_year_id AND semester_number = 1;
    END IF;

    -- Section for MBBS Sem 1
    INSERT INTO sections (semester_id, name, capacity)
    VALUES (v_sem1_id, 'Med-Batch-1', 100)
    ON CONFLICT (semester_id, name) DO NOTHING;
END $$;

-- 14. Seed Institution-Scoped Test Users with BCrypt Password "Admin@123456"
-- Eng Admin (Scoped to CX-ENG)
INSERT INTO users (
    username, email, password_hash, first_name, last_name, phone_number, status, college_id
)
SELECT 'admin_eng', 'admin.eng@college.erp', '$2a$12$oG1WJTWfvrISDRfoMSolvu7WssoJLg9112nCFXE/5rtSW/tHGZiGm', 'Engineering', 'Admin', '+91-9876500001', 'ACTIVE', c.id
FROM colleges c WHERE c.code = 'CX-ENG'
ON CONFLICT (email) DO NOTHING;

-- Med Admin (Scoped to CX-MED)
INSERT INTO users (
    username, email, password_hash, first_name, last_name, phone_number, status, college_id
)
SELECT 'admin_med', 'admin.med@college.erp', '$2a$12$oG1WJTWfvrISDRfoMSolvu7WssoJLg9112nCFXE/5rtSW/tHGZiGm', 'Medical', 'Admin', '+91-9876500002', 'ACTIVE', c.id
FROM colleges c WHERE c.code = 'CX-MED'
ON CONFLICT (email) DO NOTHING;

-- CSE Faculty (Scoped to CX-ENG)
INSERT INTO users (
    username, email, password_hash, first_name, last_name, phone_number, status, college_id
)
SELECT 'faculty_cse', 'faculty.cse@college.erp', '$2a$12$oG1WJTWfvrISDRfoMSolvu7WssoJLg9112nCFXE/5rtSW/tHGZiGm', 'Alan', 'Turing', '+91-9876500003', 'ACTIVE', c.id
FROM colleges c WHERE c.code = 'CX-ENG'
ON CONFLICT (email) DO NOTHING;

-- CSE Student (Scoped to CX-ENG)
INSERT INTO users (
    username, email, password_hash, first_name, last_name, phone_number, status, college_id
)
SELECT 'student_cse', 'student.cse@college.erp', '$2a$12$oG1WJTWfvrISDRfoMSolvu7WssoJLg9112nCFXE/5rtSW/tHGZiGm', 'John', 'Doe', '+91-9876500004', 'ACTIVE', c.id
FROM colleges c WHERE c.code = 'CX-ENG'
ON CONFLICT (email) DO NOTHING;

-- 15. Assign Roles to Institution-Scoped Users
-- admin_eng -> ROLE_ADMIN
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.email = 'admin.eng@college.erp' AND r.name = 'ROLE_ADMIN'
ON CONFLICT DO NOTHING;

-- admin_med -> ROLE_ADMIN
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.email = 'admin.med@college.erp' AND r.name = 'ROLE_ADMIN'
ON CONFLICT DO NOTHING;

-- faculty_cse -> ROLE_FACULTY
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.email = 'faculty.cse@college.erp' AND r.name = 'ROLE_FACULTY'
ON CONFLICT DO NOTHING;

-- student_cse -> ROLE_STUDENT
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.email = 'student.cse@college.erp' AND r.name = 'ROLE_STUDENT'
ON CONFLICT DO NOTHING;

-- 16. Record Primary Institution Membership in user_colleges
INSERT INTO user_colleges (user_id, college_id, is_primary)
SELECT u.id, u.college_id, TRUE
FROM users u
WHERE u.college_id IS NOT NULL
ON CONFLICT (user_id, college_id) DO NOTHING;
