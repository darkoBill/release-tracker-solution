#!/bin/bash

# Start database quickly for testing
docker run -d --rm --name test-db -e POSTGRES_DB=releases -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -p 5434:5432 postgres:16-alpine

sleep 3

# Start app in background
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5434/releases  
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=postgres

./gradlew bootRun --no-daemon &
APP_PID=$!

# Wait for app to start
echo "Waiting for app to start..."
for i in {1..30}; do
    if curl -s http://localhost:8080/actuator/health >/dev/null 2>&1; then
        echo "App is ready!"
        break
    fi
    sleep 2
done

# Test validation
echo "Testing validation response:"
curl -v -X POST http://localhost:8080/api/releases \
  -H "Content-Type: application/json" \
  -d '{
    "name": "",
    "status": null,
    "releaseDate": null
  }'

# Cleanup
kill $APP_PID
docker stop test-db