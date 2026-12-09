#!/usr/bin/env bash
# Borra TODOS los datos locales y recrea la BD vacía (Flyway + data.sql la repueblan al iniciar el backend en dev).
set -euo pipefail
cd "$(dirname "$0")/.."
read -r -p "Esto elimina la base de datos local. ¿Continuar? (s/N) " respuestaUsuario
[[ "$respuestaUsuario" == "s" || "$respuestaUsuario" == "S" ]] || { echo "Cancelado."; exit 0; }
docker compose down -v
./scripts/db-up.sh
