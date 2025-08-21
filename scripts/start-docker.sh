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
    
    # Check Docker
    if ! command -v docker &> /dev/null; then
        print_error "Docker is required but not installed"
        exit 1
    fi
    
    # Check Docker Compose
    if ! docker compose version &> /dev/null; then
        print_error "Docker Compose is required but not available"
        exit 1
    fi
    
    print_success "All requirements satisfied"
}

setup_environment() {
    print_step "Setting up environment configuration..."
    
    cd "$PROJECT_ROOT"
    
    if [ ! -f .env ]; then
        cp .env.example .env
        print_success "Created .env file from template"
    else
        print_warning ".env file already exists"
    fi
}

start_services() {
    print_step "Starting services with Docker Compose..."
    
    cd "$PROJECT_ROOT"
    
    # Stop any existing services
    docker compose down --remove-orphans >/dev/null 2>&1 || true
    
    print_step "Building and starting containers..."
    print_warning "This may take a few minutes on first run..."
    
    # Start services in background
    docker compose up --build -d
    
    print_step "Waiting for services to be ready..."
    
    # Wait for database
    for i in {1..30}; do
        if docker compose exec postgres pg_isready -U postgres -d releases >/dev/null 2>&1; then
            print_success "Database is ready"
            break
        fi
        echo -n "."
        sleep 2
        if [ $i -eq 30 ]; then
            print_error "Database failed to start"
            exit 1
        fi
    done
    
    # Wait for application
    for i in {1..60}; do
        if curl -s http://localhost:8080/actuator/health >/dev/null 2>&1; then
            print_success "Application is ready"
            break
        fi
        echo -n "."
        sleep 2
        if [ $i -eq 60 ]; then
            print_error "Application failed to start"
            print_step "Checking application logs..."
            docker compose logs app
            exit 1
        fi
    done
}

show_status() {
    print_step "Service status:"
    docker compose ps
    echo ""
    
    print_success "Release Tracker is running!"
    echo ""
    echo "Access the application at:"
    echo "  • API: http://localhost:8080/api/releases"
    echo "  • Swagger UI: http://localhost:8080/swagger-ui.html"  
    echo "  • Health: http://localhost:8080/actuator/health"
    echo ""
    echo "Useful commands:"
    echo "  • View logs: docker compose logs -f app"
    echo "  • Stop services: docker compose down"
    echo "  • Restart: docker compose restart"
    echo ""
}

cleanup() {
    if [[ "${1:-}" == "--cleanup" ]]; then
        print_warning "Stopping and cleaning up containers..."
        cd "$PROJECT_ROOT"
        docker compose down --volumes --remove-orphans
        print_success "Cleanup completed"
        exit 0
    fi
}

main() {
    echo ""
    echo "====================================="
    echo "  Release Tracker - Docker Setup    "
    echo "====================================="
    echo ""
    
    check_requirements
    setup_environment
    start_services
    show_status
}

# Help message
if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
    echo "Usage: $0 [OPTIONS]"
    echo ""
    echo "Start Release Tracker application with Docker Compose"
    echo ""
    echo "Options:"
    echo "  -h, --help     Show this help message"
    echo "  --cleanup      Stop services and remove volumes"
    echo ""
    echo "What this script does:"
    echo "  1. Checks Docker and Docker Compose requirements"
    echo "  2. Sets up .env file from template if not exists"
    echo "  3. Builds and starts all services with Docker Compose"
    echo "  4. Waits for services to be healthy"
    echo "  5. Shows access URLs and useful commands"
    echo ""
    echo "Services started:"
    echo "  • PostgreSQL 16 database"
    echo "  • Release Tracker application with JVM tuning"
    echo ""
    echo "After startup, access:"
    echo "  • API: http://localhost:8080/api/releases"
    echo "  • Swagger UI: http://localhost:8080/swagger-ui.html"
    echo "  • Health: http://localhost:8080/actuator/health"
    exit 0
fi

cleanup "$@"
main "$@"