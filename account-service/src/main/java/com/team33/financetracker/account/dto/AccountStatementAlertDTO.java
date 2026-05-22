package com.team33.financetracker.account.dto;

import java.util.List;
import java.util.Map;

public class AccountStatementAlertDTO {
    private Long accountId;
    private String accountName;
    private String accountStatus;
    private List<Map<String, Object>> expiredStatements;
    private int expiredCount;

    public AccountStatementAlertDTO() {}

    public AccountStatementAlertDTO(Long accountId, String accountName, String accountStatus,
                                    List<Map<String, Object>> expiredStatements, int expiredCount) {
        this.accountId = accountId;
        this.accountName = accountName;
        this.accountStatus = accountStatus;
        this.expiredStatements = expiredStatements;
        this.expiredCount = expiredCount;
    }

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }

    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public List<Map<String, Object>> getExpiredStatements() { return expiredStatements; }
    public void setExpiredStatements(List<Map<String, Object>> expiredStatements) { this.expiredStatements = expiredStatements; }

    public int getExpiredCount() { return expiredCount; }
    public void setExpiredCount(int expiredCount) { this.expiredCount = expiredCount; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Long accountId;
        private String accountName;
        private String accountStatus;
        private List<Map<String, Object>> expiredStatements;
        private int expiredCount;

        public Builder accountId(Long accountId) { this.accountId = accountId; return this; }
        public Builder accountName(String accountName) { this.accountName = accountName; return this; }
        public Builder accountStatus(String accountStatus) { this.accountStatus = accountStatus; return this; }
        public Builder expiredStatements(List<Map<String, Object>> expiredStatements) { this.expiredStatements = expiredStatements; return this; }
        public Builder expiredCount(int expiredCount) { this.expiredCount = expiredCount; return this; }

        public AccountStatementAlertDTO build() {
            return new AccountStatementAlertDTO(accountId, accountName, accountStatus, expiredStatements, expiredCount);
        }
    }
}
