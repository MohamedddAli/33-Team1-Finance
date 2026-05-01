package com.team33.financetracker.budget.observer;

import com.team33.financetracker.budget.factory.EventFactory;
import com.team33.financetracker.budget.factory.EventType;
import com.team33.financetracker.budget.factory.MongoEvent;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.model.mongo.BudgetEvent;
import com.team33.financetracker.budget.repository.mongo.BudgetEventRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MongoEventLogger implements EntityObserver {

    private static final Logger LOGGER = LoggerFactory.getLogger(MongoEventLogger.class);

    private final EventFactory eventFactory;
    private final BudgetEventRepository budgetEventRepository;

    public MongoEventLogger(EventFactory eventFactory, BudgetEventRepository budgetEventRepository) {
        this.eventFactory = eventFactory;
        this.budgetEventRepository = budgetEventRepository;
    }

    @Override
    public void onEvent(String eventType, Object payload) {
        try {
            Map<String, Object> details = detailsFrom(payload);
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("action", eventType);
            params.put("timestamp", LocalDateTime.now());
            params.put("budgetId", details.get("budgetId"));
            params.put("details", details);

            MongoEvent event = eventFactory.createEvent(EventType.BUDGET, params);
            if (event instanceof BudgetEvent budgetEvent) {
                budgetEventRepository.save(budgetEvent);
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Mongo budget event logging failed for action {}", eventType, exception);
        }
    }

    private Map<String, Object> detailsFrom(Object payload) {
        Map<String, Object> details = new LinkedHashMap<>();
        if (payload instanceof Map<?, ?> map) {
            map.forEach((key, value) -> details.put(String.valueOf(key), value));
            return details;
        }

        if (payload instanceof Budget budget) {
            details.put("budgetId", budget.getId());
            details.put("userId", budget.getUserId());
            details.put("category", budget.getCategory() == null ? null : budget.getCategory().name());
            details.put("status", budget.getStatus() == null ? null : budget.getStatus().name());
            return details;
        }

        details.put("payload", payload == null ? null : payload.toString());
        return details;
    }
}
