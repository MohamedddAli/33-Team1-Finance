package com.team33.financetracker.user.dto;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public class TopSaverDTO {
    private Long userId;
    private String name;
    private BigDecimal netSavings;
    private Long transactionCount;

    public TopSaverDTO(Long userId, String name, BigDecimal netSavings, Long transactionCount) {
        this.userId = userId;
        this.name = name;
        this.netSavings = netSavings;
        this.transactionCount = transactionCount;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getNetSavings() {
        return netSavings;
    }

    public Long getTransactionCount() {
        return transactionCount;
    }
}
