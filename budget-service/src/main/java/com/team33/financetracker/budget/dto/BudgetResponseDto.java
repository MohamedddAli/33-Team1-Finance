package com.team33.financetracker.budget.dto;

import com.team33.financetracker.budget.model.BudgetStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public record BudgetResponseDto(
        Long id,
        Long userId,
        String category,
        BigDecimal budgetAmount,
        BigDecimal spentAmount,
        String period,
        LocalDate startDate,
        LocalDate endDate,
        BudgetStatus status,
        Map<String, Object> metadata,
        LocalDateTime createdAt
) {
}