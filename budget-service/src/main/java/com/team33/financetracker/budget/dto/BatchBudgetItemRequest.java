package com.team33.financetracker.budget.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record BatchBudgetItemRequest(
        String category,
        BigDecimal budgetAmount,
        String period,
        LocalDate startDate,
        LocalDate endDate,
        Map<String, Object> metadata
) {
}
