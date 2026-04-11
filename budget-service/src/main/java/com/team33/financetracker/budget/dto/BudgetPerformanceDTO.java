package com.team33.financetracker.budget.dto;

import java.math.BigDecimal;

public record BudgetPerformanceDTO(
        Long userId,
        long totalBudgets,
        BigDecimal totalBudgeted,
        BigDecimal totalSpent,
        double averageUtilization,
        long exceededCount
) {
}