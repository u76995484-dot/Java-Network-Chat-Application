@echo off
cd /d "%~dp0"
if not exist out\chat\ConsoleChatClient.class call build.bat
if not exist out\chat\ConsoleChatClient.class exit /b 1
java -cp out chat.ConsoleChatClient 127.0.0.1 5000
pause
