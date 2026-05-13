#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 3 ]]; then
  echo "Usage: $0 <tenant_id> <external_userid> <source_agentid>" >&2
  exit 1
fi

TENANT_ID="$1"
EXTERNAL_USER_ID="$2"
SOURCE_AGENT_ID="$3"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ACCESS_TOKEN="$(bash "$SCRIPT_DIR/get-wework-token.sh" --token-only "$TENANT_ID")"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"
load_wework_env

echo "# request"
echo "tenant_id=$TENANT_ID"
echo "api=/cgi-bin/externalcontact/from_service_external_userid"
echo "external_userid=$EXTERNAL_USER_ID"
echo "source_agentid=$SOURCE_AGENT_ID"

curl -sS -X POST "$WEWORK_API_URL/cgi-bin/externalcontact/from_service_external_userid?access_token=$ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"external_userid\":\"$EXTERNAL_USER_ID\",\"source_agentid\":$SOURCE_AGENT_ID}"
