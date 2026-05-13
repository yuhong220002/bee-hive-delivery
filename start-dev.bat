@echo off
:: 一键启动脚本 - Windows
:: 同时启动 mock-server 和 web 开发服务器

setlocal

set "SCRIPT_DIR=%~dp0"
set "LOG_DIR=%SCRIPT_DIR%logs"

if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"

echo ==========================================
echo   xiaoyi-gen2 开发环境启动
echo ==========================================

:: 启动 mock-server
echo.
echo [1/2] 启动 Mock Server ^(端口 29000^)...
cd /d "%SCRIPT_DIR%apps\mock-server"
start /B cmd /c "npm start > ""%LOG_DIR%\mock-server.log"" 2>&1"
echo   Mock Server 已启动

:: 等待 mock-server 启动
timeout /t 2 /nobreak >nul

:: 启动 web
echo.
echo [2/2] 启动 Web 开发服务器 ^(端口 5173^)...
cd /d "%SCRIPT_DIR%apps\web"
start /B cmd /c "npm run dev > ""%LOG_DIR%\web.log"" 2>&1"
echo   Web 已启动

:: 等待 web 启动
timeout /t 3 /nobreak >nul

echo.
echo ==========================================
echo   服务已全部启动
echo ==========================================
echo   Mock Server: http://localhost:29000
echo   Web:         http://localhost:5173
echo.
echo   日志文件: logs\mock-server.log, logs\web.log
echo.
echo   停止所有服务: stop-dev.bat
echo ==========================================

:: 返回原目录
cd /d "%SCRIPT_DIR%"

endlocal
