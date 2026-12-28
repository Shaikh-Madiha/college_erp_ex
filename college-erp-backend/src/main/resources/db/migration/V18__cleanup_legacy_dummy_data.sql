-- ==============================================================================
-- College ERP Database Schema - V18 Cleanup Legacy Dummy Users, Faculty & Students
-- Database: PostgreSQL 16
-- Scope:
--   Safely remove legacy seeded dummy accounts (admin_eng, admin_med,
--   faculty_cse, student_cse, john deo), dummy faculty (FAC-CX-001..003),
--   and dummy student records while preserving:
--     - Super Admin account (admin@college.erp)
--     - RBAC roles, permissions, role_permissions
--     - Tenants, Colleges, Campuses, Departments, Programs, Academic Years
--     - All V17 Gujarat university/institute/department/program master data
-- ==============================================================================

-- 1. Remove attendance sessions owned by legacy dummy faculty (RESTRICT FK)
DELETE FROM attendance_sessions
WHERE faculty_id IN (
    SELECT id FROM faculty
    WHERE employee_id IN ('FAC-CX-001', 'FAC-CX-002', 'FAC-CX-003')
       OR email IN (
           'alan.turing@college.erp',
           'ada.lovelace@college.erp',
           'grace.hopper@college.erp'
       )
);

-- 2. Remove legacy dummy student records (cascades to enrollments, marks, dues, payments, submissions, attempts)
DELETE FROM students
WHERE enrolment_no IN (
    'ENR-2026-C01-P01-0001',
    'ENR-2026-C01-P01-0002',
    'ENR-2026-C01-P01-0003',
    'ENR-2026-C01-P01-0004',
    'ENR-2026-C01-P01-0005',
    'ENR-2026-CX-MED-0006'
)
OR email IN (
    'aarav.sharma@college.erp',
    'priya.patel@college.erp',
    'rohan.verma@college.erp',
    'sneha.k@college.erp',
    'vikram.m@college.erp',
    'johndeo@college.erp'
);

-- 3. Remove legacy dummy faculty records (cascades to allocations, assignments, online_exams)
DELETE FROM faculty
WHERE employee_id IN ('FAC-CX-001', 'FAC-CX-002', 'FAC-CX-003')
   OR email IN (
       'alan.turing@college.erp',
       'ada.lovelace@college.erp',
       'grace.hopper@college.erp'
   );

-- 4. Detach notices created by legacy dummy users (NO ACTION FK)
UPDATE notices
SET created_by_user_id = NULL
WHERE created_by_user_id IN (
    SELECT id FROM users
    WHERE email IN (
        'admin.eng@college.erp',
        'admin.med@college.erp',
        'faculty.cse@college.erp',
        'student.cse@college.erp',
        'johndeo@college.erp'
    )
    AND email <> 'admin@college.erp'
);

-- 5. Remove legacy dummy user accounts (never deletes ROLE_SUPER_ADMIN admin@college.erp)
DELETE FROM users
WHERE email IN (
    'admin.eng@college.erp',
    'admin.med@college.erp',
    'faculty.cse@college.erp',
    'student.cse@college.erp',
    'johndeo@college.erp'
)
AND email <> 'admin@college.erp';
