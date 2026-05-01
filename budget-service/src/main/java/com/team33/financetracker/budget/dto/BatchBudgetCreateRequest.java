package com.team33.financetracker.budget.dto;

import java.util.List;

public record BatchBudgetCreateRequest(
        Long userId,
        List<BatchBudgetItemRequest> budgets
) {
}
