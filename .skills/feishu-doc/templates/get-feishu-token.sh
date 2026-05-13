#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_feishu_common.sh"

TOKEN_ONLY=false
if [[ "${1:-}" == "--token-only" ]]; then
  TOKEN_ONLY=true
  shift
fi

load_feishu_env
TOKEN="$(fetch_feishu_token)"

if [[ "$TOKEN_ONLY" == "true" ]]; then
  printf '%s\n' "$TOKEN"
  exit 0
fi

echo "# feishu auth"
echo "app_id=$FEISHU_APP_ID"
echo "access_token=$(mask_token "$TOKEN")"
