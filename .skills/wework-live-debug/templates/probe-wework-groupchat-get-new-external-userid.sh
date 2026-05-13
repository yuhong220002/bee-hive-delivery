#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 3 ]]; then
  echo "Usage: $0 <wework_access_token> <chat_id> <external_userid_list_json>" >&2
  exit 1
fi

WEWORK_ACCESS_TOKEN="$1"
CHAT_ID="$2"
EXTERNAL_USER_ID_LIST_JSON="$3"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"
load_wework_env

echo "# request"
echo "api=/cgi-bin/externalcontact/groupchat/get_new_external_userid"
echo "chat_id=$CHAT_ID"
echo "external_userid_list=$EXTERNAL_USER_ID_LIST_JSON"

curl -sS -X POST "$WEWORK_API_URL/cgi-bin/externalcontact/groupchat/get_new_external_userid?access_token=$WEWORK_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"chat_id\":\"$CHAT_ID\",\"external_userid_list\":$EXTERNAL_USER_ID_LIST_JSON}"
