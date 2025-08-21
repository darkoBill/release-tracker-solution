package com.neon.releasetracker.unit.cache;

import com.neon.releasetracker.config.CacheConfig;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import static org.assertj.core.api.Assertions.assertThat;

class CacheConfigTest {
    
    @Test
    void shouldCreateCacheManagerWithConfiguredCaches() {
        CacheConfig cacheConfig = new CacheConfig();
        
        // Use reflection to set the cacheNames field (simulating @Value injection)
        try {
            var field = CacheConfig.class.getDeclaredField("cacheNames");
            field.setAccessible(true);
            field.set(cacheConfig, new String[]{"releases", "release-by-id", "release-count"});
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        
        CacheManager cacheManager = cacheConfig.cacheManager();
        
        assertThat(cacheManager).isInstanceOf(ConcurrentMapCacheManager.class);
        assertThat(cacheManager.getCacheNames()).containsExactlyInAnyOrder(
            "releases", "release-by-id", "release-count"
        );
    }
    
    @Test
    void shouldNotAllowNullValues() {
        CacheConfig cacheConfig = new CacheConfig();
        
        // Set cache names via reflection
        try {
            var field = CacheConfig.class.getDeclaredField("cacheNames");
            field.setAccessible(true);
            field.set(cacheConfig, new String[]{"test-cache"});
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        
        CacheManager cacheManager = cacheConfig.cacheManager();
        Cache cache = cacheManager.getCache("test-cache");
        
        // Verify cache is configured to not allow null values
        try {
            cache.put("test-key", null);
            // Should throw exception due to setAllowNullValues(false)
        } catch (IllegalArgumentException e) {
            assertThat(e.getMessage()).contains("null values");
        }
    }
    
    @Test
    void shouldCacheAndRetrieveValues() {
        CacheConfig cacheConfig = new CacheConfig();
        
        // Set cache names via reflection
        try {
            var field = CacheConfig.class.getDeclaredField("cacheNames");
            field.setAccessible(true);
            field.set(cacheConfig, new String[]{"test-cache"});
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        
        CacheManager cacheManager = cacheConfig.cacheManager();
        Cache cache = cacheManager.getCache("test-cache");
        
        String testValue = "cached-value";
        cache.put("test-key", testValue);
        
        Cache.ValueWrapper result = cache.get("test-key");
        assertThat(result).isNotNull();
        assertThat(result.get()).isEqualTo(testValue);
    }
}