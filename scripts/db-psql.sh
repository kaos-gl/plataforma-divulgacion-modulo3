#!/usr/bin/env bash
# Consola psql dentro del contenedor.
exec docker exec -it divulgacion-pg psql -U "${POSTGRES_USER:-divulgacion_app}" -d "${POSTGRES_DB:-divulgacion}" "$@"
