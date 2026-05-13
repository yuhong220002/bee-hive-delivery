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
CHAT_ID="${2:-}"
JUZI_API_URL="${JUZI_API_URL:-https://aa-hub.ddregion.com}"

if [[ -z "$TOKEN" || -z "$CHAT_ID" ]]; then
  echo "usage: bash .opencode/skills/juzi-live-debug/templates/probe-juzi-chat-get.sh <token> <chatId>" >&2
  exit 1
fi

MASKED_TOKEN="${TOKEN:0:3}****${TOKEN: -3}"
URL="$JUZI_API_URL/chat/get?token=$TOKEN&chatId=$CHAT_ID"

printf 'juzi_chat_get token=%s chatId=%s url=%s\n' "$MASKED_TOKEN" "$CHAT_ID" "$URL"
curl --silent --show-error "$URL"
