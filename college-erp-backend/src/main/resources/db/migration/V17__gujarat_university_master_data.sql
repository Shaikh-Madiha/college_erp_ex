-- ==============================================================================
-- College ERP Database Schema - V17 Gujarat University & Master Data
-- Database: PostgreSQL 16
-- Scope:
--   1. Create global `universities` master table (no tenant_id; separate from Tenants)
--   2. Extend `colleges` with nullable university affiliation & location metadata
--   3. Idempotently seed 17 verified Gujarat universities
--   4. Idempotently seed 5 verified Gujarat affiliated/constituent institutes
--      under the existing 'default' tenant (zero new tenants created)
--   5. Seed verified departments and programs for those 5 institutes
-- ==============================================================================

-- 1. Global Universities Master Table (deliberately NOT tenant-scoped)
CREATE TABLE IF NOT EXISTS universities (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    university_name VARCHAR(255) NOT NULL,
    university_code VARCHAR(50) NOT NULL UNIQUE,
    state VARCHAR(100) NOT NULL DEFAULT 'Gujarat',
    district VARCHAR(100) NOT NULL,
    university_type VARCHAR(20) NOT NULL
        CHECK (university_type IN ('STATE', 'CENTRAL', 'PRIVATE', 'DEEMED')),
    website VARCHAR(255),
    source_url VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_universities_code ON universities(university_code);
CREATE INDEX IF NOT EXISTS idx_universities_state_type ON universities(state, university_type);

-- 2. Extend existing colleges table with affiliation and location columns
ALTER TABLE colleges
    ADD COLUMN IF NOT EXISTS university_id BIGINT REFERENCES universities(id) ON DELETE RESTRICT,
    ADD COLUMN IF NOT EXISTS district VARCHAR(100),
    ADD COLUMN IF NOT EXISTS city VARCHAR(100),
    ADD COLUMN IF NOT EXISTS institution_type VARCHAR(30),
    ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS source_url VARCHAR(500);

CREATE INDEX IF NOT EXISTS idx_colleges_university_id ON colleges(university_id);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_colleges_institution_type'
    ) THEN
        ALTER TABLE colleges
            ADD CONSTRAINT chk_colleges_institution_type
            CHECK (institution_type IS NULL OR institution_type IN ('GOVERNMENT', 'PRIVATE', 'CONSTITUENT', 'GRANT_IN_AID'));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_colleges_status'
    ) THEN
        ALTER TABLE colleges
            ADD CONSTRAINT chk_colleges_status
            CHECK (status IN ('ACTIVE', 'INACTIVE', 'PENDING'));
    END IF;
END $$;

