package com.team33.financetracker.transaction.dto;

import java.io.Serializable;
import java.util.Map;

public class TransactionAnalyticsDashboardDTO implements Serializable {

    private long totalTransactions;
    private Double totalIncome;
    private Double totalExpenses;
    private Double netFlow;
    private Double completionRate;
    private Map<String, Long> transactionsByCategory;
    private Map<String, Long> transactionsByStatus;

    TransactionAnalyticsDashboardDTO() {}

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private long totalTransactions;
        private Double totalIncome;
        private Double totalExpenses;
        private Double netFlow;
        private Double completionRate;
        private Map<String, Long> transactionsByCategory;
        private Map<String, Long> transactionsByStatus;

        public Builder totalTransactions(long v) { this.totalTransactions = v; return this; }
        public Builder totalIncome(Double v) { this.totalIncome = v; return this; }
        public Builder totalExpenses(Double v) { this.totalExpenses = v; return this; }
        public Builder netFlow(Double v) { this.netFlow = v; return this; }
        public Builder completionRate(Double v) { this.completionRate = v; return this; }
        public Builder transactionsByCategory(Map<String, Long> v) { this.transactionsByCategory = v; return this; }
        public Builder transactionsByStatus(Map<String, Long> v) { this.transactionsByStatus = v; return this; }

        public TransactionAnalyticsDashboardDTO build() {
            TransactionAnalyticsDashboardDTO dto = new TransactionAnalyticsDashboardDTO();
            dto.totalTransactions = this.totalTransactions;
            dto.totalIncome = this.totalIncome;
            dto.totalExpenses = this.totalExpenses;
            dto.netFlow = this.netFlow;
            dto.completionRate = this.completionRate;
            dto.transactionsByCategory = this.transactionsByCategory;
            dto.transactionsByStatus = this.transactionsByStatus;
            return dto;
        }
    }

    public long getTotalTransactions() { return totalTransactions; }
    public void setTotalTransactions(long totalTransactions) { this.totalTransactions = totalTransactions; }

    public Double getTotalIncome() { return totalIncome; }
    public void setTotalIncome(Double totalIncome) { this.totalIncome = totalIncome; }

    public Double getTotalExpenses() { return totalExpenses; }
    public void setTotalExpenses(Double totalExpenses) { this.totalExpenses = totalExpenses; }

    public Double getNetFlow() { return netFlow; }
    public void setNetFlow(Double netFlow) { this.netFlow = netFlow; }

    public Double getCompletionRate() { return completionRate; }
    public void setCompletionRate(Double completionRate) { this.completionRate = completionRate; }

    public Map<String, Long> getTransactionsByCategory() { return transactionsByCategory; }
    public void setTransactionsByCategory(Map<String, Long> transactionsByCategory) { this.transactionsByCategory = transactionsByCategory; }

    public Map<String, Long> getTransactionsByStatus() { return transactionsByStatus; }
    public void setTransactionsByStatus(Map<String, Long> transactionsByStatus) { this.transactionsByStatus = transactionsByStatus; }
}
