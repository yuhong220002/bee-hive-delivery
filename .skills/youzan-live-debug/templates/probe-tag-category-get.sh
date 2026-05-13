#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <tenant_id> <tag_category_id>" >&2
  exit 1
fi

TENANT_ID="$1"
TAG_CATEGORY_ID="$2"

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

if ! [[ "$TAG_CATEGORY_ID" =~ ^[0-9]+$ ]]; then
  echo "tag_category_id must be an integer" >&2
  exit 2
fi

ACCESS_TOKEN="${ACCESS_TOKEN:-}"
if [[ -z "$ACCESS_TOKEN" ]]; then
  ACCESS_TOKEN="$(bash "$TOKEN_SCRIPT" --token-only "$TENANT_ID")"
fi

REQUEST_BODY="tag_category_id=$(python3 - <<'PY' "$TAG_CATEGORY_ID"
import sys, urllib.parse
print(urllib.parse.quote(str(sys.argv[1]), safe=''))
PY
)"

URL="${YOUZAN_API_BASE_URL%/}/youzan.scrm.tag.category.get/1.0.0?access_token=$(python3 - <<'PY' "$ACCESS_TOKEN"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)"

BODY_FILE="$(mktemp)"
HTTP_STATUS="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/x-www-form-urlencoded' -d "$REQUEST_BODY")"
RESPONSE="$(<"$BODY_FILE")"
rm -f "$BODY_FILE"

python3 - <<'PY' "$TENANT_ID" "$TAG_CATEGORY_ID" "$HTTP_STATUS" "$RESPONSE"
import json, sys

tenant_id, tag_category_id, http_status, raw = sys.argv[1:5]
try:
    data = json.loads(raw)
    is_json = True
except json.JSONDecodeError:
    data = None
    is_json = False

gw = (data or {}).get("gw_err_resp") or {}
payload = (data or {}).get("data") or {}
tags = payload.get("tags") or []
print(json.dumps({
    "tenant_id": tenant_id,
    "api": "youzan.scrm.tag.category.get",
    "version": "1.0.0",
    "http_status": int(http_status),
    "is_json": is_json,
    "request": {"tag_category_id": int(tag_category_id)},
    "success": int(http_status) // 100 == 2 and is_json and not bool(gw) and bool((data or {}).get("success")) and int((data or {}).get("code") or 0) == 200,
    "gw_err_code": gw.get("err_code"),
    "gw_err_msg": gw.get("err_msg"),
    "code": (data or {}).get("code"),
    "message": (data or {}).get("message"),
    "tag_count": len(tags),
    "tag_ids": [item.get("tag_id") for item in tags if isinstance(item, dict) and item.get("tag_id") is not None],
    "response": data if is_json else raw,
}, ensure_ascii=False, indent=2))
PY
