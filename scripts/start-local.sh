#!/bin/bash
set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Configuration
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"
DB_CONTAINER_NAME="release-tracker-dev-db"
DB_PORT="5433"
DB_NAME="releases"
DB_USER="postgres"
DB_PASSWORD="postgres"
APP_PORT="8080"

print_step() {
    echo -e "${BLUE}[STEP]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

check_requirements() {
    print_step "Checking requirements..."
    
    # Check Java 21
    if ! java -version 2>&1 | grep -q "21\."; then
        print_error "Java 21 is required. Current version:"
        java -version
        exit 1
    fi
    
    # Check Docker
    if ! command -v docker &> /dev/null; then
        print_error "Docker is required but not installed"
        exit 1
    fi
    
    # Check if JAVA_HOME is set
    if [ -z "$JAVA_HOME" ]; then
        export JAVA_HOME="/usr/lib/jvm/java-21-openjdk-amd64"
        print_warning "JAVA_HOME not set, using: $JAVA_HOME"
    fi
    
    print_success "All requirements satisfied"
}

start_database() {
    print_step "Starting PostgreSQL database..."
    
    # Check if container already exists
    if docker ps -a --format '{{.Names}}' | grep -q "^${DB_CONTAINER_NAME}$"; then
        print_warning "Database container already exists"
        
        # Start if stopped
        if ! docker ps --format '{{.Names}}' | grep -q "^${DB_CONTAINER_NAME}$"; then
            docker start "$DB_CONTAINER_NAME"
        fi
    else
        # Create new container
        docker run -d \
            --name "$DB_CONTAINER_NAME" \
            -e POSTGRES_DB="$DB_NAME" \
            -e POSTGRES_USER="$DB_USER" \
            -e POSTGRES_PASSWORD="$DB_PASSWORD" \
            -p "$DB_PORT:5432" \
            postgres:16-alpine
    fi
    
    # Wait for database to be ready
    print_step "Waiting for database to be ready..."
    for i in {1..30}; do
        if docker exec "$DB_CONTAINER_NAME" pg_isready -U "$DB_USER" -d "$DB_NAME" >/dev/null 2>&1; then
            print_success "Database is ready"
            break
        fi
        echo -n "."
        sleep 1
        if [ $i -eq 30 ]; then
            print_error "Database failed to start"
            exit 1
        fi
    done
}

build_application() {
    print_step "Building application..."
    cd "$PROJECT_ROOT"
    
    ./gradlew clean build -x test --no-daemon
    print_success "Application built successfully"
}

start_application() {
    print_step "Starting Release Tracker application..."
    
    export JAVA_HOME="$JAVA_HOME"
    export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:${DB_PORT}/${DB_NAME}"
    export SPRING_DATASOURCE_USERNAME="$DB_USER"
    export SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD"
    export SERVER_PORT="$APP_PORT"
    export SPRING_PROFILES_ACTIVE="default"
    
    print_step "Environment variables set:"
    echo "  JAVA_HOME: $JAVA_HOME"
    echo "  Database URL: $SPRING_DATASOURCE_URL"
    echo "  Application Port: $APP_PORT"
    echo ""
    
    print_step "Starting application on port $APP_PORT..."
    print_warning "Use Ctrl+C to stop the application"
    echo ""
    
    ./gradlew bootRun --no-daemon
}

cleanup() {
    print_warning "Shutting down..."
    if docker ps --format '{{.Names}}' | grep -q "^${DB_CONTAINER_NAME}$"; then
        docker stop "$DB_CONTAINER_NAME" >/dev/null 2>&1
        print_success "Database stopped"
    fi
}

main() {
    echo ""
    echo "=================================="
    echo "  Release Tracker - Local Setup  "
    echo "=================================="
    echo ""
    
    trap cleanup EXIT
    
    check_requirements
    start_database
    build_application
    start_application
}

# Help message
if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
    echo "Usage: $0 [OPTIONS]"
    echo ""
    echo "Start Release Tracker application locally with PostgreSQL database"
    echo ""
    echo "Options:"
    echo "  -h, --help    Show this help message"
    echo ""
    echo "Environment variables (optional):"
    echo "  APP_PORT      Application port (default: 8080)"
    echo "  DB_PORT       Database port (default: 5433)" 
    echo ""
    echo "What this script does:"
    echo "  1. Checks Java 21 and Docker requirements"
    echo "  2. Starts PostgreSQL 16 in Docker container" 
    echo "  3. Builds the application with Gradle"
    echo "  4. Starts the Spring Boot application"
    echo ""
    echo "After startup, access:"
    echo "  • API: http://localhost:8080/api/releases"
    echo "  • Swagger UI: http://localhost:8080/swagger-ui.html"
    echo "  • Health: http://localhost:8080/actuator/health"
    exit 0
fi

main "$@"