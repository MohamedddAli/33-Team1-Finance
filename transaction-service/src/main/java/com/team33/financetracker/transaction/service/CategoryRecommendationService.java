package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.CategoryRecommendationDTO;
import com.team33.financetracker.transaction.client.UserServiceClient;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryRecommendationService {

    private static final int DEFAULT_LIMIT = 5;

    private final RecommendationCacheService recommendationCacheService;
    private final UserServiceClient userServiceClient;

    public CategoryRecommendationService(RecommendationCacheService recommendationCacheService,
                                         UserServiceClient userServiceClient) {
        this.recommendationCacheService = recommendationCacheService;
        this.userServiceClient = userServiceClient;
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

        try {
            userServiceClient.getUser(userId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User service temporarily unavailable");
        }

        if (categoryType != null
                && !"INCOME_CATEGORY".equals(categoryType)
                && !"EXPENSE_CATEGORY".equals(categoryType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "categoryType must be INCOME_CATEGORY or EXPENSE_CATEGORY");
        }

        int effectiveLimit = (limit == null || limit <= 0) ? DEFAULT_LIMIT : limit;

        return recommendationCacheService.loadRecommendations(userId, effectiveLimit, categoryType);
    }
}
