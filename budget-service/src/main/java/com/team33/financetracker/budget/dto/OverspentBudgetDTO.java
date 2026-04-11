package com.team33.financetracker.budget.dto;

import java.math.BigDecimal;

public record OverspentBudgetDTO(
        Long budgetId,
        String userName,
        String category,
        BigDecimal budgetAmount,
        BigDecimal spentAmount,
        double overspendPercentage,
        boolean warningSent
) {
}