-- 3. Seed Verified Gujarat Universities (17 records)
INSERT INTO universities (
    university_name, university_code, state, district, university_type, website, source_url, is_active
) VALUES
    ('Gujarat University', 'GU', 'Gujarat', 'Ahmedabad', 'STATE', 'https://www.gujaratuniversity.ac.in', 'https://www.gujaratuniversity.ac.in/', TRUE),
    ('Gujarat Technological University', 'GTU', 'Gujarat', 'Ahmedabad', 'STATE', 'https://www.gtu.ac.in', 'https://www.gtu.ac.in/', TRUE),
    ('Hemchandracharya North Gujarat University', 'HNGU', 'Gujarat', 'Patan', 'STATE', 'https://www.ngu.ac.in', 'https://www.ngu.ac.in/', TRUE),
    ('Sardar Patel University', 'SPU', 'Gujarat', 'Anand', 'STATE', 'https://www.spuvvn.edu', 'https://www.spuvvn.edu/', TRUE),
    ('Saurashtra University', 'SU', 'Gujarat', 'Rajkot', 'STATE', 'https://saurashtrauniversity.ac.in', 'https://saurashtrauniversity.ac.in/', TRUE),
    ('Veer Narmad South Gujarat University', 'VNSGU', 'Gujarat', 'Surat', 'STATE', 'https://www.vnsgu.ac.in', 'https://www.vnsgu.ac.in/', TRUE),
    ('Maharaja Sayajirao University of Baroda', 'MSUB', 'Gujarat', 'Vadodara', 'STATE', 'https://www.msubaroda.ac.in', 'https://www.msubaroda.ac.in/', TRUE),
    ('Bhakta Kavi Narsinh Mehta University', 'BKNMU', 'Gujarat', 'Junagadh', 'STATE', 'https://www.bknmu.edu.in', 'https://www.bknmu.edu.in/', TRUE),
    ('Krantiguru Shyamji Krishna Verma Kachchh University', 'KSKVKU', 'Gujarat', 'Kachchh', 'STATE', 'https://www.kskvku.ac.in', 'https://www.kskvku.ac.in/', TRUE),
    ('Central University of Gujarat', 'CUG', 'Gujarat', 'Vadodara', 'CENTRAL', 'https://www.cug.ac.in', 'https://www.cug.ac.in/', TRUE),
    ('Nirma University', 'NU', 'Gujarat', 'Ahmedabad', 'PRIVATE', 'https://nirmauni.ac.in', 'https://nirmauni.ac.in/', TRUE),
    ('Ahmedabad University', 'AU', 'Gujarat', 'Ahmedabad', 'PRIVATE', 'https://ahduni.edu.in', 'https://ahduni.edu.in/', TRUE),
    ('Charotar University of Science and Technology', 'CHARUSAT', 'Gujarat', 'Anand', 'PRIVATE', 'https://www.charusat.ac.in', 'https://www.charusat.ac.in/', TRUE),
    ('Parul University', 'PU', 'Gujarat', 'Vadodara', 'PRIVATE', 'https://www.paruluniversity.ac.in', 'https://www.paruluniversity.ac.in/', TRUE),
    ('Ganpat University', 'GNU', 'Gujarat', 'Mehsana', 'PRIVATE', 'https://www.ganpatuniversity.ac.in', 'https://www.ganpatuniversity.ac.in/', TRUE),
    ('Dhirubhai Ambani University (formerly DA-IICT)', 'DAU', 'Gujarat', 'Gandhinagar', 'PRIVATE', 'https://www.daiict.ac.in', 'https://www.daiict.ac.in/', TRUE),
    ('Silver Oak University', 'SOU', 'Gujarat', 'Ahmedabad', 'PRIVATE', 'https://www.silveroakuni.ac.in', 'https://www.silveroakuni.ac.in/', TRUE)
ON CONFLICT (university_code) DO NOTHING;

-- 4. Seed Verified Affiliated / Constituent Institutes (tenant_id = 'default'; no new tenants)
INSERT INTO colleges (
    tenant_id, university_id, code, name, district, city, address, institution_type, status, website, source_url
)
SELECT
    'default',
    u.id,
    v.code,
    v.name,
    v.district,
    v.city,
    v.address,
    v.institution_type,
    'ACTIVE',
    v.website,
    v.source_url
FROM (VALUES
    (
        'GTU',
        'GJ-GTU-028',
        'L.D. College of Engineering',
        'Ahmedabad',
        'Ahmedabad',
        'Opposite Gujarat University, Navrangpura, Ahmedabad - 380015, Gujarat',
        'GOVERNMENT',
        'https://ldce.ac.in',
        'https://ldce.ac.in/'
    ),
    (
        'GTU',
        'GJ-GTU-017',
        'Vishwakarma Government Engineering College',
        'Ahmedabad',
        'Chandkheda',
        'Nr. Visat Three Roads, Sabarmati-Koba Highway, Chandkheda, Ahmedabad - 382424, Gujarat',
        'GOVERNMENT',
        'https://www.vgecg.ac.in',
        'https://www.vgecg.ac.in/'
    ),
    (
        'GTU',
        'GJ-GTU-013',
        'Government Engineering College, Gandhinagar',
        'Gandhinagar',
        'Gandhinagar',
        'Near GEB Cross Road, Sector-28 GIDC, Sector 28, Gandhinagar - 382028, Gujarat',
        'GOVERNMENT',
        'http://www.gecg28.ac.in',
        'https://www.gtu.ac.in/'
    ),
    (
        'GU',
        'GJ-GU-BJMC',
        'B.J. Medical College',
        'Ahmedabad',
        'Ahmedabad',
        'New Civil Hospital Campus, Asarwa, Ahmedabad - 380016, Gujarat',
        'GOVERNMENT',
        'https://bjmcabd.edu.in',
        'https://bjmcabd.edu.in/'
    ),
    (
        'NU',
        'GJ-NU-IT',
        'Institute of Technology, Nirma University',
        'Ahmedabad',
        'Ahmedabad',
        'Sarkhej-Gandhinagar Highway (S.G. Highway), Ahmedabad - 382481, Gujarat',
        'CONSTITUENT',
        'https://technology.nirmauni.ac.in',
        'https://technology.nirmauni.ac.in/'
    )
) AS v(university_code, code, name, district, city, address, institution_type, website, source_url)
JOIN universities u ON u.university_code = v.university_code
ON CONFLICT (code) DO NOTHING;

