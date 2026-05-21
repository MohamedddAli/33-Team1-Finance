package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.audit.ReportAuditService;
import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.snapshot.ReportSnapshotRepository;
import org.springframework.stereotype.Component;

@Component
public class SnapshotArchiveStrategy extends SnapshotRegenerationStrategy implements RegenerationStrategy {

    public SnapshotArchiveStrategy(SavedReportRepository savedReportRepository,
                                   ReportSnapshotRepository reportSnapshotRepository,
                                   ReportAuditService reportAuditService,
                                   RedisCacheService redisCacheService) {
        super(savedReportRepository, reportSnapshotRepository, reportAuditService, redisCacheService);
    }
}
