package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.audit.ReportAuditService;
import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.snapshot.ReportSnapshot;
import com.team33.financetracker.reporting.snapshot.ReportSnapshotRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
@Order(2)
public class SnapshotRegenerationStrategy implements RegenerationStrategy {

    private final SavedReportRepository savedReportRepository;
    private final ReportSnapshotRepository reportSnapshotRepository;
    private final ReportAuditService reportAuditService;
    private final RedisCacheService redisCacheService;

    public SnapshotRegenerationStrategy(SavedReportRepository savedReportRepository,
                                        ReportSnapshotRepository reportSnapshotRepository,
                                        ReportAuditService reportAuditService,
                                        RedisCacheService redisCacheService) {
        this.savedReportRepository = savedReportRepository;
        this.reportSnapshotRepository = reportSnapshotRepository;
        this.reportAuditService = reportAuditService;
        this.redisCacheService = redisCacheService;
    }

    @Override
    public boolean supports(SavedReport report, RegenerateReportRequest request) {
        boolean archivePrevious = request.getArchivePrevious() != null && request.getArchivePrevious();

        boolean hasReason = request.getReason() != null && !request.getReason().isBlank();
        boolean regenerableStatus = report.getStatus() == ReportStatus.FAILED
                || report.getStatus() == ReportStatus.GENERATED;
        return regenerableStatus && hasReason && archivePrevious;
    }

    @Override
    public RegenerateReportResult regenerate(SavedReport report, RegenerateReportRequest request) {
        ReportSnapshot snapshot = createSnapshot(report, request);
        ReportSnapshot savedSnapshot = reportSnapshotRepository.save(snapshot);

        Map<String, Object> config = report.getReportConfig();

        if (config == null) {
            config = new HashMap<>();
        }

        Object retryValue = config.get("retryAttempt");
        int retryAttempt = 0;

        if (retryValue instanceof Number) {
            retryAttempt = ((Number) retryValue).intValue();
        } else if (retryValue instanceof String) {
            try {
                retryAttempt = Integer.parseInt((String) retryValue);
            } catch (NumberFormatException ignored) {
                retryAttempt = 0;
            }
        }

        config.put("retryAttempt", retryAttempt + 1);
        config.put("generationStatus", "success");
        config.put("lastRegeneratedAt", LocalDateTime.now().toString());
        config.put("previousSnapshotId", savedSnapshot.getId());
        config.put("regenerationReason", request.getReason());
        config.put("lastStrategy", "SnapshotArchiveStrategy");

        report.setStatus(ReportStatus.GENERATED);
        report.setReportConfig(config);

        SavedReport saved = savedReportRepository.save(report);

        Map<String, Object> metadata = new HashMap<>();

        if (request.getMetadata() != null) {
            metadata.putAll(request.getMetadata());
        }

        metadata.put("snapshotId", savedSnapshot.getId());

        reportAuditService.logEventWithMetadata(
                saved.getId(),
                saved.getUserId(),
                saved.getReportType().name(),
                "REGENERATED",
                request.getReason(),
                metadata
        );

        redisCacheService.clearFinancialHealthCache(saved.getUserId());
        redisCacheService.clearAuditCache();

        return new RegenerateReportResult(
                saved.getId(),
                saved.getUserId(),
                saved.getReportType().name(),
                saved.getStatus().name(),
                "REGENERATED",
                true,
                savedSnapshot.getId(),
                "Report regenerated successfully with snapshot",
                saved.getReportConfig()
        );
    }

    private ReportSnapshot createSnapshot(SavedReport report, RegenerateReportRequest request) {
        ReportSnapshot snapshot = new ReportSnapshot();

        snapshot.setReportId(report.getId());
        snapshot.setUserId(report.getUserId());
        snapshot.setName(report.getName());

        if (report.getReportType() != null) {
            snapshot.setReportType(report.getReportType().name());
        }

        snapshot.setPeriodStart(report.getPeriodStart());
        snapshot.setPeriodEnd(report.getPeriodEnd());

        if (report.getStatus() != null) {
            snapshot.setStatus(report.getStatus().name());
        }

        if (report.getReportConfig() != null) {
            snapshot.setReportConfig(new HashMap<>(report.getReportConfig()));
        } else {
            snapshot.setReportConfig(new HashMap<>());
        }

        snapshot.setOriginalCreatedAt(report.getCreatedAt());
        snapshot.setSnapshotCreatedAt(LocalDateTime.now());
        snapshot.setReason(request.getReason());

        return snapshot;
    }
}