-- 5. Seed Verified Departments under the 5 Gujarat Institutes
INSERT INTO departments (tenant_id, college_id, code, name)
SELECT c.tenant_id, c.id, v.dept_code, v.dept_name
FROM (VALUES
    -- L.D. College of Engineering (GJ-GTU-028)
    ('GJ-GTU-028', 'CE', 'Computer Engineering'),
    ('GJ-GTU-028', 'IT', 'Information Technology'),
    ('GJ-GTU-028', 'CIVIL', 'Civil Engineering'),
    ('GJ-GTU-028', 'ME', 'Mechanical Engineering'),
    ('GJ-GTU-028', 'EE', 'Electrical Engineering'),
    ('GJ-GTU-028', 'EC', 'Electronics and Communication Engineering'),
    ('GJ-GTU-028', 'AIML', 'Artificial Intelligence and Machine Learning'),
    ('GJ-GTU-028', 'MCA', 'Master of Computer Applications'),
    -- Vishwakarma Government Engineering College (GJ-GTU-017)
    ('GJ-GTU-017', 'CE', 'Computer Engineering'),
    ('GJ-GTU-017', 'IT', 'Information Technology'),
    ('GJ-GTU-017', 'CIVIL', 'Civil Engineering'),
    ('GJ-GTU-017', 'ME', 'Mechanical Engineering'),
    ('GJ-GTU-017', 'EE', 'Electrical Engineering'),
    ('GJ-GTU-017', 'EC', 'Electronics and Communication Engineering'),
    ('GJ-GTU-017', 'CSE-DS', 'Computer Science & Engineering (Data Science)'),
    -- Government Engineering College, Gandhinagar (GJ-GTU-013)
    ('GJ-GTU-013', 'CE', 'Computer Engineering'),
    ('GJ-GTU-013', 'IT', 'Information Technology'),
    ('GJ-GTU-013', 'CIVIL', 'Civil Engineering'),
    ('GJ-GTU-013', 'ME', 'Mechanical Engineering'),
    ('GJ-GTU-013', 'EE', 'Electrical Engineering'),
    ('GJ-GTU-013', 'EC', 'Electronics and Communication Engineering'),
    -- B.J. Medical College (GJ-GU-BJMC)
    ('GJ-GU-BJMC', 'MED-GEN', 'General Medicine'),
    -- Institute of Technology, Nirma University (GJ-NU-IT)
    ('GJ-NU-IT', 'CSE', 'Computer Science and Engineering'),
    ('GJ-NU-IT', 'CIVIL', 'Civil Engineering'),
    ('GJ-NU-IT', 'ME', 'Mechanical Engineering'),
    ('GJ-NU-IT', 'EE', 'Electrical Engineering'),
    ('GJ-NU-IT', 'EC', 'Electronics and Communication Engineering')
) AS v(college_code, dept_code, dept_name)
JOIN colleges c ON c.code = v.college_code
ON CONFLICT (college_id, code) DO NOTHING;

