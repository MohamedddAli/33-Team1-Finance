package com.team33.financetracker.transaction.dto;

public class AccountTransactionSummaryDTO {

    private double totalDeposits;
    private double totalWithdrawals;
    private double netChange;
    private long transactionCount;

    public AccountTransactionSummaryDTO() {}

    public AccountTransactionSummaryDTO(double totalDeposits, double totalWithdrawals,
                                        double netChange, long transactionCount) {
        this.totalDeposits = totalDeposits;
        this.totalWithdrawals = totalWithdrawals;
        this.netChange = netChange;
        this.transactionCount = transactionCount;
    }

    public double getTotalDeposits() { return totalDeposits; }
    public void setTotalDeposits(double totalDeposits) { this.totalDeposits = totalDeposits; }

    public double getTotalWithdrawals() { return totalWithdrawals; }
    public void setTotalWithdrawals(double totalWithdrawals) { this.totalWithdrawals = totalWithdrawals; }

    public double getNetChange() { return netChange; }
    public void setNetChange(double netChange) { this.netChange = netChange; }

    public long getTransactionCount() { return transactionCount; }
    public void setTransactionCount(long transactionCount) { this.transactionCount = transactionCount; }
}
