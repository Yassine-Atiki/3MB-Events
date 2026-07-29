#!/usr/bin/env bash
# Post-deploy health check for 3MB Events on the Azure VM.
# Expects to run from the Compose project directory (~/3mb-events).
#
# Do NOT `source` the Compose .env: values like APP_TOTP_ISSUER=3MB Events
# break bash (space → "Events: command not found"). Read only the ports we need.
set -euo pipefail

cd "${1:-$HOME/3mb-events}"

# Read KEY=value from .env without executing the file (handles spaces / quotes).
env_get() {
  local key="$1"
  local file=".env"
  [ -f "$file" ] || return 0
  local line
  line="$(grep -E "^[[:space:]]*${key}=" "$file" | tail -n 1 || true)"
  [ -n "$line" ] || return 0
  local value="${line#*=}"
  # Strip surrounding single/double quotes
  value="${value#\"}"
  value="${value%\"}"
  value="${value#\'}"
  value="${value%\'}"
  # Trim trailing CR (Windows) and spaces
  value="${value%$'\r'}"
  value="${value%"${value##*[![:space:]]}"}"
  printf '%s' "$value"
}

WEB_PORT="$(env_get WEB_PORT)"
SERVER_PORT="$(env_get SERVER_PORT)"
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
