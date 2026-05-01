package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.ReportAuditSummaryDTO;

import java.time.LocalDate;
import java.util.List;

public interface ReportAuditAnalyticsService {

    List<ReportAuditSummaryDTO> getAuditSummary(LocalDate startDate, LocalDate endDate);
}