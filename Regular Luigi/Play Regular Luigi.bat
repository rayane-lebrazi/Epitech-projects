@echo off
setlocal
where java >nul 2>&1
if errorlevel 1 (
    echo Java 8 or newer is required. Install Java and make sure java is on PATH.
    pause
    exit /b 1
)
java -jar "%~dp0Regular Luigi.jar" %*
if errorlevel 1 pause

