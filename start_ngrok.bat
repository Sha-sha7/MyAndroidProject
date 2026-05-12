@echo off
set NGROK=C:\Users\SAIKU\AppData\Local\Microsoft\WinGet\Packages\Ngrok.Ngrok_Microsoft.Winget.Source_8wekyb3d8bbwe\ngrok.exe

echo === 1. 配置 Auth Token ===
"%NGROK%" config add-authtoken 3CyPE6VR2bQRdk5g4h2ZTahbBUs_3XX35hDYw3Biwvhndm4EF
echo.
echo === 2. 启动服务器 (端口3000) ===
start /b cmd /c "cd /d d:\xtmr\zm\learn\Android\project\server && node index.js"
echo Server starting on port 3000...
timeout /t 3 /nobreak >nul
echo.
echo === 3. 启动 ngrok 内网穿透 ===
"%NGROK%" http 3000 --log stdout
