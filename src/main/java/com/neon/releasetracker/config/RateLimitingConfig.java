package com.neon.releasetracker.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class RateLimitingConfig {
    
    private final Map<String, Bucket> cache = new ConcurrentHashMap<>();
    
    public Bucket resolveBucket(String key) {
        return cache.computeIfAbsent(key, this::createNewBucket);
    }
    
    private Bucket createNewBucket(String key) {
        return Bucket.builder()
            .addLimit(Bandwidth.simple(100, Duration.ofMinutes(1))) // 100 requests per minute
            .addLimit(Bandwidth.simple(20, Duration.ofSeconds(10)))  // 20 requests per 10 seconds
            .build();
    }
}