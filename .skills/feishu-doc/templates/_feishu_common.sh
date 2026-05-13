#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SKILL_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

load_feishu_env() {
  if [[ ! -f "$SKILL_DIR/.env" ]]; then
    echo "Error: $SKILL_DIR/.env not found. Copy .env.example and fill in credentials." >&2
    exit 1
  fi

  set -a
  # shellcheck disable=SC1091
  source "$SKILL_DIR/.env"
  set +a

  if [[ -z "${FEISHU_APP_ID:-}" || -z "${FEISHU_APP_SECRET:-}" ]]; then
    echo "Error: FEISHU_APP_ID or FEISHU_APP_SECRET is empty in .env" >&2
    exit 1
  fi
}

fetch_feishu_token() {
  load_feishu_env

  if [[ "${FEISHU_AUTH_TYPE:-tenant}" == "user" ]]; then
    _fetch_user_token
    return
  fi

  _fetch_tenant_token
}

_fetch_tenant_token() {
  local body
  body="$(curl -sS -X POST "https://open.feishu.cn/open-apis/auth/v3/tenant_access_token/internal" \
    -H "Content-Type: application/json" \
    -d "{\"app_id\":\"$FEISHU_APP_ID\",\"app_secret\":\"$FEISHU_APP_SECRET\"}")"

  local token
  token="$(python3 - "$body" <<'PY'
import json, sys
data = json.loads(sys.argv[1])
if data.get("code", -1) != 0:
    print("Error: code={}, msg={}".format(data.get("code"), data.get("msg")), file=sys.stderr)
    sys.exit(1)
t = data.get("tenant_access_token", "")
if not t:
    print("Error: empty token in response", file=sys.stderr)
    sys.exit(2)
print(t)
PY
)"

  printf '%s' "$token"
}

_fetch_user_token() {
  local cache_file="$SKILL_DIR/.user_token_cache"
  if [[ ! -f "$cache_file" ]]; then
    echo "Error: no user token cache. Run login-feishu.sh first." >&2
    exit 1
  fi

  python3 - "$cache_file" <<'PY'
import json, sys, time
with open(sys.argv[1]) as f:
    cache = json.load(f)
token = cache.get("access_token", "")
if not token:
    print("Error: empty cached user token. Run login-feishu.sh again.", file=sys.stderr)
    sys.exit(1)
print(token)
PY
}

mask_token() {
  local token="$1"
  if [[ ${#token} -le 12 ]]; then
    printf '%s' "***"
  else
    printf '%s...%s' "${token:0:6}" "${token: -4}"
  fi
}

FEISHU_API_BASE="https://open.feishu.cn/open-apis"
export FEISHU_API_BASE
