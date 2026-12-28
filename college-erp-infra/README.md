# College ERP - Infrastructure & Deployment (WBS-101)

Containerization, orchestrator stacks, reverse proxy configurations, Flyway migrations, and security policies for the **All-in-One College ERP Platform**.

---

## 🏛️ Architecture Stack

```
                          Internet / Clients
                                  │
                                  ▼
             ┌─────────────────────────────────────────┐
             │       Nginx Reverse Proxy Gateway       │
             │   - Port 80 (HTTP)                      │
             │   - OWASP Security Headers              │
             │   - Rate Limiting (5 req/s on Auth)     │
             └─────────────┬───────────────────────────┘
                           │
            ┌──────────────┴──────────────┐
            ▼                             ▼
┌───────────────────────────┐ ┌───────────────────────────┐
│     Next.js Frontend      │ │    Spring Boot Backend    │
│    (Node 20 Alpine)       │ │  (Eclipse Temurin 21 JRE) │
│   Port: 3000 / Non-root   │ │   Port: 8080 / Non-root   │
└───────────────────────────┘ └─────────────┬─────────────┘
                                            │
                             ┌──────────────┼──────────────┐
                             ▼              ▼              ▼
                 ┌──────────────────────┐ ┌───────┐ ┌───────────────┐
                 │ PostgreSQL 16 Alpine │ │ Redis │ │ MinIO Object  │
                 │   Primary Database   │ │ Cache │ │    Storage    │
                 │   Port: 5432         │ │:6379  │ │:9000 API/:9001│
                 └──────────────────────┘ └───────┘ └───────────────┘
```

---

## 📁 Repository Layout

```
college-erp-infra/
├── docker-compose.yml           # Production stack (Postgres + Redis + MinIO + Backend + Frontend + Nginx)
├── docker-compose.dev.yml       # Dev stack (PostgreSQL + Redis + MinIO backing services only)
├── nginx/
│   ├── nginx.conf               # Master Nginx configuration (gzip, DoS buffer protection)
│   └── conf.d/default.conf      # Virtual host proxying /api/ to backend & / to frontend
├── scripts/
│   ├── init-dev.ps1             # One-click Windows PowerShell dev environment initializer
│   └── init-dev.sh              # One-click Linux / macOS dev environment initializer
├── .env.example                 # Infrastructure environment template
├── .gitignore                   # Excludes active .env and credentials
└── README.md                    # Infrastructure engineering & operational guide
```

---

## 🛠️ A. Prerequisites

Before running the infrastructure stack, ensure the following software is installed on the host machine:

| Requirement | Supported Version | Verification Command | Purpose |
|---|---|---|---|
| **Docker Engine** | 24.x or later (Docker Desktop) | `docker --version` | Container engine |
| **Docker Compose** | v2.20+ or v5.x | `docker compose version` | Multi-container orchestration |
| **Git** | 2.30+ | `git --version` | Source code control |
| **JDK (Java)** | Eclipse Temurin 21 LTS | `java -version` | Backend native development |
| **Node.js & npm** | Node 20 LTS (or 24), npm 10+ | `node -v` & `npm -v` | Frontend native development |

---

## 🔑 B. Environment Variables

All sensitive values, ports, and configuration parameters are managed via environment variables.

> [!IMPORTANT]
> Never commit active `.env` or `.env.local` files to version control. Always copy from `.env.example`.

### Configuration Variables Reference

