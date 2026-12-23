@echo off
cd /d "%~dp0.."
where java || exit /b 1
where javac || exit /b 1
java -version
call mvnw.cmd package
if errorlevel 1 exit /b 1
echo Build OK. Run scripts\start-server.bat then scripts\start-client.bat.
