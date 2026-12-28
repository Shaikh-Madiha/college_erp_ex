-- ==============================================================================
-- College ERP Database Schema - V7 Sprint 3 Revenue & Examination Systems
-- Database: PostgreSQL 16
-- Scope: Fee Heads, Fee Structures, Student Fee Dues, Fee Payments & Receipts,
--        Exam Terms, Course Exams, Student Marks, SGPA/CGPA Records
-- ==============================================================================

-- 1. Fee Heads Table (Categories of fees: Tuition, Exam, Lab, Library, etc.)
CREATE TABLE IF NOT EXISTS fee_heads (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_fee_head_college_code UNIQUE (college_id, code)
);

CREATE INDEX IF NOT EXISTS idx_fee_heads_college ON fee_heads(college_id);

-- 2. Fee Structures Table (Per program, academic year, and semester)
CREATE TABLE IF NOT EXISTS fee_structures (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    program_id BIGINT NOT NULL REFERENCES programs(id) ON DELETE CASCADE,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    semester_number INT NOT NULL DEFAULT 1,
    name VARCHAR(150) NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    due_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_fee_structure_prog_year_sem UNIQUE (college_id, program_id, academic_year_id, semester_number)
);

CREATE INDEX IF NOT EXISTS idx_fee_structures_college ON fee_structures(college_id);
CREATE INDEX IF NOT EXISTS idx_fee_structures_prog ON fee_structures(program_id);

-- 3. Fee Structure Items Table (Line items under each fee structure)
CREATE TABLE IF NOT EXISTS fee_structure_items (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    fee_structure_id BIGINT NOT NULL REFERENCES fee_structures(id) ON DELETE CASCADE,
    fee_head_id BIGINT NOT NULL REFERENCES fee_heads(id) ON DELETE RESTRICT,
    amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_fee_structure_item UNIQUE (fee_structure_id, fee_head_id)
);

CREATE INDEX IF NOT EXISTS idx_fee_items_structure ON fee_structure_items(fee_structure_id);

-- 4. Student Fee Dues Ledger Table
CREATE TABLE IF NOT EXISTS student_fee_dues (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    fee_structure_id BIGINT NOT NULL REFERENCES fee_structures(id) ON DELETE RESTRICT,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    semester_number INT NOT NULL DEFAULT 1,
    total_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    paid_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    due_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, PARTIAL, PAID, OVERDUE
    due_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_student_fee_structure UNIQUE (student_id, fee_structure_id)
);

CREATE INDEX IF NOT EXISTS idx_student_fee_dues_student ON student_fee_dues(student_id);
CREATE INDEX IF NOT EXISTS idx_student_fee_dues_status ON student_fee_dues(status);

