@echo off
setlocal enabledelayedexpansion

set "SCRIPT_DIR=%~dp0"
set "ROOT_DIR=%SCRIPT_DIR%.."

echo ==========================================
echo   xiaoyi-gen2 dev start
echo ==========================================

echo.
echo [1/2] Starting Mock Server on port 29000...
start "Mock Server" cmd /k "cd /d %ROOT_DIR%\apps\mock-server && npm run dev"

echo.
echo [2/2] Starting Web on port 5173...
start "Web Dev" cmd /k "cd /d %ROOT_DIR%\apps\web && npm run dev"

echo.
echo ==========================================
echo   Services started
echo ==========================================
echo   Mock Server: http://localhost:29000
echo   Web:         http://localhost:5173
echo ==========================================
