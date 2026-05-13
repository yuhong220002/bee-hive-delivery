#!/usr/bin/env bash
set -euo pipefail

TOKEN_ONLY=false
if [[ ${1:-} == "--token-only" ]]; then
  TOKEN_ONLY=true
  shift
fi

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 [--token-only] <tenant_id>" >&2
  exit 1
fi

TENANT_ID="$1"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../../../.." && pwd)"
SERVER_DIR="$REPO_ROOT/apps/server"

set -a
source "$SERVER_DIR/.env"
set +a

: "${JDBC_URL:?JDBC_URL is required in apps/server/.env}"
: "${DB_USERNAME:?DB_USERNAME is required in apps/server/.env}"
: "${DB_PASSWORD:?DB_PASSWORD is required in apps/server/.env}"
: "${YOUZAN_AUTH_URL:?YOUZAN_AUTH_URL is required in apps/server/.env}"

if [[ "${YOUZAN_AUTH_URL:-}" != http://apiproxy.xiaoyifly.com/youzan-proxy/auth/token ]]; then
  echo "Expected dev proxy YOUZAN_AUTH_URL, got: ${YOUZAN_AUTH_URL:-<empty>}" >&2
  exit 10
fi

DB_URI="${JDBC_URL#jdbc:}"
DB_URI="${DB_URI%%\?*}"

read -r CLIENT_ID CLIENT_SECRET GRANT_ID <<EOF
$(PGPASSWORD="$DB_PASSWORD" psql "$DB_URI" -U "$DB_USERNAME" -At -F ' ' -c "select client_id, client_secret, grant_id from xy_youzan_credential where tenant_id='${TENANT_ID}' order by created_time desc limit 1;")
EOF

if [[ -z "${CLIENT_ID:-}" || -z "${CLIENT_SECRET:-}" || -z "${GRANT_ID:-}" ]]; then
  echo "No youzan credential found for tenant: $TENANT_ID" >&2
  exit 2
fi

BODY_FILE="$(mktemp)"
HTTP_STATUS="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' -X POST "$YOUZAN_AUTH_URL" \
  -H "Content-Type: application/json" \
  -d "{\"client_id\":\"$CLIENT_ID\",\"client_secret\":\"$CLIENT_SECRET\",\"authorize_type\":\"silent\",\"grant_id\":\"$GRANT_ID\"}")"
RESPONSE="$(<"$BODY_FILE")"
rm -f "$BODY_FILE"

if [[ "$TOKEN_ONLY" == "true" ]]; then
  python3 - <<'PY' "$HTTP_STATUS" "$RESPONSE"
import json, sys
status, raw = sys.argv[1:3]
if not status.startswith("2"):
    raise SystemExit(4)
data = json.loads(raw)
token = (((data or {}).get("data") or {}).get("access_token")) or ""
if not token:
    raise SystemExit(5)
print(token)
PY
  exit $?
fi

python3 - <<'PY' "$TENANT_ID" "$HTTP_STATUS" "$RESPONSE"
import json, sys

tenant_id, http_status, raw = sys.argv[1:4]
try:
    data = json.loads(raw)
    is_json = True
except json.JSONDecodeError:
    data = None
    is_json = False

payload = (data or {}).get("data") or {}
token = payload.get("access_token") or ""
masked = ""
if token:
    masked = token[:6] + "..." + token[-4:] if len(token) > 12 else "***"

print(json.dumps({
    "tenant_id": tenant_id,
    "api": "auth/token",
    "http_status": int(http_status),
    "is_json": is_json,
    "success": int(http_status) // 100 == 2 and is_json and bool(token),
    "access_token_masked": masked,
    "response": data if is_json else raw,
}, ensure_ascii=False, indent=2))
PY
