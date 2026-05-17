package com.team33.financetracker.transaction.observer;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TransactionEventPublisher extends ObservableSubject {

    public TransactionEventPublisher(List<TransactionObserver> observers) {
        observers.forEach(this::register);
    }
}
