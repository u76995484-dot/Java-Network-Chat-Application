@echo off
cd /d "%~dp0"
if not exist out\chat\ChatClientGUI.class call build.bat
if not exist out\chat\ChatClientGUI.class exit /b 1
java -cp out chat.ChatClientGUI
