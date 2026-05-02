package com.team33.financetracker.transaction.observer;

import com.team33.financetracker.transaction.event.TransactionEvent;
import com.team33.financetracker.transaction.event.TransactionEventRepository;
import org.springframework.stereotype.Component;

@Component
public class MongoEventLogger implements TransactionObserver {

    private final TransactionEventRepository transactionEventRepository;

    public MongoEventLogger(TransactionEventRepository transactionEventRepository) {
        this.transactionEventRepository = transactionEventRepository;
    }

    @Override
    public void onEvent(TransactionEvent event) {
        transactionEventRepository.save(event);
    }
}
