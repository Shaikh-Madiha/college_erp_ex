# College Management ERP — Database Schema & Foundation Specification

**Document Code:** `CODE-X-JAVA-ERP-DB-SPEC`  
**Database Engine:** PostgreSQL 16  
**Migration Tool:** Flyway 10.x  
**ORM / Data Layer:** Spring Data JPA / Hibernate 6.5 (Spring Boot 3.3.5 / Java 21)  
**Schema Version:** `v2` (`V1__init_schema.sql` + `V2__multi_institution_and_academic_foundation.sql`)  

---

## 1. Executive Architecture Overview

The approved organization hierarchy is **Tenant → multiple Colleges → multiple Campuses**. V1 and V2 do not implement a Tenant entity or a Tenant-to-College foreign key. V3 adds a Tenant registry keyed by the existing `tenant_id` values and makes each College reference one Tenant. Existing tenant identifiers are preserved; this migration does not confirm which migrations have run in any live database.

All core persistent entities inherit from a standardized base model featuring:
- **Internal Surrogate PK:** `id BIGSERIAL` for fast B-tree indexing and foreign key joins.
- **Public External ID:** `public_id UUID` generated via `gen_random_uuid()` (PostgreSQL `pgcrypto`) to prevent IDOR attacks in REST APIs.
- **Tenant Scope:** legacy `tenant_id VARCHAR(50)` values are linked to `tenants.tenant_id` by V3. A foreign key provides referential integrity; application authorization must still enforce access boundaries.
- **Audit Logging:** `created_at`, `updated_at`, `created_by`, `updated_by`.
- **Soft Deletion:** `is_deleted BOOLEAN NOT NULL DEFAULT FALSE` to preserve referential integrity and legal audit history.

---

## 2. Entity-Relationship Diagram (ERD)

```mermaid
erDiagram
    TENANTS ||--o{ COLLEGES : "owns"
    COLLEGES ||--o{ CAMPUSES : "has"
    COLLEGES ||--o{ DEPARTMENTS : "contains"
    COLLEGES ||--o{ FACULTY : "employs"
    COLLEGES ||--o{ STUDENTS : "enrolls"
    COLLEGES ||--o{ ROOMS : "operates"
    COLLEGES ||--o{ ACADEMIC_YEARS : "schedules"
    COLLEGES ||--o{ USERS : "primary_affiliation"
    COLLEGES ||--o{ USER_COLLEGES : "authorized_membership"

    USERS ||--o{ USER_COLLEGES : "has_access_to"
    USERS ||--o{ USER_ROLES : "assigned"
    USERS ||--o{ FACULTY : "login_profile"
    USERS ||--o{ STUDENTS : "login_profile"
    USERS ||--o{ ADMIN_DEPARTMENTS : "department_admin_scope"
    ROLES ||--o{ USER_ROLES : "granted_to"
    ROLES ||--o{ ROLE_PERMISSIONS : "contains"
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : "associated_with"

    USERS ||--o{ REFRESH_TOKENS : "owns"
    USERS ||--o{ LOGIN_HISTORY : "logs"
    USERS ||--o| DEPARTMENTS : "heads (hod_user_id)"

    DEPARTMENTS ||--o{ PROGRAMS : "offers"
    DEPARTMENTS ||--o{ FACULTY : "assigns"
    DEPARTMENTS ||--o{ ADMIN_DEPARTMENTS : "admin_scope"
    PROGRAMS ||--o{ STUDENTS : "enrolls"
    PROGRAMS ||--o{ BRANCHES : "specializes"
    PROGRAMS ||--o{ SEMESTERS : "structures"
    ACADEMIC_YEARS ||--o{ SEMESTERS : "defines_academic_period"
    SEMESTERS ||--o{ SECTIONS : "divides_into"

    TENANTS {
        varchar tenant_id PK
        varchar name
        timestamp created_at
    }

    COLLEGES {
        bigint id PK
        uuid public_id UK
        varchar tenant_id FK
        varchar code UK
        varchar name
        text address
        varchar email
        varchar phone
        varchar website
        boolean is_deleted
    }

    DEPARTMENTS {
        bigint id PK
        uuid public_id UK
        bigint college_id FK
        varchar code
        varchar name
        bigint hod_user_id FK
        boolean is_deleted
    }

    PROGRAMS {
        bigint id PK
        uuid public_id UK
        bigint department_id FK
        varchar code
        varchar name
        varchar degree_type
        int duration_years
        int total_semesters
        boolean is_deleted
    }

    ACADEMIC_YEARS {
        bigint id PK
        uuid public_id UK
        bigint college_id FK
        varchar year_name UK
        date start_date
        date end_date
        boolean is_current
        boolean is_deleted
    }

    SEMESTERS {
        bigint id PK
        uuid public_id UK
        bigint program_id FK
        bigint academic_year_id FK
        int semester_number
        varchar term_type
        date start_date
        date end_date
        boolean is_deleted
    }

    SECTIONS {
        bigint id PK
        uuid public_id UK
        bigint semester_id FK
        varchar name
        int capacity
        boolean is_deleted
    }

    USERS {
        bigint id PK
        uuid public_id UK
        varchar username UK
        varchar email UK
        varchar password_hash
        varchar first_name
        varchar last_name
        varchar phone_number
        varchar status
        int failed_login_attempts
        timestamp locked_until
        bigint college_id FK
        boolean is_deleted
    }

    FACULTY {
        bigint id PK
        bigint college_id FK
        bigint user_id FK
        bigint department_id FK
        varchar employee_id UK
        varchar email
        varchar designation
        varchar status
    }

    STUDENTS {
        bigint id PK
        bigint college_id FK
        bigint user_id FK
        bigint program_id FK
        bigint branch_id FK
        bigint section_id FK
        bigint academic_year_id FK
        varchar enrolment_no UK
        varchar email
        varchar status
    }

    ADMIN_DEPARTMENTS {
        bigint id PK
        bigint user_id FK
        bigint department_id FK
        varchar tenant_id
    }

    ROLES {
        bigint id PK
        uuid public_id UK
        varchar name UK
        varchar description
        boolean is_deleted
    }

    PERMISSIONS {
        bigint id PK
        uuid public_id UK
        varchar name UK
        varchar module
        varchar description
        boolean is_deleted
    }

    USER_ROLES {
        bigint user_id PK,FK
        bigint role_id PK,FK
    }

    ROLE_PERMISSIONS {
        bigint role_id PK,FK
        bigint permission_id PK,FK
    }

    USER_COLLEGES {
        bigint id PK
        bigint user_id FK
        bigint college_id FK
        boolean is_primary
        timestamp created_at
    }
```

