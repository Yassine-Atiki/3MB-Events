#!/usr/bin/env bash
# Post-deploy health check for 3MB Events on the Azure VM.
# Expects to run from the Compose project directory (~/3mb-events).
set -euo pipefail

cd "${1:-$HOME/3mb-events}"

if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  . ./.env
  set +a
fi

WEB_PORT="${WEB_PORT:-8088}"
SERVER_PORT="${SERVER_PORT:-8080}"
MAX_ATTEMPTS="${HEALTHCHECK_ATTEMPTS:-36}"
SLEEP_SECS="${HEALTHCHECK_SLEEP_SECS:-5}"

echo "Waiting for services (web:${WEB_PORT}, api:${SERVER_PORT})..."

for attempt in $(seq 1 "$MAX_ATTEMPTS"); do
  web_ok=0
  api_ok=0

  if curl -sf --max-time 5 "http://127.0.0.1:${WEB_PORT}/health" >/dev/null; then
    web_ok=1
  fi

  if curl -sf --max-time 5 "http://127.0.0.1:${SERVER_PORT}/actuator/health" \
    | grep -q '"status"[[:space:]]*:[[:space:]]*"UP"'; then
    api_ok=1
  fi

  if [ "$web_ok" -eq 1 ] && [ "$api_ok" -eq 1 ]; then
    echo "Health check passed on attempt ${attempt}"
    curl -sS "http://127.0.0.1:${WEB_PORT}/health" || true
    echo
    curl -sS "http://127.0.0.1:${SERVER_PORT}/actuator/health" || true
    echo
    exit 0
  fi

  echo "Attempt ${attempt}/${MAX_ATTEMPTS} — web=${web_ok} api=${api_ok}; retrying in ${SLEEP_SECS}s..."
  sleep "$SLEEP_SECS"
done

echo "Health check failed after retries"
docker compose ps || true
exit 1
