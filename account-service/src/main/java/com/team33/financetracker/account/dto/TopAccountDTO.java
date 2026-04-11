package com.team33.financetracker.account.dto;

public class TopAccountDTO {
    private Long accountId;
    private String name;
    private Double balance;

    public TopAccountDTO() {
    }

    public TopAccountDTO(Long accountId, String name, Double balance) {
        this.accountId = accountId;
        this.name = name;
        this.balance = balance;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Double getBalance() {
        return balance;
    }

    public void setBalance(Double balance) {
        this.balance = balance;
    }
}
