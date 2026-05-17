package com.team33.financetracker.account.client.dto;

public class AccountTransactionSummaryDTO {
    private Double totalDeposits;
    private Double totalWithdrawals;
    private Double netChange;
    private Long transactionCount;

    public AccountTransactionSummaryDTO() {}

    public Double getTotalDeposits() { return totalDeposits; }
    public void setTotalDeposits(Double totalDeposits) { this.totalDeposits = totalDeposits; }

    public Double getTotalWithdrawals() { return totalWithdrawals; }
    public void setTotalWithdrawals(Double totalWithdrawals) { this.totalWithdrawals = totalWithdrawals; }

    public Double getNetChange() { return netChange; }
    public void setNetChange(Double netChange) { this.netChange = netChange; }

    public Long getTransactionCount() { return transactionCount; }
    public void setTransactionCount(Long transactionCount) { this.transactionCount = transactionCount; }
}
