@echo off
setlocal
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
  echo ERROR: javac was not found. Install JDK 8 or newer and configure PATH.
  pause
  exit /b 1
)
if exist out rmdir /s /q out
mkdir out
javac -encoding UTF-8 -d out src\chat\*.java
if errorlevel 1 (
  echo.
  echo BUILD FAILED.
  pause
  exit /b 1
)
echo.
echo BUILD SUCCESSFUL. Compiled files are in the out folder.
pause
