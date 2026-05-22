package com.team33.financetracker.transaction.dto;

import java.math.BigDecimal;

public class TransactionAnalyticsDTO {

    private long totalTransactions;
    private long completedTransactions;
    private long voidedTransactions;
    private BigDecimal totalIncome;
    private BigDecimal totalExpenses;
    private double savingsRate;

    public TransactionAnalyticsDTO() {}

    public TransactionAnalyticsDTO(long totalTransactions,
                                   long completedTransactions,
                                   long voidedTransactions,
                                   BigDecimal totalIncome,
                                   BigDecimal totalExpenses,
                                   double savingsRate) {
        this.totalTransactions = totalTransactions;
        this.completedTransactions = completedTransactions;
        this.voidedTransactions = voidedTransactions;
        this.totalIncome = totalIncome;
        this.totalExpenses = totalExpenses;
        this.savingsRate = savingsRate;
    }

    public long getTotalTransactions() { return totalTransactions; }
    public void setTotalTransactions(long totalTransactions) { this.totalTransactions = totalTransactions; }

    public long getCompletedTransactions() { return completedTransactions; }
    public void setCompletedTransactions(long completedTransactions) { this.completedTransactions = completedTransactions; }

    public long getVoidedTransactions() { return voidedTransactions; }
    public void setVoidedTransactions(long voidedTransactions) { this.voidedTransactions = voidedTransactions; }

    public BigDecimal getTotalIncome() { return totalIncome; }
    public void setTotalIncome(BigDecimal totalIncome) { this.totalIncome = totalIncome; }

    public BigDecimal getTotalExpenses() { return totalExpenses; }
    public void setTotalExpenses(BigDecimal totalExpenses) { this.totalExpenses = totalExpenses; }

    public double getSavingsRate() { return savingsRate; }
    public void setSavingsRate(double savingsRate) { this.savingsRate = savingsRate; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private long totalTransactions;
        private long completedTransactions;
        private long voidedTransactions;
        private BigDecimal totalIncome;
        private BigDecimal totalExpenses;
        private double savingsRate;

        public Builder totalTransactions(long totalTransactions) { this.totalTransactions = totalTransactions; return this; }
        public Builder completedTransactions(long completedTransactions) { this.completedTransactions = completedTransactions; return this; }
        public Builder voidedTransactions(long voidedTransactions) { this.voidedTransactions = voidedTransactions; return this; }
        public Builder totalIncome(BigDecimal totalIncome) { this.totalIncome = totalIncome; return this; }
        public Builder totalExpenses(BigDecimal totalExpenses) { this.totalExpenses = totalExpenses; return this; }
        public Builder savingsRate(double savingsRate) { this.savingsRate = savingsRate; return this; }

        public TransactionAnalyticsDTO build() {
            return new TransactionAnalyticsDTO(totalTransactions, completedTransactions, voidedTransactions, totalIncome, totalExpenses, savingsRate);
        }
    }
}
