# Release Tracker - Startup Guide

This guide provides multiple ways to start the Release Tracker application, designed for code reviewers and developers to get the system running quickly.

## 🚀 Quick Start Options

### Option 1: Automated Local Development (Recommended for Code Review)
```bash
./scripts/start-local.sh
```

**What it does:**
- Checks Java 21 and Docker requirements automatically
- Starts PostgreSQL 16 in Docker container (port 5433)
- Builds application with Gradle
- Runs Spring Boot application with proper environment variables
- Shows all access URLs when ready

**Best for:** Code reviewers who want to quickly test the application functionality

### Option 2: Full Docker Environment (Production-like)
```bash
./scripts/start-docker.sh
```

**What it does:**
- Validates Docker and Docker Compose installation
- Sets up environment configuration (.env file)
- Builds Docker image with multi-stage build
- Starts PostgreSQL + Application with container-aware JVM tuning
- Waits for health checks and shows status

**Best for:** Testing production-ready deployment and JVM tuning features

### Option 3: Manual Setup (Development)
For developers who want full control:

```bash
# 1. Start PostgreSQL
docker run -d --name release-tracker-db \
  -e POSTGRES_DB=releases \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 postgres:16-alpine

# 2. Set environment variables
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/releases
export SPRING_DATASOURCE_USERNAME=postgres  
export SPRING_DATASOURCE_PASSWORD=postgres

# 3. Run application
./gradlew bootRun
```

## 📋 Prerequisites

### Required Software
- **Java 21** (OpenJDK recommended)
- **Docker** (for PostgreSQL database)
- **Docker Compose** (for full Docker setup)

### Installation Commands (Ubuntu/Debian)
```bash
# Install Java 21
sudo apt update
sudo apt install openjdk-21-jdk

# Install Docker
sudo apt install docker.io docker-compose-plugin

# Verify installations
java -version    # Should show Java 21
docker --version
docker compose version
```

## 🔍 Verification Steps

After starting the application, verify it's working:

### 1. Health Check
```bash
curl http://localhost:8080/actuator/health
# Expected: {"status":"UP",...}
```

### 2. API Test
```bash
# Create a release
curl -X POST http://localhost:8080/api/releases \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test Release 1.0",
    "description": "Test release for verification", 
    "status": "CREATED",
    "releaseDate": "2024-12-31"
  }'

# List releases
curl http://localhost:8080/api/releases
```

### 3. Web Interface
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **API Docs**: http://localhost:8080/api-docs

## 🐛 Troubleshooting

### Common Issues

**Java Version Error**
```bash
# Check current Java version
java -version

# Set JAVA_HOME if needed
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
```

**Port Already in Use**
```bash
# Check what's using port 8080
sudo lsof -i :8080

# Or change application port
export SERVER_PORT=8081
```

**Database Connection Failed**
```bash
# Check if PostgreSQL container is running
docker ps | grep postgres

# Check database logs
docker logs release-tracker-db
```

**Docker Build Slow**
The first Docker build can take 5-10 minutes. Subsequent builds are faster due to layer caching.

### Script Help
Both scripts provide detailed help:
```bash
./scripts/start-local.sh --help
./scripts/start-docker.sh --help
```

## 🔧 Configuration

### Environment Variables
Key variables that can be customized:

```bash
# Application
SERVER_PORT=8080                    # HTTP server port
SPRING_PROFILES_ACTIVE=default      # Spring profile

# Database  
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/releases
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres

# JVM Tuning (Docker only)
JAVA_TOOL_OPTIONS="-XX:+UseG1GC -XX:MaxRAMPercentage=75"
```

### Customizing Scripts
Edit the configuration section at the top of each script:

```bash
# In scripts/start-local.sh
DB_PORT="5433"          # Change database port
APP_PORT="8080"         # Change application port
DB_NAME="releases"      # Change database name
```

## 📊 Monitoring & Logs

### Application Logs
**Local setup:**
```bash
# Logs are shown in terminal where application runs
# Structured JSON format with timestamps
```

**Docker setup:**
```bash
# View application logs
docker compose logs -f app

# View database logs  
docker compose logs -f postgres

# View all logs
docker compose logs -f
```

### JVM Monitoring (Docker)
JVM logs and heap dumps are written to container volumes:
```bash
# Access JVM GC logs
docker compose exec app cat /tmp/jvm-gc.log

# List heap dumps (if OOM occurred)
docker compose exec app ls -la /tmp/*.hprof
```

### Health Endpoints
- **Health**: http://localhost:8080/actuator/health
- **Info**: http://localhost:8080/actuator/info  
- **Metrics**: http://localhost:8080/actuator/metrics

## 🏁 Cleanup

### Stop Services
**Local setup:**
```bash
# Ctrl+C to stop application
# Stop database container
docker stop release-tracker-dev-db
```

**Docker setup:**
```bash
# Stop all services
docker compose down

# Stop and remove volumes (full cleanup)
./scripts/start-docker.sh --cleanup
```

## 💡 Best Practices for Code Reviewers

1. **Quick Verification**: Use `./scripts/start-local.sh` for fastest startup
2. **Test API**: Use Swagger UI at http://localhost:8080/swagger-ui.html
3. **Check Logs**: Structured JSON logs provide good debugging info
4. **Performance**: Docker setup demonstrates production JVM tuning
5. **Cleanup**: Always run cleanup commands when done testing

## 📞 Getting Help

If you encounter issues:

1. Check the troubleshooting section above
2. Run scripts with `--help` flag for detailed information
3. Check application logs for specific error messages
4. Verify all prerequisites are installed correctly

The startup scripts are designed to be self-documenting and provide clear error messages when things go wrong.