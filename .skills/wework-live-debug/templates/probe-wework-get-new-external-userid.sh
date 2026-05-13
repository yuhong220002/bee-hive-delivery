#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <wework_access_token> <external_userid_list_json>" >&2
  exit 1
fi

WEWORK_ACCESS_TOKEN="$1"
EXTERNAL_USER_ID_LIST_JSON="$2"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"
load_wework_env

echo "# request"
echo "api=/cgi-bin/externalcontact/get_new_external_userid"
echo "external_userid_list=$EXTERNAL_USER_ID_LIST_JSON"

curl -sS -X POST "$WEWORK_API_URL/cgi-bin/externalcontact/get_new_external_userid?access_token=$WEWORK_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"external_userid_list\":$EXTERNAL_USER_ID_LIST_JSON}"
