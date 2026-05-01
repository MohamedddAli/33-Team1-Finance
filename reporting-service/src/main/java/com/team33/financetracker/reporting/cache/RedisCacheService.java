package com.team33.financetracker.reporting.cache;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

@Service
public class RedisCacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisCacheService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public Object getValue(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            System.out.println("Redis get failed: " + e.getMessage());
            return null;
        }
    }

    public void setValue(String key, Object value, long ttlMinutes) {
        try {
            redisTemplate.opsForValue().set(key, value, Duration.ofMinutes(ttlMinutes));
        } catch (Exception e) {
            System.out.println("Redis set failed: " + e.getMessage());
        }
    }

    public void deleteKey(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            System.out.println("Redis delete failed: " + e.getMessage());
        }
    }

    public void deleteByPattern(String pattern) {
        try {
            Set<String> keys = redisTemplate.keys(pattern);

            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            System.out.println("Redis pattern delete failed: " + e.getMessage());
        }
    }

    public void clearReportingCaches() {
        deleteByPattern("reporting-service::*");
    }

    public void clearFinancialHealthCache(Long userId) {
        deleteByPattern("reporting-service::S5-F10::" + userId + "*");
    }

    public void clearAuditCache() {
        deleteByPattern("reporting-service::S5-F11::*");
    }
}