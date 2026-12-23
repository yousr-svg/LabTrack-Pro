$ErrorActionPreference='Stop'
. "$PSScriptRoot/mysql.ps1"
try {
 $env:MYSQL_PWD=(Get-Content .local/admin -Raw).Trim()
 & .local/mysql-*/bin/mysql.exe '--host=127.0.0.1' -P3357 -uroot -e "CREATE DATABASE IF NOT EXISTS labtrack_tests CHARACTER SET utf8mb4 COLLATE utf8mb4_bin; GRANT ALL ON labtrack_tests.* TO 'labtrack'@'127.0.0.1';"
 if($LASTEXITCODE){ throw 'Base de test inaccessible' }
} finally {Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue}
.\mvnw.cmd test "-DmysqlTest=true"
exit $LASTEXITCODE
