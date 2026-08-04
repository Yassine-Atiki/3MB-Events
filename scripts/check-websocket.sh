#!/usr/bin/env bash
# Verify that /ws accepts a WebSocket upgrade (host TLS proxy + app).
# Usage:
#   ./scripts/check-websocket.sh https://3mb-events.online
#   ./scripts/check-websocket.sh http://127.0.0.1:8088
set -euo pipefail

BASE_URL="${1:-https://3mb-events.online}"
BASE_URL="${BASE_URL%/}"
WS_HTTP_URL="${BASE_URL}/ws"

tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT

code="$(
  curl -sS -o "$tmp" -w "%{http_code}" \
    -H "Connection: Upgrade" \
    -H "Upgrade: websocket" \
    -H "Sec-WebSocket-Version: 13" \
    -H "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==" \
    -H "Origin: ${BASE_URL}" \
    "$WS_HTTP_URL" || true
)"
body="$(tr -d '\r' < "$tmp" | head -c 200)"

echo "GET ${WS_HTTP_URL} → HTTP ${code}"
echo "Body: ${body}"

# 101 = success. Some stacks return 400 with a clear message when Upgrade is stripped.
if [ "$code" = "101" ]; then
  echo "OK: WebSocket upgrade accepted"
  exit 0
fi

if echo "$body" | grep -qi 'Can "Upgrade" only to "WebSocket"'; then
  echo "FAIL: host reverse proxy is stripping the Upgrade header."
  echo "Fix: include deploy/snippets/3mb-websocket.conf in the Ubuntu nginx TLS server, then reload nginx."
  exit 1
fi

echo "FAIL: unexpected response (expected HTTP 101 Switching Protocols)"
exit 1
