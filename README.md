# Release Tracker

Backend service for managing software release lifecycle tracking built with Spring Boot 3.3.x and Java 21.

## Quick Start

**For Code Reviewers - Get Running in 30 seconds:**
```bash
./scripts/start-local.sh
```

**For Production Testing:**
```bash
./scripts/start-docker.sh
```

**[Complete Startup Guide](STARTUP_GUIDE.md)** - Detailed instructions for all setup options

### Prerequisites
- Java 21 (OpenJDK recommended)
- Docker & Docker Compose
- Gradle 8.10+ (wrapper included)

### Startup Options

| Method | Use Case | Command | Startup Time |
|--------|----------|---------|--------------|
| **Local Dev Script** | Code review, quick testing | `./scripts/start-local.sh` | ~30 seconds |
| **Docker Script** | Production testing, JVM tuning | `./scripts/start-docker.sh` | ~3-5 minutes |
| **Manual Setup** | Development, debugging | See [STARTUP_GUIDE.md](STARTUP_GUIDE.md) | Variable |

### Verification

After startup, verify the application:
```bash
# Health check
curl http://localhost:8080/actuator/health

# API test (with authentication)
curl -X POST http://localhost:8080/api/releases \
  -u "user:user" \
  -H "Content-Type: application/json" \
  -d '{"name":"Test Release","status":"CREATED","releaseDate":"2024-12-31"}'

# Web interface
open http://localhost:8080/swagger-ui.html
```

### Testing

```bash
# Unit tests (26 tests)
./gradlew test --tests "*unit*"

# Integration tests with Testcontainers (29 tests)  
./gradlew test --tests "*integration*"

# All tests
./gradlew test
```

## API Documentation

### Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/releases` | List releases with pagination and filtering |
| GET | `/api/releases/{id}` | Get single release by ID |
| POST | `/api/releases` | Create new release |
| PUT | `/api/releases/{id}` | Update existing release |
| DELETE | `/api/releases/{id}` | Delete release |

### Release Status Enum Values

The API uses enum constant names for JSON serialization to ensure machine-readable consistency:

| JSON Value | Display Name | Description |
|------------|--------------|-------------|
| `CREATED` | Created | Initial state |
| `IN_DEVELOPMENT` | In Development | Active development |
| `ON_DEV` | On DEV | Deployed to dev environment |
| `QA_DONE_ON_DEV` | QA Done on DEV | QA completed on dev |
| `ON_STAGING` | On staging | Deployed to staging |
| `QA_DONE_ON_STAGING` | QA done on STAGING | QA completed on staging |
| `ON_PROD` | On PROD | Deployed to production |
| `DONE` | Done | Release completed |

**Note:** The API accepts and returns enum constant names (e.g., `"IN_DEVELOPMENT"`) for consistency and machine readability. Display names are available via the `getDisplayName()` method for UI presentation.

### Query Parameters for GET /api/releases

- `page` - Page number (0-based)
- `size` - Page size (default: 20)
- `sort` - Sort field and direction (e.g., `releaseDate,desc`)
- `status` - Filter by status (use enum constant names from table above)
- `fromDate` - Filter releases from date (inclusive)
- `toDate` - Filter releases to date (inclusive)
- `q` - Text search in name and description

### Example API Calls

**Authentication Required:** All API endpoints require HTTP Basic Authentication.

```bash
# Create release (requires USER role)
curl -X POST http://localhost:8080/api/releases \
  -u "user:user" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Release 1.0",
    "description": "First major release",
    "status": "CREATED",
    "releaseDate": "2024-12-31"
  }'

# Get releases with filters (requires USER role)
curl -u "user:user" "http://localhost:8080/api/releases?status=CREATED&fromDate=2024-01-01&toDate=2024-12-31&page=0&size=10"

# Update release (requires USER role)
curl -X PUT http://localhost:8080/api/releases/{id} \
  -u "user:user" \
  -H "Content-Type: application/json" \
  -d '{
    "id": "{same-id}",
    "name": "Release 1.0 Updated",
    "description": "Updated description",
    "status": "IN_DEVELOPMENT",
    "releaseDate": "2025-01-15"
  }'

# Delete release (requires ADMIN role)
curl -X DELETE http://localhost:8080/api/releases/{id} \
  -u "admin:admin"

# Public endpoints (no authentication required)
curl http://localhost:8080/actuator/health
curl http://localhost:8080/swagger-ui.html
```

