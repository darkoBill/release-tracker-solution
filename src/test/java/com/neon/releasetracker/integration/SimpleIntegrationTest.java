package com.neon.releasetracker.integration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SimpleIntegrationTest {
    
    @Test
    void contextLoads() {
        // This test will fail if application context doesn't load
    }
}