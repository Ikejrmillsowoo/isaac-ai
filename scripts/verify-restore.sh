#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
file="${1:?Usage: bash scripts/verify-restore.sh backups/file.dump}"
test -s "$file"
db="isaac_ai_restore_$(date +%s)_$$"
docker compose exec -T postgres createdb -U isaac_ai "$db"
trap 'docker compose exec -T postgres dropdb -U isaac_ai "$db"' EXIT
docker compose exec -T postgres pg_restore --exit-on-error --no-owner -U isaac_ai -d "$db" < "$file"
docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U isaac_ai -d "$db" -c 'SELECT count(*) AS workspaces FROM workspaces;'
printf 'Restore verification succeeded; temporary database will be removed.\n'
