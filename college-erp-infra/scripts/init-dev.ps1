# ==============================================================================
# Windows PowerShell Developer Helper Script
# Initializes local environment and starts backing databases (Postgres + Redis)
# ==============================================================================

Write-Host ">>> Initializing College ERP Local Development Environment..." -ForegroundColor Cyan

# 1. Ensure .env exists in infra
if (-not (Test-Path "..\college-erp-infra\.env")) {
    Copy-Item "..\college-erp-infra\.env.example" "..\college-erp-infra\.env"
    Write-Host ">>> Created college-erp-infra/.env from template." -ForegroundColor Green
}

# 2. Ensure .env exists in backend
if (-not (Test-Path "..\college-erp-backend\.env")) {
    Copy-Item "..\college-erp-backend\.env.example" "..\college-erp-backend\.env"
    Write-Host ">>> Created college-erp-backend/.env from template." -ForegroundColor Green
}

# 3. Ensure .env.local exists in frontend
if (-not (Test-Path "..\college-erp-frontend\.env.local")) {
    Copy-Item "..\college-erp-frontend\.env.example" "..\college-erp-frontend\.env.local"
    Write-Host ">>> Created college-erp-frontend/.env.local from template." -ForegroundColor Green
}

Write-Host ">>> Starting Postgres, Redis, and MinIO containers..." -ForegroundColor Cyan
docker compose -f docker-compose.dev.yml up -d

Write-Host "`n>>> All services initialized successfully!" -ForegroundColor Green
Write-Host "To run backend natively:"
Write-Host "  cd ..\college-erp-backend"
Write-Host "  .\mvnw.cmd spring-boot:run"
Write-Host "`nTo run frontend natively:"
Write-Host "  cd ..\college-erp-frontend"
Write-Host "  npm install"
Write-Host "  npm run dev`n"
