package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;

public interface SavedReportService {

    UserReportSummaryDTO getUserReportSummary(Long userId);
}