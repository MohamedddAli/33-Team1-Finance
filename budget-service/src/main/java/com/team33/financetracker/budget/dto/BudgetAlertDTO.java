package com.team33.financetracker.budget.dto;

import java.math.BigDecimal;

public record BudgetAlertDTO(
        Long budgetId,
        String userName,
        String category,
        BigDecimal budgetAmount,
        BigDecimal spentAmount,
        BigDecimal percentUsed,
        BigDecimal remainingAmount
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
        private BigDecimal percentUsed = BigDecimal.ZERO;
        private BigDecimal remainingAmount = BigDecimal.ZERO;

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

        public Builder percentUsed(BigDecimal percentUsed) {
            this.percentUsed = percentUsed == null ? BigDecimal.ZERO : percentUsed;
            return this;
        }

        public Builder remainingAmount(BigDecimal remainingAmount) {
            this.remainingAmount = remainingAmount == null ? BigDecimal.ZERO : remainingAmount;
            return this;
        }

        public BudgetAlertDTO build() {
            return new BudgetAlertDTO(
                    budgetId,
                    userName,
                    category,
                    budgetAmount,
                    spentAmount,
                    percentUsed,
                    remainingAmount
            );
        }
    }
}
