# CodeBase Structure

```text
college-erp/
├── erp-backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/in/college/erp/
│   │   │   │   ├── ErpApplication.java
│   │   │   │   ├── common/
│   │   │   │   ├── config/
│   │   │   │   ├── security/
│   │   │   │   ├── audit/
│   │   │   │   ├── file/
│   │   │   │   ├── notification/
│   │   │   │   └── modules/
│   │   │   │       ├── auth/
│   │   │   │       ├── institution/
│   │   │   │       ├── student/
│   │   │   │       ├── faculty/
│   │   │   │       ├── academic/
│   │   │   │       ├── attendance/
│   │   │   │       ├── exam/
│   │   │   │       ├── fees/
│   │   │   │       ├── library/
│   │   │   │       ├── hostel/
│   │   │   │       ├── transport/
│   │   │   │       ├── placement/
│   │   │   │       ├── inventory/
│   │   │   │       └── reports/
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       ├── application-dev.yml
│   │   │       ├── application-prod.yml
│   │   │       └── db/
│   │   │           └── migration/
│   │   └── test/
│   │       └── java/
│   ├── pom.xml
│   └── Dockerfile
│
├── erp-frontend/
│   ├── src/
│   │   ├── app/
│   │   │   ├── (auth)/
│   │   │   │   ├── login/
│   │   │   │   └── forgot-password/
│   │   │   └── (dashboard)/
│   │   │       ├── layout.tsx
│   │   │       ├── admin/
│   │   │       ├── faculty/
│   │   │       ├── student/
│   │   │       ├── parent/
│   │   │       └── accounts/
│   │   ├── features/
│   │   │   ├── students/
│   │   │   ├── attendance/
│   │   │   ├── exams/
│   │   │   ├── fees/
│   │   │   ├── library/
│   │   │   ├── hostel/
│   │   │   └── placement/
│   │   ├── components/
│   │   │   ├── ui/
│   │   │   └── shared/
│   │   ├── lib/
│   │   ├── hooks/
│   │   ├── store/
│   │   ├── styles/
│   │   └── middleware.ts
│   ├── package.json
│   ├── next.config.ts
│   └── Dockerfile
│
├── erp-infra/
│   ├── docker-compose.yml
│   ├── docker/
│   │   ├── backend/
│   │   │   └── Dockerfile
│   │   └── frontend/
│   │       └── Dockerfile
│   ├── nginx/
│   │   ├── nginx.conf
│   │   └── sites/
│   ├── postgres/
│   │   ├── init.sql
│   │   └── postgresql.conf
│   ├── redis/
│   │   └── redis.conf
│   └── minio/
│       ├── config/
│       └── data/
│
├── .github/
│   └── workflows/
│
├── README.md
├── CONTRIBUTING.md
├── CODEOWNERS
├── .env.example
└── .gitignore
```