package com.team33.financetracker.budget.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record BudgetUsageResponseDTO(
        @JsonProperty("budgetId") Long budgetId,
        @JsonProperty("timestamp") Instant timestamp,
        @JsonProperty("spentAmount") Double spentAmount,
        @JsonProperty("remainingAmount") Double remainingAmount,
        @JsonProperty("percentUsed") Double percentUsed,
        @JsonProperty("category") String category,
        @JsonProperty("notes") String notes
) {
}
