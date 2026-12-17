@echo off
setlocal

echo ========================================================
echo  Starting Camarines Norte Provincial Library System
echo  Localized Offline Server: http://127.0.0.1:8080/
echo ========================================================

REM Check if compiled
if not exist "bin\org\cnpl\library\Main.class" (
    echo Compiled binaries not found. Running build.bat first...
    call build.bat
    if %ERRORLEVEL% NEQ 0 (
        echo Build failed. Cannot run server.
        pause
        exit /b 1
    )
)

REM Check java runtime
where java >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] 'java' runtime was not found in your system PATH.
    echo Please ensure Java JRE/JDK is installed and added to PATH.
    pause
    exit /b 1
)

echo Starting local Java HTTP server...
java -cp "bin;lib/*" org.cnpl.library.Main

pause
