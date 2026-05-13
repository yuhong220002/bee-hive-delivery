#!/usr/bin/env python3
"""
Usage: md-to-feishu.py [--doc-id DOC_ID] [--title TITLE] <markdown_file>

Convert a local Markdown file into a Feishu online document with native tables.

Modes:
  --doc-id   Rewrite an existing document (clears all content first)
  (default)  Create a brand-new document

Token: reads from .skills/feishu-doc/.user_token_cache, auto-refreshes via
       refresh_token if the cache file has one.

Scope required: docx:document docx:document.block:convert drive:drive
"""

import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

SKILL_DIR = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
)
_CACHE = os.path.join(SKILL_DIR, ".user_token_cache")
_ENV = os.path.join(SKILL_DIR, ".env")
BASE = "https://open.feishu.cn/open-apis"
MAX_DESCENDANT_BATCH = 500


def _load_env():
    env = {}
    with open(_ENV) as f:
        for line in f:
            line = line.strip()
            if "=" in line and not line.startswith("#"):
                k, v = line.split("=", 1)
                env[k.strip()] = v.strip().strip('"').strip("'")
    return env


def _read_cache():
    if not os.path.isfile(_CACHE):
        return None
    with open(_CACHE) as f:
        return json.load(f)


def _write_cache(data):
    with open(_CACHE, "w") as f:
        json.dump(data, f)


def _get_token():
    cache = _read_cache()
    if not cache or not cache.get("access_token"):
        print("No cached token. Run login-feishu.sh first.", file=sys.stderr)
        sys.exit(1)
    return cache["access_token"]


def _refresh_token():
    cache = _read_cache()
    if not cache or not cache.get("refresh_token"):
        return False
    env = _load_env()
    body = json.dumps({
        "app_id": env["FEISHU_APP_ID"],
        "app_secret": env["FEISHU_APP_SECRET"],
    }).encode()
    req = urllib.request.Request(
        f"{BASE}/auth/v3/app_access_token/internal",
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=10) as r:
        app_token = json.loads(r.read())["app_access_token"]

    body2 = json.dumps({
        "grant_type": "refresh_token",
        "refresh_token": cache["refresh_token"],
    }).encode()
    req2 = urllib.request.Request(
        f"{BASE}/authen/v1/oidc/refresh_access_token",
        data=body2,
        headers={
            "Authorization": f"Bearer {app_token}",
            "Content-Type": "application/json",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req2, timeout=10) as r2:
            result = json.loads(r2.read())
    except urllib.error.HTTPError:
        return False
    if result.get("code") != 0:
        return False
    _write_cache(result["data"])
    return True


def _api(method, path, body=None, retry_on_401=True):
    token = _get_token()
    url = f"{BASE}{path}"
    data = json.dumps(body).encode() if body else None
    req = urllib.request.Request(
        url, data=data,
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json; charset=utf-8",
        },
        method=method,
    )
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            result = json.loads(r.read())
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", errors="replace")
        if e.code == 401 and retry_on_401:
            if _refresh_token():
                return _api(method, path, body, retry_on_401=False)
        print(f"HTTP {e.code}: {raw[:300]}", file=sys.stderr)
        sys.exit(1)
    if result.get("code") != 0:
        if result.get("code") == 99991679 and retry_on_401:
            if _refresh_token():
                return _api(method, path, body, retry_on_401=False)
        print(f"API error {result.get('code')}: {result.get('msg', '')}", file=sys.stderr)
        sys.exit(1)
    return result


def create_doc(title):
    r = _api("POST", "/docx/v1/documents", {"title": title})
    doc_id = r["data"]["document"]["document_id"]
    return doc_id


def delete_children(doc_id):
    page = _api("GET", f"/docx/v1/documents/{doc_id}/blocks?page_size=1")
    items = page["data"].get("items", [])
    if not items:
        return
    children = items[0].get("children", [])
    for bid in reversed(children):
        try:
            _api("DELETE", f"/docx/v1/documents/{doc_id}/blocks/{bid}?document_revision_id=-1")
        except SystemExit:
            pass


