#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/_feishu_common.sh"

# ============================================================
# 飞书 OAuth 登录流程
# 1. 启动本地 HTTP 服务器监听回调
# 2. 打开浏览器让用户授权
# 3. 自动捕获 code
# 4. 换取 user_access_token 并缓存
# ============================================================

REDIRECT_URI="http://localhost:9292/callback"
TOKEN_CACHE="$SKILL_DIR/.user_token_cache"
export SKILL_DIR

load_feishu_env

echo "# Step 1: Starting local callback server on :9292 ..."

CODE=""
STATE="$(python3 -c 'import secrets; print(secrets.token_hex(8))')"

# Start Python HTTP server in background to capture the OAuth callback
CAPTURED_FILE="$(mktemp)"
python3 - "$CAPTURED_FILE" <<'PY_SERVER' &
import http.server
import sys
import urllib.parse
import json

captured_file = sys.argv[1]

class OAuthHandler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        parsed = urllib.parse.urlparse(self.path)
        params = urllib.parse.parse_qs(parsed.query)

        if parsed.path == "/callback":
            code = params.get("code", [""])[0]
            state = params.get("state", [""])[0]

            with open(captured_file, "w") as f:
                json.dump({"code": code, "state": state}, f)

            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.end_headers()
            self.wfile.write("<html><body><h2>✅ 授权成功！可以关闭此页面了。</h2></body></html>".encode())
        else:
            self.send_response(404)
            self.end_headers()

    def log_message(self, format, *args):
        pass  # suppress logs

server = http.server.HTTPServer(("127.0.0.1", 9292), OAuthHandler)
server.handle_request()  # handle exactly one request then exit
PY_SERVER

SERVER_PID=$!
sleep 1

if ! kill -0 "$SERVER_PID" 2>/dev/null; then
    echo "Error: failed to start callback server" >&2
    exit 1
fi

cleanup() {
    kill "$SERVER_PID" 2>/dev/null || true
}
trap cleanup EXIT

SCOPES="docx:document docx:document.block:convert drive:drive contact:user.employee_id:readonly"
ENCODED_SCOPES="$(python3 -c 'import sys,urllib.parse; print(urllib.parse.quote(sys.argv[1], safe=""))' "$SCOPES")"

AUTH_URL="https://open.feishu.cn/open-apis/authen/v1/authorize?app_id=${FEISHU_APP_ID}&redirect_uri=$(python3 -c 'import sys,urllib.parse; print(urllib.parse.quote(sys.argv[1]))' "$REDIRECT_URI")&state=${STATE}&scope=${ENCODED_SCOPES}"

echo "# Step 2: Opening browser for authorization ..."
echo "# URL: $AUTH_URL"
echo ""

python3 -c "import sys,webbrowser; webbrowser.open(sys.argv[1])" "$AUTH_URL" 2>/dev/null || true

echo "# Waiting for authorization callback ..."
echo "# If browser did not open, manually visit the URL above."
echo ""

# Wait up to 120 seconds for the callback
for i in $(seq 1 120); do
    if [[ -s "$CAPTURED_FILE" ]]; then
        break
    fi
    sleep 1
done

if [[ ! -s "$CAPTURED_FILE" ]]; then
    echo "Error: timed out waiting for authorization callback" >&2
    exit 1
fi

echo "# Step 3: Exchanging code for user_access_token ..."

CAPTURED_JSON="$(cat "$CAPTURED_FILE")"
CODE="$(python3 -c 'import json,sys; print(json.load(sys.stdin)["code"])' <<<"$CAPTURED_JSON")"
rm -f "$CAPTURED_FILE"

if [[ -z "$CODE" ]]; then
    echo "Error: no authorization code received" >&2
    exit 1
fi

# First get app_access_token
APP_TOKEN_BODY="$(curl -sS -X POST "https://open.feishu.cn/open-apis/auth/v3/app_access_token/internal" \
  -H "Content-Type: application/json" \
  -d "{\"app_id\":\"$FEISHU_APP_ID\",\"app_secret\":\"$FEISHU_APP_SECRET\"}")"

APP_TOKEN="$(python3 - "$APP_TOKEN_BODY" <<'PY'
import json, sys
data = json.loads(sys.argv[1])
if data.get("code", -1) != 0:
    print("Error getting app_token: {}".format(data.get("msg")), file=sys.stderr)
    sys.exit(1)
print(data.get("app_access_token", ""))
PY
)"

# Exchange code for user_access_token
USER_TOKEN_BODY="$(curl -sS -X POST "https://open.feishu.cn/open-apis/authen/v1/oidc/access_token" \
  -H "Authorization: Bearer $APP_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"grant_type\":\"authorization_code\",\"code\":\"$CODE\",\"redirect_uri\":\"$REDIRECT_URI\"}")"

python3 - "$USER_TOKEN_BODY" <<'PY'
import json, sys

data = json.loads(sys.argv[1])
if data.get("code", -1) != 0:
    print("Error: code={}, msg={}".format(data.get("code"), data.get("msg")), file=sys.stderr)
    sys.exit(1)

payload = data.get("data", {})
token = payload.get("access_token", "")
expires = payload.get("expires_in", 0)
refresh = payload.get("refresh_token", "")

if not token:
    print("Error: empty user_access_token", file=sys.stderr)
    sys.exit(2)

masked = token[:6] + "..." + token[-4:] if len(token) > 12 else "***"

print(json.dumps({
    "success": True,
    "user_access_token_masked": masked,
    "expires_in": expires,
    "has_refresh_token": bool(refresh),
}, ensure_ascii=False, indent=2))

# Write cache file for other scripts to use
import os
cache_path = os.path.join(os.environ.get("SKILL_DIR", ""), ".user_token_cache")
with open(cache_path, "w") as f:
    json.dump({
        "access_token": token,
        "expires_in": expires,
        "refresh_token": refresh,
    }, f)
PY
