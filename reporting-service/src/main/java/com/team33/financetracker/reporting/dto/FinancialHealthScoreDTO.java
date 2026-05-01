package com.team33.financetracker.reporting.dto;

import java.util.List;

public class FinancialHealthScoreDTO {

    private Long userId;
    private double compositeScore;
    private double savingsRate;
    private double budgetAdherenceRate;
    private double goalProgressRate;
    private double accountLiquidityRate;
    private List<String> recommendations;

    // Private constructor — only Builder can instantiate
    private FinancialHealthScoreDTO() {}

    public Long getUserId() { return userId; }
    public double getCompositeScore() { return compositeScore; }
    public double getSavingsRate() { return savingsRate; }
    public double getBudgetAdherenceRate() { return budgetAdherenceRate; }
    public double getGoalProgressRate() { return goalProgressRate; }
    public double getAccountLiquidityRate() { return accountLiquidityRate; }
    public List<String> getRecommendations() { return recommendations; }

    // ── Builder ──────────────────────────────────────────────────────────────

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {

        private Long userId;
        private double compositeScore;
        private double savingsRate;
        private double budgetAdherenceRate;
        private double goalProgressRate;
        private double accountLiquidityRate;
        private List<String> recommendations;

        private Builder() {}

        public Builder userId(Long userId) {
            this.userId = userId;
            return this;
        }

        public Builder compositeScore(double compositeScore) {
            this.compositeScore = compositeScore;
            return this;
        }

        public Builder savingsRate(double savingsRate) {
            this.savingsRate = savingsRate;
            return this;
        }

        public Builder budgetAdherenceRate(double budgetAdherenceRate) {
            this.budgetAdherenceRate = budgetAdherenceRate;
            return this;
        }

        public Builder goalProgressRate(double goalProgressRate) {
            this.goalProgressRate = goalProgressRate;
            return this;
        }

        public Builder accountLiquidityRate(double accountLiquidityRate) {
            this.accountLiquidityRate = accountLiquidityRate;
            return this;
        }

        public Builder recommendations(List<String> recommendations) {
            this.recommendations = recommendations;
            return this;
        }

        public FinancialHealthScoreDTO build() {
            FinancialHealthScoreDTO dto = new FinancialHealthScoreDTO();
            dto.userId = this.userId;
            dto.compositeScore = this.compositeScore;
            dto.savingsRate = this.savingsRate;
            dto.budgetAdherenceRate = this.budgetAdherenceRate;
            dto.goalProgressRate = this.goalProgressRate;
            dto.accountLiquidityRate = this.accountLiquidityRate;
            dto.recommendations = this.recommendations;
            return dto;
        }
    }
}