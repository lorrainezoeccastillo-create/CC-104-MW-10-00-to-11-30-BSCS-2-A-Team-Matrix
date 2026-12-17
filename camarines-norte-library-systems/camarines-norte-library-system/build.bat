@echo off
setlocal enabledelayedexpansion

echo ========================================================
echo  Camarines Norte Provincial Library System - Build Script
echo ========================================================

REM Find java compiler
where javac >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] 'javac' compiler was not found in your system PATH.
    echo Please ensure Java JDK 8, 11, 17, or 21+ is installed and 'bin' is added to PATH.
    pause
    exit /b 1
)

echo [1/3] Creating output directory...
if not exist "bin" mkdir bin

echo [2/3] Compiling Java source files...
javac -encoding UTF-8 -cp "lib/*" -d bin src/org/cnpl/library/model/*.java src/org/cnpl/library/db/*.java src/org/cnpl/library/service/*.java src/org/cnpl/library/ui/*.java src/org/cnpl/library/*.java

if %ERRORLEVEL% EQU 0 (
    echo [3/3] Build SUCCESSFUL!
    echo Classes compiled to .\bin\
) else (
    echo [ERROR] Compilation failed.
    pause
    exit /b %ERRORLEVEL%
)

echo ========================================================
pause