def convert_md(md_text):
    r = _api("POST", "/docx/v1/documents/blocks/convert", {
        "content_type": "markdown",
        "content": md_text,
    })
    return r["data"]


def _strip_readonly(block):
    b = dict(block)
    if b.get("block_type") == 31 and "table" in b:
        t = dict(b["table"])
        if "property" in t:
            p = dict(t["property"])
            p.pop("merge_info", None)
            t["property"] = p
        b["table"] = t
    return b


def insert_blocks(doc_id, first_ids, all_blocks):
    lookup = {b["block_id"]: b for b in all_blocks}

    def tree(bid):
        node = lookup.get(bid)
        if not node:
            return []
        out = [node]
        for c in node.get("children", []):
            out.extend(tree(c))
        return out

    batch, batch_ids = [], []
    for fid in first_ids:
        nodes = tree(fid)
        if len(batch) + len(nodes) > MAX_DESCENDANT_BATCH and batch:
            _flush(doc_id, batch_ids, batch)
            batch, batch_ids = [], []
        batch.extend(nodes)
        batch_ids.append(fid)
    if batch:
        _flush(doc_id, batch_ids, batch)


def _flush(doc_id, first_ids, blocks):
    cleaned = [_strip_readonly(b) for b in blocks]
    _api("POST", f"/docx/v1/documents/{doc_id}/blocks/{doc_id}/descendant?document_revision_id=-1", {
        "children_id": first_ids,
        "descendants": cleaned,
    })
    print(f"  inserted {len(cleaned)} blocks")


def set_title(doc_id, title):
    _api("PATCH", f"/docx/v1/documents/{doc_id}/blocks/{doc_id}", {
        "update_text_elements": {
            "elements": [{"text_run": {"content": title}}]
        }
    })


def parse_args():
    doc_id = None
    title = None
    positional = []

    argv = sys.argv[1:]
    i = 0
    while i < len(argv):
        if argv[i] == "--doc-id" and i + 1 < len(argv):
            doc_id = argv[i + 1]
            i += 2
        elif argv[i] == "--title" and i + 1 < len(argv):
            title = argv[i + 1]
            i += 2
        elif argv[i] in ("-h", "--help"):
            print(__doc__.strip())
            sys.exit(0)
        else:
            positional.append(argv[i])
            i += 1

    if len(positional) != 1:
        print("Usage: md-to-feishu.py [--doc-id ID] [--title TITLE] <file.md>", file=sys.stderr)
        sys.exit(1)

    return positional[0], doc_id, title


def main():
    md_path, doc_id, title = parse_args()

    if not os.path.isfile(md_path):
        print(f"File not found: {md_path}", file=sys.stderr)
        sys.exit(1)

    with open(md_path, encoding="utf-8") as f:
        md_text = f.read()

    derived_title = title or os.path.splitext(os.path.basename(md_path))[0]

    if not doc_id:
        doc_id = create_doc(derived_title)
        print(f"Created doc: {doc_id}")
    else:
        delete_children(doc_id)
        print(f"Cleared doc: {doc_id}")
        set_title(doc_id, derived_title)

    conv = convert_md(md_text)
    first_ids = conv.get("first_level_block_ids", [])
    blocks = conv.get("blocks", [])
    tables = sum(1 for b in blocks if b.get("block_type") == 31)

    print(f"Converted {len(md_text)} chars → {len(blocks)} blocks ({tables} tables)")

    if not blocks:
        print("Convert API returned zero blocks, aborting.", file=sys.stderr)
        sys.exit(1)

    insert_blocks(doc_id, first_ids, blocks)

    print(f"\n✅ https://feishu.cn/docx/{doc_id}")


if __name__ == "__main__":
    main()
