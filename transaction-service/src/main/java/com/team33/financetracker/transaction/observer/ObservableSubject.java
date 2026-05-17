package com.team33.financetracker.transaction.observer;

import com.team33.financetracker.transaction.event.TransactionEvent;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public abstract class ObservableSubject {
    private final List<TransactionObserver> observers = new CopyOnWriteArrayList<>();

    public void register(TransactionObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void unregister(TransactionObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(String eventType, Object payload) {
        TransactionEvent event = new TransactionEvent();
        event.setEventType(eventType);
        event.setTimestamp(LocalDateTime.now());
        if (payload instanceof Map<?, ?> m) {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) m;
            event.setData(data);
        } else if (payload != null) {
            event.setData(Map.of("payload", payload.toString()));
        }
        for (TransactionObserver observer : observers) {
            observer.onEvent(event);
        }
    }
}
