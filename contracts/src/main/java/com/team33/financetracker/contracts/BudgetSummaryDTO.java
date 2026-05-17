package com.team33.financetracker.contracts;

public record BudgetSummaryDTO(Long userId, Double totalBudget, Double totalSpent, Double adherenceRate) {}
