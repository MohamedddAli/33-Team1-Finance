package com.team33.financetracker.reporting.dto;

import java.util.Map;

public class RegenerateReportResult {

    private Long reportId;
    private Long userId;
    private String reportType;
    private String status;
    private String action;
    private Boolean snapshotCreated;
    private String snapshotId;
    private String message;
    private Map<String, Object> reportConfig;

    public RegenerateReportResult() {
    }

    public RegenerateReportResult(Long reportId,
                                  Long userId,
                                  String reportType,
                                  String status,
                                  String action,
                                  Boolean snapshotCreated,
                                  String snapshotId,
                                  String message,
                                  Map<String, Object> reportConfig) {
        this.reportId = reportId;
        this.userId = userId;
        this.reportType = reportType;
        this.status = status;
        this.action = action;
        this.snapshotCreated = snapshotCreated;
        this.snapshotId = snapshotId;
        this.message = message;
        this.reportConfig = reportConfig;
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

    public String getStatus() {
        return status;
    }

    public String getAction() {
        return action;
    }

    public Boolean getSnapshotCreated() {
        return snapshotCreated;
    }

    public String getSnapshotId() {
        return snapshotId;
    }

    public String getMessage() {
        return message;
    }

    public Map<String, Object> getReportConfig() {
        return reportConfig;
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

    public void setStatus(String status) {
        this.status = status;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public void setSnapshotCreated(Boolean snapshotCreated) {
        this.snapshotCreated = snapshotCreated;
    }

    public void setSnapshotId(String snapshotId) {
        this.snapshotId = snapshotId;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setReportConfig(Map<String, Object> reportConfig) {
        this.reportConfig = reportConfig;
    }
}