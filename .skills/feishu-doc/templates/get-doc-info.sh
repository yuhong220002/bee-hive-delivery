#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_feishu_common.sh"

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <document_id>" >&2
  exit 1
fi

DOC_ID="$1"
TOKEN="$(fetch_feishu_token)"

BODY="$(curl -sS -X GET "$FEISHU_API_BASE/docx/v1/documents/$DOC_ID" \
  -H "Authorization: Bearer $TOKEN")"

python3 - "$BODY" <<'PY'
import json, sys
raw = sys.argv[1]
try:
    data = json.loads(raw)
except json.JSONDecodeError:
    print(f"Error: non-JSON response\n{raw}")
    sys.exit(3)

if data.get("code", -1) != 0:
    print(f"Error: code={data.get('code')}, msg={data.get('msg')}")
    sys.exit(1)

doc = (data.get("data") or {}).get("document") or {}
print(json.dumps({
    "document_id": doc.get("document_id", ""),
    "revision_id": doc.get("revision_id", ""),
    "title": doc.get("title", ""),
}, ensure_ascii=False, indent=2))
PY
