package com.team33.financetracker.reporting.dto;

import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReportStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record ReportDetailsDto(
        Long id,
        Long userId,
        String name,
        ReportType reportType,
        LocalDate periodStart,
        LocalDate periodEnd,
        SavedReportStatus status,
        Map<String, Object> reportConfig,
        LocalDateTime createdAt,
        List<AppliedTemplateDto> appliedTemplates
) {
}