---

## 3. Data Dictionary & Table Specifications

### 3.1. Auth & RBAC Domain

#### `users`
Central user registry for all actors (Admins, Faculty, Students, Guardians, Staff).

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Internal surrogate identifier |
| `public_id` | `UUID` | **NO** | `UNIQUE, DEFAULT gen_random_uuid()` | Public API identifier |
| `tenant_id` | `VARCHAR(50)` | YES | `DEFAULT 'default'` | Multi-organization isolation key |
| `college_id` | `BIGINT` | YES | `REFERENCES colleges(id) ON DELETE SET NULL` | Primary institution affiliation (NULL for Super Admin) |
| `username` | `VARCHAR(100)` | **NO** | `UNIQUE` | Unique login username |
| `email` | `VARCHAR(255)` | **NO** | `UNIQUE` | Unique email for authentication & notifications |
| `password_hash` | `VARCHAR(255)` | **NO** | - | BCrypt salted hash (cost factor 12) |
| `first_name` | `VARCHAR(100)` | **NO** | - | Legal first name |
| `last_name` | `VARCHAR(100)` | YES | - | Legal last name / surname |
| `phone_number` | `VARCHAR(20)` | YES | - | Contact mobile number |
| `status` | `VARCHAR(30)` | **NO** | `DEFAULT 'ACTIVE'` | Account status: `ACTIVE`, `LOCKED`, `SUSPENDED`, `INACTIVE` |
| `failed_login_attempts` | `INT` | **NO** | `DEFAULT 0` | Counter for brute-force rate limiting |
| `locked_until` | `TIMESTAMPTZ` | YES | - | Account lockout expiry timestamp |
| `created_at` | `TIMESTAMPTZ` | **NO** | `DEFAULT CURRENT_TIMESTAMP` | Audit creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | **NO** | `DEFAULT CURRENT_TIMESTAMP` | Audit update timestamp |
| `created_by` | `VARCHAR(100)` | YES | `DEFAULT 'system'` | Author username |
| `updated_by` | `VARCHAR(100)` | YES | `DEFAULT 'system'` | Last editor username |
| `is_deleted` | `BOOLEAN` | **NO** | `DEFAULT FALSE` | Soft deletion flag |

