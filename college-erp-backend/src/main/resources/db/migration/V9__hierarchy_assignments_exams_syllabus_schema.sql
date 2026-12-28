-- ==============================================================================
-- College ERP Database Schema - V9 Hierarchy, Assignments, Online Exams, Syllabus
-- Database: PostgreSQL 16
-- Scope: Multi-tier Hierarchy (Super Admin -> Tenant Admin -> Admin -> Faculty -> Student),
--        Syllabus Management, Assignment Lifecycle, Online Examination Engine
-- ==============================================================================

-- 1. Ensure ROLE_TENANT_ADMIN Exists
INSERT INTO roles (name, description)
VALUES ('ROLE_TENANT_ADMIN', 'Tenant / College Administrator managing institutional operations and administrators')
ON CONFLICT (name) DO NOTHING;

-- 2. Insert Granular Hierarchical Permissions
INSERT INTO permissions (name, module, description)
VALUES
    ('department.create', 'INSTITUTION', 'Create new academic departments'),
    ('department.view', 'INSTITUTION', 'View academic departments and information'),
    ('department.update', 'INSTITUTION', 'Update department details and HOD allocations'),
    ('class.create', 'ACADEMIC', 'Create classes and sections'),
    ('class.view', 'ACADEMIC', 'View classes, sections, and subject mappings'),
    ('class.update', 'ACADEMIC', 'Update class details, sections, and allocations'),
    ('faculty.create', 'FACULTY', 'Create faculty accounts'),
    ('faculty.view', 'FACULTY', 'View faculty profiles and allocations'),
    ('faculty.update', 'FACULTY', 'Update faculty profiles and assignments'),
    ('student.create', 'STUDENT', 'Register and admit new students'),
    ('student.view', 'STUDENT', 'View student directories and profiles'),
    ('student.update', 'STUDENT', 'Update student records and enrollments'),
    ('assignment.create', 'ACADEMIC', 'Create and draft assignments'),
    ('assignment.publish', 'ACADEMIC', 'Publish assignments to student cohorts'),
    ('assignment.submit', 'ACADEMIC', 'Submit responses to published assignments'),
    ('assignment.evaluate', 'ACADEMIC', 'Grade assignment submissions and provide feedback'),
    ('syllabus.create', 'ACADEMIC', 'Create course syllabus units and topics'),
    ('syllabus.update', 'ACADEMIC', 'Modify syllabus units and study materials'),
    ('syllabus.view', 'ACADEMIC', 'View syllabus outline and learning resources'),
    ('exam.create', 'EXAMINATION', 'Create online examinations and questions'),
    ('exam.publish', 'EXAMINATION', 'Publish and schedule examinations'),
    ('exam.participate', 'EXAMINATION', 'Participate in scheduled online examinations'),
    ('exam.evaluate', 'EXAMINATION', 'Grade exam responses and compute scores'),
    ('result.create', 'EXAMINATION', 'Compile semester SGPA and exam marks'),
    ('result.publish', 'EXAMINATION', 'Publish official student examination results'),
    ('result.view', 'EXAMINATION', 'View official examination scorecards and SGPA'),
    ('attendance.create', 'ATTENDANCE', 'Initialize attendance session rosters'),
    ('attendance.view', 'ATTENDANCE', 'View session attendance logs and shortages'),
    ('attendance.update', 'ATTENDANCE', 'Mark and update period-wise student attendance')
ON CONFLICT (name) DO NOTHING;

-- 3. Map Granular Permissions to Roles
-- 3.1 SUPER ADMIN has all permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_SUPER_ADMIN'
ON CONFLICT DO NOTHING;

-- 3.2 TENANT ADMIN Permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_TENANT_ADMIN'
  AND p.name IN (
    'department.create', 'department.view', 'department.update',
    'class.view', 'faculty.view', 'student.view',
    'syllabus.view', 'exam.evaluate', 'result.view',
    'attendance.view'
  )
ON CONFLICT DO NOTHING;

-- 3.3 ADMIN Permissions (Department / Operational level)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_ADMIN'
  AND p.name IN (
    'department.create', 'department.view', 'department.update',
    'class.create', 'class.view', 'class.update',
    'faculty.create', 'faculty.view', 'faculty.update',
    'student.create', 'student.view', 'student.update',
    'syllabus.view', 'syllabus.create', 'syllabus.update',
    'attendance.view', 'result.view'
  )
