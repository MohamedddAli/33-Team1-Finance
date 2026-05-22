package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.audit.ReportAuditService;
import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
@Order(1)
public class StandardRegenerationStrategy implements RegenerationStrategy {

    private final SavedReportRepository savedReportRepository;
    private final ReportAuditService reportAuditService;
    private final RedisCacheService redisCacheService;

    public StandardRegenerationStrategy(SavedReportRepository savedReportRepository,
                                        ReportAuditService reportAuditService,
                                        RedisCacheService redisCacheService) {
        this.savedReportRepository = savedReportRepository;
        this.reportAuditService = reportAuditService;
        this.redisCacheService = redisCacheService;
    }

    @Override
    public boolean supports(SavedReport report, RegenerateReportRequest request) {
        boolean archivePrevious = request.getArchivePrevious() != null && request.getArchivePrevious();

        boolean hasReason = request.getReason() != null && !request.getReason().isBlank();
        boolean regenerableStatus = report.getStatus() == ReportStatus.FAILED
                || report.getStatus() == ReportStatus.GENERATED;
        return regenerableStatus && hasReason && !archivePrevious;
    }

    @Override
    public RegenerateReportResult regenerate(SavedReport report, RegenerateReportRequest request) {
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
        config.put("regenerationReason", request.getReason());
        config.put("lastStrategy", "StandardRegenerationStrategy");

        report.setStatus(ReportStatus.GENERATED);
        report.setReportConfig(config);

        SavedReport saved = savedReportRepository.save(report);

        reportAuditService.logEvent(
                saved.getId(),
                saved.getUserId(),
                saved.getReportType().name(),
                "REGENERATED",
                request.getReason()
        );

        redisCacheService.clearFinancialHealthCache(saved.getUserId());
        redisCacheService.clearAuditCache();

        return new RegenerateReportResult(
                saved.getId(),
                saved.getUserId(),
                saved.getReportType().name(),
                saved.getStatus().name(),
                "REGENERATED",
                false,
                null,
                "Report regenerated successfully without snapshot",
                saved.getReportConfig()
        );
    }
}
