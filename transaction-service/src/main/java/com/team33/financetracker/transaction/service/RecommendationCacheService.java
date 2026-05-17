package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.CategoryRecommendationDTO;
import com.team33.financetracker.transaction.repository.SpendingPatternRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.team33.financetracker.transaction.config.RedisConfig.S3_F12_CACHE;

@Service
public class RecommendationCacheService {

    private final SpendingPatternRepository spendingPatternRepository;

    public RecommendationCacheService(SpendingPatternRepository spendingPatternRepository) {
        this.spendingPatternRepository = spendingPatternRepository;
    }

    @Cacheable(
            cacheNames = S3_F12_CACHE,
            key = "#userId + '::limit=' + #limit + '::categoryType=' + (#categoryType == null ? 'all' : #categoryType)"
    )
    public List<CategoryRecommendationDTO> loadRecommendations(Long userId, int limit, String categoryType) {
        return spendingPatternRepository.findRecommendations(userId, limit, categoryType);
    }
}
