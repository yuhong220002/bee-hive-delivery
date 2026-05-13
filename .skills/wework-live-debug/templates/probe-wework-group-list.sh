#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <tenant_id> [limit=20] [offset=0]" >&2
  exit 1
fi

TENANT_ID="$1"
LIMIT="${2:-20}"
OFFSET="${3:-0}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ACCESS_TOKEN="$(bash "$SCRIPT_DIR/get-wework-token.sh" --token-only "$TENANT_ID")"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"
load_wework_env

echo "# request"
echo "tenant_id=$TENANT_ID"
echo "api=/cgi-bin/externalcontact/groupchat/list"
echo "limit=$LIMIT"
echo "offset=$OFFSET"

curl -sS -X POST "$WEWORK_API_URL/cgi-bin/externalcontact/groupchat/list?access_token=$ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"limit\":$LIMIT,\"offset\":$OFFSET}"