| Category | Variable | Default / Example Value | Description |
|---|---|---|---|
| **PostgreSQL** | `POSTGRES_DB` | `college_erp` | Database name |
| **PostgreSQL** | `POSTGRES_USER` | `erp_user` | Database user account |
| **PostgreSQL** | `POSTGRES_PASSWORD` | *(Strong secret)* | Database password |
| **PostgreSQL** | `POSTGRES_PORT` | `5432` | Exposed host database port |
| **Redis** | `REDIS_PASSWORD` | *(Strong secret)* | Redis authentication secret |
| **Redis** | `REDIS_PORT` | `6379` | Exposed host Redis port |
| **MinIO** | `MINIO_ROOT_USER` | `minio_admin` | MinIO root/admin access key |
| **MinIO** | `MINIO_ROOT_PASSWORD`| *(Strong secret)* | MinIO root secret password |
| **MinIO** | `MINIO_PORT` | `9000` | MinIO S3 API port |
| **MinIO** | `MINIO_CONSOLE_PORT`| `9001` | MinIO Web Console UI port |
| **MinIO** | `MINIO_BUCKET_NAME` | `college-erp-documents` | Default application storage bucket |
| **Backend** | `BACKEND_PORT` | `8080` | Exposed host Spring Boot port |
| **Backend** | `SPRING_PROFILES_ACTIVE`| `prod` (or `dev`) | Spring active profile |
| **Backend** | `JWT_SECRET` | *(256+ bit secret)* | HMAC-SHA256 signing secret key |
| **Backend** | `CORS_ALLOWED_ORIGINS` | *(required exact origins)* | Comma-separated allowed frontend origins |
| **Frontend** | `FRONTEND_PORT` | `3000` | Exposed host Next.js port |
| **Frontend** | `NEXT_PUBLIC_API_URL`| `http://localhost/api/v1` | Public API gateway base URL |
| **Gateway** | `GATEWAY_HTTP_PORT` | `80` | Nginx reverse proxy HTTP port |

---

## 🐳 C. Docker Services

The stack includes the application and infrastructure services on the internal bridge network `erp-network`:

| Service | Container Name | Purpose | Configured Host Port | Health Check |
|---|---|---|---|---|
| **PostgreSQL** | `erp-postgres` | PostgreSQL 16 relational database | `5432` | `pg_isready -U erp_user -d college_erp` |
| **Flyway** | `erp-flyway` | Applies pending database migrations before backend startup | Internal | Runs once and exits successfully |
| **Redis** | `erp-redis` | Redis 7 cache, token blacklist & session store | `6379` | `redis-cli ping` (with auth) |
| **MinIO API** | `erp-minio` | S3-compatible object/document storage | `9000` | `wget -qO- http://localhost:9000/minio/health/live` |
| **MinIO Console**| `erp-minio` | Web-based MinIO administration dashboard | `9001` | Bundled in MinIO container |
| **Backend** | `erp-backend` | Spring Boot 3 modular monolith REST API | `8080` | `wget -qO- http://localhost:8080/actuator/health` |
| **Frontend** | `erp-frontend` | Next.js 14 App Router UI portal | `3000` | `wget -qO- http://localhost:3000/` |
| **Nginx Gateway**| `erp-gateway` | Reverse proxy, rate limiting, and routing | `80` | `nginx -t` & `/healthz` endpoint |

---

## 🚀 D. Starting the ERP

### Local development services (PostgreSQL, Redis, and MinIO)

Use this option when running the backend on the host computer. From the repository root, start the infrastructure services:

```sh
cd college-erp-infra
docker compose -f docker-compose.dev.yml up -d postgres redis minio flyway
docker compose -f docker-compose.dev.yml ps -a
```

To start only PostgreSQL and MinIO, omit `redis`:

```sh
docker compose -f docker-compose.dev.yml up -d postgres minio flyway
```

Development service connections:

| Service | Address | Development login |
|---|---|---|
| PostgreSQL | `localhost:5432` | Database `college_erp`, user `erp_user`, password `erp_password_change_me` |
| Redis | `localhost:6379` | No password in the development Compose file |
| MinIO S3 API | `http://localhost:9000` | User `minio_admin`, password `minio_password_change_me` |
| MinIO Console | `http://localhost:9001` | Same MinIO login |

The MinIO API and console run in the same container. These are development credentials defined in `docker-compose.dev.yml`; use secure local values for shared or deployed environments.

### Flyway database setup

The infrastructure Compose files include a Flyway service. It waits for PostgreSQL to become healthy, applies pending SQL migrations from `../college-erp-backend/src/main/resources/db/migration/` (the single authoritative migration stream), and exits. Include `flyway` in the explicit service list when starting development dependencies; the full stack runs it automatically before backend startup.

