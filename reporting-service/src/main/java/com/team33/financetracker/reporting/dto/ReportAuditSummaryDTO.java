package com.team33.financetracker.reporting.dto;

public class ReportAuditSummaryDTO {

    private String reportType;
    private long successCount;
    private long failureCount;
    private double successRate;
    private double totalPagesProduced;
    private long regenerationCount;

    public ReportAuditSummaryDTO() {}

    public ReportAuditSummaryDTO(String reportType,
                                 long successCount,
                                 long failureCount,
                                 double successRate,
                                 double totalPagesProduced,
                                 long regenerationCount) {
        this.reportType = reportType;
        this.successCount = successCount;
        this.failureCount = failureCount;
        this.successRate = successRate;
        this.totalPagesProduced = totalPagesProduced;
        this.regenerationCount = regenerationCount;
    }

    public String getReportType() { return reportType; }
    public long getSuccessCount() { return successCount; }
    public long getFailureCount() { return failureCount; }
    public double getSuccessRate() { return successRate; }
    public double getTotalPagesProduced() { return totalPagesProduced; }
    public long getRegenerationCount() { return regenerationCount; }

    public void setReportType(String reportType) { this.reportType = reportType; }
    public void setSuccessCount(long successCount) { this.successCount = successCount; }
    public void setFailureCount(long failureCount) { this.failureCount = failureCount; }
    public void setSuccessRate(double successRate) { this.successRate = successRate; }
    public void setTotalPagesProduced(double totalPagesProduced) { this.totalPagesProduced = totalPagesProduced; }
    public void setRegenerationCount(long regenerationCount) { this.regenerationCount = regenerationCount; }
}