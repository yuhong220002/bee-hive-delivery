#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <tenant_id> <chat_id> [need_name=1]" >&2
  exit 1
fi

TENANT_ID="$1"
CHAT_ID="$2"
NEED_NAME="${3:-1}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ACCESS_TOKEN="$(bash "$SCRIPT_DIR/get-wework-token.sh" --token-only "$TENANT_ID")"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"
load_wework_env

echo "# request"
echo "tenant_id=$TENANT_ID"
echo "api=/cgi-bin/externalcontact/groupchat/get"
echo "chat_id=$CHAT_ID"
echo "need_name=$NEED_NAME"

curl -sS -X POST "$WEWORK_API_URL/cgi-bin/externalcontact/groupchat/get?access_token=$ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"chat_id\":\"$CHAT_ID\",\"need_name\":$NEED_NAME}"
