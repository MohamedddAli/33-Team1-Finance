package com.team33.financetracker.account.dto;

public class AccountDashboardDTO {

    private Long accountId;
    private String accountName;
    private Long totalOrders;
    private Double totalRevenue;

    public AccountDashboardDTO() {}

    public AccountDashboardDTO(Long accountId, String accountName, Long totalOrders, Double totalRevenue) {
        this.accountId = accountId;
        this.accountName = accountName;
        this.totalOrders = totalOrders;
        this.totalRevenue = totalRevenue;
    }

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }

    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }

    public Long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(Long totalOrders) { this.totalOrders = totalOrders; }

    public Double getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(Double totalRevenue) { this.totalRevenue = totalRevenue; }
}
