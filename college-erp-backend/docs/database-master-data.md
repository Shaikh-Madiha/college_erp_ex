# Gujarat University & Master Data Documentation

## Schema Overview

Added via Flyway migration `V17__gujarat_university_master_data.sql` (without altering `V1`–`V16`).

### `universities` (Global Master Table)
Deliberately has **no `tenant_id`** column: university affiliation is independent of Tenant ownership, and a university never automatically becomes a tenant.

| Column | Type | Notes |
|---|---|---|
| `id` | `BIGSERIAL` | Internal PK |
| `public_id` | `UUID UNIQUE NOT NULL` | External immutable UUID |
| `university_name` | `VARCHAR(255) NOT NULL` | Official university name |
| `university_code` | `VARCHAR(50) UNIQUE NOT NULL` | Stable unique code |
| `state` | `VARCHAR(100) NOT NULL` | Default `'Gujarat'` |
| `district` | `VARCHAR(100) NOT NULL` | Headquarters/permanent campus district |
| `university_type` | `VARCHAR(20) NOT NULL` | `STATE`, `CENTRAL`, `PRIVATE`, `DEEMED` |
| `website` | `VARCHAR(255)` | Official website |
| `source_url` | `VARCHAR(500)` | Verification source URL |
| `is_active` | `BOOLEAN NOT NULL` | Active flag (default `TRUE`) |
| `created_at` / `updated_at` | `TIMESTAMPTZ NOT NULL` | Audit timestamps |

### Extensions to `colleges`
Existing `colleges` rows are preserved; new columns are additive and nullable/defaulted:

| Column | Type | Notes |
|---|---|---|
| `university_id` | `BIGINT REFERENCES universities(id) ON DELETE RESTRICT` | Nullable affiliation link |
| `district` | `VARCHAR(100)` | District |
| `city` | `VARCHAR(100)` | City / locality |
| `institution_type` | `VARCHAR(30)` | `GOVERNMENT`, `PRIVATE`, `CONSTITUENT`, `GRANT_IN_AID` |
| `status` | `VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'` | `ACTIVE`, `INACTIVE`, `PENDING` |
| `source_url` | `VARCHAR(500)` | Verification source URL |

All seeded Gujarat master institutes use the existing `default` tenant (`colleges.tenant_id = 'default'`). No new tenants are created for universities.

### Reused Tables
- `departments` (`college_id`, unique `(college_id, code)`)
- `programs` (`department_id`, unique `(department_id, code)`)

## Verified Gujarat Universities (`V17`)

| Code | Name | Type | District | Source |
|---|---|---|---|---|
| `GU` | Gujarat University | `STATE` | Ahmedabad | https://www.gujaratuniversity.ac.in/ |
| `GTU` | Gujarat Technological University | `STATE` | Ahmedabad | https://www.gtu.ac.in/ |
| `HNGU` | Hemchandracharya North Gujarat University | `STATE` | Patan | https://www.ngu.ac.in/ |
| `SPU` | Sardar Patel University | `STATE` | Anand | https://www.spuvvn.edu/ |
| `SU` | Saurashtra University | `STATE` | Rajkot | https://saurashtrauniversity.ac.in/ |
| `VNSGU` | Veer Narmad South Gujarat University | `STATE` | Surat | https://www.vnsgu.ac.in/ |
| `MSUB` | Maharaja Sayajirao University of Baroda | `STATE` | Vadodara | https://www.msubaroda.ac.in/ |
| `BKNMU` | Bhakta Kavi Narsinh Mehta University | `STATE` | Junagadh | https://www.bknmu.edu.in/ |
| `KSKVKU` | Krantiguru Shyamji Krishna Verma Kachchh University | `STATE` | Kachchh | https://www.kskvku.ac.in/ |
| `CUG` | Central University of Gujarat | `CENTRAL` | Vadodara *(permanent campus: Kundhela, Dabhoi; transit campus: Sector-29, Gandhinagar)* | https://www.cug.ac.in/ |
| `NU` | Nirma University | `PRIVATE` | Ahmedabad | https://nirmauni.ac.in/ |
| `AU` | Ahmedabad University | `PRIVATE` | Ahmedabad | https://ahduni.edu.in/ |
| `CHARUSAT` | Charotar University of Science and Technology | `PRIVATE` | Anand | https://www.charusat.ac.in/ |
| `PU` | Parul University | `PRIVATE` | Vadodara | https://www.paruluniversity.ac.in/ |
| `GNU` | Ganpat University | `PRIVATE` | Mehsana | https://www.ganpatuniversity.ac.in/ |
| `DAU` | Dhirubhai Ambani University (formerly DA-IICT) | `PRIVATE` | Gandhinagar | https://www.daiict.ac.in/ *(renamed via Gujarat Amendment Act, Gazette 13 May 2024)* |
| `SOU` | Silver Oak University | `PRIVATE` | Ahmedabad | https://www.silveroakuni.ac.in/ |

## Verified Affiliated / Constituent Institutes (`V17`)

| Code | Institute | University | Type | District / City | Source |
|---|---|---|---|---|---|
| `GJ-GTU-028` | L.D. College of Engineering | `GTU` (code `028`) | `GOVERNMENT` | Ahmedabad / Ahmedabad | https://ldce.ac.in/ |
| `GJ-GTU-017` | Vishwakarma Government Engineering College | `GTU` (code `017`) | `GOVERNMENT` | Ahmedabad / Chandkheda | https://www.vgecg.ac.in/ |
| `GJ-GTU-013` | Government Engineering College, Gandhinagar | `GTU` (code `013`) | `GOVERNMENT` | Gandhinagar / Gandhinagar | https://www.gtu.ac.in/ |
| `GJ-GU-BJMC` | B.J. Medical College | `GU` | `GOVERNMENT` | Ahmedabad / Ahmedabad | https://bjmcabd.edu.in/ |
| `GJ-NU-IT` | Institute of Technology, Nirma University | `NU` | `CONSTITUENT` | Ahmedabad / Ahmedabad | https://technology.nirmauni.ac.in/ |

## Legacy Dummy Data Cleanup (`V18`)

`V18__cleanup_legacy_dummy_data.sql` safely removes legacy seeded dummy accounts (`admin_eng`, `admin_med`, `faculty_cse`, `student_cse`, `john deo`), dummy faculty (`FAC-CX-001`..`003`), and dummy students (`ENR-2026-C01-P01-0001`..`0005`, `ENR-2026-CX-MED-0006`) and detaches notices referencing those deleted users.

Preserved:
- `admin@college.erp` (`ROLE_SUPER_ADMIN`)
- All RBAC roles/permissions
- All `tenants`, `colleges`, `campuses`, `departments`, `programs`, `academic_years`
- All `V17` Gujarat master data

## API & UI Summary

- **API:** `/api/v1/universities` (CRUD + filters + `/{id}/colleges`), extended `/api/v1/colleges`, extended `/api/v1/auth/registration-options`.
- **UI:**
  - `src/components/shared/AcademicHierarchySelector.tsx` — cascading University Type → University → Institute/College → Department → Program dropdowns.
  - `/register` — cascading affiliation dropdowns + dynamic semester options from `totalSemesters`.
  - `/super-admin/tenants` — **Universities**, **Institutes / Colleges**, and **Tenants** tabs with Type/District/University/Status dropdown filters and dropdown-driven create/edit modals.
  - `/super-admin` — University filter on Colleges tab and cascading University → College → Program → Semester → Section dropdowns in Add/Edit Student modal.
