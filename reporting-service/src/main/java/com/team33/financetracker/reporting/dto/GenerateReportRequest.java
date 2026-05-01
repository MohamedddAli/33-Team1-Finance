package com.team33.financetracker.reporting.dto;

import com.team33.financetracker.reporting.model.ReportType;

import java.time.LocalDate;
import java.util.Map;

public class GenerateReportRequest {

    private Long userId;
    private String name;
    private ReportType reportType;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private Map<String, Object> reportConfig;

    public GenerateReportRequest() {
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public ReportType getReportType() {
        return reportType;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public Map<String, Object> getReportConfig() {
        return reportConfig;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setReportType(ReportType reportType) {
        this.reportType = reportType;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public void setReportConfig(Map<String, Object> reportConfig) {
        this.reportConfig = reportConfig;
    }
}