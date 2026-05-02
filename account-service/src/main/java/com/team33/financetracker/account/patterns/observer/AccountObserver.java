package com.team33.financetracker.account.patterns.observer;

public interface AccountObserver {
    void update(String action, Long accountId);
}