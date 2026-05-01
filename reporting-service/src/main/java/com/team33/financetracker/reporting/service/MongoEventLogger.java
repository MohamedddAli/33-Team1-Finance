package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.audit.ReportAuditEvent;
import com.team33.financetracker.reporting.audit.ReportAuditRepository;
import com.team33.financetracker.reporting.model.EventType;
import com.team33.financetracker.reporting.model.MongoEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class MongoEventLogger implements EntityObserver {

    private static final Logger log = LoggerFactory.getLogger(MongoEventLogger.class);

    private final EventFactory eventFactory;
    private final ReportAuditRepository reportAuditRepository;

    public MongoEventLogger(EventFactory eventFactory,
                            ReportAuditRepository reportAuditRepository) {
        this.eventFactory = eventFactory;
        this.reportAuditRepository = reportAuditRepository;
    }

    @Override
    public void onEvent(String eventType, Object payload) {
        try {
            Map<String, Object> details = detailsFrom(payload);

            Map<String, Object> params = new LinkedHashMap<>();
            params.put("action",         eventType);
            params.put("timestamp",      LocalDateTime.now());
            params.put("reportId",       details.get("reportId"));
            params.put("userId",         details.get("userId"));
            params.put("reportType",     details.get("reportType"));
            params.put("message",        details.get("message"));
            params.put("pagesGenerated", details.get("pagesGenerated"));
            params.put("details",        details);

            MongoEvent event = eventFactory.createEvent(EventType.REPORT_AUDIT, params);

            if (event instanceof ReportAuditEvent auditEvent) {
                reportAuditRepository.save(auditEvent);
            }

        } catch (Exception e) {
            // Soft dependency — Mongo failure must NOT roll back the PG transaction
            log.warn("Mongo audit event logging failed for action {}: {}", eventType, e.getMessage());
        }
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Map<String, Object> detailsFrom(Object payload) {
        Map<String, Object> details = new LinkedHashMap<>();

        if (payload instanceof Map<?, ?> map) {
            map.forEach((k, v) -> details.put(String.valueOf(k), v));
            return details;
        }

        details.put("payload", payload == null ? null : payload.toString());
        return details;
    }
}