#### `roles`
Configurable system and institutional authority roles.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Role surrogate ID |
| `public_id` | `UUID` | **NO** | `UNIQUE, DEFAULT gen_random_uuid()` | Public UUID |
| `name` | `VARCHAR(50)` | **NO** | `UNIQUE` | E.g. `ROLE_SUPER_ADMIN`, `ROLE_ADMIN`, `ROLE_FACULTY`, `ROLE_STUDENT` |
| `description` | `VARCHAR(255)` | YES | - | Role responsibility description |
| `audit fields` | - | - | Standard `created_at`, `updated_at`, `is_deleted` |

#### `permissions`
Granular operation and module rights.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Permission surrogate ID |
| `public_id` | `UUID` | **NO** | `UNIQUE, DEFAULT gen_random_uuid()` | Public UUID |
| `name` | `VARCHAR(100)` | **NO** | `UNIQUE` | E.g. `INSTITUTION_READ`, `ATTENDANCE_WRITE`, `EXAM_READ` |
| `module` | `VARCHAR(50)` | **NO** | - | Module boundary: `SYSTEM`, `AUTH`, `INSTITUTION`, `ACADEMIC`, `STUDENT`, `FACULTY`, `ATTENDANCE`, `EXAM`, `FEES` |
| `description` | `VARCHAR(255)` | YES | - | Scope description |
| `audit fields` | - | - | Standard audit columns |

#### `user_roles`
Composite junction table supporting multiple roles per user ($N:M$).

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `user_id` | `BIGINT` | **NO** | `REFERENCES users(id) ON DELETE CASCADE` | Assigned user |
| `role_id` | `BIGINT` | **NO** | `REFERENCES roles(id) ON DELETE CASCADE` | Granted role |
| **PK** | - | - | `PRIMARY KEY (user_id, role_id)` | Prevents duplicate role grants |

#### `role_permissions`
Composite junction table supporting multiple permissions per role ($N:M$).

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `role_id` | `BIGINT` | **NO** | `REFERENCES roles(id) ON DELETE CASCADE` | Role |
| `permission_id` | `BIGINT` | **NO** | `REFERENCES permissions(id) ON DELETE CASCADE` | Permission |
| **PK** | - | - | `PRIMARY KEY (role_id, permission_id)` | Prevents duplicate permission grants |

---

### 3.2. Institution & Campus Master Domain

#### `colleges`
Top-level institution master record representing colleges, universities, or schools.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | College identifier |
| `public_id` | `UUID` | **NO** | `UNIQUE, DEFAULT gen_random_uuid()` | Public UUID |
| `tenant_id` | `VARCHAR(50)` | **NO** | `REFERENCES tenants(tenant_id)` | Owning Tenant |
| `code` | `VARCHAR(50)` | **NO** | `UNIQUE` | Institutional short code (e.g., `CX-ENG`, `CX-MED`) |
| `name` | `VARCHAR(255)` | **NO** | - | Formal registered institution name |
| `address` | `TEXT` | YES | - | Physical campus address |
| `email` | `VARCHAR(255)` | YES | - | Official contact email |
| `phone` | `VARCHAR(20)` | YES | - | Official contact telephone |
| `website` | `VARCHAR(255)` | YES | - | Official portal URL |
| `audit fields` | - | - | Standard audit columns |

#### `user_colleges`
Explicit multi-institution authorization junction table.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Membership record ID |
| `user_id` | `BIGINT` | **NO** | `REFERENCES users(id) ON DELETE CASCADE` | User granted access |
| `college_id` | `BIGINT` | **NO** | `REFERENCES colleges(id) ON DELETE CASCADE` | Target institution |
| `is_primary` | `BOOLEAN` | **NO** | `DEFAULT FALSE` | True if primary home campus |
| `created_at` | `TIMESTAMPTZ` | **NO** | `DEFAULT CURRENT_TIMESTAMP` | Association timestamp |
| **Unique** | - | - | `CONSTRAINT uq_user_colleges UNIQUE (user_id, college_id)` | Unique membership |

