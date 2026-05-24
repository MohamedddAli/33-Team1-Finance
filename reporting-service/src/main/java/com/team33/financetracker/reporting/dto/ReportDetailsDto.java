package com.team33.financetracker.reporting.dto;

import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReportStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ReportDetailsDTO(
        Long reportId,
        Long userId,
        String name,
        ReportType reportType,
        SavedReportStatus status,
        Map<String, Object> reportConfig,
        List<AppliedTemplateDto> appliedTemplates,
        BigDecimal totalPages,
        Integer templateCount
) {
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long reportId;
        private Long userId;
        private String name;
        private ReportType reportType;
        private SavedReportStatus status;
        private Map<String, Object> reportConfig;
        private List<AppliedTemplateDto> appliedTemplates;
        private BigDecimal totalPages;
        private Integer templateCount;

        public Builder reportId(Long reportId) { this.reportId = reportId; return this; }
        public Builder userId(Long userId) { this.userId = userId; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder reportType(ReportType reportType) { this.reportType = reportType; return this; }
        public Builder status(SavedReportStatus status) { this.status = status; return this; }
        public Builder reportConfig(Map<String, Object> reportConfig) { this.reportConfig = reportConfig; return this; }
        public Builder appliedTemplates(List<AppliedTemplateDto> appliedTemplates) { this.appliedTemplates = appliedTemplates; return this; }
        public Builder totalPages(BigDecimal totalPages) { this.totalPages = totalPages; return this; }
        public Builder templateCount(Integer templateCount) { this.templateCount = templateCount; return this; }

        public ReportDetailsDTO build() {
            return new ReportDetailsDTO(reportId, userId, name, reportType, status, reportConfig, appliedTemplates, totalPages, templateCount);
        }
    }
}
