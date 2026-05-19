package com.team33.financetracker.budget.factory;

import com.team33.financetracker.budget.model.mongo.BudgetEvent;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class EventFactory {

    public MongoEvent createEvent(EventType type, Map<String, Object> params) {
        return switch (type) {
            case AUTH -> createAuthEvent(params);
            case ACCOUNT -> createAccountEvent(params);
            case TRANSACTION -> createTransactionEvent(params);
            case BUDGET -> createBudgetEvent(params);
            case REPORT_AUDIT -> createReportAuditEvent(params);
        };
    }

    private MongoEvent createAuthEvent(Map<String, Object> params) {
        return createBudgetEvent(withAction(params, "AuthEvent"));
    }

    private MongoEvent createAccountEvent(Map<String, Object> params) {
        return createBudgetEvent(withAction(params, "AccountEvent"));
    }

    private MongoEvent createTransactionEvent(Map<String, Object> params) {
        return createBudgetEvent(withAction(params, "TransactionEvent"));
    }

    private MongoEvent createReportAuditEvent(Map<String, Object> params) {
        return createBudgetEvent(withAction(params, "ReportAuditEvent"));
    }

    private BudgetEvent createBudgetEvent(Map<String, Object> params) {
        BudgetEvent event = new BudgetEvent();
        event.setBudgetId(toLong(params.get("budgetId")));
        event.setAction(toString(params.get("action")));
        event.setTimestamp(toTimestamp(params.get("timestamp")));
        event.setDetails(toDetails(params));
        return event;
    }

    private Map<String, Object> toDetails(Map<String, Object> params) {
        Object detailsValue = params.get("details");
        if (detailsValue instanceof Map<?, ?> map) {
            Map<String, Object> details = new LinkedHashMap<>();
            map.forEach((key, value) -> details.put(String.valueOf(key), value));
            return details;
        }

        Map<String, Object> details = new LinkedHashMap<>(params);
        details.remove("budgetId");
        details.remove("action");
        details.remove("timestamp");
        return details;
    }

    private Map<String, Object> withAction(Map<String, Object> params, String action) {
        Map<String, Object> copy = new LinkedHashMap<>(params == null ? Map.of() : params);
        copy.putIfAbsent("action", action);
        return copy;
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private String toString(Object value) {
        return value == null ? null : value.toString();
    }

    private LocalDateTime toTimestamp(Object value) {
        return value instanceof LocalDateTime timestamp ? timestamp : LocalDateTime.now();
    }
}
