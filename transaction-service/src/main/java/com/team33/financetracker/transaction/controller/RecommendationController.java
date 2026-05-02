package com.team33.financetracker.transaction.controller;

import com.team33.financetracker.transaction.dto.CategoryRecommendationDTO;
import com.team33.financetracker.transaction.service.CategoryRecommendationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class RecommendationController {

    private final CategoryRecommendationService recommendationService;

    public RecommendationController(CategoryRecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping("/recommendations")
    public ResponseEntity<List<CategoryRecommendationDTO>> getRecommendations(
            Authentication authentication,
            @RequestParam Long userId,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String categoryType) {
        List<CategoryRecommendationDTO> recommendations =
                recommendationService.getRecommendations(authentication, userId, limit, categoryType);
        return ResponseEntity.ok(recommendations);
    }
}
