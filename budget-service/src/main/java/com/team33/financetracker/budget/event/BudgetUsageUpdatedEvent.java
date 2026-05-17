package com.team33.financetracker.budget.event;

public record BudgetUsageUpdatedEvent(
        Long budgetId,
        Long userId,
        String category,
        Double spentAmount,
        String newStatus
) {
}
