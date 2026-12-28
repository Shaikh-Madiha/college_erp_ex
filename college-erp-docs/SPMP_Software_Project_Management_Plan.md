# SOFTWARE PROJECT MANAGEMENT PLAN (SPMP)
## College ERP System — 3-Person Team Rapid MVP Plan
**Project Code:** `CODE-X-JAVA-ERP-3DEV`  
**Document Version:** `2.0.0` (3-Person Team, 1.5-Month Lean MVP)  
**Author / Engineering Team:** Code X Java Engineering  
**Based on:** `College_ERP_Architecture_Guide.pdf`  
**Execution Window:** October 12, 2026 – November 20, 2026 (6 Weeks / 3 Sprints)  
**Baseline Status:** Approved for Implementation  

---

## 1. Executive Summary & Rapid Scope Strategy

### 1.1 Project Purpose & Lean MVP Strategy
The **College ERP** is an enterprise higher education digital platform designed to digitize and unify core academic, student lifecycle, and financial workflows into a **single source of truth**. 

To deliver a stable, demo-ready, and production-viable software platform within a **strict 1.5-month (6-week) deadline** with a dedicated **3-person full-stack engineering team**, this plan executes a **Lean MVP (Minimum Viable Product)** scope strategy:
*   **In Scope for 1.5-Month MVP (Sprints 1–3):**
    1. **Authentication & RBAC:** Multi-identifier login, JWT + refresh tokens, Redis token revocation blacklist, role-based route guards (Admin, Faculty, Student).
    2. **Institution Master Setup:** College, department, program/branch, academic year, semester, section, and classroom master data.
    3. **Student Lifecycle & Digital IDs:** Comprehensive student profile records, automated enrollment number generator, document storage, and digital QR-coded ID card view.
    4. **Course Management & Allocations:** Course catalog, syllabus, credits, and faculty-to-course mapping.
    5. **Period-Wise Attendance System:** High-speed daily/period-wise attendance marking for faculty (web + mobile sheet), attendance percentage calculation, and automated shortage warning alerts (< 75%).
    6. **Fees Billing & Receipts:** Dynamic fee structures, student fee dues ledger, payment tracking, and instant PDF receipt generation.
    7. **Examination & Grading:** Internal/external marks entry grid, moderation, SGPA computation engine, and student grade sheets.
    8. **Containerized Deployment:** Docker Compose stack (Spring Boot 3, Next.js 14, PostgreSQL 16, Redis, MinIO) with Nginx reverse proxy.
*   **Deferred to Phase 2 (Post-MVP):**
    Complex genetic algorithm timetable auto-generation, Hostel mess meal billing, Bus fleet GPS tracking, TPO external recruiter portal, and NAAC/NBA automated criteria dossier compiler.

---

## 2. Team Structure & Domain Ownership (3 Developers)

To ensure zero merge conflicts and prevent blocked dependencies, the 3 developers operate as a full-stack squad with clear domain boundaries:

| Developer | Core Role | Modules & Responsibilities Owned |
| :--- | :--- | :--- |
| **Person 1** | **Tech Lead & Backend Specialist** | Docker Compose infrastructure, PostgreSQL 16 baseline, Spring Security 6 JWT + refresh tokens, Flyway migrations, Student Profile services, Student Fee dues & instant PDF receipts, Nginx production deployment. |
| **Person 2** | **Backend & Academic Logic** | Institution master APIs, Course catalog & credits, Faculty-to-subject allocations, Period-wise Attendance marking engine & shortage alerts (< 75%), Exam marks entry & SGPA calculation, Testcontainers integration testing. |
| **Person 3** | **Frontend & UI/UX Specialist** | Next.js 14 App Router layout, Tailwind CSS + shadcn/ui design tokens, Auth screens (Login/Forgot Password), Role-aware dynamic sidebar, Student Directory (TanStack Table), Fast 1-click Attendance marking sheet, Marks entry grid, Management dashboard. |

---

## 3. Effort Estimation & Capacity Budget

*   **Total Project Duration:** **1.5 Calendar Months (6 Calendar Weeks / 30 Working Days)**
*   **Engineering Team Capacity:** **3 Full-Time Developers**
*   **Gross Available Effort:**
    $$\text{3 Developers} \times \text{30 Working Days} \times \text{8 Hours/Day} = \mathbf{720 \text{ Person-Hours (90 Person-Days / ~4.5 Person-Months)}}$$
*   **Net Productive Development Effort:** **~612 Person-Hours** (factoring 15% for daily standups, code review, PR merges, and buffer).

---

## 4. 6-Week Work Breakdown Structure (WBS) & Weekly Schedule

```
[Sprint 1: W01-W02] Oct 12 - Oct 23  --> Docker, Schema, Spring Security JWT, Auth UI, Institution APIs  --> M0: Oct 23
[Sprint 2: W03-W04] Oct 26 - Nov 06  --> Students, Digital QR IDs, Courses, Period Attendance & Alerts    --> M1: Nov 06
[Sprint 3: W05-W06] Nov 09 - Nov 20  --> Fee Dues, Receipts, Exam Marks, SGPA, Testing, Docker Deploy     --> M2: Nov 20 (GO-LIVE)
```

