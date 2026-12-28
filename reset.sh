#!/bin/sh
# Restores the lab to its original data.
set -e
cd "$(dirname "$0")"
docker compose down -v
docker compose up -d --build
printf 'Starting'
i=0
until curl -fs -o /dev/null "http://127.0.0.1:${APP_PORT:-8110}/"; do
  i=$((i + 1)); [ "$i" -gt 90 ] && { echo ' timed out'; exit 1; }
  printf '.'; sleep 2
done
echo ' ready.'
