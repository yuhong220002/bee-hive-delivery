#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../../../.." && pwd)"
SERVER_DIR="$REPO_ROOT/apps/server"

load_wework_env() {
  set -a
  # shellcheck disable=SC1091
  source "$SERVER_DIR/.env"
  set +a

  if [[ "${WEWORK_API_URL:-}" != http://apiproxy.xiaoyifly.com/wecom-proxy ]]; then
    echo "Expected dev proxy WEWORK_API_URL, got: ${WEWORK_API_URL:-<empty>}" >&2
    exit 1
  fi

  DB_URI="${JDBC_URL#jdbc:}"
  DB_URI="${DB_URI%%\?*}"
  export DB_URI
}

read_wework_config() {
  local tenant_id="$1"
  load_wework_env

  local row
  row="$(PGPASSWORD="$DB_PASSWORD" psql "$DB_URI" -U "$DB_USERNAME" -At -F $'\t' \
    -c "select corp_id, agent_id, secret, enabled from xy_wework_config where tenant_id='${tenant_id}' order by created_time desc limit 1;")"

  if [[ -z "$row" ]]; then
    echo "No wework config found for tenant: $tenant_id" >&2
    exit 1
  fi

  IFS=$'\t' read -r WEWORK_CORP_ID WEWORK_AGENT_ID WEWORK_SECRET WEWORK_ENABLED <<<"$row"
  export WEWORK_CORP_ID WEWORK_AGENT_ID WEWORK_SECRET WEWORK_ENABLED

  if [[ -z "${WEWORK_CORP_ID:-}" || -z "${WEWORK_AGENT_ID:-}" || -z "${WEWORK_SECRET:-}" ]]; then
    echo "Incomplete wework config for tenant: $tenant_id" >&2
    exit 1
  fi

  if [[ "${WEWORK_ENABLED,,}" != "t" && "${WEWORK_ENABLED,,}" != "true" && "${WEWORK_ENABLED}" != "1" ]]; then
    echo "Wework config is disabled for tenant: $tenant_id" >&2
    exit 1
  fi
}

fetch_wework_token() {
  local tenant_id="$1"
  read_wework_config "$tenant_id"

  curl -sS -G "$WEWORK_API_URL/cgi-bin/gettoken" \
    --data-urlencode "corpid=$WEWORK_CORP_ID" \
    --data-urlencode "corpsecret=$WEWORK_SECRET" \
    | python3 -c 'import json,sys; data=json.load(sys.stdin); assert data.get("errcode")==0, data; print(data["access_token"])'
}

mask_token() {
  local token="$1"
  python3 - "$token" <<'PY'
import sys
token=sys.argv[1]
if len(token) <= 12:
    print(token)
else:
    print(f"{token[:6]}...{token[-6:]}")
PY
}
