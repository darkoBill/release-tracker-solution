package com.neon.releasetracker.unit.ratelimit;

import com.neon.releasetracker.config.RateLimitingConfig;
import io.github.bucket4j.Bucket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitingConfigTest {
    
    private RateLimitingConfig rateLimitingConfig;
    
    @BeforeEach
    void setUp() {
        rateLimitingConfig = new RateLimitingConfig();
    }
    
    @Test
    void shouldCreateBucketForNewKey() {
        String key = "test-ip-1";
        
        Bucket bucket = rateLimitingConfig.resolveBucket(key);
        
        assertThat(bucket).isNotNull();
        assertThat(bucket.getAvailableTokens()).isEqualTo(20); // 20 requests per 10 seconds limit
    }
    
    @Test
    void shouldReturnSameBucketForSameKey() {
        String key = "test-ip-2";
        
        Bucket bucket1 = rateLimitingConfig.resolveBucket(key);
        Bucket bucket2 = rateLimitingConfig.resolveBucket(key);
        
        assertThat(bucket1).isSameAs(bucket2);
    }
    
    @Test
    void shouldCreateDifferentBucketsForDifferentKeys() {
        String key1 = "test-ip-3";
        String key2 = "test-ip-4";
        
        Bucket bucket1 = rateLimitingConfig.resolveBucket(key1);
        Bucket bucket2 = rateLimitingConfig.resolveBucket(key2);
        
        assertThat(bucket1).isNotSameAs(bucket2);
    }
    
    @Test
    void shouldConsumeTokesFromBucket() {
        String key = "test-ip-5";
        Bucket bucket = rateLimitingConfig.resolveBucket(key);
        
        long initialTokens = bucket.getAvailableTokens();
        boolean consumed = bucket.tryConsume(1);
        
        assertThat(consumed).isTrue();
        assertThat(bucket.getAvailableTokens()).isEqualTo(initialTokens - 1);
    }
    
    @Test
    void shouldRejectRequestsWhenBucketIsEmpty() {
        String key = "test-ip-6";
        Bucket bucket = rateLimitingConfig.resolveBucket(key);
        
        // Consume all tokens
        bucket.tryConsume(20); // Exhaust the 10-second window limit
        
        boolean consumed = bucket.tryConsume(1);
        
        assertThat(consumed).isFalse();
        assertThat(bucket.getAvailableTokens()).isEqualTo(0);
    }
}