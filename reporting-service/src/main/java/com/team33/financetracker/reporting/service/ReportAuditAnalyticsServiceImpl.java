package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.audit.ReportAuditEvent;
import com.team33.financetracker.reporting.audit.ReportAuditRepository;
import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.dto.ReportAuditSummaryDTO;
import com.team33.financetracker.reporting.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportAuditAnalyticsServiceImpl implements ReportAuditAnalyticsService {

    // Actions counted in the breakdown (spec §10.5.2)
    private static final List<String> COUNTED_ACTIONS =
            List.of("GENERATED", "FAILED", "REGENERATED");

    private final ReportAuditRepository reportAuditRepository;
    private final RedisCacheService redisCacheService;
    private final MongoDocumentAdapter mongoDocumentAdapter;
    private final ObservableSubject observableSubject;

    public ReportAuditAnalyticsServiceImpl(
            ReportAuditRepository reportAuditRepository,
            RedisCacheService redisCacheService,
            MongoDocumentAdapter mongoDocumentAdapter,
            MongoEventLogger mongoEventLogger) {

        this.reportAuditRepository = reportAuditRepository;
        this.redisCacheService     = redisCacheService;
        this.mongoDocumentAdapter  = mongoDocumentAdapter;

        // Wire the Observer chain
        this.observableSubject = new ObservableSubject();
        this.observableSubject.register(mongoEventLogger);
    }

    @Override
    public List<ReportAuditSummaryDTO> getAuditSummary(LocalDate startDate, LocalDate endDate) {

        // ── 1. Validate date range ────────────────────────────────────────────
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must not be after endDate");
        }

        // ── 2. Log ANALYTICS_VIEWED on EVERY call (before cache check) ────────
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("startDate", startDate.toString());
        payload.put("endDate",   endDate.toString());
        payload.put("action",    "ANALYTICS_VIEWED");
        observableSubject.notifyObservers("ANALYTICS_VIEWED", payload);

        // ── 3. Check Redis cache ──────────────────────────────────────────────
        String cacheKey = "reporting-service::S5-F11::" + startDate + "::" + endDate;
        Object cached = redisCacheService.getValue(cacheKey);
        if (cached != null) {
            return (List<ReportAuditSummaryDTO>) cached;
        }

        // ── 4. Query MongoDB ──────────────────────────────────────────────────
        LocalDateTime start = startDate.atStartOfDay();                          // T00:00:00
        LocalDateTime end   = endDate.atTime(23, 59, 59, 999_000_000);          // T23:59:59.999

        List<ReportAuditEvent> events = reportAuditRepository
                .findByTimestampBetweenAndActionIn(start, end, COUNTED_ACTIONS);

        // ── 5. Group by reportType, adapt each group via Adapter ──────────────
        Map<String, List<ReportAuditEvent>> grouped = events.stream()
                .filter(e -> e.getReportType() != null)
                .collect(Collectors.groupingBy(ReportAuditEvent::getReportType));

        List<ReportAuditSummaryDTO> result = grouped.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())               // alphabetical by reportType
                .map(entry -> mongoDocumentAdapter.adapt(entry.getValue()))
                .collect(Collectors.toCollection(ArrayList::new));

        // ── 6. Cache for 10 minutes ───────────────────────────────────────────
        redisCacheService.setValue(cacheKey, result, 10);

        return result;
    }
}