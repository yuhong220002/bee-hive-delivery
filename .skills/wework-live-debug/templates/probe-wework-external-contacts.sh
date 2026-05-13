#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <tenant_id> <userid> [limit=1000] [cursor]" >&2
  exit 1
fi

TENANT_ID="$1"
USER_ID="$2"
LIMIT="${3:-1000}"
CURSOR="${4:-}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ACCESS_TOKEN="$(bash "$SCRIPT_DIR/get-wework-token.sh" --token-only "$TENANT_ID")"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"
load_wework_env

echo "# request"
echo "tenant_id=$TENANT_ID"
echo "api=/cgi-bin/externalcontact/list"
echo "userid=$USER_ID"
echo "limit=$LIMIT"
if [[ -n "$CURSOR" ]]; then
  echo "cursor=$CURSOR"
fi

args=(
  -sS -G "$WEWORK_API_URL/cgi-bin/externalcontact/list"
  --data-urlencode "access_token=$ACCESS_TOKEN"
  --data-urlencode "userid=$USER_ID"
  --data-urlencode "limit=$LIMIT"
)
if [[ -n "$CURSOR" ]]; then
  args+=(--data-urlencode "cursor=$CURSOR")
fi

curl "${args[@]}"
