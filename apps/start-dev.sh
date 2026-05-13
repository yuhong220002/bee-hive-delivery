#!/bin/bash
# 一键启动脚本 - Linux/macOS
# 同时启动 mock-server 和 web 开发服务器

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$SCRIPT_DIR/.."
LOG_DIR="$ROOT_DIR/logs"
mkdir -p "$LOG_DIR"

echo "=========================================="
echo "  xiaoyi-gen2 开发环境启动"
echo "=========================================="

# 启动 mock-server
echo ""
echo "[1/2] 启动 Mock Server (端口 29000)..."
cd "$ROOT_DIR/apps/mock-server"
npm run dev > "$LOG_DIR/mock-server.log" 2>&1 &
MOCK_PID=$!
echo "  Mock Server PID: $MOCK_PID"

# 等待 mock-server 启动
sleep 2
if ! kill -0 $MOCK_PID 2>/dev/null; then
    echo "  [错误] Mock Server 启动失败，请查看 logs/mock-server.log"
    exit 1
fi
echo "  Mock Server 已启动"

# 启动 web
echo ""
echo "[2/2] 启动 Web 开发服务器 (端口 5173)..."
cd "$ROOT_DIR/apps/web"
npm run dev > "$LOG_DIR/web.log" 2>&1 &
WEB_PID=$!
echo "  Web PID: $WEB_PID"

# 等待 web 启动
sleep 3
if ! kill -0 $WEB_PID 2>/dev/null; then
    echo "  [错误] Web 启动失败，请查看 logs/web.log"
    kill $MOCK_PID 2>/dev/null || true
    exit 1
fi
echo "  Web 已启动"

echo ""
echo "=========================================="
echo "  服务已全部启动"
echo "=========================================="
echo "  Mock Server: http://localhost:29000"
echo "  Web:         http://localhost:5173"
echo ""
echo "  日志文件: logs/mock-server.log, logs/web.log"
echo ""
echo "  停止所有服务: ./stop-dev.sh"
echo "=========================================="

# 保存 PID 以便后续停止
echo "$MOCK_PID $WEB_PID" > "$ROOT_DIR/.dev-pids"
