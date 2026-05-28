# ============================================================
# Dockerfile for sc-gateway (Spring Cloud Gateway)
# ============================================================
# The gateway is the main entry point - it routes requests
# to all other services and handles JWT auth + rate limiting.
# ============================================================

# ----------------------------------------------------------
# Stage 1: Maven build
# ----------------------------------------------------------
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /build

RUN apk add --no-cache maven

# Copy POM files for dependency caching
COPY pom.xml ./
COPY sc-common/pom.xml ./sc-common/
COPY sc-gateway/pom.xml ./sc-gateway/

# Download dependencies
RUN mvn dependency:go-offline -pl sc-gateway -am -B -q 2>/dev/null || true

# Copy source code
COPY sc-common/ ./sc-common/
COPY sc-gateway/ ./sc-gateway/

# Build
RUN mvn package -pl sc-gateway -am -DskipTests -B -q

# ----------------------------------------------------------
# Stage 2: Production image
# ----------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine

# Create non-root user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Install curl for healthchecks
RUN apk add --no-cache curl

WORKDIR /app

# Copy built JAR
COPY --from=builder /build/sc-gateway/target/*.jar ./app.jar

# Set ownership
RUN chown -R appuser:appgroup /app
USER appuser

# Healthcheck
HEALTHCHECK --interval=30s --timeout=10s --retries=3 --start-period=60s \
    CMD curl -sf http://localhost:8080/actuator/health || exit 1

# Expose gateway port
EXPOSE 8080

# JVM flags optimized for gateway workload (high concurrency, low latency)
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -jar app.jar"]
