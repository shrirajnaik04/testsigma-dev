@echo off
REM ============================================
REM Testsigma Local Agent Startup Script (Windows)
REM This script starts the local-only Testsigma agent.
REM ============================================

setlocal EnableDelayedExpansion

set SCRIPT_DIR=%~dp0
set JAR_FILE=%SCRIPT_DIR%target\testsigma-local-agent-1.0.0.jar
set DATA_DIR=%USERPROFILE%\.testsigma-local-agent
set LOG_DIR=%DATA_DIR%\logs

REM Create necessary directories
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"
if not exist "%DATA_DIR%" mkdir "%DATA_DIR%"

REM Default configuration
if "%TESTSIGMA_AGENT_HTTP_PORT%"=="" set AGENT_HTTP_PORT=9494
if not "%TESTSIGMA_AGENT_HTTP_PORT%"=="" set AGENT_HTTP_PORT=%TESTSIGMA_AGENT_HTTP_PORT%

if "%LOCAL_SERVER_URL%"=="" set LOCAL_SERVER_URL=http://localhost:9090

REM Check if JAR exists
if not exist "%JAR_FILE%" (
    echo Error: Agent JAR not found at %JAR_FILE%
    echo Please build the project first with: mvn clean package -DskipTests
    pause
    exit /b 1
)

REM Check if Java is available
where java >nul 2>&1
if errorlevel 1 (
    echo Error: Java is not installed or not in PATH
    pause
    exit /b 1
)

REM Display startup information
echo ============================================
echo   Testsigma Local Agent
echo ============================================
echo Agent HTTPS Port: %AGENT_HTTP_PORT%
echo Local Server URL: %LOCAL_SERVER_URL%
echo Data Directory: %DATA_DIR%
echo Log Directory: %LOG_DIR%
echo ============================================
echo.
echo IMPORTANT: Add the following entry to your hosts file:
echo   127.0.0.1  local.testsigmaagent.com
echo.
echo Hosts file location: C:\Windows\System32\drivers\etc\hosts
echo (Run Notepad as Administrator to edit)
echo.
echo Starting agent...
echo.

REM JVM options for System Tray support on Java 9+
set JAVA_OPTS=--add-opens java.desktop/com.sun.java.swing.plaf.windows=ALL-UNNAMED --add-opens java.desktop/sun.awt.windows=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED --add-opens java.base/java.lang=ALL-UNNAMED

REM Start the agent with System Tray UI
java %JAVA_OPTS% -jar "%JAR_FILE%" ^
    --server.port=%AGENT_HTTP_PORT% ^
    --local.server.url=%LOCAL_SERVER_URL% ^
    --agent.data.dir=%DATA_DIR%

echo.
echo Agent stopped.
pause
