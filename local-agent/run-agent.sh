#!/bin/bash
# Testsigma Local Agent Launcher for Linux/Mac
# This agent communicates ONLY with the local Testsigma server

echo ""
echo "========================================="
echo "  Testsigma Local Agent"
echo "  Communicates ONLY with local server"
echo "========================================="
echo ""

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
JAVA_OPTS="-Xms256m -Xmx512m"

# Check if Java is installed
if ! command -v java &> /dev/null; then
    echo "ERROR: Java is not installed or not in PATH"
    echo "Please install Java 11 or higher"
    exit 1
fi

# Default local server URL
LOCAL_SERVER_URL="${LOCAL_SERVER_URL:-http://localhost:9090}"

echo "Local Server URL: $LOCAL_SERVER_URL"
echo ""

# Run the agent
java $JAVA_OPTS -jar "$SCRIPT_DIR/target/testsigma-local-agent-1.0.0.jar" --local.server.url=$LOCAL_SERVER_URL
