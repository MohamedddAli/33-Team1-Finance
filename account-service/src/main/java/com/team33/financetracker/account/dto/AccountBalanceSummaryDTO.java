package com.team33.financetracker.account.dto;

import java.util.Map;

public class AccountBalanceSummaryDTO {
    private Long activeAccountCount;
    private Double totalActiveBalance;
    private Map<String, Double> currencyBreakdown;

    public AccountBalanceSummaryDTO() {}

    public AccountBalanceSummaryDTO(Long activeAccountCount, Double totalActiveBalance,
                                    Map<String, Double> currencyBreakdown) {
        this.activeAccountCount = activeAccountCount;
        this.totalActiveBalance = totalActiveBalance;
        this.currencyBreakdown = currencyBreakdown;
    }

    public Long getActiveAccountCount() { return activeAccountCount; }
    public void setActiveAccountCount(Long activeAccountCount) { this.activeAccountCount = activeAccountCount; }

    public Double getTotalActiveBalance() { return totalActiveBalance; }
    public void setTotalActiveBalance(Double totalActiveBalance) { this.totalActiveBalance = totalActiveBalance; }

    public Map<String, Double> getCurrencyBreakdown() { return currencyBreakdown; }
    public void setCurrencyBreakdown(Map<String, Double> currencyBreakdown) { this.currencyBreakdown = currencyBreakdown; }
}