#### `campuses`
Physical branch locations operated by an institution.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Campus ID |
| `public_id` | `UUID` | **NO** | `UNIQUE` | Public UUID |
| `college_id` | `BIGINT` | **NO** | `REFERENCES colleges(id) ON DELETE CASCADE` | Parent institution |
| `name` | `VARCHAR(255)` | **NO** | - | E.g. 'Main Campus', 'North Campus' |
| `location` | `VARCHAR(255)` | YES | - | City / locality description |
| `audit fields` | - | - | Standard audit columns |

#### `departments`
Academic teaching and administrative departments.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Department ID |
| `public_id` | `UUID` | **NO** | `UNIQUE` | Public UUID |
| `college_id` | `BIGINT` | **NO** | `REFERENCES colleges(id) ON DELETE CASCADE` | Owning institution |
| `code` | `VARCHAR(50)` | **NO** | - | Department code (e.g. `CSE`, `ECE`) |
| `name` | `VARCHAR(255)` | **NO** | - | Department full name |
| `hod_user_id` | `BIGINT` | YES | `REFERENCES users(id) ON DELETE SET NULL` | Assigned Head of Department |
| **Unique** | - | - | `CONSTRAINT uq_department_college_code UNIQUE (college_id, code)` | Unique per college |
| `audit fields` | - | - | Standard audit columns |

#### `rooms`
Lecture halls, tutorial classrooms, and computer/science laboratories.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Room ID |
| `college_id` | `BIGINT` | **NO** | `REFERENCES colleges(id) ON DELETE CASCADE` | Owning institution |
| `room_number` | `VARCHAR(50)` | **NO** | - | Room identifier (e.g. `LH-101`, `CS-LAB-1`) |
| `building` | `VARCHAR(100)` | YES | - | Building name / block |
| `capacity` | `INT` | **NO** | `DEFAULT 60` | Seating capacity |
| `room_type` | `VARCHAR(50)` | **NO** | `DEFAULT 'CLASSROOM'` | `CLASSROOM`, `LECTURE_HALL`, `LABORATORY`, `SEMINAR_HALL` |
| **Unique** | - | - | `CONSTRAINT uq_room_college_number UNIQUE (college_id, room_number)` | Unique per college |
| `audit fields` | - | - | Standard audit columns |

---

### 3.3. Academic Structure Domain

#### `academic_years`
Institutional academic scheduling calendar.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Academic year ID |
| `college_id` | `BIGINT` | YES | `REFERENCES colleges(id) ON DELETE CASCADE` | Institution scope (NULL for global) |
| `year_name` | `VARCHAR(50)` | **NO** | `UNIQUE` | Formatted year range (e.g., `2026-2027`) |
| `start_date` | `DATE` | **NO** | - | Academic session commencement |
| `end_date` | `DATE` | **NO** | - | Academic session conclusion |
| `is_current` | `BOOLEAN` | **NO** | `DEFAULT FALSE` | Active operational year indicator |
| `audit fields` | - | - | Standard audit columns |

#### `programs`
Degrees and study programs offered under a department.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Program ID |
| `department_id` | `BIGINT` | **NO** | `REFERENCES departments(id) ON DELETE CASCADE` | Offering department |
| `code` | `VARCHAR(50)` | **NO** | - | Program code (e.g., `BTECH-CSE`, `MBBS`) |
| `name` | `VARCHAR(255)` | **NO** | - | Degree title |
| `degree_type` | `VARCHAR(50)` | **NO** | - | `UNDERGRADUATE`, `POSTGRADUATE`, `DIPLOMA`, `DOCTORAL` |
| `duration_years`| `INT` | **NO** | `DEFAULT 4` | Program standard curriculum duration |
| `total_semesters`| `INT` | **NO** | `DEFAULT 8` | Total academic semesters |
| **Unique** | - | - | `CONSTRAINT uq_program_department_code UNIQUE (department_id, code)` | Unique per department |
| `audit fields` | - | - | Standard audit columns |

