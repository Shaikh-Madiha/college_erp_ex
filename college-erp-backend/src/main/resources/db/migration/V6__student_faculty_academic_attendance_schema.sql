-- ==============================================================================
-- College ERP Database Schema - V6 Sprint 2 Core Academic Operations
-- Database: PostgreSQL 16
-- Scope: Students, Student Documents, Faculty, Academic Courses,
--        Faculty Allocations, Attendance Sessions & Records, Shortage Tracking
-- ==============================================================================

-- 1. Students Table
CREATE TABLE IF NOT EXISTS students (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    enrolment_no VARCHAR(50) NOT NULL UNIQUE,
    roll_number VARCHAR(50),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100),
    email VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20),
    dob DATE,
    gender VARCHAR(20),
    blood_group VARCHAR(10),
    admission_date DATE NOT NULL,
    program_id BIGINT NOT NULL REFERENCES programs(id) ON DELETE RESTRICT,
    branch_id BIGINT REFERENCES branches(id) ON DELETE SET NULL,
    current_semester INT NOT NULL DEFAULT 1,
    section_id BIGINT REFERENCES sections(id) ON DELETE SET NULL,
    academic_year_id BIGINT REFERENCES academic_years(id) ON DELETE SET NULL,
    category VARCHAR(50) DEFAULT 'GENERAL',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    guardian_name VARCHAR(150),
    guardian_phone VARCHAR(20),
    guardian_email VARCHAR(255),
    guardian_relation VARCHAR(50),
    emergency_contact VARCHAR(20),
    address TEXT,
    photo_url VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_students_college_id ON students(college_id);
CREATE INDEX IF NOT EXISTS idx_students_program_id ON students(program_id);
CREATE INDEX IF NOT EXISTS idx_students_section_id ON students(section_id);
CREATE INDEX IF NOT EXISTS idx_students_enrolment ON students(enrolment_no);
CREATE INDEX IF NOT EXISTS idx_students_status ON students(status);

-- 2. Student Documents Table
CREATE TABLE IF NOT EXISTS student_documents (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    document_type VARCHAR(50) NOT NULL,
    document_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(500) NOT NULL,
    file_size BIGINT,
    content_type VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_student_docs_student_id ON student_documents(student_id);

-- 3. Faculty Table
CREATE TABLE IF NOT EXISTS faculty (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    employee_id VARCHAR(50) NOT NULL UNIQUE,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100),
    email VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20),
    department_id BIGINT NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    designation VARCHAR(100) NOT NULL,
    qualification VARCHAR(100),
    specialization VARCHAR(200),
    joining_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_faculty_college_id ON faculty(college_id);
CREATE INDEX IF NOT EXISTS idx_faculty_department_id ON faculty(department_id);
CREATE INDEX IF NOT EXISTS idx_faculty_employee_id ON faculty(employee_id);

-- 4. Academic Courses / Subject Catalog Table
CREATE TABLE IF NOT EXISTS courses (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    department_id BIGINT NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    program_id BIGINT REFERENCES programs(id) ON DELETE SET NULL,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    credits INT NOT NULL DEFAULT 3,
    course_type VARCHAR(30) NOT NULL DEFAULT 'THEORY',
    semester_number INT NOT NULL DEFAULT 1,
    syllabus TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_course_dept_code UNIQUE (department_id, code)
);

CREATE INDEX IF NOT EXISTS idx_courses_department_id ON courses(department_id);
CREATE INDEX IF NOT EXISTS idx_courses_program_id ON courses(program_id);

-- 5. Faculty Course Allocation Table
CREATE TABLE IF NOT EXISTS faculty_course_allocations (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    faculty_id BIGINT NOT NULL REFERENCES faculty(id) ON DELETE CASCADE,
    course_id BIGINT NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    section_id BIGINT REFERENCES sections(id) ON DELETE SET NULL,
    academic_year_id BIGINT REFERENCES academic_years(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_faculty_course_section_year UNIQUE (faculty_id, course_id, section_id, academic_year_id)
);

CREATE INDEX IF NOT EXISTS idx_allocations_faculty ON faculty_course_allocations(faculty_id);
CREATE INDEX IF NOT EXISTS idx_allocations_course ON faculty_course_allocations(course_id);

-- 6. Attendance Sessions Table
CREATE TABLE IF NOT EXISTS attendance_sessions (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    course_id BIGINT NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    section_id BIGINT NOT NULL REFERENCES sections(id) ON DELETE CASCADE,
    faculty_id BIGINT NOT NULL REFERENCES faculty(id) ON DELETE RESTRICT,
    room_id BIGINT REFERENCES rooms(id) ON DELETE SET NULL,
    session_date DATE NOT NULL,
    period_number INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    topic VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_attendance_session UNIQUE (course_id, section_id, session_date, period_number)
);

CREATE INDEX IF NOT EXISTS idx_sessions_course_section ON attendance_sessions(course_id, section_id);
CREATE INDEX IF NOT EXISTS idx_sessions_date ON attendance_sessions(session_date);

-- 7. Attendance Records Table (with Optimistic Locking)
CREATE TABLE IF NOT EXISTS attendance_records (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    session_id BIGINT NOT NULL REFERENCES attendance_sessions(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL DEFAULT 'PRESENT',
    remarks VARCHAR(255),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_attendance_session_student UNIQUE (session_id, student_id)
);

CREATE INDEX IF NOT EXISTS idx_records_session_id ON attendance_records(session_id);
CREATE INDEX IF NOT EXISTS idx_records_student_id ON attendance_records(student_id);

-- 8. Granular Permissions for Sprint 2
INSERT INTO permissions (name, module, description) VALUES
    ('STUDENT_READ', 'STUDENT', 'View student directories, profiles, and enrollments'),
    ('STUDENT_WRITE', 'STUDENT', 'Register, update, and manage student lifecycle records'),
    ('FACULTY_READ', 'FACULTY', 'View faculty profiles and departmental staff listings'),
    ('FACULTY_WRITE', 'FACULTY', 'Register and manage faculty profiles and allocations'),
    ('ATTENDANCE_READ', 'ATTENDANCE', 'View attendance sessions, reports, and shortage statistics'),
    ('ATTENDANCE_WRITE', 'ATTENDANCE', 'Conduct high-speed period-wise attendance marking')
ON CONFLICT (name) DO NOTHING;

-- Grant all to SUPER_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_SUPER_ADMIN'
  AND p.name IN (
    'STUDENT_READ', 'STUDENT_WRITE',
    'FACULTY_READ', 'FACULTY_WRITE',
    'ATTENDANCE_READ', 'ATTENDANCE_WRITE'
  )
ON CONFLICT DO NOTHING;

-- Grant all to ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_ADMIN'
  AND p.name IN (
    'STUDENT_READ', 'STUDENT_WRITE',
    'FACULTY_READ', 'FACULTY_WRITE',
    'ATTENDANCE_READ', 'ATTENDANCE_WRITE'
  )
ON CONFLICT DO NOTHING;

-- Grant Faculty permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_FACULTY'
  AND p.name IN (
    'STUDENT_READ',
    'FACULTY_READ',
    'ATTENDANCE_READ', 'ATTENDANCE_WRITE'
  )
ON CONFLICT DO NOTHING;

-- Grant Student read-only permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_STUDENT'
  AND p.name IN (
    'STUDENT_READ',
    'ATTENDANCE_READ'
  )
ON CONFLICT DO NOTHING;
