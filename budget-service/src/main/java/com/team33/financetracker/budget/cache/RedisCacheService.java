package com.team33.financetracker.budget.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisCacheService {

    public static final String BUDGET_DETAIL_PREFIX = "budget-service::budget::";
    public static final String S4_F8_PREFIX = "budget-service::S4-F8::";
    public static final String S4_F9_PREFIX = "budget-service::S4-F9::";
    public static final String S4_F10_PREFIX = "budget-service::S4-F10::";
    public static final String S4_F12_PREFIX = "budget-service::S4-F12::";

    private static final Logger LOGGER = LoggerFactory.getLogger(RedisCacheService.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper.findAndRegisterModules();
    }

    public <T> T get(String key, Class<T> type) {
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value == null) {
                return null;
            }
            return objectMapper.readValue(value, type);
        } catch (RuntimeException | JsonProcessingException exception) {
            LOGGER.warn("Redis get failed for key {}", key, exception);
            return null;
        }
    }

    public void put(String key, Object value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (RuntimeException | JsonProcessingException exception) {
            LOGGER.warn("Redis put failed for key {}", key, exception);
        }
    }

    public void evict(String key) {
        try {
            redisTemplate.delete(key);
        } catch (RuntimeException exception) {
            LOGGER.warn("Redis evict failed for key {}", key, exception);
        }
    }

    public void evictPattern(String pattern) {
        List<String> batch = new ArrayList<>();
        try (Cursor<String> cursor = redisTemplate.scan(ScanOptions.scanOptions()
                .match(pattern)
                .count(1_000)
                .build())) {
            while (cursor.hasNext()) {
                batch.add(cursor.next());
                if (batch.size() >= 500) {
                    deleteBatch(batch);
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) {
                deleteBatch(batch);
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Redis wildcard evict failed for pattern {}", pattern, exception);
        }
    }

    public void invalidateBudgetDetail(Long budgetId) {
        if (budgetId != null) {
            evict(BUDGET_DETAIL_PREFIX + budgetId);
        }
    }

    public void invalidateBudgetFeatureCaches() {
        evictPattern("budget-service::S4-F1::*");
        evictPattern("budget-service::S4-F3::*");
        evictPattern("budget-service::S4-F5::*");
        evictPattern("budget-service::S4-F6::*");
        invalidateS4F8();
        invalidateS4F9();
        invalidateS4F10();
        invalidateS4F12();
    }

    public void invalidateS4F10() {
        evictPattern(S4_F10_PREFIX + "*");
    }

    public void invalidateS4F12() {
        evictPattern(S4_F12_PREFIX + "*");
    }

    public void invalidateS4F12ForBudget(Long budgetId) {
        if (budgetId != null) {
            evictPattern(S4_F12_PREFIX + budgetId + "::*");
        }
    }

    public void invalidateS4F8() {
        evictPattern(S4_F8_PREFIX + "*");
    }

    public void invalidateS4F9() {
        evictPattern(S4_F9_PREFIX + "*");
    }

    public String cacheKey(String prefix, String canonicalParameters) {
        return prefix + sha256(canonicalParameters);
    }

    private void deleteBatch(Collection<String> keys) {
        try {
            redisTemplate.unlink(keys);
        } catch (RuntimeException exception) {
            redisTemplate.delete(keys);
        }
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