ON CONFLICT DO NOTHING;

-- 3.4 FACULTY Permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_FACULTY'
  AND p.name IN (
    'department.view', 'class.view', 'student.view',
    'syllabus.create', 'syllabus.update', 'syllabus.view',
    'assignment.create', 'assignment.publish', 'assignment.evaluate',
    'exam.create', 'exam.publish', 'exam.evaluate',
    'attendance.create', 'attendance.update', 'attendance.view',
    'result.create', 'result.view'
  )
ON CONFLICT DO NOTHING;

-- 3.5 STUDENT Permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_STUDENT'
  AND p.name IN (
    'department.view', 'class.view',
    'syllabus.view',
    'assignment.submit',
    'exam.participate',
    'attendance.view',
    'result.view'
  )
ON CONFLICT DO NOTHING;

-- 4. Admin Department Assignment Junction Table
CREATE TABLE IF NOT EXISTS admin_departments (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    department_id BIGINT NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    tenant_id VARCHAR(50) DEFAULT 'default' REFERENCES tenants(tenant_id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_admin_department UNIQUE (user_id, department_id)
);
CREATE INDEX IF NOT EXISTS idx_admin_dept_user ON admin_departments(user_id);
CREATE INDEX IF NOT EXISTS idx_admin_dept_dept ON admin_departments(department_id);

-- 5. Syllabus Management Tables
CREATE TABLE IF NOT EXISTS syllabus_units (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default' REFERENCES tenants(tenant_id),
    course_id BIGINT NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    unit_number INT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    hours_allocated INT DEFAULT 10,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uq_syllabus_course_unit UNIQUE (course_id, unit_number)
);
CREATE INDEX IF NOT EXISTS idx_syllabus_units_course ON syllabus_units(course_id);

CREATE TABLE IF NOT EXISTS study_materials (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default' REFERENCES tenants(tenant_id),
    unit_id BIGINT NOT NULL REFERENCES syllabus_units(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    material_type VARCHAR(50) DEFAULT 'DOCUMENT',
    file_url VARCHAR(500) NOT NULL,
    file_size_bytes BIGINT DEFAULT 0,
    uploaded_by_faculty_id BIGINT REFERENCES faculty(id) ON DELETE SET NULL,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT false
);
CREATE INDEX IF NOT EXISTS idx_study_materials_unit ON study_materials(unit_id);

-- 6. Assignment Management Tables
CREATE TABLE IF NOT EXISTS assignments (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default' REFERENCES tenants(tenant_id),
    course_id BIGINT NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    section_id BIGINT REFERENCES sections(id) ON DELETE SET NULL,
    faculty_id BIGINT NOT NULL REFERENCES faculty(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    attachment_url VARCHAR(500),
    due_date TIMESTAMPTZ NOT NULL,
    max_marks NUMERIC(5,2) NOT NULL DEFAULT 100.00,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED', 'EVALUATED')),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT false
);
CREATE INDEX IF NOT EXISTS idx_assignments_course ON assignments(course_id);
CREATE INDEX IF NOT EXISTS idx_assignments_faculty ON assignments(faculty_id);
CREATE INDEX IF NOT EXISTS idx_assignments_status ON assignments(status);

CREATE TABLE IF NOT EXISTS assignment_submissions (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default' REFERENCES tenants(tenant_id),
    assignment_id BIGINT NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    submission_text TEXT,
    attachment_url VARCHAR(500),
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    marks_obtained NUMERIC(5,2),
    feedback TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN ('SUBMITTED', 'GRADED', 'LATE', 'RESUBMIT_REQUESTED')),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uq_assignment_submission UNIQUE (assignment_id, student_id)
);
CREATE INDEX IF NOT EXISTS idx_assignment_submissions_assign ON assignment_submissions(assignment_id);
CREATE INDEX IF NOT EXISTS idx_assignment_submissions_student ON assignment_submissions(student_id);

-- 7. Online Examination Engine Tables
CREATE TABLE IF NOT EXISTS online_exams (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default' REFERENCES tenants(tenant_id),
    course_id BIGINT NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    section_id BIGINT REFERENCES sections(id) ON DELETE SET NULL,
    faculty_id BIGINT NOT NULL REFERENCES faculty(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    duration_minutes INT NOT NULL DEFAULT 60,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    total_marks NUMERIC(5,2) NOT NULL DEFAULT 100.00,
    pass_marks NUMERIC(5,2) NOT NULL DEFAULT 40.00,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SCHEDULED', 'ACTIVE', 'COMPLETED', 'PUBLISHED')),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT false
);
CREATE INDEX IF NOT EXISTS idx_online_exams_course ON online_exams(course_id);
CREATE INDEX IF NOT EXISTS idx_online_exams_faculty ON online_exams(faculty_id);

CREATE TABLE IF NOT EXISTS online_exam_questions (
    id BIGSERIAL PRIMARY KEY,
    online_exam_id BIGINT NOT NULL REFERENCES online_exams(id) ON DELETE CASCADE,
    question_text TEXT NOT NULL,
    question_type VARCHAR(20) NOT NULL DEFAULT 'MCQ',
    marks NUMERIC(5,2) NOT NULL DEFAULT 1.00,
    order_seq INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_online_exam_questions_exam ON online_exam_questions(online_exam_id);

CREATE TABLE IF NOT EXISTS online_exam_options (
    id BIGSERIAL PRIMARY KEY,
    question_id BIGINT NOT NULL REFERENCES online_exam_questions(id) ON DELETE CASCADE,
    option_text TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT false,
    order_seq INT NOT NULL DEFAULT 1
);
CREATE INDEX IF NOT EXISTS idx_online_exam_options_q ON online_exam_options(question_id);

CREATE TABLE IF NOT EXISTS student_exam_attempts (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default' REFERENCES tenants(tenant_id),
    online_exam_id BIGINT NOT NULL REFERENCES online_exams(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMPTZ,
    score NUMERIC(5,2),
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS' CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'AUTO_SUBMITTED', 'EVALUATED')),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uq_student_exam_attempt UNIQUE (online_exam_id, student_id)
);
CREATE INDEX IF NOT EXISTS idx_student_exam_attempts_exam ON student_exam_attempts(online_exam_id);
CREATE INDEX IF NOT EXISTS idx_student_exam_attempts_student ON student_exam_attempts(student_id);

CREATE TABLE IF NOT EXISTS student_exam_answers (
    id BIGSERIAL PRIMARY KEY,
    attempt_id BIGINT NOT NULL REFERENCES student_exam_attempts(id) ON DELETE CASCADE,
    question_id BIGINT NOT NULL REFERENCES online_exam_questions(id) ON DELETE CASCADE,
    selected_option_id BIGINT REFERENCES online_exam_options(id) ON DELETE SET NULL,
    text_answer TEXT,
    marks_awarded NUMERIC(5,2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_student_exam_answer UNIQUE (attempt_id, question_id)
);
CREATE INDEX IF NOT EXISTS idx_student_exam_answers_attempt ON student_exam_answers(attempt_id);

-- 8. Seed Initial Production Data for Hierarchy & New Modules
DO $$
DECLARE
    v_college_id BIGINT;
    v_dept_id BIGINT;
    v_user_admin_eng_id BIGINT;
    v_role_tenant_admin_id BIGINT;
    v_fac_turing_id BIGINT;
    v_course_cs101_id BIGINT;
    v_sec_a_id BIGINT;
    v_stud_aarav_id BIGINT;
    v_stud_priya_id BIGINT;
    v_unit1_id BIGINT;
    v_unit2_id BIGINT;
    v_asgn_id BIGINT;
    v_exam_id BIGINT;
    v_q1_id BIGINT;
    v_q2_id BIGINT;
    v_q3_id BIGINT;
    v_opt1_id BIGINT;
    v_opt2_id BIGINT;
    v_opt3_id BIGINT;
    v_opt4_id BIGINT;
    v_attempt_id BIGINT;
BEGIN
    SELECT id INTO v_college_id FROM colleges WHERE code = 'CX-ENG';
    SELECT id INTO v_dept_id FROM departments WHERE college_id = v_college_id AND code = 'CSE';
    SELECT id INTO v_user_admin_eng_id FROM users WHERE username = 'admin_eng' OR email = 'admin.eng@college.erp';
    SELECT id INTO v_role_tenant_admin_id FROM roles WHERE name = 'ROLE_TENANT_ADMIN';
    SELECT id INTO v_fac_turing_id FROM faculty WHERE email = 'alan.turing@college.erp';
    SELECT id INTO v_course_cs101_id FROM courses WHERE department_id = v_dept_id AND code = 'CS101';
    SELECT id INTO v_sec_a_id FROM sections WHERE name = 'Section A' LIMIT 1;
    SELECT id INTO v_stud_aarav_id FROM students WHERE enrolment_no = 'ENR-2026-C01-P01-0001';
    SELECT id INTO v_stud_priya_id FROM students WHERE enrolment_no = 'ENR-2026-C01-P01-0002';

    -- 8.1 Assign admin_eng to ROLE_TENANT_ADMIN
    IF v_user_admin_eng_id IS NOT NULL AND v_role_tenant_admin_id IS NOT NULL THEN
        INSERT INTO user_roles (user_id, role_id)
        VALUES (v_user_admin_eng_id, v_role_tenant_admin_id)
        ON CONFLICT DO NOTHING;
    END IF;

    -- 8.2 Scope Admin to CSE Department
    IF v_user_admin_eng_id IS NOT NULL AND v_dept_id IS NOT NULL THEN
        INSERT INTO admin_departments (user_id, department_id)
        VALUES (v_user_admin_eng_id, v_dept_id)
        ON CONFLICT (user_id, department_id) DO NOTHING;
    END IF;

    -- 8.3 Seed Syllabus Units for CS101
    IF v_course_cs101_id IS NOT NULL THEN
        INSERT INTO syllabus_units (course_id, unit_number, title, description, hours_allocated)
        VALUES (v_course_cs101_id, 1, 'Unit 1: Linear Data Structures & Algorithm Complexity', 'Abstract Data Types, Big-O Notation, Arrays, Linked Lists, Stacks and Queues with dynamic resizing.', 12)
        ON CONFLICT (course_id, unit_number) DO UPDATE SET title = EXCLUDED.title
        RETURNING id INTO v_unit1_id;

        IF v_unit1_id IS NULL THEN
            SELECT id INTO v_unit1_id FROM syllabus_units WHERE course_id = v_course_cs101_id AND unit_number = 1;
        END IF;

        INSERT INTO syllabus_units (course_id, unit_number, title, description, hours_allocated)
        VALUES (v_course_cs101_id, 2, 'Unit 2: Trees & Balanced Search Structures', 'Binary Trees, BST operations, AVL Tree rotations, Red-Black Trees, and B-Trees with heap-sort.', 14)
        ON CONFLICT (course_id, unit_number) DO UPDATE SET title = EXCLUDED.title
        RETURNING id INTO v_unit2_id;

        IF v_unit2_id IS NULL THEN
            SELECT id INTO v_unit2_id FROM syllabus_units WHERE course_id = v_course_cs101_id AND unit_number = 2;
        END IF;

        -- Seed Study Materials
        IF v_unit1_id IS NOT NULL THEN
            INSERT INTO study_materials (unit_id, title, material_type, file_url, file_size_bytes, uploaded_by_faculty_id)
            VALUES (v_unit1_id, 'CS101 Unit 1 Lecture Notes & Recurrence Relations.pdf', 'DOCUMENT', '/documents/cs101_unit1_notes.pdf', 2485760, v_fac_turing_id)
            ON CONFLICT DO NOTHING;
        END IF;
    END IF;

    -- 8.4 Seed Assignments
    IF v_course_cs101_id IS NOT NULL AND v_fac_turing_id IS NOT NULL THEN
        INSERT INTO assignments (
            course_id, section_id, faculty_id, title, description, due_date, max_marks, status
        ) VALUES (
            v_course_cs101_id, v_sec_a_id, v_fac_turing_id,
            'Assignment 1: Self-Balancing AVL Tree Implementation',
            'Implement an AVL tree with insertion, deletion, and rotation operations. Measure performance against standard BSTs on sorted inputs.',
            CURRENT_TIMESTAMP + INTERVAL '7 days',
            100.00,
            'PUBLISHED'
        ) RETURNING id INTO v_asgn_id;

        -- Seed Submissions
        IF v_asgn_id IS NOT NULL AND v_stud_aarav_id IS NOT NULL THEN
            INSERT INTO assignment_submissions (
                assignment_id, student_id, submission_text, marks_obtained, feedback, status
            ) VALUES (
                v_asgn_id, v_stud_aarav_id,
                'Implemented AVL rotations in C++ with memory leak checks using Valgrind. Benchmark plots attached.',
                94.50,
                'Excellent implementation of double rotations and clean pointer manipulation.',
                'GRADED'
            ) ON CONFLICT (assignment_id, student_id) DO NOTHING;
        END IF;

        IF v_asgn_id IS NOT NULL AND v_stud_priya_id IS NOT NULL THEN
            INSERT INTO assignment_submissions (
                assignment_id, student_id, submission_text, marks_obtained, feedback, status
            ) VALUES (
                v_asgn_id, v_stud_priya_id,
                'Java solution using recursive rebalance methods with comprehensive unit tests for right-left and left-right rotation cases.',
                NULL,
                NULL,
                'SUBMITTED'
            ) ON CONFLICT (assignment_id, student_id) DO NOTHING;
        END IF;
    END IF;

    -- 8.5 Seed Online Exam & Questions
    IF v_course_cs101_id IS NOT NULL AND v_fac_turing_id IS NOT NULL THEN
        INSERT INTO online_exams (
            course_id, section_id, faculty_id, title, description,
            duration_minutes, start_time, end_time, total_marks, pass_marks, status
        ) VALUES (
            v_course_cs101_id, v_sec_a_id, v_fac_turing_id,
            'Mid-Semester Online Assessment: Algorithms & Asymptotics',
            'Comprehensive timed quiz testing data structure fundamentals, tree depths, and graph traversals.',
            45,
            CURRENT_TIMESTAMP - INTERVAL '1 hour',
            CURRENT_TIMESTAMP + INTERVAL '2 days',
            30.00,
            12.00,
            'ACTIVE'
        ) RETURNING id INTO v_exam_id;

        IF v_exam_id IS NOT NULL THEN
            -- Question 1
            INSERT INTO online_exam_questions (online_exam_id, question_text, question_type, marks, order_seq)
            VALUES (v_exam_id, 'What is the worst-case time complexity of searching an element in a balanced AVL tree with N nodes?', 'MCQ', 10.00, 1)
            RETURNING id INTO v_q1_id;

            IF v_q1_id IS NOT NULL THEN
                INSERT INTO online_exam_options (question_id, option_text, is_correct, order_seq) VALUES
                    (v_q1_id, 'O(1)', false, 1),
                    (v_q1_id, 'O(log N)', true, 2),
                    (v_q1_id, 'O(N)', false, 3),
                    (v_q1_id, 'O(N log N)', false, 4);
            END IF;

            -- Question 2
            INSERT INTO online_exam_questions (online_exam_id, question_text, question_type, marks, order_seq)
            VALUES (v_exam_id, 'Which of the following data structures is typically used to implement Breadth-First Search (BFS)?', 'MCQ', 10.00, 2)
            RETURNING id INTO v_q2_id;

            IF v_q2_id IS NOT NULL THEN
                INSERT INTO online_exam_options (question_id, option_text, is_correct, order_seq) VALUES
                    (v_q2_id, 'Stack', false, 1),
                    (v_q2_id, 'Priority Queue', false, 2),
                    (v_q2_id, 'FIFO Queue', true, 3),
                    (v_q2_id, 'Hash Table', false, 4);
            END IF;

            -- Question 3
            INSERT INTO online_exam_questions (online_exam_id, question_text, question_type, marks, order_seq)
            VALUES (v_exam_id, 'What is the balance factor constraint for any node in an AVL tree?', 'MCQ', 10.00, 3)
            RETURNING id INTO v_q3_id;

            IF v_q3_id IS NOT NULL THEN
                INSERT INTO online_exam_options (question_id, option_text, is_correct, order_seq) VALUES
                    (v_q3_id, '-1, 0, or +1', true, 1),
                    (v_q3_id, 'Strictly 0', false, 2),
                    (v_q3_id, '-2 to +2', false, 3),
                    (v_q3_id, 'Greater than 1', false, 4);
            END IF;

            -- Seed Attempt for Aarav
            IF v_stud_aarav_id IS NOT NULL THEN
                INSERT INTO student_exam_attempts (
                    online_exam_id, student_id, started_at, submitted_at, score, status
                ) VALUES (
                    v_exam_id, v_stud_aarav_id,
                    CURRENT_TIMESTAMP - INTERVAL '30 minutes',
                    CURRENT_TIMESTAMP - INTERVAL '5 minutes',
                    30.00,
                    'EVALUATED'
                ) ON CONFLICT (online_exam_id, student_id) DO NOTHING;
            END IF;
        END IF;
    END IF;

END $$;
