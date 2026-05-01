package com.team33.financetracker.budget.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "budgets")
public class Budget {

    public static final String HEALTH_WEIGHT_KEY = "healthWeight";
    public static final double DEFAULT_HEALTH_WEIGHT = 1.0;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BudgetCategory category;

    @Column(name = "budget_amount", nullable = false)
    private Double budgetAmount;

    @Column(name = "spent_amount", nullable = false)
    private Double spentAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BudgetPeriod period;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BudgetStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (spentAmount == null) {
            spentAmount = 0.0;
        }
        if (status == null) {
            status = BudgetStatus.ACTIVE;
        }
        if (metadata == null) {
            metadata = new LinkedHashMap<>();
        }
        metadata.putIfAbsent(HEALTH_WEIGHT_KEY, DEFAULT_HEALTH_WEIGHT);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public BudgetCategory getCategory() {
        return category;
    }

    public void setCategory(BudgetCategory category) {
        this.category = category;
    }

    public Double getBudgetAmount() {
        return budgetAmount;
    }

    public void setBudgetAmount(Double budgetAmount) {
        this.budgetAmount = budgetAmount;
    }

    public Double getSpentAmount() {
        return spentAmount;
    }

    public void setSpentAmount(Double spentAmount) {
        this.spentAmount = spentAmount;
    }

    public BudgetPeriod getPeriod() {
        return period;
    }

    public void setPeriod(BudgetPeriod period) {
        this.period = period;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BudgetStatus getStatus() {
        return status;
    }

    public void setStatus(BudgetStatus status) {
        this.status = status;
    }

    public Map<String, Object> getMetadata() {
        Map<String, Object> normalizedMetadata = metadata == null ? new LinkedHashMap<>() : new LinkedHashMap<>(metadata);
        normalizedMetadata.put(HEALTH_WEIGHT_KEY, getHealthWeight());
        return normalizedMetadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata == null ? null : new LinkedHashMap<>(metadata);
    }

    @JsonIgnore
    public Double getHealthWeight() {
        Object value = metadata == null ? null : metadata.get(HEALTH_WEIGHT_KEY);
        return clampHealthWeight(value);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    private Double clampHealthWeight(Object value) {
        double healthWeight = parseHealthWeight(value);
        if (healthWeight < 0.0) {
            return 0.0;
        }
        if (healthWeight > 2.0) {
            return 2.0;
        }
        return healthWeight;
    }

    private double parseHealthWeight(Object value) {
        if (value == null) {
            return DEFAULT_HEALTH_WEIGHT;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException exception) {
            return DEFAULT_HEALTH_WEIGHT;
        }
    }
}
