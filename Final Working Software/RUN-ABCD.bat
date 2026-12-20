@echo off
setlocal
cd /d "%~dp0"
if exist "Build-Integrated.ps1" goto rebuild
if not defined DB_PASSWORD (
    echo Set DB_PASSWORD for your MySQL account before starting if it requires a password.
)
java -jar "isp-management-integrated-1.0.0.jar"
exit /b %errorlevel%

:rebuild
powershell -NoProfile -ExecutionPolicy Bypass -File "Build-Integrated.ps1" -Run
exit /b %errorlevel%
