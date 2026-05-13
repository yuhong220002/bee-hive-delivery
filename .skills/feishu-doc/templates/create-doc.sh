#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_feishu_common.sh"

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <title> [folder_token]" >&2
  echo "  title        Document title (max 800 chars)" >&2
  echo "  folder_token Target folder token (optional, uses FEISHU_FOLDER_TOKEN from .env)" >&2
  exit 1
fi

TITLE="$1"
FOLDER_TOKEN="${2:-${FEISHU_FOLDER_TOKEN:-}}"

TOKEN="$(fetch_feishu_token)"

BODY="$(curl -sS -X POST "$FEISHU_API_BASE/docx/v1/documents" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "$(python3 -c "
import json, sys
payload = {'title': sys.argv[1]}
if sys.argv[2]:
    payload['folder_token'] = sys.argv[2]
print(json.dumps(payload))
" "$TITLE" "$FOLDER_TOKEN")")"

python3 - "$TITLE" "$BODY" <<'PY'
import json, sys

title, raw = sys.argv[1], sys.argv[2]
try:
    data = json.loads(raw)
except json.JSONDecodeError:
    print(f"Error: non-JSON response\n{raw}")
    sys.exit(3)

if data.get("code", -1) != 0:
    print(f"Error: code={data.get('code')}, msg={data.get('msg')}")
    sys.exit(1)

doc = (data.get("data") or {}).get("document") or {}
doc_id = doc.get("document_id", "")
rev = doc.get("revision_id", "")
doc_title = doc.get("title", title)

print(json.dumps({
    "success": True,
    "document_id": doc_id,
    "revision_id": rev,
    "title": doc_title,
    "url": f"https://feishu.cn/docx/{doc_id}",
}, ensure_ascii=False, indent=2))
PY
