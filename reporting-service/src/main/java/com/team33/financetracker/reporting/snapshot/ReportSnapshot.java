package com.team33.financetracker.reporting.snapshot;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Document(collection = "report_snapshots")
public class ReportSnapshot {

    @Id
    private String id;

    private Long reportId;
    private Long userId;
    private String name;
    private String reportType;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private String status;
    private Map<String, Object> reportConfig = new HashMap<>();
    private LocalDateTime originalCreatedAt;
    private LocalDateTime snapshotCreatedAt;
    private String reason;

    public ReportSnapshot() {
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

    public String getName() {
        return name;
    }

    public String getReportType() {
        return reportType;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public String getStatus() {
        return status;
    }

    public Map<String, Object> getReportConfig() {
        return reportConfig;
    }

    public LocalDateTime getOriginalCreatedAt() {
        return originalCreatedAt;
    }

    public LocalDateTime getSnapshotCreatedAt() {
        return snapshotCreatedAt;
    }

    public String getReason() {
        return reason;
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

    public void setName(String name) {
        this.name = name;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setReportConfig(Map<String, Object> reportConfig) {
        this.reportConfig = reportConfig;
    }

    public void setOriginalCreatedAt(LocalDateTime originalCreatedAt) {
        this.originalCreatedAt = originalCreatedAt;
    }

    public void setSnapshotCreatedAt(LocalDateTime snapshotCreatedAt) {
        this.snapshotCreatedAt = snapshotCreatedAt;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}