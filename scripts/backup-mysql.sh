#!/usr/bin/env bash
# Dump jasper_platform from the Compose MySQL service.
# Run from repo root on Linux (server or WSL). Requires .env with MYSQL_ROOT_PASSWORD.

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  echo "Missing .env — copy .env.example first." >&2
  exit 1
fi

# shellcheck disable=SC1091
set -a
# Export KEY=VALUE lines; skip comments / blanks.
while IFS= read -r line || [[ -n "$line" ]]; do
  [[ "$line" =~ ^[[:space:]]*# ]] && continue
  [[ "$line" =~ ^[[:space:]]*$ ]] && continue
  if [[ "$line" =~ ^[[:space:]]*([A-Za-z_][A-Za-z0-9_]*)=(.*)$ ]]; then
    export "${BASH_REMATCH[1]}=${BASH_REMATCH[2]}"
  fi
done < .env
set +a

if [[ -z "${MYSQL_ROOT_PASSWORD:-}" ]]; then
  echo "MYSQL_ROOT_PASSWORD is not set in .env" >&2
  exit 1
fi

mkdir -p backups
stamp="$(date +%Y%m%d-%H%M%S)"
out="backups/jasper_platform-${stamp}.sql"

echo "Dumping jasper_platform -> ${out}"
docker compose exec -T mysql mysqldump \
  -uroot \
  -p"${MYSQL_ROOT_PASSWORD}" \
  --single-transaction \
  --routines \
  --triggers \
  jasper_platform > "${out}"

# Optional gzip to save disk on the VPS
if command -v gzip >/dev/null 2>&1; then
  gzip -f "${out}"
  echo "Done: ${out}.gz (backups/ is gitignored)."
else
  echo "Done: ${out} (backups/ is gitignored)."
fi
