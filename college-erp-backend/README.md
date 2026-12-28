# College ERP - Backend Service

Modular monolith backend for the **All-in-One College ERP Platform**, built with **Spring Boot 3.3.5** and **Java 21 LTS**.

---

## 🏛️ Architecture Overview

The backend is engineered as a **modular monolith** adhering strictly to domain boundaries. Each module encapsulates its own domain entities, services, repositories, and controllers, communicating with other modules via public interfaces and domain events.

### Package Structure (Package-by-Module)

```
college-erp-backend/
├── src/main/java/in/college/erp/
│   ├── ErpApplication.java          # Spring Boot Main Entry Point
│   ├── common/                      # Shared base classes across modules
│   │   ├── BaseEntity.java          # Audited entity with public UUID & soft-delete
│   │   ├── ApiResponse.java         # Uniform API envelope { success, data, message, traceId }
│   │   ├── PagedResponse.java       # Standard pagination envelope
│   │   └── exception/               # GlobalExceptionHandler & custom exceptions
│   ├── config/                      # Security, CORS, Swagger, JPA Auditing configs
│   ├── security/                    # JWT service, authentication filter, UserPrincipal
│   └── modules/
│       ├── auth/                    # Authentication, RBAC, Refresh Tokens
│       │   ├── controller/          # /api/v1/auth/login, /register, /refresh, /me
│       │   ├── dto/                 # Request/Response DTO contracts
│       │   ├── entity/              # User, Role, RefreshToken, UserStatus
│       │   ├── repository/          # Spring Data JPA repositories
│       │   └── service/             # Password verification, token lifecycle
│       └── institution/             # Academic setup (Departments, Courses, etc.)
│           ├── controller/          # /api/v1/departments CRUD
│           ├── dto/                 # DepartmentDto
│           ├── entity/              # Department entity
│           ├── repository/          # DepartmentRepository
│           └── service/             # DepartmentService
└── src/main/resources/
    ├── application.yml              # Base configuration (database connectivity, JPA, Actuator)
    ├── application-dev.yml          # Local developer profile
    ├── application-prod.yml         # Production-hardened profile
```

Database provisioning and Flyway migrations are maintained canonically in `src/main/resources/db/migration` and mounted by the `college-erp-infra` Compose stack. For Gujarat university master data, college affiliations, and legacy dummy-data cleanup (`V17` & `V18`), see [docs/database-master-data.md](docs/database-master-data.md).

---

## 🔒 Security Architecture & Hardening

1. **Stateless Authentication (JWT)**:
   - Short-lived Access Token (15 minutes).
   - Rotating Refresh Token (7 days) stored in PostgreSQL with immediate revocation upon use (prevents token replay attacks).
   - Cryptographically signed using HMAC-SHA256 with minimum 256-bit secret key.
2. **Brute-Force & Lockout Protection**:
   - Accounts track failed attempts (`failedLoginAttempts`).
   - Automatically locked for 15 minutes after 5 consecutive failed login attempts.
3. **Password Security**:
   - Passwords hashed using **BCrypt** with work factor cost `12`.
4. **Role-Based Access Control (RBAC)**:
   - Spring Security protects API routes by default, with role and permission checks on protected controller methods.
   - Public self-registration always creates student accounts; privileged accounts must be created through an authenticated administrative workflow.
5. **Data Protection & Least Privilege**:
   - Internal auto-increment IDs (`id BIGINT`) are never exposed publicly; API consumers exclusively interact through immutable UUIDs (`public_id UUID`).
   - Soft-delete pattern (`is_deleted`) prevents catastrophic permanent data loss.
6. **OWASP Top 10 Protections**:
   - Safe SQL execution exclusively through Spring Data JPA / Hibernate parameterized queries (Zero SQL injection).
   - Strict input validation with Bean Validation (`@Valid`, `@NotBlank`, `@Size`, `@Email`).
   - Global exception handling masks internal database errors and stack traces, generating a unique `traceId` per request for developer log correlation.
   - HTTP Security Headers (HSTS, X-Frame-Options: DENY, X-Content-Type-Options: nosniff).

---

## 🚀 Getting Started

### Prerequisites
- **JDK 21** or later
- **PostgreSQL 16** (or run via Docker Compose in `college-erp-infra`)
- **Redis 7** (optional for basic auth, recommended for session caching)

### Running Locally
1. Start PostgreSQL & Redis backing services:
   ```bash
   cd ../college-erp-infra
   docker compose -f docker-compose.dev.yml up -d
   ```
2. Run backend via Maven wrapper:
   ```bash
   # Windows PowerShell
   .\mvnw.cmd spring-boot:run

   # Linux / macOS
   ./mvnw spring-boot:run
   ```
3. Verify application health:
   ```bash
   curl http://localhost:8080/actuator/health
   ```
4. Access Swagger UI API Documentation:
   ```
   http://localhost:8080/swagger-ui.html
   ```

### Runtime configuration

The existing database, MinIO, and JWT credential defaults are preserved. For production, override them with the credentials already configured for your deployment; do not rotate or reset them as part of this change. Configure Redis authentication with `SPRING_DATA_REDIS_PASSWORD` when Redis requires a password. Set `CORS_ALLOWED_ORIGINS` to the exact frontend origins for the deployment.

The production Docker Compose stack still supports the existing Compose defaults and can be configured through `POSTGRES_PASSWORD`, `REDIS_PASSWORD`, `MINIO_ROOT_USER`, `MINIO_ROOT_PASSWORD`, `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS`.

### Default Credentials (Seed Data)
- **Email**: `admin@college.erp`
- **Password**: `Admin@123456`
- **Role**: `SUPER_ADMIN`

Refresh tokens are issued only in an HttpOnly cookie and are omitted from JSON responses. The access token is still returned to the frontend, so protect it from XSS and plan a migration to an HttpOnly access-token cookie before treating the browser flow as resistant to token theft.
- **Role**: `SUPER_ADMIN`
