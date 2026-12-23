$ErrorActionPreference = 'Stop'
Set-Location "$PSScriptRoot/.."
function Test-LabTrackPort([int]$Port) {
  $client = [Net.Sockets.TcpClient]::new()
  try { $client.Connect('127.0.0.1', $Port); return $true } catch { return $false } finally { $client.Dispose() }
}
$jdk = Get-ChildItem "$PSScriptRoot/../../temurin21" -Directory | Select-Object -First 1
if (!(Test-LabTrackPort 3357)) { . "$PSScriptRoot/mysql.ps1" }
else { $env:LAB_PASSWORD=(Get-Content .local/password -Raw).Trim(); $env:LAB_DEMO='true' }
if (!(Test-LabTrackPort 5050)) {
  $server = Start-Process -FilePath "$($jdk.FullName)/bin/java.exe" -ArgumentList @('-cp','"target/LabTrack/app/*"','com.labtrack.network.server.LabTrackServer') -WindowStyle Hidden -RedirectStandardOutput "$PWD/.local/server-out.log" -RedirectStandardError "$PWD/.local/server-error.log" -PassThru
  for ($i=0; $i -lt 90 -and !(Test-LabTrackPort 5050); $i++) {
    Start-Sleep -Seconds 1
    if ($server.HasExited) { throw 'Serveur arrêté. Consulter .local/server-error.log.' }
  }
  if (!(Test-LabTrackPort 5050)) { throw 'Serveur indisponible sur le port 5050.' }
}
Start-Process -FilePath "$($jdk.FullName)/bin/javaw.exe" -ArgumentList @('-cp','"target/LabTrack/app/*"','com.labtrack.app.Main')
Write-Output 'LabTrack pret. Garder cette session ouverte.'
if ($server) { Wait-Process -Id $server.Id }
