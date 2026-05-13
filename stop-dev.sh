#!/bin/bash
# 停止脚本 - Linux/macOS

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

if [ -f "$SCRIPT_DIR/.dev-pids" ]; then
    read -r MOCK_PID WEB_PID < "$SCRIPT_DIR/.dev-pids"
    echo "停止 Mock Server (PID: $MOCK_PID)..."
    kill $MOCK_PID 2>/dev/null || true
    echo "停止 Web (PID: $WEB_PID)..."
    kill $WEB_PID 2>/dev/null || true
    rm -f "$SCRIPT_DIR/.dev-pids"
    echo "已停止所有服务"
else
    echo "未找到运行中的服务进程"
fi
