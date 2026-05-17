package com.team33.financetracker.account.messaging.dto;

public class AccountRatedEvent {
    private Long accountId;
    private Long statementId;
    private Double rating;

    public AccountRatedEvent() {}

    public AccountRatedEvent(Long accountId, Long statementId, Double rating) {
        this.accountId = accountId;
        this.statementId = statementId;
        this.rating = rating;
    }

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public Long getStatementId() { return statementId; }
    public void setStatementId(Long statementId) { this.statementId = statementId; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
}