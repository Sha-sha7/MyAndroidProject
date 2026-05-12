@echo off
chcp 65001 >nul 2>&1
title YouQuGe Server - Do Not Close!
set "NGROK=C:\Users\SAIKU\AppData\Local\Microsoft\WinGet\Packages\Ngrok.Ngrok_Microsoft.Winget.Source_8wekyb3d8bbwe\ngrok.exe"
set "SERVER_DIR=d:\xtmr\zm\learn\Android\project\server"

echo.
echo   ========================================
echo      YouQuGe - Start Server & Tunnel
echo   ========================================
echo.

:: Kill old processes first
taskkill /f /im node.exe >nul 2>&1
taskkill /f /im ngrok.exe >nul 2>&1
timeout /t 1 /nobreak >nul

:: Start Node server
echo [1/2] Starting server...
cd /d "%SERVER_DIR%"
start "YouQuGe-Server" /min cmd /c "node index.js"
timeout /t 4 /nobreak >nul

:: Check server is running
curl -s http://localhost:3000/api/health >nul 2>&1
if errorlevel 1 (
    echo [!!] Server may not have started. Check if port 3000 is in use.
) else (
    echo [OK] Server running at http://localhost:3000
)

echo [2/2] Starting ngrok tunnel...
echo ----------------------------------------
"%NGROK%" http 3000

pause
