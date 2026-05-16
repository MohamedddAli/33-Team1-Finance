package com.team33.financetracker.user.dto;

import java.math.BigDecimal;

public class NetIncomeDTO {
    private BigDecimal netSavings;
    private Long transactionCount;

    public NetIncomeDTO() {}

    public NetIncomeDTO(BigDecimal netSavings, Long transactionCount) {
        this.netSavings = netSavings;
        this.transactionCount = transactionCount;
    }

    public BigDecimal getNetSavings() {
        return netSavings;
    }

    public void setNetSavings(BigDecimal netSavings) {
        this.netSavings = netSavings;
    }

    public Long getTransactionCount() {
        return transactionCount;
    }

    public void setTransactionCount(Long transactionCount) {
        this.transactionCount = transactionCount;
    }
}