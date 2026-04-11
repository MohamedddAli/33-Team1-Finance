package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.model.SavedReport;

public interface SavedReportService {

    SavedReport regenerateFailedReport(Long id);

    SavedReport findReportOrThrow(Long id);

    ReportDetailsDto getReportDetails(Long id);
}