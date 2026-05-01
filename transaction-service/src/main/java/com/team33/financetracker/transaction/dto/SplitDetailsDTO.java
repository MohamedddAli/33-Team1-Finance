package com.team33.financetracker.transaction.dto;

import com.team33.financetracker.transaction.model.SplitStatus;
import java.util.Map;

public class SplitDetailsDTO {
    private Long id;
    private Integer splitOrder;
    private String recipientName;
    private Double amount;
    private String description;
    private SplitStatus status;
    private Map<String, Object> metadata;

    public SplitDetailsDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getSplitOrder() { return splitOrder; }
    public void setSplitOrder(Integer splitOrder) { this.splitOrder = splitOrder; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public SplitStatus getStatus() { return status; }
    public void setStatus(SplitStatus status) { this.status = status; }

    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
}