-- 5. Fee Payments Table (Transaction records with receipt numbers)
CREATE TABLE IF NOT EXISTS fee_payments (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    student_fee_due_id BIGINT NOT NULL REFERENCES student_fee_dues(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    receipt_number VARCHAR(100) NOT NULL UNIQUE,
    amount_paid NUMERIC(12, 2) NOT NULL,
    payment_date TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payment_mode VARCHAR(30) NOT NULL DEFAULT 'ONLINE', -- CASH, UPI, CARD, NET_BANKING, DEMAND_DRAFT, ONLINE
    transaction_reference VARCHAR(100),
    status VARCHAR(30) NOT NULL DEFAULT 'SUCCESS', -- SUCCESS, FAILED, REFUNDED
    remarks VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_fee_payments_due ON fee_payments(student_fee_due_id);
CREATE INDEX IF NOT EXISTS idx_fee_payments_student ON fee_payments(student_id);
CREATE INDEX IF NOT EXISTS idx_fee_payments_receipt ON fee_payments(receipt_number);

-- 6. Exam Terms Table (Mid-Term, End-Term, Practical, Internal)
CREATE TABLE IF NOT EXISTS exam_terms (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    college_id BIGINT NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    name VARCHAR(150) NOT NULL,
    term_type VARCHAR(50) NOT NULL DEFAULT 'END_TERM', -- INTERNAL, MID_TERM, END_TERM, PRACTICAL
    start_date DATE,
    end_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED', -- SCHEDULED, ONGOING, COMPLETED, PUBLISHED
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_exam_terms_college ON exam_terms(college_id);
CREATE INDEX IF NOT EXISTS idx_exam_terms_year ON exam_terms(academic_year_id);

-- 7. Course Exams Table (Specific exam for a course within an exam term)
CREATE TABLE IF NOT EXISTS course_exams (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    exam_term_id BIGINT NOT NULL REFERENCES exam_terms(id) ON DELETE CASCADE,
    course_id BIGINT NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    max_marks INT NOT NULL DEFAULT 100,
    passing_marks INT NOT NULL DEFAULT 40,
    exam_date DATE,
    weightage INT NOT NULL DEFAULT 100,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_course_exam_term UNIQUE (exam_term_id, course_id)
);

CREATE INDEX IF NOT EXISTS idx_course_exams_term ON course_exams(exam_term_id);
CREATE INDEX IF NOT EXISTS idx_course_exams_course ON course_exams(course_id);

-- 8. Student Exam Marks Table (With automatic grade point & letter mapping)
CREATE TABLE IF NOT EXISTS student_exam_marks (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    course_exam_id BIGINT NOT NULL REFERENCES course_exams(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    marks_obtained NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    is_absent BOOLEAN NOT NULL DEFAULT FALSE,
    moderated_marks NUMERIC(5, 2),
    grade_point INT NOT NULL DEFAULT 0,
    grade_letter VARCHAR(10) NOT NULL DEFAULT 'F', -- O, A+, A, B+, B, C, F, AB
    remarks VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_student_course_exam UNIQUE (course_exam_id, student_id)
);

CREATE INDEX IF NOT EXISTS idx_student_marks_exam ON student_exam_marks(course_exam_id);
CREATE INDEX IF NOT EXISTS idx_student_marks_student ON student_exam_marks(student_id);

-- 9. Student SGPA / CGPA Summary Records Table
CREATE TABLE IF NOT EXISTS student_sgpa_records (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    program_id BIGINT NOT NULL REFERENCES programs(id) ON DELETE RESTRICT,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    semester_number INT NOT NULL DEFAULT 1,
    total_credits INT NOT NULL DEFAULT 0,
    earned_credits INT NOT NULL DEFAULT 0,
    sgpa NUMERIC(4, 2) NOT NULL DEFAULT 0.00,
    cgpa NUMERIC(4, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'PASS', -- PASS, FAIL, PROMOTED, WITHHELD
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_student_sgpa_sem UNIQUE (student_id, academic_year_id, semester_number)
);

CREATE INDEX IF NOT EXISTS idx_sgpa_student ON student_sgpa_records(student_id);
CREATE INDEX IF NOT EXISTS idx_sgpa_sem ON student_sgpa_records(semester_number);

-- 10. Granular Permissions for Sprint 3 (Fees & Examination)
INSERT INTO permissions (name, module, description) VALUES
    ('FEE_READ', 'FEES', 'View fee structures, student dues ledger, and payment receipts'),
    ('FEE_WRITE', 'FEES', 'Create fee structures, collect fees, and issue payment receipts'),
    ('EXAM_READ', 'EXAM', 'View exam schedules, student marks, and semester grade sheets'),
    ('EXAM_WRITE', 'EXAM', 'Schedule exams, enter/moderate marks, and trigger SGPA computation')
ON CONFLICT (name) DO NOTHING;

-- Grant permissions to SUPER_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_SUPER_ADMIN'
  AND p.name IN ('FEE_READ', 'FEE_WRITE', 'EXAM_READ', 'EXAM_WRITE')
ON CONFLICT DO NOTHING;

-- Grant permissions to ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_ADMIN'
  AND p.name IN ('FEE_READ', 'FEE_WRITE', 'EXAM_READ', 'EXAM_WRITE')
ON CONFLICT DO NOTHING;

-- Grant permissions to FACULTY
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_FACULTY'
  AND p.name IN ('EXAM_READ', 'EXAM_WRITE')
ON CONFLICT DO NOTHING;

-- Grant permissions to STUDENT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_STUDENT'
  AND p.name IN ('FEE_READ', 'EXAM_READ')
ON CONFLICT DO NOTHING;
