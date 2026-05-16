package com.team33.financetracker.account.messaging.dto;

public class AccountStatusChangedEvent {
    private Long accountId;
    private Long userId;
    private String oldStatus;
    private String newStatus;

    public AccountStatusChangedEvent() {}

    public AccountStatusChangedEvent(Long accountId, Long userId, String oldStatus, String newStatus) {
        this.accountId = accountId;
        this.userId = userId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
    }

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getOldStatus() { return oldStatus; }
    public void setOldStatus(String oldStatus) { this.oldStatus = oldStatus; }
    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String newStatus) { this.newStatus = newStatus; }
}