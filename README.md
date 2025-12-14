# Testsigma Open Source

An AI-powered, low-code test automation platform for Web, Mobile, and API testing.

## Quick Start (Docker)

### Prerequisites

- Docker Desktop installed and running
- Git
- Java 11+ (for local agent only)

### 1. Clone and Start

```bash
git clone <repository-url>
cd testsigma-dev

# Copy environment file and configure
cp deploy/docker/.env.example deploy/docker/.env

# Start all services
cd deploy/docker
docker compose up -d --build
```

### 2. Access the Application

| Service | URL                   |
| ------- | --------------------- |
| **UI**  | http://localhost/ui/  |
| **API** | http://localhost:9090 |

### 3. Start Local Agent (for test execution)

The local agent executes tests on your machine's browsers (Chrome, Firefox, Edge, etc.).

#### Step 1: Add Hosts Entry

**Windows** - Edit `C:\Windows\System32\drivers\etc\hosts` as Administrator:

```
127.0.0.1  local.testsigmaagent.com
```

**Linux/Mac** - Add to `/etc/hosts`:

```bash
echo "127.0.0.1  local.testsigmaagent.com" | sudo tee -a /etc/hosts
```

#### Step 2: Start the Agent

```bash
cd local-agent

# Windows
.\run-agent.bat

# Linux/Mac
./run-agent.sh
```

#### Step 3: Trust SSL Certificate

On first run, visit https://local.testsigmaagent.com:9494 in your browser and accept the self-signed certificate.

**Agent Status**: Once running, the agent will be available at `https://local.testsigmaagent.com:9494`

## Project Structure

```
testsigma-dev/
├── server/          # Java Spring Boot backend (API)
├── ui/              # Angular frontend
├── local-agent/     # Test execution agent
├── automator/       # Test automation engine
├── agent-launcher/  # Agent launcher utilities
├── deploy/          # Docker and deployment configs
│   └── docker/      # Docker Compose setup
└── testsigma-addons/ # Community add-ons
```

## Documentation

- [Developer Guide](docs/DEVELOPER_GUIDE.md) - Complete setup and development instructions
- [Local Agent README](local-agent/README.md) - Agent configuration details

## Development

### Building Individual Components

```bash
# Server (Java)
cd server && mvn clean package -DskipTests

# UI (Angular)
cd ui && npm install && npm run build

# Local Agent
cd local-agent && mvn clean package -DskipTests
```

### Docker Services

| Container        | Description            | Port          |
| ---------------- | ---------------------- | ------------- |
| testsigma_mysql  | MySQL 8.0 database     | 3306          |
| testsigma_server | Spring Boot API server | 9090          |
| testsigma_ui     | Angular UI (nginx)     | 80 (internal) |
| testsigma_nginx  | Reverse proxy          | 80, 443       |

## Default Credentials

See `deploy/docker/.env` file for database credentials.

**UI Login**: Create account on first access or check database.

## License

Open Source - See LICENSE file for details.
