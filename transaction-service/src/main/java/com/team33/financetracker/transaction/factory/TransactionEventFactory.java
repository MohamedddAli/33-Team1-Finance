package com.team33.financetracker.transaction.factory;

import com.team33.financetracker.transaction.event.TransactionEvent;

import java.time.LocalDateTime;
import java.util.Map;

public class TransactionEventFactory {

    private TransactionEventFactory() {}

    public static TransactionEvent create(EventType eventType, Map<String, Object> data) {
        TransactionEvent event = new TransactionEvent();
        event.setEventType(eventType.name());
        event.setTimestamp(LocalDateTime.now());
        event.setData(data);
        return event;
    }
}
