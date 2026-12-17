@echo off
setlocal

echo ========================================================
echo  Launching Camarines Norte Provincial Library System
echo ========================================================

REM Check if compiled
if not exist "bin\org\cnpl\library\Main.class" (
    echo Building system first...
    call build.bat
    if %ERRORLEVEL% NEQ 0 exit /b 1
)

REM Launch server in a separate terminal window
start "Camarines Norte Provincial Library Server" cmd /k "run.bat"

REM Give server a second to initialize, then launch default browser
timeout /t 2 /nobreak >nul
start http://127.0.0.1:8080/

echo Server launched! Opened http://127.0.0.1:8080/ in your browser.
