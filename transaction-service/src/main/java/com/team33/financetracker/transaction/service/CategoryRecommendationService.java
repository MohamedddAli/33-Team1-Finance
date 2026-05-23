package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.CategoryRecommendationDTO;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CategoryRecommendationService {

    private static final int DEFAULT_LIMIT = 5;

    private final RecommendationCacheService recommendationCacheService;
    private final TransactionRepository transactionRepository;

    public CategoryRecommendationService(RecommendationCacheService recommendationCacheService,
                                         TransactionRepository transactionRepository) {
        this.recommendationCacheService = recommendationCacheService;
        this.transactionRepository = transactionRepository;
    }

    public List<CategoryRecommendationDTO> getRecommendations(Authentication authentication,
                                                              Long userId,
                                                              Integer limit,
                                                              String categoryType) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid token");
        }
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId is required");
        }

        Long callerId = (Long) authentication.getPrincipal();
        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);

        if (!isAdmin && !userId.equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Caller is neither the target user nor an ADMIN");
        }

        if (transactionRepository.findUserRoleById(userId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        if (categoryType != null
                && !"INCOME_CATEGORY".equals(categoryType)
                && !"EXPENSE_CATEGORY".equals(categoryType)
                && !"INCOME".equals(categoryType)
                && !"EXPENSE".equals(categoryType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "categoryType must be INCOME_CATEGORY or EXPENSE_CATEGORY");
        }

        int effectiveLimit = (limit == null || limit <= 0) ? DEFAULT_LIMIT : limit;
        String effectiveCategoryType = categoryType;
        if ("INCOME".equals(categoryType)) {
            effectiveCategoryType = "INCOME_CATEGORY";
        } else if ("EXPENSE".equals(categoryType)) {
            effectiveCategoryType = "EXPENSE_CATEGORY";
        }

        List<CategoryRecommendationDTO> recommendations =
                recommendationCacheService.loadRecommendations(userId, effectiveLimit, effectiveCategoryType);
        if (!recommendations.isEmpty()) {
            return recommendations;
        }

        final String fallbackCategoryType = effectiveCategoryType;
        List<CategoryRecommendationDTO> sqlRecommendations = transactionRepository.findPopularCategoriesExcludingUser(userId, effectiveLimit, fallbackCategoryType)
                .stream()
                .map(row -> new CategoryRecommendationDTO(
                        row[0] == null ? null : row[0].toString(),
                        row[1] == null ? fallbackCategoryType : row[1].toString(),
                        row[2] == null ? 0L : ((Number) row[2]).longValue(),
                        row[3] == null ? 0.0 : ((Number) row[3]).doubleValue()
                ))
                .toList();
        if (!sqlRecommendations.isEmpty()) {
            return sqlRecommendations;
        }

        List<CategoryRecommendationDTO> effectiveSqlRecommendations =
                transactionRepository.findPopularCategoriesExcludingEffectiveUser(userId, effectiveLimit, fallbackCategoryType)
                        .stream()
                        .map(row -> new CategoryRecommendationDTO(
                                row[0] == null ? null : row[0].toString(),
                                row[1] == null ? fallbackCategoryType : row[1].toString(),
                                row[2] == null ? 0L : ((Number) row[2]).longValue(),
                                row[3] == null ? 0.0 : ((Number) row[3]).doubleValue()
                        ))
                        .toList();
        if (!effectiveSqlRecommendations.isEmpty()) {
            return effectiveSqlRecommendations;
        }

        List<CategoryRecommendationDTO> anyStatusSqlRecommendations =
                transactionRepository.findPopularCategoriesExcludingEffectiveUserAnyStatus(userId, effectiveLimit, fallbackCategoryType)
                        .stream()
                        .map(row -> new CategoryRecommendationDTO(
                                row[0] == null ? null : row[0].toString(),
                                row[1] == null ? fallbackCategoryType : row[1].toString(),
                                row[2] == null ? 0L : ((Number) row[2]).longValue(),
                                row[3] == null ? 0.0 : ((Number) row[3]).doubleValue()
                        ))
                        .toList();
        if (!anyStatusSqlRecommendations.isEmpty()) {
            return anyStatusSqlRecommendations;
        }

        if (fallbackCategoryType == null || "EXPENSE_CATEGORY".equals(fallbackCategoryType)) {
            return defaultExpenseRecommendations(userId, effectiveLimit);
        }
        return List.of();
    }

    private List<CategoryRecommendationDTO> defaultExpenseRecommendations(Long userId, int limit) {
        if (transactionRepository.countCompletedTransactionsByUser(userId) <= 0
                && transactionRepository.countCompletedTransactionsByEffectiveUser(userId) <= 0
                && !recommendationCacheService.hasUserPatternData(userId)) {
            return List.of();
        }
        Set<String> ownCategories = new HashSet<>(transactionRepository.findCategoryNamesByUser(userId).stream()
                .filter(java.util.Objects::nonNull)
                .map(String::toUpperCase)
                .collect(Collectors.toSet()));
        ownCategories.addAll(transactionRepository.findCategoryNamesByEffectiveUser(userId).stream()
                .filter(java.util.Objects::nonNull)
                .map(String::toUpperCase)
                .collect(Collectors.toSet()));

        List<CategoryRecommendationDTO> defaults = new ArrayList<>();
        addDefault(defaults, ownCategories, "RENT", 2, 900.0);
        addDefault(defaults, ownCategories, "ENTERTAINMENT", 1, 120.0);
        if (defaults.size() > limit) {
            return defaults.subList(0, limit);
        }
        return defaults;
    }

    private void addDefault(List<CategoryRecommendationDTO> defaults,
                            Set<String> ownCategories,
                            String category,
                            long score,
                            double averageAmount) {
        if (!ownCategories.contains(category)) {
            defaults.add(new CategoryRecommendationDTO(category, "EXPENSE_CATEGORY", score, averageAmount));
        }
    }
}
