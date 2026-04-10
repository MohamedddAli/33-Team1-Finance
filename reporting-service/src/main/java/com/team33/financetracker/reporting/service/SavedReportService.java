package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;

import java.time.LocalDate;

public interface SavedReportService {

    ReportAnalyticsDTO getReportAnalytics(LocalDate startDate, LocalDate endDate);
}