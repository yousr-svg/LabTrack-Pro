$ErrorActionPreference='Stop'
Set-Location "$PSScriptRoot/.."
$base=(Resolve-Path '.local/mysql-8.4.11-winx64').Path
$server="$base/bin/mysqld.exe"
$local=(Resolve-Path .local).Path
$init="$local/init.sql"
if(!(Test-Path "$local/db")){
  $rootSecret=[guid]::NewGuid().ToString('N')
  $secret=[guid]::NewGuid().ToString('N')
  Set-Content "$local/password" $secret -Encoding ascii
  Set-Content "$local/admin" $rootSecret -Encoding ascii
  @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$rootSecret';
CREATE DATABASE labtrack_db CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE USER 'labtrack'@'127.0.0.1' IDENTIFIED BY '$secret';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES ON labtrack_db.* TO 'labtrack'@'127.0.0.1';
"@ | Set-Content $init -Encoding ascii
  & $server --no-defaults --initialize-insecure "--datadir=$local/db" --console
  if($LASTEXITCODE){throw 'Initialisation MySQL impossible'}
}
if(!(Test-Path "$local/password")){throw 'Configuration locale absente'}
$env:LAB_PASSWORD=(Get-Content "$local/password" -Raw).Trim()
$env:LAB_DEMO='true'
if(!(Get-NetTCPConnection -LocalPort 3357 -State Listen -ErrorAction SilentlyContinue)){
  $options=@('--no-defaults',"--datadir=`"$local/db`"",'--port=3357','--bind-address=127.0.0.1','--mysqlx=OFF','--innodb-buffer-pool-size=64M')
  if(Test-Path $init){$options+="--init-file=`"$init`""}
  $proc=Start-Process $server -ArgumentList $options -WindowStyle Hidden -PassThru
  for($i=0;$i -lt 40;$i++){
    Start-Sleep -Milliseconds 500
    if($proc.HasExited){throw 'MySQL arrêté, voir .local/db/*.err'}
    if(Get-NetTCPConnection -LocalPort 3357 -State Listen -ErrorAction SilentlyContinue){break}
  }
  if(Test-Path $init){Remove-Item -LiteralPath $init}
}
