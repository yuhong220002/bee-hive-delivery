#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <tenant_id> [start_created] [end_created] [page_no] [page_size]" >&2
  exit 1
fi

TENANT_ID="$1"
START_CREATED="${2:-$(date -d '30 days ago' '+%Y-%m-%d %H:%M:%S')}"
END_CREATED="${3:-$(date '+%Y-%m-%d %H:%M:%S')}"
PAGE_NO="${4:-1}"
PAGE_SIZE="${5:-20}"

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

if ! [[ "$PAGE_NO" =~ ^[0-9]+$ ]] || ! [[ "$PAGE_SIZE" =~ ^[0-9]+$ ]]; then
  echo "page_no and page_size must be integers" >&2
  exit 2
fi

ACCESS_TOKEN="${ACCESS_TOKEN:-}"
if [[ -z "$ACCESS_TOKEN" ]]; then
  ACCESS_TOKEN="$(bash "$TOKEN_SCRIPT" --token-only "$TENANT_ID")"
fi

REQUEST_BODY="page_no=$(python3 - <<'PY' "$PAGE_NO"
import sys, urllib.parse
print(urllib.parse.quote(str(sys.argv[1]), safe=''))
PY
)&page_size=$(python3 - <<'PY' "$PAGE_SIZE"
import sys, urllib.parse
print(urllib.parse.quote(str(sys.argv[1]), safe=''))
PY
)&start_created=$(python3 - <<'PY' "$START_CREATED"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)&end_created=$(python3 - <<'PY' "$END_CREATED"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)"

URL="${YOUZAN_API_BASE_URL%/}/youzan.trades.sold.get/4.0.4?access_token=$(python3 - <<'PY' "$ACCESS_TOKEN"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)"

BODY_FILE="$(mktemp)"
HTTP_STATUS="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/x-www-form-urlencoded' -d "$REQUEST_BODY")"
RESPONSE="$(<"$BODY_FILE")"
rm -f "$BODY_FILE"

python3 - <<'PY' "$TENANT_ID" "$START_CREATED" "$END_CREATED" "$PAGE_NO" "$PAGE_SIZE" "$HTTP_STATUS" "$RESPONSE"
import json, sys

tenant_id, start_created, end_created, page_no, page_size, http_status, raw = sys.argv[1:8]
try:
    data = json.loads(raw)
    is_json = True
except json.JSONDecodeError:
    data = None
    is_json = False

gw = (data or {}).get("gw_err_resp") or {}
payload = (data or {}).get("response") or (data or {}).get("data") or {}
orders = payload.get("trades") or payload.get("list") or []
print(json.dumps({
    "tenant_id": tenant_id,
    "api": "youzan.trades.sold.get",
    "version": "4.0.4",
    "http_status": int(http_status),
    "is_json": is_json,
    "request": {
        "page_no": int(page_no),
        "page_size": int(page_size),
        "start_created": start_created,
        "end_created": end_created,
    },
    "success": int(http_status) // 100 == 2 and is_json and not bool(gw),
    "gw_err_code": gw.get("err_code"),
    "gw_err_msg": gw.get("err_msg"),
    "total_results": payload.get("total_results") or payload.get("total") or payload.get("count"),
    "record_count": len(orders) if isinstance(orders, list) else None,
    "response": data if is_json else raw,
}, ensure_ascii=False, indent=2))
PY
