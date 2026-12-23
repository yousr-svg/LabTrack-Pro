$ErrorActionPreference='Stop'
Set-Location "$PSScriptRoot/.."
if (!$env:LAB_URL) { . "$PSScriptRoot/mysql.ps1" }
java -cp "target/labtrack-1.0.jar;target/dependency/*" com.labtrack.network.server.LabTrackServer
exit $LASTEXITCODE