## Architecture & Design Decisions

### JVM Configuration (Container-Aware)

**G1 Garbage Collector (Default)**
```bash
-XX:+UseG1GC                    # Low-latency GC for web applications
-XX:MaxGCPauseMillis=200        # Target pause time under 200ms
-XX:+UseStringDeduplication     # Reduce memory usage from duplicate strings
```

**Container-Aware Memory Management**
```bash
-XX:+UseContainerSupport        # Recognize container memory limits
-XX:InitialRAMPercentage=50     # Start with 50% of container memory
-XX:MaxRAMPercentage=75         # Use up to 75% of container memory
-XX:+AlwaysPreTouch            # Pre-allocate heap pages for consistent performance
```

**Observability & Crash Safety**
```bash
-Xlog:gc*,safepoint:file=/tmp/jvm-gc.log    # GC logging for performance analysis
-XX:+HeapDumpOnOutOfMemoryError             # Generate heap dump on OOM
-XX:+ExitOnOutOfMemoryError                 # Fail fast on OOM for container restart
```

**ZGC Alternative** (Ultra-low latency)
For applications requiring sub-10ms pause times, override with:
```bash
JAVA_TOOL_OPTIONS="-XX:+UseContainerSupport -XX:+UnlockExperimentalVMOptions -XX:+UseZGC -XX:MaxRAMPercentage=75"
```

### Technical Decisions

**Liquibase**: Database schema changes tracked in version control with rollback support. Ensures consistent schema across all environments.

**Virtual Threads**: Java 21 virtual threads handle high concurrency with minimal memory overhead. Works with blocking I/O operations like JDBC without reactive complexity.

**HikariCP Configuration**: Connection pool tuned for PostgreSQL with 30 connections (typical PostgreSQL limit ~50-100), 2s timeout for fail-fast under load. For high-transaction workloads, PgBouncer connection pooler can be added to multiplex database connections and handle thousands of concurrent database sessions efficiently.

**Response Envelope**: Consistent API structure with data and metadata fields. Enables uniform error handling and pagination without polluting response data.

**Database Indexes**: Optimized for query patterns - status filtering, date ranges, and case-insensitive name searches.

## Testing Strategy

### Unit Tests
Service layer business logic with mocked dependencies. MapStruct mapper validation. Test coverage focuses on business rules and data transformation.

### Integration Tests
Full HTTP request/response validation using MockMvc. Real PostgreSQL instance via Testcontainers. Tests cover happy paths, error scenarios, pagination, and filtering.

## Quality Attributes

### Performance
Database indexes on frequently queried columns. Connection pooling prevents connection exhaustion. Pagination limits result set size. Virtual threads handle concurrent requests efficiently.

### Reliability
Request validation at controller boundary. Graceful error handling with meaningful messages. Comprehensive test coverage. Health checks via Actuator endpoints.

### Maintainability
Layered architecture with clear separation of concerns. Consistent naming conventions. Auto-generated API documentation. Predictable project structure.

### Scalability
Stateless design enables horizontal scaling. Connection pool protects database. Virtual threads scale to thousands of concurrent requests. Efficient resource management.

## Configuration (12-Factor: Config)

### Environment Variables
All configuration externalized via environment variables:

**Database (Backing Services)**
```bash
DATABASE_URL=postgresql://user:pass@host:5432/dbname  # Complete database connection
DB_NAME=releases                                       # Database name (legacy support)
DB_USERNAME=postgres                                   # Database user (legacy support)
DB_PASSWORD=postgres                                   # Database password (legacy support)
```

**Application (Port Binding)**
```bash
PORT=8080                          # HTTP server port
SPRING_PROFILES_ACTIVE=docker      # Runtime profile selection
```

**JVM Tuning (Container-Aware)**
```bash
JAVA_TOOL_OPTIONS="-XX:+UseG1GC -XX:MaxRAMPercentage=75"  # Override JVM flags
APP_MEMORY_LIMIT=1G                                        # Container memory limit
```

**Observability**
```bash
MANAGEMENT_ENDPOINTS=health,info,metrics    # Exposed Actuator endpoints
LOG_LEVEL=INFO                              # Root logging level
```

