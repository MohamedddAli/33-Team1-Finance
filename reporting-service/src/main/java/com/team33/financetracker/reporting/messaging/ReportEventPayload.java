package com.team33.financetracker.reporting.messaging;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class ReportEventPayload {

    private Long reportId;
    private Long userId;
    private String reportType;
    private String action;
    private String message;
    private LocalDateTime occurredAt;
    private Map<String, Object> metadata = new HashMap<>();

    public ReportEventPayload() {
    }

    public ReportEventPayload(Long reportId,
                              Long userId,
                              String reportType,
                              String action,
                              String message,
                              Map<String, Object> metadata) {
        this.reportId = reportId;
        this.userId = userId;
        this.reportType = reportType;
        this.action = action;
        this.message = message;
        this.occurredAt = LocalDateTime.now();
        this.metadata = metadata != null ? metadata : new HashMap<>();
    }

    public Long getReportId() {
        return reportId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getReportType() {
        return reportType;
    }

    public String getAction() {
        return action;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setReportId(Long reportId) {
        this.reportId = reportId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }
}