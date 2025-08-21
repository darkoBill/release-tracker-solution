package com.neon.releasetracker.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neon.releasetracker.repository.ReleaseRepository;
import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static io.restassured.RestAssured.given;

/**
 * Base class for all integration tests providing:
 * - PostgreSQL Testcontainer setup via TestcontainersConfiguration
 * - Authentication helper methods
 * - Common test utilities
 * - Database cleanup
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, TestRateLimitingConfig.class})
public abstract class BaseIntegrationTest {
    
    @LocalServerPort
    protected int port;
    
    @Autowired
    protected ObjectMapper objectMapper;
    
    @Autowired
    protected ReleaseRepository releaseRepository;
    
    // Test user credentials
    protected static final String ADMIN_USERNAME = "admin";
    protected static final String ADMIN_PASSWORD = "admin";
    protected static final String USER_USERNAME = "user";
    protected static final String USER_PASSWORD = "user";
    
    @BeforeEach
    void setUpBase() {
        RestAssured.port = port;
        RestAssured.basePath = ""; // Reset basePath for each test
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }
    
    @AfterEach
    void tearDownBase() {
        // Clean up database after each test
        releaseRepository.deleteAll();
    }
    
    /**
     * Create authenticated request as admin user
     */
    protected RequestSpecification asAdmin() {
        return given().auth().basic(ADMIN_USERNAME, ADMIN_PASSWORD);
    }
    
    /**
     * Create authenticated request as regular user
     */
    protected RequestSpecification asUser() {
        return given().auth().basic(USER_USERNAME, USER_PASSWORD);
    }
    
    /**
     * Create unauthenticated request
     */
    protected RequestSpecification asAnonymous() {
        return given();
    }
    
    /**
     * Helper to create JSON request with admin auth
     */
    protected RequestSpecification asAdminWithJson() {
        return asAdmin().contentType("application/json");
    }
    
    /**
     * Helper to create JSON request with user auth
     */
    protected RequestSpecification asUserWithJson() {
        return asUser().contentType("application/json");
    }
}