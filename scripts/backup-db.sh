#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077
mkdir -p backups
file="backups/isaac-ai-$(date -u +%Y%m%dT%H%M%SZ).dump"
tmp="$(mktemp backups/.backup.XXXXXX)"
trap 'rm -f "$tmp"' EXIT
docker compose exec -T postgres pg_dump -U isaac_ai -d isaac_ai -Fc > "$tmp"
docker compose exec -T postgres pg_restore --list < "$tmp" > /dev/null
mv "$tmp" "$file"
printf 'Backup created: %s\n' "$file"