### Sprint 1: Foundation, Authentication & Core Setup (Weeks 1 – 2)
*   **Week 01 (Oct 12 – Oct 16, 2026):**
    *   *Person 1:* Setup Docker Compose for PostgreSQL 16, Redis 7, and MinIO. Configure Flyway baseline migrations (`V1__init_auth.sql`). (40 hrs)
    *   *Person 2:* Design relational schema for Users, Roles, Permissions, College, Departments, Programs, and Semesters. (40 hrs)
    *   *Person 3:* Initialize Next.js 14 (App Router) with Tailwind CSS, Lucide Icons, and shadcn/ui design tokens. Build responsive layout shell. (40 hrs)
*   **Week 02 (Oct 19 – Oct 23, 2026):**
    *   *Person 1:* Implement Spring Security 6 with JWT filter, HTTP-only refresh tokens, Redis token revocation blacklist, and `@PreAuthorize` hooks. (40 hrs)
    *   *Person 2:* Develop Institution master REST APIs (Departments, Courses, Semesters, Sections) with validation and pagination. (40 hrs)
    *   *Person 3:* Build `/login` and `/forgot-password` pages with React Hook Form + Zod. Integrate Zustand auth state and dynamic role-aware sidebar. (40 hrs)
    *   *Deliverable / Milestone:* **MILESTONE M0 — Foundation & Authentication E2E Working (Deadline: October 23, 2026)**.

---

### Sprint 2: Student Lifecycle, Courses & Attendance MVP (Weeks 3 – 4)
*   **Week 03 (Oct 26 – Oct 30, 2026):**
    *   *Person 1:* Build Student entity, automated university enrollment number generator, and S3/MinIO student photo upload service. (40 hrs)
    *   *Person 2:* Build Course catalog, credits structure, syllabus outline, and faculty-to-course allocation APIs. (40 hrs)
    *   *Person 3:* Build Student Directory with TanStack Table (search, filter, pagination) and Student Profile card with printable QR ID badge. (40 hrs)
*   **Week 04 (Nov 02 – Nov 06, 2026):**
    *   *Person 1 & 2:* Implement high-speed period-wise attendance marking engine with optimistic locking. Build shortage calculation cron job (< 75%). (80 hrs)
    *   *Person 3:* Build mobile-responsive faculty 1-click attendance marking sheet (`PRESENT`/`ABSENT`) and student attendance gauge card. (40 hrs)
    *   *Person 2 & 3:* Build Course syllabus explorer modal and departmental notices board. (40 hrs)
    *   *Deliverable / Milestone:* **MILESTONE M1 — Core Academic Operations MVP Complete (Deadline: November 06, 2026)**.

---

### Sprint 3: Revenue, Examination Marks, Hardening & Go-Live (Weeks 5 – 6)
*   **Week 05 (Nov 09 – Nov 13, 2026):**
    *   *Person 1:* Build Dynamic Fee structures, student fee ledger dues calculation, payment records, and instant PDF receipt generation. (40 hrs)
    *   *Person 2:* Build Examination marks entry APIs, moderation checks, grade scale evaluation, and SGPA/CGPA computation engine. (40 hrs)
    *   *Person 3:* Build Student fee invoice download view; build Faculty marks entry grid with input limits, validation, and submission locking. (40 hrs)
*   **Week 06 (Nov 16 – Nov 20, 2026):**
    *   *Person 2:* Conduct comprehensive End-to-End integration testing across all endpoints; load mock seed dataset (500 students, 30 faculty). (40 hrs)
    *   *Person 1:* Configure production Docker Compose, Nginx reverse proxy with SSL termination and gzip compression. (40 hrs)
    *   *Person 3:* Build Executive Dashboard with key metrics (total students, attendance %, fee collection), polish UI, and verify mobile responsiveness. (40 hrs)
    *   *Deliverable / Milestone:* **MILESTONE M2 — FINAL MVP PRODUCTION GO-LIVE & DEMO (Deadline: November 20, 2026)**.

---

## 5. Major Milestones & Key Deadlines Table

| Milestone Code | Milestone Description | Target Deliverables | Hard Deadline |
| :---: | :--- | :--- | :---: |
| **M0** | **Foundation & Auth E2E Working** | Docker stack running, PostgreSQL Flyway schema, JWT login verified end-to-end | **October 23, 2026** |
| **M1** | **Core Academic MVP Complete** | Student Directory, QR ID badges, Courses, Daily Attendance marking, Shortage alerts | **November 06, 2026** |
| **M2** | **FINAL PRODUCTION GO-LIVE & DEMO** | Student Fees, PDF receipts, Marks entry, SGPA engine, Docker deployment, Live demo | **November 20, 2026** |

---

## 6. Risk Management for a 3-Person Team

| Risk Factor | Impact | Mitigation Strategy |
| :--- | :---: | :--- |
| **Scope Creep** | Critical (Missed Deadline) | Zero tolerance for out-of-scope features (e.g., GPS bus tracking, hostel mess). Any new feature request is strictly logged for Phase 2. |
| **Merge Blockers** | High (Lost Velocity) | Strict module ownership (Person 1: Security/Fees; Person 2: Academics/Attendance; Person 3: Next.js). Short feature branches merged daily. |
| **Database Schema Drift** | High (Runtime Crashes) | 100% of tables managed through versioned Flyway migration scripts from Day 1. No manual database alterations permitted. |
| **Unfinished Integration** | Critical (Demo Failure) | Week 6 has 5 full working days dedicated exclusively to testing, bug fixing, and mock seed data verification. |

---

*Document approved for 3-Person Team Execution • Target Deadline: November 20, 2026.*
