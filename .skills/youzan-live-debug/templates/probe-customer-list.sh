#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <tenant_id> [page_no] [page_size] [tag_ids] [--is-member 0|1] [--created-at-start ts] [--created-at-end ts] [--created-member-at-start ts] [--created-member-at-end ts] [--has-mobile true|false]" >&2
  exit 1
fi

TENANT_ID="$1"
shift

PAGE_NO="1"
PAGE_SIZE="20"
TAG_IDS=""
IS_MEMBER=""
CREATED_AT_START=""
CREATED_AT_END=""
CREATED_MEMBER_AT_START=""
CREATED_MEMBER_AT_END=""
HAS_MOBILE=""

POSITIONAL_INDEX=0
while [[ $# -gt 0 ]]; do
  case "$1" in
    --is-member)
      IS_MEMBER="${2:-}"
      shift 2
      ;;
    --created-at-start)
      CREATED_AT_START="${2:-}"
      shift 2
      ;;
    --created-at-end)
      CREATED_AT_END="${2:-}"
      shift 2
      ;;
    --created-member-at-start)
      CREATED_MEMBER_AT_START="${2:-}"
      shift 2
      ;;
    --created-member-at-end)
      CREATED_MEMBER_AT_END="${2:-}"
      shift 2
      ;;
    --has-mobile)
      HAS_MOBILE="${2:-}"
      shift 2
      ;;
    --*)
      echo "Unknown option: $1" >&2
      exit 1
      ;;
    *)
      case "$POSITIONAL_INDEX" in
        0) PAGE_NO="$1" ;;
        1) PAGE_SIZE="$1" ;;
        2) TAG_IDS="$1" ;;
        *) echo "Unexpected positional argument: $1" >&2; exit 1 ;;
      esac
      POSITIONAL_INDEX=$((POSITIONAL_INDEX + 1))
      shift
      ;;
  esac
done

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

if [[ -n "$IS_MEMBER" ]] && [[ "$IS_MEMBER" != "0" && "$IS_MEMBER" != "1" ]]; then
  echo "is_member must be 0 or 1" >&2
  exit 2
fi

for ts in "$CREATED_AT_START" "$CREATED_AT_END" "$CREATED_MEMBER_AT_START" "$CREATED_MEMBER_AT_END"; do
  if [[ -n "$ts" ]] && ! [[ "$ts" =~ ^[0-9]+$ ]]; then
    echo "time filter values must be integer epoch seconds" >&2
    exit 2
  fi
done

if [[ -n "$HAS_MOBILE" ]] && [[ "$HAS_MOBILE" != "true" && "$HAS_MOBILE" != "false" ]]; then
  echo "has_mobile must be true or false" >&2
  exit 2
fi

if [[ -n "$TAG_IDS" ]]; then
  python3 - <<'PY' "$TAG_IDS"
import json, sys
try:
    value = json.loads(sys.argv[1])
except json.JSONDecodeError as exc:
    raise SystemExit(f"tag_ids must be a JSON array string: {exc}")
if not isinstance(value, list):
    raise SystemExit("tag_ids must be a JSON array string")
PY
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
)"

append_form_field() {
  local key="$1"
  local value="$2"
  if [[ -n "$value" ]]; then
    REQUEST_BODY+="&${key}=$(python3 - <<'PY' "$value"
import sys, urllib.parse
print(urllib.parse.quote(str(sys.argv[1]), safe=''))
PY
)"
  fi
}

append_form_field "is_member" "$IS_MEMBER"
append_form_field "created_at_start" "$CREATED_AT_START"
append_form_field "created_at_end" "$CREATED_AT_END"
append_form_field "created_member_at_start" "$CREATED_MEMBER_AT_START"
append_form_field "created_member_at_end" "$CREATED_MEMBER_AT_END"
append_form_field "has_mobile" "$HAS_MOBILE"
append_form_field "tag_ids" "$TAG_IDS"

URL="${YOUZAN_API_BASE_URL%/}/youzan.scrm.customer.list/1.0.0?access_token=$(python3 - <<'PY' "$ACCESS_TOKEN"
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=''))
PY
)"

BODY_FILE="$(mktemp)"
HTTP_STATUS="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/x-www-form-urlencoded' -d "$REQUEST_BODY")"
RESPONSE="$(<"$BODY_FILE")"
rm -f "$BODY_FILE"

python3 - <<'PY' "$TENANT_ID" "$PAGE_NO" "$PAGE_SIZE" "$TAG_IDS" "$IS_MEMBER" "$CREATED_AT_START" "$CREATED_AT_END" "$CREATED_MEMBER_AT_START" "$CREATED_MEMBER_AT_END" "$HAS_MOBILE" "$HTTP_STATUS" "$RESPONSE"
import json, sys

tenant_id, page_no, page_size, tag_ids, is_member, created_at_start, created_at_end, created_member_at_start, created_member_at_end, has_mobile, http_status, raw = sys.argv[1:13]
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
    "api": "youzan.scrm.customer.list",
    "version": "1.0.0",
    "http_status": int(http_status),
    "is_json": is_json,
    "request": {
        "page_no": int(page_no),
        "page_size": int(page_size),
        "tag_ids": tag_ids or None,
        "is_member": int(is_member) if is_member else None,
        "created_at_start": int(created_at_start) if created_at_start else None,
        "created_at_end": int(created_at_end) if created_at_end else None,
        "created_member_at_start": int(created_member_at_start) if created_member_at_start else None,
        "created_member_at_end": int(created_member_at_end) if created_member_at_end else None,
        "has_mobile": True if has_mobile == "true" else False if has_mobile == "false" else None,
    },
    "success": int(http_status) // 100 == 2 and is_json and not bool(gw) and bool((data or {}).get("success")) and int((data or {}).get("code") or 0) == 200,
    "gw_err_code": gw.get("err_code"),
    "gw_err_msg": gw.get("err_msg"),
    "code": (data or {}).get("code"),
    "message": (data or {}).get("message"),
    "total": payload.get("total"),
    "record_count": len(payload.get("record_list") or []),
    "response": data if is_json else raw,
}, ensure_ascii=False, indent=2))
PY
