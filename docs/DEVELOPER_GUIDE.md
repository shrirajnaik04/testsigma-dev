# Testsigma Developer Guide

A comprehensive guide for developers new to the Testsigma project.

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Development Environment Setup](#development-environment-setup)
3. [Running Locally with Docker](#running-locally-with-docker)
4. [Project Components](#project-components)
5. [Development Workflow](#development-workflow)
6. [Debugging](#debugging)
7. [Common Issues & Solutions](#common-issues--solutions)

---

## Architecture Overview

Testsigma is a test automation platform with the following components:

```
┌─────────────────────────────────────────────────────────────────┐
│                         NGINX (Port 80)                         │
│                      Reverse Proxy Router                       │
└─────────────────┬───────────────────────────┬───────────────────┘
                  │                           │
                  ▼                           ▼
┌─────────────────────────────┐   ┌───────────────────────────────┐
│     Angular UI (Port 80)    │   │   Spring Boot Server (9090)   │
│   /ui/* requests            │   │   API requests                │
└─────────────────────────────┘   └───────────────┬───────────────┘
                                                  │
                                                  ▼
                                  ┌───────────────────────────────┐
                                  │      MySQL Database (3306)    │
                                  └───────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│              Local Agent (Port 9494) - Runs on Host             │
│         Executes tests on browsers installed on machine         │
└─────────────────────────────────────────────────────────────────┘
```

### Component Responsibilities

| Component       | Technology            | Purpose                                      |
| --------------- | --------------------- | -------------------------------------------- |
| **UI**          | Angular 12            | Web interface for creating/managing tests    |
| **Server**      | Spring Boot (Java 11) | REST API, business logic, test orchestration |
| **MySQL**       | MySQL 8.0             | Data persistence                             |
| **Local Agent** | Java 11               | Executes tests on local browsers             |
| **Nginx**       | nginx:alpine          | Routes requests, serves static files         |

---

## Development Environment Setup

### Prerequisites

| Tool           | Version | Purpose                    |
| -------------- | ------- | -------------------------- |
| Docker Desktop | Latest  | Container runtime          |
| Java JDK       | 11+     | Server & Agent development |
| Node.js        | 18.19.0 | UI development             |
| Maven          | 3.6+    | Java builds                |
| Git            | Latest  | Version control            |

### Windows Setup

1. **Install Docker Desktop**

   - Download from https://docker.com
   - Enable WSL 2 backend

2. **Install Java 11**

   ```powershell
   # Using Chocolatey
   choco install openjdk11

   # Verify
   java -version
   ```

3. **Install Node.js 18.19.0**

   ```powershell
   # Using nvm-windows
   nvm install 18.19.0
   nvm use 18.19.0

   # Verify
   node -v
   ```

4. **Configure Hosts File**

   Edit `C:\Windows\System32\drivers\etc\hosts` as Administrator:

   ```
   127.0.0.1  local.testsigmaagent.com
   ```

### Linux/Mac Setup

1. **Install Docker**

   ```bash
   # Mac: Install Docker Desktop
   # Linux: Install Docker Engine

   # Verify
   docker --version
   docker compose version
   ```

2. **Install Java 11**

   ```bash
   # Mac
   brew install openjdk@11

   # Ubuntu
   sudo apt install openjdk-11-jdk
   ```

3. **Install Node.js**

   ```bash
   # Using nvm
   curl -o- https://raw.githubusercontent.com/nvm-sh/nvm/v0.39.0/install.sh | bash
   nvm install 18.19.0
   nvm use 18.19.0
   ```

4. **Configure Hosts**
   ```bash
   echo "127.0.0.1  local.testsigmaagent.com" | sudo tee -a /etc/hosts
   ```

---

## Running Locally with Docker

### Quick Start

```bash
# 1. Navigate to docker directory
cd deploy/docker

# 2. Copy and configure environment
cp .env.example .env
# Edit .env if needed

# 3. Start all services
docker compose up -d --build

# 4. Check status
docker ps

# 5. View logs
docker compose logs -f
```

### Access Points

| Service | URL                   | Description                 |
| ------- | --------------------- | --------------------------- |
| UI      | http://localhost/ui/  | Web interface               |
| API     | http://localhost:9090 | Direct API access           |
| MySQL   | localhost:3306        | Database (use MySQL client) |

### Starting the Local Agent

The local agent runs on your host machine (not in Docker) to execute tests:

```bash
cd local-agent

# Windows
.\run-agent.bat

# Linux/Mac
./run-agent.sh
```

**Important**: The agent requires:

- Hosts entry for `local.testsigmaagent.com`
- Trust the self-signed certificate (visit https://local.testsigmaagent.com:9494 first)

### Stopping Services

```bash
cd deploy/docker

# Stop all containers
docker compose down

# Stop and remove volumes (WARNING: deletes database!)
docker compose down -v
```

---

## Project Components

### 1. Server (`/server`)

Spring Boot application providing REST APIs.

**Key directories:**

```
server/
├── src/main/java/com/testsigma/
│   ├── controller/    # REST endpoints
│   ├── service/       # Business logic
│   ├── model/         # Entity classes
│   └── repository/    # Database access
├── src/main/resources/
│   └── application.properties
└── pom.xml
```

**Building:**

```bash
cd server
mvn clean package -DskipTests
```

**Running standalone:**

```bash
java -jar target/testsigma-server.jar
```

### 2. UI (`/ui`)

Angular 12 single-page application.

**Key directories:**

```
ui/
├── src/
│   ├── app/
│   │   ├── components/    # Reusable UI components
│   │   ├── services/      # API communication
│   │   └── models/        # TypeScript interfaces
│   ├── assets/            # Images, icons
│   └── environments/      # Environment configs
├── angular.json
└── package.json
```

**Building:**

```bash
cd ui
npm install --legacy-peer-deps
npm run build -- --configuration=docker
```

**Development server:**

```bash
npm start  # Runs on http://localhost:4200
```

### 3. Local Agent (`/local-agent`)

Java application that executes tests on local browsers.

**Key features:**

- Communicates with server via REST API
- Detects installed browsers
- Manages WebDriver instances
- Reports test results back to server

**Building:**

```bash
cd local-agent
mvn clean package -DskipTests
```

### 4. Automator (`/automator`)

Core test execution engine used by the agent.

### 5. Agent Launcher (`/agent-launcher`)

Utilities for agent lifecycle management.

---

## Development Workflow

### Making Changes to the Server

1. **Make code changes** in `/server/src`

2. **Rebuild the server container:**

   ```bash
   cd deploy/docker
   docker compose up -d --build testsigma_server
   ```

3. **View logs:**
   ```bash
   docker logs -f testsigma_server
   ```

### Making Changes to the UI

1. **Make code changes** in `/ui/src`

2. **Rebuild the UI container:**

   ```bash
   cd deploy/docker
   docker compose up -d --build testsigma_ui
   ```

3. **Clear browser cache** or use incognito mode

### Making Changes to the Agent

1. **Stop the running agent** (Ctrl+C)

2. **Rebuild:**

   ```bash
   cd local-agent
   mvn clean package -DskipTests
   ```

3. **Restart:**
   ```bash
   .\run-agent.bat  # Windows
   ```

---

## Debugging

### Server Debugging

1. **View container logs:**

   ```bash
   docker logs -f testsigma_server
   ```

2. **Access container shell:**

   ```bash
   docker exec -it testsigma_server bash
   ```

3. **Check database connection:**
   ```bash
   docker exec -it testsigma_mysql mysql -u root -proot testsigma_opensource
   ```

### UI Debugging

1. **Browser DevTools** (F12)

   - Console for JavaScript errors
   - Network tab for API calls
   - Application tab for local storage

2. **View nginx logs:**
   ```bash
   docker logs -f testsigma_nginx
   ```

### Agent Debugging

1. **Enable verbose logging:**

   ```bash
   java -jar target/local-agent-1.0.0.jar --logging.level.root=DEBUG
   ```

2. **Check agent status:**
   ```
   https://local.testsigmaagent.com:9494/agent/api/v1/agent/agent_info
   ```

---

## Common Issues & Solutions

### 1. "502 Bad Gateway" on UI

**Cause:** Nginx can't reach UI container

**Solution:**

```bash
# Restart nginx
docker restart testsigma_nginx

# Or recreate all containers
docker compose down && docker compose up -d --build
```

### 2. UI shows "Welcome to nginx!"

**Cause:** Browser cache or nginx default config

**Solution:**

- Clear browser cache
- Use incognito mode
- Add `?nocache=1` to URL

### 3. Agent not connecting

**Cause:** Missing hosts entry or certificate issue

**Solution:**

1. Verify hosts file has `127.0.0.1 local.testsigmaagent.com`
2. Visit https://local.testsigmaagent.com:9494 and accept certificate
3. Restart agent

### 4. Database connection failed

**Cause:** MySQL not ready or wrong credentials

**Solution:**

```bash
# Check MySQL status
docker logs testsigma_mysql

# Verify it's healthy
docker ps  # Look for (healthy) status

# Restart if needed
docker restart testsigma_mysql
```

### 5. Build fails with "heap space" error

**Cause:** Not enough memory for build

**Solution:**

```bash
# Set Maven memory
set MAVEN_OPTS=-Xmx2g  # Windows
export MAVEN_OPTS="-Xmx2g"  # Linux/Mac
```

### 6. Angular build fails with OpenSSL error

**Cause:** Node.js 17+ uses OpenSSL 3

**Solution:**

```bash
# Set legacy OpenSSL provider
set NODE_OPTIONS=--openssl-legacy-provider  # Windows
export NODE_OPTIONS=--openssl-legacy-provider  # Linux/Mac
```

### 7. Test execution not starting with Local Devices (Hybrid Mode)

**Cause:** Server returning null for pending test suite results due to incorrect status query

**Symptoms:**

- Test shows as "Queued" but never starts executing
- Browser window doesn't open
- Agent logs show "No pending test cases found"

**Solution:**

This was fixed in December 2025. The issue was that the server was querying for `NOT_EXECUTED` status instead of `QUEUED` status for Hybrid execution mode.

1. Rebuild the server:

   ```bash
   cd server
   ./mvnw clean package -DskipTests
   docker-compose up --build testsigma_server
   ```

2. Rebuild the local-agent:
   ```bash
   cd local-agent
   ./mvnw clean package -DskipTests
   java -jar target/testsigma-local-agent-1.0.0.jar
   ```

**Technical Details:**

- `AgentExecutionService.fetchNextPendingTestCases()` now uses `findPendingTestSuiteResultsByResult()` with `ResultConstant.QUEUED`
- `LocalTestPlanRunTask` uses field injection (`@Autowired`) for Spring beans instead of constructor injection (required for prototype-scoped beans)

---

## Useful Commands

### Docker

```bash
# View all containers
docker ps -a

# View container logs
docker logs -f <container_name>

# Access container shell
docker exec -it <container_name> sh

# Remove all stopped containers
docker container prune

# Remove unused images
docker image prune
```

### Database

```bash
# Access MySQL CLI
docker exec -it testsigma_mysql mysql -u root -proot testsigma_opensource

# Backup database
docker exec testsigma_mysql mysqldump -u root -proot testsigma_opensource > backup.sql

# Restore database
docker exec -i testsigma_mysql mysql -u root -proot testsigma_opensource < backup.sql
```

### Git

```bash
# Check status
git status

# Create feature branch
git checkout -b feature/my-feature

# Commit changes
git add .
git commit -m "feat: description"

# Push branch
git push -u origin feature/my-feature
```

---

## Getting Help

- **Discord**: Join Testsigma community
- **GitHub Issues**: Report bugs
- **Documentation**: https://testsigma.com/docs

---

_Last updated: December 2025_
