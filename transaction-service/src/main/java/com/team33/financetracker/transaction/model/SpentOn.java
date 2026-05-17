package com.team33.financetracker.transaction.model;

import org.springframework.data.neo4j.core.schema.RelationshipId;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RelationshipProperties
public class SpentOn {

    @RelationshipId
    private Long id;

    private Long transactionCount;

    private Double totalAmount;

    private LocalDateTime lastTransactionDate;

    private List<Long> recordedTransactionIds = new ArrayList<>();

    @TargetNode
    private CategoryNode category;

    public SpentOn() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTransactionCount() { return transactionCount; }
    public void setTransactionCount(Long transactionCount) { this.transactionCount = transactionCount; }

    public Double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }

    public LocalDateTime getLastTransactionDate() { return lastTransactionDate; }
    public void setLastTransactionDate(LocalDateTime lastTransactionDate) { this.lastTransactionDate = lastTransactionDate; }

    public List<Long> getRecordedTransactionIds() { return recordedTransactionIds; }
    public void setRecordedTransactionIds(List<Long> recordedTransactionIds) { this.recordedTransactionIds = recordedTransactionIds; }

    public CategoryNode getCategory() { return category; }
    public void setCategory(CategoryNode category) { this.category = category; }
}
