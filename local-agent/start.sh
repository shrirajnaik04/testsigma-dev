#!/bin/bash
#
# Testsigma Local Agent Startup Script
# This script starts the local-only Testsigma agent.
#

# Configuration
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAR_FILE="$SCRIPT_DIR/target/testsigma-local-agent-1.0.0.jar"
LOG_DIR="$HOME/.testsigma-local-agent/logs"
DATA_DIR="$HOME/.testsigma-local-agent"

# Create necessary directories
mkdir -p "$LOG_DIR"
mkdir -p "$DATA_DIR"

# Default configuration
AGENT_HTTP_PORT=${TESTSIGMA_AGENT_HTTP_PORT:-9494}
LOCAL_SERVER_URL=${LOCAL_SERVER_URL:-http://localhost:9090}

# Check if JAR exists
if [ ! -f "$JAR_FILE" ]; then
    echo "Error: Agent JAR not found at $JAR_FILE"
    echo "Please build the project first with: mvn clean package -DskipTests"
    exit 1
fi

# Check if Java is available
if ! command -v java &> /dev/null; then
    echo "Error: Java is not installed or not in PATH"
    exit 1
fi

# Check Java version
JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f 2 | cut -d'.' -f 1)
echo "Detected Java version: $JAVA_VERSION"

if [ "$JAVA_VERSION" -lt "11" ]; then
    echo "Error: Java 11 or higher is required"
    exit 1
fi

# Display startup information
echo "============================================"
echo "  Testsigma Local Agent"
echo "============================================"
echo "Agent HTTP Port: $AGENT_HTTP_PORT (HTTPS)"
echo "Local Server URL: $LOCAL_SERVER_URL"
echo "Data Directory: $DATA_DIR"
echo "Log Directory: $LOG_DIR"
echo "============================================"
echo ""
echo "IMPORTANT: Add the following entry to your hosts file:"
echo "  127.0.0.1  local.testsigmaagent.com"
echo ""
echo "Starting agent..."

# Start the agent
java -jar "$JAR_FILE" \
    --server.port=$AGENT_HTTP_PORT \
    --local.server.url=$LOCAL_SERVER_URL \
    --agent.data.dir=$DATA_DIR

echo ""
echo "Agent stopped."
