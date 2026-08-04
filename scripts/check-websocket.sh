#!/usr/bin/env bash
# Verify SockJS /ws endpoint (works even when native WebSocket Upgrade is stripped).
# Usage:
#   ./scripts/check-websocket.sh https://3mb-events.online
#   ./scripts/check-websocket.sh http://127.0.0.1:8088
set -euo pipefail

BASE_URL="${1:-https://3mb-events.online}"
BASE_URL="${BASE_URL%/}"
INFO_URL="${BASE_URL}/ws/info"

tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT

code="$(curl -sS -o "$tmp" -w "%{http_code}" "$INFO_URL" || true)"
body="$(tr -d '\r' < "$tmp" | head -c 400)"

echo "GET ${INFO_URL} → HTTP ${code}"
echo "Body: ${body}"

if [ "$code" = "200" ] && echo "$body" | grep -q 'websocket'; then
  echo "OK: SockJS /ws/info is reachable"
  exit 0
fi

echo "FAIL: expected HTTP 200 JSON with a websocket transport entry"
echo "Check: API SockJS enabled, FE nginx location /ws/, host proxy forwards /ws/ to web or api."
exit 1
