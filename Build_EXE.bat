@echo off
setlocal EnableExtensions DisableDelayedExpansion
cd /d "%~dp0"
set "JDKBIN="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" if exist "%JAVA_HOME%\bin\jar.exe" if exist "%JAVA_HOME%\bin\jpackage.exe" set "JDKBIN=%JAVA_HOME%\bin"
if not defined JDKBIN for /f "delims=" %%J in ('where javac.exe 2^>nul') do if exist "%%~dpJjpackage.exe" if exist "%%~dpJjar.exe" set "JDKBIN=%%~dpJ"
if not defined JDKBIN for /d %%J in ("%ProgramFiles%\Java\jdk*") do if exist "%%~fJ\bin\javac.exe" if exist "%%~fJ\bin\jar.exe" if exist "%%~fJ\bin\jpackage.exe" set "JDKBIN=%%~fJ\bin"
if not defined JDKBIN goto nojava
set "DRIVER="
for %%F in ("lib\mysql-connector*.jar") do if exist "%%~fF" if not defined DRIVER set "DRIVER=%%~fF"
if not defined DRIVER if exist "%USERPROFILE%\Desktop\VehicalRental\VehicleRental" for /r "%USERPROFILE%\Desktop\VehicalRental\VehicleRental" %%F in (mysql-connector*.jar) do if not defined DRIVER set "DRIVER=%%~fF"
if not defined DRIVER goto nodriver
if not exist "LuxeRent_V1.ico" goto noicon
set "BUILD=build-%RANDOM%-%RANDOM%"
set "DEST=output-%RANDOM%-%RANDOM%"
mkdir "%BUILD%\classes" "%BUILD%\input" "%DEST%" || goto failed
echo Compiling LuxeRent_V1...
rem javac argfiles treat backslashes specially: use forward-slash relative paths.
rem Source folder names in this distribution contain no spaces.
(for %%D in (GUI Controller Project) do @for %%F in (src\%%D\*.java) do @echo src/%%D/%%~nxF) > "%BUILD%\sources.txt"
"%JDKBIN%\javac.exe" -encoding UTF-8 --release 21 -cp "%DRIVER%" -d "%BUILD%\classes" @"%BUILD%\sources.txt"
if errorlevel 1 goto failed
xcopy "src\images" "%BUILD%\classes\images\" /E /I /Y >nul
if errorlevel 1 goto failed
xcopy "src\fonts" "%BUILD%\classes\fonts\" /E /I /Y >nul
if errorlevel 1 goto failed
mkdir "%BUILD%\classes\GUI" 2>nul
for %%F in ("src\GUI\*.jpg" "src\GUI\*.png") do if exist "%%~fF" copy /y "%%~fF" "%BUILD%\classes\GUI\" >nul
copy /y "%DRIVER%" "%BUILD%\input\mysql-connector.jar" >nul
if errorlevel 1 goto failed
(
echo Manifest-Version: 1.0
echo Main-Class: GUI.App
echo Class-Path: mysql-connector.jar
echo.
)> "%BUILD%\manifest.mf"
"%JDKBIN%\jar.exe" --create --file "%BUILD%\input\LuxeRent_V1.jar" --manifest "%BUILD%\manifest.mf" -C "%BUILD%\classes" .
if errorlevel 1 goto failed
echo Packaging Windows application...
"%JDKBIN%\jpackage.exe" --type app-image --name LuxeRent_V1 --app-version 1.0.0 --vendor "Luxe Rent" --input "%BUILD%\input" --main-jar LuxeRent_V1.jar --main-class GUI.App --icon "%CD%\LuxeRent_V1.ico" --add-modules java.se,jdk.crypto.ec --dest "%DEST%"
if errorlevel 1 goto failed
if not exist "%DEST%\LuxeRent_V1\LuxeRent_V1.exe" goto failed
echo.
echo SUCCESS: %CD%\%DEST%\LuxeRent_V1\LuxeRent_V1.exe
echo Keep the entire LuxeRent_V1 folder together.
explorer "%CD%\%DEST%\LuxeRent_V1"
pause
exit /b 0
:nojava
echo Windows JDK 21 or newer is required. Set JAVA_HOME to the JDK folder.
goto failed
:nodriver
echo MySQL Connector/J was not found. Copy your existing mysql-connector-j*.jar into lib and retry.
goto failed
:noicon
echo LuxeRent_V1.ico is missing. Extract the entire ZIP.
:failed
echo Build failed. Read the message above.
pause
exit /b 1
