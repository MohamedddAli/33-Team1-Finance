package com.team33.financetracker.reporting.service;

public interface EntityObserver {
    void onEvent(String eventType, Object payload);
}