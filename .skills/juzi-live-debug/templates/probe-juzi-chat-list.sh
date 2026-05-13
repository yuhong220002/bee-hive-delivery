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
PAGE_SIZE="${2:-200}"
ITERATOR="${3:-}"
JUZI_API_URL="${JUZI_API_URL:-https://aa-hub.ddregion.com}"

if [[ -z "$TOKEN" ]]; then
  echo "usage: bash .opencode/skills/juzi-live-debug/templates/probe-juzi-chat-list.sh <token> [pageSize] [iterator]" >&2
  exit 1
fi

MASKED_TOKEN="${TOKEN:0:3}****${TOKEN: -3}"
URL="$JUZI_API_URL/chat/list?token=$TOKEN&pageSize=$PAGE_SIZE"
if [[ -n "$ITERATOR" ]]; then
  URL="$URL&iterator=$ITERATOR"
fi

printf 'juzi_chat_list token=%s pageSize=%s iterator=%s url=%s\n' "$MASKED_TOKEN" "$PAGE_SIZE" "$ITERATOR" "$URL"
curl --silent --show-error "$URL"
