package com.team33.financetracker.transaction.dto;

public class TransferEstimateRequest {

    private Long accountId;
    private Long toAccountId;
    private Double amount;

    public TransferEstimateRequest() {}

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }

    public Long getToAccountId() { return toAccountId; }
    public void setToAccountId(Long toAccountId) { this.toAccountId = toAccountId; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
}