To run migrations manually from `college-erp-infra` after PostgreSQL is running:

```sh
docker compose -f docker-compose.dev.yml run --rm flyway migrate
```

Inspect the last Flyway run with:

```sh
docker compose -f docker-compose.dev.yml logs flyway
```

The backend connects to the database but does not apply schema migrations. Run Flyway through the infrastructure Compose service before starting a host-run backend. To run the backend locally, first start PostgreSQL, Redis, MinIO, and Flyway with the development services above, then run from the repository root:

Migrations V3 and V4 add the Tenant registry and enforce Tenant ownership through College to Campus. V3 preserves existing `tenant_id` values and aborts if any College has a NULL tenant identifier. V4 aborts if a Campus tenant differs from its College tenant. Review the target database and its Flyway history before applying them; do not edit migrations that have already been applied.

Windows PowerShell:

```powershell
cd college-erp-backend
./mvnw.cmd spring-boot:run
```

macOS/Linux:

```sh
cd college-erp-backend
./mvnw spring-boot:run
```

Flyway migration output appears in the Flyway container logs. Check backend health at `http://localhost:8080/actuator/health`.

Stop the development services, preserving their data, from `college-erp-infra`:

```sh
docker compose -f docker-compose.dev.yml down
```

The development services store data in Docker volumes. To delete those volumes and all local database/object data, use `docker compose -f docker-compose.dev.yml down -v`.

### Full application stack

To start the complete infrastructure and application stack from Windows PowerShell:

```powershell
# 1. Navigate to the infrastructure directory
cd C:\Users\DELL\Documents\CodeXJava\college-erp-infra

# 2. Ensure .env exists from template
if (-not (Test-Path .env)) { Copy-Item .env.example .env }

# 3. Build images and start all containers in detached mode
docker compose up --build -d

# 4. Verify container status and health
docker compose ps
```

---

## 🛑 E. Stopping the ERP

To stop the running containers:

```powershell
# Stop and remove containers and network (Preserves persistent volume data)
docker compose down
```

> [!WARNING]
> Running `docker compose down -v` will **permanently delete** all persistent volumes (`postgres_data`, `redis_data`, and `minio_data`). Never use the `-v` flag unless you explicitly intend to purge all database records and uploaded documents.

---

## 📜 F. Logs Inspection

To monitor and stream service logs in real time:

```powershell
# Inspect all services simultaneously
docker compose logs -f

# Inspect specific services
docker compose logs -f backend
docker compose logs -f postgres
docker compose logs -f redis
docker compose logs -f minio
docker compose logs -f frontend
docker compose logs -f nginx
```

---

## 🗄️ G. Flyway Database Migrations

- **Purpose**: Flyway manages and automates all database schema migrations, ensuring that development, testing, staging, and production databases maintain an identical, versioned schema.
- **Location**: Canonical migration scripts are located at `college-erp-backend/src/main/resources/db/migration/`.
- **Initial Migration**: `V1__init_schema.sql` establishes:
  - Cryptographic extensions (`pgcrypto` for UUIDs).
  - RBAC tables: `roles`, `permissions`, `role_permissions`, `users`, `user_roles`, `refresh_tokens`, `login_history`.
  - Institution tables: `colleges`, `campuses`, `departments`, `programs`, `branches`, `academic_years`, `semesters`, `sections`, `rooms`.
  - Initial seed data (default roles, permissions, system administrator `admin@college.erp`, default college and department).
- **Execution**: The `flyway` service in `docker-compose.yml` and `docker-compose.dev.yml` runs migrations after PostgreSQL is healthy. Schema changes are managed by infrastructure and are not applied by backend startup.
- **Verification**: Check the migration container logs or backend startup logs:
  ```powershell
  docker compose logs flyway
  docker compose logs flyway
  ```

---

## 🩺 H. Health Checks

All services implement automated liveness/readiness health probes:

