@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -Command "if (!(Get-NetTCPConnection -LocalPort 5050 -State Listen -ErrorAction SilentlyContinue)) { exit 1 }"
if errorlevel 1 (
  start "Serveur LabTrack" "%~dp0scripts\start-server.bat"
  powershell.exe -NoProfile -Command "for($i=0;$i -lt 90;$i++){if(Get-NetTCPConnection -LocalPort 5050 -State Listen -ErrorAction SilentlyContinue){exit 0};Start-Sleep 1};exit 1"
  if errorlevel 1 (
    echo Verifiez la console du serveur LabTrack.
    pause
    exit /b 1
  )
)
if exist target\LabTrack\LabTrack.exe (
  start "" "%~dp0target\LabTrack\LabTrack.exe"
) else (
  call scripts\start-client.bat
)
