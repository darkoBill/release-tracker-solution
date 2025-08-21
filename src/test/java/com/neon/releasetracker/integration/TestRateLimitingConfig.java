package com.neon.releasetracker.integration;

import com.neon.releasetracker.config.RateLimitingConfig;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

import java.time.Duration;

@TestConfiguration
@Profile("test")
public class TestRateLimitingConfig {
    
    /**
     * For tests, override rate limiting to be very permissive
     */
    @Bean
    @Primary
    public RateLimitingConfig testRateLimitingConfig() {
        return new RateLimitingConfig() {
            @Override
            public Bucket resolveBucket(String key) {
                // Return a bucket with very high limits for tests
                return Bucket.builder()
                    .addLimit(Bandwidth.simple(10000, Duration.ofMinutes(1)))
                    .build();
            }
        };
    }
}