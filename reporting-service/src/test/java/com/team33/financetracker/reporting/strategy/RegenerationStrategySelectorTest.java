package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.mockito.Mockito;

public class RegenerationStrategySelectorTest {

    private RegenerationStrategySelector selector;

    @BeforeEach
    void setUp() {
        com.team33.financetracker.reporting.audit.ReportAuditService auditService = Mockito.mock(com.team33.financetracker.reporting.audit.ReportAuditService.class);
        com.team33.financetracker.reporting.repository.SavedReportRepository savedReportRepo = Mockito.mock(com.team33.financetracker.reporting.repository.SavedReportRepository.class);
        com.team33.financetracker.reporting.snapshot.ReportSnapshotRepository snapshotRepo = Mockito.mock(com.team33.financetracker.reporting.snapshot.ReportSnapshotRepository.class);
        com.team33.financetracker.reporting.cache.RedisCacheService cacheService = Mockito.mock(com.team33.financetracker.reporting.cache.RedisCacheService.class);
        com.team33.financetracker.reporting.service.ReportTemplateService templateService = Mockito.mock(com.team33.financetracker.reporting.service.ReportTemplateService.class);

        List<RegenerationStrategy> strategies = Arrays.asList(
                new StandardRegenerationStrategy(savedReportRepo, auditService, cacheService),
                new SnapshotRegenerationStrategy(savedReportRepo, snapshotRepo, auditService, cacheService),
                new DeniedRegenerationStrategy(auditService)
        );
        selector = new RegenerationStrategySelector(strategies);
    }

    @Test
    void selectStrategy_FailedReportNoArchive_ReturnsStandardStrategy() {
        SavedReport report = new SavedReport();
        report.setStatus(ReportStatus.FAILED);
        RegenerateReportRequest request = new RegenerateReportRequest();
        request.setArchivePrevious(false);

        RegenerationStrategy strategy = selector.select(report, request);
        System.out.println("NoArchive strategy returned: " + strategy.getClass().getName());

        assertTrue(strategy instanceof StandardRegenerationStrategy, "Expected StandardRegenerationStrategy for FAILED report without archive");
    }

    @Test
    void selectStrategy_FailedReportWithArchive_ReturnsSnapshotStrategy() {
        SavedReport report = new SavedReport();
        report.setStatus(ReportStatus.FAILED);
        RegenerateReportRequest request = new RegenerateReportRequest();
        request.setArchivePrevious(true);

        RegenerationStrategy strategy = selector.select(report, request);

        assertTrue(strategy instanceof SnapshotRegenerationStrategy, "Expected SnapshotRegenerationStrategy for FAILED report with archive");
    }

    @Test
    void selectStrategy_ArchivedReport_ReturnsDeniedStrategy() {
        SavedReport report = new SavedReport();
        report.setStatus(ReportStatus.ARCHIVED);
        RegenerateReportRequest request = new RegenerateReportRequest();

        RegenerationStrategy strategy = selector.select(report, request);

        assertTrue(strategy instanceof DeniedRegenerationStrategy, "Expected DeniedRegenerationStrategy for ARCHIVED report");
    }

    @Test
    void selectStrategy_Fallback_ReturnsDeniedStrategy() {
        SavedReport report = new SavedReport();
        report.setStatus(ReportStatus.GENERATED);
        RegenerateReportRequest request = new RegenerateReportRequest();

        RegenerationStrategy strategy = selector.select(report, request);

        // Fallback is DeniedRegenerationStrategy since it returns true for all unsupported cases
        assertTrue(strategy instanceof DeniedRegenerationStrategy, "Expected fallback to DeniedRegenerationStrategy");
    }
}
