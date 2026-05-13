#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <tenant_id> <yz_open_id>" >&2
  exit 1
fi

TENANT_ID="$1"
YZ_OPEN_ID="$2"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../../../.." && pwd)"
SERVER_DIR="$REPO_ROOT/apps/server"

set -a
source "$SERVER_DIR/.env"
set +a

if [[ "${YOUZAN_AUTH_URL:-}" != http://apiproxy.xiaoyifly.com/youzan-proxy/auth/token ]]; then
  echo "Expected dev proxy YOUZAN_AUTH_URL, got: ${YOUZAN_AUTH_URL:-<empty>}" >&2
  exit 1
fi

if [[ "${YOUZAN_API_BASE_URL:-}" != http://apiproxy.xiaoyifly.com/youzan-proxy/api ]]; then
  echo "Expected dev proxy YOUZAN_API_BASE_URL, got: ${YOUZAN_API_BASE_URL:-<empty>}" >&2
  exit 1
fi

DB_URI="${JDBC_URL#jdbc:}"
DB_URI="${DB_URI%%\?*}"

read -r CLIENT_ID CLIENT_SECRET GRANT_ID <<EOF
$(PGPASSWORD="$DB_PASSWORD" psql "$DB_URI" -U "$DB_USERNAME" -At -F ' ' -c "select client_id, client_secret, grant_id from xy_youzan_credential where tenant_id='${TENANT_ID}' order by created_time desc limit 1;")
EOF

if [[ -z "${CLIENT_ID:-}" || -z "${CLIENT_SECRET:-}" || -z "${GRANT_ID:-}" ]]; then
  echo "No youzan credential found for tenant: $TENANT_ID" >&2
  exit 1
fi

ACCESS_TOKEN=$(curl -sS -X POST "$YOUZAN_AUTH_URL" \
  -H "Content-Type: application/json" \
  -d "{\"client_id\":\"$CLIENT_ID\",\"client_secret\":\"$CLIENT_SECRET\",\"authorize_type\":\"silent\",\"grant_id\":\"$GRANT_ID\"}" \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["data"]["access_token"])')

ACCOUNT_JSON=$(python3 - "$YZ_OPEN_ID" <<'PY'
import json, sys
print(json.dumps({"account_id": sys.argv[1], "account_type": 5}, ensure_ascii=False, separators=(",", ":")))
PY
)

echo "# request"
echo "tenant_id=$TENANT_ID"
echo "api=youzan.scrm.tagrelation.query/1.0.0"
echo "account=$ACCOUNT_JSON"

curl -sS -X POST "$YOUZAN_API_BASE_URL/youzan.scrm.tagrelation.query/1.0.0?access_token=$ACCESS_TOKEN" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  --data-urlencode "account=$ACCOUNT_JSON"
