package com.team33.financetracker.transaction.dto;

public class NetIncomeDTO {

    private double netSavings;
    private long transactionCount;

    public NetIncomeDTO() {}

    public NetIncomeDTO(double netSavings, long transactionCount) {
        this.netSavings = netSavings;
        this.transactionCount = transactionCount;
    }

    public double getNetSavings() { return netSavings; }
    public void setNetSavings(double netSavings) { this.netSavings = netSavings; }

    public long getTransactionCount() { return transactionCount; }
    public void setTransactionCount(long transactionCount) { this.transactionCount = transactionCount; }
}
