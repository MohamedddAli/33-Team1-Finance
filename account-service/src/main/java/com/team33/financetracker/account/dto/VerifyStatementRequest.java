package com.team33.financetracker.account.dto;

public class VerifyStatementRequest {
    private Long verifiedBy;

    public VerifyStatementRequest() {}

    public Long getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(Long verifiedBy) {
        this.verifiedBy = verifiedBy;
    }
}