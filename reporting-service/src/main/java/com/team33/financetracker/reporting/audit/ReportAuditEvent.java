package com.team33.financetracker.reporting.audit;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Document(collection = "report_audit_trail")
public class ReportAuditEvent implements MongoEvent {

    @Id
    private String id;

    private Long reportId;
    private Long userId;
    private String reportType;
    private String action;
    private String message;
    private LocalDateTime createdAt;
    private Double pagesGenerated;
    private Map<String, Object> metadata = new HashMap<>();

    public ReportAuditEvent() {
    }

    public ReportAuditEvent(Long reportId, Long userId, String reportType, String action, String message) {
        this.reportId = reportId;
        this.userId = userId;
        this.reportType = reportType;
        this.action = action;
        this.message = message;
        this.createdAt = LocalDateTime.now();
        this.metadata = new HashMap<>();
    }

    public String getId() {
        return id;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getTimestamp() {
        return createdAt;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public Map<String, Object> getDetails() {
        return metadata;
    }

    public Double getPagesGenerated() {
        return pagesGenerated;
    }

    public void setId(String id) {
        this.id = id;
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

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public void setPagesGenerated(Double pagesGenerated) {
        this.pagesGenerated = pagesGenerated;
    }
}
