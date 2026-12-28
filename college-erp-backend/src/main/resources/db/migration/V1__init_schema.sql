-- ==============================================================================
-- College ERP Database Schema - V1 Initial Baseline Migration
-- Database: PostgreSQL 16
-- Scope: Auth & Access Control, Unified Users, Institution Master Data
-- Standard: Snake_case, UUID public IDs, BigInt internal PKs, Audited, Soft-Delete
-- ==============================================================================

-- 1. Enable Cryptographic Functions for UUID Generation
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ==============================================================================
-- AUTH & ACCESS CONTROL TABLES
-- ==============================================================================

-- 2. Roles Table
CREATE TABLE IF NOT EXISTS roles (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_roles_name ON roles(name);
CREATE INDEX IF NOT EXISTS idx_roles_tenant_deleted ON roles(tenant_id, is_deleted);

-- 3. Permissions Table
CREATE TABLE IF NOT EXISTS permissions (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    name VARCHAR(100) NOT NULL UNIQUE,
    module VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_permissions_module ON permissions(module);
CREATE INDEX IF NOT EXISTS idx_permissions_tenant_deleted ON permissions(tenant_id, is_deleted);

-- 4. Role Permissions Mapping Table
CREATE TABLE IF NOT EXISTS role_permissions (
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE INDEX IF NOT EXISTS idx_role_permissions_perm_id ON role_permissions(permission_id);

-- 5. Users Table
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100),
    phone_number VARCHAR(20),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_tenant_deleted ON users(tenant_id, is_deleted);

-- 6. User Roles Mapping Table
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE INDEX IF NOT EXISTS idx_user_roles_role_id ON user_roles(role_id);

-- 7. Refresh Tokens Table (Rotating Refresh Token Strategy)
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    device_info VARCHAR(255),
    ip_address VARCHAR(45),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires ON refresh_tokens(expires_at);

-- 8. Login History Audit Table
CREATE TABLE IF NOT EXISTS login_history (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    username_attempted VARCHAR(100) NOT NULL,
    ip_address VARCHAR(45),
    user_agent VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_login_history_user_id ON login_history(user_id);
CREATE INDEX IF NOT EXISTS idx_login_history_attempted ON login_history(attempted_at);

-- ==============================================================================
-- INSTITUTION MASTER TABLES
-- ==============================================================================

-- 9. Colleges / Institutions Table
CREATE TABLE IF NOT EXISTS colleges (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    address TEXT,
    email VARCHAR(255),
    phone VARCHAR(20),
    website VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_colleges_code ON colleges(code);
CREATE INDEX IF NOT EXISTS idx_colleges_tenant_deleted ON colleges(tenant_id, is_deleted);

-- 10. Campuses Table
CREATE TABLE IF NOT EXISTS campuses (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    location VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_campuses_college_id ON campuses(college_id);

-- 11. Departments Table
CREATE TABLE IF NOT EXISTS departments (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    hod_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_department_college_code UNIQUE (college_id, code)
);

CREATE INDEX IF NOT EXISTS idx_departments_college_id ON departments(college_id);

-- 12. Programs / Degrees Table
CREATE TABLE IF NOT EXISTS programs (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    department_id BIGINT NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    degree_type VARCHAR(50) NOT NULL, -- e.g. UNDERGRADUATE, POSTGRADUATE
    duration_years INT NOT NULL DEFAULT 4,
    total_semesters INT NOT NULL DEFAULT 8,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_program_department_code UNIQUE (department_id, code)
);

CREATE INDEX IF NOT EXISTS idx_programs_department_id ON programs(department_id);

-- 13. Branches / Specializations Table
CREATE TABLE IF NOT EXISTS branches (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    program_id BIGINT NOT NULL REFERENCES programs(id) ON DELETE CASCADE,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_branch_program_code UNIQUE (program_id, code)
);

CREATE INDEX IF NOT EXISTS idx_branches_program_id ON branches(program_id);

-- 14. Academic Years Table
CREATE TABLE IF NOT EXISTS academic_years (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    year_name VARCHAR(50) NOT NULL UNIQUE, -- e.g. '2026-2027'
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_current BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 15. Semesters Table
CREATE TABLE IF NOT EXISTS semesters (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    program_id BIGINT NOT NULL REFERENCES programs(id) ON DELETE CASCADE,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    semester_number INT NOT NULL,
    term_type VARCHAR(20) NOT NULL, -- ODD, EVEN, SUMMER
    start_date DATE,
    end_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_semester_program_year_num UNIQUE (program_id, academic_year_id, semester_number)
);

CREATE INDEX IF NOT EXISTS idx_semesters_program_id ON semesters(program_id);
CREATE INDEX IF NOT EXISTS idx_semesters_academic_year_id ON semesters(academic_year_id);

-- 16. Sections Table
CREATE TABLE IF NOT EXISTS sections (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    semester_id BIGINT NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    name VARCHAR(50) NOT NULL, -- 'Section A', 'Section B'
    capacity INT NOT NULL DEFAULT 60,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_section_semester_name UNIQUE (semester_id, name)
);

CREATE INDEX IF NOT EXISTS idx_sections_semester_id ON sections(semester_id);

-- 17. Classrooms & Labs (Rooms Table)
CREATE TABLE IF NOT EXISTS rooms (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    room_number VARCHAR(50) NOT NULL,
    building VARCHAR(100),
    capacity INT NOT NULL DEFAULT 60,
    room_type VARCHAR(50) NOT NULL DEFAULT 'CLASSROOM',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_room_college_number UNIQUE (college_id, room_number)
);

CREATE INDEX IF NOT EXISTS idx_rooms_college_id ON rooms(college_id);

-- ==============================================================================
-- INITIAL SEED DATA
-- ==============================================================================

-- Seed Default System Roles
INSERT INTO roles (name, description) VALUES
    ('ROLE_SUPER_ADMIN', 'Platform Super Administrator with complete system authority'),
    ('ROLE_ADMIN', 'Institutional Administrator for college operations'),
    ('ROLE_FACULTY', 'Teaching staff, professors and department instructors'),
    ('ROLE_STUDENT', 'Enrolled college student'),
    ('ROLE_PARENT', 'Student parent or legal guardian')
ON CONFLICT (name) DO NOTHING;

-- Seed Default Permissions
INSERT INTO permissions (name, module, description) VALUES
    ('ALL_PRIVILEGES', 'SYSTEM', 'Super administrator unrestricted permissions'),
    ('SYSTEM_ADMIN', 'SYSTEM', 'Access to system settings and tenant configurations'),
    ('STUDENT_READ', 'STUDENT', 'View student directories and profiles'),
    ('STUDENT_WRITE', 'STUDENT', 'Create, update and manage student profiles'),
    ('FACULTY_READ', 'FACULTY', 'View faculty profiles and workloads'),
    ('FACULTY_WRITE', 'FACULTY', 'Manage faculty allocations and assignments'),
    ('ATTENDANCE_READ', 'ATTENDANCE', 'View period and daily attendance statistics'),
    ('ATTENDANCE_WRITE', 'ATTENDANCE', 'Mark and modify period-wise student attendance'),
    ('EXAM_READ', 'EXAM', 'View examination schedules and grades'),
    ('EXAM_WRITE', 'EXAM', 'Enter exam marks and compute SGPA/CGPA'),
    ('FEES_READ', 'FEES', 'View fee structures and student dues ledgers'),
    ('FEES_WRITE', 'FEES', 'Create fee bills, collect payments, and issue receipts')
ON CONFLICT (name) DO NOTHING;

-- Link ROLE_SUPER_ADMIN with ALL_PRIVILEGES
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_SUPER_ADMIN'
ON CONFLICT DO NOTHING;

-- Seed Default Super Administrator (Admin@123456)
-- Password hash: BCrypt work factor 12 for "Admin@123456"
INSERT INTO users (
    username, email, password_hash, first_name, last_name, phone_number, status
) VALUES (
    'admin',
    'admin@college.erp',
    '$2a$12$oG1WJTWfvrISDRfoMSolvu7WssoJLg9112nCFXE/5rtSW/tHGZiGm',
    'System',
    'Administrator',
    '+91-9876543210',
    'ACTIVE'
) ON CONFLICT (email) DO NOTHING;

-- Assign ROLE_SUPER_ADMIN to Super Administrator
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.email = 'admin@college.erp' AND r.name = 'ROLE_SUPER_ADMIN'
ON CONFLICT DO NOTHING;

-- Seed Default College & Core Department
INSERT INTO colleges (code, name, address, email, phone, website)
VALUES (
    'CX-ENG',
    'Code-X College of Engineering & Technology',
    '101 University Boulevard, Academic City',
    'info@college.erp',
    '+91-80-12345678',
    'https://college.erp'
) ON CONFLICT (code) DO NOTHING;

INSERT INTO departments (college_id, code, name)
SELECT c.id, 'CSE', 'Department of Computer Science and Engineering'
FROM colleges c WHERE c.code = 'CX-ENG'
ON CONFLICT DO NOTHING;
