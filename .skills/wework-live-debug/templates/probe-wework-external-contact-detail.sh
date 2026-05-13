#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <tenant_id> <external_userid>" >&2
  exit 1
fi

TENANT_ID="$1"
EXTERNAL_USER_ID="$2"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ACCESS_TOKEN="$(bash "$SCRIPT_DIR/get-wework-token.sh" --token-only "$TENANT_ID")"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"
load_wework_env

echo "# request"
echo "tenant_id=$TENANT_ID"
echo "api=/cgi-bin/externalcontact/get"
echo "external_userid=$EXTERNAL_USER_ID"

curl -sS -G "$WEWORK_API_URL/cgi-bin/externalcontact/get" \
  --data-urlencode "access_token=$ACCESS_TOKEN" \
  --data-urlencode "external_userid=$EXTERNAL_USER_ID"
