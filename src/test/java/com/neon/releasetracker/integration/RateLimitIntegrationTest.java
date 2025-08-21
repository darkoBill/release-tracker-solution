package com.neon.releasetracker.integration;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.notNullValue;

class RateLimitIntegrationTest extends BaseIntegrationTest {
    
    @Test
    void shouldAddRateLimitHeaders() {
        asUser()
        .when()
            .get("/api/releases")
        .then()
            .statusCode(200)
            .header("X-RateLimit-Remaining", notNullValue());
    }
    
    @Test
    void shouldNotRateLimitHealthEndpoint() {
        // Make multiple rapid requests to health endpoint
        for (int i = 0; i < 5; i++) {
            asAnonymous()
                .basePath("") // Reset basePath for actuator endpoints
            .when()
                .get("/actuator/health")
            .then()
                .statusCode(200);
        }
    }
    
    @Test
    void shouldAllowRequestsWithinLimit() {
        // Make a few requests within the rate limit
        for (int i = 0; i < 3; i++) {
            asUser()
            .when()
                .get("/api/releases")
            .then()
                .statusCode(200);
        }
    }
    
    @Test
    void shouldExtractClientIpFromXForwardedForHeader() {
        asUser()
            .header("X-Forwarded-For", "192.168.1.100, 10.0.0.1")
        .when()
            .get("/api/releases")
        .then()
            .statusCode(200)
            .header("X-RateLimit-Remaining", notNullValue());
    }
    
    @Test
    void shouldExtractClientIpFromXRealIpHeader() {
        asUser()
            .header("X-Real-IP", "192.168.1.200")
        .when()
            .get("/api/releases")
        .then()
            .statusCode(200)
            .header("X-RateLimit-Remaining", notNullValue());
    }
}