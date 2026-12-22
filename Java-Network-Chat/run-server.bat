@echo off
cd /d "%~dp0"
if not exist out\chat\ChatServer.class call build.bat
if not exist out\chat\ChatServer.class exit /b 1
java -cp out chat.ChatServer 5000
pause
