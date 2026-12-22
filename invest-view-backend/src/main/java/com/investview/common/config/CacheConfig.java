package com.investview.common.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * In-memory cache configuration for computed portfolio charts and candle lookups.
 * Uses Spring's built-in ConcurrentMapCacheManager (zero extra dependency);
 * can be swapped with Caffeine or Redis for TTL/eviction policies in production.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String PORTFOLIO_CHARTS_CACHE = "portfolioCharts";

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager(PORTFOLIO_CHARTS_CACHE);
    }
}
