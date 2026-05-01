package com.team33.financetracker.budget.dto;

import java.util.LinkedHashMap;
import java.util.Map;

public record BudgetAnalyticsDTO(
        Long totalBudgets,
        Double totalBudgeted,
        Double totalSpent,
        Double averageUtilization,
        Long exceededCount,
        Map<String, Long> budgetsByStatus,
        Map<String, Long> budgetsByPeriod,
        Long overspentBudgets
) {
    public BudgetAnalyticsDTO {
        totalBudgets = totalBudgets == null ? 0L : totalBudgets;
        totalBudgeted = totalBudgeted == null ? 0.0 : totalBudgeted;
        totalSpent = totalSpent == null ? 0.0 : totalSpent;
        averageUtilization = averageUtilization == null ? 0.0 : averageUtilization;
        exceededCount = exceededCount == null ? 0L : exceededCount;
        budgetsByStatus = budgetsByStatus == null ? Map.of() : new LinkedHashMap<>(budgetsByStatus);
        budgetsByPeriod = budgetsByPeriod == null ? Map.of() : new LinkedHashMap<>(budgetsByPeriod);
        overspentBudgets = overspentBudgets == null ? 0L : overspentBudgets;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Long totalBudgets = 0L;
        private Double totalBudgeted = 0.0;
        private Double totalSpent = 0.0;
        private Double averageUtilization = 0.0;
        private Long exceededCount = 0L;
        private Map<String, Long> budgetsByStatus = new LinkedHashMap<>();
        private Map<String, Long> budgetsByPeriod = new LinkedHashMap<>();
        private Long overspentBudgets = 0L;

        private Builder() {
        }

        public Builder totalBudgets(Long totalBudgets) {
            this.totalBudgets = totalBudgets;
            return this;
        }

        public Builder totalBudgeted(Double totalBudgeted) {
            this.totalBudgeted = totalBudgeted;
            return this;
        }

        public Builder totalSpent(Double totalSpent) {
            this.totalSpent = totalSpent;
            return this;
        }

        public Builder averageUtilization(Double averageUtilization) {
            this.averageUtilization = averageUtilization;
            return this;
        }

        public Builder exceededCount(Long exceededCount) {
            this.exceededCount = exceededCount;
            return this;
        }

        public Builder budgetsByStatus(Map<String, Long> budgetsByStatus) {
            this.budgetsByStatus = budgetsByStatus == null ? new LinkedHashMap<>() : new LinkedHashMap<>(budgetsByStatus);
            return this;
        }

        public Builder budgetsByPeriod(Map<String, Long> budgetsByPeriod) {
            this.budgetsByPeriod = budgetsByPeriod == null ? new LinkedHashMap<>() : new LinkedHashMap<>(budgetsByPeriod);
            return this;
        }

        public Builder overspentBudgets(Long overspentBudgets) {
            this.overspentBudgets = overspentBudgets;
            return this;
        }

        public BudgetAnalyticsDTO build() {
            return new BudgetAnalyticsDTO(
                    totalBudgets,
                    totalBudgeted,
                    totalSpent,
                    averageUtilization,
                    exceededCount,
                    budgetsByStatus,
                    budgetsByPeriod,
                    overspentBudgets
            );
        }
    }
}
