# Bugs and Issues Report

Read-only static findings dated 2026-11-26. Runtime behavior was not claimed without execution.

| Severity | Finding | Evidence |
|---|---|---|
| Critical | Migration source drift | Backend `src/main/resources/db/migration` has V1–V9; infra migration directory has divergent same-version files and V10. Production Compose uses infra directory. |
| Critical | Unsafe secret defaults | `college-erp-infra/docker-compose.yml` defines fallback secrets for PostgreSQL, Redis, MinIO and JWT. Values omitted from this report. |
| Critical | Global dashboard aggregation | `college-erp-backend/src/main/java/in/college/erp/modules/dashboard/controller/DashboardController.java` uses global counts/sums, ignores `collegeId`, and hard-codes attendance/shortage. |
| High | JS-readable access token | `college-erp-frontend/src/lib/auth.ts` stores token in localStorage and a JS-readable cookie; `src/lib/api.ts` reads it. |
| High | Tenant Admin authorization gaps | Multiple controllers allow SUPER_ADMIN/ADMIN/permission authorities but omit TENANT_ADMIN. |
| High | Attendance defaults to present | `modules/attendance/service/AttendanceServiceImpl.java` creates every section record as PRESENT. |
| High | Attendance duplicate handling | V6 has a unique course/section/date/period key, but service read-before-write races can surface a raw constraint failure; soft-deleted sessions still occupy that key. New records now default to ABSENT. |
| High | Student IDOR risk surface | Ownership guards are selective while some endpoints accept caller-supplied student IDs; audit each resource path. |
| High | Cookie security depends on transport | `modules/auth/controller/AuthController.java` derives Secure from `request.isSecure()`; proxy forwarded-header behavior was not verified. |
| Medium | Fee lifecycle incomplete | `FeeServiceImpl` rejects gateway payments; refund/cancel workflow absent. |
| Medium | Receipt is not PDF | Receipt endpoint returns DTO data; no PDF generator, stored artifact or PDF download was found. |
| Medium | Student fee UI absent | No frontend fee pages or `/fees` call sites found. |
| Medium | QR and notices absent | No QR verification or notices board/API found in source inventory. |
| Medium | Mock data migration | V8 is explicitly labeled mock production data; verify environment targeting before applying to live tenant data. |
| Medium | Internal services host-published | Compose publishes Postgres, Redis, MinIO, backend and frontend alongside Nginx. Internal PostgreSQL address remains `postgres:5432`; no ports were changed. |
| Medium | HTTPS not configured | Nginx site listens on port 80 only; HSTS cannot provide TLS. |
| Low | Dependency/docs mismatch | TanStack Table and shadcn absent from frontend dependencies; README describes middleware/refresh features not found in current implementation. |
| Low | Encoding artifacts | Sidebar labels and docs contain mojibake in symbols/text. |

Backend test classes exist for auth, controllers, hierarchy, attendance, fees, exams, students, faculty and audit. They were not run because integration tests may require persistent/external services and safe isolation could not be established. Frontend has no test script or test dependencies in `package.json`.
