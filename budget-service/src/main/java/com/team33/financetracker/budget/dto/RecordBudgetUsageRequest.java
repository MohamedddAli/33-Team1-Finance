package com.team33.financetracker.budget.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RecordBudgetUsageRequest(
        @JsonProperty("spentAmount") Double spentAmount,
        @JsonProperty("notes") String notes
) {
}
