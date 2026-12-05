@echo off
setlocal
cd /d "%~dp0.."
if not exist backend\classes mkdir backend\classes
javac -encoding UTF-8 -d backend\classes src\Project\PasswordSecurity.java src\Project\AuthGuard.java src\Project\ReleaseLog.java backend\src\Backend\ApiServer.java
if errorlevel 1 exit /b 1
java -cp "backend\classes;lib\*" Backend.ApiServer
