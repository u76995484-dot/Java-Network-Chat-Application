@echo off
cd /d "%~dp0"
call build.bat
if errorlevel 1 exit /b 1
start "Chat Server" cmd /k "cd /d ""%~dp0"" && java -cp out chat.ChatServer 5000"
timeout /t 2 >nul
start "Chat GUI Client 1" cmd /c "cd /d ""%~dp0"" && java -cp out chat.ChatClientGUI"
start "Chat GUI Client 2" cmd /c "cd /d ""%~dp0"" && java -cp out chat.ChatClientGUI"
