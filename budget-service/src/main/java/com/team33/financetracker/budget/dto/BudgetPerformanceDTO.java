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
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Long userId;
        private long totalBudgets;
        private BigDecimal totalBudgeted = BigDecimal.ZERO;
        private BigDecimal totalSpent = BigDecimal.ZERO;
        private double averageUtilization;
        private long exceededCount;

        private Builder() {
        }

        public Builder userId(Long userId) {
            this.userId = userId;
            return this;
        }

        public Builder totalBudgets(long totalBudgets) {
            this.totalBudgets = totalBudgets;
            return this;
        }

        public Builder totalBudgeted(BigDecimal totalBudgeted) {
            this.totalBudgeted = totalBudgeted == null ? BigDecimal.ZERO : totalBudgeted;
            return this;
        }

        public Builder totalSpent(BigDecimal totalSpent) {
            this.totalSpent = totalSpent == null ? BigDecimal.ZERO : totalSpent;
            return this;
        }

        public Builder averageUtilization(double averageUtilization) {
            this.averageUtilization = averageUtilization;
            return this;
        }

        public Builder exceededCount(long exceededCount) {
            this.exceededCount = exceededCount;
            return this;
        }

        public BudgetPerformanceDTO build() {
            return new BudgetPerformanceDTO(
                    userId,
                    totalBudgets,
                    totalBudgeted,
                    totalSpent,
                    averageUtilization,
                    exceededCount
            );
        }
    }
}
