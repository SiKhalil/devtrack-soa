@echo off
rem Lance l'interface graphique DevTrack (JavaFX).
rem Les deux services doivent tourner : serveur-rest.cmd (Tomcat + MySQL) et serveur-soap.cmd.
rem Adresses personnalisables : set JAVA_TOOL_OPTIONS=-Ddevtrack.rest.url=http://hote:8080/devtrack/api -Ddevtrack.soap.url=http://hote:8081/audit?wsdl
setlocal
call "%~dp0mvnw.cmd" -q -B -pl devtrack-client compile exec:exec
