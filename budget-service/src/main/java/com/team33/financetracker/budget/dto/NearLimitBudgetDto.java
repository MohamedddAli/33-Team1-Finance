package com.team33.financetracker.budget.dto;

import java.math.BigDecimal;

public record NearLimitBudgetDto(
        Long budgetId,
        String userName,
        String category,
        BigDecimal budgetAmount,
        BigDecimal spentAmount,
        BigDecimal percentUsed,
        BigDecimal remainingAmount
) {
}
