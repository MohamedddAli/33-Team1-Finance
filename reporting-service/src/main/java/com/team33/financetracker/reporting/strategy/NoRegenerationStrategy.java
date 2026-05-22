package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.audit.ReportAuditService;
import org.springframework.stereotype.Component;

@Component
public class NoRegenerationStrategy extends DeniedRegenerationStrategy implements RegenerationStrategy {

    public NoRegenerationStrategy(ReportAuditService reportAuditService) {
        super(reportAuditService);
    }
}
