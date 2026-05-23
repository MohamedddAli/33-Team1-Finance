package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.CategoryRecommendationDTO;
import com.team33.financetracker.transaction.repository.SpendingPatternRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

import static com.team33.financetracker.transaction.config.RedisConfig.S3_F12_CACHE;

@Service
public class RecommendationCacheService {

    private final SpendingPatternRepository spendingPatternRepository;
    private final StringRedisTemplate redisTemplate;

    public RecommendationCacheService(SpendingPatternRepository spendingPatternRepository,
                                      StringRedisTemplate redisTemplate) {
        this.spendingPatternRepository = spendingPatternRepository;
        this.redisTemplate = redisTemplate;
    }

    public List<CategoryRecommendationDTO> loadRecommendations(Long userId, int limit, String categoryType) {
        List<CategoryRecommendationDTO> recommendations = spendingPatternRepository.findRecommendations(userId, limit, categoryType);
        try {
            String key = S3_F12_CACHE + "::" + userId + "::limit=" + limit + "::categoryType=" + (categoryType == null ? "all" : categoryType);
            redisTemplate.opsForValue().set(key, "populated", Duration.ofMinutes(5));
        } catch (Exception ignored) {
        }
        return recommendations;
    }

    public boolean hasUserPatternData(Long userId) {
        return spendingPatternRepository.hasUserPatternData(userId);
    }
}
