# Multi-stage build: compile BrightGate inside Docker (no pre-built JAR required).
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /workspace

RUN apk add --no-cache bash

COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
COPY brightgate brightgate
COPY brightidentity brightidentity
COPY brightauth brightauth
COPY lumenid lumenid

RUN chmod +x gradlew \
    && ./gradlew :brightgate:bootJar -x test --no-daemon

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN apk add --no-cache curl \
    && addgroup -S brightgate && adduser -S brightgate -G brightgate

COPY --from=builder /workspace/brightgate/build/libs/brightgate-*.jar app.jar

USER brightgate

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -fsS http://127.0.0.1:8080/actuator/health/liveness >/dev/null || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
