#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <tenant_id> <department_id> [fetch_child=1] [status=0]" >&2
  exit 1
fi

TENANT_ID="$1"
DEPARTMENT_ID="$2"
FETCH_CHILD="${3:-1}"
STATUS="${4:-0}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ACCESS_TOKEN="$(bash "$SCRIPT_DIR/get-wework-token.sh" --token-only "$TENANT_ID")"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"
load_wework_env

echo "# request"
echo "tenant_id=$TENANT_ID"
echo "api=/cgi-bin/user/list"
echo "department_id=$DEPARTMENT_ID"
echo "fetch_child=$FETCH_CHILD"
echo "status=$STATUS"

curl -sS -G "$WEWORK_API_URL/cgi-bin/user/list" \
  --data-urlencode "access_token=$ACCESS_TOKEN" \
  --data-urlencode "department_id=$DEPARTMENT_ID" \
  --data-urlencode "fetch_child=$FETCH_CHILD" \
  --data-urlencode "status=$STATUS"
