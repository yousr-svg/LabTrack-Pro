@echo off
cd /d "%~dp0.."
if not exist target\labtrack-1.0.jar call scripts\setup.bat
if not exist target\labtrack-1.0.jar exit /b 1
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File scripts\server.ps1
if errorlevel 1 pause
