@echo off
REM Testsigma Local Agent Launcher for Windows
REM This agent communicates ONLY with the local Testsigma server

echo.
echo =========================================
echo   Testsigma Local Agent
echo   Communicates ONLY with local server
echo =========================================
echo.

SET SCRIPT_DIR=%~dp0
SET JAVA_OPTS=-Xms256m -Xmx512m --add-opens java.desktop/com.sun.java.swing.plaf.windows=ALL-UNNAMED --add-opens java.desktop/sun.awt.windows=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED --add-opens java.base/java.lang=ALL-UNNAMED

REM Check if Java is installed
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Java is not installed or not in PATH
    echo Please install Java 11 or higher
    pause
    exit /b 1
)

REM Default local server URL
if "%LOCAL_SERVER_URL%"=="" SET LOCAL_SERVER_URL=http://localhost:9090

echo Local Server URL: %LOCAL_SERVER_URL%
echo.

REM Run the agent with System Tray UI
java %JAVA_OPTS% -jar "%SCRIPT_DIR%target\testsigma-local-agent-1.0.0.jar" --local.server.url=%LOCAL_SERVER_URL%

pause
