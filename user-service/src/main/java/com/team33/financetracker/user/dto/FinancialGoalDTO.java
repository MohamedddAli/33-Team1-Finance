package com.team33.financetracker.user.dto;

import java.time.LocalDate;
import java.util.Map;

public class FinancialGoalDTO {
    private String label;
    private Double targetAmount;
    private Double currentAmount;
    private LocalDate deadline;
    private Boolean isPrimary;
    private Map<String, Object> metadata;

    public FinancialGoalDTO() {
    }

    public FinancialGoalDTO(String label, Double targetAmount, Double currentAmount, LocalDate deadline, Boolean isPrimary, Map<String, Object> metadata) {
        this.label = label;
        this.targetAmount = targetAmount;
        this.currentAmount = currentAmount;
        this.deadline = deadline;
        this.isPrimary = isPrimary;
        this.metadata = metadata;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Double getTargetAmount() {
        return targetAmount;
    }

    public void setTargetAmount(Double targetAmount) {
        this.targetAmount = targetAmount;
    }

    public Double getCurrentAmount() {
        return currentAmount;
    }

    public void setCurrentAmount(Double currentAmount) {
        this.currentAmount = currentAmount;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public void setIsPrimary(Boolean isPrimary) {
        this.isPrimary = isPrimary;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }
}
