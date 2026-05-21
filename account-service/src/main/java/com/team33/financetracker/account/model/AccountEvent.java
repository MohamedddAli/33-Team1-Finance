package com.team33.financetracker.account.model;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "account_events")
public class AccountEvent implements MongoEvent {

    @Id
    private String id;
    private String action;
    private Long accountId;
    private LocalDateTime timestamp = LocalDateTime.now();
    private Map<String, Object> details = new LinkedHashMap<>();

    public AccountEvent(String action, Long accountId) {
        this.action = action;
        this.accountId = accountId;
    }

    public String getAction() { return action; }
    public Long getAccountId() { return accountId; }
    public String getId() { return id; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public Map<String, Object> getDetails() { return details; }

    public void setAction(String action) { this.action = action; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public void setId(String id) { this.id = id; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public void setDetails(Map<String, Object> details) { this.details = details; }
}
