package com.team33.financetracker.budget.observer;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BudgetEventPublisher extends ObservableSubject {

    public BudgetEventPublisher(List<EntityObserver> observers) {
        observers.forEach(this::register);
    }
}