#### `branches`
Specializations under a program (e.g., AI/ML specialization under B.Tech CSE).

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Branch ID |
| `program_id` | `BIGINT` | **NO** | `REFERENCES programs(id) ON DELETE CASCADE` | Parent program |
| `code` | `VARCHAR(50)` | **NO** | - | Branch code (e.g. `CSE-CORE`, `CSE-AIML`) |
| `name` | `VARCHAR(255)` | **NO** | - | Specialization name |
| **Unique** | - | - | `CONSTRAINT uq_branch_program_code UNIQUE (program_id, code)` | Unique per program |
| `audit fields` | - | - | Standard audit columns |

#### `semesters`
Specific academic terms configured for a program and academic year.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Semester ID |
| `program_id` | `BIGINT` | **NO** | `REFERENCES programs(id) ON DELETE CASCADE` | Degree program |
| `academic_year_id` | `BIGINT` | **NO** | `REFERENCES academic_years(id) ON DELETE RESTRICT` | Academic calendar year |
| `semester_number` | `INT` | **NO** | - | Term ordinal (e.g., 1, 2, 3... 8) |
| `term_type` | `VARCHAR(20)` | **NO** | - | Term classification: `ODD`, `EVEN`, `SUMMER` |
| `start_date` | `DATE` | YES | - | Term start date |
| `end_date` | `DATE` | YES | - | Term end date |
| **Unique** | - | - | `CONSTRAINT uq_semester_program_year_num UNIQUE (program_id, academic_year_id, semester_number)` | Unique per program per year |
| `audit fields` | - | - | Standard audit columns |

#### `sections`
Student cohort division inside a semester for lecture and lab groupings.

| Column | Type | Nullable | Constraints / Defaults | Description |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `BIGSERIAL` | **NO** | `PRIMARY KEY` | Section ID |
| `semester_id` | `BIGINT` | **NO** | `REFERENCES semesters(id) ON DELETE CASCADE` | Parent semester |
| `name` | `VARCHAR(50)` | **NO** | - | Cohort label (e.g., `Section A`, `Section B`) |
| `capacity` | `INT` | **NO** | `DEFAULT 60` | Maximum student enrollment quota |
| **Unique** | - | - | `CONSTRAINT uq_section_semester_name UNIQUE (semester_id, name)` | Unique per semester |
| `audit fields` | - | - | Standard audit columns |

---

## 4. Tenant/College/Campus Foundation

- V3 defines `tenants(tenant_id, name, created_at)` and adds a foreign key from `colleges.tenant_id` to `tenants.tenant_id`. College tenant IDs are required. V3 preserves existing non-null tenant identifiers and does not rename or delete records.
- `campuses.college_id` remains the ownership relationship. A Campus belongs to a Tenant through its College. V4 adds a composite foreign key so the legacy `campuses.tenant_id` must match the parent College's Tenant; existing mismatches cause the migration to fail for review. The Campus JPA lifecycle synchronizes its tenant identifier from its College before persistence.
- JPA maps Tenant and College, and repositories expose tenant-scoped reads for College, Campus, Department, Room, Program, and Semester. These query methods do not by themselves authorize a caller.
- The existing `InstitutionIsolationService` checks college membership. It does not establish tenant-level authorization. No campus-level user membership or cross-tenant shared-user behavior is specified here; both remain undecided.
- Academic-year ownership and program/academic-year College consistency are not guaranteed by this Tenant migration.
- Live database history, rows, and constraints have not been inspected. File-based migration definitions are not evidence that V1, V2, or V3 ran successfully.

## 5. Migration Inventory

| Version | File | Scope |
|---|---|---|
| V1 | `V1__init_schema.sql` | Initial auth, institution, and academic schema plus seed/sample data. |
| V2 | `V2__multi_institution_and_academic_foundation.sql` | College membership and academic-year columns, RBAC expansion, and sample data. |
| V3 | `V3__tenant_college_campus_foundation.sql` | Tenant registry, preservation of existing tenant identifiers, required Tenant FK for Colleges, and Tenant FKs for other legacy tenant-bearing tables. |
| V4 | `V4__campus_college_tenant_consistency.sql` | Composite foreign key ensures a Campus tenant matches its owning College tenant. |

V3 and V4 are additive and must be reviewed against live `flyway_schema_history` and data before execution. V3 intentionally stops if any College has a NULL `tenant_id`; it does not guess a Tenant for such a College. V4 intentionally stops if any Campus tenant differs from its College tenant; it does not rewrite those rows. The latest live Flyway version remains unverified.
