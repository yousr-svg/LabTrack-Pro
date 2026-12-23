$ErrorActionPreference='Stop'
Set-Location "$PSScriptRoot/.."
$jdk=(java -XshowSettings:properties -version 2>&1 | Select-String 'java.home = ' | Out-String).Trim().Split('=',2)[1].Trim()
New-Item target/client-input -ItemType Directory -Force | Out-Null
Copy-Item target/dependency/*.jar,target/labtrack-1.0.jar target/client-input -Force
& "$jdk/bin/jpackage.exe" --type app-image --dest target --name LabTrack --input target/client-input --main-jar labtrack-1.0.jar --main-class com.labtrack.app.Main --add-modules java.base,java.desktop,java.naming,java.net.http,java.sql,java.logging,java.management,java.xml,jdk.unsupported,jdk.crypto.ec,java.prefs,jdk.charsets,java.scripting,jdk.localedata,jdk.unsupported.desktop,java.security.jgss,java.instrument
exit $LASTEXITCODE
