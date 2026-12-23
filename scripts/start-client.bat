@echo off
cd /d "%~dp0.."
if not exist target\labtrack-1.0.jar call scripts\setup.bat
if not exist target\labtrack-1.0.jar exit /b 1
java -cp "target/labtrack-1.0.jar;target/dependency/*" com.labtrack.app.Main
if errorlevel 1 pause
