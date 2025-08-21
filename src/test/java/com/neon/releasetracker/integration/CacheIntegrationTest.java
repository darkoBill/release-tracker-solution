package com.neon.releasetracker.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import static org.assertj.core.api.Assertions.assertThat;

class CacheIntegrationTest extends BaseIntegrationTest {
    
    @Autowired
    private CacheManager cacheManager;
    
    @Test
    void shouldHaveConfiguredCaches() {
        assertThat(cacheManager.getCacheNames())
            .contains("releases", "release-by-id", "release-count");
    }
    
    @Test
    void shouldCacheReleaseQueries() {
        // Create a release
        String releaseId = asAdminWithJson()
            .body("""
                {
                    "name": "Cache Test Release",
                    "description": "Test caching",
                    "status": "CREATED",
                    "releaseDate": "2024-12-31"
                }
                """)
        .when()
            .post("/api/releases")
        .then()
            .statusCode(201)
            .extract().path("data.id");
        
        // First request - should populate cache
        asUser()
        .when()
            .get("/api/releases/" + releaseId)
        .then()
            .statusCode(200);
        
        // Check if the response is cached
        Cache cache = cacheManager.getCache("release-by-id");
        assertThat(cache).isNotNull();
        // Parse the UUID for cache key lookup
        java.util.UUID cacheKey = java.util.UUID.fromString(releaseId);
        assertThat(cache.get(cacheKey)).isNotNull();
    }
    
    @Test
    void shouldEvictCacheOnUpdate() {
        // Create a release
        String releaseId = asAdminWithJson()
            .body("""
                {
                    "name": "Update Cache Test",
                    "description": "Test cache eviction",
                    "status": "CREATED",
                    "releaseDate": "2024-12-31"
                }
                """)
        .when()
            .post("/api/releases")
        .then()
            .statusCode(201)
            .extract().path("data.id");
        
        // Get the release to populate cache
        asUser()
        .when()
            .get("/api/releases/" + releaseId)
        .then()
            .statusCode(200);
        
        // Verify cache is populated
        Cache cache = cacheManager.getCache("release-by-id");
        java.util.UUID cacheKey = java.util.UUID.fromString(releaseId);
        assertThat(cache.get(cacheKey)).isNotNull();
        
        // Update the release - this should evict cache
        asAdminWithJson()
            .body(String.format("""
                {
                    "id": "%s",
                    "name": "Updated Cache Test",
                    "description": "Updated description",
                    "status": "IN_DEVELOPMENT",
                    "releaseDate": "2024-12-31"
                }
                """, releaseId))
        .when()
            .put("/api/releases/" + releaseId)
        .then()
            .statusCode(200);
        
        // Cache should be cleared after update
        Cache releasesCache = cacheManager.getCache("releases");
        Cache releaseByIdCache = cacheManager.getCache("release-by-id");
        Cache releaseCountCache = cacheManager.getCache("release-count");
        
        // All caches should be empty after update (cache evict with allEntries = true)
        java.util.concurrent.ConcurrentHashMap<?, ?> releasesMap = (java.util.concurrent.ConcurrentHashMap<?, ?>) releasesCache.getNativeCache();
        java.util.concurrent.ConcurrentHashMap<?, ?> releaseByIdMap = (java.util.concurrent.ConcurrentHashMap<?, ?>) releaseByIdCache.getNativeCache();
        java.util.concurrent.ConcurrentHashMap<?, ?> releaseCountMap = (java.util.concurrent.ConcurrentHashMap<?, ?>) releaseCountCache.getNativeCache();
        
        assertThat(releasesMap).isEmpty();
        assertThat(releaseByIdMap).isEmpty();
        assertThat(releaseCountMap).isEmpty();
    }
    
    @Test
    void shouldWorkWithoutCacheForDirectCacheOperations() {
        Cache testCache = cacheManager.getCache("releases");
        assertThat(testCache).isNotNull();
        
        testCache.put("test-key", "test-value");
        assertThat(testCache.get("test-key").get()).isEqualTo("test-value");
        
        testCache.evict("test-key");
        assertThat(testCache.get("test-key")).isNull();
    }
}