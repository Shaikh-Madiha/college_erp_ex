# 🎓 College ERP — 3-Person Team SPMP & 1.5-Month Schedule

[![Team Size](https://img.shields.io/badge/Team-3_Developers-blue.svg)](#)
[![Duration](https://img.shields.io/badge/Timeline-1.5_Months_%2F_6_Weeks-green.svg)](#)
[![Working Days](https://img.shields.io/badge/Working_Days-30_Days-orange.svg)](#)
[![Effort](https://img.shields.io/badge/Capacity-720_Person--Hours-purple.svg)](#)
[![Target Deadline](https://img.shields.io/badge/Deadline-November_20%2C_2026-red.svg)](#)
[![Format](https://img.shields.io/badge/Format-Downloadable_PDF_%2B_Markdown-darkblue.svg)](#)

> **Software Project Management Plan (SPMP) & Rapid Delivery Schedule**  
> Tailored for a **3-Person Full-Stack Engineering Team** to deliver a complete, working College ERP MVP in **1.5 Months (6 Weeks)**.  
> **Based on:** [`College_ERP_Architecture_Guide.pdf`](./College_ERP_Architecture_Guide.pdf)  
> **Tech Stack:** Spring Boot 3.x (Java 21) Modular Monolith • Next.js 14 / React 18 • PostgreSQL 16 • Redis • Docker Compose

---

## ⚡ Quick Access & Documents

| Document | Description | Direct Link |
| :--- | :--- | :---: |
| 🗄️ **Database Schema Foundation** | Verified PostgreSQL 16 schema, Flyway migrations, ER diagram & multi-tenant specs | [**Database_Schema_Foundation.md**](./Database_Schema_Foundation.md) |
| 📄 **Downloadable SPMP (PDF)** | Formatted 5-page executive SPMP report with team roles, schedule & WBS | [**`Download PDF`**](./College_ERP_SPMP_and_Schedule.pdf) |
| 📑 **Full SPMP Specification (Markdown)** | Detailed IEEE Std 1058 / 830 specification with technical and sprint details | [**`SPMP_Software_Project_Management_Plan.md`**](./SPMP_Software_Project_Management_Plan.md) |
| 🏗️ **Codebase Architecture Guide** | Package and folder structure for backend, frontend & infra | [**`CodeBase_Structure.md`**](./CodeBase_Structure.md) |
| 📘 **Original Architecture PDF** | Base reference engineering guide | [**`College_ERP_Architecture_Guide.pdf`**](./College_ERP_Architecture_Guide.pdf) |

---

## 👥 3-Person Team Role Distribution

To build this system in 1.5 months without merge conflicts or overlapping confusion, the 3 developers operate as a balanced full-stack squad with clear domain ownership:

| Developer | Core Specialization | Primary Responsibilities & Modules Owned |
| :--- | :--- | :--- |
| **Person 1** | **Tech Lead & Backend Specialist** | Docker Compose infra, PostgreSQL 16 baseline, Spring Security 6 JWT + refresh tokens, Flyway migrations, Student Profile services, Student Fee dues & instant PDF receipts, Nginx production deployment. |
| **Person 2** | **Backend & Academic Logic** | Institution master APIs, Course catalog & credits, Faculty-to-subject allocations, Period-wise Attendance marking engine & shortage alerts (&lt; 75%), Exam marks entry & SGPA calculation, Testcontainers integration testing. |
| **Person 3** | **Frontend & UI/UX Specialist** | Next.js 14 App Router layout, Tailwind CSS + shadcn/ui design tokens, Auth screens (Login/Forgot Password), Role-aware dynamic sidebar, Student Directory (TanStack Table), Fast 1-click Attendance marking sheet, Marks entry grid, Management dashboard. |

---

## ⏱️ Capacity & Timeline Summary (Kitna Time Lagna Hai?)

* **Project Duration:** **1.5 Calendar Months (6 Weeks / 30 Working Days)**
* **Start Date:** **Monday, October 12, 2026**
* **Final MVP Go-Live & Demo (Deadline):** **Friday, November 20, 2026**
* **Sprint Model:** **3 Two-Week Sprints**
* **Total Team Capacity:** 
  $$\text{3 Developers} \times \text{30 Days} \times \text{8 Hours/Day} = \mathbf{720 \text{ Person-Hours (90 Person-Days / ~4.5 Person-Months)}}$$
* **Net Productive Coding Hours:** **~612 net hours** (factoring 15% code review, daily standups, and buffer).

---

## 🗺️ 6-Week Master Gantt Schedule (Roadmap)

The schedule is rendered natively below using GitHub Mermaid syntax:

```mermaid
gantt
    title College ERP — 3-Person Team (1.5 Months / 6 Weeks)
    dateFormat  YYYY-MM-DD
    axisFormat  %d %b

    section Sprint 1: Setup & Auth
    Person 1 (DevOps, Docker & Spring Security JWT)  :active, p1_s1, 2026-10-12, 2026-10-23
    Person 2 (DB Schema Design & Institution APIs)    :active, p2_s1, 2026-10-12, 2026-10-23
    Person 3 (Next.js 14 Setup, Auth UI & Sidebar)    :active, p3_s1, 2026-10-12, 2026-10-23
    Milestone M0: Foundation & Auth E2E Working       :milestone, m0, 2026-10-23, 0d

    section Sprint 2: Academic MVP
    Person 1 (Student Records & Attendance Engine)    :p1_s2, 2026-10-26, 2026-11-06
    Person 2 (Courses Catalog & Faculty Allocation)   :p2_s2, 2026-10-26, 2026-11-06
    Person 3 (Student UI, QR IDs & Attendance Grid)   :p3_s2, 2026-10-26, 2026-11-06
    Milestone M1: Core Academic Operations Complete   :milestone, m1, 2026-11-06, 0d

    section Sprint 3: Revenue & Launch
    Person 1 (Fee Dues, PDF Receipts & Docker Deploy) :crit, p1_s3, 2026-11-09, 2026-11-20
    Person 2 (Exam Marks, SGPA Engine & E2E Testing)  :crit, p2_s3, 2026-11-09, 2026-11-20
    Person 3 (Fees UI, Marks Grid & Dashboard Polish) :crit, p3_s3, 2026-11-09, 2026-11-20
    Milestone M2: FINAL MVP PRODUCTION GO-LIVE & DEMO :milestone, m2, 2026-11-20, 0d
```

---

## 🎯 3 Sprints & Milestone Deadlines Table

| Sprint | Weeks | Calendar Dates | Core Deliverables | Critical Deadline |
| :---: | :---: | :---: | :--- | :---: |
| **Sprint 1** | W01 – W02 | Oct 12 – Oct 23, 2026 | Docker Compose stack, PostgreSQL Flyway schema, JWT Auth cycle, Institution master APIs, Next.js dynamic sidebar. | **M0: Oct 23, 2026** (Auth E2E Working) |
| **Sprint 2** | W03 – W04 | Oct 26 – Nov 06, 2026 | Student directory & Digital QR ID cards, Courses catalog & faculty mapping, Period-wise daily attendance marking, Shortage alerts (&lt; 75%). | **M1: Nov 06, 2026** (Academic MVP Complete) |
| **Sprint 3** | W05 – W06 | Nov 09 – Nov 20, 2026 | Student fee dues & instant PDF receipts, Examination marks entry & SGPA calculation, E2E testing, Nginx deployment, **Live Demo!** | **M2: Nov 20, 2026** (**FINAL PRODUCTION GO-LIVE**) |

---

## 📋 Complete 6-Week Work Breakdown Structure (WBS) Table

| ID | Sprint | Work Package Description | Calendar Dates | Days | Effort | Assigned Developer | Predecessors |
| :---: | :---: | :--- | :---: | :---: | :---: | :--- | :---: |
| **101** | Sprint 1 | W01: Docker Setup, PostgreSQL 16 & Flyway Baseline | Oct 12 – Oct 16 | 5d | 40 hrs | **Person 1** (Lead Backend) | - |
| **102** | Sprint 1 | W01: Database Schema Design (Users, Roles, Institution) | Oct 12 – Oct 16 | 5d | 40 hrs | **Person 2** (Backend Logic) | - |
| **103** | Sprint 1 | W01: Next.js 14 Setup, Tailwind & Layout Shell | Oct 12 – Oct 16 | 5d | 40 hrs | **Person 3** (Frontend & UI) | - |
| **104** | Sprint 1 | W02: Spring Security 6, JWT Filter & Refresh Tokens | Oct 19 – Oct 23 | 5d | 40 hrs | **Person 1** (Lead Backend) | 101, 102 |
| **105** | Sprint 1 | W02: Institution Master REST APIs (Dept, Courses, Semesters) | Oct 19 – Oct 23 | 5d | 40 hrs | **Person 2** (Backend Logic) | 102 |
| **106** | Sprint 1 | W02: Auth UI (Login/Password Reset) & Dynamic Sidebar | Oct 19 – Oct 23 | 5d | 40 hrs | **Person 3** (Frontend & UI) | 103 |
| **107** | **Sprint 1** | **Milestone M0: Foundation & Auth E2E Working** | **Oct 23, 2026** | **0d** | **0 hrs** | **Person 1** (Tech Lead) | 104, 105, 106 |
| **201** | Sprint 2 | W03: Student Records, Auto-Enrolment & Document Upload | Oct 26 – Oct 30 | 5d | 40 hrs | **Person 1** (Lead Backend) | 107 |
| **202** | Sprint 2 | W03: Course Catalog & Faculty-Subject Allocation APIs | Oct 26 – Oct 30 | 5d | 40 hrs | **Person 2** (Backend Logic) | 107 |
| **203** | Sprint 2 | W03: Student Directory DataTable & Digital QR ID Card UI | Oct 26 – Oct 30 | 5d | 40 hrs | **Person 3** (Frontend & UI) | 107 |
| **204** | Sprint 2 | W04: Period-Wise Attendance Marking & Shortage Alert Service | Nov 02 – Nov 06 | 5d | 80 hrs | **Person 1 & Person 2** | 201, 202 |
| **205** | Sprint 2 | W04: Faculty Daily Attendance Marking Grid & Student Gauges | Nov 02 – Nov 06 | 5d | 40 hrs | **Person 3** (Frontend & UI) | 203 |
| **206** | Sprint 2 | W04: Course Syllabus Explorer & Notices Board | Nov 02 – Nov 06 | 5d | 40 hrs | **Person 2 & Person 3** | 202 |
| **207** | **Sprint 2** | **Milestone M1: Core Academic Operations MVP Complete** | **Nov 06, 2026** | **0d** | **0 hrs** | **Person 1** (Tech Lead) | 204, 205, 206 |
| **301** | Sprint 3 | W05: Fee Structures, Student Dues Ledger & PDF Receipts | Nov 09 – Nov 13 | 5d | 40 hrs | **Person 1** (Lead Backend) | 207 |
| **302** | Sprint 3 | W05: Examination Marks Entry, Moderation & SGPA Engine | Nov 09 – Nov 13 | 5d | 40 hrs | **Person 2** (Backend Logic) | 207 |
| **303** | Sprint 3 | W05: Student Fees Portal & Faculty Marks Entry Grid UI | Nov 09 – Nov 13 | 5d | 40 hrs | **Person 3** (Frontend & UI) | 207 |
| **304** | Sprint 3 | W06: End-to-End Integration Testing & Seed Test Data | Nov 16 – Nov 20 | 5d | 40 hrs | **Person 2** (Backend Logic) | 301, 302 |
| **305** | Sprint 3 | W06: Production Docker Deployment & Nginx Reverse Proxy | Nov 16 – Nov 20 | 5d | 40 hrs | **Person 1** (Lead Backend) | 301 |
| **306** | Sprint 3 | W06: Executive Dashboard, UI Polish & Mobile Responsiveness | Nov 16 – Nov 20 | 5d | 40 hrs | **Person 3** (Frontend & UI) | 303 |
| **307** | **Sprint 3** | **Milestone M2: FINAL MVP PRODUCTION GO-LIVE & DEMO** | **Nov 20, 2026** | **0d** | **0 hrs** | **Team of 3 (All Hands)** | 304, 305, 306 |

---

*Authored for Code X Java • Baseline approved for 3-Person Team Execution.*
