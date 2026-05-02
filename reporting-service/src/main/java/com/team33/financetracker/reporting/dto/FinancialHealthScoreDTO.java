package com.team33.financetracker.reporting.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;

import java.util.List;

@JsonDeserialize(builder = FinancialHealthScoreDTO.Builder.class)
public class FinancialHealthScoreDTO {
    private final Long userId;
    private final Double compositeScore;
    private final Double savingsRate;
    private final Double budgetAdherenceRate;
    private final Double goalProgressRate;
    private final Double accountLiquidityRate;
    private final List<String> recommendations;

    private FinancialHealthScoreDTO(Builder builder) {
        this.userId = builder.userId;
        this.compositeScore = builder.compositeScore;
        this.savingsRate = builder.savingsRate;
        this.budgetAdherenceRate = builder.budgetAdherenceRate;
        this.goalProgressRate = builder.goalProgressRate;
        this.accountLiquidityRate = builder.accountLiquidityRate;
        this.recommendations = builder.recommendations;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Long getUserId() {
        return userId;
    }

    public Double getCompositeScore() {
        return compositeScore;
    }

    public Double getSavingsRate() {
        return savingsRate;
    }

    public Double getBudgetAdherenceRate() {
        return budgetAdherenceRate;
    }

    public Double getGoalProgressRate() {
        return goalProgressRate;
    }

    public Double getAccountLiquidityRate() {
        return accountLiquidityRate;
    }

    public List<String> getRecommendations() {
        return recommendations;
    }

    @JsonPOJOBuilder(withPrefix = "")
    public static class Builder {
        private Long userId;
        private Double compositeScore;
        private Double savingsRate;
        private Double budgetAdherenceRate;
        private Double goalProgressRate;
        private Double accountLiquidityRate;
        private List<String> recommendations;

        public Builder userId(Long userId) {
            this.userId = userId;
            return this;
        }

        public Builder compositeScore(Double compositeScore) {
            this.compositeScore = compositeScore;
            return this;
        }

        public Builder savingsRate(Double savingsRate) {
            this.savingsRate = savingsRate;
            return this;
        }

        public Builder budgetAdherenceRate(Double budgetAdherenceRate) {
            this.budgetAdherenceRate = budgetAdherenceRate;
            return this;
        }

        public Builder goalProgressRate(Double goalProgressRate) {
            this.goalProgressRate = goalProgressRate;
            return this;
        }

        public Builder accountLiquidityRate(Double accountLiquidityRate) {
            this.accountLiquidityRate = accountLiquidityRate;
            return this;
        }

        public Builder recommendations(List<String> recommendations) {
            this.recommendations = recommendations;
            return this;
        }

        public FinancialHealthScoreDTO build() {
            return new FinancialHealthScoreDTO(this);
        }
    }
}
