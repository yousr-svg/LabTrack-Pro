$ErrorActionPreference='Stop'
Set-Location "$PSScriptRoot/.."
try {
 $env:MYSQL_PWD=(Get-Content .local/admin -Raw).Trim()
 & .local/mysql-*/bin/mysqladmin.exe '--host=127.0.0.1' -P3357 -uroot shutdown
} finally { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
