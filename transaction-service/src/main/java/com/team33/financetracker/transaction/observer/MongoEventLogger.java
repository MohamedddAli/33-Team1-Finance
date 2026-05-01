package com.team33.financetracker.transaction.observer;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class MongoEventLogger implements EntityObserver {

    private final MongoTemplate mongoTemplate;

    public MongoEventLogger(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void onEvent(String eventType, Object payload) {
        Map<String, Object> eventDoc = new LinkedHashMap<>();
        eventDoc.put("eventType", eventType);
        eventDoc.put("payload", payload);
        eventDoc.put("timestamp", LocalDateTime.now());

        mongoTemplate.insert(eventDoc, "transaction_events");
    }
}
