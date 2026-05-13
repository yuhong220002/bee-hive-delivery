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
WECOM_USER_ID="${2:-}"
EXTERNAL_USER_ID="${3:-}"
TEXT="${4:-}"
CORP_ID="${5:-}"
EXTERNAL_REQUEST_ID="${6:-codex-sendbywecom-$(date +%s)}"
JUZI_API_URL="${JUZI_API_URL:-https://aa-hub.ddregion.com}"

if [[ -z "$TOKEN" || -z "$WECOM_USER_ID" || -z "$EXTERNAL_USER_ID" || -z "$TEXT" ]]; then
  echo "usage: bash .skills/juzi-live-debug/templates/probe-juzi-send-by-wecom.sh <token> <wecomUserId> <externalUserId> <text> [corpId] [externalRequestId]" >&2
  exit 1
fi

MASKED_TOKEN="${TOKEN:0:3}****${TOKEN: -3}"
URL="$JUZI_API_URL/message/sendByWecom"

if command -v jq >/dev/null 2>&1; then
  BODY="$(jq -n \
    --arg token "$TOKEN" \
    --arg wecomUserId "$WECOM_USER_ID" \
    --arg externalUserId "$EXTERNAL_USER_ID" \
    --arg text "$TEXT" \
    --arg externalRequestId "$EXTERNAL_REQUEST_ID" \
    --arg corpId "$CORP_ID" \
    '{
      token: $token,
      wecomUserId: $wecomUserId,
      externalUserId: $externalUserId,
      externalRequestId: $externalRequestId,
      messageType: 0,
      payload: {text: $text}
    } + (if $corpId == "" then {} else {corpId: $corpId} end)')"
else
  if [[ -n "$CORP_ID" ]]; then
    BODY="{\"token\":\"$TOKEN\",\"wecomUserId\":\"$WECOM_USER_ID\",\"externalUserId\":\"$EXTERNAL_USER_ID\",\"externalRequestId\":\"$EXTERNAL_REQUEST_ID\",\"corpId\":\"$CORP_ID\",\"messageType\":0,\"payload\":{\"text\":\"$TEXT\"}}"
  else
    BODY="{\"token\":\"$TOKEN\",\"wecomUserId\":\"$WECOM_USER_ID\",\"externalUserId\":\"$EXTERNAL_USER_ID\",\"externalRequestId\":\"$EXTERNAL_REQUEST_ID\",\"messageType\":0,\"payload\":{\"text\":\"$TEXT\"}}"
  fi
fi

printf 'juzi_send_by_wecom token=%s wecomUserId=%s externalUserId=%s corpId=%s url=%s externalRequestId=%s\n' \
  "$MASKED_TOKEN" "$WECOM_USER_ID" "$EXTERNAL_USER_ID" "${CORP_ID:-}" "$URL" "$EXTERNAL_REQUEST_ID"
printf 'request_body=%s\n' "$(printf '%s' "$BODY" | sed "s/$TOKEN/$MASKED_TOKEN/g")"

curl --silent --show-error \
  --header 'Content-Type: application/json' \
  --data "$BODY" \
  "$URL"
