package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.model.SavedReport;

public interface SavedReportService {

    SavedReport regenerateFailedReport(Long id);
}