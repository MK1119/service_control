# ============================================================
# Dockerfile for sc-channel-service
# ============================================================

# ----------------------------------------------------------
# Stage 1: Maven build
# ----------------------------------------------------------
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /build

RUN apk add --no-cache maven

COPY pom.xml ./
COPY sc-common/pom.xml ./sc-common/
COPY sc-channel-service/pom.xml ./sc-channel-service/

RUN mvn dependency:go-offline -pl sc-channel-service -am -B -q 2>/dev/null || true

COPY sc-common/ ./sc-common/
COPY sc-channel-service/ ./sc-channel-service/

RUN mvn package -pl sc-channel-service -am -DskipTests -B -q

# ----------------------------------------------------------
# Stage 2: Production image
# ----------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
RUN apk add --no-cache curl

WORKDIR /app

COPY --from=builder /build/sc-channel-service/target/*.jar ./app.jar

RUN chown -R appuser:appgroup /app
USER appuser

HEALTHCHECK --interval=30s --timeout=10s --retries=3 --start-period=60s \
    CMD curl -sf http://localhost:8085/actuator/health || exit 1

EXPOSE 8085

ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -jar app.jar"]
