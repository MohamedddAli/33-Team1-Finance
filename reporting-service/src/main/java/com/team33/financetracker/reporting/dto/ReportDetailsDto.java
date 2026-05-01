package com.team33.financetracker.reporting.dto;

import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReportStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ReportDetailsDto(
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
}