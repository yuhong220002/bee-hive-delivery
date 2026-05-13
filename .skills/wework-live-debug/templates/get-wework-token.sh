#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_wework_common.sh"

TOKEN_ONLY=0
if [[ "${1:-}" == "--token-only" ]]; then
  TOKEN_ONLY=1
  shift
fi

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 [--token-only] <tenant_id>" >&2
  exit 1
fi

TENANT_ID="$1"
ACCESS_TOKEN="$(fetch_wework_token "$TENANT_ID")"

if [[ "$TOKEN_ONLY" == "1" ]]; then
  printf '%s\n' "$ACCESS_TOKEN"
  exit 0
fi

echo "# request"
echo "tenant_id=$TENANT_ID"
echo "api=/cgi-bin/gettoken"
echo "corp_id=$WEWORK_CORP_ID"
echo "agent_id=$WEWORK_AGENT_ID"
echo
echo "# response"
echo "access_token=$(mask_token "$ACCESS_TOKEN")"
