package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;
import com.team33.financetracker.reporting.model.SavedReport;

public class NoRegenerationStrategy implements RegenerationStrategy {

    @Override
    public boolean supports(SavedReport report, RegenerateReportRequest request) {
        return true;
    }

    @Override
    public RegenerateReportResult regenerate(SavedReport report, RegenerateReportRequest request) {
        throw new UnsupportedOperationException("Use DeniedRegenerationStrategy bean for runtime denial");
    }
}
