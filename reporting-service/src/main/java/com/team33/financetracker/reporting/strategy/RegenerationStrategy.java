package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;
import com.team33.financetracker.reporting.model.SavedReport;

public interface RegenerationStrategy {

    boolean supports(SavedReport report, RegenerateReportRequest request);

    RegenerateReportResult regenerate(SavedReport report, RegenerateReportRequest request);
}