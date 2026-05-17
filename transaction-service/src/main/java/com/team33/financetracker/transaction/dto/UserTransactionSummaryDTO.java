package com.team33.financetracker.transaction.dto;

public class UserTransactionSummaryDTO {

    private long totalTransactions;
    private long completedTransactions;
    private long voidedTransactions;
    private double totalIncome;
    private double totalExpenses;

    public UserTransactionSummaryDTO() {}

    public UserTransactionSummaryDTO(long totalTransactions, long completedTransactions,
                                     long voidedTransactions, double totalIncome, double totalExpenses) {
        this.totalTransactions = totalTransactions;
        this.completedTransactions = completedTransactions;
        this.voidedTransactions = voidedTransactions;
        this.totalIncome = totalIncome;
        this.totalExpenses = totalExpenses;
    }

    public long getTotalTransactions() { return totalTransactions; }
    public void setTotalTransactions(long totalTransactions) { this.totalTransactions = totalTransactions; }

    public long getCompletedTransactions() { return completedTransactions; }
    public void setCompletedTransactions(long completedTransactions) { this.completedTransactions = completedTransactions; }

    public long getVoidedTransactions() { return voidedTransactions; }
    public void setVoidedTransactions(long voidedTransactions) { this.voidedTransactions = voidedTransactions; }

    public double getTotalIncome() { return totalIncome; }
    public void setTotalIncome(double totalIncome) { this.totalIncome = totalIncome; }

    public double getTotalExpenses() { return totalExpenses; }
    public void setTotalExpenses(double totalExpenses) { this.totalExpenses = totalExpenses; }
}
