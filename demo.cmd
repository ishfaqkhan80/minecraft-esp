@echo off
rem Starter Minecraft med demoen av spillersporing. Lukk spillvinduet for aa avslutte.
rem Krever Java 25: enten i .tools\jdk-25, i JAVA_HOME eller i PATH.
cd /d "%~dp0spillersporing"
if exist "%~dp0.tools\jdk-25\bin\java.exe" set "JAVA_HOME=%~dp0.tools\jdk-25"
call gradlew.bat runDemo --console=plain
if errorlevel 1 pause
