#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../.." && pwd)"
ENV_FILE="$ROOT_DIR/apps/server/.env"

if [[ -f "$ENV_FILE" ]]; then
  set -a
  source "$ENV_FILE"
  set +a
fi

TOKEN="${1:-}"
WXID="${2:-}"
JUZI_API_URL="${JUZI_API_URL:-https://aa-hub.ddregion.com}"

if [[ -z "$TOKEN" || -z "$WXID" ]]; then
  echo "usage: bash .opencode/skills/juzi-live-debug/templates/probe-juzi-contact-by-wxid.sh <token> <contactId>" >&2
  exit 1
fi

MASKED_TOKEN="${TOKEN:0:3}****${TOKEN: -3}"
URL="$JUZI_API_URL/contact/list?token=$TOKEN&current=1&pageSize=1&wxid=$WXID"

printf 'juzi_contact_list token=%s wxid=%s url=%s\n' "$MASKED_TOKEN" "$WXID" "$URL"
curl --silent --show-error "$URL"
