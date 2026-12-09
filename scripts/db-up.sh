#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose up -d db
echo "Esperando a PostgreSQL..."
until docker exec divulgacion-pg pg_isready -U "${POSTGRES_USER:-divulgacion_app}" -d "${POSTGRES_DB:-divulgacion}" >/dev/null 2>&1; do sleep 1; done
echo "PostgreSQL listo en 127.0.0.1:5432"
