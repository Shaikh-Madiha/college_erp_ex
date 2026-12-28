-- ==============================================================================
-- College ERP Database Schema - V5 Granular Permissions for Courses & Sections
-- Database: PostgreSQL 16
-- Scope: Course and Section Permissions & Role Mapping Expansion
-- ==============================================================================

-- 1. Insert Granular Permissions for Courses and Sections
INSERT INTO permissions (name, module, description) VALUES
    ('COURSE_READ', 'ACADEMIC', 'View academic courses, curriculum and degree programs'),
    ('COURSE_WRITE', 'ACADEMIC', 'Create, configure and manage academic courses'),
    ('SECTION_READ', 'ACADEMIC', 'View student cohort sections, schedules and quotas'),
    ('SECTION_WRITE', 'ACADEMIC', 'Create, update and manage student sections')
ON CONFLICT (name) DO NOTHING;

-- 2. Link Permissions to ROLE_SUPER_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_SUPER_ADMIN'
  AND p.name IN (
    'COURSE_READ', 'COURSE_WRITE',
    'SECTION_READ', 'SECTION_WRITE'
  )
ON CONFLICT DO NOTHING;

-- 3. Link Permissions to ROLE_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_ADMIN'
  AND p.name IN (
    'COURSE_READ', 'COURSE_WRITE',
    'SECTION_READ', 'SECTION_WRITE'
  )
ON CONFLICT DO NOTHING;

-- 4. Link Read Permissions to ROLE_FACULTY
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_FACULTY'
  AND p.name IN (
    'COURSE_READ',
    'SECTION_READ'
  )
ON CONFLICT DO NOTHING;

-- 5. Link Read Permissions to ROLE_STUDENT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_STUDENT'
  AND p.name IN (
    'COURSE_READ',
    'SECTION_READ'
  )
ON CONFLICT DO NOTHING;
