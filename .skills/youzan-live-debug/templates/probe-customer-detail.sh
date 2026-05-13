#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <tenant_id> [account_id] [account_type] [fields]" >&2
  exit 1
fi

TENANT_ID="$1"
ACCOUNT_ID="${2:-18366607767}"
ACCOUNT_TYPE="${3:-2}"
FIELDS="${4:-user_base,tags,benefit_cards}"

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

if ! [[ "$ACCOUNT_TYPE" =~ ^[0-9]+$ ]]; then
  echo "account_type must be an integer" >&2
  exit 2
fi

ACCESS_TOKEN="${ACCESS_TOKEN:-}"
if [[ -z "$ACCESS_TOKEN" ]]; then
  ACCESS_TOKEN="$(bash "$TOKEN_SCRIPT" --token-only "$TENANT_ID")"
fi

URL="${YOUZAN_API_BASE_URL%/}/youzan.scrm.customer.detail.get/1.0.1?access_token=$(python3 - <<'PY' "$ACCESS_TOKEN"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)"

REQUEST_BODY="$(python3 - <<'PY' "$FIELDS" "$ACCOUNT_ID" "$ACCOUNT_TYPE"
import json, sys
print(json.dumps({
    "fields": sys.argv[1],
    "account_info": {
        "account_id": sys.argv[2],
        "account_type": int(sys.argv[3]),
    }
}, ensure_ascii=False))
PY
)"

BODY_FILE="$(mktemp)"
HTTP_STATUS="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/json' -d "$REQUEST_BODY")"
RESPONSE="$(<"$BODY_FILE")"
rm -f "$BODY_FILE"

python3 - <<'PY' "$TENANT_ID" "$FIELDS" "$ACCOUNT_ID" "$ACCOUNT_TYPE" "$HTTP_STATUS" "$RESPONSE"
import json, sys

tenant_id, fields, account_id, account_type, http_status, raw = sys.argv[1:7]
try:
    data = json.loads(raw)
    is_json = True
except json.JSONDecodeError:
    data = None
    is_json = False
gw = (data or {}).get("gw_err_resp") or {}
payload = (data or {}).get("data") or {}
print(json.dumps({
    "tenant_id": tenant_id,
    "api": "youzan.scrm.customer.detail.get",
    "version": "1.0.1",
    "http_status": int(http_status),
    "is_json": is_json,
    "request": {
        "fields": fields,
        "account_info": {
            "account_id": account_id,
            "account_type": int(account_type),
        },
    },
    "success": int(http_status) // 100 == 2 and is_json and not bool(gw) and bool((data or {}).get("success")) and int((data or {}).get("code") or 0) == 200,
    "gw_err_code": gw.get("err_code"),
    "gw_err_msg": gw.get("err_msg"),
    "code": (data or {}).get("code"),
    "message": (data or {}).get("message"),
    "tag_count": len(payload.get("tags") or []) if isinstance(payload, dict) else None,
    "response": data if is_json else raw,
}, ensure_ascii=False, indent=2))
PY
