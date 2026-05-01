package com.team33.financetracker.transaction.dto;

import com.team33.financetracker.transaction.model.TransactionStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class TransactionDetailsDTO {
    private Long transactionId;
    private Long accountId;
    private Long userId;
    private TransactionStatus status;
    private Double amount;
    private Map<String, Object> metadata;
    private List<SplitDetailsDTO> splits;
    private long totalSplits;
    private long settledSplits;

    public TransactionDetailsDTO() {}

    public Long getTransactionId() { return transactionId; }
    public void setTransactionId(Long transactionId) { this.transactionId = transactionId; }

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }

    public List<SplitDetailsDTO> getSplits() { return splits; }
    public void setSplits(List<SplitDetailsDTO> splits) { this.splits = splits; }

    public long getTotalSplits() { return totalSplits; }
    public void setTotalSplits(long totalSplits) { this.totalSplits = totalSplits; }

    public long getSettledSplits() { return settledSplits; }
    public void setSettledSplits(long settledSplits) { this. settledSplits = settledSplits; }
}
