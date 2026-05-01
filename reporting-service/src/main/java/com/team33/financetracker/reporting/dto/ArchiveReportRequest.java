package com.team33.financetracker.reporting.dto;


public class ArchiveReportRequest {

    private String reason;

    public ArchiveReportRequest() {
    }

    public ArchiveReportRequest(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}