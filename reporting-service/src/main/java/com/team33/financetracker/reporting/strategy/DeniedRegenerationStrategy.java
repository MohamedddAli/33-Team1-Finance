package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.audit.ReportAuditService;
import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.model.SavedReport;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(100)
public class DeniedRegenerationStrategy implements RegenerationStrategy {

    private final ReportAuditService reportAuditService;

    public DeniedRegenerationStrategy(ReportAuditService reportAuditService) {
        this.reportAuditService = reportAuditService;
    }

    @Override
    public boolean supports(SavedReport report, RegenerateReportRequest request) {
        return true;
    }

    @Override
    public RegenerateReportResult regenerate(SavedReport report, RegenerateReportRequest request) {
        reportAuditService.logEvent(
                report.getId(),
                report.getUserId(),
                report.getReportType() != null ? report.getReportType().name() : null,
                "REGENERATION_DENIED",
                "Only FAILED reports can be regenerated"
        );

        throw new BadRequestException("Only FAILED reports can be regenerated");
    }
}