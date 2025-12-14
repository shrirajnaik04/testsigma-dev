# Testsigma Server Dockerfile
# Note: Build the server jar locally first with: mvnw install -DskipTests
FROM eclipse-temurin:11-jre

LABEL maintainer="Testsigma"
LABEL description="Testsigma Server"

WORKDIR /opt/app

# Copy the pre-built jar and dependencies
COPY target/testsigma-server.jar app.jar
COPY target/lib /opt/app/lib

# Create data directory
RUN mkdir -p /opt/app/ts_data

# Expose port
EXPOSE 9090 443

# Environment variables
ENV MYSQL_HOST_NAME=mysql
ENV MYSQL_PORT=3306
ENV MYSQL_DB_NAME=testsigma_opensource
ENV MYSQL_USER=root
ENV MYSQL_PASSWORD=root
ENV TS_DATA_DIR=/opt/app/ts_data

# Run the application with classpath including lib folder
ENTRYPOINT ["java", "-cp", "app.jar:lib/*", "com.testsigma.TestsigmaWebApplication"]
