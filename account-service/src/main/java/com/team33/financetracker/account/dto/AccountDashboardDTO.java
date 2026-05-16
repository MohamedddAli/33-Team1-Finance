package com.team33.financetracker.account.dto;

public class AccountDashboardDTO {

    private Long totalTransactions;
    private Double totalIncome;
    private Double totalExpenses;
    private Double netChange;
    private Long activeStatementsCount;

    public AccountDashboardDTO() {}

    public AccountDashboardDTO(Long totalTransactions, Double totalIncome, Double totalExpenses,
                               Double netChange, Long activeStatementsCount) {
        this.totalTransactions = totalTransactions;
        this.totalIncome = totalIncome;
        this.totalExpenses = totalExpenses;
        this.netChange = netChange;
        this.activeStatementsCount = activeStatementsCount;
    }

    public Long getTotalTransactions() { return totalTransactions; }
    public void setTotalTransactions(Long totalTransactions) { this.totalTransactions = totalTransactions; }

    public Double getTotalIncome() { return totalIncome; }
    public void setTotalIncome(Double totalIncome) { this.totalIncome = totalIncome; }

    public Double getTotalExpenses() { return totalExpenses; }
    public void setTotalExpenses(Double totalExpenses) { this.totalExpenses = totalExpenses; }

    public Double getNetChange() { return netChange; }
    public void setNetChange(Double netChange) { this.netChange = netChange; }

    public Long getActiveStatementsCount() { return activeStatementsCount; }
    public void setActiveStatementsCount(Long activeStatementsCount) { this.activeStatementsCount = activeStatementsCount; }
}
