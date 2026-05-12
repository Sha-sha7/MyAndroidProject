@echo off
chcp 65001 >nul
set "NGROK=C:\Users\SAIKU\AppData\Local\Microsoft\WinGet\Packages\Ngrok.Ngrok_Microsoft.Winget.Source_8wekyb3d8bbwe\ngrok.exe"

echo ========================================
echo   重启 ngrok 内网穿透
echo ========================================
echo.
echo 服务器状态检查:
curl -s http://localhost:3000/api/health
echo.
echo.
echo 启动 ngrok 隧道（不要关闭此窗口）...
echo 公网地址将在下方显示:
echo ----------------------------------------
"%NGROK%" http 3000 --log stdout
