package com.team33.financetracker.reporting.audit;

import com.team33.financetracker.reporting.model.MongoEvent;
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
    private Double pagesGenerated;
    private LocalDateTime timestamp;
    private Map<String, Object> details = new HashMap<>();

    public ReportAuditEvent() {}

    // ── MongoEvent ───────────────────────────────────────────────────────────
    @Override public String getId()                   { return id; }
    @Override public LocalDateTime getTimestamp()     { return timestamp; }
    @Override public String getAction()               { return action; }
    @Override public Map<String, Object> getDetails() { return details; }

    // ── Getters ──────────────────────────────────────────────────────────────
    public Long getReportId()         { return reportId; }
    public Long getUserId()           { return userId; }
    public String getReportType()     { return reportType; }
    public String getMessage()        { return message; }
    public Double getPagesGenerated() { return pagesGenerated; }

    // ── Setters ──────────────────────────────────────────────────────────────
    public void setId(String id)                         { this.id = id; }
    public void setReportId(Long reportId)               { this.reportId = reportId; }
    public void setUserId(Long userId)                   { this.userId = userId; }
    public void setReportType(String reportType)         { this.reportType = reportType; }
    public void setAction(String action)                 { this.action = action; }
    public void setMessage(String message)               { this.message = message; }
    public void setPagesGenerated(Double pagesGenerated) { this.pagesGenerated = pagesGenerated; }
    public void setTimestamp(LocalDateTime timestamp)    { this.timestamp = timestamp; }
    public void setDetails(Map<String, Object> details)  { this.details = details; }
}