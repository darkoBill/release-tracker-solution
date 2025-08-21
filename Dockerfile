FROM gradle:8.10-jdk21 AS builder

WORKDIR /app

COPY build.gradle.kts settings.gradle.kts gradle.properties ./
COPY src ./src

RUN gradle build -x test --no-daemon

FROM eclipse-temurin:21-jre-alpine

RUN apk add --no-cache curl && \
    addgroup -g 1001 -S appgroup && \
    adduser -u 1001 -S appuser -G appgroup && \
    mkdir -p /tmp && \
    chown appuser:appgroup /tmp

WORKDIR /app

COPY --from=builder --chown=appuser:appgroup /app/build/libs/release-tracker.jar app.jar

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health/readiness || exit 1

ENV JAVA_TOOL_OPTIONS="-XX:+UseContainerSupport \
    -XX:+UseG1GC \
    -XX:InitialRAMPercentage=50 \
    -XX:MinRAMPercentage=50 \
    -XX:MaxRAMPercentage=75 \
    -XX:+AlwaysPreTouch \
    -XX:+UseStringDeduplication \
    -XX:MaxGCPauseMillis=200 \
    -Xlog:gc*,safepoint:file=/tmp/jvm-gc.log:time,uptime,tid,level,tags \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=/tmp/heapdump.hprof \
    -XX:+ExitOnOutOfMemoryError \
    -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["java", "-jar", "app.jar"]