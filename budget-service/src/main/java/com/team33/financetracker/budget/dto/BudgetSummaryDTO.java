package com.team33.financetracker.budget.dto;

public record BudgetSummaryDTO(
        Double totalBudgeted,
        Double totalSpent,
        Double weightedAdherenceRate
) {
    public BudgetSummaryDTO {
        totalBudgeted = totalBudgeted == null ? 0.0 : totalBudgeted;
        totalSpent = totalSpent == null ? 0.0 : totalSpent;
        weightedAdherenceRate = weightedAdherenceRate == null ? 0.0 : weightedAdherenceRate;
    }
}
