#!/usr/bin/env bash
# Publish the current git revision on a server: pull + rebuild Compose stack.
# Run from repo root (e.g. /opt/mywebsite).

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

HTTP_PORT="8088"
if [[ -f .env ]]; then
  # shellcheck disable=SC1091
  while IFS= read -r line || [[ -n "$line" ]]; do
    [[ "$line" =~ ^[[:space:]]*# ]] && continue
    [[ "$line" =~ ^[[:space:]]*$ ]] && continue
    if [[ "$line" =~ ^[[:space:]]*HTTP_PORT=(.*)$ ]]; then
      HTTP_PORT="${BASH_REMATCH[1]}"
      HTTP_PORT="${HTTP_PORT%\"}"
      HTTP_PORT="${HTTP_PORT#\"}"
      HTTP_PORT="${HTTP_PORT%\'}"
      HTTP_PORT="${HTTP_PORT#\'}"
    fi
  done < .env
fi

echo "==> git status (before pull)"
git status -sb

echo "==> git pull"
git pull

echo "==> docker compose up -d --build"
docker compose up -d --build

echo "==> docker compose ps"
docker compose ps

health_url="http://127.0.0.1:${HTTP_PORT}/api/health"
echo "==> health check ${health_url}"
if curl -fsS "${health_url}"; then
  echo
  echo "Deploy OK."
else
  echo
  echo "Health check failed. Inspect: docker compose logs --tail=100 backend" >&2
  exit 1
fi
