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

    TransactionDetailsDTO() {}

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long transactionId;
        private Long accountId;
        private Long userId;
        private TransactionStatus status;
        private Double amount;
        private Map<String, Object> metadata;
        private List<SplitDetailsDTO> splits;
        private long totalSplits;
        private long settledSplits;

        public Builder transactionId(Long v)              { this.transactionId = v; return this; }
        public Builder accountId(Long v)                  { this.accountId = v; return this; }
        public Builder userId(Long v)                     { this.userId = v; return this; }
        public Builder status(TransactionStatus v)        { this.status = v; return this; }
        public Builder amount(Double v)                   { this.amount = v; return this; }
        public Builder metadata(Map<String, Object> v)    { this.metadata = v; return this; }
        public Builder splits(List<SplitDetailsDTO> v)    { this.splits = v; return this; }
        public Builder totalSplits(long v)                { this.totalSplits = v; return this; }
        public Builder settledSplits(long v)              { this.settledSplits = v; return this; }

        public TransactionDetailsDTO build() {
            TransactionDetailsDTO dto = new TransactionDetailsDTO();
            dto.transactionId  = this.transactionId;
            dto.accountId      = this.accountId;
            dto.userId         = this.userId;
            dto.status         = this.status;
            dto.amount         = this.amount;
            dto.metadata       = this.metadata;
            dto.splits         = this.splits;
            dto.totalSplits    = this.totalSplits;
            dto.settledSplits  = this.settledSplits;
            return dto;
        }
    }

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
    public void setSettledSplits(long settledSplits) { this.settledSplits = settledSplits; }
}
