package com.neon.releasetracker.integration;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.equalTo;

class SecurityIntegrationTest extends BaseIntegrationTest {
    
    @Test
    void shouldRequireAuthenticationForApiEndpoints() {
        asAnonymous()
        .when()
            .get("/api/releases")
        .then()
            .statusCode(401);
    }
    
    @Test
    void shouldAllowAccessWithValidCredentials() {
        asUser()
        .when()
            .get("/api/releases")
        .then()
            .statusCode(200);
    }
    
    @Test
    void shouldAllowPublicAccessToHealthEndpoint() {
        asAnonymous()
            .basePath("") // Reset basePath for actuator endpoints
        .when()
            .get("/actuator/health")
        .then()
            .statusCode(200)
            .body("status", equalTo("UP"));
    }
    
    @Test
    void shouldDenyDeleteForRegularUser() {
        // Create a release first as admin
        String releaseId = asAdminWithJson()
            .basePath("/api/releases")
            .body("""
                {
                    "name": "Test Release",
                    "description": "Test",
                    "status": "CREATED",
                    "releaseDate": "2024-12-31"
                }
                """)
        .when()
            .post()
        .then()
            .statusCode(201)
            .extract().path("data.id");
        
        // Try to delete as regular user
        asUser()
            .basePath("/api/releases")
        .when()
            .delete("/" + releaseId)
        .then()
            .statusCode(403);
    }
    
    @Test
    void shouldAllowDeleteForAdmin() {
        // Create a release first as admin
        String releaseId = asAdminWithJson()
            .basePath("/api/releases")
            .body("""
                {
                    "name": "Admin Test Release",
                    "description": "Test",
                    "status": "CREATED",
                    "releaseDate": "2024-12-31"
                }
                """)
        .when()
            .post()
        .then()
            .statusCode(201)
            .extract().path("data.id");
        
        // Delete as admin
        asAdmin()
            .basePath("/api/releases")
        .when()
            .delete("/" + releaseId)
        .then()
            .statusCode(204);
    }
}