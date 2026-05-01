package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.audit.ReportAuditEvent;
import com.team33.financetracker.reporting.model.EventType;
import com.team33.financetracker.reporting.model.MongoEvent;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class EventFactory {

    public MongoEvent createEvent(EventType type, Map<String, Object> params) {
        return switch (type) {
            case REPORT_AUDIT -> createReportAuditEvent(params);
        };
    }

    private ReportAuditEvent createReportAuditEvent(Map<String, Object> params) {
        ReportAuditEvent event = new ReportAuditEvent();
        event.setReportId(toLong(params.get("reportId")));
        event.setUserId(toLong(params.get("userId")));
        event.setReportType(toString(params.get("reportType")));
        event.setAction(toString(params.get("action")));
        event.setMessage(toString(params.get("message")));
        event.setPagesGenerated(toDouble(params.get("pagesGenerated")));
        event.setTimestamp(toTimestamp(params.get("timestamp")));
        event.setDetails(toDetails(params));
        return event;
    }

    private Long toLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.longValue();
        return Long.parseLong(value.toString());
    }

    private String toString(Object value) {
        return value == null ? null : value.toString();
    }

    private Double toDouble(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(value.toString()); }
        catch (NumberFormatException e) { return null; }
    }

    private LocalDateTime toTimestamp(Object value) {
        return value instanceof LocalDateTime dt ? dt : LocalDateTime.now();
    }

    private Map<String, Object> toDetails(Map<String, Object> params) {
        Object raw = params.get("details");
        if (raw instanceof Map<?, ?> map) {
            Map<String, Object> details = new LinkedHashMap<>();
            map.forEach((k, v) -> details.put(String.valueOf(k), v));
            return details;
        }
        Map<String, Object> details = new LinkedHashMap<>(params);
        details.remove("reportId");
        details.remove("userId");
        details.remove("reportType");
        details.remove("action");
        details.remove("message");
        details.remove("pagesGenerated");
        details.remove("timestamp");
        return details;
    }
}