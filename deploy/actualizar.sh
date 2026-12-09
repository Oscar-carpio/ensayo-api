#!/usr/bin/env bash
# Actualiza el servidor con lo último de GitHub. Uso: ./deploy/actualizar.sh
set -euo pipefail
cd "$(dirname "$0")/.."

git pull --ff-only
docker build -t ensayo-api .
docker compose -f compose.prod.yaml -f compose.server.yaml up -d
# Borra imágenes viejas que ya no usa nadie (para no llenar el disco)
docker image prune -f
docker compose -f compose.prod.yaml -f compose.server.yaml ps
