# Infrastructure Runbook

Commands in this runbook use the development Compose file and its local development credentials. Run them from the `college-erp-infra` directory.

## Prerequisites

- Git
- Docker Desktop on Windows/macOS, or Docker Engine and Docker Compose v2 on Linux
- Docker must be running

Confirm Docker Compose is available:

```sh
docker --version
docker compose version
```

## Start PostgreSQL, Redis, MinIO, and Flyway

Start all development infrastructure services:

```sh
docker compose -f docker-compose.dev.yml up -d postgres redis minio flyway
```

Check service status, including Flyway's completed one-shot container:

```sh
docker compose -f docker-compose.dev.yml ps -a
```

Flyway waits until PostgreSQL is healthy, applies pending migrations, and exits when it succeeds. The single authoritative migration stream is `../college-erp-backend/src/main/resources/db/migration`.

## Start services individually

### PostgreSQL

```sh
docker compose -f docker-compose.dev.yml up -d postgres
docker compose -f docker-compose.dev.yml ps postgres
docker compose -f docker-compose.dev.yml logs -f postgres
```

Connect using:

- Host: `localhost`
- Port: `5432`
- Database: `college_erp`
- Username: `erp_user`
- Password: `erp_password_change_me`

### MinIO

The development Compose file uses the `alpine/minio:latest-release` image. Download it, then start MinIO:

```sh
docker compose -f docker-compose.dev.yml pull minio
docker compose -f docker-compose.dev.yml up -d minio
```

To download and run MinIO directly without Compose, create a persistent Docker volume and start the container:

```sh
docker pull alpine/minio:latest-release
docker volume create college-erp-minio-data
docker run -d --name college-erp-minio \
  -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=minio_admin \
  -e MINIO_ROOT_PASSWORD=minio_password_change_me \
  -v college-erp-minio-data:/data \
  alpine/minio:latest-release \
  server /data --console-address ":9001"
```

PowerShell equivalent for the `docker run` command:

```powershell
docker pull alpine/minio:latest-release
docker volume create college-erp-minio-data
docker run -d --name college-erp-minio `
  -p 9000:9000 -p 9001:9001 `
  -e MINIO_ROOT_USER=minio_admin `
  -e MINIO_ROOT_PASSWORD=minio_password_change_me `
  -v college-erp-minio-data:/data `
  alpine/minio:latest-release `
  server /data --console-address ':9001'
```

When using the standalone container, stop it with `docker stop college-erp-minio` and start it again with `docker start college-erp-minio`. Remove it with `docker rm -f college-erp-minio`; the named volume keeps its data until explicitly removed with `docker volume rm college-erp-minio-data`.

For the Compose-managed MinIO service, continue with these status and log commands:

```sh
docker compose -f docker-compose.dev.yml ps minio
docker compose -f docker-compose.dev.yml logs -f minio
```

Open the MinIO console at <http://localhost:9001> and sign in with:

- Username: `minio_admin`
- Password: `minio_password_change_me`

MinIO's S3 API endpoint is <http://localhost:9000>.

### Redis

```sh
docker compose -f docker-compose.dev.yml up -d redis
docker compose -f docker-compose.dev.yml ps redis
docker compose -f docker-compose.dev.yml logs -f redis
```

Redis is available at `localhost:6379`. The development Compose configuration does not enable a Redis password.

### Flyway migrations

Start PostgreSQL if it is not already running. Flyway's Compose dependency waits for PostgreSQL's health check:

```sh
docker compose -f docker-compose.dev.yml up -d postgres flyway
```

Review the migration output and exit status:

```sh
docker compose -f docker-compose.dev.yml logs flyway
docker compose -f docker-compose.dev.yml ps -a flyway
```

To run Flyway manually and remove its one-shot container after it finishes:

```sh
docker compose -f docker-compose.dev.yml run --rm flyway migrate
```

Flyway reads SQL files mounted from `../college-erp-backend/src/main/resources/db/migration`. Do not edit migrations that have already been applied; add a new versioned migration instead.

## Stop development services

Stop containers and keep their data:

```sh
docker compose -f docker-compose.dev.yml down
```

Remove containers and all development database, Redis, and MinIO data:

```sh
docker compose -f docker-compose.dev.yml down -v
```

## Start the full application stack

Create the infra environment file if needed:

PowerShell:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

macOS/Linux:

```sh
test -f .env || cp .env.example .env
```

Review `.env` and configure local secrets, then build and start the full stack:

```sh
docker compose up --build -d
docker compose ps -a
```

The full stack starts PostgreSQL, Redis, MinIO, Flyway, the backend, the frontend, and Nginx. Flyway runs before the backend. View Flyway logs with:

```sh
docker compose logs flyway
```
