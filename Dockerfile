# ============================================================
# Multi-stage Dockerfile for Java Spring Boot Microservices
# ============================================================
# Parameterized build - pass SERVICE_NAME as build arg:
#   docker build --build-arg SERVICE_NAME=sc-gateway -t sc-gateway .
#
# Targets:
#   - builder:    Compiles the Maven project
#   - development: Hot-reload dev image with Spring DevTools
#   - production:  Minimal JRE-only production image
# ============================================================

ARG SERVICE_NAME=sc-gateway

# ----------------------------------------------------------
# Stage 1: Maven build
# ----------------------------------------------------------
FROM eclipse-temurin:17-jdk-alpine AS builder

ARG SERVICE_NAME
ENV SERVICE_NAME=${SERVICE_NAME}

WORKDIR /build

# Install Maven wrapper if present, otherwise use system Maven
RUN apk add --no-cache maven

# Copy parent POM and common module first for better layer caching
COPY pom.xml ./
COPY sc-common/pom.xml ./sc-common/
COPY ${SERVICE_NAME}/pom.xml ./${SERVICE_NAME}/

# Download dependencies (cached unless POM changes)
RUN mvn dependency:go-offline -pl ${SERVICE_NAME} -am -B -q 2>/dev/null || true

# Copy source code
COPY sc-common/ ./sc-common/
COPY ${SERVICE_NAME}/ ./${SERVICE_NAME}/

# Build the service
RUN mvn package -pl ${SERVICE_NAME} -am -DskipTests -B -q

# Find the built JAR
RUN JAR_PATH=$(find ./${SERVICE_NAME}/target -name "*.jar" -not -name "*-sources.jar" -not -name "*-javadoc.jar" | head -1) && \
    echo "Found JAR: ${JAR_PATH}" && \
    cp "${JAR_PATH}" /build/app.jar

# ----------------------------------------------------------
# Stage 2: Development image (with hot-reload support)
# ----------------------------------------------------------
FROM eclipse-temurin:17-jdk-alpine AS development

ARG SERVICE_NAME
ENV SERVICE_NAME=${SERVICE_NAME} \
    APP_NAME=${SERVICE_NAME} \
    JAVA_OPTS="-Xms256m -Xmx512m" \
    SPRING_DEVTOOLS_RESTART_ENABLED=true

WORKDIR /app

# Install curl for healthchecks
RUN apk add --no-cache curl bash

# Copy built JAR from builder
COPY --from=builder /build/app.jar ./app.jar

# Expose application port and debug port
EXPOSE 8080 5005

# Entrypoint with JVM options
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar app.jar"]

# ----------------------------------------------------------
# Stage 3: Production image (minimal JRE)
# ----------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine AS production

ARG SERVICE_NAME
ENV SERVICE_NAME=${SERVICE_NAME} \
    APP_NAME=${SERVICE_NAME} \
    JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Djava.security.egd=file:/dev/./urandom"

# Create non-root user for security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Install curl for healthchecks
RUN apk add --no-cache curl && \
    rm -rf /var/cache/apk/*

WORKDIR /app

# Copy built JAR from builder
COPY --from=builder /build/app.jar ./app.jar

# Change ownership and switch to non-root user
RUN chown -R appuser:appgroup /app
USER appuser

# Healthcheck
HEALTHCHECK --interval=30s --timeout=10s --retries=3 --start-period=60s \
    CMD curl -sf http://localhost:8080/actuator/health || exit 1

# Expose application port
EXPOSE 8080

# Spring Boot JVM flags for containers
# -XX:+UseContainerSupport: auto-detect container memory limits
# -XX:MaxRAMPercentage: use 75% of container memory
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -jar app.jar"]
