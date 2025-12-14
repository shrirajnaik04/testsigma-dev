# Testsigma Local Agent Dockerfile
# This agent communicates ONLY with the local Testsigma server

FROM eclipse-temurin:11-jdk

LABEL maintainer="Testsigma"
LABEL description="Testsigma Local Agent - Communicates only with local server"

# Install necessary packages
RUN apt-get update && apt-get install -y \
  wget \
  curl \
  gnupg \
  unzip \
  && rm -rf /var/lib/apt/lists/*

# Install Chrome for browser testing
RUN wget -q -O - https://dl-ssl.google.com/linux/linux_signing_key.pub | apt-key add - \
  && echo "deb [arch=amd64] http://dl.google.com/linux/chrome/deb/ stable main" >> /etc/apt/sources.list.d/google-chrome.list \
  && apt-get update \
  && apt-get install -y google-chrome-stable \
  && rm -rf /var/lib/apt/lists/*

# Install Firefox
RUN apt-get update && apt-get install -y firefox-esr && rm -rf /var/lib/apt/lists/*

# Create app directory
WORKDIR /opt/app

# Create directories for agent data
RUN mkdir -p /opt/app/data /opt/app/logs

# Copy the built JAR file
COPY target/testsigma-local-agent-1.0.0.jar /opt/app/local-agent.jar

# Environment variables
ENV LOCAL_SERVER_URL=http://testsigma_server:9090
ENV TESTSIGMA_AGENT_HTTP_PORT=9393
ENV TS_DATA_DIR=/opt/app/data
ENV JAVA_OPTS="-Xms256m -Xmx512m"

# Expose the agent port
EXPOSE 9393

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:9393/agent/api/agent/health || exit 1

# Run the agent
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /opt/app/local-agent.jar --local.server.url=$LOCAL_SERVER_URL --server.port=$TESTSIGMA_AGENT_HTTP_PORT"]
