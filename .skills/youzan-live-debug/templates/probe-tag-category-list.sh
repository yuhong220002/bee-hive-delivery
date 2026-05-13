#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <tenant_id> [tag_category_name] [page] [page_size]" >&2
  exit 1
fi

TENANT_ID="$1"
TAG_CATEGORY_NAME="${2:-}"
PAGE="${3:-1}"
PAGE_SIZE="${4:-20}"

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

if ! [[ "$PAGE" =~ ^[0-9]+$ ]] || ! [[ "$PAGE_SIZE" =~ ^[0-9]+$ ]]; then
  echo "page and page_size must be integers" >&2
  exit 2
fi

ACCESS_TOKEN="${ACCESS_TOKEN:-}"
if [[ -z "$ACCESS_TOKEN" ]]; then
  ACCESS_TOKEN="$(bash "$TOKEN_SCRIPT" --token-only "$TENANT_ID")"
fi

REQUEST_BODY="tag_category_name=$(python3 - <<'PY' "$TAG_CATEGORY_NAME"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)&page=$(python3 - <<'PY' "$PAGE"
import sys, urllib.parse
print(urllib.parse.quote(str(sys.argv[1]), safe=''))
PY
)&page_size=$(python3 - <<'PY' "$PAGE_SIZE"
import sys, urllib.parse
print(urllib.parse.quote(str(sys.argv[1]), safe=''))
PY
)"

URL="${YOUZAN_API_BASE_URL%/}/youzan.scrm.tag.category.list/1.0.1?access_token=$(python3 - <<'PY' "$ACCESS_TOKEN"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)"

BODY_FILE="$(mktemp)"
HTTP_STATUS="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/x-www-form-urlencoded' -d "$REQUEST_BODY")"
RESPONSE="$(<"$BODY_FILE")"
rm -f "$BODY_FILE"

python3 - <<'PY' "$TENANT_ID" "$TAG_CATEGORY_NAME" "$PAGE" "$PAGE_SIZE" "$HTTP_STATUS" "$RESPONSE"
import json, sys

tenant_id, name, page, page_size, http_status, raw = sys.argv[1:7]
try:
    data = json.loads(raw)
    is_json = True
except json.JSONDecodeError:
    data = None
    is_json = False
gw = (data or {}).get("gw_err_resp") or {}
print(json.dumps({
    "tenant_id": tenant_id,
    "api": "youzan.scrm.tag.category.list",
    "version": "1.0.1",
    "http_status": int(http_status),
    "is_json": is_json,
    "request": {
        "tag_category_name": name,
        "page": int(page),
        "page_size": int(page_size),
    },
    "success": int(http_status) // 100 == 2 and is_json and not bool(gw) and bool((data or {}).get("success")) and int((data or {}).get("code") or 0) == 200,
    "gw_err_code": gw.get("err_code"),
    "gw_err_msg": gw.get("err_msg"),
    "code": (data or {}).get("code"),
    "message": (data or {}).get("message"),
    "response": data if is_json else raw,
}, ensure_ascii=False, indent=2))
PY
