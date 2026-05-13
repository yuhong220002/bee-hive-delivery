#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_feishu_common.sh"

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <document_id> <json_blocks_file>" >&2
  echo "  document_id      Target document ID" >&2
  echo "  json_blocks_file Path to JSON file containing blocks array" >&2
  echo "" >&2
  echo "Example JSON file content:" >&2
  echo '  {"children":[{"block_type":2,"text":{"elements":[{"text_run":{"content":"Hello"}}]}}],"index":-1}' >&2
  exit 1
fi

DOC_ID="$1"
BLOCKS_FILE="$2"

if [[ ! -f "$BLOCKS_FILE" ]]; then
  echo "Error: file not found: $BLOCKS_FILE" >&2
  exit 1
fi

TOKEN="$(fetch_feishu_token)"

BODY="$(curl -sS -X POST "$FEISHU_API_BASE/docx/v1/documents/$DOC_ID/blocks/$DOC_ID/children" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d @"$BLOCKS_FILE")"

python3 - "$DOC_ID" "$BODY" <<'PY'
import json, sys

doc_id, raw = sys.argv[1], sys.argv[2]
try:
    data = json.loads(raw)
except json.JSONDecodeError:
    print(f"Error: non-JSON response\n{raw}")
    sys.exit(3)

if data.get("code", -1) != 0:
    print(f"Error: code={data.get('code')}, msg={data.get('msg')}")
    sys.exit(1)

children = (data.get("data") or {}).get("children") or []
print(json.dumps({
    "success": True,
    "document_id": doc_id,
    "blocks_created": len(children),
    "block_ids": [c.get("block_id", "") for c in children],
}, ensure_ascii=False, indent=2))
PY
