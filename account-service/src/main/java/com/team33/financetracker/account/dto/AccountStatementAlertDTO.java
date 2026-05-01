package com.team33.financetracker.account.dto;

import com.team33.financetracker.account.model.AccountStatement;
import java.util.List;

public class AccountStatementAlertDTO {
    private Long accountId;
    private String accountName;
    private String accountStatus;
    private List<AccountStatement> expiredStatements;
    private int expiredCount;

    public AccountStatementAlertDTO() {}

    public AccountStatementAlertDTO(Long accountId, String accountName, String accountStatus,
                                    List<AccountStatement> expiredStatements, int expiredCount) {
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

    public List<AccountStatement> getExpiredStatements() { return expiredStatements; }
    public void setExpiredStatements(List<AccountStatement> expiredStatements) { this.expiredStatements = expiredStatements; }

    public int getExpiredCount() { return expiredCount; }
    public void setExpiredCount(int expiredCount) { this.expiredCount = expiredCount; }
}