-- 6. Seed Verified Programs under the Departments
INSERT INTO programs (tenant_id, department_id, code, name, degree_type, duration_years, total_semesters)
SELECT d.tenant_id, d.id, v.prog_code, v.prog_name, v.degree_type, v.duration_years, v.total_semesters
FROM (VALUES
    -- LDCE (GTU awards B.E. & MCA)
    ('GJ-GTU-028', 'CE', 'BE-CE', 'Bachelor of Engineering in Computer Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-028', 'IT', 'BE-IT', 'Bachelor of Engineering in Information Technology', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-028', 'CIVIL', 'BE-CIVIL', 'Bachelor of Engineering in Civil Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-028', 'ME', 'BE-ME', 'Bachelor of Engineering in Mechanical Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-028', 'EE', 'BE-EE', 'Bachelor of Engineering in Electrical Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-028', 'EC', 'BE-EC', 'Bachelor of Engineering in Electronics and Communication Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-028', 'AIML', 'BE-AIML', 'Bachelor of Engineering in Artificial Intelligence and Machine Learning', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-028', 'MCA', 'MCA', 'Master of Computer Applications', 'POSTGRADUATE', 2, 4),
    -- VGEC (GTU awards B.E.)
    ('GJ-GTU-017', 'CE', 'BE-CE', 'Bachelor of Engineering in Computer Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-017', 'IT', 'BE-IT', 'Bachelor of Engineering in Information Technology', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-017', 'CIVIL', 'BE-CIVIL', 'Bachelor of Engineering in Civil Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-017', 'ME', 'BE-ME', 'Bachelor of Engineering in Mechanical Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-017', 'EE', 'BE-EE', 'Bachelor of Engineering in Electrical Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-017', 'EC', 'BE-EC', 'Bachelor of Engineering in Electronics and Communication Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-017', 'CSE-DS', 'BE-CSE-DS', 'Bachelor of Engineering in Computer Science & Engineering (Data Science)', 'UNDERGRADUATE', 4, 8),
    -- GEC Gandhinagar (GTU awards B.E.)
    ('GJ-GTU-013', 'CE', 'BE-CE', 'Bachelor of Engineering in Computer Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-013', 'IT', 'BE-IT', 'Bachelor of Engineering in Information Technology', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-013', 'CIVIL', 'BE-CIVIL', 'Bachelor of Engineering in Civil Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-013', 'ME', 'BE-ME', 'Bachelor of Engineering in Mechanical Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-013', 'EE', 'BE-EE', 'Bachelor of Engineering in Electrical Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-GTU-013', 'EC', 'BE-EC', 'Bachelor of Engineering in Electronics and Communication Engineering', 'UNDERGRADUATE', 4, 8),
    -- B.J. Medical College (GU)
    ('GJ-GU-BJMC', 'MED-GEN', 'MBBS', 'Bachelor of Medicine and Bachelor of Surgery', 'UNDERGRADUATE', 5, 10),
    -- Institute of Technology, Nirma University (awards B.Tech, M.Tech, MCA)
    ('GJ-NU-IT', 'CSE', 'BTECH-CSE', 'Bachelor of Technology in Computer Science and Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-NU-IT', 'CSE', 'MTECH-CSE', 'Master of Technology in Computer Science and Engineering', 'POSTGRADUATE', 2, 4),
    ('GJ-NU-IT', 'CSE', 'MCA', 'Master of Computer Applications', 'POSTGRADUATE', 2, 4),
    ('GJ-NU-IT', 'CIVIL', 'BTECH-CIVIL', 'Bachelor of Technology in Civil Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-NU-IT', 'ME', 'BTECH-ME', 'Bachelor of Technology in Mechanical Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-NU-IT', 'EE', 'BTECH-EE', 'Bachelor of Technology in Electrical Engineering', 'UNDERGRADUATE', 4, 8),
    ('GJ-NU-IT', 'EC', 'BTECH-EC', 'Bachelor of Technology in Electronics and Communication Engineering', 'UNDERGRADUATE', 4, 8)
) AS v(college_code, dept_code, prog_code, prog_name, degree_type, duration_years, total_semesters)
JOIN colleges c ON c.code = v.college_code
JOIN departments d ON d.college_id = c.id AND d.code = v.dept_code
ON CONFLICT (department_id, code) DO NOTHING;
