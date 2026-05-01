package com.team33.financetracker.budget.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ObservableSubject {

    private final List<EntityObserver> observers = new CopyOnWriteArrayList<>();

    public void register(EntityObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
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
