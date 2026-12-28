# Pending Tasks

Prioritized from the static audit dated 2026-11-26. Stage 1 was rechecked afterward; see `PROJECT_COMPLETION_AUDIT.md` for verification details. The items below include older findings and must be interpreted with that recheck.

## M0 — Foundation

1. Reconcile Flyway history: backend V1–V9 checksums differ from infra copies; infra has V10 absent from backend. Establish one canonical migration stream and validate in disposable CI.
2. Remove insecure production Compose fallbacks; require secret injection and provide sanitized `.env.example`.
3. Enforce tenant, college and department scoping in every controller, query and aggregate; dashboard counts are global.
4. Define/test all five role relationships; Tenant Admin is omitted from multiple endpoint annotations.
5. Redesign auth so bearer tokens are not in localStorage/JS-readable cookies; verify refresh, logout and secure cookie behavior behind proxy.
6. Add isolated CI services and execute backend tests; add frontend, RBAC and tenant isolation tests.
7. Confirm/implement intended TanStack Table and shadcn integrations or correct docs; audit accessibility and responsiveness.

## M1 — Student & Academic

1. Implement student profile card, printable QR ID and verification.
2. Complete student lifecycle and safe photo/document retrieval; validate upload constraints and tenant ownership.
3. Implement student course enrollment UI/API and complete faculty-course allocation/roster workflows.
4. New attendance roster records now default to ABSENT; verify V11 and handle unique-key conflicts, soft-deleted sessions and idempotent retries.
5. Enforce faculty course ownership and student self-access on all student/attendance endpoints.
6. Complete mobile bulk attendance, network failure behavior, history/reports and delivered shortage alerts.
7. Add notices board/API and real faculty/course information; remove hard-coded course IDs.

## M2 — Fees & Examination

1. Build student fee dashboard, dues, installments, payment history and receipt UI connected to API.
2. Complete configurable categories, scholarships/concessions, discounts, late fees and installment schedules.
3. Enforce ledger state transitions and transaction invariants; add idempotency/duplicate-payment tests.
4. Implement payment verification, cancellation/refunds and audit trail. Gateway modes are currently rejected/unconfigured.
5. Generate/store/download authorized PDF receipts with institution/student/payment breakdown.
6. Complete exam scheduling, subject mapping, marks validation and draft/submission states.
7. Implement moderation, approval and result publication.
8. Make grade rules configurable; test SGPA including absent/non-graded cases.
9. Complete faculty marks grid, student schedule/results and moderation/approval interfaces.

## M3 — Final MVP & Production

1. Replace constant attendance/shortage dashboard values and global counts with scoped live statistics; add departments/activity/notices.
2. Complete responsive/accessibility review, keyboard/focus behavior, loading/empty/error states and notifications.
3. Add HTTPS termination, secure cookie forwarding, CSP and internal service exposure review.
4. Validate health checks, restart/startup policies, Flyway and Nginx in disposable deployment; verify backups/restore.
5. Run E2E coverage for all 18 requested workflows and document evidence.
6. Create missing operational/demo/known-issue docs without production credentials.

## Dependency order

Migration source of truth → isolated test harness → authentication/RBAC/tenant isolation → student/course/attendance integrity → M1 UI workflows → fee lifecycle/PDF → exam moderation/grades → live dashboards/UI quality → production hardening → E2E/deployment validation.
