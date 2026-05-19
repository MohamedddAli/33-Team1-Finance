package com.team33.financetracker.account.model;

import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "account_events")
public class AccountEvent implements MongoEvent {

    private String action;
    private Long accountId;

    public AccountEvent(String action, Long accountId) {
        this.action = action;
        this.accountId = accountId;
    }

    public String getAction() { return action; }
    public Long getAccountId() { return accountId; }

    public void setAction(String action) { this.action = action; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
}
