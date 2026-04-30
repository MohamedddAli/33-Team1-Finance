package com.team33.financetracker.transaction.observer;

import com.team33.financetracker.transaction.event.TransactionEvent;

public interface TransactionObserver {
    void onEvent(TransactionEvent event);
}
