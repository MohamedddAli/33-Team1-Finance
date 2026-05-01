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
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Long budgetId;
        private String userName;
        private String category;
        private BigDecimal budgetAmount = BigDecimal.ZERO;
        private BigDecimal spentAmount = BigDecimal.ZERO;
        private double overspendPercentage;
        private boolean warningSent;

        private Builder() {
        }

        public Builder budgetId(Long budgetId) {
            this.budgetId = budgetId;
            return this;
        }

        public Builder userName(String userName) {
            this.userName = userName;
            return this;
        }

        public Builder category(String category) {
            this.category = category;
            return this;
        }

        public Builder budgetAmount(BigDecimal budgetAmount) {
            this.budgetAmount = budgetAmount == null ? BigDecimal.ZERO : budgetAmount;
            return this;
        }

        public Builder spentAmount(BigDecimal spentAmount) {
            this.spentAmount = spentAmount == null ? BigDecimal.ZERO : spentAmount;
            return this;
        }

        public Builder overspendPercentage(double overspendPercentage) {
            this.overspendPercentage = overspendPercentage;
            return this;
        }

        public Builder warningSent(boolean warningSent) {
            this.warningSent = warningSent;
            return this;
        }

        public OverspentBudgetDTO build() {
            return new OverspentBudgetDTO(
                    budgetId,
                    userName,
                    category,
                    budgetAmount,
                    spentAmount,
                    overspendPercentage,
                    warningSent
            );
        }
    }
}
