#!/usr/bin/env bash
set -e

echo -e "\033[36m>>> Initializing College ERP Local Development Environment...\033[0m"

# 1. Ensure .env exists in infra
if [ ! -f "../college-erp-infra/.env" ]; then
    cp "../college-erp-infra/.env.example" "../college-erp-infra/.env"
    echo -e "\033[32m>>> Created college-erp-infra/.env from template.\033[0m"
fi

# 2. Ensure .env exists in backend
if [ ! -f "../college-erp-backend/.env" ]; then
    cp "../college-erp-backend/.env.example" "../college-erp-backend/.env"
    echo -e "\033[32m>>> Created college-erp-backend/.env from template.\033[0m"
fi

# 3. Ensure .env.local exists in frontend
if [ ! -f "../college-erp-frontend/.env.local" ]; then
    cp "../college-erp-frontend/.env.example" "../college-erp-frontend/.env.local"
    echo -e "\033[32m>>> Created college-erp-frontend/.env.local from template.\033[0m"
fi

echo -e "\033[36m>>> Starting Postgres, Redis, and MinIO containers...\033[0m"
docker compose -f docker-compose.dev.yml up -d

echo -e "\n\033[32m>>> All services initialized successfully!\033[0m"
echo "To run backend natively:"
echo "  cd ../college-erp-backend && ./mvnw spring-boot:run"
echo ""
echo "To run frontend natively:"
echo "  cd ../college-erp-frontend && npm install && npm run dev"
