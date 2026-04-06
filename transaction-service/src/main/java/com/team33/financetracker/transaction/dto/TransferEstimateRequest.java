package com.team33.financetracker.transaction.dto;

import java.math.BigDecimal;

public class TransferEstimateRequest {

    private Long accountId;
    private Long toAccountId;
    private BigDecimal amount;

    public TransferEstimateRequest() {}

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }

    public Long getToAccountId() { return toAccountId; }
    public void setToAccountId(Long toAccountId) { this.toAccountId = toAccountId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
