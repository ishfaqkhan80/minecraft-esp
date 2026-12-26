@echo off
rem Double-click to install the mod. See README.md.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0installer.ps1" %*
set "KODE=%ERRORLEVEL%"
if not defined SPILLERSPORING_UTEN_PAUSE pause
exit /b %KODE%
