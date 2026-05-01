package com.team33.financetracker.reporting.service;

import java.util.ArrayList;
import java.util.List;

public class ObservableSubject {

    private final List<EntityObserver> observers = new ArrayList<>();

    public void register(EntityObserver observer) {
        observers.add(observer);
    }

    public void unregister(EntityObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(String eventType, Object payload) {
        for (EntityObserver observer : observers) {
            observer.onEvent(eventType, payload);
        }
    }
}
