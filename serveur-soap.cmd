@echo off
rem Publie le service SOAP d'audit : http://localhost:8081/audit?wsdl (Ctrl+C pour arreter)
setlocal
echo Construction et installation des modules...
call "%~dp0mvnw.cmd" -q -B install -DskipTests
if errorlevel 1 exit /b 1
call "%~dp0mvnw.cmd" -q -B -pl devtrack-soap exec:exec