| Service | Health Check Target | Expected Result |
|---|---|---|
| **PostgreSQL** | `docker exec erp-postgres pg_isready -U erp_user -d college_erp` | `accepting connections` |
| **Redis** | `docker exec erp-redis redis-cli -a <password> ping` | `PONG` |
| **MinIO** | `curl -f http://localhost:9000/minio/health/live` | `200 OK` |
| **Backend** | `curl http://localhost:8080/actuator/health` | `{"status":"UP",...}` |
| **Frontend** | `curl -I http://localhost:3000/` | `HTTP/1.1 200 OK` |
| **Gateway** | `curl http://localhost/healthz` | `healthy` (HTTP 200) |

---

## 🪣 I. MinIO File/Object Storage

- **S3 API Endpoint**: `http://localhost:9000` (Internal Docker network: `http://minio:9000`)
- **Web Console Endpoint**: `http://localhost:9001`
- **Access Credentials**: Configured via `MINIO_ROOT_USER` and `MINIO_ROOT_PASSWORD` in `.env`.
- **Default Bucket**: `college-erp-documents`
- **Backend Integration**: Spring Boot connects via `MinioClient` configured in `MinioConfig.java` using properties `minio.endpoint`, `minio.access-key`, and `minio.secret-key`. The client automatically verifies and creates the application bucket on startup if it does not already exist.

---

## 🔧 J. Troubleshooting Guide

### 1. PostgreSQL Connection Failure
- **Symptom**: `Connection to localhost:5432 refused` or `pg_isready: no response`.
- **Cause**: Port collision or container starting up.
- **Fix**: Check `docker compose logs postgres`. Ensure host port 5432 is not occupied by a local PostgreSQL service (`Get-NetTCPConnection -LocalPort 5432`). In Docker, backend connects using `postgres:5432`, not `localhost`.

### 2. Redis Connection Failure
- **Symptom**: `NOAUTH Authentication required` or connection refused.
- **Fix**: Ensure `REDIS_PASSWORD` in `.env` matches `SPRING_DATA_REDIS_PASSWORD`. Verify Redis container is healthy with `docker compose ps redis`.

### 3. MinIO Connection Failure
- **Symptom**: `MinIO bucket initialization deferred` or `file access denied`.
- **Fix**: Verify MinIO container user is `0:0` (root within container namespace to write to mounted `/data` volume) and health probe passes at `http://localhost:9000/minio/health/live`.

### 4. Flyway Migration Failure
- **Symptom**: `Migration V1__init_schema.sql failed` or `FlywayException`.
- **Fix**: Inspect Flyway logs: `docker compose logs flyway`. If an SQL syntax error occurred, add a new versioned migration under `../college-erp-backend/src/main/resources/db/migration/` for already-applied changes. Never alter applied migrations manually.

### 5. Port Already in Use
- **Symptom**: `Bind for 0.0.0.0:80 failed: port is already allocated`.
- **Fix**: Check what process is using the port:
  ```powershell
  Get-Process -Id (Get-NetTCPConnection -LocalPort 80).OwningProcess
  ```
  Adjust `GATEWAY_HTTP_PORT`, `BACKEND_PORT`, or `FRONTEND_PORT` in `.env` if host conflict exists.

### 6. Backend Unable to Reach Database or Redis
- **Symptom**: `UnknownHostException: postgres` or timeout.
- **Fix**: Verify backend and database share the same Docker network (`erp-network`). Backend must connect to `jdbc:postgresql://postgres:5432/...`, not `localhost`.

### 7. Frontend Unable to Reach Backend
- **Symptom**: CORS error or API 404/502.
- **Fix**: Ensure `NEXT_PUBLIC_API_URL` points to `http://localhost/api/v1` (via Nginx proxy) or `http://localhost:8080/api/v1`. Check `CORS_ALLOWED_ORIGINS` in backend environment includes frontend origins.

### 8. Environment Variables Missing
- **Symptom**: Spring Boot throws `IllegalArgumentException: Could not resolve placeholder`.
- **Fix**: Verify `.env` file exists in `college-erp-infra/` and contains all required variables defined in `.env.example`.
