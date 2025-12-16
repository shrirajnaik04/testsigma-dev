# Testsigma Local Agent

A lightweight test execution agent that communicates **ONLY** with the local Testsigma server. This agent does NOT connect to any Testsigma cloud services.

## Features

- **Local-only communication**: All communication is with your local Testsigma server
- **No cloud dependency**: Does not require internet connectivity after initial setup
- **Browser detection**: Automatically detects installed browsers (Chrome, Firefox, Edge, Safari)
- **Cross-platform**: Works on Windows, macOS, and Linux
- **HTTPS Support**: Built-in SSL for secure communication with the UI
- **Simple configuration**: Single configuration file for all settings

## Prerequisites

### 1. Add Hosts Entry

The Testsigma UI expects the agent at `https://local.testsigmaagent.com:9494`. Add this entry to your hosts file:

**Windows** (`C:\Windows\System32\drivers\etc\hosts`) - Run Notepad as Administrator:

```
127.0.0.1  local.testsigmaagent.com
```

**Linux/Mac** (`/etc/hosts`) - Use sudo:

```bash
echo "127.0.0.1  local.testsigmaagent.com" | sudo tee -a /etc/hosts
```

### 2. Trust the Self-Signed Certificate

The agent uses a self-signed SSL certificate. When you first access `https://local.testsigmaagent.com:9494/agent/api/v1/agent/agent_info` in your browser, you'll need to accept the certificate warning.

## Requirements

- Java 11 or higher
- Local Testsigma server running on localhost:9090 (configurable)
- Maven 3.6+ (for building)

## Building

```bash
# Navigate to the local-agent directory
cd local-agent

# Build with Maven
mvn clean package -DskipTests

# Or use the wrapper
./mvnw clean package -DskipTests  # Linux/Mac
mvnw.cmd clean package -DskipTests  # Windows
```

## Running

### Windows

```batch
start.bat
```

### Linux/Mac

```bash
chmod +x start.sh
./start.sh
```

### With Custom Server URL

```bash
# Windows
set LOCAL_SERVER_URL=http://your-server:9090
start.bat

# Linux/Mac
LOCAL_SERVER_URL=http://your-server:9090 ./start.sh
```

### Direct Java Command

```bash
java -jar target/local-agent-1.0.0.jar --local.server.url=http://localhost:9090
```

## Configuration

Edit `src/main/resources/application.properties` or pass command-line arguments:

| Property              | Default                    | Description                          |
| --------------------- | -------------------------- | ------------------------------------ |
| `local.server.url`    | `http://localhost:9090`    | URL of the local Testsigma server    |
| `server.port`         | `9494`                     | HTTPS port for the agent server      |
| `agent.data.dir`      | `~/.testsigma-local-agent` | Directory for agent data and logs    |
| `agent.poll.interval` | `3000`                     | Interval (ms) to poll for executions |
| `agent.sync.interval` | `60000`                    | Interval (ms) to sync agent details  |

## API Endpoints

The agent exposes the following REST endpoints:

| Endpoint                            | Method | Description                |
| ----------------------------------- | ------ | -------------------------- |
| `/agent/api/agent/health`           | GET    | Health check               |
| `/agent/api/agent/status`           | GET    | Agent status and info      |
| `/agent/api/agent/info`             | GET    | Detailed agent information |
| `/agent/api/agent/browsers`         | GET    | List detected browsers     |
| `/agent/api/agent/browsers/refresh` | POST   | Refresh browser detection  |
| `/agent/api/agent/config`           | GET    | Agent configuration        |
| `/agent/api/v1/agent/agent_info`    | GET    | Agent info for UI          |

## How It Works

1. **Startup**: Agent starts and loads configuration
2. **UI Connection**: UI pings agent at `https://local.testsigmaagent.com:9494`
3. **Registration**: Server registers the agent via `/api/v1/{uuid}/register`
4. **Polling**: Continuously polls the server for test executions
5. **Execution**: When a test is assigned, executes it locally
6. **Reporting**: Reports results back to the local server

## Architecture

```
┌─────────────────┐         ┌─────────────────────┐
│                 │         │                     │
│  Local Agent    │◄───────►│  Local Testsigma    │
│  (This Project) │  HTTP   │  Server             │
│                 │         │  (localhost:9090)   │
└────────┬────────┘         └─────────────────────┘
         │
         │ Controls
         ▼
┌─────────────────┐
│                 │
│  Local Browsers │
│  (Chrome, etc)  │
│                 │
└─────────────────┘
```

## Differences from Cloud Agent

| Feature              | Local Agent   | Cloud Agent   |
| -------------------- | ------------- | ------------- |
| Server communication | Local only    | Cloud + Local |
| Internet required    | No            | Yes           |
| Registration         | Auto-register | Manual/Cloud  |
| Updates              | Manual        | Automatic     |
| Configuration        | File-based    | Cloud-managed |

## Troubleshooting

### Agent not connecting to server

- Ensure the local server is running
- Check the `local.server.url` configuration
- Verify firewall settings

### Browser not detected

- Ensure the browser is installed in standard location
- Try the refresh endpoint: `POST /agent/api/agent/browsers/refresh`

### Test execution not starting / Browser window not opening

This issue was fixed in the December 2025 update. The fix involved:

1. **Server-side**: Updated `AgentExecutionService` to use `ResultConstant.QUEUED` queries for Hybrid execution type
2. **Repository updates**: Added `findPendingTestSuiteResultsByResult` and similar methods to correctly fetch queued test entities
3. **Local Agent**: Fixed Spring bean injection pattern in `LocalTestPlanRunTask` to use field injection for Spring-managed beans

If you encounter this issue, ensure both the server and local-agent are rebuilt with the latest changes.

### Logs

Logs are written to:

- Console output
- `~/.testsigma-local-agent/logs/local-agent.log`

## Recent Changes (December 2025)

### Hybrid Execution Fix

Fixed an issue where test executions were not starting when using "Local Devices" (Hybrid execution mode):

**Problem**: The server was returning `null` for pending test suite results because it was querying for `NOT_EXECUTED` status instead of `QUEUED` status.

**Solution**:

- Updated server repository methods to query by `ResultConstant.QUEUED`
- Fixed `AgentExecutionService.fetchNextPendingTestCases()` to use correct query methods
- Updated `LocalTestPlanRunTask` to use field injection for Spring beans (required for prototype-scoped beans)

**Files Changed**:

- `server/src/main/java/com/testsigma/service/AgentExecutionService.java`
- `server/src/main/java/com/testsigma/repository/TestSuiteResultRepository.java`
- `server/src/main/java/com/testsigma/repository/TestDeviceResultRepository.java`
- `local-agent/src/main/java/com/testsigma/agent/tasks/LocalTestPlanRunTask.java`

## License

Copyright (C) 2024 Testsigma Technologies Inc. All rights reserved.
