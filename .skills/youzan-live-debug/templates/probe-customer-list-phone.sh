#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <tenant_id> <phone> [phones_json]" >&2
  exit 1
fi

TENANT_ID="$1"
PHONE="$2"
PHONES_JSON="${3:-}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../../../.." && pwd)"
SERVER_DIR="$REPO_ROOT/apps/server"
TOKEN_SCRIPT="$SCRIPT_DIR/get-youzan-token.sh"

set -a
source "$SERVER_DIR/.env"
set +a

if [[ "${YOUZAN_API_BASE_URL:-}" != http://apiproxy.xiaoyifly.com/youzan-proxy/api ]]; then
  echo "Expected dev proxy YOUZAN_API_BASE_URL, got: ${YOUZAN_API_BASE_URL:-<empty>}" >&2
  exit 10
fi

if [[ -z "$PHONES_JSON" ]]; then
  PHONES_JSON="$(python3 - <<'PY' "$PHONE"
import json, sys
print(json.dumps([sys.argv[1]], ensure_ascii=False))
PY
)"
else
  python3 - <<'PY' "$PHONES_JSON"
import json, sys
value = json.loads(sys.argv[1])
if not isinstance(value, list):
    raise SystemExit("phones_json must be a JSON array string")
PY
fi

ACCESS_TOKEN="${ACCESS_TOKEN:-}"
if [[ -z "$ACCESS_TOKEN" ]]; then
  ACCESS_TOKEN="$(bash "$TOKEN_SCRIPT" --token-only "$TENANT_ID")"
fi

URL="${YOUZAN_API_BASE_URL%/}/youzan.scrm.customer.list.phone/1.0.0?access_token=$(python3 - <<'PY' "$ACCESS_TOKEN"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)"

REQUEST_BODY="phones=$(python3 - <<'PY' "$PHONES_JSON"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)"

BODY_FILE="$(mktemp)"
HTTP_STATUS="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/x-www-form-urlencoded' -d "$REQUEST_BODY")"
RESPONSE="$(<"$BODY_FILE")"
rm -f "$BODY_FILE"

python3 - <<'PY' "$TENANT_ID" "$PHONES_JSON" "$HTTP_STATUS" "$RESPONSE"
import json, sys

tenant_id, phones_json, http_status, raw = sys.argv[1:5]
try:
    data = json.loads(raw)
    is_json = True
except json.JSONDecodeError:
    data = None
    is_json = False
gw = (data or {}).get("gw_err_resp") or {}
payload = (data or {}).get("data") or {}
records = payload.get("list") or payload.get("records") or []
print(json.dumps({
    "tenant_id": tenant_id,
    "api": "youzan.scrm.customer.list.phone",
    "version": "1.0.0",
    "http_status": int(http_status),
    "is_json": is_json,
    "request": {"phones": phones_json},
    "success": int(http_status) // 100 == 2 and is_json and not bool(gw) and bool((data or {}).get("success")) and int((data or {}).get("code") or 0) == 200,
    "gw_err_code": gw.get("err_code"),
    "gw_err_msg": gw.get("err_msg"),
    "code": (data or {}).get("code"),
    "message": (data or {}).get("message"),
    "record_count": len(records) if isinstance(records, list) else None,
    "response": data if is_json else raw,
}, ensure_ascii=False, indent=2))
PY
