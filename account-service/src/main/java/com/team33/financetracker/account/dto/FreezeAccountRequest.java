package com.team33.financetracker.account.dto;

public class FreezeAccountRequest {
    private String status;

    public FreezeAccountRequest() {}

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
