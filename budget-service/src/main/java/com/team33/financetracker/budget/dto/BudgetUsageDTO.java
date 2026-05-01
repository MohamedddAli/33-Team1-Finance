package com.team33.financetracker.budget.dto;

public class BudgetUsageDTO {

    private String timestamp;
    private Double spentAmount;
    private Double remainingAmount;
    private Double percentUsed;
    private String category;
    private String notes;

    public BudgetUsageDTO() {
    }

    private BudgetUsageDTO(Builder builder) {
        this.timestamp = builder.timestamp;
        this.spentAmount = builder.spentAmount;
        this.remainingAmount = builder.remainingAmount;
        this.percentUsed = builder.percentUsed;
        this.category = builder.category;
        this.notes = builder.notes;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public Double getSpentAmount() {
        return spentAmount;
    }

    public void setSpentAmount(Double spentAmount) {
        this.spentAmount = spentAmount;
    }

    public Double getRemainingAmount() {
        return remainingAmount;
    }

    public void setRemainingAmount(Double remainingAmount) {
        this.remainingAmount = remainingAmount;
    }

    public Double getPercentUsed() {
        return percentUsed;
    }

    public void setPercentUsed(Double percentUsed) {
        this.percentUsed = percentUsed;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public static class Builder {

        private String timestamp;
        private Double spentAmount;
        private Double remainingAmount;
        private Double percentUsed;
        private String category;
        private String notes;

        public Builder timestamp(String timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder spentAmount(Double spentAmount) {
            this.spentAmount = spentAmount;
            return this;
        }

        public Builder remainingAmount(Double remainingAmount) {
            this.remainingAmount = remainingAmount;
            return this;
        }

        public Builder percentUsed(Double percentUsed) {
            this.percentUsed = percentUsed;
            return this;
        }

        public Builder category(String category) {
            this.category = category;
            return this;
        }

        public Builder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public BudgetUsageDTO build() {
            return new BudgetUsageDTO(this);
        }
    }
}
