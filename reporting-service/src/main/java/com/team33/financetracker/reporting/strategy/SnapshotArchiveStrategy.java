package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;
import com.team33.financetracker.reporting.model.SavedReport;

public class SnapshotArchiveStrategy implements RegenerationStrategy {

    @Override
    public boolean supports(SavedReport report, RegenerateReportRequest request) {
        return report != null && request != null && Boolean.TRUE.equals(request.getArchivePrevious());
    }

    @Override
    public RegenerateReportResult regenerate(SavedReport report, RegenerateReportRequest request) {
        throw new UnsupportedOperationException("Use SnapshotRegenerationStrategy bean for runtime regeneration");
    }
}
