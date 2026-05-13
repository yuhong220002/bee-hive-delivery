@echo off
:: 停止脚本 - Windows

echo 停止所有开发服务...

:: 查找并停止 node 进程 (通过端口判断)
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :29000') do (
    echo 停止 Mock Server ^(PID: %%a^)...
    taskkill /F /PID %%a >nul 2>&1
)

for /f "tokens=5" %%a in ('netstat -ano ^| findstr :5173') do (
    echo 停止 Web ^(PID: %%a^)...
    taskkill /F /PID %%a >nul 2>&1
)

:: 也尝试停止 Vite
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :5173') do (
    taskkill /F /IM node.exe /PID %%a >nul 2>&1
)

echo 已停止所有服务
pause
