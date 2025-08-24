package com.reliaquest.api.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.TimeUnit;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;

public class CacheConfig {
    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager("employeesCache");
        cacheManager.setCaffeine(
                Caffeine.newBuilder().expireAfterWrite(5, TimeUnit.MINUTES).maximumSize(1000));
        return cacheManager;
    }
}
