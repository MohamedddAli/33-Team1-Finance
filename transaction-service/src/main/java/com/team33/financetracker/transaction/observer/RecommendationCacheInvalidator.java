package com.team33.financetracker.transaction.observer;

import com.team33.financetracker.transaction.event.TransactionEvent;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import static com.team33.financetracker.transaction.config.RedisConfig.S3_F12_CACHE;

@Component
public class RecommendationCacheInvalidator implements TransactionObserver {

    private static final String PATTERN_RECORDED = "PATTERN_RECORDED";

    private final CacheManager cacheManager;

    public RecommendationCacheInvalidator(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @Override
    public void onEvent(TransactionEvent event) {
        if (event == null || !PATTERN_RECORDED.equals(event.getEventType())) {
            return;
        }
        Cache cache = cacheManager.getCache(S3_F12_CACHE);
        if (cache != null) {
            cache.clear();
        }
    }
}
