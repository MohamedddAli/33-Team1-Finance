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
            case BUDGET -> createBudgetEvent(params);
            case ACCOUNT, TRANSACTION, REPORT_AUDIT -> createGenericEvent(type, params);
        };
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

    private MongoEvent createGenericEvent(EventType type, Map<String, Object> params) {
        return new GenericMongoEvent(
                toString(params.getOrDefault("id", type.name())),
                toTimestamp(params.get("timestamp")),
                toString(params.getOrDefault("action", type.name())),
                toDetails(params)
        );
    }

    private MongoEvent createAuthEvent(Map<String, Object> params) {
        return new AuthEvent(
                toString(params.getOrDefault("id", EventType.AUTH.name())),
                toTimestamp(params.get("timestamp")),
                toString(params.getOrDefault("action", EventType.AUTH.name())),
                toDetails(params)
        );
    }

    private record AuthEvent(String id, LocalDateTime timestamp, String action,
                             Map<String, Object> details) implements MongoEvent {
        @Override
        public String getId() {
            return id;
        }

        @Override
        public LocalDateTime getTimestamp() {
            return timestamp;
        }

        @Override
        public String getAction() {
            return action;
        }

        @Override
        public Map<String, Object> getDetails() {
            return details;
        }
    }

    private record GenericMongoEvent(String id, LocalDateTime timestamp, String action,
                                     Map<String, Object> details) implements MongoEvent {
        @Override
        public String getId() {
            return id;
        }

        @Override
        public LocalDateTime getTimestamp() {
            return timestamp;
        }

        @Override
        public String getAction() {
            return action;
        }

        @Override
        public Map<String, Object> getDetails() {
            return details;
        }
    }
}