**Graceful Shutdown (Disposability)**
```bash
SERVER_SHUTDOWN=graceful      # Enable graceful shutdown
SHUTDOWN_TIMEOUT=30s          # Maximum shutdown time
```

### JVM Flag Override Examples

**Development (Verbose Logging)**
```bash
JAVA_TOOL_OPTIONS="-XX:+UseG1GC -Xlog:gc*:stdout -XX:MaxRAMPercentage=50"
```

**Production (Optimized)**
```bash
JAVA_TOOL_OPTIONS="-XX:+UseG1GC -XX:MaxRAMPercentage=75 -XX:+UseStringDeduplication"
```

**Ultra-Low Latency (ZGC)**
```bash
JAVA_TOOL_OPTIONS="-XX:+UseZGC -XX:MaxRAMPercentage=75 -XX:+UnlockExperimentalVMOptions"
```

## Assumptions

1. UUID primary keys for distributed system compatibility
2. Case-insensitive unique constraint on release names
3. UTC timestamps using Instant type
4. English-only API responses
5. JSON structured logging for log aggregation

## Security & Performance Features

### Authentication & Authorization
- **HTTP Basic Authentication** with configurable credentials
- **Role-based access control** with admin and user roles
- **Method-level security** with @PreAuthorize annotations
- DELETE operations restricted to ROLE_ADMIN users
- Public endpoints for health checks and API documentation

### Rate Limiting
- **In-memory rate limiting** using Bucket4j (100 req/min, 20 req/10s per IP)
- **Client IP extraction** from X-Forwarded-For and X-Real-IP headers  
- **Rate limit headers** in responses (X-RateLimit-Remaining)
- **429 Too Many Requests** when limits exceeded
- Health and admin endpoints excluded from rate limiting

### Caching Strategy
- **Application-level caching** with Spring Cache and ConcurrentHashMap
- **Query result caching** for releases list and individual lookups
- **Cache eviction** on create, update, and delete operations
- Configurable cache names via environment variables
- Cache disabled for tests to ensure test isolation

### Development Tools
- **Spring Boot DevTools** for automatic application reload during development
- **Externalized configuration** following 12-factor app principles
- **Comprehensive test coverage** (54 tests: 26 unit + 29 integration)

## Known Limitations

1. Single database instance (no read replicas)
2. No audit logging for compliance tracking  
3. In-memory rate limiting (not distributed across instances)
4. Basic authentication only (no OAuth2/JWT support)

## Future Improvements

### 12-Factor Enhancements

**Config Management**
- HashiCorp Vault integration for secrets management
- AWS Systems Manager Parameter Store support
- Kubernetes ConfigMaps and Secrets integration

**CI/CD Pipeline (Build/Release/Run)**
- GitHub Actions workflow for automated builds
- Container registry integration (ECR, GCR, DockerHub)
- Multi-stage deployments with environment promotion

**Telemetry & Monitoring**
- OpenTelemetry integration for distributed tracing
- Prometheus metrics export with custom business metrics
- Structured logging with correlation IDs across service boundaries

### Production Readiness

**Enhanced Security**
- OAuth2 resource server with JWT validation (upgrade from Basic Auth)
- Enhanced RBAC with fine-grained permissions
- Redis-backed distributed rate limiting (upgrade from in-memory)
- Audit logging with Spring Data Envers for compliance tracking

**Database Scaling**
- Read replica configuration for query load distribution  
- Database connection pooling with PgBouncer for high-transaction workloads
- Distributed caching with Redis (upgrade from in-memory caching)
- Database partitioning for large datasets

**Infrastructure**
- Kubernetes manifests with HPA (Horizontal Pod Autoscaler)
- Load balancing with session affinity for rate limiting consistency

**Resilience**
- Circuit breaker pattern with Resilience4j
- Retry mechanisms with exponential backoff
- Database connection pooling optimization

### Advanced Features
- WebSocket support for real-time release status updates
- Batch operations endpoint for bulk release management
- Export functionality (CSV, Excel) with async processing
- Event sourcing for complete audit trail
- GraphQL endpoint for flexible data queries

## Contributing

Follow existing code patterns. Add appropriate test coverage. Update API documentation. Ensure all tests pass. Use conventional commit messages.

## License

Apache License 2.0