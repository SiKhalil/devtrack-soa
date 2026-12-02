@echo off
rem ---------------------------------------------------------------------------
rem  Lance l'API REST DevTrack sur Tomcat 10 : http://localhost:8080/devtrack/api
rem  Prerequis : MySQL (XAMPP) demarre et base creee avec base-de-donnees\schema.sql
rem  L'installation de Tomcat n'est PAS modifiee : on utilise un dossier de travail
rem  local (.tomcat) grace a CATALINA_BASE.
rem  Si Tomcat est ailleurs : set CATALINA_HOME=C:\chemin\vers\apache-tomcat-10.1.x
rem ---------------------------------------------------------------------------
setlocal
if "%CATALINA_HOME%"=="" set "CATALINA_HOME=%USERPROFILE%\Downloads\apache-tomcat-10.1.62\apache-tomcat-10.1.62"
if not exist "%CATALINA_HOME%\bin\catalina.bat" (
    echo Tomcat introuvable dans "%CATALINA_HOME%". Definissez CATALINA_HOME.
    exit /b 1
)

echo [1/3] Construction du WAR...
call "%~dp0mvnw.cmd" -q -B -pl devtrack-rest package -DskipTests
if errorlevel 1 exit /b 1

echo [2/3] Preparation du dossier de travail Tomcat...
set "CATALINA_BASE=%~dp0.tomcat"
if not exist "%CATALINA_BASE%\conf" xcopy /E /I /Q /Y "%CATALINA_HOME%\conf" "%CATALINA_BASE%\conf" >nul
for %%d in (logs temp work webapps) do if not exist "%CATALINA_BASE%\%%d" mkdir "%CATALINA_BASE%\%%d"
copy /Y "%~dp0devtrack-rest\target\devtrack.war" "%CATALINA_BASE%\webapps\devtrack.war" >nul

echo [3/3] Demarrage de Tomcat (Ctrl+C pour arreter)...
call "%CATALINA_HOME%\bin\catalina.bat" run
