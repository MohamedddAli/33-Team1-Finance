package com.team33.financetracker.reporting.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ReportTemplateUsageRequest {

    private Long savedReportId;
    private Long reportTemplateId;
    private BigDecimal pagesGenerated;
    private LocalDateTime appliedAt;

    public Long getSavedReportId() { return savedReportId; }
    public void setSavedReportId(Long savedReportId) { this.savedReportId = savedReportId; }
    public Long getReportTemplateId() { return reportTemplateId; }
    public void setReportTemplateId(Long reportTemplateId) { this.reportTemplateId = reportTemplateId; }
    public BigDecimal getPagesGenerated() { return pagesGenerated; }
    public void setPagesGenerated(BigDecimal pagesGenerated) { this.pagesGenerated = pagesGenerated; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
}