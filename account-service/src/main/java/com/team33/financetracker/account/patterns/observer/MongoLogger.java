package com.team33.financetracker.account.patterns.observer;

import com.team33.financetracker.account.model.AccountEvent;
import com.team33.financetracker.account.repository.AccountEventRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class MongoLogger implements AccountObserver {

    @Autowired
    private AccountEventRepository repository;

    @Override
    public void update(String action, Long accountId) {
        repository.save(new AccountEvent(action, accountId));
    }
}